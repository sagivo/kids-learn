package dev.littlegrove.learn

import kotlinx.serialization.Serializable
import kotlin.math.ceil
import kotlin.math.hypot
import kotlin.math.min

data class Point(val x: Float, val y: Float) {
    fun distance(p: Point) = hypot(x - p.x, y - p.y)
    fun squaredDistance(p: Point) = (x - p.x) * (x - p.x) + (y - p.y) * (y - p.y)
    fun towards(p: Point, f: Float) = Point(x + (p.x - x) * f, y + (p.y - y) * f)
}

typealias Line = List<Point>
typealias Glyph = List<Line>

private fun List<Point>.length() = zipWithNext { a, b -> a.distance(b).toDouble() }.sum().toFloat()

private fun Line.sample(spacing: Float = 1.4f): Line = buildList {
    add(this@sample.first())
    for (i in 1 until this@sample.size) {
        val start = this@sample[i - 1]
        val end = this@sample[i]
        val segments = ceil(start.distance(end) / spacing).toInt()
        for (j in 1..segments) add(start.towards(end, j.toFloat() / segments))
    }
}

/**
 * School print stroke order on a 100 × 100 sheet. The same curves drive the
 * model, optional demonstration, touch path and independent copy check.
 */
object Handwriting {
    private fun point(x: Int, y: Int) = Point(x.toFloat(), y.toFloat())

    private class Pen(val points: MutableList<Point>) {
        fun to(x: Int, y: Int) { points.add(point(x, y)) }
        fun curve(cx: Int, cy: Int, dx: Int, dy: Int, x: Int, y: Int) {
            val a = points.last()
            val b = point(cx, cy)
            val c = point(dx, dy)
            val d = point(x, y)
            for (i in 1..28) {
                val t = i / 28f
                val ab = a.towards(b, t)
                val bc = b.towards(c, t)
                val cd = c.towards(d, t)
                points.add(ab.towards(bc, t).towards(bc.towards(cd, t), t))
            }
        }
    }

    private fun draw(x: Int, y: Int, block: Pen.() -> Unit): Line =
        Pen(mutableListOf(point(x, y))).apply(block).points.sample()

    private fun line(vararg xy: Int): Line = xy.toList().chunked(2).map { (x, y) -> point(x, y) }.sample()
    private fun loop(x: Int, r: Int) = draw(x, 12) {
        val k = (r * .57f).toInt()
        curve(x - k, 12, x - r, 28, x - r, 50)
        curve(x - r, 72, x - k, 88, x, 88)
        curve(x + k, 88, x + r, 72, x + r, 50)
        curve(x + r, 28, x + k, 12, x, 12)
    }

