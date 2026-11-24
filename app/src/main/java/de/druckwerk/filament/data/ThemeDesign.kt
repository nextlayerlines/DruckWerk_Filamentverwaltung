package de.druckwerk.filament.data

/**
 * Farbschema der App. Unabhängig vom Hell-/Dunkelmodus ([ThemeMode]) lässt
 * sich eines dieser Designs wählen; jedes Design hat eine helle und eine
 * dunkle Variante.
 */
enum class ThemeDesign(
    val storageValue: String,
    val label: String,
    val tagline: String,
) {
    PETROL_COPPER(
        storageValue = "petrol-copper",
        label = "Petrol & Copper",
        tagline = "Tiefes Petrol mit warmen Kupfer-Akzenten – das bisherige Design.",
    ),
    CLEAN_SLATE_INDIGO(
        storageValue = "clean-slate-indigo",
        label = "Clean Slate & Indigo",
        tagline = "Ruhige Slate-Flächen mit klarem Indigo und sanften Schatten.",
    );

    companion object {
        fun fromStorage(value: String?): ThemeDesign =
            entries.firstOrNull { it.storageValue == value } ?: PETROL_COPPER
    }
}
