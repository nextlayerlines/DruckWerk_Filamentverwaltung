package de.druckwerk.filament.scan

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.android.gms.tasks.Task
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.util.concurrent.Executor
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Analysiert Kamerabilder: erst Barcodes, dann OCR.
 *
 * Für die Texterkennung wird der Scan-Rahmen ausgeschnitten, aufgerichtet,
 * vergrößert und mit mehr Kontrast versehen. Kleine oder mit dünnem Stift
 * geschriebene IDs erkennt ML Kit so deutlich besser. Barcodes werden weiter
 * im ganzen Bild gesucht, zählen aber nur innerhalb des Rahmens.
 *
 * Eine ID wird erst gemeldet, wenn sie innerhalb eines kurzen Zeitfensters
 * mehrfach gelesen wurde. So lösen einzelne unscharfe Frames keinen Treffer
 * aus, und leicht abweichende OCR-Ergebnisse verhindern die Erkennung nicht
 * mehr.
 */
@OptIn(ExperimentalGetImage::class)
class SpoolScanAnalyzer(
    private val executor: Executor,
    private val onIds: (List<String>) -> Unit,
    /** Mittelpunkt des Rahmens, relativ zur Bildhöhe (0..1). */
    private val regionCenterY: Float = 0.46f,
    /** Höhe des Rahmens, relativ zur Bildhöhe (0..1). */
    private val regionHeight: Float = 0.16f,
    /** Breite des Rahmens, relativ zur Bildbreite (0..1). */
    private val regionWidth: Float = 0.82f,
    /** So oft muss dieselbe ID im Zeitfenster gelesen werden. */
    private val requiredHits: Int = 2,
    /** Zeitfenster, in dem Treffer zusammengezählt werden. */
    private val voteWindowMs: Long = 1600L,
) : ImageAnalysis.Analyzer {

    private val textRecognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    private val mainHandler = Handler(Looper.getMainLooper())
    private val barcodeScanner = BarcodeScanning.getClient(
        BarcodeScannerOptions.Builder()
            .setBarcodeFormats(
                Barcode.FORMAT_CODE_128,
                Barcode.FORMAT_CODE_39,
                Barcode.FORMAT_CODE_93,
                Barcode.FORMAT_QR_CODE,
                Barcode.FORMAT_DATA_MATRIX,
                Barcode.FORMAT_EAN_13,
                Barcode.FORMAT_AZTEC,
            )
            .build(),
    )

    @Volatile
    var enabled: Boolean = true
        set(value) {
            field = value
            if (value) resetVotes()
        }

    /** IDs der aktiven Tabelle. */
    @Volatile
    var knownIds: Set<String> = emptySet()

    /** Prüft, ob eine ID in der aktiven Tabelle vorkommt. */
    fun isKnownId(id: String): Boolean = knownIds.any { it.equals(id, ignoreCase = true) }

    @Volatile
    private var busy = false

    @Volatile
    private var viewWidth = 0

    @Volatile
    private var viewHeight = 0

    private data class Vote(val id: String, val at: Long)

    private val votes = ArrayDeque<Vote>()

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
        val rotation = image.imageInfo.rotationDegrees
        val sideways = rotation == 90 || rotation == 270
        val frameWidth = if (sideways) image.height else image.width
        val frameHeight = if (sideways) image.width else image.height

        val full = runCatching { image.toBitmap() }.getOrNull()
        if (full == null) {
            image.close()
            busy = false
            return
        }

        val region = ScanGeometry.regionNorm(
            frameWidth = frameWidth,
            frameHeight = frameHeight,
            viewWidth = viewWidth,
            viewHeight = viewHeight,
            centerY = regionCenterY,
            height = regionHeight,
            width = regionWidth,
        )
        val tightPlan = ScanGeometry.cropPlan(
            region = region,
            rotationDegrees = rotation,
            sensorWidth = full.width,
            sensorHeight = full.height,
            margin = TIGHT_MARGIN,
        )
        val tight = runCatching { buildOcrBitmap(full, tightPlan, rotation) }.getOrNull()
        if (tight == null) {
            full.recycle()
            image.close()
            busy = false
            return
        }

        // Zweiter Ausschnitt mit viel Rand: fängt große Handschrift ein, die
        // über den Rahmen hinausgeht.
        val widePlan = ScanGeometry.cropPlan(
            region = region,
            rotationDegrees = rotation,
            sensorWidth = full.width,
            sensorHeight = full.height,
            margin = WIDE_MARGIN,
        )
        val wide = runCatching { buildOcrBitmap(full, widePlan, rotation) }.getOrNull()

        val bitmaps = listOfNotNull(full, tight, wide)
        val found = linkedSetOf<String>()
        val barcodeTask = barcodeScanner.process(InputImage.fromMediaImage(mediaImage, rotation))
        val tightTask = textRecognizer.process(InputImage.fromBitmap(tight, 0))
        val wideTask = wide?.let { textRecognizer.process(InputImage.fromBitmap(it, 0)) }

        Tasks.whenAllComplete(listOfNotNull(barcodeTask, tightTask, wideTask))
            .addOnCompleteListener {
                collectBarcodes(barcodeTask, region, frameWidth, frameHeight, found)
                collectText(tightTask, found, allowBare = true)
                if (found.isEmpty() && wideTask != null) {
                    collectText(wideTask, found, allowBare = false)
                }
                if (found.isEmpty() && enabled) {
                    // Helle Schrift auf dunklem Untergrund (z. B. weißer Stift)
                    // erkennt ML Kit im dritten Anlauf mit umgekehrten Farben.
                    secondPass(image, bitmaps, tight, found, sawText = sawAnyText(tightTask))
                } else {
                    finish(image, bitmaps, found)
                }
            }
    }

    private fun secondPass(
        image: ImageProxy,
        bitmaps: List<Bitmap>,
        tight: Bitmap,
        found: MutableSet<String>,
        sawText: Boolean,
    ) {
        val started = runCatching {
            executor.execute {
                val inverted = runCatching { invert(tight) }.getOrNull()
                if (inverted == null) {
                    finish(image, bitmaps, found)
                    return@execute
                }
                textRecognizer.process(InputImage.fromBitmap(inverted, 0))
                    .addOnCompleteListener { task ->
                        val invertedSawText = sawAnyText(task)
                        collectText(task, found, allowBare = true)
                        if (found.isEmpty()) {
                            // ML Kit hat nichts gefunden: eigene Handschrift-
                            // Erkennung auf demselben Ausschnitt versuchen.
                            // Nur wenn weder normale noch invertierte
                            // Texterkennung irgendeinen Text gesehen hat, gilt
                            // die Fläche als leer und der Erkenner wird streng.
                            val queued = runCatching {
                                executor.execute {
                                    val ids = linkedSetOf<String>()
                                    runCatching {
                                        recognizeHandwriting(
                                            tight = tight,
                                            inverted = inverted,
                                            found = ids,
                                            strict = !sawText && !invertedSawText,
                                        )
                                    }
                                    mainHandler.post {
                                        found += ids
                                        finish(image, bitmaps + inverted, found)
                                    }
                                }
                            }.isSuccess
                            if (!queued) finish(image, bitmaps + inverted, found)
                        } else {
                            finish(image, bitmaps + inverted, found)
                        }
                    }
            }
        }.isSuccess
        if (!started) finish(image, bitmaps, found)
    }

    private fun recognizeHandwriting(
        tight: Bitmap,
        inverted: Bitmap,
        found: MutableSet<String>,
        strict: Boolean,
    ) {
        val normal = runCatching {
            HandwritingIdRecognizer.recognize(tight, knownIds, strict = strict)
        }.getOrNull()
        if (normal != null) {
            found += normal
            return
        }
        val onInverted = runCatching {
            HandwritingIdRecognizer.recognize(inverted, knownIds, strict = strict)
        }.getOrNull()
        if (onInverted != null) found += onInverted
    }

    /** Hat ML Kit in diesem Durchlauf irgendeinen Text gesehen? */
    private fun sawAnyText(task: Task<Text>): Boolean =
        task.isSuccessful && task.result.text.isNotBlank()

    private fun finish(image: ImageProxy, bitmaps: List<Bitmap>, found: Set<String>) {
        runCatching { image.close() }
        bitmaps.distinct().forEach { it.recycle() }
        busy = false
        confirm(found)
    }

    private fun collectBarcodes(
        task: Task<List<Barcode>>,
        region: ScanGeometry.NormRect,
        frameWidth: Int,
        frameHeight: Int,
        found: MutableSet<String>,
    ) {
        if (!task.isSuccessful || frameWidth <= 0 || frameHeight <= 0) return
        task.result.forEach { barcode ->
            val box = barcode.boundingBox ?: return@forEach
            val x = box.exactCenterX() / frameWidth
            val y = box.exactCenterY() / frameHeight
            if (!region.contains(x, y)) return@forEach
            SpoolIdParser.fromBarcode(barcode.rawValue)?.let(found::add)
        }
    }

    private fun collectText(
        task: Task<Text>,
        found: MutableSet<String>,
        allowBare: Boolean,
    ) {
        if (!task.isSuccessful) return
        val text = task.result
        val prefixed = SpoolIdParser.fromText(text.text) { id -> isKnownId(id) }
        found += prefixed
        if (!allowBare || prefixed.isNotEmpty()) return

        // Etiketten ohne "ID"-Präfix ("0007"): nur übernehmen, wenn die ID
        // in der Tabelle vorkommt. So bleiben Temperaturen und Gewichte außen
        // vor.
        text.textBlocks.forEach { block ->
            block.lines.forEach { line ->
                SpoolIdParser.fromBareLine(line.text)
                    ?.takeIf(::isKnownId)
                    ?.let(found::add)
            }
        }
    }

    /** Schneidet den Rahmen aus, richtet ihn auf und vergrößert ihn. */
    private fun buildOcrBitmap(
        source: Bitmap,
        plan: ScanGeometry.CropPlan,
        rotation: Int,
    ): Bitmap? {
        val rect = plan.sensor
        if (rect.isEmpty) return null

        var current: Bitmap = if (
            rect.left == 0 &&
            rect.top == 0 &&
            rect.width == source.width &&
            rect.height == source.height
        ) {
            source
        } else {
            Bitmap.createBitmap(source, rect.left, rect.top, rect.width, rect.height)
        }

        try {
            if (rotation % 360 != 0) {
                val matrix = Matrix().apply { postRotate(rotation.toFloat()) }
                val upright = Bitmap.createBitmap(
                    current,
                    0,
                    0,
                    current.width,
                    current.height,
                    matrix,
                    true,
                )
                if (current !== source) current.recycle()
                current = upright
            }
            return enhance(current)
        } finally {
            if (current !== source) current.recycle()
        }
    }

    /**
     * Graustufen, mehr Kontrast und mindestens [MAX_OCR_SIDE] Pixel an der
     * langen Kante. ML Kit erkennt größere Schrift zuverlässiger.
     */
    private fun enhance(src: Bitmap): Bitmap {
        val scale = (MAX_OCR_SIDE / max(src.width, src.height).toFloat()).coerceIn(1f, 3f)
        val width = (src.width * scale).roundToInt().coerceAtLeast(1)
        val height = (src.height * scale).roundToInt().coerceAtLeast(1)

        val out = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(OCR_COLORS)
        }
        canvas.drawBitmap(src, null, Rect(0, 0, width, height), paint)
        return out
    }

    private fun invert(src: Bitmap): Bitmap {
        val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(INVERT_COLORS)
        }
        canvas.drawBitmap(src, 0f, 0f, paint)
        return out
    }

    /**
     * Zählt die zuletzt gelesenen IDs. Gemeldet wird die ID, die im Zeitfenster
     * mindestens [requiredHits] Mal vorkam. Bei Gleichstand zählt eine ID, die
     * in der Tabelle existiert, und eine vierstellige Schreibweise mehr.
     */
    @Synchronized
    private fun confirm(found: Set<String>) {
        if (!enabled || found.isEmpty()) return

        val now = SystemClock.elapsedRealtime()
        while (votes.isNotEmpty() && now - votes.first().at > voteWindowMs) {
            votes.removeFirst()
        }
        found.forEach { votes.addLast(Vote(it, now)) }
        while (votes.size > MAX_VOTES) votes.removeFirst()

        val counts = votes.groupingBy { it.id }.eachCount()
        val chosen = counts.entries
            .filter { it.value >= requiredHits }
            .maxWithOrNull(
                compareBy<Map.Entry<String, Int>>(
                    { it.value },
                    { if (isKnownId(it.key)) 1 else 0 },
                    { if (it.key.length == 6) 1 else 0 },
                ),
            )
            ?: return

        resetVotes()
        onIds(listOf(chosen.key))
    }

    @Synchronized
    private fun resetVotes() {
        votes.clear()
    }

    fun close() {
        textRecognizer.close()
        barcodeScanner.close()
    }

    private companion object {
        /** Lange Kante des Bildes, das an die Texterkennung geht. */
        const val MAX_OCR_SIDE = 1280f

        /** Rand um den Rahmen für den ersten, engen Ausschnitt. */
        const val TIGHT_MARGIN = 0.08f

        /** Rand für den zweiten Ausschnitt bei großer Schrift. */
        const val WIDE_MARGIN = 0.6f

        /** So viele Einzelmeldungen werden höchstens zwischengespeichert. */
        const val MAX_VOTES = 12

        val OCR_COLORS: ColorMatrix = ColorMatrix().apply {
            setSaturation(0f)
            val contrast = 1.35f
            val offset = 128f * (1f - contrast)
            postConcat(
                ColorMatrix(
                    floatArrayOf(
                        contrast, 0f, 0f, 0f, offset,
                        0f, contrast, 0f, 0f, offset,
                        0f, 0f, contrast, 0f, offset,
                        0f, 0f, 0f, 1f, 0f,
                    ),
                ),
            )
        }

        val INVERT_COLORS: ColorMatrix = ColorMatrix(
            floatArrayOf(
                -1f, 0f, 0f, 0f, 255f,
                0f, -1f, 0f, 0f, 255f,
                0f, 0f, -1f, 0f, 255f,
                0f, 0f, 0f, 1f, 0f,
            ),
        )
    }
}
