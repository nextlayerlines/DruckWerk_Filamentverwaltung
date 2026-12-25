# DruckWerk Filament

Android-App zur Verwaltung des Filamentbestands in einem Google-Sheet.

Die App liest und schreibt direkt in das bestehende Sheet. Spulen werden über
ihre aufgedruckte oder handgeschriebene **Spool ID** per Kamera erkannt –
wahlweise als Barcode oder als Text (OCR) – oder über einen **NFC-Tag**
gelesen. Alternativ ist die manuelle Eingabe möglich.

- **Paket:** `de.druckwerk.filament`
- **App-Name:** DruckWerk Filament
- **minSdk:** 26 (Android 8.0) · **target/compileSdk:** 35
- **Sprache:** Kotlin, Jetpack Compose, CameraX, ML Kit
- **Backend:** Google Apps Script (`apps-script/Code.gs`)

---

## Funktionsumfang

| Bereich | Funktion |
| --- | --- |
| Bestand | Liste aller Spulen, **sortierbar nach Spool-ID, Restgewicht oder Name** (Einstellungen → Darstellung → Liste), mit Suche nach ID, Material, Hersteller, Farbe, Ort und **Notiz** (englische Farben auch auf Deutsch, z. B. „schwarz“ → Black); **mehrere Begriffe werden UND-verknüpft** („pla schwarz“ findet nur PLA in Schwarz); die Suche nach `refill` oder `ohne` zeigt alle Spulen ohne Spule und lässt sich mit Material oder Farbe kombinieren; **gleiche Spulen** (Material + Hersteller + Farbe + HEX-Wert) erscheinen als eine Zeile mit summiertem Restgewicht – abschaltbar unter Einstellungen → Funktionen, getrennt für schreibbare und Nur-Lese-Tabellen; eine aufklappbare **Statistik-Karte** fasst Anzahl, Gesamtrest, **Lagerwert und Restwert**, fast leere Spulen, Refills, **Ø €/kg**, **eingelegte Spulen** und die Verteilung nach Material zusammen und filtert per Tipp auf ein Material; ein **Trocknen-Filter** („Trocknen (N)“) zeigt fällige Spulen; das **Drei-Punkte-Menü** oben rechts bündelt Einkaufsliste, Merkzettel, **Globale Suche**, Inventur, Daten prüfen, Was ist eingelegt? und Einstellungen; sind alle übrigen Menüfunktionen aus, führt das Zahnrad direkt zu den Einstellungen; die untere **Schnellzugriffsleiste** (abschaltbar unter Einstellungen → Funktionen) bietet vier frei belegbare Menüpunkte und die feste Scan-Taste in der Mitte; die **Einkaufsliste** zeigt fast leere Sorten mit Häkchen zum Abhaken; die **Merkliste** sammelt Spulen für anstehende Projekte und bleibt lokal auf dem Gerät; ein **Löschen** lässt sich über die Snackbar kurzzeitig mit „Rückgängig“ zurücknehmen |
| Farbkarten | Umschalter oben rechts: zeigt die Spulen **nach Filamenttyp gruppiert** als quadratische Farbkarten (HEX-Farbe, **auch Verläufe, Marmor und Transparenz**, 4–5 pro Reihe) mit dezentem Füllstandsbalken (Bezug: Füllgewicht der Spule, sonst 1 kg); **gleiche Spulen** werden zu einer Karte mit **×N**-Zähler und summiertem Restgewicht zusammengefasst (abschaltbar unter Einstellungen → Funktionen); innerhalb einer Gruppe **nach Farbverlauf sortiert** (Farbton, danach Grautöne von dunkel nach hell); **Zwei-Finger-Zoom** ändert die Kartengröße (2–8 pro Reihe), **Doppel-Tipp** auf eine Karte oder freie Fläche setzt auf die eingestellte Größe zurück (Standard 5 pro Reihe, einstellbar unter Einstellungen → Darstellung); **Tippen** öffnet die Details (bei mehreren gleichen Spulen die Auswahl), **langes Drücken** den Gewichtsdialog |
| Filter | Schnellfilter nach Material in beiden Ansichten – **Tippen** wählt ein Material, **langes Drücken** fügt weitere hinzu (Mehrfachauswahl); **Fast leer** (Rest höchstens der eingestellten Schwelle, Standard 20 %; 10/20/30 % unter Einstellungen → Darstellung) gibt es nur in der Listenansicht – dort lässt sich die gefilterte Liste per **Teilen**-Symbol über das Android-Teilen-Menü (WhatsApp, Mail usw.) versenden |
| Mehrfachauswahl | Über das **Auswahl-Symbol** oben rechts in der Listenansicht mehrere Spulen markieren (Tippen oder langes Drücken). Die Aktionsleiste ändert gemeinsam **Ort/Regal/Fach**, setzt **„heute getrocknet“**, teilt die Auswahl als CSV oder löscht sie nach Bestätigung. Gruppierte gleiche Spulen werden als ganze Gruppe markiert; **Alle/Keine** bezieht sich auf die gefilterte Liste, **Fertig** beendet den Modus. Abschaltbar unter Einstellungen → Funktionen; in Nur-Lese-Tabellen nicht verfügbar |
| Globale Suche | Unter **Drei-Punkte-Menü → Globale Suche** oder per **langem Drücken auf die Suchzeile** der Übersicht lässt sich der Bestand **mehrerer Tabellen gleichzeitig** durchsuchen. Die Tabellen werden per Chips **mehrfach ausgewählt** („Alle“/„Keine“), die Suche nutzt dieselben Begriffe und die UND-Verknüpfung wie die Bestandssuche (ID, Material, Hersteller, Farbe, Ort, Notiz, `refill`/`ohne`). Treffer erscheinen als Karten mit **Tabellenname** und Restgewicht; **gesperrte Spulen werden nicht angezeigt**. Ein Tipp öffnet direkt die Spulendetails, ohne die Tabelle in der Übersicht zu wechseln. Ein Aktualisieren-Symbol lädt die ausgewählten Tabellen neu, Ladefehler werden je Tabelle genannt. Der Menüeintrag ist unter Einstellungen → Funktionen abschaltbar und steht erst ab **zwei Tabellen** zur Verfügung |
| Daten prüfen | Unter **Drei-Punkte-Menü → Daten prüfen** findet die App fehlende oder unplausible Angaben der aktiven Tabelle: fehlender, unlesbarer oder auffälliger Preis, fehlende Dichte, Düsen-, Bett- oder Erste-Schicht-Temperaturen, Normaldruck-Geschwindigkeiten, Material, Hersteller, Farbe, Leergewicht oder Messwert, ungültige Anlage-/Trocknungsdaten sowie unplausible Füll- und Messgewichte – auch ein Messwert deutlich über der vollen Spule (Leergewicht + Füllgewicht, Toleranz wie beim Wiegen). Ein leeres Füllgewicht gilt nicht als Fehler, weil die App dann mit 1000 g rechnet. Die Zusammenfassung nennt Anzahl der Spulen und Hinweise, Filter-Chips grenzen nach Hinweisart ein, ein Tipp öffnet die betroffene Spule. Über das **Regler-Symbol** lassen sich einzelne Meldungsarten ein- und ausblenden; die Auswahl bleibt gespeichert. Es wird nichts automatisch geändert. Abschaltbar unter Einstellungen → Funktionen; in Nur-Lese-Tabellen nicht sichtbar |
| Detail | Alle Sheet-Felder, Restgewicht, Temperatur- und Geschwindigkeitsbereiche, Lagerort; **Wischen nach links/rechts** wechselt innerhalb der **Materialgruppe** zur nächsten bzw. vorherigen Spule (die Position steht unter dem Kopf, z. B. „4 von 15“); abschaltbar unter Einstellungen → Funktionen; der Preis erscheint deutsch formatiert (z. B. `12,99 €`), das Füllgewicht nur, wenn es in der Tabelle steht; der Wiege-Button sitzt als kleines Symbol in der **Gewichte**-Karte, die **Lagerort**-Karte hat einen Button zum schnellen Bearbeiten von Ort, Regal und Fach (alle drei mit Vorschlägen aus dem Bestand und freier Eingabe; beim Antippen wird das Feld geleert); die **Drucker**-Karte ordnet Drucker und Slot/AMS zu (beim Antippen der Textfelder werden sie geleert), die **Trocknung**-Karte zeigt **Temperatur und Dauer**, Intervall, "zuletzt getrocknet" sowie den Status und trägt in der Ecke ein Trockner-Symbol, das nach der Kontrollfrage „Trocknung eintragen?“ das heutige Datum setzt; das **Lesezeichen** für die Merkliste, das **Schloss** zum Sperren und – falls vorhanden – das Symbol für gleiche Spulen sitzen **in der Materialzeile auf Höhe der Spulenbezeichnung** (offenes Schloss = frei, geschlossenes rotes Schloss = gesperrt); die Karten **Drucktemperaturen**, **Druckgeschwindigkeiten** und **Artikel** haben jeweils einen eigenen **Bearbeiten-Button**, der nur die Felder dieses Bereichs öffnet; beim Wiegen einer eingelegten Spule erscheint ein Hinweis auf die Druckerzuordnung; die **Notizen**-Karte lässt sich über das Stift-Symbol direkt bearbeiten; bei schreibbaren Tabellen mit NFC-Hardware beschreibt das NFC-Symbol oben in der Kopfzeile einen aufgelegten Tag mit `DruckWerk(ID…)` (der Tag bleibt beschreibbar); das Symbol erscheint nur, wenn unter Einstellungen → Funktionen **Kamera / NFC / Beides** NFC einschließt |
| Wiegen | Neues Messwert eintragen; der alte Wert wird beim Antippen des Feldes geleert, der Rest sofort berechnet. Der Dialog zeigt die leere Spule als Vergleich, die Prüfung meldet sich aber erst beim **Speichern**: unplausible Werte (unter der leeren Spule, über der vollen Spule oder höher als der bisherige Messwert) werden zur Bestätigung gemeldet; bei `0 g` fragt die App, ob die Spule gelöscht werden soll (optimistisch, mit Rollback bei Serverfehler) – über den Button in der Gewichte-Karte, per **langem Drücken** auf eine Spulenkarte/Farbkarte oder aus dem Scan-Dialog. Rechts neben der Spulen-Info im Dialog **„Schnelländerung“** lassen sich die Spule **sperren** und auf die **Merkliste** setzen. Fehlt das Füllgewicht, rechnet die App wie beim Füllstandsbalken mit 1000 g; die Toleranz auf die volle Spule beträgt höchstens 50 g bzw. 10 % |
| Inventur | Unter **Drei-Punkte-Menü → Inventur**: Spool-ID scannen, Messwert eintragen, speichern – danach ist die Kamera sofort für die nächste Spule bereit. Zähler und letzte Buchung bleiben sichtbar, die ID lässt sich auch manuell eingeben; unbekannte IDs werden abgefangen, und unplausible Werte laufen durch denselben Bestätigungsdialog wie beim Wiegen. Abschaltbar unter Einstellungen → Funktionen |
| Anlegen | Neue Spule über den runden **+**-Button oben rechts in der Übersicht – die Kopfzeile zeigt hinter „Neue Spule“ die aktive Tabelle und erlaubt per Tipp den direkten **Wechsel der Zieltabelle** (bereits eingegebene Daten bleiben erhalten); mit **automatisch vergebener Spool-ID** (ID0001, ID0002 …), **Pflichtfeldern** (Material, Hersteller, Farbe, Farbe HEX, Spule (g), Messwert (g)), optionalem **Füllgewicht (g)** mit automatischem Vorschlag aus vorhandenen Spulen des gleichen Herstellers, **automatisch ermittelter Dichte**, **Materialvorschlägen aus dem Bestand**, **Vorschlägen für Ort, Regal und Fach**, **Druckgeschwindigkeiten** und **Temperaturen** (beide aus vorhandenen Spulen mit gleichem Hersteller und Material) und **Farbpicker oder Kamera-Farberkennung für Farbe HEX**; im Picker lassen sich **Transparenz**, **Verläufe aus zwei oder drei Farben** und **Marmor aus Grund- und Akzentfarbe** einstellen |
| Import | **CSV-Datei einlesen** mit Vorschau; Spool-ID, Material, Hersteller, Farbe, Temperaturen, Geschwindigkeiten, Gewichte, Ort, Preis, Bezugsquelle, Drucker, Slot, Trocknungsdatum, Trocknungstemperatur, Trocknungsdauer und Sperrstatus werden übernommen |
| Bearbeiten | In den Spulendetails lassen sich **Drucktemperaturen**, **Druckgeschwindigkeiten** und **Artikel** über eigene Buttons direkt bearbeiten; Gewicht, Lagerort, Drucker, Notiz, Trocknung und Sperre haben ebenfalls eigene Dialoge. Beim Speichern zeigt die App einen blockierenden Fortschrittsdialog |
| Sperren | In den Spulendetails über das Schloss oben rechts in der Kopfkarte. Gesperrte Spulen tragen in der Listenansicht ein rotes Schloss-Symbol neben dem Namen und in den Farbkarten ein rotes Schloss-Badge. Der Status steht in der Sheet-Spalte `Gesperrt` und wird über CSV mitgeführt. Gesperrte Spulen erscheinen nicht in der Leseansicht **VIEW** und damit nicht im geteilten Nur-Lese-Link |
| Kopieren | Über das Kopier-Symbol in der Detailansicht oder beim Bearbeiten; alle Daten werden übernommen, das Anlagedatum jedoch nicht (die Kopie erhält das heutige Datum), die Kopie erhält die **nächste freie ID** oder eine **eigene ID** (mit Prüfung auf bereits vergebene IDs) |
| Löschen | Mit Bestätigungsdialog; die App kehrt danach sofort zur Übersicht zurück und quittiert das Löschen mit einer Meldung |
| Scannen | Kamera erkennt Spool-ID als Barcode oder Text, **nur innerhalb des sichtbaren Rahmens** und erst nach stabiler Erkennung; Treffer werden zur Bestätigung angezeigt und lösen eine kurze Vibration aus (Stärke **Leicht / Mittel / Stark** unter Einstellungen → Funktionen). Alternativ liest ein **NFC-Tag** die ID im selben Bildschirm; die Erfassungsart **Kamera / NFC / Beides** steht unter Einstellungen → Funktionen (nur in schreibbaren Tabellen). Im Treffer-Dialog lässt sich neben **Öffnen**, **Weiter scannen** und **Schnelländerung** auch der **Lagerort** direkt ändern. Ohne NFC-Hardware oder bei ausgeschaltetem NFC erscheint ein Hinweis, die manuelle Eingabe bleibt verfügbar |
| Einstellungen | **Tabellen** (aufklappbare Karten je Tabelle mit **Daten** inkl. Verbindungstest, **Tabelle vorbereiten** und **CSV**-Import/-Export sowie ein Bereich für **Nur-Lese-Links** auf freigegebene Sheets), **Darstellung** (Design **Petrol & Copper**, **Clean Slate & Indigo**, **Natur** oder **Tech & SaaS**, Hell/Dunkel/System, **Schriftgröße der App** 80–150 %, **Startansicht** Liste oder Farbkarten, Kartengröße für den Doppel-Tipp, **Listen-Sortierung**, **Fast-leer-Schwelle**), **Funktionen** (Wischen in Details, Einkaufsliste, Merkliste, **Globale Suche**, Inventur, Statistik, Mehrfachauswahl, Daten prüfen, Was ist eingelegt?, **Schnellzugriff unten** mit fester Scan-Taste und ein-/ausblendbaren, frei belegbaren Menüplätzen, **Spool-ID erfassen: Kamera/NFC/Beides**, **Scan-Vibration: Leicht/Mittel/Stark**, **Automatische Update-Prüfung** sowie das Zusammenfassen gleicher Spulen in einer Karte mit Schaltern für schreibbare und Nur-Lese-Tabellen), **Trocknung** (Erinnerung an/aus und Intervalle je Materialfamilie), **Updates** (installierte Version, manuelle Prüfung und Release-Link) sowie **Sicherung** (Tabellen und Einstellungen als JSON-Datei sichern bzw. wiederherstellen); **Inventur**, **Daten prüfen** und **Was ist eingelegt?** liegen im Drei-Punkte-Menü des Bestands; ganz unten führen zwei gleich breite Buttons zu **Buy me a coffee** (`buymeacoffee.com/nextlayerlines`) und **MakerWorld** (`makerworld.com/de/@NextLayerLines`) – nebeneinander, wenn der Platz reicht, sonst untereinander |
| Darstellung | Vier Designs mit je eigenem Hell- und Dunkelmodus (System, Hell, Dunkel) sowie **Schriftgröße der App** (80–150 %) |

