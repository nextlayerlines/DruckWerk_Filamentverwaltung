/**
 * DruckWerk Filamentverwaltung – Google Apps Script Backend
 * ==========================================================
 *
 * Einbau:
 *   1. Google-Sheet öffnen → Erweiterungen → Apps Script
 *   2. Diesen Inhalt einfügen, SECRET unten ändern, speichern
 *   3. Bereitstellen → Neue Bereitstellung → Typ: Web-App
 *        Ausführen als: Ich
 *        Zugriff:      Jeder
 *   4. Die URL, die auf /exec endet, in der Android-App unter
 *      Einstellungen eintragen (zusammen mit dem Secret).
 *
 * Browser-Test:
 *   .../exec?action=list&secret=DEIN_SECRET
 *
 * Datenblatt und Leseansicht:
 *   Die App schreibt in das Blatt RAW. Beim Vorbereiten legt das Skript
 *   zusätzlich das Blatt VIEW an, das die Daten per Formel spiegelt. VIEW ist
 *   die öffentliche Ansicht für Nur-Lese-Links; RAW wird ausgeblendet.
 *
 * Wichtig: Bei jeder Code-Änderung eine NEUE Version bereitstellen.
 */

/** ---- Konfiguration ------------------------------------------------ */

// 40+ zufällige Zeichen. Nichts aus diesem Repo übernehmen!
const SECRET = 'BITTE_AENDERN_40_ZEICHEN_ZUFAELLIG';

// Leer lassen = Datenblatt automatisch anhand der Kopfzeile "Spool ID #" finden.
const SHEET_NAME = '';

// Namen der beiden Blätter für den Nur-Lese-Ablauf.
const DATA_SHEET_NAME = 'RAW';
const VIEW_SHEET_NAME = 'VIEW';

// Bis zu dieser Zeile spiegelt VIEW die Daten aus RAW (per FILTER, ohne
// gesperrte Spulen).
const VIEW_FORMULA_ROWS = 10000;

const HEADER_ID = 'Spool ID #';

/**
 * Version des Backends. Bei jeder funktionalen Änderung erhöhen und neu
 * bereitstellen. Die App zeigt die Version beim Verbindungstest an, sodass
 * schnell erkennbar ist, ob die aktuelle Fassung läuft.
 */
const BACKEND_VERSION = '1.9.1';

/** ---- HTTP-Einstiegspunkte ---------------------------------------- */

function doGet(e) {
  return handle((e && e.parameter) || {});
}

function doPost(e) {
  let body = {};
  try {
    body = JSON.parse(e.postData.contents);
  } catch (_) {
    body = {};
  }
  return handle(body || {});
}

/** ---- Dispatcher --------------------------------------------------- */

function handle(req) {
  const lock = LockService.getScriptLock();
  try {
    lock.waitLock(20000);
  } catch (_) {
    return out({ ok: false, error: 'busy' });
  }

  try {
    if (SECRET.indexOf('BITTE_AENDERN') === 0) {
      return out({ ok: false, error: 'secret not configured' });
    }
    if (String(req.secret || '') !== SECRET) {
      return out({ ok: false, error: 'unauthorized' });
    }

    const action = String(req.action || '');

    // "version" funktioniert unabhängig vom Blatt und dient als schneller
    // Test, ob die aktuelle Backend-Fassung bereitgestellt ist.
    if (action === 'version') return out({ ok: true });

    // "prepare" muss auch auf ein noch leeres Blatt zugreifen können,
    // daher vor getSheet_() (das eine vorhandene Kopfzeile voraussetzt).
    if (action === 'prepare') return out(prepare_());

    const sheet = getSheet_();

    switch (action) {
      case 'list':    return out({ ok: true, spools: readAll_(sheet) });
      case 'update':  return out(update_(sheet, req));
      case 'create':  return out(create_(sheet, req));
      case 'delete':  return out(delete_(sheet, req));
      case 'viewConfig':    return out(viewConfig_(sheet));
      case 'setViewConfig': return out(setViewConfig_(sheet, req));
      default:        return out({ ok: false, error: 'unknown action: ' + action });
    }
  } catch (err) {
    return out({ ok: false, error: String((err && err.message) || err) });
  } finally {
    lock.releaseLock();
  }
}

function out(obj) {
  // Version in jede Antwort aufnehmen, damit sich die bereitgestellte
  // Backend-Fassung ohne Zusatzabfrage prüfen lässt.
  const payload = Object.assign({ version: BACKEND_VERSION }, obj || {});
  return ContentService
    .createTextOutput(JSON.stringify(payload))
    .setMimeType(ContentService.MimeType.JSON);
}

/** ---- Spalten-Mapping --------------------------------------------- */

/**
 * Reihenfolge des aktuellen Blatts. "MIN (°C)" und "MAX (°C)" kommen
 * zweimal vor (Düse, Bett), daher occurrence.
 * fallback = Spaltenindex, falls ein Header mal umbenannt wird.
 */
const COLUMN_SPECS = [
  { key: 'id',              header: 'spool id #',   title: 'Spool ID #',      fallback: 0 },
  { key: 'material',        header: 'material',     title: 'Material',        fallback: 1 },
  { key: 'manufacturer',    header: 'hersteller',   title: 'Hersteller',      fallback: 2 },
  { key: 'articleNumber',   header: 'artikelnummer', title: 'Artikelnummer',  fallback: 3 },
  { key: 'color',           header: 'farbe',        title: 'Farbe',           fallback: 4 },
  { key: 'colorHex',        header: 'farbe hex',    title: 'Farbe HEX',       fallback: 5 },
  { key: 'nozzleMin',       header: 'düse min (°c)', title: 'Düse MIN (°C)',  fallback: 6,
    legacy: [{ header: 'min (°c)', occurrence: 1 }] },
  { key: 'nozzleMax',       header: 'düse max (°c)', title: 'Düse MAX (°C)',  fallback: 7,
    legacy: [{ header: 'max (°c)', occurrence: 1 }] },
  { key: 'nozzleFastMin',   header: 'düse min schnell (°c)', title: 'Düse MIN schnell (°C)', fallback: -1 },
  { key: 'nozzleFastMax',   header: 'düse max schnell (°c)', title: 'Düse MAX schnell (°C)', fallback: -1 },
  { key: 'bedMin',          header: 'bett min (°c)', title: 'Bett MIN (°C)',  fallback: 10,
    legacy: [{ header: 'min (°c)', occurrence: 2 }] },
  { key: 'bedMax',          header: 'bett max (°c)', title: 'Bett MAX (°C)',  fallback: 11,
    legacy: [{ header: 'max (°c)', occurrence: 2 }] },
  { key: 'firstLayerTemp',  header: 'temperatur erste schicht (°c)', title: 'Temperatur erste Schicht (°C)', fallback: -1 },
  { key: 'firstLayerSpeed', header: 'geschwindigkeit erste schicht (mm/s)', title: 'Geschwindigkeit erste Schicht (mm/s)', fallback: -1 },
  { key: 'printSpeedMin',   header: 'geschwindigkeit normal min (mm/s)', title: 'Geschwindigkeit normal MIN (mm/s)', fallback: -1 },
  { key: 'printSpeedMax',   header: 'geschwindigkeit normal max (mm/s)', title: 'Geschwindigkeit normal MAX (mm/s)', fallback: -1 },
  { key: 'printSpeedFastMin', header: 'geschwindigkeit schnell min (mm/s)', title: 'Geschwindigkeit schnell MIN (mm/s)', fallback: -1 },
  { key: 'printSpeedFastMax', header: 'geschwindigkeit schnell max (mm/s)', title: 'Geschwindigkeit schnell MAX (mm/s)', fallback: -1 },
  { key: 'ironingSpeed',    header: 'geschwindigkeit ironing (mm/s)', title: 'Geschwindigkeit Ironing (mm/s)', fallback: -1 },
  { key: 'density',         header: 'dichte',       title: 'Dichte (g/cm³)',  fallback: 19, prefix: true },
  { key: 'spoolWeight',     header: 'spule (g)',    title: 'Spule (g)',       fallback: 20 },
  { key: 'fillWeight',      header: 'füllgewicht (g)', title: 'Füllgewicht (g)', fallback: -1 },
  { key: 'measuredWeight',  header: 'messwert (g)', title: 'Messwert (g)',    fallback: 22 },
  { key: 'remainingWeight', header: 'rest (g)',     title: 'Rest (g)',        fallback: 23 },
  { key: 'restMeters',      header: 'rest (m)',     title: 'Rest (m)',        fallback: -1 },
  { key: 'location',        header: 'ort',          title: 'Ort',             fallback: 25 },
  { key: 'shelf',           header: 'regal',        title: 'Regal',           fallback: 26 },
  { key: 'compartment',     header: 'fach',         title: 'Fach',            fallback: 27 },
  { key: 'printer',         header: 'drucker',      title: 'Drucker',         fallback: 28 },
  { key: 'printerSlot',     header: 'slot',         title: 'Slot',            fallback: 29 },
  { key: 'price',           header: 'preis',        title: 'Preis',           fallback: 30 },
  { key: 'source',          header: 'bezugsquelle', title: 'Bezugsquelle',    fallback: 31 },
  { key: 'note',            header: 'notizen',      title: 'Notizen',         fallback: 32 },
  { key: 'createdAt',       header: 'angelegt am',  title: 'Angelegt am',     fallback: 33 },
  { key: 'lastDried',       header: 'getrocknet am', title: 'Getrocknet am',  fallback: 34 },
  { key: 'dryTemp',         header: 'trocknungstemperatur (°c)', title: 'Trocknungstemperatur (°C)', fallback: -1 },
  { key: 'dryDuration',     header: 'trocknungsdauer (h)', title: 'Trocknungsdauer (h)', fallback: -1 },
  { key: 'locked',          header: 'gesperrt',     title: 'Gesperrt',        fallback: -1 },
];

