package de.druckwerk.filament.data

/**
 * Stärke der kurzen Vibration beim Erkennen einer gescannten ID und nach
 * einem erfolgreichen NFC-Schreibvorgang.
 *
 * [amplitude] ist die Android-Amplitudestufe (1–255). Geräte ohne
 * Amplitudensteuerung nutzen die Standardstärke.
 */
enum class ScanVibration(val storageValue: String, val amplitude: Int) {
    LIGHT("light", 70),
    MEDIUM("medium", 150),
    STRONG("strong", 255),
    ;

    companion object {
        fun fromStorage(value: String?): ScanVibration =
            entries.firstOrNull { it.storageValue == value } ?: MEDIUM
    }
}
