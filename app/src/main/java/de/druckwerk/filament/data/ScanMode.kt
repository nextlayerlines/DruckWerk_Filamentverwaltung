package de.druckwerk.filament.data

/**
 * Wie eine Spool-ID erfasst wird: über die Kamera, über einen NFC-Tag oder
 * über beides. Nur in schreibbaren Tabellen wählbar.
 */
enum class ScanMode(val storageValue: String) {
    CAMERA("camera"),
    NFC("nfc"),
    BOTH("both"),
    ;

    /** Kamera-Scanner im Scan-Bildschirm starten. */
    val usesCamera: Boolean get() = this != NFC

    /** NFC-Tags im Scan-Bildschirm lesen. */
    val usesNfc: Boolean get() = this != CAMERA

    companion object {
        fun fromStorage(value: String?): ScanMode =
            entries.firstOrNull { it.storageValue == value } ?: BOTH
    }
}
