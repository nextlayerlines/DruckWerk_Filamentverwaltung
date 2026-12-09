package de.druckwerk.filament.data

/** Eine Zeile aus einer CSV-Datei, fertig für `create`. */
data class CsvSpool(
    val id: String,
    val fields: Map<String, String>,
)

data class CsvImportResult(
    val rows: List<CsvSpool>,
    val skippedRows: Int,
    val warnings: List<String>,
    val error: String? = null,
)

/** Ergebnis des toleranten Lesens eines öffentlichen VIEW-Blatts. */
data class SheetViewResult(
    val spools: List<Spool>,
    val error: String? = null,
)

/**
 * Liest Spulen aus einer CSV-Datei.
 *
 * Unterstützt die Spaltennamen des Google-Sheets (auch deutsche Varianten) und
 * die verbreitete Exportdatei mit zwei Kopfzeilen. MIN/MAX kommen zweimal vor:
 * das erste Paar ist die Düse, das zweite das Bett.
 */
object CsvImport {

    private val headerAliases = mapOf(
        "id" to setOf("spoolid", "id", "spulenid", "spool"),
        "material" to setOf("material"),
        "manufacturer" to setOf("hersteller", "manufacturer", "marke"),
        "articleNumber" to setOf("artikelnummer", "artikel", "articlenumber", "sku"),
        "color" to setOf("farbe", "color"),
        "colorHex" to setOf("farbehex", "farbeentspricht", "hex", "colorhex"),
        "nozzleMin" to setOf("düseminc", "düsemin", "nozzlemin"),
        "nozzleMax" to setOf("düsemaxc", "düsemax", "nozzlemax"),
        "nozzleFastMin" to setOf("düseminschnellc", "düseminschnell", "minschnell", "nozzlefastmin"),
        "nozzleFastMax" to setOf("düsemaxschnellc", "düsemaxschnell", "maxschnell", "nozzlefastmax"),
        "bedMin" to setOf("bettminc", "bettmin", "bedmin"),
        "bedMax" to setOf("bettmaxc", "bettmax", "bedmax"),
        "firstLayerTemp" to setOf(
            "temperaturersteschichtc", "temperaturersteschicht",
            "firstlayertemp",
        ),
        "firstLayerSpeed" to setOf(
            "geschwindigkeitersteschichtmms", "ersteschichtmms", "ersteschicht",
            "firstlayerspeed",
        ),
        "printSpeedMin" to setOf(
            "geschwindigkeitnormalminmms", "normalminmms", "normalmin",
            "printspeedmin",
        ),
        "printSpeedMax" to setOf(
            "geschwindigkeitnormalmaxmms", "normalmaxmms", "normalmax",
            "printspeedmax",
        ),
        "printSpeedFastMin" to setOf(
            "geschwindigkeitschnellminmms", "schnellminmms", "schnellmin",
            "printspeedfastmin",
        ),
        "printSpeedFastMax" to setOf(
            "geschwindigkeitschnellmaxmms", "schnellmaxmms", "schnellmax",
            "printspeedfastmax",
        ),
        // Ältere Dateien haben nur eine Spalte "Geschwindigkeit normal".
        // Ihr Wert gilt beim Import als MIN und MAX zugleich.
        "printSpeed" to setOf(
            "geschwindigkeitnormalmms", "geschwindigkeitdruckmms", "normalmms",
            "printspeed", "druckspeed",
        ),
        "ironingSpeed" to setOf(
            "geschwindigkeitironingmms", "ironingmms", "ironingspeed",
        ),
        "density" to setOf("dichtegcm3", "dichte", "density"),
        "spoolWeight" to setOf("spuleg", "spule", "leerespuleg", "spoolweight"),
        "fillWeight" to setOf(
            "füllgewichtg", "füllgewicht", "nenngewicht", "nenngewichtg",
            "fullweight", "fillweight",
        ),
        "measuredWeight" to setOf("messwertg", "messwert", "measuredweight"),
        "remainingWeight" to setOf("restg", "restgewicht", "remaining", "remainingweight"),
        "location" to setOf("lager", "ort", "location"),
        "shelf" to setOf("regal", "shelf"),
        "compartment" to setOf("fach", "compartment"),
        "price" to setOf("preis", "price"),
        "source" to setOf("bezugsquelle", "quelle", "source"),
        "note" to setOf("notizen", "notiz", "note", "kommentar"),
        "printer" to setOf("drucker", "druckerzuordnung", "printer"),
        "printerSlot" to setOf(
            "slot", "slotams", "ams", "amsfach", "fachams", "druckerslot", "printerslot",
        ),
        "createdAt" to setOf(
            "angelegtam", "angelegt", "erstelltam", "erstellt", "createdat", "created",
        ),
        "lastDried" to setOf(
            "getrocknetam", "getrocknet", "letztgetrocknet", "lastdried", "dried",
        ),
        "dryTemp" to setOf(
            "trocknungstemperaturc", "trocknungstemperatur", "trockentemperatur",
            "drytemp",
        ),
        "dryDuration" to setOf(
            "trocknungsdauerh", "trocknungsdauer", "trockendauer", "dryduration",
        ),
        "restMeters" to setOf("restm", "restmeter"),
        "locked" to setOf("gesperrt", "sperre", "locked"),
    )

