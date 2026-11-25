package de.druckwerk.filament.scan

/**
 * Erkennt Spool-IDs in OCR-Text und Barcodes.
 *
 * Unterstützt bewusst nur IDs mit "ID"-Präfix (z. B. "ID0001", "ID 0001", "1D0001"),
 * damit Zahlen aus Temperatur-/Gewichtsangaben nicht als ID durchgehen.
 * Häufige OCR-Verwechslungen (O/0, I/1, S/5, B/8, T/7) werden korrigiert.
 *
 * Bleibt trotzdem ein Zeichen unklar (z. B. ein handschriftliches "7", das
 * ML Kit als Buchstaben liest), kann der Aufrufer mit [isKnown] die
 * vorhandenen IDs übergeben. Dann wird das Zeichen durch die Ziffer ersetzt,
 * die zu genau einer vorhandenen ID führt.
 */
object SpoolIdParser {

    private val prefixed = Regex(
        pattern = """(?i)(?:^|[^A-Z0-9])(?:I[\s._:\-#]*[DL0]|1[\s._:\-#]*D|L[\s._:\-#]*[D0])[\s._:\-#]*([A-Z0-9](?:[\s._:\-#]?[A-Z0-9]){0,7})(?![A-Z0-9])""",
    )

    private val digitMap = mapOf(
        'O' to '0',
        'Q' to '0',
        'D' to '0',
        'I' to '1',
        'L' to '1',
        '|' to '1',
        'Z' to '2',
        'S' to '5',
        'B' to '8',
        'G' to '6',
        'T' to '7',
    )

    /** Kandidaten aus einem erkannten Textblock. */
    fun fromText(text: String, isKnown: ((String) -> Boolean)? = null): List<String> =
        prefixed.findAll(text)
            .mapNotNull { resolve(it.groupValues[1], isKnown) }
            .distinct()
            .toList()

    /** Barcodes dürfen auch reine Zahlen enthalten ("0001"). */
    fun fromBarcode(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val compact = raw.trim().uppercase().replace(Regex("[^A-Z0-9]"), "")
        val body = stripPrefix(compact)
        if (body.length in 3..6 && body.all { it.isDigit() }) {
            return pad(body)
        }
        return normalizeToken(compact)
    }

    /**
     * Erkennt eine Zeile, die nur aus einer Zahl besteht ("0007"). Damit
     * werden Etiketten erkannt, auf denen die ID ohne "ID"-Präfix steht.
     * Der Aufrufer prüft, ob die ID in der Tabelle vorkommt.
     */
    fun fromBareLine(text: String): String? {
        val token = text.trim().trim('.', ',', ':', ';', '#', '-', '_', '|', ' ')
        if (token.length !in 3..6 || !token.all { it.isDigit() }) return null
        return pad(token)
    }

    fun normalizeToken(raw: String, minDigits: Int = 3): String? {
        var token = raw.trim().uppercase().replace(Regex("[^A-Z0-9]"), "")
        token = stripPrefix(token)
        val digits = token.map { digitMap[it] ?: it }.filter { it.isDigit() }
        if (digits.size !in minDigits..6) return null
        return pad(digits.joinToString(""))
    }

    /** Für manuelle Eingabe: "ID0001", "0001", "id 1" … */
    fun normalizeManual(input: String): String? {
        val compact = input.trim().uppercase().replace(Regex("[\\s._:\\-]"), "")
        if (compact.isEmpty()) return null
        // Präfix zuerst entfernen, damit auch "id 12" → "ID0012" funktioniert.
        val body = stripPrefix(compact)
        if (body.all { it.isDigit() } && body.length in 1..6) {
            return pad(body)
        }
        return normalizeToken(compact)
    }

    /**
     * Wandelt den Text nach dem Präfix in eine ID um. Unbekannte Zeichen
     * werden zu Platzhaltern; mit [isKnown] lässt sich daraus die passende
     * vorhandene ID ableiten.
     */
    private fun resolve(raw: String, isKnown: ((String) -> Boolean)?): String? {
        var token = raw.trim().uppercase().replace(Regex("[^A-Z0-9]"), "")
        token = stripPrefix(token)
        if (token.isEmpty()) return null

        val pattern = StringBuilder()
        var unknown = 0
        token.forEach { char ->
            when {
                char.isDigit() -> pattern.append(char)
                digitMap[char] != null -> pattern.append(digitMap.getValue(char))
                else -> {
                    pattern.append('?')
                    unknown++
                }
            }
        }
        if (pattern.length !in 1..6) return null
        if (unknown == 0) return pad(pattern.toString())
        if (isKnown == null || unknown > 2 || pattern.length < 3) return null

        val matches = mutableListOf<String>()
        val combinations = if (unknown == 1) 10 else 100
        for (value in 0 until combinations) {
            var rest = value
            val digits = StringBuilder()
            pattern.forEach { char ->
                if (char == '?') {
                    digits.append('0' + rest % 10)
                    rest /= 10
                } else {
                    digits.append(char)
                }
            }
            val id = pad(digits.toString()) ?: continue
            if (isKnown(id)) matches += id
        }
        // Nur eindeutige Treffer übernehmen, sonst lieber nichts melden.
        return matches.distinct().singleOrNull()
    }

    /** "7" → "ID0007"; "0000" ist keine echte Spool-ID und wird verworfen. */
    private fun pad(digits: String): String? {
        if (digits.length !in 1..6) return null
        if (digits.all { it == '0' }) return null
        return "ID" + digits.padStart(4, '0')
    }

    private fun stripPrefix(token: String): String = when {
        token.startsWith("ID") -> token.drop(2)
        token.startsWith("1D") -> token.drop(2)
        token.startsWith("LD") -> token.drop(2)
        token.startsWith("L0") -> token.drop(2)
        else -> token
    }
}
