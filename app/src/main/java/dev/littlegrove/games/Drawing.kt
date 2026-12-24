package dev.littlegrove.games

import dev.littlegrove.learn.Line

enum class Paint { RED, ORANGE, YELLOW, GREEN, BLUE, PURPLE, PINK, TEAL, BROWN, BLACK, LIME, SKY }

data class Area(val preview: Paint, val path: String)

// Closed paths in a 100 × 100 square, back to front. Details like faces
// and antennae stay visible regardless of the child's colors.
enum class Sheet(val areas: List<Area>, val details: String = "") {
    BUTTERFLY(
        listOf(
            Area(Paint.PINK, "M49 48C40 57 13 46 15 71C17 94 43 92 49 60Z"),
            Area(Paint.PINK, "M51 48C60 57 87 46 85 71C83 94 57 92 51 60Z"),
            Area(Paint.PURPLE, "M48 43C32 6 0 7 7 37C11 58 30 62 48 54Z"),
            Area(Paint.PURPLE, "M52 43C68 6 100 7 93 37C89 58 70 62 52 54Z"),
            Area(Paint.YELLOW, "M18 34C16 23 33 31 36 44C27 48 19 43 18 34Z"),
            Area(Paint.YELLOW, "M82 34C84 23 67 31 64 44C73 48 81 43 82 34Z"),
            Area(Paint.SKY, "M24 70C24 60 39 60 39 70C39 80 24 80 24 70Z"),
            Area(Paint.SKY, "M76 70C76 60 61 60 61 70C61 80 76 80 76 70Z"),
            Area(Paint.ORANGE, "M44 44C41 90 59 90 56 44Z"),
            Area(Paint.YELLOW, "M39 38C39 23 61 23 61 38C61 53 39 53 39 38Z"),
        ),
        "M46 28Q45 16 37 14M54 28Q55 16 63 14M45 36V37M55 36V37M47 41Q50 45 53 41",
    ),
    FISH(
        listOf(
            Area(Paint.ORANGE, "M32 52Q13 31 6 35Q3 38 11 53Q3 70 7 72Q14 75 32 57Z"),
            Area(Paint.RED, "M35 39Q37 9 62 17Q67 19 58 34Z"),
            Area(Paint.RED, "M39 73Q45 94 64 86L58 69Z"),
            Area(Paint.YELLOW, "M23 54C38 17 86 19 93 54C84 88 39 89 23 54Z"),
            Area(Paint.ORANGE, "M45 32Q31 54 45 76Q54 80 64 78Q50 54 64 28Q54 27 45 32Z"),
            Area(Paint.RED, "M59 54C37 43 37 69 59 61Q66 58 59 54Z"),
            Area(Paint.SKY, "M75 15C75 6 89 6 89 15C89 24 75 24 75 15Z"),
        ),
        "M74 45Q78 38 82 45M79 56Q83 63 90 60",
    ),
    FLOWER(
        listOf(
            Area(Paint.GREEN, "M50 89Q24 97 14 67Q40 62 50 89Z"),
            Area(Paint.GREEN, "M50 82Q54 56 83 61Q78 88 50 82Z"),
            Area(Paint.PINK, "M50 38C12 35 23 5 39 13C45 0 67 5 64 22Z"),
            Area(Paint.PINK, "M50 38C53 6 91 13 79 37Q72 48 50 38Z"),
            Area(Paint.PINK, "M50 38C79 24 92 57 69 58Q55 58 50 38Z"),
            Area(Paint.PINK, "M50 38C79 59 44 79 39 57Q37 48 50 38Z"),
            Area(Paint.PINK, "M50 38C33 74 6 47 23 34Q32 27 50 38Z"),
            Area(Paint.YELLOW, "M34 37C34 16 66 16 66 37C66 58 34 58 34 37Z"),
        ),
        "M50 66V95M43 34V35M57 34V35M45 41Q50 48 55 41M50 89L32 77M50 82L66 72",
    ),
    BLANK(emptyList()),
}

data class BrushStroke(val paint: Paint, val points: Line)

data class Artwork(val fills: Map<Int, Paint> = emptyMap(), val strokes: List<BrushStroke> = emptyList()) {
    val empty get() = fills.isEmpty() && strokes.isEmpty()
}

/** One in-memory sketchbook per round. Changing sheets never erases a drawing. */
data class Drawing(
    val colorCount: Int,
    val sheet: Sheet = Sheet.BUTTERFLY,
    val paint: Paint = Paint.RED,
    private val pages: Map<Sheet, List<Artwork>> = emptyMap(),
    override val solved: Boolean = false,
) : Round {
    private val history = pages[sheet] ?: listOf(Artwork())
    val picture get() = history.last()
    val canUndo get() = history.size > 1
    override val cue get() = "check_now"

    fun choose(color: Paint) = if (solved || color.ordinal >= colorCount) this else copy(paint = color)
    fun open(page: Sheet) = if (solved) this else copy(sheet = page)

    private fun update(next: Artwork): Drawing {
        if (solved || next == picture) return this
        // Share existing strokes across revisions, and keep clear undoable too.
        return copy(pages = pages + (sheet to (history + next).takeLast(41)))
    }

    override fun tap(index: Int): Drawing {
        if (index !in sheet.areas.indices) return this
        return update(picture.copy(fills = picture.fills + (index to paint)))
    }

    fun draw(line: Line): Drawing {
        if (line.isEmpty() || line.any { it.x !in 0f..100f || it.y !in 0f..100f }) return this
        return update(picture.copy(strokes = picture.strokes + BrushStroke(paint, line)))
    }

    fun undo() = if (solved || !canUndo) this else copy(pages = pages + (sheet to history.dropLast(1)))
    fun clear() = update(Artwork())
    fun finish() = if (picture.empty) this else copy(solved = true)
}
