package de.druckwerk.filament.scan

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
 * Liefert gefundene Spool-IDs gesammelt pro Frame.
 */
@OptIn(ExperimentalGetImage::class)
class SpoolScanAnalyzer(
    private val onIds: (List<String>) -> Unit,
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

    private var busy = false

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
        val found = linkedSetOf<String>()

        fun finish() {
            if (found.isNotEmpty()) onIds(found.toList())
            image.close()
            busy = false
        }

        barcodeScanner.process(input)
            .addOnSuccessListener { barcodes ->
                barcodes.forEach { barcode ->
                    SpoolIdParser.fromBarcode(barcode.rawValue)?.let(found::add)
                }
            }
            .addOnCompleteListener {
                textRecognizer.process(input)
                    .addOnSuccessListener { text ->
                        found += SpoolIdParser.fromText(text.text)
                    }
                    .addOnCompleteListener { finish() }
            }
    }

    fun close() {
        textRecognizer.close()
        barcodeScanner.close()
    }
}