Das Feld **Rest (g)** ist im Sheet eine Formel (`=S3-Q3`, also Messwert minus
leere Spule). Die App liest den berechneten Wert und überschreibt die Formel
nie. Beim Anlegen einer neuen Spule wird die einfache Differenz passend zur
erkannten Spaltenposition gesetzt.

Beim Anlegen vergibt das Backend automatisch die kleinste freie ID
(`ID0001`, `ID0002`, …); gelöschte Nummern werden also wieder verwendet. Wird
die Spule über den Scanner angelegt, fragt die
App, ob die **gescannte ID** übernommen oder die **nächste freie ID** verwendet
werden soll. Während des Speicherns zeigt die App einen blockierenden
Fortschrittsdialog („Spule wird angelegt …“ bzw. „Änderungen werden
gespeichert …“), damit ein langsamer Schreibvorgang nicht wie ein hängender
Bildschirm wirkt.

### NFC-Tags

Ein Tag trägt zwei NDEF-Records: zuerst den eigenen MIME-Record
`application/vnd.druckwerk.spool`, danach einen Textrecord (`text/plain`) mit
dem Klartext `DruckWerk(ID0041)`. Der Textrecord bleibt für andere Apps
lesbar; über den MIME-Record startet Android die App, sobald der Tag aufgelegt
wird, und öffnet direkt den Wiegen-Dialog der Spule. Die App entfernt das
Präfix `DruckWerk(` und die schließende Klammer beim Lesen (unabhängig von
Groß-/Kleinschreibung), akzeptiert weiterhin das frühere Format
`DruckWerk - ID0041` und als Fallback auch eine nackte ID (`ID0041` oder
`0041`). Geschrieben wird in der Detailansicht über das NFC-Symbol oben in der
Kopfzeile; der Tag bleibt danach beschreibbar und kann
jederzeit neu beschrieben werden. Ein erfolgreicher Schreibvorgang quittiert
mit derselben kurzen Vibration wie ein Scan; ein Fehler meldet sich mit einem
anderen Muster aus zwei kurzen Impulsen. Das Symbol erscheint nur, wenn NFC
unter **Einstellungen → Funktionen** aktiv ist.

Sind **mehrere schreibbare Tabellen** eingerichtet, fragt die App nach dem
Auflegen zuerst, in welcher Tabelle die Spule gewogen werden soll. Bei genau
einer schreibbaren Tabelle geht es ohne Rückfrage direkt zum Wiegen-Dialog.
Alte Tags mit nur einem Textrecord bleiben in der App lesbar, starten sie aber
nicht automatisch – dafür den Tag einmal neu beschreiben. Geeignet sind
handelsübliche NTAG213/215/216-Sticker. Das Lesen funktioniert offline – die
Spulendaten kommen weiterhin aus dem Sheet; solange der Scan-Bildschirm offen
ist, bleibt der NFC-Reader aktiv, damit Android die Systemmeldung „NFC-Tag
gefunden“ nicht zusätzlich einblendet; beim Beschreiben bleibt der Reader
ebenso aktiv, solange der Schreibdialog offen ist. Die Erfassungsart
**Kamera / NFC / Beides** liegt unter **Einstellungen → Funktionen** und
erscheint nur in schreibbaren Tabellen; ohne NFC-Hardware bleibt die App
installierbar und nutzbar.

Beim Anlegen schlägt das Materialfeld die **bereits vorhandenen Materialien**
als Auswahl vor. Wird eine bekannte Schreibweise eingegeben (z. B. `pla`),
übernimmt die App beim Speichern die vorhandene Schreibweise (`PLA`), damit
keine doppelten Einträge mit unterschiedlicher Groß-/Kleinschreibung
entstehen.

### CSV-Import und -Export

Beide Funktionen liegen je Tabelle unter **Einstellungen → Tabellen → Tabelle
aufklappen → CSV**. Import und Export gelten immer für genau diese Tabelle –
auch dann, wenn sie gerade nicht die aktive ist; die aktive Tabelle und die
sichtbare Spulenliste bleiben dabei unverändert. Der Import öffnet die
Dateiauswahl, zeigt eine Vorschau mit Anzahl und Hinweisen und schreibt die
Spulen anschließend in die Tabelle. Erwartet werden Spalten wie `Spool ID #`,
`Material`, `Hersteller`, `Farbe`, `Düse MIN (°C)` / `Düse MAX (°C)`,
`Düse MIN schnell (°C)` / `Düse MAX schnell (°C)`, `Bett MIN (°C)` /
`Bett MAX (°C)`, `Temperatur erste Schicht (°C)`, `Dichte (g/cm³)`, `Spule (g)`,
optional `Füllgewicht (g)`, `Messwert (g)`, `Lager`, `Preis` und
`Bezugsquelle` sowie die Trocknungsfelder `Trocknungstemperatur (°C)` und
`Trocknungsdauer (h)`. Eine Titelzeile über der Kopfzeile ist erlaubt;
leere Platzhalterzeilen werden übersprungen. Ältere Dateien mit doppelten
`MIN (°C)`/`MAX (°C)`-Spalten werden weiterhin gelesen. Stehen dort die
Schnellwerte in Klammern (z. B. `205(215)`), wird der erste Wert als
Basistemperatur und der Wert in Klammern als Schnellwert übernommen. Fehlt
`Farbe HEX`, wird ein Wert aus dem Farbnamen geschätzt. IDs aus der Datei werden
übernommen, fehlende IDs vergibt das Backend automatisch.

Der Export schreibt den aktuellen Bestand als CSV mit Semikolon, Dezimalkomma
und UTF-8-BOM (direkt für Excel geeignet). Die Datei enthält dieselben 38
Spalten wie das Sheet und lässt sich mit dem Import wieder einlesen. Ein
mitgelieferter Wert für `Rest (m)` wird beim Import übernommen; sobald Dichte
und Restgewicht vorhanden sind, berechnet das Sheet den Wert über die Formel.

---

## Datenmodell

Maßgeblich ist das **echte Sheet**, nicht das vereinfachte Schema aus dem
Briefing. Die Kopfzeile steht in **Zeile 2**, die Daten beginnen in **Zeile 3**.
Die App ermittelt die Spalten beim Start dynamisch über die Kopfzeile
`Spool ID #` und ordnet alle weiteren Felder über ihre Bezeichnung zu. Dadurch
funktioniert sie auch, wenn Spalten verschoben werden.

Der **Blattname ist frei wählbar** (z. B. `Rohdaten`). Weil die Zuordnung über
die Kopfzeile läuft, sind keine Code-Änderungen nötig. Wichtig bei mehreren
Tabs: Nur das Datenblatt darf die Kopfzeile `Spool ID #` enthalten, sonst
könnte der Server das falsche Blatt erwischen. `SHEET_NAME` im Apps-Script
bleibt am besten leer (automatische Erkennung).