    fun parse(text: String): CsvImportResult {
        val content = text.removePrefix("\uFEFF")
        if (content.isBlank()) {
            return CsvImportResult(emptyList(), 0, emptyList(), "Die Datei ist leer.")
        }
        val records = parseRecords(content, detectDelimiter(content))
        if (records.isEmpty()) {
            return CsvImportResult(emptyList(), 0, emptyList(), "Die Datei enthält keine Daten.")
        }

        val headerIndex = records.indexOfFirst { record ->
            val names = record.map(::normalizeHeader)
            names.contains("material") &&
                names.any { name -> name in headerAliases.getValue("id") }
        }
        if (headerIndex < 0) {
            return CsvImportResult(
                emptyList(),
                0,
                emptyList(),
                "Keine passende Kopfzeile gefunden. Erwartet werden Spalten wie „Material“ und „Spool ID #“.",
            )
        }

        val header = records[headerIndex].map(::normalizeHeader)
        fun findIndex(vararg keys: String): Int {
            val aliases = keys.flatMap { headerAliases[it].orEmpty() }.toSet()
            return header.indexOfFirst { it in aliases }
        }

        val columnOf = mutableMapOf<String, Int>()
        listOf(
            "id", "material", "manufacturer", "articleNumber", "color", "colorHex",
            "nozzleMin", "nozzleMax", "nozzleFastMin", "nozzleFastMax", "bedMin", "bedMax",
            "firstLayerTemp", "firstLayerSpeed", "printSpeedMin", "printSpeedMax",
            "printSpeedFastMin", "printSpeedFastMax", "printSpeed", "ironingSpeed",
            "density", "spoolWeight", "fillWeight", "measuredWeight", "location", "shelf",
            "compartment", "price", "source", "note", "restMeters",
            "printer", "printerSlot", "createdAt", "lastDried", "dryTemp", "dryDuration",
            "locked",
        ).forEach { key ->
            val index = findIndex(key)
            if (index >= 0) columnOf[key] = index
        }

        // Ältere Dateien haben "MIN (°C)" / "MAX (°C)" doppelt: erst Düse, dann Bett.
        val minLegacy = header.withIndex()
            .filter { it.value == "minc" || it.value == "min" }
            .map { it.index }
        val maxLegacy = header.withIndex()
            .filter { it.value == "maxc" || it.value == "max" }
            .map { it.index }
        if (columnOf["nozzleMin"] == null) columnOf["nozzleMin"] = minLegacy.getOrElse(0) { -1 }
        if (columnOf["nozzleMax"] == null) columnOf["nozzleMax"] = maxLegacy.getOrElse(0) { -1 }
        if (columnOf["bedMin"] == null) columnOf["bedMin"] = minLegacy.getOrElse(1) { -1 }
        if (columnOf["bedMax"] == null) columnOf["bedMax"] = maxLegacy.getOrElse(1) { -1 }

        val required = listOf("material", "spoolWeight", "measuredWeight")
        val missingColumns = required.filter { columnOf[it] == null || columnOf[it]!! < 0 }
        if (missingColumns.isNotEmpty()) {
            return CsvImportResult(
                emptyList(),
                0,
                emptyList(),
                "In der Kopfzeile fehlen: ${missingColumns.joinToString(", ")}.",
            )
        }

        val rows = mutableListOf<CsvSpool>()
        val warnings = mutableListOf<String>()
        val usedIds = mutableSetOf<String>()
        var skipped = 0

        records.drop(headerIndex + 1).forEachIndexed { offset, record ->
            val line = headerIndex + offset + 2
            fun cell(key: String): String {
                val index = columnOf[key] ?: return ""
                return record.getOrNull(index)?.trim().orEmpty()
            }

            if (record.all { it.isBlank() }) return@forEachIndexed

            val material = cell("material")
            if (material.isBlank()) {
                // Leere Platzhalterzeilen (z. B. ID0070–ID0200) still überspringen.
                skipped++
                return@forEachIndexed
            }

            val spoolWeight = firstInt(cell("spoolWeight"))
            val measuredWeight = firstInt(cell("measuredWeight"))
            if (spoolWeight == null || measuredWeight == null) {
                skipped++
                warnings += "Zeile $line: Spule (g) oder Messwert (g) fehlt."
                return@forEachIndexed
            }

            val manufacturer = cell("manufacturer")
            val color = cell("color")
            if (manufacturer.isBlank() || color.isBlank()) {
                warnings += "Zeile $line: Hersteller oder Farbe fehlt."
            }

            val rawId = cell("id").uppercase().replace(" ", "")
            val id = if (rawId.matches(Regex("^[A-Z0-9_-]{2,24}$"))) rawId else ""
            if (id.isNotBlank() && !usedIds.add(id)) {
                skipped++
                warnings += "Zeile $line: ID $id kommt doppelt vor, Zeile wird übersprungen."
                return@forEachIndexed
            }

            val colorHex = cell("colorHex").takeIf { it.isNotBlank() }
                ?: estimateHex(color)

            val restMeters = cell("restMeters")

            val fields = mutableMapOf(
                "material" to material,
                "manufacturer" to manufacturer,
                "articleNumber" to cell("articleNumber"),
                "color" to color,
                "colorHex" to colorHex,
                "spoolWeight" to spoolWeight.toString(),
                "measuredWeight" to measuredWeight.toString(),
                "location" to cell("location"),
                "shelf" to cell("shelf"),
                "compartment" to cell("compartment"),
                "price" to normalizePrice(cell("price")),
                "source" to cell("source"),
                "note" to cell("note"),
                "printer" to cell("printer"),
                "printerSlot" to cell("printerSlot"),
                "createdAt" to (normalizeDateInput(cell("createdAt")) ?: cell("createdAt")),
                "lastDried" to cell("lastDried"),
                "locked" to parseBoolean(cell("locked")).toString(),
            )
            val density = cell("density")
            if (density.isNotBlank()) fields["density"] = density
            firstInt(cell("fillWeight"))?.let { fields["fillWeight"] = it.toString() }
            if (restMeters.isNotBlank()) fields["restMeters"] = restMeters
            firstInt(cell("firstLayerTemp"))?.let {
                fields["firstLayerTemp"] = it.toString()
            }
            firstInt(cell("dryTemp"))?.let { fields["dryTemp"] = it.toString() }
            decimal(cell("dryDuration"))?.let { fields["dryDuration"] = it.toString() }
            val nozzleMinCell = cell("nozzleMin")
            val nozzleMaxCell = cell("nozzleMax")
            firstInt(nozzleMinCell)?.let { fields["nozzleMin"] = it.toString() }
            firstInt(nozzleMaxCell)?.let { fields["nozzleMax"] = it.toString() }

            // In älteren Dateien steht der Wert für hohe Geschwindigkeit in
            // Klammern hinter dem Basiswert, z. B. 205(215).
            val fastMin = if (columnOf["nozzleFastMin"] != null) {
                firstInt(cell("nozzleFastMin"))
            } else {
                ints(nozzleMinCell).getOrNull(1)
            }
            val fastMax = if (columnOf["nozzleFastMax"] != null) {
                firstInt(cell("nozzleFastMax"))
            } else {
                ints(nozzleMaxCell).getOrNull(1)
            }
            fastMin?.let { fields["nozzleFastMin"] = it.toString() }
            fastMax?.let { fields["nozzleFastMax"] = it.toString() }

            firstInt(cell("bedMin"))?.let { fields["bedMin"] = it.toString() }
            firstInt(cell("bedMax"))?.let { fields["bedMax"] = it.toString() }
            firstInt(cell("firstLayerSpeed"))?.let {
                fields["firstLayerSpeed"] = it.toString()
            }
            val legacyPrint = firstInt(cell("printSpeed"))
            val printMin = firstInt(cell("printSpeedMin")) ?: legacyPrint
            val printMax = firstInt(cell("printSpeedMax")) ?: legacyPrint
            printMin?.let { fields["printSpeedMin"] = it.toString() }
            printMax?.let { fields["printSpeedMax"] = it.toString() }
            firstInt(cell("printSpeedFastMin"))?.let {
                fields["printSpeedFastMin"] = it.toString()
            }
            firstInt(cell("printSpeedFastMax"))?.let {
                fields["printSpeedFastMax"] = it.toString()
            }
            firstInt(cell("ironingSpeed"))?.let { fields["ironingSpeed"] = it.toString() }

            rows += CsvSpool(id = id, fields = fields)
        }

        if (rows.isEmpty()) {
            return CsvImportResult(
                emptyList(),
                skipped,
                warnings,
                "In der Datei wurden keine gültigen Spulen gefunden.",
            )
        }
        return CsvImportResult(rows = rows, skippedRows = skipped, warnings = warnings)
    }