    private val alphabet = mapOf(
        "A" to listOf(line(50, 12, 18, 88), line(50, 12, 82, 88), line(31, 56, 69, 56)),
        "B" to listOf(line(26, 12, 26, 88), draw(26, 12) {
            to(50, 12); curve(82, 12, 82, 48, 50, 48); to(26, 48)
        }, draw(26, 48) { to(52, 48); curve(85, 48, 85, 88, 52, 88); to(26, 88) }),
        "C" to listOf(draw(78, 22) { curve(61, 2, 18, 11, 18, 50); curve(18, 88, 60, 99, 78, 78) }),
        "D" to listOf(line(24, 12, 24, 88), draw(24, 12) {
            to(44, 12); curve(92, 12, 92, 88, 44, 88); to(24, 88)
        }),
        "E" to listOf(line(25, 12, 25, 88), line(25, 12, 76, 12), line(25, 50, 66, 50), line(25, 88, 76, 88)),
        "F" to listOf(line(25, 12, 25, 88), line(25, 12, 76, 12), line(25, 50, 66, 50)),
        "G" to listOf(draw(77, 22) {
            curve(58, 2, 16, 12, 16, 50); curve(16, 91, 60, 97, 82, 77); to(82, 52); to(56, 52)
        }),
        "H" to listOf(line(22, 12, 22, 88), line(78, 12, 78, 88), line(22, 50, 78, 50)),
        "I" to listOf(line(50, 12, 50, 88), line(25, 12, 75, 12), line(25, 88, 75, 88)),
        "J" to listOf(draw(67, 12) { to(67, 65); curve(67, 94, 33, 95, 24, 74) }, line(42, 12, 84, 12)),
        "K" to listOf(line(24, 12, 24, 88), line(76, 12, 24, 56), line(45, 39, 78, 88)),
        "L" to listOf(line(26, 12, 26, 88, 76, 88)),
        "M" to listOf(line(16, 12, 16, 88), line(16, 12, 50, 62, 84, 12, 84, 88)),
        "N" to listOf(line(21, 12, 21, 88), line(21, 12, 79, 88), line(79, 12, 79, 88)),
        "O" to listOf(loop(50, 34)),
        "P" to listOf(line(26, 12, 26, 88), draw(26, 12) {
            to(52, 12); curve(86, 12, 86, 54, 52, 54); to(26, 54)
        }),
        "Q" to listOf(loop(48, 32), line(58, 65, 84, 89)),
        "R" to listOf(line(25, 12, 25, 88), draw(25, 12) {
            to(51, 12); curve(84, 12, 84, 52, 51, 52); to(25, 52)
        }, line(50, 52, 78, 88)),
        "S" to listOf(draw(74, 20) {
            curve(60, 6, 25, 9, 25, 30); curve(25, 52, 75, 45, 75, 68); curve(75, 91, 40, 95, 22, 78)
        }),
        "T" to listOf(line(50, 12, 50, 88), line(18, 12, 82, 12)),
        "U" to listOf(draw(22, 12) { to(22, 60); curve(22, 97, 78, 97, 78, 60); to(78, 12) }),
        "V" to listOf(line(17, 12, 50, 88, 83, 12)),
        "W" to listOf(line(12, 12, 31, 88, 50, 36, 69, 88, 88, 12)),
        "X" to listOf(line(21, 12, 79, 88), line(79, 12, 21, 88)),
        "Y" to listOf(line(18, 12, 50, 51), line(82, 12, 50, 51, 50, 88)),
        "Z" to listOf(line(23, 12, 77, 12, 23, 88, 77, 88)),
    )
    // Hebrew school print. Keep the baseline above the bottom of the sheet
    // to leave room for descenders on the final forms and kuf.
    private val hebrew = mapOf(
        "א" to listOf(line(24, 22, 76, 76), draw(75, 22) { curve(74, 37, 67, 43, 52, 51) },
            draw(44, 43) { curve(30, 50, 25, 60, 25, 76) }),
        "ב" to listOf(draw(25, 22) { to(55, 22); curve(70, 22, 70, 31, 70, 45); to(70, 76) }, line(81, 76, 20, 76)),
        "ג" to listOf(line(36, 22, 54, 22, 68, 76), line(62, 54, 29, 76)),
        "ד" to listOf(line(79, 22, 21, 22), line(67, 22, 67, 76)),
        "ה" to listOf(line(23, 22, 75, 22, 75, 76), line(25, 41, 25, 76)),
        "ו" to listOf(line(50, 22, 50, 76)),
        "ז" to listOf(line(66, 22, 33, 22), line(50, 22, 50, 76)),
        "ח" to listOf(line(24, 22, 76, 22, 76, 76), line(24, 22, 24, 76)),
        "ט" to listOf(draw(24, 22) { to(24, 76); to(53, 76); curve(81, 76, 84, 22, 64, 22); to(48, 32) }),
        "י" to listOf(line(50, 22, 50, 48)),
        "כ" to listOf(draw(26, 22) { to(49, 22); curve(85, 22, 85, 76, 49, 76); to(26, 76) }),
        "ך" to listOf(draw(25, 22) { to(54, 22); curve(72, 22, 72, 32, 72, 46); to(72, 92) }),
        "ל" to listOf(draw(23, 9) { to(23, 30); to(76, 30); curve(76, 51, 65, 66, 41, 76) }),
        "מ" to listOf(draw(28, 22) { to(39, 33); curve(52, 13, 76, 19, 76, 43); to(76, 76); to(47, 76) },
            line(39, 33, 23, 76)),
        "ם" to listOf(line(24, 22, 76, 22, 76, 76, 24, 76), line(24, 22, 24, 76)),
        "נ" to listOf(line(39, 22, 59, 22, 66, 76, 30, 76)),
        "ן" to listOf(line(50, 22, 50, 92)),
        "ס" to listOf(draw(24, 22) { to(54, 22); curve(88, 22, 82, 76, 50, 76); curve(26, 76, 24, 50, 24, 22) }),
        "ע" to listOf(draw(76, 22) { curve(75, 58, 67, 70, 21, 76) }, line(27, 22, 48, 70)),
        "פ" to listOf(draw(46, 50) { to(26, 50); to(26, 22); to(54, 22); curve(85, 22, 85, 76, 53, 76); to(25, 76) }),
        "ף" to listOf(draw(46, 50) { to(26, 50); to(26, 22); to(54, 22); curve(74, 22, 74, 34, 74, 46); to(74, 92) }),
        "צ" to listOf(line(25, 22, 76, 76, 23, 76), draw(76, 22) { curve(74, 38, 64, 44, 51, 49) }),
        "ץ" to listOf(draw(25, 22) { curve(36, 40, 57, 43, 57, 63); to(57, 92) },
            draw(76, 22) { curve(74, 37, 60, 43, 52, 48) }),
        "ק" to listOf(draw(23, 22) { to(76, 22); curve(76, 50, 71, 66, 51, 76) }, line(27, 42, 27, 92)),
        "ר" to listOf(draw(23, 22) { to(52, 22); curve(74, 22, 74, 32, 74, 47); to(74, 76) }),
        "ש" to listOf(draw(17, 22) { to(24, 76); to(47, 76); curve(80, 76, 82, 54, 84, 22) },
            draw(51, 22) { curve(51, 47, 43, 54, 22, 55) }),
        "ת" to listOf(line(24, 22, 76, 22, 76, 76), line(33, 22, 33, 76, 17, 76)),
    )