| Spalte | Kopfzeile | App-Feld | Typ / Hinweis |
| --- | --- | --- | --- |
| A | `Spool ID #` | `id` | Schlüssel, z. B. `ID0001` |
| B | `Material` | `material` | z. B. PLA, PETG, TPU |
| C | `Hersteller` | `manufacturer` | |
| D | `Artikelnummer` | `articleNumber` | |
| E | `Farbe` | `color` | |
| F | `Farbe HEX` | `colorHex` | z. B. `#F8DE00`; Transparenz als `#AARRGGBB`; Verlauf aus zwei oder drei Werten, getrennt durch Komma, z. B. `#F8DE00, #1976D2`; Marmor als `marmor:#F5F5F5, #333333@50` |
| G | `Düse MIN (°C)` | `nozzleMin` | Düsentemperatur |
| H | `Düse MAX (°C)` | `nozzleMax` | Düsentemperatur |
| I | `Düse MIN schnell (°C)` | `nozzleFastMin` | Düsentemperatur, hohe Geschwindigkeit |
| J | `Düse MAX schnell (°C)` | `nozzleFastMax` | Düsentemperatur, hohe Geschwindigkeit |
| K | `Bett MIN (°C)` | `bedMin` | Bettemperatur |
| L | `Bett MAX (°C)` | `bedMax` | Bettemperatur |
| M | `Temperatur erste Schicht (°C)` | `firstLayerTemp` | Düsentemperatur der ersten Schicht |
| N | `Geschwindigkeit erste Schicht (mm/s)` | `firstLayerSpeed` | Druckgeschwindigkeit |
| O | `Geschwindigkeit normal MIN (mm/s)` | `printSpeedMin` | Druckgeschwindigkeit, unterer Wert |
| P | `Geschwindigkeit normal MAX (mm/s)` | `printSpeedMax` | Druckgeschwindigkeit, oberer Wert |
| Q | `Geschwindigkeit schnell MIN (mm/s)` | `printSpeedFastMin` | hohe Geschwindigkeit, unterer Wert |
| R | `Geschwindigkeit schnell MAX (mm/s)` | `printSpeedFastMax` | hohe Geschwindigkeit, oberer Wert |
| S | `Geschwindigkeit Ironing (mm/s)` | `ironingSpeed` | Druckgeschwindigkeit |
| T | `Dichte (g/cm³)` | `density` | Dezimalzahl |
| U | `Spule (g)` | `spoolWeight` | Leergewicht |
| V | `Füllgewicht (g)` | `fillWeight` | Netto-Gewicht der vollen Spule, optional |
| W | `Messwert (g)` | `measuredWeight` | gewogenes Gesamtgewicht |
| X | `Rest (g)` | `remainingWeight` | **Formel**, nur lesen |
| Y | `Rest (m)` | `restMeters` | **Formel**, nur lesen |
| Z | `Ort` | `location` | |
| AA | `Regal` | `shelf` | |
| AB | `Fach` | `compartment` | |
| AC | `Drucker` | `printer` | optional, z. B. `P1S` |
| AD | `Slot` | `printerSlot` | optional, z. B. `AMS 1` |
| AE | `Preis` | `price` | Text, z. B. `7,04`; als Datum gespeicherte Werte werden zurückgelesen |
| AF | `Bezugsquelle` | `source` | |
| AG | `Notizen` | `note` | |
| AH | `Angelegt am` | `createdAt` | ISO-Datum `2026-11-28`, beim Anlegen automatisch heute |
| AI | `Getrocknet am` | `lastDried` | optional, ISO-Datum `2026-11-28` |
| AJ | `Trocknungstemperatur (°C)` | `dryTemp` | empfohlene bzw. verwendete Temperatur |
| AK | `Trocknungsdauer (h)` | `dryDuration` | Dauer in Stunden, z. B. `4` oder `6,5` |

Hinweis: Die Temperaturspalten haben eindeutige Überschriften. Ältere Sheets
mit zweimal `MIN (°C)`/`MAX (°C)` werden beim Ausführen von „Leere Tabelle
vorbereiten“ automatisch umbenannt und um die beiden Schnellwert-Spalten
ergänzt; die App liest sie übergangsweise auch über die alten Namen. Beim
Vorbereiten ersetzt der Server außerdem die frühere Einzelspalte
`Geschwindigkeit normal (mm/s)` durch `normal MIN`/`normal MAX` und ergänzt
`schnell MIN`/`schnell MAX`. Ein vorhandener Einzelwert wird dabei als MIN und
MAX übernommen. Neue Spalten wie `Drucker`, `Slot` und `Angelegt am` werden an
ihre Zielposition verschoben und übernehmen die Formatierung der Nachbarspalte
(fett, Farbe, Breite).

`Rest (m)` wird ebenfalls als Formel geführt und nur berechnet, wenn Restgewicht
und Dichte vorhanden sind (1,75-mm-Filament):

```
Rest_m = Rest_g / (Dichte * PI() * 49/64)
=IFERROR(INT(Rest_g/(Dichte*PI()*49/64*(Rest_g<>""))*100+1/2)/100,"")
```

Beim Schreiben prüft das Backend das Ergebnis gegen den erwarteten Wert. Je
nach Tabellen-Locale probiert es mehrere Schreibweisen (englische/lokalisierte
Funktionsnamen, Komma/Semikolon) und merkt sich die funktionierende. Passt
keine, trägt es den berechneten Wert ein; die Spalte ist dann auf `0.00`
formatiert und zeigt trotzdem zwei Nachkommastellen. Die App rechnet ebenfalls
mit `PI() * 49/64` und zeigt/exportiert immer zwei Nachkommastellen.

Spalte U ist schreibgeschützt; die App zeigt den berechneten Wert nur an.

`Füllgewicht (g)` ist optional und beschreibt das Netto-Gewicht einer vollen
Spule (z. B. 1100 g bei JAYO). Der Füllstandsbalken der Farbkarten rechnet
`Rest / Füllgewicht`; fehlt der Wert, gilt 1000 g als Rückfall. Beim Anlegen
schlägt die App einen Wert aus vorhandenen Spulen desselben Herstellers vor
(bevorzugt gleiches Material und der häufigste Wert). Ältere Sheets bekommen
die Spalte beim „Tabelle vorbereiten“ automatisch hinter `Spule (g)`.

Die **Dichte (g/cm³)** ermittelt die App beim Anlegen selbst: zuerst aus
vorhandenen Spulen mit gleichem Material (bevorzugt gleicher Hersteller, sonst
irgendein Hersteller), sonst aus üblichen Materialwerten (PLA 1,24, PETG 1,27,
ABS 1,04, TPU 1,21 …). Das Eingabefeld erscheint nur, wenn weder der Bestand
noch die Materialtabelle einen Wert kennt; sonst steht dort nur die
übernommene Dichte. Beim Bearbeiten bleibt das Feld wie bisher editierbar.

---

## Architektur

```
┌───────────────────────────── Android-App ─────────────────────────────┐
│  Compose-UI (Inventory, Detail, Edit, Scan, Settings)                 │
│        │                                                              │
│  InventoryViewModel  ──  SettingsStore (SharedPreferences)            │
│        │                                                              │
│  RemoteInventoryRepository  ──  OkHttp + kotlinx.serialization        │
└────────────────────────────────┬──────────────────────────────────────┘
                                 │  HTTPS POST, JSON
                                 ▼
┌──────────────────────── Google Apps Script ───────────────────────────┐
│  doPost / doGet → handle() → LockService                              │
│  Aktionen: list · update · create · delete                            │
│  dynamisches Spalten-Mapping über Kopfzeile                           │
└────────────────────────────────┬──────────────────────────────────────┘
                                 ▼
                    Google Sheet „Tabellenblatt1“
```

### Projektstruktur

```
app/src/main/java/de/druckwerk/filament/
├── MainActivity.kt
├── InventoryViewModel.kt
├── data/
│   ├── Model.kt                 # Spool, RPC-Datentypen, withFields()
│   ├── InventoryRepository.kt   # HTTP-Client, Fehler-Mapping
│   ├── SettingsStore.kt         # Endpoint + Secret + Design + Darstellung + Startansicht + Kartengröße
│   ├── StartView.kt             # Startansicht: Liste / Farbkarten
│   ├── ThemeDesign.kt           # Petrol & Copper / Clean Slate & Indigo / Natur / Tech & SaaS
│   └── ThemeMode.kt             # System / Hell / Dunkel
├── scan/
│   ├── SpoolIdParser.kt         # ID-Erkennung & Normalisierung
│   ├── HandwritingIdRecognizer.kt # Handschrift-Fallback (Vorlagen)
│   └── SpoolScanAnalyzer.kt     # ML Kit Barcode + OCR
└── ui/                          # Compose-Screens
    ├── ColorPickerDialog.kt     # HSV-Farbpicker
    ├── ColorCameraDialog.kt     # Farberkennung per Kamera
    └── …
apps-script/Code.gs              # Backend
tools/mock-server.ps1            # lokaler Mock für Entwicklung
```

---

## Backend einrichten (Google Apps Script)

1. Google-Sheet öffnen → **Erweiterungen → Apps Script**.
2. Inhalt von `apps-script/Code.gs` einfügen.
3. Oben in der Datei `SECRET` durch ein **eigenes, zufälliges Secret**
   (mindestens 40 Zeichen) ersetzen. Das Secret gehört **nicht** ins Git.
   Erlaubt sind alle Zeichen, weil das Secret als JSON-Feld übertragen und
   zeichengenau verglichen wird. Für kopierte Links und die URL-Schreibweise
   `?secret=…` sind Buchstaben, Ziffern und `- _ . ~` am robustesten. In der App
   erzeugt **Secret erzeugen** genau ein solches 40-stelliges Secret. Der Button
   ist nur bei leerem Feld aktiv, damit ein vorhandenes Secret nicht
   versehentlich überschrieben wird.
4. **Bereitstellen → Neue Bereitstellung → Web-App**
   - Ausführen als: **Ich**
   - Zugriff: **Jeder** (die App authentifiziert sich über das Secret)
5. Die angezeigte URL (endet auf `/exec`) in der App unter **Einstellungen**
   eintragen – zusammen mit demselben Secret.
6. Nach jeder Code-Änderung eine **neue Version** bereitstellen, sonst läuft
   weiterhin die alte Version.

Browser-Schnelltest (zeigt die Backend-Version):

```
https://script.google.com/macros/s/<DEPLOYMENT-ID>/exec?action=version&secret=<SECRET>
```

Unterstützte Aktionen: `version`, `list`, `update`, `create`, `delete`, `prepare`,
`viewConfig`, `setViewConfig`.
Die Version steht als `BACKEND_VERSION` oben im Skript und wird in jeder
Antwort mitgeliefert; die App zeigt sie beim **Verbindungstest** und nach
**Tabelle vorbereiten** an. Bei jeder funktionalen Änderung die Version
erhöhen, damit sich die bereitgestellte Fassung eindeutig prüfen lässt.

Die App prüft beim Start der aktiven, schreibbaren Tabelle, ob das Backend
mindestens die benötigte Version meldet (derzeit **1.9.1**). Ist es älter oder
meldet keine Version, erscheint ein Hinweis mit Anleitung zum Bereitstellen
einer neuen Web-App-Version. Der Verbindungstest zeigt die gefundene Version
und warnt ebenfalls bei einer veralteten Bereitstellung.

