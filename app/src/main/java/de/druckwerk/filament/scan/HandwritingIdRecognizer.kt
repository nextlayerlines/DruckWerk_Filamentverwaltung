package de.druckwerk.filament.scan

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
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
 * 2. Zusammenhängende Tintenflächen werden zu Zeichen gruppiert. Dünne
 *    waagerechte Striche – etwa der Querstrich einer gekreuzten 7 – zählen
 *    nicht als eigenes Zeichen, sondern werden dem Zeichen zugeordnet, in dem
 *    sie enden.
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
    private const val HOLE_PENALTY = 0.7

    /** Höchstens so viele Zeichen werden ausgewertet (ID + bis zu 6 Ziffern). */
    private const val MAX_GLYPHS = 9

    /** So viele Zeichen dürfen vor der ID stehen (das „ID"-Präfix). */
    private const val MAX_PREFIX_GLYPHS = 3

    /**
     * Mindest-Trennschärfe nach Otsu (0..1). Eine leere, gleichmäßige Fläche
     * hat kaum Vordergrund/Hintergrund-Kontrast und darf keine ID liefern.
     */
    private const val MIN_SEPARATION = 0.45

    /** Plausibler Anteil an Tintenpixeln im Ausschnitt (Schrift, kein Vollbild). */
    private const val MIN_INK_FRACTION = 0.004
    private const val MAX_INK_FRACTION = 0.60

    /** Höchster mittlerer Abstand zu den Vorlagen, der noch als Treffer gilt. */
    private const val MAX_AVERAGE_SCORE = 1.8

    /** Bis zu diesem Abstand gilt ein Treffer als eindeutig gut. */
    private const val STRONG_SCORE = 1.0

    /**
     * Bei mittelmäßigen Treffern muss die beste ID deutlich vor der zweitbesten
     * liegen. Zufällige Flecken auf einer leeren Fläche passen zu vielen IDs
     * fast gleich gut und fallen so durch.
     */
    private const val MIN_SCORE_MARGIN = 0.15

    /** Liefert die erkannte, in [knownIds] vorhandene ID oder null. */
    fun recognize(bitmap: Bitmap, knownIds: Collection<String>): String? {
        if (bitmap.width < 16 || bitmap.height < 16) return null
        val source = scaleDown(bitmap)
        try {
            val perGlyph = glyphScores(source) ?: return null
            return chooseKnownId(perGlyph, knownIds)
        } finally {
            if (source !== bitmap) source.recycle()
        }
    }

    private fun glyphScores(source: Bitmap): Array<DoubleArray>? {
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
        if (otsuSeparation(gray, threshold) < MIN_SEPARATION) return null
        val ink = BooleanArray(gray.size) { gray[it] < threshold }
        val inkFraction = ink.count { it }.toDouble() / gray.size
        if (inkFraction < MIN_INK_FRACTION || inkFraction > MAX_INK_FRACTION) return null

        val segmented = segmentInk(ink, w, h) ?: return null
        val glyphs = segmented.glyphs
        if (glyphs.size > MAX_GLYPHS) return null
        if (!looksLikeDigitRow(glyphs)) return null

        val glyphMasks = ArrayList<BooleanArray>(glyphs.size)
        for (glyph in glyphs) {
            val mask = normalizeGlyph(glyph, segmented.labels, w)
            if (mask.count { it } < 6) return null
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

    private class Segmented(val labels: IntArray, val glyphs: List<Glyph>)

    /** Nur für Tests: Zeichenkästen der Segmentierung als [minX, minY, maxX, maxY]. */
    internal fun glyphBoxes(ink: BooleanArray, width: Int, height: Int): List<IntArray>? =
        segmentInk(ink, width, height)?.glyphs?.map {
            intArrayOf(it.minX, it.minY, it.maxX, it.maxY)
        }

    private fun segmentInk(ink: BooleanArray, w: Int, h: Int): Segmented? {
        val (labels, comps) = components(ink, w, h)
        if (comps.isEmpty()) return null

        val minArea = max(12, w * h / 40_000)
        val usable = comps.filter { c ->
            c.area >= minArea &&
                c.minX > 1 && c.minY > 1 && c.maxX < w - 2 && c.maxY < h - 2 &&
                c.width <= w * 0.85f && c.height <= h * 0.95f && c.height >= 6
        }
        if (usable.isEmpty()) return null

        val line = mainLine(usable)
        val typical = typicalHeight(line)
        if (typical < 6) return null

        // Einzelne Punkte und Splitter gehören zu keinem Zeichen.
        val solid = line.filter { it.area >= typical * typical * 0.012f }
        if (solid.isEmpty()) return null

        val (marks, cores) = solid.partition { isMark(it, typical) }
        if (cores.isEmpty()) return null

        val glyphs = groupCores(cores, typical)
        for (mark in marks) attachMark(mark, glyphs, typical)
        if (glyphs.isEmpty()) return null
        return Segmented(labels, glyphs.sortedBy { it.minX })
    }

    /**
     * Prüft, ob die segmentierten Flächen wie eine geschriebene Zahlenreihe
     * aussehen. Eine echte ID besteht aus mehreren ähnlich hohen Zeichen auf
     * einer gemeinsamen Grundlinie mit engen Abständen. Zufällige Flecken auf
     * einer leeren Fläche sind dagegen unregelmäßig verteilt und fallen hier
     * durch, bevor überhaupt eine ID verglichen wird.
     */
    private fun looksLikeDigitRow(glyphs: List<Glyph>): Boolean {
        if (glyphs.size < 3) return false

        val heights = glyphs.map { it.height }.sorted()
        val medianHeight = heights[heights.size / 2]
        if (medianHeight < 8) return false

        // Ähnliche Größe: Zeichen einer Zeile unterscheiden sich kaum.
        if (glyphs.any {
                it.height < medianHeight * 0.45f || it.height > medianHeight * 2.0f
            }
        ) {
            return false
        }
        // Ziffern sind höher als breit; breite Schmiere ist kein Zeichen.
        if (glyphs.any { it.width > it.height * 1.3f }) return false

        // Gemeinsame Grundlinie (Mitte der Zeichen).
        val centers = glyphs.map { (it.minY + it.maxY) / 2.0 }
        val medianCenter = centers.sorted()[centers.size / 2]
        if (centers.any { abs(it - medianCenter) > medianHeight * 0.5 }) return false

        // Zeichen stehen dicht nebeneinander; verstreute Flecken haben Lücken.
        val sorted = glyphs.sortedBy { it.minX }
        for (i in 1 until sorted.size) {
            val gap = sorted[i].minX - sorted[i - 1].maxX
            if (gap > medianHeight * 1.5f) return false
        }
        return true
    }

    /** Die Zeile mit den meisten Zeichen – dort steht die geschriebene ID. */
    private fun mainLine(comps: List<Component>): List<Component> {
        val heights = comps.map { it.height }.sorted()
        val median = heights[heights.size / 2]
        // Nur Ausreißer nach oben aussortieren. Dünne Striche (Querstrich)
        // gehören zur Zeile und werden erst später zugeordnet.
        val plausible = comps.filter { it.height <= median * 2.5f }
        if (plausible.isEmpty()) return comps

        val clusters = ArrayList<MutableList<Component>>()
        for (c in plausible.sortedBy { it.minX }) {
            val cy = (c.minY + c.maxY) / 2.0
            val target = clusters.firstOrNull { cluster ->
                val mean = cluster.sumOf { (it.minY + it.maxY) / 2.0 } / cluster.size
                abs(cy - mean) < median * 0.6
            }
            if (target != null) target.add(c) else clusters.add(mutableListOf(c))
        }
        return clusters.maxWithOrNull(
            compareBy<List<Component>>(
                { it.size },
                { cluster -> cluster.maxOf { it.maxX } - cluster.minOf { it.minX } },
            ),
        ) ?: comps
    }

    /** Übliche Zeichenhöhe der Zeile. */
    private fun typicalHeight(line: List<Component>): Int {
        val heights = line.map { it.height }.sorted()
        return heights[heights.size / 2]
    }

    /**
     * Ein dünner, breiter Strich ist kein eigenes Zeichen, sondern ein
     * Querstrich (typisch für die gekreuzte 7) oder der Balken einer 4.
     */
    private fun isMark(c: Component, typical: Int): Boolean =
        c.height <= typical * 0.6f && c.width >= c.height * 1.5f

    /**
     * Fasst Striche zu Zeichen zusammen. Mehrere Striche desselben Zeichens
     * überlappen sich waagerecht; benachbarte Ziffern nicht.
     */
    private fun groupCores(cores: List<Component>, typical: Int): MutableList<Glyph> {
        val glyphs = ArrayList<Glyph>()
        for (c in cores.sortedBy { it.minX }) {
            val last = glyphs.lastOrNull()
            if (last != null) {
                val overlap = min(last.maxX, c.maxX) - max(last.minX, c.minX) + 1
                val minWidth = min(last.width, c.width)
                val verticalGap = max(last.minY, c.minY) - min(last.maxY, c.maxY) - 1
                if (overlap >= minWidth * 0.4f && verticalGap <= typical * 0.2f) {
                    glyphs[glyphs.size - 1] = Glyph(last.members + c)
                    continue
                }
            }
            glyphs.add(Glyph(listOf(c)))
        }
        return glyphs
    }

    /**
     * Ordnet einen Querstrich dem Zeichen zu, in dem sein rechtes Ende liegt.
     * Bei der gekreuzten 7 ist das die 7 – auch wenn der Strich weit nach
     * links bis an die vorige 0 reicht.
     */
    private fun attachMark(mark: Component, glyphs: MutableList<Glyph>, typical: Int) {
        if (glyphs.isEmpty()) return
        val tolerance = typical * 0.2f

        var index = glyphs.indices
            .filter { mark.maxX >= glyphs[it].minX - tolerance && mark.maxX <= glyphs[it].maxX + tolerance }
            .maxByOrNull { glyphs[it].minX }
            ?: -1

        if (index < 0) {
            // Sonst das nächste Zeichen rechts davon, wenn es nah genug ist.
            var bestRight = -1
            var bestDistance = Float.MAX_VALUE
            glyphs.forEachIndexed { i, glyph ->
                val distance = (glyph.minX - mark.maxX).toFloat()
                if (distance >= -tolerance && distance < bestDistance) {
                    bestDistance = distance
                    bestRight = i
                }
            }
            if (bestRight >= 0 && bestDistance <= typical * 0.8f) index = bestRight
        }

        if (index < 0) {
            var bestOverlap = 0
            glyphs.forEachIndexed { i, glyph ->
                val overlap = min(glyph.maxX, mark.maxX) - max(glyph.minX, mark.minX) + 1
                if (overlap > bestOverlap) {
                    bestOverlap = overlap
                    index = i
                }
            }
        }

        if (index < 0) {
            index = glyphs.indices.minByOrNull { abs(glyphs[it].maxX - mark.minX) } ?: return
        }

        glyphs[index] = Glyph(glyphs[index].members + mark)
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
     * Vergleicht die Zeichen mit allen bekannten IDs und liefert die ID mit
     * dem kleinsten mittleren Abstand. Vor der ID dürfen bis zu
     * [MAX_PREFIX_GLYPHS] Zeichen stehen (das „ID"-Präfix); fehlt das Präfix
     * ganz, wird trotzdem erkannt.
     */
    internal fun chooseKnownId(perGlyph: Array<DoubleArray>, knownIds: Collection<String>): String? {
        if (perGlyph.isEmpty()) return null

        var bestId: String? = null
        var bestScore = Double.MAX_VALUE
        var secondScore = Double.MAX_VALUE

        for (id in knownIds) {
            val body = idDigits(id) ?: continue
            if (body.length > perGlyph.size) continue
            val maxOffset = min(MAX_PREFIX_GLYPHS, perGlyph.size - body.length)
            var idBest = Double.MAX_VALUE
            for (offset in 0..maxOffset) {
                var sum = 0.0
                for (i in body.indices) sum += perGlyph[offset + i][body[i] - '0']
                val score = sum / body.length
                if (score < idBest) idBest = score
            }
            if (idBest < bestScore) {
                secondScore = bestScore
                bestScore = idBest
                bestId = id
            } else if (idBest < secondScore) {
                secondScore = idBest
            }
        }
        if (bestId == null || bestScore > MAX_AVERAGE_SCORE) return null
        // Ein mittelmäßiger Treffer muss sich klar von der zweitbesten ID
        // abheben, sonst ist es eher Rauschen als eine echte Ziffernfolge.
        if (bestScore > STRONG_SCORE && secondScore - bestScore < MIN_SCORE_MARGIN) {
            return null
        }
        return bestId
    }

    /** Ziffernteil einer ID („ID0007" → „0007") oder null. */
    internal fun idDigits(id: String): String? {
        val trimmed = id.trim()
        val body = if (trimmed.length > 2 && trimmed.regionMatches(0, "ID", 0, 2, ignoreCase = true)) {
            trimmed.substring(2)
        } else {
            trimmed
        }
        if (body.length !in 1..6) return null
        if (!body.all { it in '0'..'9' }) return null
        if (body.all { it == '0' }) return null
        return body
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
        // Handschrift-7: klassisch schräg und – wie auf den Spulen – mit fast
        // senkrechtem Stiel und tiefem Querstrich.
        val sevens = listOf(
            floatArrayOf(0.20f, 0.80f, 0.38f, 0.54f, 0.24f, 0.86f),
            floatArrayOf(0.20f, 0.80f, 0.38f, 0.68f, 0.24f, 0.90f),
            floatArrayOf(0.05f, 0.69f, 0.64f, 0.54f, 0.22f, 0.96f),
            floatArrayOf(0.05f, 0.69f, 0.64f, 0.42f, 0.22f, 0.96f),
            floatArrayOf(0.05f, 0.69f, 0.64f, 0.66f, 0.22f, 0.96f),
            floatArrayOf(0.12f, 0.76f, 0.58f, 0.54f, 0.22f, 0.94f),
        )
        for (geometry in sevens) {
            for (skew in listOf(-0.05f, 0f, 0.05f)) {
                val bottomX = (geometry[2] + skew).coerceIn(0.2f, 0.9f)
                for (crossed in listOf(false, true)) {
                    val bitmap = renderSeven(
                        topLeft = geometry[0],
                        topRight = geometry[1],
                        bottomX = bottomX,
                        crossY = geometry[3],
                        crossLeft = geometry[4],
                        crossRight = geometry[5],
                        crossed = crossed,
                    )
                    addTemplate(result, 7, normalizeBitmap(bitmap))
                    bitmap.recycle()
                }
            }
        }

        // Handschrift-0: dicke, geschlossene Ovale und offene Ovale mit einer
        // Lücke oben links – der Stift schließt den Kreis oft nicht ganz.
        fun addZero(
            rx: Float,
            ry: Float,
            stroke: Float,
            gapCenter: Float,
            gapWidth: Float,
            rotation: Float,
        ) {
            val bitmap = renderZero(rx, ry, stroke, gapCenter, gapWidth, rotation)
            addTemplate(result, 0, normalizeBitmap(bitmap))
            bitmap.recycle()
        }
        addZero(36f, 38f, 10f, 0f, 0f, 0f)
        addZero(38f, 36f, 10f, 0f, 0f, 0f)
        addZero(37f, 37f, 8f, 0f, 0f, 0f)
        for (gapCenter in listOf(225f, 240f)) {
            for (gapWidth in listOf(30f, 45f)) {
                for (rotation in listOf(-5f, 0f, 5f)) {
                    addZero(36f, 38f, 10f, gapCenter, gapWidth, rotation)
                }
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

    private fun renderSeven(
        topLeft: Float,
        topRight: Float,
        bottomX: Float,
        crossY: Float,
        crossLeft: Float,
        crossRight: Float,
        crossed: Boolean,
    ): Bitmap {
        val size = TEMPLATE_SIZE
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.WHITE)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            style = Paint.Style.STROKE
            strokeWidth = size * 0.10f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val topY = size * 0.20f
        val bottomY = size * 0.86f
        val path = Path().apply {
            moveTo(size * topLeft, topY)
            lineTo(size * topRight, topY)
            lineTo(size * bottomX, bottomY)
            if (crossed) {
                moveTo(size * crossLeft, size * crossY)
                lineTo(size * crossRight, size * crossY)
            }
        }
        canvas.drawPath(path, paint)
        return bitmap
    }

    /**
     * Zeichnet eine Handschrift-0 als Oval. [rx]/[ry] sind die Radien und
     * [stroke] die Strichstärke in Pixeln bei [TEMPLATE_SIZE]. Mit
     * [gapWidthDeg] > 0 bleibt der Kreis um [gapCenterDeg] offen.
     */
    private fun renderZero(
        rx: Float,
        ry: Float,
        stroke: Float,
        gapCenterDeg: Float,
        gapWidthDeg: Float,
        rotationDeg: Float,
    ): Bitmap {
        val size = TEMPLATE_SIZE
        val center = size / 2f
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.WHITE)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            style = Paint.Style.STROKE
            strokeWidth = stroke
            strokeCap = Paint.Cap.ROUND
        }
        val rect = RectF(center - rx, center - ry, center + rx, center + ry)
        canvas.save()
        canvas.rotate(rotationDeg, center, center)
        if (gapWidthDeg <= 0f) {
            canvas.drawOval(rect, paint)
        } else {
            // Android zeichnet Winkel im Uhrzeigersinn; die Lücke liegt
            // zwischen Start- und Endwinkel.
            val start = gapCenterDeg + gapWidthDeg / 2f
            canvas.drawArc(rect, start, 360f - gapWidthDeg, false, paint)
        }
        canvas.restore()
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

    /**
     * Otsu-Trennschärfe (0..1): Wie deutlich trennt die Schwelle Vordergrund
     * und Hintergrund? Auf einer leeren, gleichmäßigen Fläche ist der Wert
     * klein, bei echter Schrift auf Papier nahe 1.
     */
    private fun otsuSeparation(gray: IntArray, threshold: Int): Double {
        val histogram = IntArray(256)
        for (value in gray) histogram[value.coerceIn(0, 255)]++
        val total = gray.size.toDouble()
        var sum = 0.0
        var sumSquares = 0.0
        for (i in 0 until 256) {
            sum += i * histogram[i]
            sumSquares += i.toDouble() * i * histogram[i]
        }
        val mean = sum / total
        val variance = sumSquares / total - mean * mean
        if (variance <= 0.0001) return 0.0

        var weightBackground = 0
        var sumBackground = 0.0
        for (i in 0..threshold.coerceIn(0, 255)) {
            weightBackground += histogram[i]
            sumBackground += i * histogram[i]
        }
        if (weightBackground == 0 || weightBackground >= gray.size) return 0.0

        val pBackground = weightBackground / total
        val pForeground = 1.0 - pBackground
        val meanBackground = sumBackground / weightBackground
        val meanForeground = (sum - sumBackground) / (gray.size - weightBackground)
        val between = pBackground * pForeground *
            (meanBackground - meanForeground) * (meanBackground - meanForeground)
        return (between / variance).coerceIn(0.0, 1.0)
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
