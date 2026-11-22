# Bestands-App – Briefing für den Neustart in Kotlin

> **Hinweis:** Dieses Briefing ist historisch. Maßgeblich für die
> Implementierung ist das reale Sheet-Schema, dokumentiert in `README.md`
> (Kopfzeile Zeile 2, Daten ab Zeile 3, 23 Spalten A–W, Schlüssel
> `Spool ID #`).

Stand: 2026-11-21 · Ziel: Ein-Personen-Eingabe-App, Google-Tabelle als Datenspeicher, alle anderen nur Leser.

---

## 1. Rollen & Grundidee

| Rolle | Wer | Rechte |
|---|---|---|
| **Schreiber** | genau eine Person, mit der App | liest + schreibt über Apps-Script-Proxy |
| **Leser** | alle anderen, **ohne App** | Tabelle-Link, Freigabe „Jeder mit dem Link kann **ansehen**" |

Konsequenzen, die das Design einfach machen:

- Kein Login, kein Account-Handling, keine Rollen in der App.
- **Keine Schreibkonflikte** (Single Writer) → keine Merge-/Sync-Logik nötig.
- Kein Offline-Zwang. Ein simpler Cache ist optional, nicht Pflicht.
- Die Tabelle ist der Vertrag zwischen App und Welt – nicht der Code.

---

## 2. Architektur

```
┌──────────────┐   HTTPS POST (JSON + secret)   ┌────────────────┐   Sheets API   ┌──────────────┐
│ Android-App  │ ─────────────────────────────► │ Apps Script    │ ─────────────► │ Google Sheet │
│ (Kotlin)     │ ◄───────────────────────────── │ Web-App        │                │  "Bestand"   │
└──────────────┘        JSON-Antwort           └────────────────┘                └──────────────┘
                                                                                        ▲
                                                                     Link, nur Lesen    │
                                                              ┌─────────────────────────┘
                                                              │  Browser / Sheets-App
```

Warum Apps Script und nicht die Sheets API direkt:

- Sheets API verlangt **immer** OAuth → Token-Handling, Consent-Screen, im Testing-Modus 7-Tage-Ablauf.
- Apps Script kapselt das: das Skript läuft mit **deinen** Rechten, die App braucht nur eine URL + ein Secret.
- Preis: Das Secret steckt im APK. Wer die App decompiliert, kann schreiben. Für Bestandslisten bewusst akzeptiert.

---

## 3. Datenmodell / Tabellenstruktur

Blattname: **`Bestand`** · Zeile 1 = Header, eingefroren.

| Spalte | Feld | Typ | Beispiel | Hinweis |
|---|---|---|---|---|
| A | `id` | String (UUID) | `6f1c…` | **stabiler Key**, überlebt Umbenennungen |
| B | `name` | String | `Schraube M4x20` | |
| C | `quantity` | Zahl | `24` | nie negativ |
| D | `unit` | String | `Stk` | optional |
| E | `updatedAt` | ISO-8601 | `2026-11-21T09:12:00.000Z` | vom Skript gesetzt |
| F | `note` | String | `Regal 3` | optional |

Regeln:

- Die App adressiert Artikel **immer über `id`**, nie über den Namen oder die Zeilennummer.
- Mengen sind ganzzahlig. `0` = „nicht mehr da", nicht löschen.
- `updatedAt` setzt ausschließlich das Skript (Server-Zeit), nicht das Handy.

---

## 4. Apps Script (Copy-Paste, komplett)

In der Tabelle: **Erweiterungen → Apps Script**, alles ersetzen, `SECRET` ändern, speichern.

