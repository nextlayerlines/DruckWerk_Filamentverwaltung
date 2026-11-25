package de.druckwerk.filament.scan

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScanGeometryTest {

    @Test
    fun `region without preview size uses frame fractions`() {
        val region = ScanGeometry.regionNorm(
            frameWidth = 1000,
            frameHeight = 1000,
            viewWidth = 0,
            viewHeight = 0,
            centerY = 0.5f,
            height = 0.2f,
            width = 0.8f,
        )
        assertEquals(0.1f, region.left, 0.0001f)
        assertEquals(0.9f, region.right, 0.0001f)
        assertEquals(0.4f, region.top, 0.0001f)
        assertEquals(0.6f, region.bottom, 0.0001f)
    }

    @Test
    fun `region follows cropped preview`() {
        // Vorschau 1080x2400 zeigt ein 1080x1920-Bild mit FILL_CENTER:
        // seitlich bleiben nur 864 der 1080 Pixel sichtbar.
        val region = ScanGeometry.regionNorm(
            frameWidth = 1080,
            frameHeight = 1920,
            viewWidth = 1080,
            viewHeight = 2400,
            centerY = 0.46f,
            height = 0.16f,
            width = 0.82f,
        )
        assertEquals(0.5f - 0.82f * 864f / 1080f / 2f, region.left, 0.0001f)
        assertEquals(0.46f - 0.08f, region.top, 0.0001f)
        assertEquals(0.46f + 0.08f, region.bottom, 0.0001f)
    }

    @Test
    fun `crop rect maps back to the upright region for every rotation`() {
        val sensorWidth = 1280
        val sensorHeight = 720
        val region = ScanGeometry.NormRect(0.15f, 0.42f, 0.85f, 0.58f)

        for (rotation in listOf(0, 90, 180, 270)) {
            val plan = ScanGeometry.cropPlan(
                region = region,
                rotationDegrees = rotation,
                sensorWidth = sensorWidth,
                sensorHeight = sensorHeight,
                margin = 0f,
            )
            val upright = rotateToUpright(
                plan.sensor,
                rotation,
                sensorWidth,
                sensorHeight,
            )
            assertEquals("rotation $rotation left", plan.uprightLeft, upright[0].toFloat(), 1f)
            assertEquals("rotation $rotation top", plan.uprightTop, upright[1].toFloat(), 1f)
            assertEquals(
                "rotation $rotation width",
                plan.uprightWidth,
                upright[2] - upright[0],
            )
            assertEquals(
                "rotation $rotation height",
                plan.uprightHeight,
                upright[3] - upright[1],
            )
            assertTrue("rotation $rotation inside", !plan.sensor.isEmpty)
        }
    }

    @Test
    fun `crop stays inside the sensor image`() {
        val region = ScanGeometry.NormRect(0f, 0f, 1f, 1f)
        for (rotation in listOf(0, 90, 180, 270)) {
            val plan = ScanGeometry.cropPlan(
                region = region,
                rotationDegrees = rotation,
                sensorWidth = 1280,
                sensorHeight = 720,
                margin = 0.2f,
            )
            val rect = plan.sensor
            assertTrue("rotation $rotation left", rect.left >= 0)
            assertTrue("rotation $rotation top", rect.top >= 0)
            assertTrue("rotation $rotation right", rect.right <= 1280)
            assertTrue("rotation $rotation bottom", rect.bottom <= 720)
        }
    }

    @Test
    fun `contains checks the normalized point`() {
        val region = ScanGeometry.NormRect(0.2f, 0.3f, 0.8f, 0.5f)
        assertTrue(region.contains(0.5f, 0.4f))
        assertTrue(!region.contains(0.5f, 0.6f))
        assertTrue(!region.contains(0.1f, 0.4f))
    }

    /** Dreht das Sensor-Rechteck in das aufrechte Bild zurück. */
    private fun rotateToUpright(
        rect: ScanGeometry.PixelRect,
        rotation: Int,
        sensorWidth: Int,
        sensorHeight: Int,
    ): IntArray = when (rotation) {
        90 -> intArrayOf(
            sensorHeight - rect.bottom,
            rect.left,
            sensorHeight - rect.top,
            rect.right,
        )

        180 -> intArrayOf(
            sensorWidth - rect.right,
            sensorHeight - rect.bottom,
            sensorWidth - rect.left,
            sensorHeight - rect.top,
        )

        270 -> intArrayOf(
            rect.top,
            sensorWidth - rect.right,
            rect.bottom,
            sensorWidth - rect.left,
        )

        else -> intArrayOf(rect.left, rect.top, rect.right, rect.bottom)
    }
}
