package de.druckwerk.filament.nfc

import de.druckwerk.filament.scan.SpoolIdParser

/**
 * Inhalt eines NFC-Tags für eine Spule.
 *
 * Der Tag trägt einen NDEF-Textrecord (`text/plain`) mit dem Klartext
 * `DruckWerk(ID0041)`. So lässt er sich auch mit anderen Apps lesen und
 * bleibt nach dem Schreiben weiter beschreibbar.
 */
object NfcSpoolTag {

    /** Erkennungsmerkmal der App am Anfang des Tag-Texts. */
    const val PREFIX = "DruckWerk("

    /** Abschluss des Tag-Texts. */
    const val SUFFIX = ")"

    /** Früheres Format `DruckWerk - ID0041`; wird weiterhin gelesen. */
    const val LEGACY_PREFIX = "DruckWerk - "

    /** MIME-Typ des NDEF-Textrecords. */
    const val MIME_TYPE = "text/plain"

    /**
     * Eigener MIME-Typ für den Start der App. Er steht als erster Record auf
     * dem Tag, damit Android nur DruckWerk-Tags die App öffnen lässt; der
     * Textrecord bleibt als zweiter Record für andere Apps erhalten.
     */
    const val LAUNCH_MIME_TYPE = "application/vnd.druckwerk.spool"

    /** Sprachcode im NDEF-Textrecord (deutsch). */
    const val LANGUAGE = "de"

    /** Text, der auf den Tag geschrieben wird, z. B. `DruckWerk(ID0041)`. */
    fun payload(id: String): String = PREFIX + id.trim().uppercase() + SUFFIX

    /**
     * Liest die Spool-ID aus einem Tag-Text.
     *
     * Akzeptiert `DruckWerk(ID0041)`, das frühere `DruckWerk - ID0041`
     * (jeweils ohne Rücksicht auf Groß-/Kleinschreibung) und als Fallback
     * eine nackte ID wie `ID0041` oder `0041`. Fremder Text ohne ID-Bezug
     * ergibt null.
     */
    fun parse(text: String?): String? {
        val raw = text?.trim().orEmpty()
        if (raw.isEmpty()) return null
        val body = when {
            raw.startsWith(PREFIX, ignoreCase = true) &&
                raw.endsWith(SUFFIX) -> {
                raw.substring(PREFIX.length, raw.length - SUFFIX.length).trim()
            }
            raw.startsWith(LEGACY_PREFIX, ignoreCase = true) -> {
                raw.substring(LEGACY_PREFIX.length).trim()
            }
            else -> raw
        }
        return parseBare(body)
    }

    /** Nur `ID…` oder reine Ziffern gelten als Spool-ID. */
    private fun parseBare(body: String): String? {
        val compact = body.uppercase().replace(Regex("[\\s._:\\-]"), "")
        if (compact.isEmpty()) return null
        if (!compact.startsWith("ID") && !compact.all { it.isDigit() }) return null
        return SpoolIdParser.normalizeManual(compact)
    }
}