    private fun bowl(x: Int, right: Int) = draw(x, 49) {
        to(right - 21, 49); curve(right + 7, 49, right + 7, 88, right - 21, 88); to(x, 88)
    }
    private val cyrillic = mapOf(
        "А" to alphabet.getValue("A"),
        "Б" to listOf(line(25, 12, 25, 88), line(25, 12, 75, 12), bowl(25, 78)),
        "В" to alphabet.getValue("B"),
        "Г" to listOf(line(26, 12, 26, 88), line(26, 12, 76, 12)),
        "Д" to listOf(line(36, 12, 21, 74), line(36, 12, 70, 12, 70, 74), line(12, 89, 12, 74, 83, 74, 83, 89)),
        "Е" to alphabet.getValue("E"),
        "Ё" to listOf(line(25, 30, 25, 88), line(25, 30, 76, 30), line(25, 58, 66, 58), line(25, 88, 76, 88),
            line(37, 10, 37, 14), line(64, 10, 64, 14)),
        "Ж" to listOf(line(50, 12, 50, 88), line(12, 12, 44, 50, 12, 88), line(88, 12, 56, 50, 88, 88), line(44, 50, 56, 50)),
        "З" to listOf(draw(24, 21) { curve(47, 0, 76, 12, 74, 31); curve(73, 44, 58, 49, 43, 49)
            curve(85, 47, 90, 89, 49, 88); curve(36, 88, 28, 84, 21, 76) }),
        "И" to listOf(line(21, 12, 21, 88, 79, 12), line(79, 12, 79, 88)),
        "Й" to listOf(line(21, 32, 21, 88, 79, 32), line(79, 32, 79, 88),
            draw(34, 10) { curve(38, 24, 62, 24, 66, 10) }),
        "К" to alphabet.getValue("K"),
        "Л" to listOf(line(48, 12, 16, 88), line(48, 12, 84, 88)),
        "М" to alphabet.getValue("M"), "Н" to alphabet.getValue("H"), "О" to alphabet.getValue("O"),
        "П" to listOf(line(22, 12, 22, 88), line(22, 12, 78, 12, 78, 88)),
        "Р" to alphabet.getValue("P"), "С" to alphabet.getValue("C"), "Т" to alphabet.getValue("T"),
        "У" to listOf(line(18, 12, 50, 56), line(78, 12, 30, 88)),
        "Ф" to listOf(line(50, 10, 50, 90), draw(50, 24) { curve(2, 24, 2, 76, 50, 76); curve(98, 76, 98, 24, 50, 24) }),
        "Х" to alphabet.getValue("X"),
        "Ц" to listOf(line(19, 12, 19, 74, 81, 74, 81, 89), line(70, 12, 70, 74)),
        "Ч" to listOf(draw(23, 12) { to(23, 36); curve(23, 57, 48, 54, 75, 47) }, line(75, 12, 75, 88)),
        "Ш" to listOf(line(16, 12, 16, 88, 84, 88), line(50, 12, 50, 88), line(84, 12, 84, 88)),
        "Щ" to listOf(line(13, 12, 13, 74, 87, 74, 87, 89), line(44, 12, 44, 74), line(75, 12, 75, 74)),
        "Ъ" to listOf(line(14, 12, 35, 12, 35, 88), bowl(35, 84)),
        "Ы" to listOf(line(15, 12, 15, 88), bowl(15, 61), line(84, 12, 84, 88)),
        "Ь" to listOf(line(25, 12, 25, 88), bowl(25, 78)),
        "Э" to listOf(draw(21, 22) { curve(42, 1, 81, 13, 81, 50); curve(81, 87, 42, 99, 21, 78) }, line(38, 50, 81, 50)),
        "Ю" to listOf(line(12, 12, 12, 88), line(12, 50, 36, 50), loop(62, 26)),
        "Я" to listOf(line(74, 12, 74, 88), draw(74, 12) { to(50, 12); curve(15, 12, 15, 53, 50, 53); to(74, 53) },
            line(49, 53, 22, 88)),
    )
    private val numbers = mapOf(
        "1" to listOf(line(50, 12, 50, 88)),
        "2" to listOf(draw(25, 32) {
            curve(31, 3, 75, 6, 75, 33); curve(75, 52, 42, 68, 24, 88); to(77, 88)
        }),
        "3" to listOf(draw(27, 22) {
            curve(45, 2, 75, 13, 73, 30); curve(73, 43, 59, 49, 44, 49)
            curve(62, 49, 76, 54, 76, 69); curve(76, 88, 43, 95, 24, 78)
        }),
        "4" to listOf(line(51, 12, 18, 61, 81, 61), line(66, 12, 66, 88)),
        "5" to listOf(draw(31, 12) {
            to(27, 48); curve(42, 38, 75, 39, 75, 65); curve(75, 90, 43, 95, 24, 78)
        }, line(31, 12, 73, 12)),
        "6" to listOf(draw(67, 12) {
            curve(42, 16, 24, 42, 24, 63); curve(24, 96, 75, 98, 75, 65); curve(75, 34, 27, 36, 24, 63)
        }),
        "7" to listOf(line(22, 12, 78, 12, 37, 88)),
        "8" to listOf(draw(50, 50) {
            curve(11, 29, 29, 12, 50, 12); curve(75, 12, 84, 32, 50, 50)
            curve(10, 67, 24, 88, 50, 88); curve(76, 88, 90, 67, 50, 50)
        }),
        "9" to listOf(draw(75, 35) {
            curve(75, 4, 24, 4, 24, 35); curve(24, 66, 75, 66, 75, 35); curve(75, 61, 55, 84, 33, 88)
        }),
        "0" to listOf(loop(50, 27)),
        "10" to listOf(line(21, 12, 21, 88), loop(65, 23)),
    )
    operator fun get(symbol: String): Glyph = alphabet[symbol] ?: hebrew[symbol] ?: cyrillic[symbol] ?: numbers.getValue(symbol)