/** Spaltenbreiten in derselben Reihenfolge wie COLUMN_SPECS. */
const COLUMN_WIDTHS = [
  110, 90, 110, 120, 100, 100, 80, 80, 95, 95,
  80, 80, 95, 130, 130, 130, 130, 130, 120, 100,
  90, 95, 100, 90, 90, 100, 80, 70, 110, 80,
  80, 120, 220, 110, 110, 120, 100, 90,
];

/**
 * Sucht das Datenblatt: bevorzugt RAW, danach ein beliebiges Blatt mit
 * Kopfzeile. VIEW ist nur die Leseansicht und wird nie beschrieben.
 */
function findDataSheet_(ss) {
  if (SHEET_NAME) {
    const named = ss.getSheetByName(SHEET_NAME);
    if (named && findHeaderRow_(named) > 0) return named;
  }

  const raw = ss.getSheetByName(DATA_SHEET_NAME);
  if (raw && findHeaderRow_(raw) > 0) return raw;

  const sheets = ss.getSheets();
  for (let i = 0; i < sheets.length; i++) {
    if (sheets[i].getName() === VIEW_SHEET_NAME) continue;
    if (findHeaderRow_(sheets[i]) > 0) return sheets[i];
  }
  return null;
}

function getSheet_() {
  const sheet = findDataSheet_(SpreadsheetApp.getActiveSpreadsheet());
  if (sheet) return sheet;
  throw new Error('header not found');
}

/** Datenblatt für "prepare": vorhandenes RAW oder ein neues anlegen. */
function getOrCreateRawSheet_() {
  const ss = SpreadsheetApp.getActiveSpreadsheet();

  if (SHEET_NAME) {
    return ss.getSheetByName(SHEET_NAME) || ss.insertSheet(SHEET_NAME);
  }

  const raw = ss.getSheetByName(DATA_SHEET_NAME);
  if (raw) return raw;

  // Ein einziges Standardblatt wird verwendet: leer zu RAW umbenannt,
  // andernfalls bricht prepare_ mit "sheet not empty" ab.
  const sheets = ss.getSheets().filter(function (sheet) {
    return sheet.getName() !== VIEW_SHEET_NAME;
  });
  if (sheets.length === 1) {
    const only = sheets[0];
    if (only.getLastRow() === 0 && only.getLastColumn() === 0) {
      only.setName(DATA_SHEET_NAME);
    }
    return only;
  }

  return ss.insertSheet(DATA_SHEET_NAME);
}

/**
 * Bereitet eine Tabelle für den RAW/VIEW-Ablauf vor:
 *   - RAW erhält Titel, Kopfzeile und Spaltenbreiten.
 *   - VIEW spiegelt RAW per Formel und ist die Ansicht für Nur-Lese-Links.
 *   - Die Datentabelle wird ausgeblendet, damit der Freigabe-Link VIEW zeigt.
 * Vorhandene Kopfzeilen werden nicht angefasst.
 */
function prepare_() {
  const ss = SpreadsheetApp.getActiveSpreadsheet();
  const viewSheet = ss.getSheetByName(VIEW_SHEET_NAME);
  let existing = findDataSheet_(ss);
  let viewAdopted = false;

  // Tabellen aus der Zeit vor der RAW/VIEW-Trennung: Die Daten liegen noch
  // im Blatt VIEW, das Datenblatt ist leer. Zuerst übernehmen, damit keine
  // Spulen verloren gehen; danach wird VIEW zur Leseansicht.
  if (viewSheet && viewSheet !== existing) {
    const viewHeader = findHeaderRow_(viewSheet);
    const viewRows = viewHeader > 0 ? viewSheet.getLastRow() - viewHeader : 0;
    const dataHeader = existing ? findHeaderRow_(existing) : 0;

    if (viewRows > 0 && !isMirrorView_(viewSheet, viewHeader)) {
      if (existing) {
        viewAdopted =
          adoptViewData_(viewSheet, viewHeader, existing, dataHeader) > 0;
      } else {
        const raw = ss.getSheetByName(DATA_SHEET_NAME);
        if (raw) {
          viewAdopted =
            adoptViewData_(viewSheet, viewHeader, raw, findHeaderRow_(raw)) > 0;
          existing = raw;
        } else {
          viewSheet.setName(DATA_SHEET_NAME);
          existing = viewSheet;
          viewAdopted = true;
        }
      }
    }
  }

  // Gibt es bereits ein Datenblatt, nur ergänzen und die Leseansicht anlegen.
  if (existing) {
    const migration = ensureFastColumns_(existing);
    const priceFixed = normalizePriceColumn_(existing);
    const view = ensureViewSheet_(ss, existing);
    hideDataSheet_(existing);
    if (view.created) view.sheet.activate();
    return {
      ok: true,
      prepared: false,
      migrated: migration.migrated || priceFixed,
      viewCreated: view.created,
      viewAdopted: viewAdopted,
      restMetersVariant: PropertiesService.getScriptProperties()
        .getProperty('restMetersVariant') || '',
      sheet: existing.getName(),
      message: viewAdopted
        ? 'view data adopted'
        : (view.created
          ? 'view created'
          : (migration.migrated ? 'columns added' : 'already prepared')),
    };
  }

  const sheet = getOrCreateRawSheet_();
  if (sheet.getLastRow() > 0 || sheet.getLastColumn() > 0) {
    // Ein abgebrochener Vorbereitungslauf kann den Titel in Zeile 1
    // hinterlassen haben. Solange keine weitere Zelle belegt ist, ist das
    // Blatt inhaltlich leer und wird neu aufgebaut.
    const onlyTitle = sheet.getLastRow() <= 1 && sheet.getLastColumn() <= 1;
    if (!onlyTitle) return { ok: false, error: 'sheet not empty' };
    sheet.clear();
  }

  writeTableHead_(sheet);
  const view = ensureViewSheet_(ss, sheet);
  hideDataSheet_(sheet);
  view.sheet.activate();

  return {
    ok: true,
    prepared: true,
    viewCreated: view.created,
    sheet: sheet.getName(),
  };
}

/** Titel, Kopfzeile und Spaltenbreiten in ein leeres Datenblatt schreiben. */
function writeTableHead_(sheet) {
  const headers = COLUMN_SPECS.map(function (spec) { return spec.title; });
  const headerRow = 2;

  // Neue Blätter haben standardmäßig nur 26 Spalten. Vor dem Schreiben der
  // Kopfzeilen muss das Blatt entsprechend breiter werden.
  ensureColumnCapacity_(sheet, headers.length);

  sheet.getRange(1, 1)
    .setValue('DruckWerk Filamentverwaltung')
    .setFontWeight('bold')
    .setFontSize(14);

  const range = sheet.getRange(headerRow, 1, 1, headers.length);
  range.setValues([headers]);
  range.setFontWeight('bold');
  range.setBackground('#0F766E');
  range.setFontColor('#FFFFFF');
  range.setVerticalAlignment('middle');
  sheet.setFrozenRows(headerRow);
  sheet.setRowHeight(headerRow, 32);

  const widths = COLUMN_WIDTHS;
  widths.forEach(function (width, index) {
    sheet.setColumnWidth(index + 1, width);
  });
}

/**
 * Erkennt, ob VIEW bereits die per Formel gespiegelte Leseansicht ist.
 * Steht in der ersten Datenzelle eine ARRAYFORMULA (bzw. FILTER für die
 * gefilterte Leseansicht), sind es keine eigenständigen Daten.
 */
function isMirrorView_(view, headerRow) {
  if (headerRow < 1) return false;
  const width = Math.max(view.getLastColumn(), 1);
  for (let col = 1; col <= width; col++) {
    if (view.isColumnHiddenByUser(col)) continue;
    const formula = String(view.getRange(headerRow + 1, col).getFormula() || '');
    return formula.indexOf('ARRAYFORMULA') >= 0 ||
      formula.indexOf('ARRAYFORMEL') >= 0 ||
      formula.indexOf('FILTER') >= 0;
  }
  return false;
}

