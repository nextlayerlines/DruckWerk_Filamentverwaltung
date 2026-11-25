package de.druckwerk.filament.scan

import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Rechnet den sichtbaren Scan-Rahmen in Bildkoordinaten um und liefert den
 * Ausschnitt für die Texterkennung.
 *
 * Die Vorschau zeigt das Kamerabild mit FILL_CENTER, also ggf. seitlich
 * beschnitten. Der Rahmen wird deshalb über die Vorschaugröße auf das
 * aufrechte Bild abgebildet, damit nur Text darin zählt.
 */
object ScanGeometry {

    /** Rechteck in normierten, aufrechten Bildkoordinaten (0..1). */
    data class NormRect(
        val left: Float,
        val top: Float,
        val right: Float,
        val bottom: Float,
    ) {
        val width: Float get() = right - left
        val height: Float get() = bottom - top

        fun contains(x: Float, y: Float): Boolean =
            x in left..right && y in top..bottom
    }

    /** Ganzzahliges Rechteck im Sensor-Bild (ungedreht). */
    data class PixelRect(
        val left: Int,
        val top: Int,
        val right: Int,
        val bottom: Int,
    ) {
        val width: Int get() = right - left
        val height: Int get() = bottom - top
        val isEmpty: Boolean get() = width <= 0 || height <= 0
    }

    /**
     * Ausschnitt für die Texterkennung. [sensor] liegt im ungedrehten
     * Kamerabild, [uprightLeft]/[uprightTop] beschreiben die Lage des
     * gedrehten Ausschnitts im aufrechten Bild.
     */
    data class CropPlan(
        val sensor: PixelRect,
        val uprightLeft: Float,
        val uprightTop: Float,
        val uprightWidth: Int,
        val uprightHeight: Int,
    )

    /**
     * Bereich des Scan-Rahmens im aufrechten Bild. [viewWidth]/[viewHeight]
     * sind die Maße der Vorschau in Pixeln; fehlen sie, wird das ganze Bild
     * als sichtbar angenommen.
     */
    fun regionNorm(
        frameWidth: Int,
        frameHeight: Int,
        viewWidth: Int,
        viewHeight: Int,
        centerY: Float,
        height: Float,
        width: Float,
    ): NormRect {
        require(frameWidth > 0 && frameHeight > 0) { "Bildgröße fehlt" }

        val visibleWidth: Float
        val visibleHeight: Float
        if (viewWidth > 0 && viewHeight > 0) {
            val scale = max(
                viewWidth.toFloat() / frameWidth,
                viewHeight.toFloat() / frameHeight,
            )
            visibleWidth = viewWidth / scale
            visibleHeight = viewHeight / scale
        } else {
            visibleWidth = frameWidth.toFloat()
            visibleHeight = frameHeight.toFloat()
        }

        val halfWidth = width * visibleWidth / frameWidth / 2f
        val center = 0.5f - (0.5f - centerY) * visibleHeight / frameHeight
        val halfHeight = height * visibleHeight / frameHeight / 2f

        return NormRect(
            left = (0.5f - halfWidth).coerceIn(0f, 1f),
            top = (center - halfHeight).coerceIn(0f, 1f),
            right = (0.5f + halfWidth).coerceIn(0f, 1f),
            bottom = (center + halfHeight).coerceIn(0f, 1f),
        )
    }

    /**
     * Ausschnitt für die Texterkennung: Rahmen plus [margin] Rand. Der Rand
     * gibt etwas Luft, damit die Schrift nicht direkt am Bildrand klebt.
     */
    fun cropPlan(
        region: NormRect,
        rotationDegrees: Int,
        sensorWidth: Int,
        sensorHeight: Int,
        margin: Float = 0.08f,
    ): CropPlan {
        val rotation = ((rotationDegrees % 360) + 360) % 360
        val sideways = rotation == 90 || rotation == 270
        val uprightWidth = if (sideways) sensorHeight else sensorWidth
        val uprightHeight = if (sideways) sensorWidth else sensorHeight

        val padX = region.width * margin
        val padY = region.height * margin
        val uLeft = ((region.left - padX) * uprightWidth)
            .roundToInt()
            .coerceIn(0, uprightWidth - 1)
        val uTop = ((region.top - padY) * uprightHeight)
            .roundToInt()
            .coerceIn(0, uprightHeight - 1)
        val uRight = ((region.right + padX) * uprightWidth)
            .roundToInt()
            .coerceIn(uLeft + 1, uprightWidth)
        val uBottom = ((region.bottom + padY) * uprightHeight)
            .roundToInt()
            .coerceIn(uTop + 1, uprightHeight)

        // Aufrechtes Rechteck zurück ins ungedrehte Sensor-Bild rechnen.
        val sensor = when (rotation) {
            90 -> PixelRect(
                left = uTop,
                top = sensorHeight - uRight,
                right = uBottom,
                bottom = sensorHeight - uLeft,
            )

            180 -> PixelRect(
                left = sensorWidth - uRight,
                top = sensorHeight - uBottom,
                right = sensorWidth - uLeft,
                bottom = sensorHeight - uTop,
            )

            270 -> PixelRect(
                left = sensorWidth - uBottom,
                top = uLeft,
                right = sensorWidth - uTop,
                bottom = uRight,
            )

            else -> PixelRect(uLeft, uTop, uRight, uBottom)
        }

        return CropPlan(
            sensor = sensor,
            uprightLeft = uLeft.toFloat(),
            uprightTop = uTop.toFloat(),
            uprightWidth = uRight - uLeft,
            uprightHeight = uBottom - uTop,
        )
    }
}
