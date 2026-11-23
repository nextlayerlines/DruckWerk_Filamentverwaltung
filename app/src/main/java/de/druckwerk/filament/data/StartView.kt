package de.druckwerk.filament.data

/** Ansicht, mit der die Übersicht nach dem Start öffnet. */
enum class StartView(val storageValue: String) {
    LIST("list"),
    GRID("grid"),
    ;

    companion object {
        fun fromStorage(value: String?): StartView =
            entries.firstOrNull { it.storageValue == value } ?: LIST
    }
}