/**
 * Übernimmt Kopfzeile und Daten aus VIEW in das noch leere Datenblatt.
 * Nötig für Tabellen, deren Daten vor der RAW/VIEW-Trennung in VIEW lagen.
 * Anschließend wird VIEW geleert und als Leseansicht neu aufgebaut.
 */
function adoptViewData_(view, viewHeader, data, dataHeader) {
  const viewWidth = Math.max(view.getLastColumn(), 1);
  const width = Math.max(viewWidth, data.getLastColumn(), 1);

  if (dataHeader < 1) {
    view.getRange(1, 1, viewHeader, width).copyTo(
      data.getRange(1, 1, viewHeader, width),
      SpreadsheetApp.CopyPasteType.PASTE_NORMAL,
      false
    );
    for (let col = 1; col <= width; col++) {
      data.setColumnWidth(col, view.getColumnWidth(col));
    }
    data.setFrozenRows(viewHeader);
    dataHeader = viewHeader;
  }

  // IDs des Datenblatts sammeln, damit bereits vorhandene Zeilen nicht
  // doppelt angelegt werden.
  const idColumn = resolveColumns_(
    view.getRange(viewHeader, 1, 1, viewWidth).getValues()[0]
  ).id;
  const known = {};
  const dataRows = data.getLastRow() - dataHeader;
  if (dataRows > 0) {
    const ids = data.getRange(dataHeader + 1, 1, dataRows, width).getValues();
    for (let i = 0; i < ids.length; i++) {
      const id = str_(ids[i][idColumn]);
      if (id) known[id] = true;
    }
  }

  const count = view.getLastRow() - viewHeader;
  const rows = count > 0
    ? view.getRange(viewHeader + 1, 1, count, viewWidth).getValues()
    : [];
  let target = data.getLastRow() + 1;
  let copied = 0;

  for (let i = 0; i < rows.length; i++) {
    if (isEmptyRow_(rows[i])) continue;
    const id = str_(rows[i][idColumn]);
    if (id && known[id]) continue;
    data.getRange(target, 1, 1, viewWidth).setValues([rows[i]]);
    if (id) known[id] = true;
    target++;
    copied++;
  }

  // VIEW wird anschließend neu als Leseansicht aufgebaut; Formatierung und
  // ausgeblendete Spalten bleiben dabei erhalten.
  view.clearContents();
  return copied;
}

/** Prüft, ob eine Zeile in allen Spalten leer ist. */
function isEmptyRow_(row) {
  for (let i = 0; i < row.length; i++) {
    if (str_(row[i]) !== '') return false;
  }
  return true;
}

/**
 * Legt VIEW an (falls nötig) und spiegelt die Kopfzeile sowie alle Daten
 * zeilenweise aus dem Datenblatt. Eine vorhandene Leseansicht wird nicht
 * überschrieben.
 */
function ensureViewSheet_(ss, dataSheet) {
  let view = ss.getSheetByName(VIEW_SHEET_NAME);
  let created = false;
  if (!view) {
    view = ss.insertSheet(VIEW_SHEET_NAME);
    created = true;
  }

  const headerRow = findHeaderRow_(dataSheet);
  if (headerRow < 1) return { sheet: view, created: created };

  // Genug Spalten im Blatt, damit auch breite Tabellen gespiegelt werden.
  const width = Math.max(dataSheet.getLastColumn(), 1);
  if (view.getMaxColumns() < width) {
    view.insertColumnsAfter(view.getMaxColumns(), width - view.getMaxColumns());
  }

  // Neu, leer oder nur mit Titel/Kopfzeile: Inhalt und Formeln aufbauen.
  if (view.getLastRow() < headerRow + 1) {
    copyTableHead_(dataSheet, view, headerRow);
    writeViewFormulas_(view, dataSheet, headerRow);
    created = true;
  } else if (isMirrorView_(view, headerRow)) {
    // Bestehende Leseansicht aktualisieren, damit später ausgeblendete
    // Spalten auch im öffentlichen Export leer bleiben. Titel und Kopfzeile
    // werden mitkopiert, damit nachträglich ergänzte Spalten auch in VIEW
    // ihre Überschrift erhalten.
    refreshViewHead_(dataSheet, view, headerRow);
    writeViewFormulas_(view, dataSheet, headerRow);
  }

  return { sheet: view, created: created };
}

/**
 * Aktualisiert Titel und Kopfzeile einer bestehenden Leseansicht. Die
 * Spaltenbreiten bleiben unangetastet, damit eigene Anpassungen in VIEW
 * erhalten bleiben.
 */
function refreshViewHead_(source, target, headerRow) {
  const width = Math.max(source.getLastColumn(), 1);
  source.getRange(1, 1, headerRow, width).copyTo(
    target.getRange(1, 1, headerRow, width),
    SpreadsheetApp.CopyPasteType.PASTE_NORMAL,
    false
  );
  target.setFrozenRows(headerRow);
}

/** Kopiert Titel und Kopfzeile inklusive Formatierung und Breiten. */
function copyTableHead_(source, target, headerRow) {
  const width = Math.max(source.getLastColumn(), 1);
  source.getRange(1, 1, headerRow, width).copyTo(
    target.getRange(1, 1, headerRow, width),
    SpreadsheetApp.CopyPasteType.PASTE_NORMAL,
    false
  );

  for (let col = 1; col <= width; col++) {
    target.setColumnWidth(col, source.getColumnWidth(col));
  }
  target.setFrozenRows(headerRow);
  target.setRowHeight(headerRow, source.getRowHeight(headerRow));
}

/**
 * Schreibweisen für die VIEW-Formeln. Je nach Tabellen-Locale werden englische
 * oder deutsche Funktionsnamen und Komma oder Semikolon als Trennzeichen
 * erwartet. Die passende Variante wird beim Schreiben an einer Probenspalte
 * erkannt.
 */
const VIEW_FORMULA_VARIANTS = [
  { err: 'IFERROR', sep: ',' },
  { err: 'IFERROR', sep: ';' },
  { err: 'WENNFEHLER', sep: ';' },
  { err: 'WENNFEHLER', sep: ',' },
];

/**
 * Schreibt je sichtbarer Spalte eine Formel, die die Werte aus dem Datenblatt
 * übernimmt. Gesperrte Spulen und leere Zeilen werden herausgefiltert, sodass
 * sie nicht in VIEW und damit nicht im geteilten Nur-Lese-Link erscheinen.
 */
function writeViewFormulas_(view, dataSheet, headerRow) {
  const width = Math.max(dataSheet.getLastColumn(), 1);
  const ref = sheetReference_(dataSheet.getName());
  const start = headerRow + 1;
  const meta = columnsFor_(dataSheet);
  const idLetter = meta.cols.id >= 0 ? colLetter_(meta.cols.id + 1) : null;
  const lockLetter =
    meta.cols.locked >= 0 ? colLetter_(meta.cols.locked + 1) : null;

  // Erste sichtbare Spalte für die Erkennung der Formel-Schreibweise.
  let probe = 0;
  for (let col = 1; col <= width; col++) {
    if (!view.isColumnHiddenByUser(col)) {
      probe = col;
      break;
    }
  }
  if (probe < 1) return;

  // Je nach Tabellen-Locale werden englische oder lokalisierte Funktionsnamen
  // und Komma oder Semikolon erwartet. Die passende Variante wird an der
  // ersten sichtbaren Spalte erkannt und danach für alle Spalten verwendet.
  let variant = -1;
  for (let i = 0; i < VIEW_FORMULA_VARIANTS.length && variant < 0; i++) {
    try {
      const cell = view.getRange(start, probe);
      cell.setFormula(
        viewFormula_(ref, colLetter_(probe), start, i, idLetter, lockLetter)
      );
      SpreadsheetApp.flush();
      if (String(cell.getDisplayValue()).charAt(0) !== '#') variant = i;
    } catch (_) {
      // Nächste Schreibweise versuchen.
    }
  }

  if (variant < 0) {
    throw new Error('view formula not supported');
  }

  for (let col = 1; col <= width; col++) {
    const cell = view.getRange(start, col);
    if (view.isColumnHiddenByUser(col)) {
      // Ausgeblendete Spalten bleiben leer, damit ihre Daten nicht über den
      // öffentlichen Export sichtbar werden.
      cell.clearContent();
    } else {
      cell.setFormula(
        viewFormula_(ref, colLetter_(col), start, variant, idLetter, lockLetter)
      );
    }
  }
}

/**
 * Formel zum Spiegeln einer Spalte aus RAW in VIEW. Ist die Spalte "Gesperrt"
 * vorhanden, werden gesperrte Spulen und leere Zeilen per FILTER
 * herausgenommen. Ohne diese Spalte (sehr alte Tabellen) wird weiterhin 1:1
 * gespiegelt.
 */
