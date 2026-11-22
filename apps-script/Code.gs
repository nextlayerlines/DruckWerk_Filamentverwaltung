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
 * Wichtig: Bei jeder Code-Änderung eine NEUE Version bereitstellen.
 */

/** ---- Konfiguration ------------------------------------------------ */

// 40+ zufällige Zeichen. Nichts aus diesem Repo übernehmen!
const SECRET = 'BITTE_AENDERN_40_ZEICHEN_ZUFAELLIG';

// Leer lassen = Blatt automatisch anhand der Kopfzeile "Spool ID #" finden.
const SHEET_NAME = '';

const HEADER_ID = 'Spool ID #';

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

    const sheet = getSheet_();
    const action = String(req.action || '');

    switch (action) {
      case 'list':   return out({ ok: true, spools: readAll_(sheet) });
      case 'update': return out(update_(sheet, req));
      case 'create': return out(create_(sheet, req));
      case 'delete': return out(delete_(sheet, req));
      default:       return out({ ok: false, error: 'unknown action: ' + action });
    }
  } catch (err) {
    return out({ ok: false, error: String((err && err.message) || err) });
  } finally {
    lock.releaseLock();
  }
}

function out(obj) {
  return ContentService
    .createTextOutput(JSON.stringify(obj))
    .setMimeType(ContentService.MimeType.JSON);
}

/** ---- Spalten-Mapping --------------------------------------------- */

/**
 * Reihenfolge des aktuellen Blatts. "MIN (°C)" und "MAX (°C)" kommen
 * zweimal vor (Düse, Bett), daher occurrence.
 * fallback = Spaltenindex, falls ein Header mal umbenannt wird.
 */
const COLUMN_SPECS = [
  { key: 'id',              header: 'spool id #',   fallback: 0 },
  { key: 'material',        header: 'material',     fallback: 1 },
  { key: 'manufacturer',    header: 'hersteller',   fallback: 2 },
  { key: 'articleNumber',   header: 'artikelnummer', fallback: 3 },
  { key: 'color',           header: 'farbe',        fallback: 4 },
  { key: 'colorHex',        header: 'farbe hex',    fallback: 5 },
  { key: 'nozzleMin',       header: 'min (°c)',     fallback: 6,  occurrence: 1 },
  { key: 'nozzleMax',       header: 'max (°c)',     fallback: 7,  occurrence: 1 },
  { key: 'bedMin',          header: 'min (°c)',     fallback: 8,  occurrence: 2 },
  { key: 'bedMax',          header: 'max (°c)',     fallback: 9,  occurrence: 2 },
  { key: 'density',         header: 'dichte',       fallback: 10, prefix: true },
  { key: 'spoolWeight',     header: 'spule (g)',    fallback: 11 },
  { key: 'measuredWeight',  header: 'messwert (g)', fallback: 12 },
  { key: 'remainingWeight', header: 'rest (g)',     fallback: 13 },
  { key: 'location',        header: 'ort',          fallback: 14 },
  { key: 'shelf',           header: 'regal',        fallback: 15 },
  { key: 'compartment',     header: 'fach',         fallback: 16 },
  { key: 'price',           header: 'preis',        fallback: 17 },
  { key: 'source',          header: 'bezugsquelle', fallback: 18 },
  { key: 'note',            header: 'notizen',      fallback: 19 },
];

function getSheet_() {
  const ss = SpreadsheetApp.getActiveSpreadsheet();

  if (SHEET_NAME) {
    const named = ss.getSheetByName(SHEET_NAME);
    if (named) return named;
  }

  const sheets = ss.getSheets();
  for (let i = 0; i < sheets.length; i++) {
    if (findHeaderRow_(sheets[i]) > 0) return sheets[i];
  }
  throw new Error('header not found');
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
    const occurrence = spec.occurrence || 1;
    let seen = 0;
    let found = -1;

    for (let i = 0; i < normalized.length; i++) {
      const h = normalized[i];
      const matches = spec.prefix
        ? h.indexOf(spec.header) === 0
        : h === spec.header;

      if (matches) {
        seen++;
        if (seen === occurrence) {
          found = i;
          break;
        }
      }
    }
    cols[spec.key] = found >= 0 ? found : spec.fallback;
  });

  return cols;
}

/** ---- Lesen -------------------------------------------------------- */

function readAll_(sheet) {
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
    bedMin: intOrNull_(row[c.bedMin]),
    bedMax: intOrNull_(row[c.bedMax]),
    density: numOrNull_(row[c.density]),
    spoolWeight: intOrNull_(row[c.spoolWeight]),
    measuredWeight: intOrNull_(row[c.measuredWeight]),
    remainingWeight: intOrNull_(row[c.remainingWeight]),
    location: str_(row[c.location]),
    shelf: str_(row[c.shelf]),
    compartment: str_(row[c.compartment]),
    price: str_(row[c.price]),
    source: str_(row[c.source]),
    note: str_(row[c.note]),
  };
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

  const found = locate_(sheet, id);
  if (!found) return { ok: false, error: 'not found' };

  const fields = req.fields || {};
  const intKeys = ['nozzleMin', 'nozzleMax', 'bedMin', 'bedMax', 'spoolWeight', 'measuredWeight'];
  const numKeys = ['density'];

  Object.keys(fields).forEach(function (key) {
    if (key === 'id' || key === 'remainingWeight') return;

    const col = found.cols[key];
    if (col === undefined || col < 0) return;

    const raw = fields[key];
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

  return { ok: true, id: id };
}

function create_(sheet, req) {
  const meta = columnsFor_(sheet);
  const fields = req.fields || {};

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
    'location', 'shelf', 'compartment', 'price', 'source', 'note',
  ];
  const intKeys = ['nozzleMin', 'nozzleMax', 'bedMin', 'bedMax', 'spoolWeight', 'measuredWeight'];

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

  const targetRow = sheet.getLastRow() + 1;
  sheet.getRange(targetRow, 1, 1, width).setValues([row]);

  // Rest (g) als Formel, damit sie auch beim direkten Bearbeiten im Sheet stimmt.
  const measuredCol = colLetter_(meta.cols.measuredWeight + 1);
  const spoolCol = colLetter_(meta.cols.spoolWeight + 1);
  const restCol = meta.cols.remainingWeight + 1;
  sheet.getRange(targetRow, restCol).setFormula(
    '=IF(AND(ISNUMBER(' + measuredCol + targetRow + '),ISNUMBER(' +
    spoolCol + targetRow + ')),' +
    measuredCol + targetRow + '-' + spoolCol + targetRow + ',"")'
  );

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
  let max = 0;

  if (last > meta.headerRow) {
    const ids = sheet.getRange(
      meta.headerRow + 1, meta.cols.id + 1, last - meta.headerRow, 1
    ).getValues();

    ids.forEach(function (row) {
      const match = /^ID(\d+)$/i.exec(str_(row[0]));
      if (match) max = Math.max(max, parseInt(match[1], 10));
    });
  }

  return 'ID' + String(max + 1).padStart(4, '0');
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

function intOrNull_(value) {
  if (value === '' || value == null) return null;
  const n = Number(String(value).replace(',', '.'));
  return isFinite(n) ? Math.round(n) : null;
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
