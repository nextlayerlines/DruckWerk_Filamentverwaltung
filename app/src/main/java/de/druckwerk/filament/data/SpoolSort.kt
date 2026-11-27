package de.druckwerk.filament.data

/** Sortierung der Spulenliste in der Übersicht. */
enum class SpoolSort(val storageValue: String) {
    /** Nach Spool-ID (natürliche Reihenfolge, wie im Sheet). */
    ID("id"),

    /** Wenig Rest zuerst – die leersten Spulen oben. */
    REMAINING("remaining"),

    /** Alphabetisch nach Material und Farbe. */
    NAME("name"),
    ;

    companion object {
        fun fromStorage(value: String?): SpoolSort =
            entries.firstOrNull { it.storageValue == value } ?: ID
    }
}
