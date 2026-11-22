package de.druckwerk.filament.ui

/**
 * Übersetzt englische Farbbezeichnungen aus dem Bestand in deutsche Suchbegriffe.
 * Die Originalbezeichnung wird weiterhin durchsucht; diese Begriffe kommen
 * zusätzlich dazu (z. B. „Black“ → „schwarz“).
 */
private val colorTranslations: Map<String, List<String>> = mapOf(
    "black" to listOf("schwarz"),
    "white" to listOf("weiß", "weiss"),
    "red" to listOf("rot"),
    "blue" to listOf("blau"),
    "green" to listOf("grün", "gruen"),
    "yellow" to listOf("gelb"),
    "orange" to listOf("orange"),
    "grey" to listOf("grau"),
    "gray" to listOf("grau"),
    "brown" to listOf("braun"),
    "pink" to listOf("rosa", "pink"),
    "purple" to listOf("lila", "violett"),
    "violet" to listOf("violett", "lila"),
    "silver" to listOf("silber"),
    "gold" to listOf("gold"),
    "copper" to listOf("kupfer"),
    "bronze" to listOf("bronze"),
    "lime" to listOf("limette", "limettengrün"),
    "mint" to listOf("minze", "minz"),
    "navy" to listOf("marine"),
    "sky" to listOf("himmel"),
    "light" to listOf("hell"),
    "dark" to listOf("dunkel"),
    "olive" to listOf("oliv"),
    "pine" to listOf("kiefer", "kiefern"),
    "apple" to listOf("apfel"),
    "lemon" to listOf("zitrone", "zitronen"),
    "cherry" to listOf("kirsche", "kirsch"),
    "bone" to listOf("knochen"),
    "ebony" to listOf("ebenholz"),
    "oak" to listOf("eiche"),
    "rosewood" to listOf("rosenholz"),
    "clay" to listOf("ton"),
    "marble" to listOf("marmor"),
    "skin" to listOf("haut", "hautfarbe"),
    "transparent" to listOf("transparent", "klar"),
    "clear" to listOf("klar", "transparent"),
    "natural" to listOf("natur"),
    "beige" to listOf("beige"),
    "turquoise" to listOf("türkis", "tuerkis"),
    "cyan" to listOf("türkis", "tuerkis"),
)

/** Liefert deutsche Suchbegriffe zu einer englischen Farbbezeichnung. */
internal fun colorSearchText(color: String): String {
    if (color.isBlank()) return ""
    val tokens = color.lowercase()
        .split(Regex("[^a-zäöüß]+"))
        .filter { it.isNotEmpty() }

    val terms = mutableListOf<String>()
    tokens.forEach { token ->
        colorTranslations[token]?.let { terms.addAll(it) }
    }
    // Zusammengesetzte Farben wie „Light Blue“ → „hellblau“.
    tokens.zipWithNext().forEach { (first, second) ->
        val left = colorTranslations[first] ?: return@forEach
        val right = colorTranslations[second] ?: return@forEach
        left.forEach { prefix ->
            right.forEach { base -> terms.add(prefix + base) }
        }
    }
    return terms.distinct().joinToString(" ")
}