```javascript
/** ---- Konfiguration ---------------------------------------------- */
const SHEET_NAME = 'Bestand';
const SECRET = 'HIER_EIN_LANGES_ZUFAELLIGES_SECRET_EINTRAGEN'; // 40+ Zeichen
const HEADERS = ['id', 'name', 'quantity', 'unit', 'updatedAt', 'note'];

/** ---- Einstiegspunkte ------------------------------------------- */
function doGet(e) {
  // Nur zum Testen im Browser:  .../exec?action=list&secret=...
  return handle(e.parameter);
}

function doPost(e) {
  let body = {};
  try { body = JSON.parse(e.postData.contents); } catch (_) {}
  return handle(body);
}

/** ---- Dispatcher ------------------------------------------------- */
function handle(req) {
  const lock = LockService.getScriptLock();
  try { lock.waitLock(15000); } catch (_) { return out({ ok: false, error: 'busy' }); }
  try {
    if (req.secret !== SECRET) return out({ ok: false, error: 'unauthorized' });

    const sheet = getSheet_();
    switch (req.action) {
      case 'list':   return out({ ok: true, articles: readAll_(sheet) });
      case 'setQty': return out(setQty_(sheet, req));
      case 'create': return out(create_(sheet, req));
      case 'delete': return out(delete_(sheet, req));
      default:       return out({ ok: false, error: 'unknown action: ' + req.action });
    }
  } catch (err) {
    return out({ ok: false, error: String(err) });
  } finally {
    lock.releaseLock();
  }
}

function out(obj) {
  return ContentService.createTextOutput(JSON.stringify(obj))
    .setMimeType(ContentService.MimeType.JSON);
}

/** ---- Helfer ----------------------------------------------------- */
function getSheet_() {
  const ss = SpreadsheetApp.getActiveSpreadsheet();
  let sheet = ss.getSheetByName(SHEET_NAME);
  if (!sheet) {
    sheet = ss.insertSheet(SHEET_NAME);
    sheet.appendRow(HEADERS);
    sheet.setFrozenRows(1);
  }
  return sheet;
}

function readAll_(sheet) {
  const values = sheet.getDataRange().getValues();
  if (values.length < 2) return [];
  const head = values[0];
  const col = name => head.indexOf(name);
  return values.slice(1)
    .filter(r => r[col('id')])
    .map(r => ({
      id: String(r[col('id')]),
      name: String(r[col('name')] || ''),
      quantity: Number(r[col('quantity')]) || 0,
      unit: String(r[col('unit')] || ''),
      updatedAt: r[col('updatedAt')]
        ? new Date(r[col('updatedAt')]).toISOString() : '',
      note: String(r[col('note')] || '')
    }));
}

function findRow_(sheet, id) {
  const last = sheet.getLastRow();
  if (last < 2) return -1;
  const ids = sheet.getRange(2, 1, last - 1, 1).getValues();
  for (let i = 0; i < ids.length; i++) {
    if (String(ids[i][0]) === String(id)) return i + 2;
  }
  return -1;
}

function setQty_(sheet, req) {
  const row = findRow_(sheet, req.id);
  if (row < 0) return { ok: false, error: 'not found' };
  sheet.getRange(row, 3).setValue(Math.max(0, Math.floor(Number(req.quantity) || 0)));
  sheet.getRange(row, 5).setValue(new Date().toISOString());
  return { ok: true };
}

function create_(sheet, req) {
  const name = String(req.name || '').trim();
  if (!name) return { ok: false, error: 'name required' };
  const id = Utilities.getUuid();
  sheet.appendRow([
    id, name,
    Math.max(0, Math.floor(Number(req.quantity) || 0)),
    String(req.unit || ''),
    new Date().toISOString(),
    String(req.note || '')
  ]);
  return { ok: true, id: id };
}

function delete_(sheet, req) {
  const row = findRow_(sheet, req.id);
  if (row < 0) return { ok: false, error: 'not found' };
  sheet.deleteRow(row);
  return { ok: true };
}
```

### Deployment (einmalig)