function viewFormula_(ref, letter, start, variant, idLetter, lockLetter) {
  const range = ref + '!' + letter + start + ':' + letter + VIEW_FORMULA_ROWS;
  const v = VIEW_FORMULA_VARIANTS[variant] || VIEW_FORMULA_VARIANTS[0];

  if (lockLetter && idLetter) {
    const idRange =
      ref + '!' + idLetter + start + ':' + idLetter + VIEW_FORMULA_ROWS;
    const lockRange =
      ref + '!' + lockLetter + start + ':' + lockLetter + VIEW_FORMULA_ROWS;
    // Nur Zeilen mit Spool-ID und ohne Sperre übernehmen. Der Vergleich mit
    // FALSE ist in beiden Tabellen-Locales gültig.
    const hasId = '(' + idRange + '<>""' + ')';
    const unlocked = '(' + lockRange + '=FALSE)';
    return '=' + v.err + '(FILTER(' + range + v.sep + hasId + v.sep +
      unlocked + '))';
  }

  // Ohne Spalte "Gesperrt" (sehr alte Tabellen) weiterhin 1:1 spiegeln.
  const german = v.err === 'WENNFEHLER';
  const arrayFn = german ? 'ARRAYFORMEL' : 'ARRAYFORMULA';
  const ifFn = german ? 'WENN' : 'IF';
  return '=' + arrayFn + '(' + ifFn + '(' + range + '=""' +
    v.sep + '""' + v.sep + range + '))';
}