    internal val outlines by lazy {
        (alphabet.values + numbers.values + hebrew.values + cyrillic.values).distinct().map { it.flatten().outline() }
    }
}

/** Position in our printed guide, independent of screen size or touch coordinates. */
@Serializable
data class TracePosition(val stroke: Int, val index: Int)

/** Project a finger onto a short, forward-only section; a tap at the end cannot skip the line. */
class Guide(val glyph: Glyph, val tolerance: Float, resume: TracePosition? = null) {
    var stroke = (resume?.stroke ?: 0).coerceIn(0, glyph.lastIndex)
        private set
    var index = (resume?.index ?: 0).coerceIn(0, glyph[stroke].lastIndex)
        private set
    val position get() = TracePosition(stroke, index)
    val finished get() = stroke >= glyph.size
    val current get() = glyph[stroke]
    val dot get() = current[index]
    private var contact: Point? = null

    fun down(p: Point): Boolean {
        if (finished || dot.distance(p) > tolerance * 1.3f) return false
        contact = p
        return true
    }

    fun move(p: Point) {
        val prev = contact ?: return
        val count = ceil(p.distance(prev) / 1.5f).toInt()
        for (i in 1..count) {
            val input = prev.towards(p, i.toFloat() / count)
            if (dot.distance(input) > tolerance * 1.35f) continue
            var best = dot.distance(input)
            for (n in index + 1..min(index + 12, current.lastIndex)) {
                val d = current[n].distance(input)
                if (d < best && d <= tolerance) {
                    index = n
                    best = d
                }
            }
            if (index >= current.lastIndex * .85f && input.distance(current.last()) <= tolerance * .75f) {
                stroke++
                index = 0
                contact = null
                return
            }
        }
        contact = p
    }

