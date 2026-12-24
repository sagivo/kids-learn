package dev.littlegrove.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import dev.littlegrove.learn.*
import kotlinx.coroutines.delay
import kotlin.math.atan2

/** The inverse transform is shared with pointer input, including on non-square sheets. */
private class Paper(val size: Size) {
    val u = minOf(size.width, size.height) * .0095f
    private val origin = size.center - Offset(50f, 50f) * u
    fun point(p: Offset): Point = Point((p.x - origin.x) / u, (p.y - origin.y) / u)
    fun pixel(p: Point) = origin + Offset(p.x, p.y) * u
    fun path(line: Line, last: Int = line.lastIndex) = Path().apply {
        for (i in 0..last) {
            val p = pixel(line[i])
            if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
        }
    }
}

private fun DrawScope.ruled(paper: Paper, hebrew: Boolean) {
    for (y in if (hebrew) listOf(22f, 50f, 76f) else listOf(12f, 50f, 88f)) {
        val height = paper.pixel(Point(0f, y)).y
        val mid = y == 50f
        drawLine(
            if (mid) Color(0xFFECD9C8) else Color(0xFFD5E6E7),
            Offset(size.width * .052f, height), Offset(size.width * .948f, height), 2.dp.toPx(),
            pathEffect = if (mid) PathEffect.dashPathEffect(floatArrayOf(10.dp.toPx(), 8.dp.toPx())) else null,
        )
    }
}

private fun DrawScope.drawGuide(
    guide: Guide,
    solved: Boolean,
    accent: Color,
    hint: Float,
    paper: Paper,
) {
    val u = paper.u
    fun ink(width: Float) = Stroke(width * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val complete = solved || guide.finished
    val mark = if (complete) Teal else accent
    val stroke = if (complete) guide.glyph.size else guide.stroke
    for ((i, line) in guide.glyph.withIndex()) {
        val path = paper.path(line)
        drawPath(path, if (i < stroke) mark else accent.copy(alpha = .21f), style = ink(10.4f))
        if (i >= stroke) {
            drawPath(
                path,
                accent.copy(alpha = if (i == stroke) .88f else .42f),
                style = Stroke(
                    1.05f * u, cap = StrokeCap.Round, join = StrokeJoin.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.8f * u, 2.6f * u)),
                ),
            )
        }
    }
    // Paint completed strokes over any intersecting guides.
    for (i in 0 until stroke) drawPath(paper.path(guide.glyph[i]), mark, style = ink(10.4f))
    if (complete) return
    val rest = guide.current
    if (guide.index > 0) drawPath(paper.path(rest, guide.index), mark, style = ink(10.4f))
    if (hint in 0f..1f) {
        val n = guide.index + ((rest.lastIndex - guide.index) * hint).toInt()
        drawPath(paper.path(rest, n), Teal.copy(alpha = .6f), style = ink(7f))
        drawCircle(Color.White, 5.4f * u, paper.pixel(rest[n]))
        drawCircle(Teal, 4.5f * u, paper.pixel(rest[n]))
    }
    val pos = paper.pixel(guide.dot)
    val ahead = paper.pixel(rest[(guide.index + 9).coerceAtMost(rest.lastIndex)]) - pos
    val angle = Math.toDegrees(atan2(ahead.y, ahead.x).toDouble()).toFloat()
    drawCircle(Color(0xFFBD7719), 6.7f * u, pos + Offset(0f, .7f * u))
    drawCircle(Color.White, 6.85f * u, pos)
    drawCircle(Butter, 5.82f * u, pos)
    rotate(angle, pos) {
        val w = 1.28f * u
        drawLine(Ink, pos + Offset(-2.65f, 0f) * u, pos + Offset(2.6f, 0f) * u, w, StrokeCap.Round)
        for (d in listOf(-1f, 1f)) {
            drawLine(Ink, pos + Offset(.55f, d * 2.1f) * u, pos + Offset(2.7f, 0f) * u, w, StrokeCap.Round)
        }
    }
}