    /**
     * Liest das öffentlich exportierte Blatt VIEW eines freigegebenen Sheets.
     *
     * Anders als [parse] ist diese Variante tolerant: Es gibt keine
     * Pflichtspalten, fehlende (ausgeblendete) Spalten bleiben leer. Jede Zeile,
     * die Material enthält, wird übernommen.
     */
    fun parseSheetView(text: String): SheetViewResult {
        val content = text.removePrefix("\uFEFF")
        if (content.isBlank()) {
            return SheetViewResult(
                emptyList(),
                "Die Tabelle hat keine Daten geliefert. Prüfe den Link.",
            )
        }
        val records = parseRecords(content, detectDelimiter(content))
        if (records.isEmpty()) {
            return SheetViewResult(emptyList(), "Die Tabelle enthält keine Daten.")
        }

        val headerIndex = records.indexOfFirst { record ->
            val names = record.map(::normalizeHeader)
            names.contains("material") ||
                names.any { name -> name in headerAliases.getValue("id") }
        }
        if (headerIndex < 0) {
            return SheetViewResult(
                emptyList(),
                "Keine passende Kopfzeile gefunden. Erwartet wird eine Spalte " +
                    "wie „Material“ oder „Spool ID #“.",
            )
        }

        val header = records[headerIndex].map(::normalizeHeader)
        fun findIndex(key: String): Int {
            val aliases = headerAliases[key].orEmpty()
            val exact = header.indexOfFirst { it in aliases }
            if (exact >= 0) return exact
            // Im öffentlichen Export kann der Titel der Tabelle der ersten
            // Überschrift vorangestellt sein (z. B. „… Spool ID #“).
            return header.indexOfFirst { name ->
                aliases.any { alias -> name.endsWith(alias) }
            }
        }

        val keys = listOf(
            "id", "material", "manufacturer", "articleNumber", "color", "colorHex",
            "nozzleMin", "nozzleMax", "nozzleFastMin", "nozzleFastMax", "bedMin", "bedMax",
            "firstLayerTemp", "firstLayerSpeed", "printSpeedMin", "printSpeedMax",
            "printSpeedFastMin", "printSpeedFastMax", "printSpeed", "ironingSpeed",
            "density", "spoolWeight", "fillWeight", "measuredWeight", "remainingWeight",
            "restMeters", "location", "shelf", "compartment", "price", "source", "note",
            "printer", "printerSlot", "createdAt", "lastDried", "dryTemp", "dryDuration",
            "locked",
        )
        val columnOf = keys.mapNotNull { key ->
            val index = findIndex(key)
            if (index >= 0) key to index else null
        }.toMap()
        val materialColumnPresent = columnOf.containsKey("material")

        val spools = mutableListOf<Spool>()
        val usedIds = mutableSetOf<String>()

        records.drop(headerIndex + 1).forEachIndexed { offset, record ->
            if (record.all { it.isBlank() }) return@forEachIndexed
            val line = headerIndex + offset + 2
            fun cell(key: String): String {
                val index = columnOf[key] ?: return ""
                return record.getOrNull(index)?.trim().orEmpty()
            }

            val material = cell("material")
            // Formel-Platzhalterzeilen ohne Inhalt überspringen.
            if (materialColumnPresent && material.isBlank()) return@forEachIndexed

            val rawId = cell("id").uppercase().replace(" ", "")
            var id = if (rawId.matches(Regex("^[A-Z0-9_-]{2,24}$"))) rawId else "CSV-$line"
            if (!usedIds.add(id)) {
                id = "CSV-$line"
                usedIds.add(id)
            }

            val color = cell("color")
            val legacyPrint = firstInt(cell("printSpeed"))
            spools += Spool(
                id = id,
                material = material,
                manufacturer = cell("manufacturer"),
                articleNumber = cell("articleNumber"),
                color = color,
                colorHex = cell("colorHex").ifBlank { estimateHex(color) },
                nozzleMin = firstInt(cell("nozzleMin")),
                nozzleMax = firstInt(cell("nozzleMax")),
                nozzleFastMin = firstInt(cell("nozzleFastMin")),
                nozzleFastMax = firstInt(cell("nozzleFastMax")),
                bedMin = firstInt(cell("bedMin")),
                bedMax = firstInt(cell("bedMax")),
                firstLayerTemp = firstInt(cell("firstLayerTemp")),
                firstLayerSpeed = firstInt(cell("firstLayerSpeed")),
                printSpeedMin = firstInt(cell("printSpeedMin")) ?: legacyPrint,
                printSpeedMax = firstInt(cell("printSpeedMax")) ?: legacyPrint,
                printSpeedFastMin = firstInt(cell("printSpeedFastMin")),
                printSpeedFastMax = firstInt(cell("printSpeedFastMax")),
                ironingSpeed = firstInt(cell("ironingSpeed")),
                density = decimal(cell("density")),
                spoolWeight = firstInt(cell("spoolWeight")),
                fillWeight = firstInt(cell("fillWeight")),
                measuredWeight = firstInt(cell("measuredWeight")),
                remainingWeight = firstInt(cell("remainingWeight")),
                restMeters = decimal(cell("restMeters")),
                location = cell("location"),
                shelf = cell("shelf"),
                compartment = cell("compartment"),
                price = normalizePrice(cell("price")),
                source = cell("source"),
                note = cell("note"),
                printer = cell("printer"),
                printerSlot = cell("printerSlot"),
                createdAt = normalizeDateInput(cell("createdAt")) ?: cell("createdAt"),
                lastDried = cell("lastDried"),
                dryTemp = firstInt(cell("dryTemp")),
                dryDuration = decimal(cell("dryDuration")),
                locked = parseBoolean(cell("locked")),
            )
        }

        if (spools.isEmpty()) {
            return SheetViewResult(
                emptyList(),
                "In der Tabelle wurden keine Spulen gefunden.",
            )
        }
        return SheetViewResult(spools)
    }