| Version | Änderungen |
| --- | --- |
| 1.9.1 | Fehler beim Ausblenden von VIEW-Spalten behoben: `hideColumns` statt `hideColumn` (erwartet eine Spaltennummer). Enthält alle Änderungen aus 1.9.0 |
| 1.9.0 | VIEW-Spalten lassen sich in der App ein- und ausblenden (`viewConfig`, `setViewConfig`); ausgeblendete Spalten bleiben im Export leer, mindestens eine Spalte bleibt sichtbar. Gesperrte Spulen werden aus VIEW herausgefiltert. Enthält die Spalte `Gesperrt` aus 1.8.2 und legt sie bei älteren Tabellen automatisch an, sobald die Tabelle gelesen oder eine Spule gesperrt wird |
| 1.8.2 | Neue Spalte `Gesperrt`: Spulen lassen sich in den Details sperren und werden in Liste und Farbkarten markiert |
| 1.8.1 | „Nächste freie ID“ vergibt wieder die kleinste freie Nummer und füllt Lücken (vorher immer höchste ID + 1) |
| 1.8.0 | Spalten `Temperatur erste Schicht (°C)`, `Trocknungstemperatur (°C)` und `Trocknungsdauer (h)` in Sheet, App und CSV |
| 1.7.0 | Preisspalte wird als Text geführt; aus „7.04“ entstandene Datumswerte werden beim Vorbereiten wieder zu „7,04“ repariert |
| 1.6.0 | Geschwindigkeiten wie Temperaturen: `normal MIN/MAX` und `schnell MIN/MAX` ersetzen die Einzelspalte `Geschwindigkeit normal`; alte Werte werden als MIN und MAX übernommen |
| 1.5.1 | Fehler beim Vorbereiten behoben, wenn das Blatt für die 31. Spalte zu schmal war; abgebrochene Vorbereitung mit bloßem Titel wird neu aufgebaut |
| 1.5.0 | Spaltenreihenfolge gestrafft: `Drucker`/`Slot` hinter `Fach`, neue Spalte `Angelegt am` vor `Getrocknet am`; Kopfzeilen und Breiten einheitlich |
| 1.4.0 | Druckerzuordnung, Slot/AMS und Trocknungsdatum in Sheet, App und CSV |
| 1.3.0 | Druckgeschwindigkeiten (erste Schicht, normal, Ironing) in Sheet, App und CSV |
| 1.2.3 | Fehler beim Prüfen ausgeblendeter Spalten behoben |
| 1.2.2 | Leseansicht wird beim Vorbereiten aktualisiert; ausgeblendete Spalten bleiben im Export leer |
| 1.2.1 | Tabelle vorbereiten übernimmt Daten aus einer bisherigen VIEW ins Datenblatt |
| 1.2.0 | Tabelle vorbereiten richtet RAW und die Leseansicht VIEW ein und blendet RAW aus |
| 1.1.0 | Füllgewicht (g), Versionsabfrage `version`, Version in jeder Antwort |

### Tabelle vorbereiten

Für ein neues, noch leeres Google-Sheet gibt es in der App je Tabelle den
Bereich **Einstellungen → Tabellen → Tabelle aufklappen → Tabelle
vorbereiten**. Er richtet den RAW/VIEW-Ablauf ein:

- **RAW** erhält den Titel „DruckWerk Filamentverwaltung“ in Zeile 1, die 38
  Spaltenüberschriften in Zeile 2 (fett, farbig, fixiert) und passende
  Spaltenbreiten. Die App liest und schreibt ausschließlich dieses Blatt.
- **VIEW** wird als Leseansicht angelegt. Titel und Kopfzeile werden
  übernommen; die Datenzeilen spiegeln RAW automatisch per Formel.
- **RAW** wird ausgeblendet, damit der Freigabe-Link direkt die Leseansicht
  zeigt.

Vorhandene Daten werden nicht verändert. Existiert bereits eine Kopfzeile mit
`Spool ID #`, ergänzt der Server bei älteren Sheets die neuen Temperatur-,
`Rest (m)`-, `Füllgewicht (g)`-, Geschwindigkeits- und `Gesperrt`-Spalten, legt
die Leseansicht an und blendet das Datenblatt aus. Stammen ältere Tabellen aus der
Zeit, in der **VIEW** selbst das Datenblatt war, übernimmt der Server die
vorhandenen Zeilen zuerst ins Datenblatt und baut **VIEW** danach neu als
Leseansicht auf.

Die Spalte `Gesperrt` wird bei älteren Tabellen zusätzlich automatisch beim
ersten Lesen bzw. beim ersten Sperren einer Spule ergänzt; VIEW wird dabei auf
die Filterformel umgestellt, sodass gesperrte Spulen herausfallen. Ein
manuelles **Tabelle vorbereiten** ist dafür nicht nötig.

Ein erneutes **Tabelle vorbereiten** aktualisiert die Leseansicht: neu
hinzugekommene Spalten werden gespiegelt, und ausgeblendete Spalten bleiben im
öffentlichen Export leer. Nach dem Ausblenden von Spalten in **VIEW** daher
einmal **Tabelle vorbereiten** ausführen. Ist das Blatt nicht leer und hat keine Kopfzeile, bricht
der Vorgang mit einer Meldung ab, statt Daten zu überschreiben. Eine bereits
vorhandene Leseansicht wird nicht überschrieben.

### VIEW-Spalten in der App

Bei **schreibbaren Tabellen** gibt es zusätzlich **Einstellungen → Tabellen →
Tabelle aufklappen → Leseansicht (VIEW) → Spalten auswählen**. Der Dialog zeigt
alle vorhandenen Spalten mit einem Schalter; abgeschaltete Spalten werden im
Blatt **VIEW** ausgeblendet und bleiben im öffentlichen CSV-Export leer.
Mindestens eine Spalte muss sichtbar bleiben.

Voraussetzung ist Backend **1.9.1** oder neuer (Aktionen `viewConfig` und
`setViewConfig`); die Backend-Version zeigt der Verbindungstest an und wird
beim Start automatisch geprüft.

Unabhängig von der Spaltenauswahl werden **gesperrte Spulen nicht in VIEW
übernommen**: Die Leseansicht filtert sie über die Spalte `Gesperrt` heraus.
Wird eine Spule gesperrt oder wieder freigegeben, aktualisiert sich VIEW
automatisch. Die schreibbare App liest weiterhin das Datenblatt und zeigt
gesperrte Spulen daher unverändert an.

Die Auswahl wird **nicht auf dem Gerät gespeichert**. Bei jedem Öffnen liest die
App den aktuellen Stand über `viewConfig` aus der Tabelle und sendet beim
Speichern nur die Liste der ausgeblendeten Spalten an `setViewConfig`. Danach
schreibt der Server die VIEW-Formeln neu. Für **Nur-Lese-Links** gibt es diese
Einstellung bewusst nicht, weil dort keine Schreibrechte bestehen; dort werden
die Spalten weiterhin im Google-Sheet ausgeblendet.

---

## App einrichten

### Variante A: in der App (empfohlen für Testgeräte)

**Einstellungen → Tabellen** öffnen → Tabelle aufklappen (oder mit **+ Neu**
eine neue anlegen) → unter **Daten** Endpoint und Secret eintragen →
**Verbindung testen** → **Speichern**.
Die Werte werden in `SharedPreferences` gespeichert und haben Vorrang vor
Build-Defaults.

### Mehrere Tabellen

Die App kann mehrere Tabellen verwalten, z. B. „Mein Lager“ und eine
Testtabelle. Jede Tabelle ist ein eigenes Profil mit Name, Web-App-URL und
Secret; genau eine Tabelle ist aktiv. Die Daten werden lokal als JSON in den
`SharedPreferences` gespeichert, das Backend bleibt unverändert.

- **Anlegen:** In den Einstellungen unter **Tabellen** auf **+ Neu** tippen. Es
  entsteht automatisch eine eindeutig benannte „Tabelle N“, die aufgeklappt
  wird. Die bisher aktive Tabelle bleibt aktiv und die sichtbare Spulenliste
  wird nicht neu geladen.
- **Bearbeiten:** Jede Tabelle ist eine aufklappbare Karte mit den Bereichen
  **Daten** (Name, Web-App-URL, Secret, Verbindung testen, Speichern),
  **Tabelle vorbereiten**, **Leseansicht (VIEW)** und **CSV**. Änderungen an einer Tabelle wirken nur
  auf diese Tabelle – die aktive Tabelle muss dafür nicht gewechselt werden.
  Ein Verbindungstest speichert die eingegebenen Werte nicht; erst
  **Speichern** übernimmt sie.
- **Wechseln:** In der Übersicht auf die Kopfzeile **„Aktueller Bestand“**
  tippen und die gewünschte Tabelle auswählen. Schreibbare Tabellen stehen in
  der Auswahl immer oben, Nur-Lese-Tabellen darunter. Die Liste wird neu
  geladen; Suche und Materialfilter werden dabei zurückgesetzt. Bei mehreren
  Tabellen zeigt die Unterzeile den Tabellennamen vor der Spulenanzahl.
- **Löschen:** In den Einstellungen auf das Papierkorb-Symbol neben der Tabelle
  tippen und bestätigen. Die Google-Tabelle selbst bleibt unverändert. Die
  letzte verbleibende Tabelle kann nicht gelöscht werden; wird die aktive
  Tabelle gelöscht, wechselt die App automatisch zur ersten verbleibenden.

Beim ersten Start nach dem Update wird die bisherige Einzelkonfiguration
automatisch als Tabelle **„Standard“** übernommen – aus den gespeicherten
Einstellungen oder, falls leer, aus `BuildConfig`.

### Nur-Lese-Links (Blatt VIEW)

Neben eigenen Tabellen mit Apps-Script kann die App auch **öffentlich
freigegebene Google-Sheets nur lesen**. So lassen sich Bestände teilen, ohne
Schreibrechte oder ein Secret weiterzugeben.

**Im Google-Sheet (Aufgabe des Erstellers):**

1. In der App **Tabelle vorbereiten** ausführen – dabei entstehen **RAW** mit
   allen Daten und **VIEW** als Leseansicht; RAW wird ausgeblendet.
2. Im Blatt **VIEW** die Spalten ausblenden, die Leser nicht sehen sollen.
3. Freigeben über **Freigeben → Jeder mit dem Link → Betrachter**.

Die App liest ausschließlich das Blatt **VIEW** über den öffentlichen
CSV-Export (`…/gviz/tq?tqx=out:csv&sheet=VIEW`). Es wird kein Apps Script und
kein Secret benötigt. Ausgeblendete Spalten bleiben in der App leer; das
Restgewicht kann direkt aus der Spalte **Rest (g)** übernommen werden.

**In der App:** **Einstellungen → Tabellen → Nur-Lese-Links → Link** antippen,
Name und Google-Sheet-Link einfügen. Mit **Link testen** prüft die App, ob das
Blatt VIEW lesbar ist. Der Eintrag erscheint danach im Tabellenwechsel mit dem
Hinweis **„Nur Lesen“**; schreibbare Tabellen tragen dort den Hinweis
**„Schreibbar“**. In solchen Tabellen sind Anlegen,
Bearbeiten, Löschen, Wiegen, Lagerort ändern, Import und Vorbereiten
ausgeblendet bzw. gesperrt; Suche, Filter, Detailansicht und CSV-Export
funktionieren weiter.

Ist die Tabelle nicht freigegeben oder fehlt das Blatt VIEW, meldet die App
das beim Laden und beim Link-Test.

### Aufbau der Einstellungen

Die Einstellungen sind in eine Übersicht mit mehreren Unterseiten gegliedert:

- **Tabellen** – oben die Einrichtung in Kurzform, darunter je Tabelle eine
  aufklappbare Karte mit **Daten** (Name, Web-App-URL, Secret, Verbindung
  testen, Speichern), **Tabelle vorbereiten**, **Leseansicht (VIEW)** und
  **CSV** (Import/Export).
  Neue Tabellen kommen über **+ Neu** dazu; Auswahl (Radio-Button) und Löschen
  sitzen in der Kopfzeile der jeweiligen Karte. Darunter folgt der Bereich
  **Nur-Lese-Links** für freigegebene Google-Sheets (Name, Link, Link testen,
  Speichern).
- **Darstellung** – Design (Petrol & Copper / Clean Slate & Indigo / Natur / Tech & SaaS), Modus
  (System/Hell/Dunkel), Schriftgröße der App (80–150 %), Startansicht
  (Liste/Farbkarten), Kartengröße für den
  Doppel-Tipp, Sortierung der Liste und Fast-leer-Schwelle.
- **Funktionen** – Wischen in Details, Einkaufsliste, Merkliste, Inventur,
  Statistik, Mehrfachauswahl, Daten prüfen, Was ist eingelegt?,
  Spool-ID-Erfassung, Scan-Vibration, Untere Leiste (Schnellzugriff unten mit
  fester Scan-Taste und vier frei belegbaren Menüplätzen; Leiste und Menüpunkte
  lassen sich separat ein- und ausblenden),
  Update-Prüfung sowie das Zusammenfassen gleicher Spulen in einer Karte mit
  Schaltern für schreibbare und Nur-Lese-Tabellen.
- **Updates** – installierte Version, manuelle Prüfung und Verweis auf die
  Release-Seite; der Schalter für die automatische Prüfung liegt zusätzlich
  unter **Funktionen**.
- **Sicherung** – alle Tabellen und Einstellungen als JSON-Datei speichern
  oder wieder einlesen.

In **Nur-Lese-Tabellen** sind die Einstellungen auf die relevanten Bereiche
reduziert: **Trocknung** entfällt, unter **Darstellung** die Fast-leer-Schwelle
und unter **Funktionen** Einkaufsliste, Statistik sowie das Zusammenfassen in
schreibbaren Tabellen. **Inventur**, **Daten prüfen** und
**Was ist eingelegt?** erscheinen im Drei-Punkte-Menü nur bei schreibbaren
Tabellen.

Die Übersicht zeigt jeweils eine kurze Zusammenfassung (z. B. aktive Tabelle,
gewähltes Design und Startansicht).

### Variante B: Build-Defaults über `local.properties`

`local.properties` im Projektstamm (nicht in Git):

```properties
endpoint=https://script.google.com/macros/s/DEINE_DEPLOYMENT_ID/exec
secret=DEIN_ZUFAELLIGES_SECRET
```

Diese Werte werden als `BuildConfig.ENDPOINT` / `BuildConfig.SECRET`
eingebaut. In der App gespeicherte Werte überschreiben sie.

### Darstellung

Unter **Einstellungen → Darstellung** lässt sich zuerst das **Design** wählen:

- **Petrol & Copper** – das bisherige Design: tiefes Petrol mit warmen
  Kupfer-Akzenten.
- **Clean Slate & Indigo** – ruhige Slate-Flächen mit Indigo-Akzenten; im
  Hellmodus sorgen Schatten für Tiefe, im Dunkelmodus hellere Kartenstufen.
  Reines Schwarz kommt nicht vor.
- **Natur** – warmes Papierweiß mit frischem Grün und Terrakotta-Akzenten;
  im Dunkelmodus warme Brauntöne statt reinem Schwarz.
- **Tech & SaaS** – kühle, leicht bläuliche Dashboard-Flächen mit Teal und
  violettem Akzent.

Darunter folgt der **Modus**, der für alle Designs gilt:

- **System** – folgt der Android-Einstellung
- **Hell**
- **Dunkel**

Die Auswahl wird in den App-Einstellungen gespeichert und gilt sofort für die
gesamte App. Die Farbpaletten liegen in
`app/src/main/java/de/druckwerk/filament/ui/theme/Theme.kt`.

### Schriftgröße

Unter **Einstellungen → Darstellung → Schriftgröße** lässt sich die Textgröße
der App unabhängig von der Systemschrift einstellen: von **80 % bis 150 %** in
5-%-Schritten, mit Vorschau. **100 %** entspricht der Systemschrift, kleinere
Werte verkleinern nur die Texte in dieser App. Die Systemeinstellung des Geräts
und alle anderen Apps bleiben unverändert. Der Wert wird auf dem Gerät
gespeichert und ist auch Teil der Sicherungsdatei.

Die Leitfarben von **Clean Slate & Indigo**:

| Fläche | Hell | Dunkel |
| --- | --- | --- |
| Hintergrund | `#F8FAFC` | `#0B0F19` |
| Karte (Surface) | `#FFFFFF` | `#111827` |
| Karte erhöht | `#F1F5F9` | `#1E293B` |
| Rahmen/Trenner | `#E2E8F0` | `#283548` |

Die Leitfarben von **Natur**:

| Fläche | Hell | Dunkel |
| --- | --- | --- |
| Hintergrund | `#FAF9F6` | `#141210` |
| Karte (Surface) | `#FFFFFF` | `#1F1C19` |
| Text | `#1C1917` | `#F5F5F4` |
| Akzent (Primär) | `#15803D` | `#4ADE80` |
| Zweitakzent | `#EA580C` | `#FB923C` |

Die Leitfarben von **Tech & SaaS**:

| Fläche | Hell | Dunkel |
| --- | --- | --- |
| Hintergrund | `#F4F6FA` | `#090D16` |
| Karte (Surface) | `#FFFFFF` | `#131B2E` |
| Text | `#0D1117` | `#F1F5F9` |
| Akzent (Primär) | `#0D9488` | `#2DD4BF` |
| Zweitakzent | `#7C3AED` | `#A78BFA` |

### Startansicht

Unter **Einstellungen → Darstellung → Startansicht** lässt sich wählen, ob die
Übersicht nach dem Öffnen als **Liste** oder als **Farbkarten** (Raster) startet. Die Auswahl
wird gespeichert und gilt beim nächsten Start; wird sie während einer Sitzung
geändert, übernimmt die bereits geöffnete Übersicht sie beim Zurückkehren.
Unabhängig davon lässt sich die Ansicht jederzeit oben rechts umschalten.

### Statistik-Karte

Über der Spulenliste sitzt eine aufklappbare **Statistik**-Karte; in der
Farbkarten-Ansicht wird sie ausgeblendet. Zugeklappt zeigt sie Anzahl,
Gesamtrest, **Lagerwert** und fast leere Spulen; aufgeklappt kommen die
Refill-Anzahl, der **Restwert**, der **durchschnittliche Preis pro Kilogramm**,
die Anzahl der **eingelegten Spulen** sowie pro Material die Spulenanzahl, das
Restgewicht und der Restwert mit einem Balken dazu. Die Kennzahlen beziehen
sich immer auf den gesamten Bestand, nicht auf die aktuelle Filterung. Ein Tipp
auf einen Materialbalken setzt den Materialfilter auf genau dieses Material
(erneut tippen hebt ihn wieder auf); eine bestehende Mehrfachauswahl wird dabei
ersetzt. Gewählte Materialien sind im Balken hervorgehoben; Spulen ohne Material
erscheinen als eigener Eintrag „Ohne Material“. Fehlt bei einzelnen Spulen der
Preis, weist ein Hinweis darauf hin, für wie viele Spulen Preise erfasst sind.

Der **Lagerwert** ist die Summe der eingetragenen Kaufpreise. Der **Restwert**
rechnet den Preis anteilig über das Restgewicht am Füllgewicht (ohne
Füllgewicht: 1000 g). Der **Ø €/kg** ergibt sich aus allen Spulen mit Preis und
Füllgewicht.

Unter **Einstellungen → Funktionen → Statistik** lässt sich die Karte mit
einem Schalter ganz ausblenden; die Einstellung wird gespeichert.

### Trocknungs-Erinnerung

Ist in den Spulendetails ein **Getrocknet am**-Datum erfasst, erinnert die App
nach einem materialabhängigen Intervall an das nächste Trocknen. Fällige
Spulen tragen ein Trockner-Symbol als Badge in Liste und Farbkarten; der Chip
**Trocknen (N)** filtert auf sie. Ohne erfasstes Datum gilt eine Spule nicht
als fällig (Status „Nicht erfasst“).

Die Standardintervalle sind PLA 120, PETG 60, TPU 30, ABS 60, ASA 60, PC 30,
PVA 14, Nylon (PA) 14 und Sonstige 90 Tage. Unter **Einstellungen → Trocknung** lassen sie sich ändern,
die Erinnerung abschalten und die **Liste der fälligen Spulen** öffnen (Tipp
auf eine Zeile führt zu den Details). In den Details setzt das Trockner-Symbol
in der Ecke der Trocknungs-Karte nach der Kontrollfrage „Trocknung eintragen?“
das Datum auf den aktuellen Tag.

### Druckerzuordnung

In den Details oder im Bearbeitungsformular lässt sich je Spule ein **Drucker**
und ein **Slot/AMS** hinterlegen. Die Übersicht **Drei-Punkte-Menü → Was ist
eingelegt?** gruppiert alle zugeordneten Spulen nach Drucker und zeigt Slot,
Restgewicht und Farbe. Beim Wiegen einer eingelegten Spule weist der Dialog
darauf hin, dass die Spule aktuell in einem Drucker steckt. Der Menüeintrag
lässt sich unter **Einstellungen → Funktionen** ausblenden; in Nur-Lese-Tabellen
ist er nicht sichtbar.

### Anlage-Datum

Beim Anlegen einer Spule setzt die App **Angelegt am** automatisch auf heute;
im Dialog „Neue Spule“ gibt es dafür kein Eingabefeld. Wird eine Spule
kopiert, übernimmt die Kopie das Anlagedatum der Vorlage nicht, sondern erhält
ebenfalls das heutige Datum. Ist bei einer vorhandenen Spule bereits ein
Anlagedatum gespeichert, wird es beim Bearbeiten nur noch angezeigt und kann
nicht mehr geändert werden. In den Details steht es als zentrierte Zeile ganz
unten („Angelegt am 29.10.2026“). Bei älteren Spulen ohne Datum entfällt die
Zeile.

### Rückgängig beim Löschen

Nach dem Löschen einer Spule erscheint unten eine Snackbar mit **Rückgängig**.
Ein Tipp legt die Zeile mit derselben ID und allen Feldern neu an. Die Aktion
gilt nur für die aktive Tabelle und nur solange die Snackbar sichtbar ist.

### Farbkarten-Größe

Unter **Einstellungen → Darstellung → Farbkarten** lässt sich mit einem Regler
festlegen, auf welche Kartengröße ein **Doppel-Tipp** in der Farbkarten-Ansicht
zurücksetzt (2–8 Karten pro Zeile, Standard 5). Die Einstellung wird gespeichert
und gilt sofort; der Zwei-Finger-Zoom funktioniert unabhängig davon weiter.

### Listen-Sortierung

Unter **Einstellungen → Darstellung → Liste** lässt sich die Reihenfolge der
Listenansicht wählen:

- **Spool-ID** – natürliche Reihenfolge wie im Sheet (Standard)
- **Restgewicht** – die leersten Spulen zuerst
- **Name** – alphabetisch nach Material und Farbe

Die Auswahl wird gespeichert und gilt sofort.

### Wischen in den Details

