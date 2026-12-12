package de.druckwerk.filament.data

import kotlinx.serialization.Serializable

/** Volumen pro Meter 1,75-mm-Filament in cm³: π · (0,175/2)² · 100 = π · 49/64. */
val FILAMENT_CM3_PER_METER = Math.PI * 49.0 / 64.0

/** Liest typische Wahrheitswerte aus Sheet und CSV (TRUE, 1, Ja, x). */
fun parseBoolean(value: String): Boolean = when (value.trim().lowercase()) {
    "true", "1", "ja", "yes", "x", "gesperrt", "wahr" -> true
    else -> false
}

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
    /** Düsentemperatur der ersten Schicht in °C. */
    val firstLayerTemp: Int? = null,
    val firstLayerSpeed: Int? = null,
    val printSpeedMin: Int? = null,
    val printSpeedMax: Int? = null,
    val printSpeedFastMin: Int? = null,
    val printSpeedFastMax: Int? = null,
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
    /** Drucker, in dem die Spule aktuell eingelegt ist (leer = nicht eingelegt). */
    val printer: String = "",
    /** Slot bzw. AMS-Fach im Drucker. */
    val printerSlot: String = "",
    /** Datum, an dem die Spule angelegt wurde (ISO-Datum, z. B. 2026-11-28). */
    val createdAt: String = "",
    /** Zuletzt getrocknet am (ISO-Datum, z. B. 2026-11-28). */
    val lastDried: String = "",
    /** Empfohlene bzw. verwendete Trocknungstemperatur in °C. */
    val dryTemp: Int? = null,
    /** Dauer der Trocknung in Stunden (z. B. 4 oder 6,5). */
    val dryDuration: Double? = null,
    /** Spule ist gesperrt und wird in der Übersicht mit einem Schloss markiert. */
    val locked: Boolean = false,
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

        fun bool(key: String, fallback: Boolean): Boolean =
            if (fields.containsKey(key)) parseBoolean(fields[key].orEmpty()) else fallback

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
            firstLayerTemp = int("firstLayerTemp", firstLayerTemp),
            firstLayerSpeed = int("firstLayerSpeed", firstLayerSpeed),
            printSpeedMin = int("printSpeedMin", printSpeedMin),
            printSpeedMax = int("printSpeedMax", printSpeedMax),
            printSpeedFastMin = int("printSpeedFastMin", printSpeedFastMin),
            printSpeedFastMax = int("printSpeedFastMax", printSpeedFastMax),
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
            price = normalizePriceText(text("price", price)),
            source = text("source", source),
            note = text("note", note),
            printer = text("printer", printer),
            printerSlot = text("printerSlot", printerSlot),
            createdAt = text("createdAt", createdAt),
            lastDried = text("lastDried", lastDried),
            dryTemp = int("dryTemp", dryTemp),
            dryDuration = double("dryDuration", dryDuration),
            locked = bool("locked", locked),
        )
    }
}

/**
 * Alle beschreibbaren Felder als Map für das Backend. Wird z. B. beim
 * Rückgängigmachen eines Löschens verwendet, um die Zeile mit derselben ID
 * vollständig neu anzulegen.
 */
fun Spool.toFields(): Map<String, String> = mapOf(
    "material" to material,
    "manufacturer" to manufacturer,
    "articleNumber" to articleNumber,
    "color" to color,
    "colorHex" to colorHex,
    "nozzleMin" to nozzleMin?.toString().orEmpty(),
    "nozzleMax" to nozzleMax?.toString().orEmpty(),
    "nozzleFastMin" to nozzleFastMin?.toString().orEmpty(),
    "nozzleFastMax" to nozzleFastMax?.toString().orEmpty(),
    "bedMin" to bedMin?.toString().orEmpty(),
    "bedMax" to bedMax?.toString().orEmpty(),
    "firstLayerTemp" to firstLayerTemp?.toString().orEmpty(),
    "firstLayerSpeed" to firstLayerSpeed?.toString().orEmpty(),
    "printSpeedMin" to printSpeedMin?.toString().orEmpty(),
    "printSpeedMax" to printSpeedMax?.toString().orEmpty(),
    "printSpeedFastMin" to printSpeedFastMin?.toString().orEmpty(),
    "printSpeedFastMax" to printSpeedFastMax?.toString().orEmpty(),
    "ironingSpeed" to ironingSpeed?.toString().orEmpty(),
    "density" to density?.toString().orEmpty(),
    "spoolWeight" to spoolWeight?.toString().orEmpty(),
    "fillWeight" to fillWeight?.toString().orEmpty(),
    "measuredWeight" to measuredWeight?.toString().orEmpty(),
    "location" to location,
    "shelf" to shelf,
    "compartment" to compartment,
    "price" to normalizePriceText(price),
    "source" to source,
    "note" to note,
    "printer" to printer,
    "printerSlot" to printerSlot,
    "createdAt" to createdAt,
    "lastDried" to lastDried,
    "dryTemp" to dryTemp?.toString().orEmpty(),
    "dryDuration" to dryDuration?.toString().orEmpty(),
    "locked" to locked.toString(),
)

@Serializable
data class RpcRequest(
    val secret: String,
    val action: String,
    val id: String? = null,
    val fields: Map<String, String>? = null,
    val hidden: List<String>? = null,
)

/** Eine Spalte der Leseansicht (VIEW) mit ihrem Sichtbarkeitszustand. */
@Serializable
data class ViewColumn(
    val key: String,
    val title: String,
    val hidden: Boolean = false,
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
    val columns: List<ViewColumn> = emptyList(),
    val viewReady: Boolean? = null,
)

/** Stand der VIEW-Spalten, wie er vom Backend gelesen wurde. */
data class ViewConfig(
    val columns: List<ViewColumn>,
    val viewReady: Boolean,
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