    private fun decimal(value: String): Double? {
        val trimmed = value.trim()
        if (trimmed.isEmpty()) return null
        val normalized = if (trimmed.contains(',') && trimmed.contains('.')) {
            trimmed.replace(".", "").replace(',', '.')
        } else {
            trimmed.replace(',', '.')
        }
        return normalized.toDoubleOrNull()
    }

    /** Schätzt einen HEX-Wert aus englischen/deutschen Farbnamen. */
    fun estimateHex(color: String): String {
        val key = color.trim().lowercase()
        return knownColors[key]
            ?: knownColors.entries.firstOrNull { key.contains(it.key) }?.value
            ?: ""
    }

    private val knownColors = mapOf(
        "pine green" to "#1F5F4B",
        "black" to "#000000",
        "schwarz" to "#000000",
        "dark brown" to "#4B2E1E",
        "white" to "#FFFFFF",
        "weiß" to "#FFFFFF",
        "weiss" to "#FFFFFF",
        "red" to "#D32F2F",
        "rot" to "#D32F2F",
        "orange" to "#F57C00",
        "clay" to "#B66A50",
        "light blue" to "#90CAF9",
        "hellblau" to "#90CAF9",
        "olive green" to "#6B7F2A",
        "grey" to "#808080",
        "gray" to "#808080",
        "grau" to "#808080",
        "navy blue" to "#1A237E",
        "apple green" to "#8BC34A",
        "cherry red" to "#B71C1C",
        "lemon yellow" to "#FFF176",
        "sky blue" to "#64B5F6",
        "mint green" to "#98E4C1",
        "violet" to "#7B1FA2",
        "violett" to "#7B1FA2",
        "yellow" to "#FDD835",
        "gelb" to "#FDD835",
        "green" to "#2E7D32",
        "grün" to "#2E7D32",
        "gruen" to "#2E7D32",
        "blue" to "#1565C0",
        "blau" to "#1565C0",
        "oak" to "#C8A165",
        "lime" to "#C6E54B",
        "transparent" to "#D9E7EA",
        "purple" to "#6A1B9A",
        "lila" to "#6A1B9A",
        "gold" to "#D4AF37",
        "bone white" to "#F2EBDC",
        "marble" to "#E3E3E0",
        "ebony" to "#2B2B2B",
        "silber" to "#C0C0C0",
        "silver" to "#C0C0C0",
        "copper" to "#B87333",
        "kupfer" to "#B87333",
        "rosewood" to "#6E2C2C",
        "skin" to "#F2C6A0",
        "natur" to "#E8DCC8",
    )

