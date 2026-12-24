package dev.littlegrove.ui

import android.graphics.Matrix
import android.graphics.Region
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.littlegrove.GroveModel
import dev.littlegrove.games.*
import dev.littlegrove.learn.Line
import dev.littlegrove.learn.Point

private val Paint.color get() = when (this) {
    Paint.RED -> Color(0xFFF44250)
    Paint.ORANGE -> Color(0xFFFF8A30)
    Paint.YELLOW -> Color(0xFFFFD537)
    Paint.GREEN -> Color(0xFF41B958)
    Paint.BLUE -> Color(0xFF317DEB)
    Paint.PURPLE -> Purple
    Paint.PINK -> Color(0xFFF863B3)
    Paint.TEAL -> Color(0xFF10C5B9)
    Paint.BROWN -> Color(0xFF985937)
    Paint.BLACK -> Color(0xFF25293A)
    Paint.LIME -> Color(0xFFADDB39)
    Paint.SKY -> Color(0xFF77D9FF)
}

@Composable
internal fun DrawingBoard(model: GroveModel, board: Drawing, speak: () -> Unit) {
    val s = LocalStage.current
    val lang = strings
    val narrow = s.w < 500.dp
    val gap = s.unit(20).coerceAtLeast(8.dp)
    val done = lang.text("Done", "סיימתי", "Готово")
    val direction = lang.direction(board)
    TopRow {
        CircleAction(Mark.BACK, lang.back) { model.back() }
        if (narrow) Spacer(Modifier.weight(1f))
        else Words(direction, s.font(31), Modifier.weight(1f), face = Display, lines = 2, fit = true)
        DrawingButton(Mark.UNDO, lang.text("Undo", "ביטול", "Отменить"), board.canUndo) { model.editDrawing(Drawing::undo) }
        DrawingButton(Mark.RETRY, lang.clear, !board.picture.empty) { model.editDrawing(Drawing::clear) }
        if (narrow) Spacer(Modifier.weight(1f))
        if (s.small) DrawingButton(Mark.CHECK, done, !board.picture.empty) { model.editDrawing(Drawing::finish) }
        else Action(done, icon = Mark.CHECK, primary = true, enabled = !board.picture.empty) { model.editDrawing(Drawing::finish) }
        SoundButton(model) { if (!board.picture.empty) speak() }
    }
    Column(
        Modifier.fillMaxSize().padding(start = gap, end = gap, top = s.top + s.touch + gap, bottom = gap),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(gap),
    ) {
        if (narrow) Words(direction, s.font(27), Modifier.fillMaxWidth(), face = Display, lines = 2, fit = true)
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            val across = if (s.wide) maxHeight else maxWidth
            val pad = gap * .55f
            val available = across - pad * 2
            val preview = (available / 4).coerceIn(48.dp, s.unit(116).coerceAtLeast(48.dp))
            // Use balanced rows in portrait and add a third column when a
            // short landscape phone cannot fit two full columns of colors.
            val slots = (available / 48.dp).toInt().coerceAtLeast(1)
            val columns = when {
                s.wide -> if (slots >= board.colorCount / 2) 2 else 3
                slots >= board.colorCount -> board.colorCount
                else -> minOf(slots, board.colorCount / 2)
            }
            val rows = (board.colorCount + columns - 1) / columns
            val swatch = (available / if (s.wide) rows else columns).coerceIn(48.dp, s.unit(84).coerceAtLeast(48.dp))
            val tray = Modifier.raised(s.unit(32)).padding(pad)
            val sheets: @Composable () -> Unit = {
                for (sheet in Sheet.entries) {
                    val active = board.sheet == sheet
                    val shape = RoundedCornerShape(24)
                    Box(
                        Modifier.size(preview).semantics { selected = active }.tap(lang.describe(sheet)) {
                            model.editDrawing { it.open(sheet) }
                        }.padding(3.dp).background(if (active) Mint else Color.White, shape)
                            .border(if (active) 3.dp else 1.dp, if (active) Teal else Color(0xFFE4DDC8), shape),
                        contentAlignment = Alignment.Center,
                    ) { SheetPreview(sheet, Modifier.fillMaxSize(.86f)) }
                }
            }
            val colors: @Composable () -> Unit = {
                Column(tray, horizontalAlignment = Alignment.CenterHorizontally) {
                    for (row in Paint.entries.take(board.colorCount).chunked(columns)) {
                        Row {
                            for (paint in row) {
                                Swatch(paint, swatch, board.paint == paint) { model.editDrawing { it.choose(paint) } }
                            }
                        }
                    }
                }
            }
            if (s.wide) Row(
                Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(gap, Alignment.CenterHorizontally),
            ) {
                Column(tray) { sheets() }
                Box(Modifier.weight(1f, false)) { DrawingPaper(board, model) }
                colors()
            } else Column(
                Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(gap, Alignment.CenterVertically),
            ) {
                Row(tray) { sheets() }
                Box(Modifier.weight(1f, false)) { DrawingPaper(board, model) }
                colors()
            }
        }
    }
}