/** Blattname für Formeln sicher in Anführungszeichen setzen. */
function sheetReference_(name) {
  return "'" + String(name).replace(/'/g, "''") + "'";
}

/** ---- Leseansicht (VIEW) ------------------------------------------ */

/**
 * Liefert die in der Tabelle tatsächlich vorhandenen Spalten in der
 * Reihenfolge von COLUMN_SPECS, jeweils mit 0-basiertem Spaltenindex.
 * Anders als resolveColumns_ verwendet diese Funktion keinen Fallback:
 * Nur wirklich gefundene Überschriften zählen, damit keine falsche Spalte
 * ein- oder ausgeblendet wird.
 */
function viewColumns_(sheet) {
  const headerRow = findHeaderRow_(sheet);
  if (headerRow < 1) throw new Error('header not found');

  const width = Math.max(sheet.getLastColumn(), 1);
  const headers = sheet.getRange(headerRow, 1, 1, width).getValues()[0];
  const normalized = headers.map(norm_);
  const columns = [];

  COLUMN_SPECS.forEach(function (spec) {
    let found = findHeader_(normalized, spec);
    if (found < 0) {
      (spec.legacy || []).forEach(function (legacy) {
        if (found >= 0) return;
        found = findOccurrence_(
          normalized, norm_(legacy.header), legacy.occurrence || 1
        );
      });
    }
    if (found >= 0) {
      columns.push({ key: spec.key, title: spec.title, index: found });
    }
  });

  return { headerRow: headerRow, columns: columns };
}

/** Antwortdaten für die aktuelle VIEW-Konfiguration. */
function viewConfigState_(view, columns) {
  return columns.map(function (column) {
    return {
      key: column.key,
      title: column.title,
      hidden: view ? view.isColumnHiddenByUser(column.index + 1) : false,
    };
  });
}

/** Liest, welche Spalten in VIEW aktuell ausgeblendet sind. */
function viewConfig_(sheet) {
  const meta = viewColumns_(sheet);
  const view = SpreadsheetApp.getActiveSpreadsheet()
    .getSheetByName(VIEW_SHEET_NAME);
  const ready = view
    ? isMirrorView_(view, findHeaderRow_(view))
    : false;
  return {
    ok: true,
    columns: viewConfigState_(view, meta.columns),
    viewReady: ready,
  };
}

/**
 * Blendet die übergebenen Spalten in VIEW aus und alle übrigen ein.
 * Anschließend werden die Formeln neu geschrieben: ausgeblendete Spalten
 * bleiben leer, damit ihre Daten nicht über den öffentlichen Export
 * sichtbar werden. Mindestens eine Spalte muss sichtbar bleiben.
 */
function setViewConfig_(sheet, req) {
  const meta = viewColumns_(sheet);
  const view = SpreadsheetApp.getActiveSpreadsheet()
    .getSheetByName(VIEW_SHEET_NAME);
  if (!view || !isMirrorView_(view, findHeaderRow_(view))) {
    return { ok: false, error: 'view not ready' };
  }

  const hidden = {};
  (Array.isArray(req.hidden) ? req.hidden : []).forEach(function (key) {
    hidden[String(key)] = true;
  });

  const visible = meta.columns.filter(function (column) {
    return !hidden[column.key];
  });
  if (visible.length < 1) {
    return { ok: false, error: 'at least one column must stay visible' };
  }

  meta.columns.forEach(function (column) {
    const col = column.index + 1;
    if (hidden[column.key]) view.hideColumns(col);
    else view.showColumns(col);
  });
  SpreadsheetApp.flush();

  writeViewFormulas_(view, sheet, meta.headerRow);

  return {
    ok: true,
    columns: viewConfigState_(view, meta.columns),
    viewReady: true,
  };
}

/** Blendet die Datentabelle aus, solange mindestens ein Blatt sichtbar bleibt. */
function hideDataSheet_(sheet) {
  if (sheet.isSheetHidden()) return;

  const visible = SpreadsheetApp.getActiveSpreadsheet().getSheets().filter(
    function (item) { return !item.isSheetHidden(); }
  );
  if (visible.length <= 1) return;

  sheet.hideSheet();
}

/**
 * Führt alle Schema-Erweiterungen aus: eindeutige Temperaturüberschriften,
 * Schnellwert-Spalten, "Rest (m)" hinter "Rest (g)" und "Füllgewicht (g)"
 * hinter "Spule (g)".
 */
function ensureFastColumns_(sheet) {
  const fill = ensureFillWeightColumn_(sheet);
  const fast = ensureFastColumnSet_(sheet);
  const speeds = ensureSpeedColumns_(sheet);
  const rest = ensureRestMetersColumn_(sheet);
  const extended = ensureExtendedColumns_(sheet);
  return { migrated: fill || fast.migrated || speeds || rest || extended };
}

/**
 * Bringt die optionalen Spalten in die Zielreihenfolge:
 *   ... Fach, Drucker, Slot, Preis, Bezugsquelle, Notizen, Angelegt am,
 *   Getrocknet am, Trocknungstemperatur, Trocknungsdauer.
 *
 * Fehlende Spalten werden am Ende angelegt und anschließend – wie auch
 * bereits vorhandene Spalten aus älteren Fassungen – an die richtige
 * Position verschoben. Die Kopfzeile übernimmt dabei die Formatierung der
 * Nachbarspalte; alle Breiten werden aus COLUMN_WIDTHS gesetzt.
 */
function ensureExtendedColumns_(sheet) {
  const headerRow = findHeaderRow_(sheet);
  if (headerRow < 1) return false;

  let width = Math.max(sheet.getLastColumn(), 1);
  const normalized = sheet.getRange(headerRow, 1, 1, width).getValues()[0].map(norm_);
  let changed = false;

  // 1) Fehlende Spalten am Ende anlegen. Die Formatierung der letzten
  //    Spalte wird übernommen, damit neue Köpfe wie die übrigen aussehen.
  //    Vorher die Blattbreite vergrößern: Ein Blatt mit genau 30 belegten
  //    Spalten hat oft auch nur 30 Spalten insgesamt.
  //    (Gilt entsprechend für jede Blattbreite; die Kapazität wird vorher
  //    um die Zahl der fehlenden Spalten erweitert.)
  const missing = COLUMN_SPECS.filter(function (spec) {
    return normalized.indexOf(norm_(spec.title)) < 0;
  });
  let lastCol = Math.max(sheet.getLastColumn(), 1);
  if (missing.length) {
    ensureColumnCapacity_(sheet, lastCol + missing.length);
  }

  missing.forEach(function (spec) {
    lastCol++;
    sheet.getRange(headerRow, lastCol - 1).copyTo(
      sheet.getRange(headerRow, lastCol),
      SpreadsheetApp.CopyPasteType.PASTE_FORMAT,
      false
    );
    sheet.getRange(headerRow, lastCol).setValue(spec.title);
    normalized.push(norm_(spec.title));
    changed = true;
  });

  // 2) Bekannte Spalten von links nach rechts an ihre Zielposition bringen.
  //    Es wird nur nach links verschoben; unbekannte Spalten rutschen dabei
  //    nach rechts und bleiben erhalten.
  COLUMN_SPECS.forEach(function (spec, targetIndex) {
    const target = targetIndex + 1;
    const current = normalized.indexOf(norm_(spec.title)) + 1;
    if (current < 1 || current === target) return;
    if (current < target) return; // Sollte nach Schritt 1 nicht vorkommen.

    sheet.moveColumns(sheet.getRange(1, current, sheet.getMaxRows(), 1), target);
    normalized.splice(current - 1, 1);
    normalized.splice(target - 1, 0, norm_(spec.title));
    changed = true;
  });

  // 3) Kopfzeile und Breiten einheitlich setzen.
  COLUMN_SPECS.forEach(function (spec, index) {
    const cell = sheet.getRange(headerRow, index + 1);
    if (norm_(cell.getValue()) !== norm_(spec.title)) {
      cell.setValue(spec.title);
      changed = true;
    }
    sheet.setColumnWidth(index + 1, COLUMN_WIDTHS[index]);
  });

  return changed;
}

/**
 * Ergänzt in älteren Tabellen die Spalte "Gesperrt", falls sie noch fehlt.
 * Ohne diese Migration würde ein Sperrstatus beim Schreiben stillschweigend
 * verworfen, weil update_/create_ unbekannte Spalten überspringen. Die Spalte
 * steht in COLUMN_SPECS am Ende und wird daher hinten angehängt; anschließend
 * wird die Leseansicht aktualisiert, damit der Status auch dort (und im
 * geteilten Nur-Lese-Link) erscheint.
 */
function ensureLockedColumn_(sheet) {
  const meta = columnsFor_(sheet);
  if (meta.cols.locked >= 0) return false;

  const headerRow = meta.headerRow;
  const lastCol = Math.max(sheet.getLastColumn(), 1);
  ensureColumnCapacity_(sheet, lastCol + 1);

  sheet.getRange(headerRow, lastCol).copyTo(
    sheet.getRange(headerRow, lastCol + 1),
    SpreadsheetApp.CopyPasteType.PASTE_FORMAT,
    false
  );
  sheet.getRange(headerRow, lastCol + 1).setValue('Gesperrt');
  sheet.setColumnWidth(lastCol + 1, COLUMN_WIDTHS[COLUMN_WIDTHS.length - 1]);

  // VIEW spiegelt die neue Spalte erst nach dem Neuschreiben der Formeln.
  const ss = SpreadsheetApp.getActiveSpreadsheet();
  if (ss.getSheetByName(VIEW_SHEET_NAME)) ensureViewSheet_(ss, sheet);

  return true;
}

/**
 * Stellt sicher, dass VIEW gesperrte Spulen herausfiltert. Ältere
 * Leseansichten spiegeln noch per ARRAYFORMULA und würden gesperrte Spulen
 * anzeigen; sie werden einmalig neu aufgebaut. Die Prüfung kostet nur einen
 * Formelabruf und läuft beim ersten Lesen nach dem Update.
 */
function ensureViewFilter_(sheet) {
  const ss = SpreadsheetApp.getActiveSpreadsheet();
  const view = ss.getSheetByName(VIEW_SHEET_NAME);
  if (!view) return;

  const headerRow = findHeaderRow_(view);
  if (headerRow < 1) return;

  const width = Math.max(view.getLastColumn(), 1);
  for (let col = 1; col <= width; col++) {
    if (view.isColumnHiddenByUser(col)) continue;
    const formula = String(
      view.getRange(headerRow + 1, col).getFormula() || ''
    );
    if (formula.indexOf('FILTER') >= 0) return;
    break;
  }

  ensureViewSheet_(ss, sheet);
}

/**
 * Fügt "Füllgewicht (g)" direkt hinter "Spule (g)" ein. Die Spalte ist
 * optional: fehlt sie, rechnet die App für den Füllstandsbalken mit 1000 g.
 */
function ensureFillWeightColumn_(sheet) {
  const headerRow = findHeaderRow_(sheet);
  if (headerRow < 1) return false;

  const width = Math.max(sheet.getLastColumn(), 1);
  const normalized = sheet.getRange(headerRow, 1, 1, width).getValues()[0].map(norm_);
  if (normalized.indexOf(norm_('Füllgewicht (g)')) >= 0) return false;

  const spoolIndex = normalized.indexOf(norm_('Spule (g)'));
  if (spoolIndex < 0) return false;

  const targetColumn = spoolIndex + 2; // 1-basiert direkt hinter Spule (g)
  sheet.insertColumnBefore(targetColumn);
  sheet.getRange(headerRow, spoolIndex + 1).copyTo(
    sheet.getRange(headerRow, targetColumn),
    SpreadsheetApp.CopyPasteType.PASTE_FORMAT,
    false
  );
  sheet.getRange(headerRow, targetColumn).setValue('Füllgewicht (g)');
  sheet.setColumnWidth(targetColumn, 95);
  return true;
}

/**
 * Ergänzt in einer bestehenden Tabelle die Spalten für hohe Geschwindigkeit
 * direkt nach dem Düsen-MAX. Vorhandene Daten und Formeln verschieben sich
 * dabei automatisch mit.
 */
function ensureFastColumnSet_(sheet) {
  const headerRow = findHeaderRow_(sheet);
  if (headerRow < 1) return { migrated: false };

  const width = Math.max(sheet.getLastColumn(), 1);
  const headers = sheet.getRange(headerRow, 1, 1, width).getValues()[0];
  const normalized = headers.map(norm_);
  let migrated = false;

  // 1) Alte, doppelte Kopfzeilen "MIN (°C)" / "MAX (°C)" eindeutig benennen.
  //    Die Positionen werden vor dem ersten Umbenennen bestimmt, damit die
  //    Zählung der zweiten Vorkommen noch stimmt.
  const renames = [];
  COLUMN_SPECS.forEach(function (spec) {
    (spec.legacy || []).forEach(function (legacy) {
      let seen = 0;
      for (let i = 0; i < normalized.length; i++) {
        if (normalized[i] === norm_(legacy.header)) {
          seen++;
          if (seen === (legacy.occurrence || 1)) {
            renames.push({ column: i + 1, title: spec.title });
            break;
          }
        }
      }
    });
  });
  renames.forEach(function (item) {
    sheet.getRange(headerRow, item.column).setValue(item.title);
    migrated = true;
  });

  // 2) Fehlende Spalten für hohe Geschwindigkeit direkt nach dem Düsen-MAX
  //    einfügen. Bestehende Daten und Formeln rutschen dabei mit.
  if (migrated) {
    for (let i = 0; i < normalized.length; i++) {
      const match = renames.filter(function (item) { return item.column === i + 1; })[0];
      if (match) normalized[i] = norm_(match.title);
    }
  }

  const fastSpecs = COLUMN_SPECS.filter(function (spec) {
    return spec.key === 'nozzleFastMin' || spec.key === 'nozzleFastMax';
  });
  const missing = fastSpecs.filter(function (spec) {
    return normalized.indexOf(norm_(spec.title)) < 0;
  });
  if (!missing.length) return { migrated: migrated };

  const nozzleMax = normalized.indexOf(norm_('Düse MAX (°C)'));
  if (nozzleMax < 0) return { migrated: migrated };

  const template = sheet.getRange(headerRow, nozzleMax + 1);
  let insertAt = nozzleMax + 2;

  missing.forEach(function (spec) {
    sheet.insertColumnBefore(insertAt);
    template.copyTo(
      sheet.getRange(headerRow, insertAt),
      SpreadsheetApp.CopyPasteType.PASTE_FORMAT,
      false
    );
    sheet.getRange(headerRow, insertAt).setValue(spec.title);
    sheet.setColumnWidth(insertAt, 95);
    insertAt++;
  });

  return { migrated: true };
}

/**
 * Ersetzt in einer bestehenden Tabelle die frühere Einzelspalte
 * "Geschwindigkeit normal (mm/s)" durch die neue MIN-Spalte und fügt direkt
 * dahinter die MAX-Spalte ein. Der alte Einzelwert wird in MIN und MAX
 * übernommen. Die Spalten "schnell MIN/MAX" ergänzt anschließend
 * ensureExtendedColumns_ anhand von COLUMN_SPECS.
 */
function ensureSpeedColumns_(sheet) {
  const headerRow = findHeaderRow_(sheet);
  if (headerRow < 1) return false;

  const width = Math.max(sheet.getLastColumn(), 1);
  const normalized = sheet.getRange(headerRow, 1, 1, width).getValues()[0].map(norm_);

  const legacy = normalized.indexOf(norm_('Geschwindigkeit normal (mm/s)'));
  const normalMin = normalized.indexOf(norm_('Geschwindigkeit normal MIN (mm/s)'));
  if (legacy < 0 || normalMin >= 0) return false;

  const column = legacy + 1;
  const lastRow = sheet.getLastRow();
  const oldValues = lastRow > headerRow
    ? sheet.getRange(headerRow + 1, column, lastRow - headerRow, 1).getValues()
    : [];

  // Alte Spalte zur MIN-Spalte umbenennen.
  sheet.getRange(headerRow, column).setValue('Geschwindigkeit normal MIN (mm/s)');

  // MAX direkt dahinter einfügen und den alten Einzelwert übernehmen.
  ensureColumnCapacity_(sheet, sheet.getLastColumn() + 1);
  sheet.insertColumnBefore(column + 1);
  sheet.getRange(headerRow, column).copyTo(
    sheet.getRange(headerRow, column + 1),
    SpreadsheetApp.CopyPasteType.PASTE_FORMAT,
    false
  );
  sheet.getRange(headerRow, column + 1).setValue('Geschwindigkeit normal MAX (mm/s)');
  sheet.setColumnWidth(column + 1, 130);
  if (oldValues.length) {
    sheet.getRange(headerRow + 1, column + 1, oldValues.length, 1).setValues(oldValues);
  }

  return true;
}

/**
 * Fügt "Rest (m)" direkt hinter "Rest (g)" ein und hinterlegt für alle
 * Datenzeilen eine Formel. Sie rechnet nur, wenn Restgewicht und Dichte
 * vorhanden sind, sonst bleibt die Zelle leer.
 */
function ensureRestMetersColumn_(sheet) {
  const headerRow = findHeaderRow_(sheet);
  if (headerRow < 1) return false;

  const width = Math.max(sheet.getLastColumn(), 1);
  const normalized = sheet.getRange(headerRow, 1, 1, width).getValues()[0].map(norm_);

  const restIndex = normalized.indexOf(norm_('Rest (g)'));
  const densitySpec = COLUMN_SPECS.filter(function (spec) {
    return spec.key === 'density';
  })[0];
  const densityIndex = findHeader_(normalized, densitySpec);
  if (restIndex < 0 || densityIndex < 0) return false;

  const existing = normalized.indexOf(norm_('Rest (m)'));
  if (existing >= 0) {
    return repairRestMetersFormulas_(
      sheet, headerRow, densityIndex + 1, restIndex + 1, existing + 1
    );
  }

  const targetColumn = restIndex + 2; // 1-basiert direkt hinter Rest (g)
  sheet.insertColumnBefore(targetColumn);
  sheet.getRange(headerRow, restIndex + 1).copyTo(
    sheet.getRange(headerRow, targetColumn),
    SpreadsheetApp.CopyPasteType.PASTE_FORMAT,
    false
  );
  sheet.getRange(headerRow, targetColumn).setValue('Rest (m)');
  sheet.setColumnWidth(targetColumn, 90);

  writeRestMetersFormulas_(
    sheet, headerRow, densityIndex + 1, restIndex + 1, targetColumn
  );
  return true;
}

/**
 * Repariert fehlerhafte Formeln (z. B. aus einer älteren Fassung, deren
 * Rundung das Tabellen-Locale nicht akzeptiert).
 */
function repairRestMetersFormulas_(sheet, headerRow, densityColumn, restColumn, targetColumn) {
  const lastRow = sheet.getLastRow();
  if (lastRow <= headerRow) return false;

  const range = sheet.getRange(
    headerRow + 1, targetColumn, lastRow - headerRow, 1
  );
  const values = range.getValues();

  const broken = values.some(function (row) {
    return typeof row[0] === 'string' && row[0].charAt(0) === '#';
  });

  range.setNumberFormat('0.00');
  if (!broken) return false;

  const rows = [];
  for (let row = headerRow + 1; row <= lastRow; row++) rows.push(row);
  writeRestMetersRange_(sheet, rows, densityColumn, restColumn, targetColumn);
  return true;
}

function restMetersExpression_(densityColumn, restColumn, row) {
  const density = colLetter_(densityColumn);
  const rest = colLetter_(restColumn);
  return rest + row + '/(' + density + row +
    '*PI()*49/64*(' + rest + row + '<>""))';
}

/**
 * Mögliche Schreibweisen: je nach Tabellen-Locale akzeptiert Sheets englische
 * oder lokalisierte Funktionsnamen und Komma oder Semikolon als Trenner.
 */
function restMetersVariants_() {
  return [
    function (expression) {
      return '=IFERROR(INT(' + expression + '*100+1/2)/100,"")';
    },
    function (expression) {
      return '=IFERROR(INT(' + expression + '*100+1/2)/100;"")';
    },
    function (expression) {
      return '=IFERROR(' + expression + ',"")';
    },
    function (expression) {
      return '=IFERROR(' + expression + ';"")';
    },
    function (expression) {
      return '=WENNFEHLER(GANZZAHL(' + expression + '*100+1/2)/100;"")';
    },
    function (expression) {
      return '=WENNFEHLER(' + expression + ';"")';
    }
  ];
}

function restMetersValue_(densityRaw, restRaw) {
  const density = numOrNull_(densityRaw);
  const rest = numOrNull_(restRaw);
  if (!density || rest == null) return null;
  return Math.round((rest / (density * Math.PI * 49 / 64)) * 100) / 100;
}

/**
 * Prüft die geschriebenen Zellen: keine Fehleranzeige und – wo Daten
 * vorhanden sind – der erwartete Zahlenwert (auf zwei Nachkommastellen).
 */
function restMetersOutputOk_(displays, expected) {
  for (let i = 0; i < displays.length; i++) {
    const text = String(displays[i][0]);
    if (text.charAt(0) === '#') return false;

    const value = expected[i];
    if (value == null) continue;

    const shown = Number(text.replace(/\s/g, '').replace(',', '.'));
    if (!isFinite(shown) || Math.abs(shown - value) > 0.02) return false;
  }
  return true;
}

function writeRestMetersFormulas_(sheet, headerRow, densityColumn, restColumn, targetColumn) {
  const lastRow = sheet.getLastRow();
  if (lastRow <= headerRow) return;

  const rows = [];
  for (let row = headerRow + 1; row <= lastRow; row++) rows.push(row);
  writeRestMetersRange_(sheet, rows, densityColumn, restColumn, targetColumn);
}

/**
 * Schreibt "Rest (m)" und prüft das Ergebnis gegen den erwarteten Wert.
 * Passt keine Formelschreibweise zum Locale, werden berechnete Werte
 * eingetragen, damit die Spalte nie mit #ERROR! endet. Die funktionierende
 * Variante wird in den Skript-Eigenschaften gemerkt.
 */
function writeRestMetersRange_(sheet, rows, densityColumn, restColumn, targetColumn) {
  if (!rows.length) return '';

  const range = sheet.getRange(rows[0], targetColumn, rows.length, 1);
  const densities = sheet.getRange(rows[0], densityColumn, rows.length, 1).getValues();
  const rests = sheet.getRange(rows[0], restColumn, rows.length, 1).getValues();

  const expected = rows.map(function (row, index) {
    return restMetersValue_(densities[index][0], rests[index][0]);
  });

  const properties = PropertiesService.getScriptProperties();
  const mode = properties.getProperty('restMetersVariant') || '';
  const variants = restMetersVariants_();

  if (mode !== 'value') {
    const order = [];
    for (let i = 0; i < variants.length; i++) order.push(i);

    const preferred = mode === '' ? -1 : Number(mode);
    if (preferred >= 0 && preferred < variants.length) {
      order.splice(order.indexOf(preferred), 1);
      order.unshift(preferred);
    }

    for (let i = 0; i < order.length; i++) {
      const variant = variants[order[i]];
      range.setFormulas(rows.map(function (row) {
        return [variant(restMetersExpression_(densityColumn, restColumn, row))];
      }));
      range.setNumberFormat('0.00');
      SpreadsheetApp.flush();

      // Neuberechnung kann einen Moment dauern – kurz erneut prüfen.
      let ok = false;
      for (let attempt = 0; attempt < 3 && !ok; attempt++) {
        ok = restMetersOutputOk_(range.getDisplayValues(), expected);
        if (!ok) Utilities.sleep(400);
      }

      if (ok) {
        properties.setProperty('restMetersVariant', String(order[i]));
        return String(order[i]);
      }
    }
  }

  range.setValues(expected.map(function (value) {
    return [value == null ? '' : value];
  }));
  range.setNumberFormat('0.00');
  properties.setProperty('restMetersVariant', 'value');
  return 'value';
}

function findHeaderRow_(sheet) {
  const lastRow = Math.min(sheet.getLastRow(), 10);
  const lastCol = Math.min(Math.max(sheet.getLastColumn(), 1), 10);
  if (lastRow < 1) return 0;

  const values = sheet.getRange(1, 1, lastRow, lastCol).getValues();
  const wanted = norm_(HEADER_ID);

  for (let r = 0; r < values.length; r++) {
    for (let c = 0; c < values[r].length; c++) {
      if (norm_(values[r][c]) === wanted) return r + 1;
    }
  }
  return 0;
}

function columnsFor_(sheet) {
  const headerRow = findHeaderRow_(sheet);
  if (headerRow < 1) throw new Error('header not found');

  const width = Math.max(sheet.getLastColumn(), 1);
  const headers = sheet.getRange(headerRow, 1, 1, width).getValues()[0];
  return { headerRow: headerRow, cols: resolveColumns_(headers) };
}

function resolveColumns_(headers) {
  const normalized = headers.map(norm_);
  const cols = {};

  COLUMN_SPECS.forEach(function (spec) {
    let found = findHeader_(normalized, spec);

    // Ältere Tabellen haben noch "MIN (°C)" / "MAX (°C)" doppelt. Die
    // Alias-Einträge ordnen sie der richtigen Düsen-/Bett-Spalte zu.
    if (found < 0) {
      (spec.legacy || []).forEach(function (legacy) {
        if (found >= 0) return;
        found = findOccurrence_(normalized, norm_(legacy.header), legacy.occurrence || 1);
      });
    }

    cols[spec.key] = found >= 0 ? found : spec.fallback;
  });

  return cols;
}

function findHeader_(normalized, spec) {
  for (let i = 0; i < normalized.length; i++) {
    const h = normalized[i];
    if (spec.prefix ? h.indexOf(spec.header) === 0 : h === spec.header) return i;
  }
  return -1;
}

function findOccurrence_(normalized, header, occurrence) {
  let seen = 0;
  for (let i = 0; i < normalized.length; i++) {
    if (normalized[i] === header) {
      seen++;
      if (seen === occurrence) return i;
    }
  }
  return -1;
}

/** ---- Lesen -------------------------------------------------------- */

function readAll_(sheet) {
  // Ältere Tabellen beim ersten Zugriff um die Spalte "Gesperrt" ergänzen,
  // damit der Sperrstatus gelesen und später gespeichert werden kann.
  ensureLockedColumn_(sheet);
  // Bestehende VIEW-Formeln einmalig auf das Herausfiltern gesperrter
  // Spulen umstellen.
  ensureViewFilter_(sheet);
  const meta = columnsFor_(sheet);
  const last = sheet.getLastRow();
  if (last <= meta.headerRow) return [];

  const width = Math.max(sheet.getLastColumn(), 1);
  const values = sheet.getRange(
    meta.headerRow + 1, 1, last - meta.headerRow, width
  ).getValues();

  const result = [];
  values.forEach(function (row) {
    if (!str_(row[meta.cols.id])) return;
    result.push(rowToSpool_(row, meta.cols));
  });
  return result;
}

function rowToSpool_(row, c) {
  return {
    id: str_(row[c.id]),
    material: str_(row[c.material]),
    manufacturer: str_(row[c.manufacturer]),
    articleNumber: str_(row[c.articleNumber]),
    color: str_(row[c.color]),
    colorHex: str_(row[c.colorHex]),
    nozzleMin: intOrNull_(row[c.nozzleMin]),
    nozzleMax: intOrNull_(row[c.nozzleMax]),
    nozzleFastMin: intOrNull_(row[c.nozzleFastMin]),
    nozzleFastMax: intOrNull_(row[c.nozzleFastMax]),
    bedMin: intOrNull_(row[c.bedMin]),
    bedMax: intOrNull_(row[c.bedMax]),
    firstLayerTemp: intOrNull_(row[c.firstLayerTemp]),
    firstLayerSpeed: intOrNull_(row[c.firstLayerSpeed]),
    printSpeedMin: intOrNull_(row[c.printSpeedMin]),
    printSpeedMax: intOrNull_(row[c.printSpeedMax]),
    printSpeedFastMin: intOrNull_(row[c.printSpeedFastMin]),
    printSpeedFastMax: intOrNull_(row[c.printSpeedFastMax]),
    ironingSpeed: intOrNull_(row[c.ironingSpeed]),
    density: numOrNull_(row[c.density]),
    spoolWeight: intOrNull_(row[c.spoolWeight]),
    fillWeight: intOrNull_(row[c.fillWeight]),
    measuredWeight: intOrNull_(row[c.measuredWeight]),
    remainingWeight: intOrNull_(row[c.remainingWeight]),
    restMeters: numOrNull_(row[c.restMeters]),
    location: str_(row[c.location]),
    shelf: str_(row[c.shelf]),
    compartment: str_(row[c.compartment]),
    price: priceStr_(row[c.price]),
    source: str_(row[c.source]),
    note: str_(row[c.note]),
    printer: c.printer >= 0 ? str_(row[c.printer]) : '',
    printerSlot: c.printerSlot >= 0 ? str_(row[c.printerSlot]) : '',
    createdAt: c.createdAt >= 0 ? dateStr_(row[c.createdAt]) : '',
    lastDried: c.lastDried >= 0 ? dateStr_(row[c.lastDried]) : '',
    dryTemp: c.dryTemp >= 0 ? intOrNull_(row[c.dryTemp]) : null,
    dryDuration: c.dryDuration >= 0 ? numOrNull_(row[c.dryDuration]) : null,
    locked: c.locked >= 0 ? bool_(row[c.locked]) : false,
  };
}

/**
 * Datum als ISO-Text (yyyy-MM-dd). Google Sheets liefert Datumszellen als
 * Date-Objekt; die App erwartet für "Angelegt am" und "Getrocknet am" ein
 * ISO-Datum.
 */
function dateStr_(value) {
  if (value == null || value === '') return '';
  if (Object.prototype.toString.call(value) === '[object Date]') {
    return Utilities.formatDate(value, Session.getScriptTimeZone(), 'yyyy-MM-dd');
  }
  return str_(value);
}

function locate_(sheet, id) {
  const meta = columnsFor_(sheet);
  const last = sheet.getLastRow();
  if (last <= meta.headerRow) return null;

  const ids = sheet.getRange(
    meta.headerRow + 1, meta.cols.id + 1, last - meta.headerRow, 1
  ).getValues();
  const wanted = str_(id).toUpperCase();

  for (let i = 0; i < ids.length; i++) {
    if (str_(ids[i][0]).toUpperCase() === wanted) {
      return { row: meta.headerRow + 1 + i, cols: meta.cols };
    }
  }
  return null;
}

/** ---- Schreiben ---------------------------------------------------- */

function update_(sheet, req) {
  const id = str_(req.id);
  if (!id) return { ok: false, error: 'id required' };

  const fields = req.fields || {};

  // Sperrstatus schreiben: Spalte in älteren Tabellen zuerst anlegen.
  if (fields.locked !== undefined) ensureLockedColumn_(sheet);

  const found = locate_(sheet, id);
  if (!found) return { ok: false, error: 'not found' };

  const intKeys = [
    'nozzleMin', 'nozzleMax', 'nozzleFastMin', 'nozzleFastMax',
    'bedMin', 'bedMax', 'firstLayerTemp', 'firstLayerSpeed', 'printSpeedMin', 'printSpeedMax',
    'printSpeedFastMin', 'printSpeedFastMax', 'ironingSpeed',
    'spoolWeight', 'fillWeight', 'measuredWeight', 'dryTemp',
  ];
  const numKeys = ['density', 'dryDuration'];

  Object.keys(fields).forEach(function (key) {
    if (key === 'id' || key === 'remainingWeight' || key === 'restMeters') return;

    const col = found.cols[key];
    if (col === undefined || col < 0) return;

    const raw = fields[key];

    if (key === 'price') {
      writePriceCell_(sheet.getRange(found.row, col + 1), raw);
      return;
    }

    if (key === 'locked') {
      sheet.getRange(found.row, col + 1).setValue(bool_(raw));
      return;
    }

    let value;
    if (intKeys.indexOf(key) >= 0) {
      value = intOrEmpty_(raw);
    } else if (numKeys.indexOf(key) >= 0) {
      value = numOrEmpty_(raw);
    } else {
      value = String(raw == null ? '' : raw);
    }

    sheet.getRange(found.row, col + 1).setValue(value);
  });

  // Rest (m) hängt an Dichte und Restgewicht: Formel nach jedem Update
  // sicherstellen, sobald eine Dichte vorhanden ist.
  if (found.cols.density >= 0 && found.cols.restMeters >= 0) {
    const density = sheet.getRange(found.row, found.cols.density + 1).getValue();
    if (density !== '' && density != null) {
      writeRestMetersRange_(
        sheet,
        [found.row],
        found.cols.density + 1,
        found.cols.remainingWeight + 1,
        found.cols.restMeters + 1
      );
    }
  }

  return { ok: true, id: id };
}

function create_(sheet, req) {
  const fields = req.fields || {};

  // Sperrstatus beim Anlegen: Spalte in älteren Tabellen zuerst anlegen.
  if (fields.locked !== undefined) ensureLockedColumn_(sheet);

  const meta = columnsFor_(sheet);

  let id = str_(req.id || fields.id).toUpperCase().replace(/\s+/g, '');
  if (!id) id = nextId_(sheet, meta);
  if (!/^[A-Z0-9_-]{2,24}$/.test(id)) return { ok: false, error: 'invalid id' };
  if (locate_(sheet, id)) return { ok: false, error: 'id already exists' };

  const width = Math.max(sheet.getLastColumn(), maxColumn_(meta.cols) + 1);
  const row = [];
  for (let i = 0; i < width; i++) row.push('');
  row[meta.cols.id] = id;

  const textKeys = [
    'material', 'manufacturer', 'articleNumber', 'color', 'colorHex',
    'location', 'shelf', 'compartment', 'source', 'note',
    'printer', 'printerSlot', 'createdAt', 'lastDried',
  ];
  const intKeys = [
    'nozzleMin', 'nozzleMax', 'nozzleFastMin', 'nozzleFastMax',
    'bedMin', 'bedMax', 'firstLayerTemp', 'firstLayerSpeed', 'printSpeedMin', 'printSpeedMax',
    'printSpeedFastMin', 'printSpeedFastMax', 'ironingSpeed',
    'spoolWeight', 'fillWeight', 'measuredWeight', 'dryTemp',
  ];

  textKeys.forEach(function (key) {
    if (fields[key] !== undefined && meta.cols[key] >= 0) {
      row[meta.cols[key]] = String(fields[key] == null ? '' : fields[key]);
    }
  });
  intKeys.forEach(function (key) {
    if (fields[key] !== undefined && meta.cols[key] >= 0) {
      row[meta.cols[key]] = intOrEmpty_(fields[key]);
    }
  });
  if (fields.density !== undefined && meta.cols.density >= 0) {
    row[meta.cols.density] = numOrEmpty_(fields.density);
  }
  if (fields.dryDuration !== undefined && meta.cols.dryDuration >= 0) {
    row[meta.cols.dryDuration] = numOrEmpty_(fields.dryDuration);
  }
  if (fields.locked !== undefined && meta.cols.locked >= 0) {
    row[meta.cols.locked] = bool_(fields.locked);
  }

  // "Angelegt am" beim Erzeugen automatisch auf heute setzen, wenn leer.
  if (meta.cols.createdAt >= 0 &&
      (row[meta.cols.createdAt] === '' || row[meta.cols.createdAt] == null)) {
    row[meta.cols.createdAt] = Utilities.formatDate(
      new Date(), Session.getScriptTimeZone(), 'yyyy-MM-dd'
    );
  }

  const targetRow = sheet.getLastRow() + 1;
  sheet.getRange(targetRow, 1, 1, width).setValues([row]);

  // Preis separat als Text schreiben, damit „7.04“ nicht zum Datum wird.
  if (fields.price !== undefined && meta.cols.price >= 0) {
    writePriceCell_(sheet.getRange(targetRow, meta.cols.price + 1), fields.price);
  }

  // Rest (g) als einfache Differenz, damit sie auch beim direkten
  // Bearbeiten im Sheet korrekt weiterrechnet.
  const measuredCol = colLetter_(meta.cols.measuredWeight + 1);
  const spoolCol = colLetter_(meta.cols.spoolWeight + 1);
  const restCol = meta.cols.remainingWeight + 1;
  sheet.getRange(targetRow, restCol).setFormula(
    '=' + measuredCol + targetRow + '-' + spoolCol + targetRow
  );

  // Rest (m) aus Restgewicht und Dichte, sofern beide Werte vorhanden sind.
  const hasDensity = meta.cols.density >= 0 &&
    row[meta.cols.density] !== '' && row[meta.cols.density] != null;
  if (meta.cols.restMeters >= 0 && hasDensity) {
    writeRestMetersRange_(
      sheet,
      [targetRow],
      meta.cols.density + 1,
      restCol,
      meta.cols.restMeters + 1
    );
  } else if (meta.cols.restMeters >= 0 && fields.restMeters !== undefined) {
    sheet.getRange(targetRow, meta.cols.restMeters + 1)
      .setValue(numOrEmpty_(fields.restMeters));
    sheet.getRange(targetRow, meta.cols.restMeters + 1).setNumberFormat('0.00');
  }

  return { ok: true, id: id };
}

function delete_(sheet, req) {
  const id = str_(req.id);
  if (!id) return { ok: false, error: 'id required' };

  const found = locate_(sheet, id);
  if (!found) return { ok: false, error: 'not found' };

  sheet.deleteRow(found.row);
  return { ok: true, id: id };
}

function nextId_(sheet, meta) {
  const last = sheet.getLastRow();
  const used = {};

  if (last > meta.headerRow) {
    const ids = sheet.getRange(
      meta.headerRow + 1, meta.cols.id + 1, last - meta.headerRow, 1
    ).getValues();

    ids.forEach(function (row) {
      const match = /^ID(\d+)$/i.exec(str_(row[0]));
      if (match) used[parseInt(match[1], 10)] = true;
    });
  }

  // Kleinste freie Nummer ab ID0001 – Lücken werden wieder aufgefüllt.
  let number = 1;
  while (used[number]) number++;
  return 'ID' + String(number).padStart(4, '0');
}

/** ---- Helfer ------------------------------------------------------- */

function norm_(value) {
  return String(value == null ? '' : value)
    .trim()
    .toLowerCase()
    .replace(/\s+/g, ' ');
}

function str_(value) {
  return value == null ? '' : String(value).trim();
}

function pad2_(value) {
  return (value < 10 ? '0' : '') + value;
}

/**
 * Preis als Text. Wurde ein Preis ohne Komma (z. B. „7.04“) von Sheets als
 * Datum gespeichert, wird daraus wieder der Preis (7. April → „7,04“).
 */
function priceStr_(value) {
  if (value == null || value === '') return '';
  if (Object.prototype.toString.call(value) === '[object Date]') {
    return value.getDate() + ',' + pad2_(value.getMonth() + 1);
  }
  return str_(value);
}

/** Schreibt einen Preis als Text, damit Sheets ihn nicht als Datum liest. */
function writePriceCell_(cell, raw) {
  let text = raw == null ? '' : String(raw).trim();
  if (/^\d+\.\d+$/.test(text)) text = text.replace('.', ',');
  cell.setNumberFormat('@');
  cell.setValue(text);
}

/**
 * Repariert die Preisspalte: Datumswerte (aus „7.04“ entstanden) werden zu
 * „7,04“, Zahlen zu Text. Die Spalte wird dauerhaft als Text formatiert.
 */
function normalizePriceColumn_(sheet) {
  const meta = columnsFor_(sheet);
  const col = meta.cols.price;
  if (col < 0) return false;

  const lastRow = sheet.getLastRow();
  const maxRows = sheet.getMaxRows();
  let changed = 0;

  if (lastRow > meta.headerRow) {
    const range = sheet.getRange(
      meta.headerRow + 1, col + 1, lastRow - meta.headerRow, 1
    );
    const values = range.getValues();
    values.forEach(function (row, index) {
      const value = row[0];
      let text = null;
      if (Object.prototype.toString.call(value) === '[object Date]') {
        text = value.getDate() + ',' + pad2_(value.getMonth() + 1);
      } else if (typeof value === 'number' && isFinite(value)) {
        text = String(value).replace('.', ',');
      }
      if (text !== null) {
        sheet.getRange(meta.headerRow + 1 + index, col + 1)
          .setNumberFormat('@')
          .setValue(text);
        changed++;
      }
    });
    range.setNumberFormat('@');
  }

  // Auch alle noch leeren Zeilen als Text vorbereiten.
  const firstEmpty = Math.max(lastRow, meta.headerRow) + 1;
  if (maxRows >= firstEmpty) {
    sheet.getRange(firstEmpty, col + 1, maxRows - firstEmpty + 1, 1)
      .setNumberFormat('@');
  }
  return changed > 0;
}

function intOrNull_(value) {
  if (value === '' || value == null) return null;
  const n = Number(String(value).replace(',', '.'));
  return isFinite(n) ? Math.round(n) : null;
}

/** Liest typische Wahrheitswerte aus Zelle, CSV und App (TRUE, 1, Ja, x). */
function bool_(value) {
  if (value === true) return true;
  if (value === false || value == null || value === '') return false;
  const text = String(value).trim().toLowerCase();
  return text === 'true' || text === '1' || text === 'ja' ||
    text === 'yes' || text === 'x' || text === 'gesperrt' || text === 'wahr';
}

function intOrEmpty_(value) {
  const n = intOrNull_(value);
  return n == null ? '' : n;
}

function numOrNull_(value) {
  if (value === '' || value == null) return null;
  const n = Number(String(value).replace(',', '.'));
  return isFinite(n) ? n : null;
}

function numOrEmpty_(value) {
  const n = numOrNull_(value);
  return n == null ? '' : n;
}

/**
 * Stellt sicher, dass das Blatt mindestens `needed` Spalten besitzt.
 * Google Sheets legt neue Blätter mit 26 Spalten an; beim Ergänzen von
 * Spalten am rechten Rand muss die Blattbreite vorher wachsen, sonst
 * liegen die Zielkoordinaten außerhalb des Blattes.
 */
function ensureColumnCapacity_(sheet, needed) {
  const max = sheet.getMaxColumns();
  if (max >= needed) return false;
  sheet.insertColumnsAfter(max, needed - max);
  return true;
}

function maxColumn_(cols) {
  let max = 0;
  Object.keys(cols).forEach(function (key) {
    if (cols[key] > max) max = cols[key];
  });
  return max;
}

function colLetter_(columnNumber) {
  let n = columnNumber;
  let letters = '';
  while (n > 0) {
    const rem = (n - 1) % 26;
    letters = String.fromCharCode(65 + rem) + letters;
    n = Math.floor((n - 1) / 26);
  }
  return letters;
}