1. **Bereitstellen → Neue Bereitstellung → Typ: Web-App**
2. Beschreibung: `bestand-v1`
3. **Ausführen als: Ich** (dein Konto)
4. **Zugriff: Jeder** (nicht „Jeder mit Google-Konto" – sonst braucht die App wieder Login)
5. Autorisieren, dann **URL kopieren** – endet auf **`/exec`**
6. Test im Browser: `…/exec?action=list&secret=DEIN_SECRET` → muss `{"ok":true,"articles":[]}` liefern

> Bei jeder Code-Änderung: **neue Version** bereitstellen, sonst läuft der alte Stand weiter.
> Die `/dev`-URL funktioniert nur mit Login – für die App immer `/exec` nehmen.

---

## 5. API-Vertrag

Request (POST, `Content-Type: application/json`):

```json
{ "secret": "…", "action": "setQty", "id": "6f1c…", "quantity": 23 }
```

| action | Felder | Antwort |
|---|---|---|
| `list` | – | `{ ok, articles: [...] }` |
| `setQty` | `id`, `quantity` | `{ ok }` |
| `create` | `name`, `quantity?`, `unit?`, `note?` | `{ ok, id }` |
| `delete` | `id` | `{ ok }` |

Fehler immer als `{ "ok": false, "error": "…" }` mit HTTP 200 – die App wertet `ok` aus, nicht den Statuscode.

---

## 6. Kotlin-Seite

### Gradle

```kotlin
// app/build.gradle.kts
import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")   // kotlinx-serialization
}

// Endpoint + Secret aus local.properties (liegt nicht in Git)
val local = Properties().apply {
    val f = rootProject.file("local.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}

android {
    defaultConfig {
        minSdk = 26
        buildConfigField("String", "ENDPOINT", "\"${local.getProperty("endpoint", "")}\"")
        buildConfigField("String", "SECRET",   "\"${local.getProperty("secret", "")}\"")
    }
    buildFeatures { compose = true; buildConfig = true }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:<aktuell>"))
    implementation("androidx.activity:activity-compose:<aktuell>")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:<aktuell>")
    implementation("com.squareup.okhttp3:okhttp:<aktuell>")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:<aktuell>")
}
```

Endpoint + Secret **nicht** im Code, sondern in `local.properties` (nicht in Git):

```properties
endpoint=https://script.google.com/macros/s/AKfy…/exec
secret=…
```

`AndroidManifest.xml`: `<uses-permission android:name="android.permission.INTERNET" />`

### Modelle

```kotlin
@Serializable
data class Article(
    val id: String,
    val name: String,
    val quantity: Int = 0,
    val unit: String = "",
    val updatedAt: String = "",
    val note: String = "",
)

@Serializable
data class RpcRequest(
    val secret: String,
    val action: String,
    val id: String? = null,
    val name: String? = null,
    val quantity: Int? = null,
    val unit: String? = null,
    val note: String? = null,
)

@Serializable
data class RpcResponse(
    val ok: Boolean,
    val error: String? = null,
    val id: String? = null,
    val articles: List<Article> = emptyList(),
)
```

### Repository (die einzige Stelle, die das Backend kennt)

```kotlin
interface InventoryRepository {
    suspend fun load(): List<Article>
    suspend fun setQuantity(id: String, quantity: Int)
    suspend fun create(name: String, quantity: Int, unit: String, note: String): String
    suspend fun delete(id: String)
}

class RemoteInventoryRepository(
    private val client: OkHttpClient = OkHttpClient(),
    private val endpoint: String = BuildConfig.ENDPOINT,
    private val secret: String = BuildConfig.SECRET,
) : InventoryRepository {

    private val json = Json { ignoreUnknownKeys = true }

    private suspend fun rpc(req: RpcRequest): RpcResponse = withContext(Dispatchers.IO) {
        val body = json.encodeToString(req).toRequestBody("application/json".toMediaType())
        val request = Request.Builder().url(endpoint).post(body).build()

        client.newCall(request).execute().use { resp ->
            val text = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) error("HTTP ${resp.code}")
            val parsed = json.decodeFromString<RpcResponse>(text)
            if (!parsed.ok) error(parsed.error ?: "unbekannter Fehler")
            parsed
        }
    }

    override suspend fun load() = rpc(RpcRequest(secret, "list")).articles

    override suspend fun setQuantity(id: String, quantity: Int) {
        rpc(RpcRequest(secret, "setQty", id = id, quantity = quantity))
    }

    override suspend fun create(name: String, quantity: Int, unit: String, note: String): String =
        rpc(RpcRequest(secret, "create", name = name, quantity = quantity, unit = unit, note = note))
            .id ?: error("keine id zurückgegeben")

    override suspend fun delete(id: String) {
        rpc(RpcRequest(secret, "delete", id = id))
    }
}
```

### ViewModel (UI-freundlich)

```kotlin
data class UiState(
    val articles: List<Article> = emptyList(),
    val loading: Boolean = false,
    val error: String? = null,
)

class InventoryViewModel(
    private val repo: InventoryRepository = RemoteInventoryRepository(),
) : ViewModel() {

    private val _state = MutableStateFlow(UiState())
    val state = _state.asStateFlow()

    init { refresh() }

    fun refresh() = viewModelScope.launch {
        _state.update { it.copy(loading = true, error = null) }
        runCatching { repo.load() }
            .onSuccess { list -> _state.value = UiState(articles = list) }
            .onFailure { e -> _state.update { it.copy(loading = false, error = e.message) } }
    }

    /** Optimistisch: erst lokal ändern, dann schreiben, bei Fehler zurückrollen. */
    fun changeQuantity(article: Article, delta: Int) = viewModelScope.launch {
        val target = (article.quantity + delta).coerceAtLeast(0)
        val before = _state.value.articles
        _state.update { s ->
            s.copy(articles = s.articles.map {
                if (it.id == article.id) it.copy(quantity = target) else it
            })
        }
        runCatching { repo.setQuantity(article.id, target) }
            .onFailure { e ->
                _state.update { it.copy(articles = before, error = e.message) }
            }
    }
}
```

**Optimistisches Update** ist hier wichtig: Tippen fühlt sich sofort an, und weil du der einzige Schreiber bist, kann nichts überschrieben werden.

---

## 7. Leser-Seite (ohne App)

- Tabelle: **Freigeben → Jeder mit dem Link → Betrachter**.
- Link per WhatsApp/Mail verteilen. Leser öffnen ihn im Browser oder in der Sheets-App.
- Optional, falls die Tabelle zu „roh" aussieht: Blatt `Bestand` schützen, nur Spalten A–F sichtbar, oder eine zweite Ansicht mit `QUERY()`/`FILTER()` bauen, z. B. nur Artikel mit `quantity > 0` bzw. „nicht verfügbar".
- Noch eine Stufe besser (optional): ein zweites Apps Script mit `doGet`, das eine schlichte HTML-Seite rendert. Dann haben Leser eine echte „Verfügbarkeits-Abfrage" im Browser – ohne App, ohne Login.

---

## 8. Sicherheit & Grenzen (bewusst akzeptiert)

| Thema | Status |
|---|---|
| Secret im APK | extrahierbar → Schreibzugriff möglich. Für interne Bestände ok. |
| Transport | HTTPS, erzwungen von Google. |
| Missbrauch | Secret lang + zufällig (40+ Zeichen); bei Verdacht: Secret im Skript ändern, neue Version deployen, App-Update. |
| Rate-Limits | Apps Script: ~20k Aufrufe/Tag, Sheets: 300 Req/Min – bei diesem Nutzungsprofil irrelevant. |
| Gleichzeitigkeit | `LockService` im Skript verhindert parallele Schreibzugriffe. |
| Backup | Tabelle → Datei → Versionen. Optional: täglicher Trigger, der eine Kopie anlegt. |

Wenn das mal „richtig" abgesichert werden soll: auf OAuth mit deinem Google-Konto umstellen (Sheets API direkt). Das Repository-Interface bleibt gleich – nur die Implementierung wird getauscht. Deshalb ist die Kapselung oben wichtig.

---

## 9. Offene Entscheidungen für den Neustart

- [ ] **Barcode-Scanner?** Wenn ja: CameraX + ML Kit (`com.google.mlkit:barcode-scanning`), EAN als zusätzliche Spalte `barcode` in die Tabelle. Das ist der einzige echte Mehrwert gegenüber der Sheets-App selbst.
- [ ] **Offline-Cache?** Bei einer Person mit Handy-Empfang: nicht nötig. Sonst Room als Cache, `list` beim Start, Schreibvorgänge in eine Queue.
- [ ] **Paketname** festlegen (z. B. `de.deinname.bestand`) – relevant, falls später Play Store oder OAuth.
- [ ] **Signing-Key** jetzt erzeugen (auch für Debug-Installationen auf mehreren Geräten praktisch).
- [ ] **Sprache der UI** (Deutsch) und ob Dark Mode von Anfang an mitkommt (Compose: `MaterialTheme` reicht).

---

## 10. Umzugs-Checkliste

1. Neues Android-Projekt: **Empty Activity (Compose)**, `minSdk 26`.
2. Google Sheet anlegen, Blatt `Bestand`, Header wie in §3.
3. Apps Script einfügen, `SECRET` setzen, als Web-App deployen (§4).
4. Browser-Test: `…/exec?action=list&secret=…` → `{"ok":true,"articles":[]}`.
5. Tabelle für Leser freigeben (Betrachter).
6. `local.properties` mit `endpoint` + `secret` füllen, `BuildConfig` verdrahten.
7. Modelle + `InventoryRepository` + `RemoteInventoryRepository` übernehmen (§6).
8. `InventoryViewModel` + Compose-Liste (LazyColumn, +/- Buttons) bauen.
9. Erstes `list`, dann `setQty` testen – im Sheet muss `updatedAt` mitwandern.
10. Aus der alten Rust-App nur die **Fachlogik-Ideen** übernehmen, keinen Code. Die Tabelle ist die neue Wahrheit.

---

## 11. Was aus der Rust-App NICHT mitkommt

- Persistenzschicht (SQLite/Dateien) → ersetzt durch Sheet.
- Sync-/Konfliktlogik → nicht nötig (Single Writer).
- Windows-spezifische UI, Datei-Dialoge, Registry/Config → ersetzt durch `local.properties` + Compose.
- Netzwerk-Stack (reqwest etc.) → OkHttp.

Mitnehmen lohnt nur, was **fachlich** ist: Bezeichnungen, Einheiten, Kategorien, Grenzwerte, sinnvolle Defaults.