@Composable
private fun DrawingButton(mark: Mark, label: String, enabled: Boolean, click: () -> Unit) {
    val side = LocalStage.current.touch
    val primary = mark == Mark.CHECK && enabled
    Box(
        Modifier.size(side).tap(label, enabled, click).alpha(if (enabled) 1f else .62f)
            .raised(side, if (primary) Teal else Cream, if (primary) DarkTeal else Color(0xFFE7DDBC)),
        contentAlignment = Alignment.Center,
    ) { Icon(mark, side * .48f, if (primary) Color.White else Ink) }
}

@Composable
private fun Swatch(paint: Paint, side: Dp, active: Boolean, choose: () -> Unit) {
    Box(
        Modifier.size(side).semantics { selected = active }.tap(strings.describe(paint), onClick = choose)
            .padding(side * .035f).then(if (active) Modifier.border(3.dp, Ink, CircleShape) else Modifier)
            .padding(side * .09f).background(paint.color, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (active) Icon(Mark.CHECK, side * .45f, if (paint.color.luminance() > .45f) Ink else Color.White)
    }
}

private class Outlines(sheet: Sheet) {
    val areas = sheet.areas.map { PathParser().parsePathString(it.path).toPath() }
    val details = PathParser().parsePathString(sheet.details).toPath()

    // Android regions use integer coordinates. Rasterize once at 10× sheet
    // resolution so that even the small, curved areas follow the visible ink.
    private val hits by lazy {
        val scale = Matrix().apply { setScale(10f, 10f) }
        val clip = Region(0, 0, 1000, 1000)
        areas.map { area ->
            val path = android.graphics.Path()
            area.asAndroidPath().transform(scale, path)
            Region().apply { setPath(path, clip) }
        }
    }
    fun areaAt(point: Offset) = hits.indexOfLast { it.contains((point.x * 10).toInt(), (point.y * 10).toInt()) }
}

private val outline = Stroke(1.7f, cap = StrokeCap.Round, join = StrokeJoin.Round)
private val brush = Stroke(3.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)

private inline fun DrawScope.paintAreas(paths: Outlines, fill: (Int) -> Color) {
    paths.areas.forEachIndexed { i, path ->
        drawPath(path, fill(i))
        drawPath(path, Ink, style = outline)
    }
}

@Composable
internal fun SheetPreview(sheet: Sheet, modifier: Modifier) {
    if (sheet == Sheet.BLANK) {
        BoxWithConstraints(modifier, contentAlignment = Alignment.Center) { Icon(Mark.EDIT, maxWidth * .75f, Teal) }
        return
    }
    val paths = remember(sheet) { Outlines(sheet) }
    Canvas(modifier) {
        scale(size.minDimension / 100f, Offset.Zero) {
            paintAreas(paths) { sheet.areas[it].preview.color }
            drawPath(paths.details, Ink, style = outline)
        }
    }
}

private fun DrawScope.paintLine(points: Line, color: Color) {
    if (points.isEmpty()) return
    val first = points.first()
    if (points.size == 1) drawCircle(color, brush.width / 2, Offset(first.x, first.y))
    else drawPath(Path().apply {
        moveTo(first.x, first.y)
        for (i in 1..points.lastIndex) lineTo(points[i].x, points[i].y)
    }, color, style = brush)
}

@Composable
internal fun DrawingPaper(board: Drawing, model: GroveModel? = null) {
    val paths = remember(board.sheet) { Outlines(board.sheet) }
    val picture = board.picture
    val lang = strings
    val description = lang.describe(board.sheet)
    val live = remember(board) { mutableStateListOf<Point>() }
    val input = if (model == null) Modifier else Modifier.semantics {
        val next = board.hint().firstOrNull()
        if (next != null) onClick(lang.text("Color next area", "צביעת החלק הבא", "Раскрасить следующую часть")) {
            model.gameTap(next)
            true
        }
    }.pointerInput(board) {
        awaitEachGesture {
            val down = awaitFirstDown()
            down.consume()
            val unit = size.width / 100f
            fun point(pos: Offset) = Point((pos.x / unit).coerceIn(0f, 100f), (pos.y / unit).coerceIn(0f, 100f))
            val first = point(down.position)
            val area = paths.areaAt(down.position / unit)
            live.add(first)
            while (true) {
                val change = awaitPointerEvent().changes.find { it.id == down.id } ?: break
                if (change.isConsumed) break
                change.consume()
                val next = point(change.position)
                if ((live.size > 1 || (change.position - down.position).getDistance() > viewConfiguration.touchSlop) &&
                    live.last().distance(next) > .35f) live.add(next)
                if (!change.pressed) {
                    if (live.size == 1 && area >= 0) model.gameTap(area)
                    else model.editDrawing { it.draw(live.toList()) }
                    break
                }
            }
            live.clear()
        }
    }
    Box(Modifier.aspectRatio(1f).raised(22.dp, Color.White).semantics { contentDescription = description }.then(input)) {
        // Keep the finished picture off the live stroke’s redraw path.
        Canvas(Modifier.fillMaxSize().graphicsLayer()) {
            scale(size.minDimension / 100f, Offset.Zero) {
                paintAreas(paths) { picture.fills[it]?.color ?: Color.White }
                for (stroke in picture.strokes) paintLine(stroke.points, stroke.paint.color)
                drawPath(paths.details, Ink, style = outline)
            }
        }
        Canvas(Modifier.fillMaxSize()) {
            scale(size.minDimension / 100f, Offset.Zero) { paintLine(live, board.paint.color) }
        }
    }
}