    fun lift() { contact = null }
}

private class Bounds(points: Line) {
    val x = points.minOf { it.x }
    val y = points.minOf { it.y }
    val w = points.maxOf { it.x } - x
    val h = points.maxOf { it.y } - y
}

// Put the shapes on a common grid and bound the cost of comparing them. Keep a
// narrow 1 narrow even when a child's finger wobbles from side to side.
private fun Line.outline(): Line {
    val b = Bounds(this)
    val width = maxOf(b.w, b.h * .4f)
    return (indices step (size / 80).coerceAtLeast(1)).map { i ->
        Point((this[i].x - b.x - b.w / 2) * 60 / width, (this[i].y - b.y) * 76 / b.h)
    }
}

// Symmetric Chamfer distance penalizes both missing and extra lines. For a
// generous coverage test, a well-formed R also covers P. Veto only clear cases
// where another shape fits much better, leaving room for imperfect handwriting.
private fun closerToAnotherSymbol(model: Line, ink: Line): Boolean {
    val sample = ink.outline()
    fun error(a: Line, b: Line): Float {
        var total = 0f
        for (p in a) total += b.minOf { q -> p.squaredDistance(q) }
        return total / a.size
    }
    fun distance(outline: Line) = error(sample, outline) + error(outline, sample)
    val limit = distance(model.outline()) * .5f - 1f
    return limit > 0 && Handwriting.outlines.any { distance(it) < limit }
}

/**
 * Compare a free copy to its model without enforcing stroke order, position or
 * exact size. Check coverage both ways, including each required stroke, so that
 * a missing crossbar, a stray line, or filling the page isn't a match.
 */
fun matchesCopy(glyph: Glyph, ink: Glyph, age: Int): Boolean {
    if (ink.isEmpty() || ink.sumOf { it.size } > 5000) return false
    val actual = ink.filter { it.size > 1 && it.length() > 1f }
    if (actual.isEmpty()) return false
    val target = Bounds(glyph.flatten())
    val source = Bounds(actual.flatten())
    if (source.h < 18f) return false
    val scale = target.h / source.h
    if (target.w == 0f && source.w * scale > 21f) return false
    if (target.w > 0f && source.w * scale / target.w !in .47f..1.75f) return false
    val sx = if (target.w == 0f) scale else (target.w / source.w).coerceIn(scale * .75f, scale * 1.4f)
    val lengths = glyph.sumOf { it.length().toDouble() }
    val drawn = actual.sumOf { it.length().toDouble() } * scale
    if (drawn !in lengths * .55..lengths * 2.0) return false
    val normalized = actual.flatMap { stroke ->
        stroke.map { p ->
            Point(
                (p.x - source.x - source.w / 2) * sx + target.x + target.w / 2,
                (p.y - source.y) * scale + target.y,
            )
        }.sample(2f)
    }
    val radius = if (age <= 4) 10f else 8f
    fun covered(a: Line, b: Line) = a.count { p ->
        b.any { q -> p.squaredDistance(q) < radius * radius }
    }.toFloat() / a.size
    val model = glyph.flatten()
    return glyph.all { covered(it, normalized) >= .71f } &&
        covered(model, normalized) >= .86f && covered(normalized, model) >= .83f &&
        !closerToAnotherSymbol(model, normalized)
}