In den Spulendetails wechselt **Wischen nach links/rechts** zur nächsten bzw.
vorherigen Spule – aber nur innerhalb derselben **Materialgruppe** (z. B.
„PETG Matt HS“). Die Reihenfolge entspricht der Farbkachel-Übersicht: erst nach
Farbton, dann nach Farbname und ID. Am Anfang und Ende der Gruppe passiert
nichts. Die Position unter dem Kopf (z. B. „4 von 15“) bezieht sich ebenfalls
nur auf diese Gruppe; Spulen ohne Material bilden gemeinsam die Gruppe „Ohne
Material“.

Unter **Einstellungen → Funktionen → Wischen in Details** lässt sich die
Geste mit einem Schalter komplett deaktivieren. Dann verschwindet auch die
Positionsanzeige; die Einstellung wird gespeichert.

### Fast-leer-Schwelle

Unter **Einstellungen → Darstellung → Fast leer** lässt sich wählen, ab welchem
Restanteil des Füllgewichts eine Spule als fast leer gilt (10 %, 20 % oder
30 %, Standard 20 %). Die Schwelle wirkt auf den **Fast-leer**-Filter und auf
die Einkaufsliste. Fehlt das Füllgewicht, rechnet die App weiterhin mit 1000 g.

### Materialfilter

Unter der Suchzeile filtern Chips den Bestand nach **Material**. Ein **Tipp**
auf einen Chip zeigt nur dieses Material, ein erneuter Tipp hebt den Filter
wieder auf. Für die **Mehrfachauswahl** einen Chip **lange drücken** (kurze
Vibration): Das Material wird der Auswahl hinzugefügt, ein weiteres langes
Drücken entfernt es wieder. So lassen sich z. B. PETG und ABS+ gemeinsam
anzeigen. Der Chip **Alle** setzt den Materialfilter zurück; die Statistik-Karte
hebt alle gewählten Materialien hervor. Beim Wechsel der Tabelle wird die
Auswahl – wie Suche und Fast-leer-Filter – zurückgesetzt.

### Drei-Punkte-Menü

Das Symbol mit den **drei Punkten** oben rechts bündelt die Hauptbereiche:
**Einkaufsliste**, **Merkzettel**, **Globale Suche**, **Inventur**,
**Daten prüfen**, **Was ist eingelegt?** und **Einstellungen**. Einträge, deren
Funktion unter Einstellungen → Funktionen deaktiviert ist oder die eine
schreibbare Tabelle voraussetzen, werden ausgeblendet. Bleibt nur
**Einstellungen** übrig, zeigt die Kopfzeile wieder das **Zahnrad**, das die
Einstellungen direkt öffnet.

### Schnellzugriff unten

Am unteren Rand liegt eine schwebende **Glasleiste** mit einer festen runden,
deckenden **Scan-Taste in der Mitte**. Links und rechts davon stehen je zwei
frei belegbare Plätze; leere Plätze bleiben als Abstand erhalten, damit die
Scan-Taste mittig bleibt. Die schmale Leiste liegt über dem Inhalt, der bis
unter das transluzente Glas durchscheint; scrollbare Seiten halten unten genug
Platz für die Leiste frei. Sie erscheint auf der Bestandsübersicht, der
Einkaufsliste, dem Merkzettel, der Globalen Suche, der Inventur,
„Daten prüfen“ und „Was ist eingelegt?“. Auf der Einstellungen-Übersicht,
Detail-, Bearbeiten-, Scan- und den übrigen Einstellungs-Unterseiten ist sie
ausgeblendet.

Belegbar sind **Bestand**, **Einkaufsliste**, **Merkzettel**, **Globale Suche**,
**Inventur**, **Daten prüfen**, **Was ist eingelegt?**, **Einstellungen**,
**Aktualisieren** (lädt den Bestand neu) oder **Leer**; der Standard sind
Bestand und Einkaufsliste links sowie Globale Suche und Einstellungen rechts.
Die Belegung wählt man unter **Einstellungen → Funktionen → Untere Leiste**
(Links außen, Links innen, Rechts innen, Rechts außen). Wird
ein bereits belegter Menüpunkt erneut gewählt, tauschen die beiden Plätze. Die
zur aktuellen Seite gehörende Taste ist farbig hervorgehoben. Menüpunkte, deren
Funktion abgeschaltet ist oder die eine schreibbare Tabelle voraussetzen, werden
nicht angeboten bzw. ausgeblendet.

Ist die Leiste eingeschaltet, entfällt auf der Bestandsübersicht der bisherige
runde **Scan-Button** oben; die Scan-Taste sitzt stattdessen fest in der unteren
Leiste (in Nur-Lese-Tabellen mit derselben Tabellenauswahl wie bisher). In der
Karte **Untere Leiste** schaltet **Schnellzugriff unten** die Leiste ab; dann
erscheint der bisherige Scan-Button wieder. Mit **Menüpunkte anzeigen** werden
die vier Menüplätze ausgeblendet, sodass nur die Scan-Taste sichtbar bleibt.
Mit **Drei-Punkte-Menü ersetzen** entfallen die in der unteren Leiste belegten
Menüpunkte im Drei-Punkte-Menü der Bestandsübersicht; nicht belegte Menüpunkte
bleiben dort erreichbar. Die Einstellungen und die Belegung sind in der
**Sicherung** enthalten.

### Globale Suche

Der Eintrag **Globale Suche** durchsucht **mehrere Tabellen gleichzeitig**;
alternativ lässt sich die Suche per **langem Drücken auf die Suchzeile** der
Übersicht öffnen. Oben werden die bereiten Tabellen als Chips aufgelistet und
lassen sich **mehrfach auswählen** („Alle“/„Keine“); die aktive Tabelle ist
zunächst vorausgewählt. Die Suche verwendet dieselben Begriffe und dieselbe
UND-Verknüpfung wie die Bestandssuche (ID, Material, Hersteller, Farbe, Ort,
Notiz, `refill`/`ohne`). **Gesperrte Spulen erscheinen nicht in den Treffern.**
Die Treffer werden nach Tabelle gruppiert als Karten mit **Tabellenname** und
Restgewicht angezeigt. Ein Tipp öffnet die Spulendetails; die Übersicht behält
dabei ihre ursprüngliche Tabelle. Ein **Aktualisieren**-Symbol lädt die
ausgewählten Tabellen neu; Ladefehler werden je Tabelle genannt. Der Menüeintrag
lässt sich unter **Einstellungen → Funktionen → Globale Suche** ausblenden.
Die Funktion steht erst ab **mindestens zwei Tabellen** zur Verfügung; mit nur
einer Tabelle ist der Schalter deaktiviert und der Eintrag wird nicht angeboten.

### Einkaufsliste

Der Eintrag **Einkaufsliste** im Drei-Punkte-Menü öffnet die Einkaufsliste als
eigene Ansicht. Sie zeigt die fast leeren Sorten mit Hersteller, Artikelnummer,
Füllgewicht und Lagerort; identische Sorten mit noch vorhandenem Restbestand
werden übersprungen. Jeder Eintrag hat ein **Häkchen**: erledigte Einträge
rutschen nach unten und werden durchgestrichen. Die Häkchen bleiben lokal je
Tabelle gespeichert. Geteilt werden nur die offenen Einträge; das
**Zurücksetzen**-Symbol löscht alle Häkchen nach einer Bestätigung. Ein Tipp
auf einen Eintrag öffnet die Spulendetails.

Wichtig: Die Einkaufsliste bezieht sich immer auf den gesamten Bestand, nicht
auf die gerade aktive Suche oder Materialfilterung.

Unter **Einstellungen → Funktionen → Einkaufsliste** lässt sich die Funktion
komplett ausblenden. Dann verschwinden der Menüeintrag **Einkaufsliste** und
der **Teilen**-Button für die Einkaufsliste; der Bestand selbst bleibt
unverändert.

### Gewicht und Schnelländerung

Das **Gewicht erfassen**-Symbol in der Gewichte-Karte der Spulendetails öffnet
einen Dialog, der **nur das Gewicht** ändert (Messwert, bei Refills zusätzlich
die Leerspule). Lagerort und weitere Aktionen bleiben außen vor.

An den anderen Stellen – langes Drücken auf eine Spulen- oder Farbkarte sowie
der Wiege-Einstieg aus dem Scan – öffnet sich die **Schnelländerung**. Sie
enthält zusätzlich den **Lagerort** (Ort, Regal, Fach) direkt bearbeitbar und
rechts neben der Spulen-Info die Symbole für **Merkliste** und **Sperre**. Der Dialog heißt dort bewusst
„Schnelländerung“, weil er mehr als nur das Gewicht erfasst.

### Merkliste

Der Eintrag **Merkzettel** im Drei-Punkte-Menü öffnet die Merkliste als eigene
Ansicht.
Sie sammelt Spulen für anstehende Projekte in der Reihenfolge, in der sie
hinzugefügt wurden. Jeder Eintrag zeigt Farbe, Name, Spool-ID, Lagerort und
das **Restgewicht** hervorgehoben; ein Tipp öffnet die Spulendetails, das
Lesezeichen entfernt den Eintrag wieder. Gesperrte Spulen sind mit einem
**roten Rahmen** und einem roten Schloss markiert. Das **Papierkorb**-Symbol
leert die Liste nach einer Bestätigung.

Hinzugefügt wird eine Spule über das **Lesezeichen** in den Spulendetails
(links neben dem Schloss) oder rechts neben der Spulen-Info im Dialog
**„Schnelländerung“**.
Das Lesezeichen ist auch in Nur-Lese-Tabellen verfügbar, weil die Merkliste
rein lokal bleibt. Ist die Spule **gesperrt**, erscheint beim Hinzufügen ein
Hinweis mit der hinterlegten Notiz; der Eintrag landet trotzdem auf der Liste.

Einkaufsliste und Merkzettel erscheinen getrennt im Drei-Punkte-Menü, sofern
die jeweilige Funktion aktiv ist. Unter
**Einstellungen → Funktionen → Merkliste** lässt sich die Funktion ausblenden;
die gespeicherten Einträge bleiben dabei erhalten.

Wichtig: Die Merkliste wird **nur lokal auf dem Gerät** je Tabelle gespeichert.
Sie ändert weder die Tabelle noch den CSV-Export und wird nicht mit dem
Backend synchronisiert. Einträge gelöschter Spulen werden in der Ansicht
einfach ausgeblendet.

### Gleiche Spulen zusammenfassen

Spulen mit demselben **Material**, **Hersteller**, derselben **Farbe** und
demselben **HEX-Wert** (Groß-/Kleinschreibung, `#`-Präfix und Leerzeichen
zählen nicht) erscheinen in der Liste als **eine Zeile** und in den Farbkarten
als **eine Karte** mit **×N**-Zähler. Das Restgewicht wird summiert, der
Füllstandsbalken bezieht sich auf die Summe der Füllgewichte. Ein Tipp auf eine
Gruppe öffnet die Auswahl aller gleichen Spulen; ein langer Druck zum Wiegen
ist nur bei einzelnen Spulen möglich.

Unter **Einstellungen → Funktionen** lässt sich das Zusammenfassen in der
Karte **Gleiche Spulen** mit zwei Schaltern getrennt abschalten:

- **Schreibbare Tabellen** – eigene Tabellen mit Apps-Script-Web-App.
- **Nur-Lese-Tabellen** – freigegebene Google-Sheets ohne Schreibzugriff.

Spulen ohne Material, Hersteller, Farbe und HEX-Wert bleiben immer einzeln.

### Sperren

In den Spulendetails sitzt oben rechts in der Kopfkarte ein dezentes Schloss-Symbol: Ein
Tipp auf das offene Schloss sperrt die Spule, ein Tipp auf das geschlossene
rote Schloss hebt die Sperre wieder auf. In Nur-Lese-Tabellen ist das Schloss nur
sichtbar, wenn die Spule gesperrt ist.

