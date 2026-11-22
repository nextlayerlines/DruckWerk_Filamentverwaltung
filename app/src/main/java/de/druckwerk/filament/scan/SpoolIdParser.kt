package de.druckwerk.filament.scan

/**
 * Erkennt Spool-IDs in OCR-Text und Barcodes.
 *
 * Unterstützt bewusst nur IDs mit "ID"-Präfix (z. B. "ID0001", "ID 0001", "1D0001"),
 * damit Zahlen aus Temperatur-/Gewichtsangaben nicht als ID durchgehen.
 * Häufige OCR-Verwechslungen (O/0, I/1, S/5, B/8) werden korrigiert.
 */
object SpoolIdParser {

    private val prefixed = Regex(
        pattern = """(?i)(?:^|[^A-Z0-9])(?:I[\s._:\-#]*[DL0]|1[\s._:\-#]*D|L[\s._:\-#]*[D0])[\s._:\-#]*([A-Z0-9](?:[\s._:\-#]?[A-Z0-9]){1,7})(?![A-Z0-9])""",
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
    )

    /** Kandidaten aus einem erkannten Textblock. */
    fun fromText(text: String): List<String> =
        prefixed.findAll(text)
            .mapNotNull { normalizeToken(it.groupValues[1]) }
            .distinct()
            .toList()

    /** Barcodes dürfen auch reine Zahlen enthalten ("0001"). */
    fun fromBarcode(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val compact = raw.trim().uppercase().replace(Regex("[^A-Z0-9]"), "")
        val body = stripPrefix(compact)
        if (body.length in 3..6 && body.all { it.isDigit() }) {
            return "ID" + body.padStart(4, '0')
        }
        return normalizeToken(compact)
    }

    fun normalizeToken(raw: String): String? {
        var token = raw.trim().uppercase().replace(Regex("[^A-Z0-9]"), "")
        if (token.length < 2) return null
        token = stripPrefix(token)
        val digits = token.map { digitMap[it] ?: it }.filter { it.isDigit() }
        if (digits.size !in 3..6) return null
        return "ID" + digits.joinToString("").padStart(4, '0')
    }

    /** Für manuelle Eingabe: "ID0001", "0001", "id 1" … */
    fun normalizeManual(input: String): String? {
        val compact = input.trim().uppercase().replace(Regex("[\\s._:\\-]"), "")
        if (compact.isEmpty()) return null
        // Präfix zuerst entfernen, damit auch "id 12" → "ID0012" funktioniert.
        val body = stripPrefix(compact)
        if (body.all { it.isDigit() } && body.length in 1..6) {
            return "ID" + body.padStart(4, '0')
        }
        return normalizeToken(compact)
    }

    private fun stripPrefix(token: String): String = when {
        token.startsWith("ID") -> token.drop(2)
        token.startsWith("1D") -> token.drop(2)
        token.startsWith("LD") -> token.drop(2)
        token.startsWith("L0") -> token.drop(2)
        else -> token
    }
}