@Composable
fun WritingBoard(play: Play) {
    val s = LocalStage.current
    val symbol = play.item.value
    val glyph = Handwriting[symbol]
    val accent = play.page.trail.accent
    val calm = LocalCalm.current
    val copying = play.copying
    val solved = play.solved
    val hints = play.turn.hints
    val misses = play.turn.misses
    val letter = play.item.topic == Topic.LETTERS
    var reset by remember { mutableIntStateOf(0) }
    val extraHelp = letter && play.turn.supported
    val guide = remember(reset, extraHelp) {
        val forgiveness = if (play.age <= 4) 13f else 11f
        Guide(glyph, if (extraHelp) forgiveness + 2f else forgiveness - play.turn.level * .8f, play.turn.trace)
    }
    val drawings = play.copyStrokes
    var drawing by remember { mutableStateOf<Line>(emptyList()) }
    var revision by remember { mutableIntStateOf(0) }
    val demo = remember { Animatable(-1f) }
    val demoRequest = hints + if (letter) misses else 0
    var lastTouch by remember { mutableIntStateOf(-1) }
    LaunchedEffect(demoRequest) {
        if (solved || copying) return@LaunchedEffect
        if (demoRequest == 0) {
            // Demonstrate each new letter, then let the child start at any time.
            if (calm || play.turn.review || play.turn.trace != null || !letter && symbol != "1") {
                return@LaunchedEffect
            }
            delay(550)
        }
        if (calm) demo.snapTo(1f)
        else {
            demo.snapTo(0f)
            demo.animateTo(1f, tween(1650, easing = LinearEasing))
            demo.snapTo(-1f)
        }
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val sampleSize = minOf(maxWidth * .14f, maxHeight * .14f, s.unit(76))
        val topSpace = (sampleSize * .96f).coerceAtLeast(38.dp)
        val bottomSpace = if (copying && !solved) s.touch + s.unit(19) else s.unit(22)
        val sheet = Modifier.fillMaxSize().padding(top = topSpace, bottom = bottomSpace)
            .semantics {
                contentDescription = if (copying) play.lang.text("Write $symbol here", "כתבו כאן $symbol", "Напиши здесь $symbol")
                else play.lang.text("Trace $symbol from the yellow dot", "עברו על $symbol מהנקודה הצהובה", "Обведи $symbol от жёлтой точки")
            }
            .pointerInput(guide, copying, solved) {
                if (solved) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    lastTouch = play.turn.hints + if (letter) play.turn.misses else 0
                    play.resetFeedback()
                    val paper = Paper(size.toSize())
                    val p = paper.point(down.position)
                    val strokeAtStart = guide.stroke
                    val startIndex = guide.index
                    val valid = copying || guide.down(p)
                    if (copying) drawing = listOf(p)
                    while (true) {
                        val event = awaitPointerEvent()
                        val input = event.changes.find { it.id == down.id } ?: break
                        if (input.isConsumed) break
                        val next = paper.point(input.position)
                        if (copying) {
                            if (drawing.size in 1..1499 && drawing.last().distance(next) > .48f) drawing = drawing + next
                        } else if (valid) {
                            guide.move(next)
                            revision++
                        }
                        input.consume()
                        if (!input.pressed) break
                    }
                    if (copying) {
                        if (drawing.isNotEmpty() && drawings.size < 50) drawings.add(drawing)
                        drawing = emptyList()
                    } else {
                        guide.lift()
                        when {
                            guide.finished -> play.correct()
                            !valid || (strokeAtStart == guide.stroke && guide.index == startIndex) ->
                                play.retry(audio = "resume")
                            else -> play.trace(guide.position)
                        }
                    }
                }
            }
        Canvas(sheet) {
            val paper = Paper(size)
            ruled(paper, play.item.language == Language.HE)
            if (copying && (!solved || drawings.isNotEmpty())) {
                if (!solved && play.turn.showOutline) {
                    val stroke = Stroke(9f * paper.u, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    glyph.forEach { drawPath(paper.path(it), accent.copy(alpha = .23f), style = stroke) }
                }
                (drawings + listOf(drawing)).forEach { line ->
                    val ink = if (solved) Teal else accent
                    if (line.size == 1) drawCircle(ink, 2.8f * paper.u, paper.pixel(line.first()))
                    else if (line.isNotEmpty()) drawPath(
                        paper.path(line), ink,
                        style = Stroke(5.6f * paper.u, cap = StrokeCap.Round, join = StrokeJoin.Round),
                    )
                }
            } else {
                // Guide is a pure geometry object. Invalidate only the drawing phase on touch.
                @Suppress("UNUSED_VARIABLE") val frame = revision
                drawGuide(guide, solved, accent, if (lastTouch == demoRequest) -1f else demo.value, paper)
            }
        }
        Row(
            Modifier.align(Alignment.TopStart).padding(start = s.unit(22), top = s.unit(11)),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(s.unit(5)),
        ) {
            Canvas(Modifier.size(sampleSize)) {
                val model = Paper(size)
                glyph.forEach {
                    drawPath(model.path(it), accent, style = Stroke(10f * model.u, cap = StrokeCap.Round, join = StrokeJoin.Round))
                }
            }
            if (symbol.first().isLetter()) {
                if (symbol != symbol.lowercase() || play.item.pairStart != symbol) Words(
                    if (symbol == symbol.lowercase()) play.item.pairStart else symbol.lowercase(), with(LocalDensity.current) { (sampleSize * .6f).toSp() },
                    color = play.page.trail.dark, face = Print,
                )
                Spacer(Modifier.width(s.unit(4)))
                Picture(play.item.example, Modifier.size(sampleSize * .82f))
            } else {
                DotPattern(play.item.a, (sampleSize * 1.75f).coerceAtLeast(64.dp))
            }
        }
        val corner = Modifier.align(Alignment.TopEnd).padding(s.unit(16))
        if (!solved) {
            CircleAction(Mark.RETRY, strings.text("Clear drawing", "ניקוי הלוח", "Очистить доску"), corner) {
                play.trace(null)
                reset++
                drawings.clear()
                drawing = emptyList()
                play.resetFeedback()
            }
        } else Box(corner.size(s.touch).background(Teal, CircleShape), contentAlignment = Alignment.Center) {
            Icon(Mark.CHECK, s.touch * .58f, Color.White)
        }
        if (copying && !solved) {
            Row(
                Modifier.align(Alignment.BottomCenter).padding(bottom = s.unit(16)),
                horizontalArrangement = Arrangement.spacedBy(s.unit(18)),
            ) {
                Action(strings.text("Undo", "ביטול", "Отменить"), Modifier.weight(1f, false), icon = Mark.UNDO, enabled = drawings.isNotEmpty()) {
                    drawings.removeLastOrNull()
                    play.resetFeedback()
                }
                Action(strings.check, Modifier.weight(1f, false), icon = Mark.CHECK, primary = true, enabled = drawings.isNotEmpty()) {
                    if (matchesCopy(glyph, drawings, play.age)) play.correct()
                    else play.retry(audio = "fix_lines")
                }
            }
        }
    }
}