Gesperrte Spulen tragen in der Listenansicht ein rotes Schloss-Symbol neben dem Namen
und in den Farbkarten ein rotes Schloss-Badge. Der Status liegt in der Sheet-Spalte
`Gesperrt` und wird beim CSV-Export als `Ja`/`Nein` mitgeführt. Gesperrte Spulen
lassen sich weiterhin öffnen, wiegen und bearbeiten – die Sperre ist eine
sichtbare Markierung.

Wird eine gesperrte Spule **gescannt** oder auf die **Merkliste** gesetzt,
erscheint ein Hinweis „Spule gesperrt“ mit Spool-ID und dem hinterlegten
**Notiztext**. So bleibt die Begründung der Sperre direkt sichtbar; die
Aktion selbst wird nicht blockiert.

### Notizen

Die **Notizen**-Karte in den Spulendetails hat ein Stift-Symbol. Ein Tipp
öffnet einen Dialog im Liquid-Glass-Stil; die Notiz wird direkt in der Tabelle
gespeichert. In Nur-Lese-Tabellen erscheint das Stift-Symbol nicht.

### Update-Prüfung

Unter **Einstellungen → Updates** steht die installierte Version. Mit **Jetzt
prüfen** fragt die App die neueste Veröffentlichung des GitHub-Repositories ab
(`releases/latest`). Ist eine neuere Version verfügbar, zeigt sie Version,
Versionshinweise und einen Button, der die APK bzw. die Release-Seite im
Browser öffnet. Ein In-App-Installer ist bewusst nicht enthalten.

Zusätzlich prüft die App beim Start **höchstens einmal pro Tag** automatisch
und meldet ein gefundenes Update über eine **längere Snackbar** (rund zehn
Sekunden) mit farbigem Rahmen und der Aktion **Anzeigen**, die direkt zur
Update-Seite führt. Der Zeitpunkt der letzten Prüfung wird lokal gespeichert. Unter **Einstellungen →
Funktionen → Automatische Update-Prüfung** (oder direkt auf der Update-Seite)
lässt sich **nur die automatische Prüfung** abschalten. Die manuelle Prüfung
über **Einstellungen → Updates** bleibt immer möglich.

> **Hinweis:** Die Prüfung liest die öffentliche GitHub-API ohne Token. Das
> Repository ist öffentlich, daher funktioniert sie ohne weitere Einrichtung.
> Ohne Internet oder bei deaktivierter automatischer Prüfung passiert beim Start
> nichts; manuell lässt sich die Prüfung weiterhin auslösen.

### Sicherung

Unter **Einstellungen → Sicherung** lassen sich alle Tabellen (inklusive
Endpoint und Secret) sowie Design, Modus, Startansicht, Kartengröße,
Listen-Sortierung, Statistik-Sichtbarkeit, Wisch-Navigation,
Einkaufslisten-Sichtbarkeit, das Zusammenfassen gleicher Spulen, die
Update-Prüfung und die Fast-leer-Schwelle als JSON-Datei
speichern. Beim Einlesen werden die aktuellen Einstellungen nach einer
Bestätigung ersetzt.
Das ist besonders beim Wechsel zwischen Debug- und Release-APK hilfreich, weil
unterschiedliche Signaturen eine Neuinstallation mit Datenverlust erzwingen.

> **Hinweis:** Die Secrets stehen im Klartext in der Sicherungsdatei. Die Datei
> deshalb nicht weitergeben und sicher ablegen.

Auf der Einstellungsseite steht oben zentriert das NextLayerLines/DruckWerk-Logo.
Es wird passend zum gewählten Design und Modus eingefärbt: bei **Petrol &
Copper** dunkles Petrol bzw. Mint, bei **Clean Slate & Indigo** Indigo, bei
**Natur** Grün und bei **Tech & SaaS** Teal. Die
Datei liegt unter `app/src/main/res/drawable-nodpi/logo_nextlayer.webp` und
kann durch ein anderes transparentes WebP/PNG ersetzt werden.

Beim App-Start zeigt die App mindestens eine Sekunde lang einen vollflächigen
Ladebildschirm mit dem großen NextLayerLines-/DruckWerk-Logo, einem dezenten
Farbschein in der Akzentfarbe des Designs und der Version darunter. Ohne
lokalen Zwischenstand bleibt das Logo sichtbar, bis die Spulenliste zum ersten
Mal geladen wurde – auch wenn das Laden fehlschlägt. Die Datei liegt unter
`app/src/main/res/drawable-nodpi/logo_loading.webp`; ihr transparenter Kanal
dient als Maske und wird mit der Primärfarbe des Designs eingefärbt – eigene
Bildvarianten pro Design sind deshalb nicht nötig.

Der zuletzt erfolgreich geladene Bestand wird je Tabelle lokal gespeichert
(ohne Zugangsdaten). Bei weiteren Starts erscheint er nach dem Ladebildschirm
sofort, während im Hintergrund frisch geladen wird (schmaler
Fortschrittsbalken). Schlägt das Laden fehl, bleibt der gespeicherte Bestand
mit Fehlermeldung sichtbar. Beim Start über eine App-Verknüpfung entfällt der
Ladebildschirm, damit die gewählte Aktion sofort erscheint.

Besteht keine Internetverbindung, zeigt die App einen Hinweis im Glas-Design
und öffnet die zwischengespeicherte Tabelle nur lesend (Badge „Nur Lesen“ im
Bestand). Änderungen, Anlegen, Löschen, Scannen und Wiegen sind dann gesperrt.
Sobald die Verbindung wieder verfügbar ist, lädt die App den Bestand
automatisch neu und gibt die Tabelle wieder zum Bearbeiten frei; alternativ
lässt sich die Verbindung im Hinweis oder über „Aktualisieren“ erneut prüfen.

Unter dem großen Logo steht zentriert die Version (z. B. `Version 1.2.1 · Build 5`); bei
Debug-Builds kommt `Debug` und der kurze Commit-Hash hinzu, bei uncommitteten
Änderungen mit `-dirty` (z. B. `Version 1.2.1 · Build 5 · Debug · e96ea89-dirty`).

### Farbpicker

Beim Anlegen oder Bearbeiten einer Spule öffnet das Paletten-Symbol neben dem
Feld **Farbe HEX** einen Farbpicker mit:

- Umschalter **Einfarbig / Verlauf / Marmor**
- Sättigungs-/Helligkeitsfläche und Farbtonregler
- **Deckkraft-Regler** für transparente Filamente; die Vorschau zeigt ein
  Schachbrett hinter halbtransparenten Farben
- im Verlaufsmodus **zwei oder drei Farbstopps** (Hinzufügen/Entfernen über
  die Symbole); der Picker bearbeitet immer den ausgewählten Stopp
- im Marmormodus **Grund- und Akzentfarbe** sowie ein **Regler für die
  Akzentstärke** (0–100 %); Vorschau und Farbkarten zeigen ein feines, aus der
  Akzentfarbe aufgebautes Sprenkelmuster, dessen Dichte und Deckkraft mit der
  Stärke zunehmen
- 16 Schnellauswahl-Farben für gängige Filamente, 8 pro Reihe über die volle
  Breite
- kein Hex-Textfeld; der Wert wird direkt aus Fläche und Regler übernommen

Eine deckende Einzelfarbe wird als `#RRGGBB` gespeichert, mit Transparenz als
`#AARRGGBB`. Ein Verlauf steht als zwei oder drei HEX-Werte im selben Feld,
getrennt durch Komma (z. B. `#F8DE00, #1976D2`); das Feld akzeptiert auch
Semikolon, Schrägstrich oder Leerzeichen als Trenner. Marmor wird als
`marmor:#Grundfarbe, #Akzentfarbe@Stärke` gespeichert (z. B.
`marmor:#F5F5F5, #333333@50`); die Stärke ist eine Prozentzahl von 0 bis 100,
ohne Angabe gilt 50. Farbkarten, Farbkreise und die Detailansicht zeigen
Verlauf, Marmor und Transparenz passend an; bei Transparenz erscheint ein
Schachbrett. Der Farbname im Feld **Farbe** bleibt davon unabhängig und kann
weiterhin frei eingegeben werden. Rechts neben dem Feld **Farbe HEX** zeigt ein
Farbkreis die gewählte Farbe in der Höhe des Textfelds; das Paletten-Symbol im
Feld öffnet den Farbpicker.

Die Dialoge der App nutzen die verfügbare Bildschirmbreite und halten nur einen
schmalen Rand frei; auf sehr schmalen Displays stehen Aktionsbuttons wie
**Weiter bearbeiten** und **Verwerfen** untereinander, damit ihre Beschriftung
nicht umbricht.

### Farbe mit der Kamera erkennen

Neben dem Paletten-Symbol öffnet ein Kamera-Symbol die **Farberkennung**:

- Die Live-Vorschau zeigt in der Bildmitte eine runde Zielmarke.
- Die App mittelt die Farbe innerhalb der Marke und blendet die hellsten und
  dunkelsten 15 % aus, damit Glanzlichter und Schatten das Ergebnis nicht
  verfälschen.
- Der erkannte HEX-Wert erscheint unter der Vorschau und wird mit
  **Übernehmen** ins Feld **Farbe HEX** geschrieben.
- Die Taschenlampe lässt sich oben rechts einschalten; ohne
  Kamera-Berechtigung verweist der Dialog auf die Android-Einstellungen.
- Es werden keine Bilder gespeichert oder übertragen.

### App-Verknüpfungen

Langes Drücken auf das App-Icon zeigt zwei Schnellaktionen:

- **Neue Spule** – öffnet direkt das Formular zum Anlegen.
- **Scannen** – öffnet direkt die Scan-Ansicht.

Die Verknüpfungen liegen statisch in `app/src/main/res/xml/shortcuts.xml` und
sind über `android.app.shortcuts` im Manifest registriert. Sie starten
`MainActivity` mit den Aktionen `de.druckwerk.filament.action.NEW_SPOOL` bzw.
`de.druckwerk.filament.action.SCAN`. Ist genau **eine schreibbare Tabelle**
eingerichtet, ist die Aktion beim Kaltstart direkt das Startziel: Die App
öffnet sofort das Anlege-Formular bzw. die Scan-Ansicht, ohne vorher die
Übersicht (und ohne Logo-Ladebildschirm) zu zeigen. Bei **mehreren schreibbaren
Tabellen** erscheint zuerst die Übersicht mit der Frage, in welche Tabelle die
neue bzw. gescannte Spule gehört – dieselbe Auswahl kommt auch beim Start über
einen NFC-Tag. Zurück führt von dort zur Übersicht. Trifft eine Aktion ein,
während die App bereits läuft, wird sie ebenso behandelt.

---

## Scannen

Die Scan-Ansicht nutzt CameraX und analysiert Bilder mit ML Kit:

- **Barcode-Scanner** für gedruckte Codes (z. B. QR, Code 128, Code 39, Code 93, Data Matrix, EAN-13 und Aztec).
- **Texterkennung (OCR)** für gedruckte oder handgeschriebene IDs.

Es zählen **nur Treffer innerhalb des sichtbaren Scan-Rahmens**. Die App
rechnet den Rahmen über die tatsächliche Vorschaugröße in Bildkoordinaten um,
damit auch bei zugeschnittenem Kamerabild nichts außerhalb des Rahmens erkannt
wird. Für die Texterkennung wird der Rahmen ausgeschnitten, aufgerichtet, auf
mindestens 1280 Pixel vergrößert und in Graustufen mit erhöhtem Kontrast
umgewandelt. Zusätzlich läuft ein zweiter Durchlauf mit großzügigerem Ausschnitt
für große Handschrift sowie bei Bedarf ein invertierter Durchlauf für helle
Schrift auf dunklem Untergrund. Eine ID wird erst gemeldet, wenn sie innerhalb
von rund 1,6 Sekunden mehrfach gelesen wurde. So lösen einzelne unscharfe Bilder
keinen Treffer aus, und leicht abweichende OCR-Ergebnisse verhindern die
Erkennung nicht.

