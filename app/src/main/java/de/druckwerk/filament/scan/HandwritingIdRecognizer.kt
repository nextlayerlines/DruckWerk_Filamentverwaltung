package de.druckwerk.filament.scan

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Erkennt handschriftliche Spool-IDs (z. B. „ID0007") direkt auf dem Gerät.
 *
 * ML Kit liest eine gekreuzte Handschrift-7 häufig gar nicht und liefert dann
 * z. B. „1Dooo". Dieser Erkenner arbeitet deshalb unabhängig davon:
 *
 * 1. Das Bild wird in Schwarz (Tinte) und Weiß (Papier) getrennt.
 * 2. Zusammenhängende Tintenflächen werden zu Zeichen gruppiert.
 * 3. Jedes Zeichen wird auf 32×32 normiert und mit Ziffern-Vorlagen
 *    verglichen (Druckbuchstaben, Schreibschrift und eine gezeichnete
 *    gekreuzte 7).
 * 4. Aus den Ziffernkandidaten wird die ID gebildet, die in der Tabelle
 *    vorkommt. Nur bekannte IDs werden zurückgegeben, damit ein Fehllesen
 *    keinen falschen neuen Spool anlegt.
 */
object HandwritingIdRecognizer {

    private const val GRID = 32
    private const val TEMPLATE_SIZE = 96
    private const val MAX_PIXELS = 600_000
    private const val BEAM_WIDTH = 600
    private const val HOLE_PENALTY = 0.7

    /** Liefert die erkannte, in [isKnownId] vorhandene ID oder null. */
    fun recognize(bitmap: Bitmap, isKnownId: (String) -> Boolean): String? {
        if (bitmap.width < 16 || bitmap.height < 16) return null
        val source = scaleDown(bitmap)
        try {
            val perGlyph = digitScores(source) ?: return null
            return chooseKnownId(perGlyph, isKnownId)
        } finally {
            if (source !== bitmap) source.recycle()
        }
    }

    private fun digitScores(source: Bitmap): Array<DoubleArray>? {
        val w = source.width
        val h = source.height
        val pixels = IntArray(w * h)
        source.getPixels(pixels, 0, w, 0, 0, w, h)

        val gray = IntArray(pixels.size)
        for (i in pixels.indices) {
            val c = pixels[i]
            gray[i] = (299 * ((c shr 16) and 0xFF) + 587 * ((c shr 8) and 0xFF) + 114 * (c and 0xFF)) / 1000
        }
        val threshold = otsu(gray)
        val ink = BooleanArray(gray.size) { gray[it] < threshold }

        val (labels, comps) = components(ink, w, h)
        if (comps.isEmpty()) return null

        val minArea = max(20, w * h / 25_000)
        val candidates = comps.filter { c ->
            val cw = c.width
            val ch = c.height
            c.area >= minArea &&
                c.minX > 1 && c.minY > 1 && c.maxX < w - 2 && c.maxY < h - 2 &&
                cw <= w * 0.85f && ch <= h * 0.95f && ch >= 6
        }
        if (candidates.isEmpty()) return null

        val heights = candidates.map { it.height }.sorted()
        val medianHeight = heights[heights.size / 2]
        val plausible = candidates.filter {
            it.height >= medianHeight * 0.45f && it.height <= medianHeight * 2.4f
        }
        if (plausible.isEmpty()) return null

        // Zeichen einer Zeile teilen sich die vertikale Mitte. Die größte
        // Gruppe ist die geschriebene ID.
        val clusters = ArrayList<MutableList<Component>>()
        for (c in plausible) {
            val cy = (c.minY + c.maxY) / 2.0
            var target: MutableList<Component>? = null
            for (cluster in clusters) {
                val ccy = cluster.sumOf { (it.minY + it.maxY) / 2.0 } / cluster.size
                if (abs(cy - ccy) < medianHeight * 0.6) {
                    target = cluster
                    break
                }
            }
            if (target == null) {
                target = ArrayList()
                clusters.add(target)
            }
            target.add(c)
        }
        val line = clusters.maxByOrNull { it.size } ?: return null
        if (line.size < 3) return null

        val glyphs = mergeGlyphs(line.sortedBy { it.minX }, medianHeight)
        // Erste zwei Zeichen sind das Präfix "ID" (bzw. "1D").
        if (glyphs.size < 3) return null
        val digitGlyphs = glyphs.drop(2)
        if (digitGlyphs.isEmpty() || digitGlyphs.size > 6) return null

        val glyphMasks = ArrayList<BooleanArray>(digitGlyphs.size)
        for (glyph in digitGlyphs) {
            val mask = normalizeGlyph(glyph, labels, w)
            val inkCount = mask.count { it }
            if (inkCount < 6) return null
            glyphMasks.add(mask)
        }

        val perGlyph = Array(glyphMasks.size) { index ->
            val mask = glyphMasks[index]
            val distance = distanceTransform(mask)
            val inkCount = mask.count { it }
            val holes = holeCount(mask)
            DoubleArray(10) { digit ->
                var best = Double.MAX_VALUE
                for (template in templates) {
                    if (template.digit != digit) continue
                    val score = chamfer(mask, distance, inkCount, template) +
                        HOLE_PENALTY * abs(holes - template.holes)
                    if (score < best) best = score
                }
                best
            }
        }

        return perGlyph
    }

    // ---- Zeichensegmentierung -------------------------------------------------

    private class Component(
        val label: Int,
        var minX: Int,
        var minY: Int,
        var maxX: Int,
        var maxY: Int,
        var area: Int,
    ) {
        val width: Int get() = maxX - minX + 1
        val height: Int get() = maxY - minY + 1
    }

    private class Glyph(val members: List<Component>) {
        val minX: Int = members.minOf { it.minX }
        val minY: Int = members.minOf { it.minY }
        val maxX: Int = members.maxOf { it.maxX }
        val maxY: Int = members.maxOf { it.maxY }
        val width: Int get() = maxX - minX + 1
        val height: Int get() = maxY - minY + 1
    }

    private fun components(ink: BooleanArray, w: Int, h: Int): Pair<IntArray, List<Component>> {
        val labels = IntArray(ink.size)
        val stack = IntArray(ink.size)
        val comps = ArrayList<Component>()
        var nextLabel = 0

        for (start in ink.indices) {
            if (!ink[start] || labels[start] != 0) continue
            nextLabel++
            val comp = Component(nextLabel, w, h, -1, -1, 0)
            var sp = 0
            stack[sp++] = start
            labels[start] = nextLabel
            while (sp > 0) {
                val p = stack[--sp]
                val x = p % w
                val y = p / w
                comp.area++
                if (x < comp.minX) comp.minX = x
                if (x > comp.maxX) comp.maxX = x
                if (y < comp.minY) comp.minY = y
                if (y > comp.maxY) comp.maxY = y

                for (dy in -1..1) {
                    val ny = y + dy
                    if (ny < 0 || ny >= h) continue
                    for (dx in -1..1) {
                        if (dx == 0 && dy == 0) continue
                        val nx = x + dx
                        if (nx < 0 || nx >= w) continue
                        val ni = ny * w + nx
                        if (ink[ni] && labels[ni] == 0) {
                            labels[ni] = nextLabel
                            stack[sp++] = ni
                        }
                    }
                }
            }
            if (comp.maxX >= 0) comps.add(comp)
        }
        return labels to comps
    }

    /** Fügt lose Teile (z. B. abgesetzte Striche) zu einem Zeichen zusammen. */
    private fun mergeGlyphs(sorted: List<Component>, medianHeight: Int): List<Glyph> {
        val glyphs = ArrayList<Glyph>()
        for (c in sorted) {
            val last = glyphs.lastOrNull()
            val gap = if (last == null) Int.MAX_VALUE else c.minX - last.maxX - 1
            if (last != null && gap < medianHeight * 0.08f && verticalOverlap(last, c) > 0.2f) {
                glyphs[glyphs.size - 1] = Glyph(last.members + c)
            } else {
                glyphs.add(Glyph(listOf(c)))
            }
        }
        return glyphs
    }

    private fun verticalOverlap(a: Glyph, b: Component): Float {
        val top = max(a.minY, b.minY)
        val bottom = min(a.maxY, b.maxY)
        val inter = bottom - top + 1
        if (inter <= 0) return 0f
        return inter.toFloat() / min(a.height, b.height)
    }

    private fun normalizeGlyph(glyph: Glyph, labels: IntArray, w: Int): BooleanArray {
        val result = BooleanArray(GRID * GRID)
        val bw = glyph.width
        val bh = glyph.height
        if (bw <= 0 || bh <= 0) return result
        val scale = min((GRID - 2.0) / bw, (GRID - 2.0) / bh)
        val nw = max(1, (bw * scale).roundToInt())
        val nh = max(1, (bh * scale).roundToInt())
        val ox = (GRID - nw) / 2
        val oy = (GRID - nh) / 2
        val step = max(1, ceil(scale).toInt())

        for (y in glyph.minY..glyph.maxY) {
            val row = y * w
            for (x in glyph.minX..glyph.maxX) {
                val label = labels[row + x]
                if (label == 0) continue
                if (glyph.members.none { it.label == label }) continue
                val nx = ox + ((x - glyph.minX) * scale).toInt()
                val ny = oy + ((y - glyph.minY) * scale).toInt()
                for (dy in 0 until step) {
                    val py = ny + dy
                    if (py !in 0 until GRID) continue
                    for (dx in 0 until step) {
                        val px = nx + dx
                        if (px in 0 until GRID) result[py * GRID + px] = true
                    }
                }
            }
        }
        return result
    }

    // ---- Ähnlichkeit ----------------------------------------------------------

    private class Template(
        val digit: Int,
        val mask: BooleanArray,
        val distance: FloatArray,
        val inkCount: Int,
        val holes: Int,
    )

    private fun chamfer(mask: BooleanArray, distance: FloatArray, inkCount: Int, template: Template): Double {
        if (inkCount == 0 || template.inkCount == 0) return 99.0
        var forward = 0.0
        for (i in mask.indices) if (mask[i]) forward += template.distance[i]
        var backward = 0.0
        for (i in template.mask.indices) if (template.mask[i]) backward += distance[i]
        return (forward / inkCount + backward / template.inkCount) / 2.0
    }

    private fun distanceTransform(mask: BooleanArray): FloatArray {
        val d = FloatArray(GRID * GRID) { if (mask[it]) 0f else 1e9f }
        for (y in 0 until GRID) {
            for (x in 0 until GRID) {
                val i = y * GRID + x
                if (d[i] == 0f) continue
                var best = d[i]
                if (x > 0) best = min(best, d[i - 1] + 1f)
                if (y > 0) best = min(best, d[i - GRID] + 1f)
                if (x > 0 && y > 0) best = min(best, d[i - GRID - 1] + 1.414f)
                if (x < GRID - 1 && y > 0) best = min(best, d[i - GRID + 1] + 1.414f)
                d[i] = best
            }
        }
        for (y in GRID - 1 downTo 0) {
            for (x in GRID - 1 downTo 0) {
                val i = y * GRID + x
                if (d[i] == 0f) continue
                var best = d[i]
                if (x < GRID - 1) best = min(best, d[i + 1] + 1f)
                if (y < GRID - 1) best = min(best, d[i + GRID] + 1f)
                if (x < GRID - 1 && y < GRID - 1) best = min(best, d[i + GRID + 1] + 1.414f)
                if (x > 0 && y < GRID - 1) best = min(best, d[i + GRID - 1] + 1.414f)
                d[i] = best
            }
        }
        return d
    }

    // ---- Entscheidung ---------------------------------------------------------

    /**
     * Wählt aus den Ziffernkandidaten die ID mit dem kleinsten Gesamtabstand,
     * die in der Tabelle vorkommt. Ohne Treffer wird bewusst nichts gemeldet.
     */
    internal fun chooseKnownId(perGlyph: Array<DoubleArray>, isKnownId: (String) -> Boolean): String? {
        val n = perGlyph.size
        if (n == 0) return null

        var bestId: String? = null
        var bestScore = Double.MAX_VALUE

        fun consider(id: String, score: Double) {
            if (score < bestScore && isKnownId(id)) {
                bestScore = score
                bestId = id
            }
        }

        if (n <= 5) {
            val total = pow10(n)
            val digits = CharArray(n)
            for (combo in 0 until total) {
                var rest = combo
                var score = 0.0
                for (i in n - 1 downTo 0) {
                    val digit = rest % 10
                    rest /= 10
                    digits[i] = '0' + digit
                    score += perGlyph[i][digit]
                }
                val id = padId(String(digits)) ?: continue
                consider(id, score)
            }
            return bestId
        }

        // Lange IDs: nur die besten Teilfolgen weiterverfolgen.
        var beams = listOf("" to 0.0)
        for (index in 0 until n) {
            val next = ArrayList<Pair<String, Double>>(beams.size * 10)
            for ((prefix, score) in beams) {
                for (digit in 0..9) {
                    next.add((prefix + digit) to (score + perGlyph[index][digit]))
                }
            }
            next.sortBy { it.second }
            beams = if (next.size > BEAM_WIDTH) next.subList(0, BEAM_WIDTH) else next
        }
        for ((body, score) in beams) {
            val id = padId(body) ?: continue
            consider(id, score)
        }
        return bestId
    }

    private fun pow10(n: Int): Int {
        var value = 1
        repeat(n) { value *= 10 }
        return value
    }

    internal fun padId(digits: String): String? {
        if (digits.length !in 1..6) return null
        if (digits.all { it == '0' }) return null
        return "ID" + digits.padStart(4, '0')
    }

    // ---- Vorlagen -------------------------------------------------------------

    private val templates: List<Template> by lazy { buildTemplates() }

    private fun buildTemplates(): List<Template> {
        val typefaces = listOf(
            Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD),
            Typeface.create(Typeface.SERIF, Typeface.BOLD),
            Typeface.create(Typeface.MONOSPACE, Typeface.BOLD),
            Typeface.create("sans-serif-condensed", Typeface.BOLD),
            Typeface.create("cursive", Typeface.BOLD),
            Typeface.DEFAULT_BOLD,
        ).distinct()

        val result = ArrayList<Template>()
        for (digit in 0..9) {
            for (typeface in typefaces) {
                val bitmap = renderText(digit, typeface)
                val mask = normalizeBitmap(bitmap)
                bitmap.recycle()
                addTemplate(result, digit, mask)
            }
        }
        for (skew in listOf(-0.6f, 0f, 0.6f)) {
            val plain = renderCustomSeven(false, skew, 0.54f)
            addTemplate(result, 7, normalizeBitmap(plain))
            plain.recycle()
            for (crossY in listOf(0.48f, 0.54f, 0.60f)) {
                val crossed = renderCustomSeven(true, skew, crossY)
                addTemplate(result, 7, normalizeBitmap(crossed))
                crossed.recycle()
            }
        }
        return result
    }

    private fun addTemplate(target: MutableList<Template>, digit: Int, mask: BooleanArray) {
        val inkCount = mask.count { it }
        if (inkCount < 6) return
        target.add(Template(digit, mask, distanceTransform(mask), inkCount, holeCount(mask)))
    }

    /**
     * Zählt eingeschlossene Hintergrundflächen. Eine 0/6/8/9 hat mindestens ein
     * Loch, eine 7 keins – ein starkes Merkmal gegen Verwechslung.
     */
    private fun holeCount(mask: BooleanArray): Int {
        val visited = BooleanArray(GRID * GRID)
        val queue = IntArray(GRID * GRID)
        var head = 0
        var tail = 0

        fun push(index: Int) {
            if (!mask[index] && !visited[index]) {
                visited[index] = true
                queue[tail++] = index
            }
        }

        for (x in 0 until GRID) {
            push(x)
            push((GRID - 1) * GRID + x)
        }
        for (y in 0 until GRID) {
            push(y * GRID)
            push(y * GRID + GRID - 1)
        }
        while (head < tail) {
            val p = queue[head++]
            val x = p % GRID
            val y = p / GRID
            if (x > 0) push(p - 1)
            if (x < GRID - 1) push(p + 1)
            if (y > 0) push(p - GRID)
            if (y < GRID - 1) push(p + GRID)
        }

        var holes = 0
        for (start in 0 until GRID * GRID) {
            if (mask[start] || visited[start]) continue
            holes++
            var h = 0
            var t = 0
            queue[t++] = start
            visited[start] = true
            while (h < t) {
                val p = queue[h++]
                val x = p % GRID
                val y = p / GRID
                if (x > 0 && !mask[p - 1] && !visited[p - 1]) {
                    visited[p - 1] = true
                    queue[t++] = p - 1
                }
                if (x < GRID - 1 && !mask[p + 1] && !visited[p + 1]) {
                    visited[p + 1] = true
                    queue[t++] = p + 1
                }
                if (y > 0 && !mask[p - GRID] && !visited[p - GRID]) {
                    visited[p - GRID] = true
                    queue[t++] = p - GRID
                }
                if (y < GRID - 1 && !mask[p + GRID] && !visited[p + GRID]) {
                    visited[p + GRID] = true
                    queue[t++] = p + GRID
                }
            }
        }
        return holes
    }

    private fun renderText(digit: Int, typeface: Typeface): Bitmap {
        val size = TEMPLATE_SIZE
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.WHITE)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            this.typeface = typeface
            textSize = size * 0.82f
            textAlign = Paint.Align.CENTER
        }
        val metrics = paint.fontMetrics
        val baseline = size / 2f - (metrics.ascent + metrics.descent) / 2f
        canvas.drawText(digit.toString(), size / 2f, baseline, paint)
        return bitmap
    }

    private fun renderCustomSeven(crossed: Boolean, skew: Float, crossY: Float): Bitmap {
        val size = TEMPLATE_SIZE
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.WHITE)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            style = Paint.Style.STROKE
            strokeWidth = size * 0.085f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val path = Path().apply {
            moveTo(size * 0.20f, size * 0.22f)
            lineTo(size * 0.80f, size * 0.22f)
            lineTo(size * (0.40f - skew * 0.10f), size * 0.82f)
            if (crossed) {
                moveTo(size * 0.24f, size * crossY)
                lineTo(size * 0.86f, size * crossY)
            }
        }
        canvas.drawPath(path, paint)
        return bitmap
    }

    private fun normalizeBitmap(bitmap: Bitmap): BooleanArray {
        val w = bitmap.width
        val h = bitmap.height
        val pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)

        var minX = w
        var minY = h
        var maxX = -1
        var maxY = -1
        val ink = BooleanArray(pixels.size)
        for (y in 0 until h) {
            for (x in 0 until w) {
                val c = pixels[y * w + x]
                val gray = (299 * ((c shr 16) and 0xFF) + 587 * ((c shr 8) and 0xFF) + 114 * (c and 0xFF)) / 1000
                if (gray < 128) {
                    ink[y * w + x] = true
                    if (x < minX) minX = x
                    if (x > maxX) maxX = x
                    if (y < minY) minY = y
                    if (y > maxY) maxY = y
                }
            }
        }

        val result = BooleanArray(GRID * GRID)
        if (maxX < 0) return result
        val bw = maxX - minX + 1
        val bh = maxY - minY + 1
        val scale = min((GRID - 2.0) / bw, (GRID - 2.0) / bh)
        val nw = max(1, (bw * scale).roundToInt())
        val nh = max(1, (bh * scale).roundToInt())
        val ox = (GRID - nw) / 2
        val oy = (GRID - nh) / 2
        val step = max(1, ceil(scale).toInt())
        for (y in minY..maxY) {
            for (x in minX..maxX) {
                if (!ink[y * w + x]) continue
                val nx = ox + ((x - minX) * scale).toInt()
                val ny = oy + ((y - minY) * scale).toInt()
                for (dy in 0 until step) {
                    val py = ny + dy
                    if (py !in 0 until GRID) continue
                    for (dx in 0 until step) {
                        val px = nx + dx
                        if (px in 0 until GRID) result[py * GRID + px] = true
                    }
                }
            }
        }
        return result
    }

    // ---- Hilfen ---------------------------------------------------------------

    private fun otsu(gray: IntArray): Int {
        val histogram = IntArray(256)
        for (value in gray) histogram[value.coerceIn(0, 255)]++
        val total = gray.size
        var sum = 0.0
        for (i in 0 until 256) sum += i * histogram[i]
        var sumBackground = 0.0
        var weightBackground = 0
        var maxVariance = -1.0
        var threshold = 128
        for (t in 0 until 256) {
            weightBackground += histogram[t]
            if (weightBackground == 0) continue
            val weightForeground = total - weightBackground
            if (weightForeground == 0) break
            sumBackground += t * histogram[t]
            val meanBackground = sumBackground / weightBackground
            val meanForeground = (sum - sumBackground) / weightForeground
            val variance = weightBackground.toDouble() * weightForeground *
                (meanBackground - meanForeground) * (meanBackground - meanForeground)
            if (variance > maxVariance) {
                maxVariance = variance
                threshold = t
            }
        }
        return threshold
    }

    private fun scaleDown(bitmap: Bitmap): Bitmap {
        val pixels = bitmap.width.toLong() * bitmap.height
        if (pixels <= MAX_PIXELS) return bitmap
        val scale = kotlin.math.sqrt(MAX_PIXELS.toDouble() / pixels)
        val width = max(1, (bitmap.width * scale).roundToInt())
        val height = max(1, (bitmap.height * scale).roundToInt())
        return Bitmap.createScaledBitmap(bitmap, width, height, true)
    }
}
