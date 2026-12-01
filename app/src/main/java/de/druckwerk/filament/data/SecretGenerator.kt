package de.druckwerk.filament.data

import java.security.SecureRandom

/**
 * Erzeugt Secrets für die Apps-Script-Web-App.
 *
 * Das Secret wird als JSON-Feld übertragen und vom Skript zeichengenau
 * verglichen. Grundsätzlich sind daher alle Zeichen erlaubt. Für kopierte
 * Links und die im README gezeigte Query-Schreibweise sind aber URL-sichere
 * Zeichen am robustesten, deshalb verwendet der Generator nur Buchstaben,
 * Ziffern und `- _ . ~`.
 */
object SecretGenerator {
    const val DEFAULT_LENGTH = 40
    const val ALLOWED_CHARACTERS =
        "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_.~"

    private val random = SecureRandom()

    fun generate(length: Int = DEFAULT_LENGTH): String {
        val size = length.coerceAtLeast(8)
        return buildString(size) {
            repeat(size) {
                append(ALLOWED_CHARACTERS[random.nextInt(ALLOWED_CHARACTERS.length)])
            }
        }
    }
}
