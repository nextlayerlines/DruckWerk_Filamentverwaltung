package de.druckwerk.filament.data

import kotlinx.serialization.Serializable

/** Volumen pro Meter 1,75-mm-Filament in cm³: π · (0,175/2)² · 100 = π · 49/64. */
val FILAMENT_CM3_PER_METER = Math.PI * 49.0 / 64.0

/**
 * Eine Filamentspule. Die Feldnamen entsprechen 1:1 den Spalten im Google-Sheet
 * (siehe apps-script/Code.gs und README.md).
 */
@Serializable
data class Spool(
    val id: String = "",
    val material: String = "",
    val manufacturer: String = "",
    val articleNumber: String = "",
    val color: String = "",
    val colorHex: String = "",
    val nozzleMin: Int? = null,
    val nozzleMax: Int? = null,
    val nozzleFastMin: Int? = null,
    val nozzleFastMax: Int? = null,
    val bedMin: Int? = null,
    val bedMax: Int? = null,
    val firstLayerSpeed: Int? = null,
    val printSpeed: Int? = null,
    val ironingSpeed: Int? = null,
    val density: Double? = null,
    val spoolWeight: Int? = null,
    val fillWeight: Int? = null,
    val measuredWeight: Int? = null,
    val remainingWeight: Int? = null,
    val restMeters: Double? = null,
    val location: String = "",
    val shelf: String = "",
    val compartment: String = "",
    val price: String = "",
    val source: String = "",
    val note: String = "",
) {
    /** Restgewicht: aus der Tabelle oder – falls die Formel (noch) nicht gerechnet hat – selbst berechnet. */
    val remaining: Int?
        get() = remainingWeight
            ?: if (measuredWeight != null && spoolWeight != null) {
                (measuredWeight - spoolWeight).coerceAtLeast(0)
            } else {
                null
            }

    val displayName: String
        get() = listOf(material, color)
            .filter { it.isNotBlank() }
            .joinToString(" ")
            .ifBlank { id }

    /** Lokale, optimistische Anwendung von Feldänderungen (gleiche Keys wie im Apps-Script). */
    fun withFields(fields: Map<String, String>): Spool {
        fun text(key: String, fallback: String): String =
            if (fields.containsKey(key)) fields[key].orEmpty() else fallback

        fun int(key: String, fallback: Int?): Int? =
            if (fields.containsKey(key)) fields[key]?.trim()?.toIntOrNull() else fallback

        fun double(key: String, fallback: Double?): Double? =
            if (fields.containsKey(key)) {
                fields[key]?.trim()?.replace(',', '.')?.toDoubleOrNull()
            } else {
                fallback
            }

        val newMeasured = int("measuredWeight", measuredWeight)
        val newSpool = int("spoolWeight", spoolWeight)
        val newDensity = double("density", density)
        val newRemaining = when {
            newMeasured != null && newSpool != null -> (newMeasured - newSpool).coerceAtLeast(0)
            fields.containsKey("measuredWeight") || fields.containsKey("spoolWeight") -> null
            else -> remainingWeight
        }
        val newRestMeters = when {
            newRemaining != null && newDensity != null && newDensity > 0 ->
                newRemaining / (newDensity * FILAMENT_CM3_PER_METER)
            fields.containsKey("density") ||
                fields.containsKey("measuredWeight") ||
                fields.containsKey("spoolWeight") -> null
            else -> restMeters
        }

        return copy(
            material = text("material", material),
            manufacturer = text("manufacturer", manufacturer),
            articleNumber = text("articleNumber", articleNumber),
            color = text("color", color),
            colorHex = text("colorHex", colorHex),
            nozzleMin = int("nozzleMin", nozzleMin),
            nozzleMax = int("nozzleMax", nozzleMax),
            nozzleFastMin = int("nozzleFastMin", nozzleFastMin),
            nozzleFastMax = int("nozzleFastMax", nozzleFastMax),
            bedMin = int("bedMin", bedMin),
            bedMax = int("bedMax", bedMax),
            firstLayerSpeed = int("firstLayerSpeed", firstLayerSpeed),
            printSpeed = int("printSpeed", printSpeed),
            ironingSpeed = int("ironingSpeed", ironingSpeed),
            density = double("density", density),
            spoolWeight = newSpool,
            fillWeight = int("fillWeight", fillWeight),
            measuredWeight = newMeasured,
            remainingWeight = newRemaining,
            restMeters = newRestMeters,
            location = text("location", location),
            shelf = text("shelf", shelf),
            compartment = text("compartment", compartment),
            price = text("price", price),
            source = text("source", source),
            note = text("note", note),
        )
    }
}

@Serializable
data class RpcRequest(
    val secret: String,
    val action: String,
    val id: String? = null,
    val fields: Map<String, String>? = null,
)

@Serializable
data class RpcResponse(
    val ok: Boolean,
    val error: String? = null,
    val id: String? = null,
    val spools: List<Spool> = emptyList(),
    val prepared: Boolean? = null,
    val migrated: Boolean? = null,
    val viewCreated: Boolean? = null,
    val viewAdopted: Boolean? = null,
    val sheet: String? = null,
    val message: String? = null,
    val version: String? = null,
)

data class PrepareResult(
    val prepared: Boolean,
    val sheet: String,
    val migrated: Boolean = false,
    val viewCreated: Boolean = false,
    val viewAdopted: Boolean = false,
    val version: String? = null,
)