Reicht die OCR nicht – ML Kit übersieht z. B. eine gekreuzte Handschrift-7 und
liest nur `1Dooo` –, läuft als Fallback eine eigene, offline auf dem Gerät
arbeitende Handschrift-Erkennung: Die Tinte wird in einzelne Zeichen zerlegt,
dünne waagerechte Striche (etwa der Querstrich einer 7) werden dem Zeichen
zugeordnet, in dem sie enden, und jedes Zeichen wird mit Ziffern-Vorlagen
verglichen (Druckbuchstaben, Schreibschrift, gezeichnete 7-Varianten – auch
mit fast senkrechtem Stiel und tiefem Querstrich – sowie offene
Handschrift-0en, bei denen der Stift den Kreis nicht ganz schließt). Das
Ergebnis wird direkt gegen die vorhandene Tabelle geprüft; ein festes
„ID"-Präfix wird nicht vorausgesetzt. Nur IDs, die dort vorkommen, werden
gemeldet – so entsteht aus einem Fehllesen kein falscher neuer Spool. Es
werden keine Daten an einen Server geschickt.

Erkannt werden IDs mit Präfix `ID`, z. B.:

| Eingabe | Ergebnis |
| --- | --- |
| `ID0001` | `ID0001` |
| `ID 0001` | `ID0001` |
| `id0001` | `ID0001` |
| `IDOOO1` (OCR: O statt 0) | `ID0001` |
| `1D0001` (OCR: 1 statt I) | `ID0001` |
| `IDOOOT` (OCR: T statt 7) | `ID0007` |
| `ID 1` (kurz) | `ID0001` |
| `0007` (ohne Präfix, vorhandene ID) | `ID0007` |
| `IDOOOV` (unklares Zeichen, passt eindeutig) | `ID0007` |
| `ID000` / `ID0000` | (verworfen) |
| Barcode `0001` | `ID0001` |
| Manuell `12` | `ID0012` |

Häufige OCR-Verwechslungen (O/0, I/1, L/1, S/5, B/8, Z/2, G/6, T/7) werden
korrigiert. Bleibt ein Zeichen unklar, wird es nur dann zur Ziffer, wenn genau
eine vorhandene ID passt. Eine ID aus lauter Nullen (`ID0000`) gilt als
ungültig und wird nie gemeldet. Reine Zahlen ohne ID-Präfix werden im OCR-Text
nur übernommen, wenn sie einer vorhandenen ID entsprechen – so gehen
Temperaturen und Gewichte nicht als ID durch. Bei Barcodes sind reine
Ziffernfolgen erlaubt.

Ein erkannter Treffer wird **nicht sofort** übernommen, sondern als Karte
angezeigt. Dort stehen **Öffnen** (bzw. **Neu anlegen**), ein Button mit
**Scan-Symbol** zum Weiterscannen und – bei vorhandenen Spulen – **Gewicht
erfassen** bereit. Ist die gescannte ID unbekannt und wird **Neu anlegen**
gewählt, fragt die App, ob die **eingegebene ID** oder die **nächste freie ID**
verwendet werden soll. Schlägt die Erkennung fehl, kann die ID über **Manuell
eingeben** eingegeben werden; das Feld öffnet direkt die Nummerntastatur.

**Berechtigung:** Die App fragt beim ersten Öffnen der Scan-Ansicht nach der
Kamera-Berechtigung. Ohne Berechtigung bleibt die manuelle Eingabe nutzbar.

---

## Build & Installation

Voraussetzungen: JDK 17, Android SDK 35, USB-Debugging am Gerät.

```powershell
# Debug-APK bauen
.\gradlew.bat assembleDebug

# Unit-Tests
.\gradlew.bat testDebugUnitTest

# Auf verbundenes Gerät installieren
adb install -r app\build\outputs\apk\debug\app-debug.apk
```

APK-Pfad: `app\build\outputs\apk\debug\app-debug.apk`

### Release-APK signieren

Der Release-Build wird mit einem eigenen Schlüssel signiert. Die Dateien dafür
liegen nur lokal und sind nicht im Git:

- `keystore/druckwerk-release.jks` – der Signing-Key (unbedingt sichern!)
- `keystore.properties` – Pfad, Alias und Passwörter

```powershell
# Signierte Release-APK bauen
.\gradlew.bat assembleRelease
```

APK-Pfad: `app\build\outputs\apk\release\app-release.apk`

Fehlt `keystore.properties`, baut Gradle die Release-APK ohne eigene Signatur.
Der Key muss zusammen mit den Passwörtern aufbewahrt werden: Nur damit lassen
sich spätere Updates über die bereits installierte App legen. Die Debug- und
die Release-APK haben unterschiedliche Signaturen – ein Wechsel auf dem Gerät
erfordert einmalig eine Neuinstallation (App-Daten vorher sichern).


---

## Lokaler Mock-Server (Entwicklung)

`tools/mock-server.ps1` simuliert das Apps-Script-Backend mit Beispieldaten.
Kein Internetzugang nötig, das echte Sheet bleibt unberührt.

```powershell
# Terminal 1: Mock starten (Port 8080, Secret "testsecret")
powershell -ExecutionPolicy Bypass -File tools\mock-server.ps1

# Leere Tabelle simulieren (für "Tabelle vorbereiten")
powershell -ExecutionPolicy Bypass -File tools\mock-server.ps1 -Port 8081 -Empty

# Terminal 2: Port aufs Gerät weiterleiten und App installieren
adb reverse tcp:8080 tcp:8080
adb install -r app\build\outputs\apk\debug\app-debug.apk
```

In der App unter **Einstellungen**:

- Endpoint: `http://127.0.0.1:8080/exec`
- Secret: `testsecret`

Der Debug-Build erlaubt unverschlüsseltes HTTP **nur** für lokale Adressen
(`app/src/debug/AndroidManifest.xml`). Der Release-Build bleibt HTTPS-only.

---

## Sicherheit

- Das Secret wird serverseitig geprüft und liegt **nicht** im Repository.
- Schreibzugriffe laufen über `LockService`, damit parallele Änderungen nicht
  zu Datenverlust führen.
- Die Web-App ist öffentlich erreichbar; der Schutz besteht ausschließlich aus
  dem Secret. Es sollte lang und zufällig sein und nicht geteilt werden.
- Das Secret liegt auf dem Gerät in `SharedPreferences` (nicht verschlüsselt).
  Für höhere Anforderungen wäre `EncryptedSharedPreferences` sinnvoll.
- Das Sheet sollte nach der Einrichtung **nicht mehr für „Jeder mit dem Link“
  freigegeben** sein. Die Web-App läuft mit den Rechten des bereitstellenden
  Kontos; andere Personen brauchen keinen direkten Sheet-Zugriff.

---

## Tests

```powershell
.\gradlew.bat testDebugUnitTest
```

Getestet werden über 220 Unit-Tests: `SpoolIdParser` (ID-Erkennung, OCR-Verwechslungen,
kurze und präfixlose IDs, Platzhalter-Auflösung, verworfene `ID0000`), die
Scan-Geometrie (Rahmen-Ausschnitt und Rotation), die Zeichensegmentierung
(Querstrich, mehrteilige Zeichen) und die Auswahl der Handschrift-ID gegen die
vorhandene Tabelle (`HandwritingIdRecognizer`),
CSV-Import inklusive Druckgeschwindigkeiten, Farbnamen-Suche, Farbkarten-Zoom,
Farbverlauf-Sortierung, Füllgewicht-Vorschlag, Preisformatierung,
HEX-Farben mit Transparenz, Verläufen und Marmor,
Gewichts-Plausibilität, Fast-leer-Erkennung samt Einkaufsliste und
Einkaufslisten-Schlüsseln, Statistik-Kennzahlen, Mehrbegriff-Suche,
Materialgruppen-Paging, das Zusammenfassen gleicher Spulen,
Formatierung sowie `matchKnownMaterial` (Übernahme der vorhandenen
Material-Schreibweise).

---

## Troubleshooting

### `{"ok":false,"error":"unauthorized"}`

Das in der App gespeicherte Secret stimmt nicht mit `SECRET` im Apps Script
überein. Ursache ist meist eine Änderung des Secrets nach der App-Einrichtung
oder eine veraltete Bereitstellung.

1. Aktuelles `SECRET` im Apps Script prüfen.
2. Denselben Wert in der App unter **Einstellungen** eintragen.
3. Bei Code-Änderungen eine **neue Bereitstellung** erzeugen.

### „Die Tabelle ist gerade belegt“

Das Apps Script bearbeitet Anfragen nacheinander (Sperre per `LockService`).
Antwortet es mit `busy`, hat eine andere Anfrage die Sperre länger als
20 Sekunden gehalten – etwa bei mehreren Geräten gleichzeitig, einem laufenden
Import oder Vorbereitungslauf oder einer hängenden Anfrage. Kurz warten und
erneut versuchen; bei mehreren Geräten nacheinander arbeiten. Hilft das nicht,
im Apps-Script-Editor unter **Ausführungen** prüfen, ob ein Lauf hängt. Ein
Neustart des Handys ist dafür nicht nötig.

### `{"ok":false,"error":"secret not configured"}`

`SECRET` steht noch auf dem Platzhalter. Eigenes Secret setzen und neu
bereitstellen.

### „Das Blatt ist nicht leer“ beim Vorbereiten

Der Assistent schreibt nur in ein vollständig leeres Blatt. Entweder ein neues
Blatt anlegen und `SHEET_NAME` im Apps Script darauf setzen, oder die Kopfzeile
manuell in Zeile 2 eintragen. Vorhandene Inhalte werden bewusst nicht
überschrieben.

### Leere Felder / Deserialisierungsfehler

Leere Sheet-Zellen können als `null` ankommen. Der Client nutzt
`coerceInputValues = true`, sodass String-Felder auf `""` und Zahlen auf ihre
Defaults fallen.

### Kamera erkennt nichts

- Auf ausreichend Licht und Schärfe achten.
- ID möglichst vollständig und gerade im Rahmen positionieren.
- Handschriftliche IDs werden per OCR und – falls die OCR die Schrift nicht
  liest – per eigener Vorlagen-Erkennung gelesen. Übernommen werden nur IDs,
  die in der Tabelle vorkommen; sonst die manuelle Eingabe verwenden.
- Kamera-Berechtigung prüfen (Android-Einstellungen → Apps → DruckWerk
  Filament → Berechtigungen).

### Installation schlägt fehl

Das Gerät muss entsperrt sein, wenn „Installieren über USB“ aktiv ist. Bei
Xiaomi/HyperOS zusätzlich USB-Debugging (Sicherheitseinstellungen) erlauben.

---

## Bekannte offene Punkte

- **Sheet-Freigabe:** Nach erfolgreicher Einrichtung auf „Betrachter“
  einschränken.
- **Rest-Formel:** Die App schreibt `Rest (g)` nicht, sondern liest den
  berechneten Wert. Beim Anlegen wird die Formel einmalig gesetzt.
- **Kamera-Scan:** Einmal mit echten Spulenetiketten (Barcode und Handschrift)
  gegentesten.

---

## Lizenz / Herkunft

Internes Projekt der DruckWerk-Filamentverwaltung. Das Briefing liegt unter
`docs/BESTAND_APP_BRIEFING.md`; bei Abweichungen gilt das reale Sheet-Schema
in diesem README.