    private fun normalizeHeader(value: String): String =
        value.lowercase()
            .replace("³", "3")
            .filter { it.isLetterOrDigit() }

    private fun normalizePrice(raw: String): String = normalizePriceText(raw)

    private fun detectDelimiter(text: String): Char {
        val sample = text.take(4000)
        val semicolons = sample.count { it == ';' }
        val commas = sample.count { it == ',' }
        val tabs = sample.count { it == '\t' }
        return when {
            tabs > semicolons && tabs > commas -> '\t'
            semicolons > commas -> ';'
            else -> ','
        }
    }

    private fun ints(value: String): List<Int> =
        Regex("""\d+""").findAll(value).mapNotNull { it.value.toIntOrNull() }.toList()

    private fun firstInt(value: String): Int? = ints(value).firstOrNull()

    /** RFC-4180-Parser: Anführungszeichen, doppelte Anführungszeichen, CRLF. */
    private fun parseRecords(text: String, delimiter: Char): List<List<String>> {
        val records = mutableListOf<List<String>>()
        var row = mutableListOf<String>()
        val field = StringBuilder()
        var inQuotes = false
        var index = 0

        fun endField() {
            row.add(field.toString())
            field.clear()
        }

        while (index < text.length) {
            val char = text[index]
            when {
                inQuotes -> when {
                    char == '"' && index + 1 < text.length && text[index + 1] == '"' -> {
                        field.append('"')
                        index++
                    }
                    char == '"' -> inQuotes = false
                    else -> field.append(char)
                }
                char == '"' -> inQuotes = true
                char == delimiter -> endField()
                char == '\n' -> {
                    endField()
                    records += row
                    row = mutableListOf()
                }
                char == '\r' -> Unit
                else -> field.append(char)
            }
            index++
        }
        if (field.isNotEmpty() || row.isNotEmpty()) {
            endField()
            records += row
        }
        return records
    }
}
