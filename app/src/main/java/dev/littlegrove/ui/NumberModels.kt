package dev.littlegrove.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.littlegrove.learn.Trail
import dev.littlegrove.learn.dots

/** Link each step to the same arrangement of dots. In a review the number
 * alone can be enough. Asking for help brings back the quantities. */
@Composable
fun NumberSteps(play: Play, modifier: Modifier) {
    val s = LocalStage.current
    val steps = play.item.steps
    val dots = !play.abstractMath || play.solved
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val side = minOf(maxWidth / (steps.size + .45f * (steps.size - 1)), maxHeight * .78f, s.unit(195))
        Row(verticalAlignment = Alignment.CenterVertically) {
            steps.forEachIndexed { index, n ->
                if (index != 0) Icon(Mark.ARROW, side * .35f, Orange, Modifier.padding(horizontal = side * .05f))
                val question = n == play.item.result
                val hidden = question && !play.solved && !play.showAnswer
                val active = play.voice.position == index
                val bg = when {
                    active -> Butter
                    question && play.solved -> Color(0xFFDBF5EA)
                    question -> Trail.MATH.wash
                    else -> Color.White
                }
                val edge = when {
                    !question -> Color(0xFFD0E0D8)
                    play.solved -> Teal
                    else -> Orange
                }
                val listen = if (hidden) Modifier.semantics { contentDescription = play.lang.text("Missing number", "המספר החסר", "Пропущенное число") }
                    else Modifier.hear(strings.hear(n)) { play.voice.say("n$n") }
                Column(
                    Modifier.width(side).then(listen).raised(side * .18f, bg, edge, side * .04f)
                        .border(if (question) 3.dp else 2.dp, edge, RoundedCornerShape(side * .18f))
                        .padding(vertical = side * .07f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Words(
                        if (hidden) "?" else "$n", with(LocalDensity.current) { (side * .51f).toSp() },
                        color = if (hidden) Trail.MATH.dark else Ink, face = Print,
                    )
                    if (dots) DotPattern(n, side * .82f)
                }
            }
        }
    }
}

@Composable
internal fun DotPattern(n: Int, width: Dp) {
    val description = strings.dots(n)
    Canvas(Modifier.size(width, width * .4f).semantics { contentDescription = description }) {
        val cell = size.width / 5
        repeat(10) { i ->
            val center = Offset((i % 5 + .5f) * cell, (i / 5 + .5f) * cell)
            if (i < n) drawCircle(DarkTeal, cell * .4f, center)
            else drawCircle(Color(0xFFC3CFC5), cell * .36f, center, style = Stroke(cell * .08f))
        }
    }
}

/** Keep the first part fixed. Children can try different arrangements in
 * the remaining spaces before deciding to check the whole. */
@Composable
fun PartFrame(play: Play, modifier: Modifier) {
    val s = LocalStage.current
    val slots = play.turn.slots
    val guided = play.turn.guidedPicks
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val side = minOf(maxWidth / 5, maxHeight / (slots / 5), s.unit(123))
        val shape = RoundedCornerShape(side * .18f)
        Column(Modifier.background(Color(0xFFDBE9DF), shape).border(2.dp, Color(0xFF97B9AC), shape)) {
            repeat(slots / 5) { row ->
                Row {
                    repeat(5) { column ->
                        val index = row * 5 + column
                        val fixed = index < play.item.a
                        val order = play.picked.indexOf(index)
                        val filled = order >= 0
                        val hint = index in guided
                        val name = when {
                            fixed -> strings.text("Starting dot", "נקודה התחלתית", "Начальная точка")
                            filled -> strings.text("Added dot", "נקודה שנוספה", "Добавленная точка")
                            else -> strings.text("Empty space", "משבצת ריקה", "Пустая клетка")
                        } + " ${index + 1}"
                        val touch = if (play.turn.composing && !fixed) {
                            Modifier.semantics { selected = filled }.tap(name) { play.pick(index) }
                        } else Modifier.semantics { contentDescription = name }
                        Box(
                            Modifier.size(side).then(touch).padding(side * .037f)
                                .background(if (hint) Butter else Color.White, RoundedCornerShape(side * .135f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (fixed) Box(Modifier.size(side * .69f).background(Orange, CircleShape))
                            else if (filled) Pop(Modifier.size(side * .69f).background(Teal, CircleShape)) {
                                when {
                                    !play.turn.composing && (play.turn.hints > 0 || play.solved) ->
                                        Words("${order + 1}", with(LocalDensity.current) { (side * .39f).toSp() }, color = Color.White, face = Display)
                                    hint -> Icon(Mark.CLOSE, side * .42f, Color.White)
                                    else -> Icon(Mark.PLUS, side * .39f, Color.White)
                                }
                            } else if (hint) Icon(Mark.PLUS, side * .46f, DarkTeal)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CheckFrame(play: Play, modifier: Modifier) {
    val s = LocalStage.current
    val item = play.item
    val now = item.a + play.picked.size
    val status = when {
        now > item.total -> strings.text("$now • Take some back", "$now • הורידו כמה", "$now • Убери лишние")
        play.wrong == null -> strings.progress(now, item.total)
        else -> strings.text("$now • Add more", "$now • הוסיפו עוד", "$now • Добавь ещё")
    }
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val words = @Composable { modifier: Modifier ->
            Words(status, s.font(31), modifier, face = Display, color = DarkTeal, fit = true)
        }
        val check = @Composable { Action(strings.check, icon = Mark.CHECK, primary = true, onClick = play::checkPart) }
        if (maxHeight < s.touch + s.unit(110)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(s.unit(24))) {
                words(Modifier.weight(1f, false))
                check()
            }
        } else Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(s.unit(15)),
        ) {
            words(Modifier.weight(1f, false))
            check()
        }
    }
}
