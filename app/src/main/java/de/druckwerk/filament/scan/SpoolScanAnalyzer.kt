package de.druckwerk.filament.scan

import android.graphics.Rect
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions

/**
 * Analysiert Kamerabilder: erst Barcodes, dann OCR.
 *
 * Es werden nur Treffer akzeptiert, deren Mittelpunkt im sichtbaren
 * Scan-Rahmen liegt. Zusätzlich muss dieselbe ID in mehreren aufeinander
 * folgenden Frames erkannt werden, damit ein unscharfes Bild nicht sofort
 * einen Treffer auslöst.
 */
@OptIn(ExperimentalGetImage::class)
class SpoolScanAnalyzer(
    private val onIds: (List<String>) -> Unit,
    /** Mittelpunkt des Rahmens, relativ zur Bildhöhe (0..1). */
    private val regionCenterY: Float = 0.46f,
    /** Höhe des Rahmens, relativ zur Bildhöhe (0..1). */
    private val regionHeight: Float = 0.16f,
    /** Breite des Rahmens, relativ zur Bildbreite (0..1). */
    private val regionWidth: Float = 0.82f,
    /** So viele Frames in Folge müssen dieselbe ID sehen. */
    private val requiredHits: Int = 2,
) : ImageAnalysis.Analyzer {

    private val textRecognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    private val barcodeScanner = BarcodeScanning.getClient(
        BarcodeScannerOptions.Builder()
            .setBarcodeFormats(
                Barcode.FORMAT_CODE_128,
                Barcode.FORMAT_CODE_39,
                Barcode.FORMAT_CODE_93,
                Barcode.FORMAT_QR_CODE,
                Barcode.FORMAT_DATA_MATRIX,
                Barcode.FORMAT_EAN_13,
            )
            .build(),
    )

    @Volatile
    var enabled: Boolean = true
        set(value) {
            field = value
            if (value) resetConfirmation()
        }

    private var busy = false
    private var candidate: String? = null
    private var candidateHits = 0

    @Volatile
    private var viewWidth = 0

    @Volatile
    private var viewHeight = 0

    /** Größe der Vorschau, damit der Rahmen exakt auf das Bild abgebildet wird. */
    fun updateViewSize(width: Int, height: Int) {
        viewWidth = width
        viewHeight = height
    }

    override fun analyze(image: ImageProxy) {
        if (!enabled || busy) {
            image.close()
            return
        }
        val mediaImage = image.image ?: run {
            image.close()
            return
        }

        busy = true
        val input = InputImage.fromMediaImage(mediaImage, image.imageInfo.rotationDegrees)
        val frameWidth: Int
        val frameHeight: Int
        if (image.imageInfo.rotationDegrees == 90 || image.imageInfo.rotationDegrees == 270) {
            frameWidth = image.height
            frameHeight = image.width
        } else {
            frameWidth = image.width
            frameHeight = image.height
        }
        val found = linkedSetOf<String>()

        fun finish() {
            image.close()
            busy = false
            confirm(found)
        }

        barcodeScanner.process(input)
            .addOnSuccessListener { barcodes ->
                barcodes.forEach { barcode ->
                    if (!barcode.boundingBox.isInsideRegion(frameWidth, frameHeight)) {
                        return@forEach
                    }
                    SpoolIdParser.fromBarcode(barcode.rawValue)?.let(found::add)
                }
            }
            .addOnCompleteListener {
                textRecognizer.process(input)
                    .addOnSuccessListener { text ->
                        text.textBlocks.forEach { block ->
                            block.lines.forEach { line ->
                                if (!line.boundingBox.isInsideRegion(frameWidth, frameHeight)) {
                                    return@forEach
                                }
                                found += SpoolIdParser.fromText(line.text)
                            }
                        }
                    }
                    .addOnCompleteListener { finish() }
            }
    }

    private fun Rect?.isInsideRegion(frameWidth: Int, frameHeight: Int): Boolean {
        if (this == null || frameWidth <= 0 || frameHeight <= 0) return false
        val nx = exactCenterX() / frameWidth
        val ny = exactCenterY() / frameHeight

        // PreviewView zeigt das Bild mit FILL_CENTER: der sichtbare Ausschnitt
        // ist ggf. seitlich beschnitten. Der Rahmen wird von Bildschirm- in
        // Bildkoordinaten umgerechnet.
        val visibleWidth: Float
        val visibleHeight: Float
        if (viewWidth > 0 && viewHeight > 0) {
            val scale = maxOf(
                viewWidth.toFloat() / frameWidth,
                viewHeight.toFloat() / frameHeight,
            )
            visibleWidth = viewWidth / scale
            visibleHeight = viewHeight / scale
        } else {
            visibleWidth = frameWidth.toFloat()
            visibleHeight = frameHeight.toFloat()
        }
        val halfWidth = regionWidth * visibleWidth / frameWidth / 2f
        val centerY = 0.5f - (0.5f - regionCenterY) * visibleHeight / frameHeight
        val halfHeight = regionHeight * visibleHeight / frameHeight / 2f

        return nx in (0.5f - halfWidth)..(0.5f + halfWidth) &&
            ny in (centerY - halfHeight)..(centerY + halfHeight)
    }

    /**
     * Zählt, wie oft dieselbe ID direkt hintereinander erkannt wurde. Erst ab
     * [requiredHits] Treffern wird sie gemeldet.
     */
    private fun confirm(found: Set<String>) {
        if (found.isEmpty()) {
            resetConfirmation()
            return
        }
        val chosen = found.firstOrNull { it == candidate } ?: found.first()
        if (chosen == candidate) {
            candidateHits++
        } else {
            candidate = chosen
            candidateHits = 1
        }
        if (candidateHits >= requiredHits) {
            resetConfirmation()
            onIds(listOf(chosen))
        }
    }

    private fun resetConfirmation() {
        candidate = null
        candidateHits = 0
    }

    fun close() {
        textRecognizer.close()
        barcodeScanner.close()
    }
}
