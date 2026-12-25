package dev.littlegrove.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.littlegrove.learn.Kind
import dev.littlegrove.learn.Trail
import dev.littlegrove.learn.apples
import dev.littlegrove.learn.extendedMath
import dev.littlegrove.learn.picture
import dev.littlegrove.learn.pick

@Composable
fun MathBoard(play: Play) {
    val s = LocalStage.current
    val item = play.item
    val showNumbers = play.turn.hints > 0 || play.solved
    val makeSet = item.kind == Kind.MAKE
    val joining = item.operation == Kind.ADD
    val removing = item.operation == Kind.SUBTRACT
    val part = item.kind == Kind.PART
    val ordering = item.kind == Kind.BEFORE || item.kind == Kind.AFTER
    Column(
        Modifier.fillMaxSize().padding(horizontal = s.unit(30), vertical = s.unit(if (s.short) 18 else 30)),
        verticalArrangement = Arrangement.spacedBy(s.unit(if (s.short) 14 else 19), Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (item.kind.extendedMath) {
            ExtendedMathBoard(play)
            return@Column
        }
        if (item.kind == Kind.MORE || item.kind == Kind.FEWER) {
            Compare(play, showNumbers)
            return@Column
        }
        if (play.turn.choosingOperation) {
            NumberStoryPage(play)
            return@Column
        }
        if (joining || removing || part) {
            val operator = if (removing) "−" else "+"
            val second = if (part && !play.solved) "?" else item.b
            val end = if (part) item.total else if (play.solved) item.result else "?"
            val size = s.unit(if (play.abstractMath) 75 else 49)
            Words(strings.formula("${item.a} $operator $second = $end"), with(LocalDensity.current) { size.toSp() }, face = Print)
        }
        if (makeSet) {
            val target = strings.apples(item.a)
            Words(
                when {
                    play.solved -> strings.text("You picked $target.", "בחרתם $target.", "Выбрано: $target.")
                    play.wrong != null -> strings.text("You picked ${play.picked.size}. Try ${item.a}.", "בחרתם ${play.picked.size}. נסו ${item.a}.", "Выбрано: ${play.picked.size}. Нужно: ${item.a}.")
                    else -> strings.pick(target)
                },
                s.font(34), face = Display, fit = true,
            )
        }
        val model = Modifier.weight(if (s.small && (removing || part)) 1.5f else 1.3f).fillMaxWidth()
        when {
            ordering -> LeftToRight { NumberSteps(play, model) }
            part -> LeftToRight { PartFrame(play, model) }
            play.abstractMath -> Unit
            joining -> JoiningGroup(play, model)
            else -> BoxWithConstraints(model, contentAlignment = Alignment.Center) {
                val count = if (makeSet) play.turn.slots else item.a
                val cols = when {
                    item.kind == Kind.QUICK -> play.turn.quickColumns
                    !s.wide && maxWidth < 345.dp && count in 4..6 -> 3
                    else -> count.coerceIn(1, 5)
                }
                val side = minOf(maxWidth / cols, maxHeight / rows(count, cols), s.unit(if (count == 1) 181 else 151))
                ObjectGroup(play, count, side, cols, showNumbers)
            }
        }
        val lower = Modifier.weight(1f).fillMaxWidth()
        when {
            makeSet && !play.solved -> Action(strings.check, icon = Mark.CHECK, primary = true) {
                play.answer(play.picked.size.toString())
            }
            makeSet -> Unit
            play.turn.composing -> CheckFrame(play, lower)
            joining && play.counting -> ExtraObjects(play, lower)
            play.counting -> Box(lower, contentAlignment = Alignment.Center) {
                // Reserve the answer area so the objects don't jump between taps.
                if (play.picked.isEmpty()) {
                    Words(
                        if (removing) strings.text("Tap ${item.b} to take away", "לחצו על ${item.b} כדי להוריד", "Нажми на ${item.b}, чтобы убрать")
                        else strings.text("Tap each apple", "לחצו על כל תפוח", "Нажми на каждое яблоко"),
                        s.font(31), face = Display, color = Muted, fit = true,
                    )
                } else Words(
                    if (removing) strings.progress(play.picked.size, item.b) else "${play.picked.size}",
                    s.font(51), face = Print, color = DarkTeal, fit = true,
                )
            }
            else -> Pop(lower) { Options(play, Modifier.fillMaxSize()) }
        }
    }
}

internal fun rows(count: Int, cols: Int) = ((count + cols - 1) / cols).coerceAtLeast(1)

internal val Play.objectName get() = if (item.kind == Kind.PROBLEM) item.problem.picture else "apple"

@Composable
private fun Compare(play: Play, numbers: Boolean) {
    val s = LocalStage.current
    val maxCount = maxOf(play.item.a, play.item.b)
    val cols = if (s.wide) minOf(maxCount, 3) else minOf(maxCount, 5)
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val width = if (s.wide) (maxWidth - s.unit(24)) / 2 else maxWidth
        val height = if (s.wide) maxHeight else (maxHeight - s.unit(24)) / 2
        val side = minOf(width * .91f / cols, height * .85f / rows(maxCount, cols), s.unit(155))
        val groups: @Composable () -> Unit = {
            play.options.forEach { option ->
                AnswerTile(option, play, Modifier.size(width, height).semantics {
                    contentDescription = play.lang.apples(option.toInt())
                }) {
                    ObjectGroup(play, option.toInt(), side, cols, numbers)
                }
            }
        }
        if (s.wide) Row(horizontalArrangement = Arrangement.spacedBy(s.unit(24))) { groups() }
        else Column(verticalArrangement = Arrangement.spacedBy(s.unit(24))) { groups() }
    }
}

@Composable
internal fun ObjectGroup(
    play: Play,
    count: Int,
    side: Dp,
    cols: Int,
    numbers: Boolean,
) {
    val kind = play.item.operation
    val active = play.counting || kind == Kind.MAKE && !play.solved
    val guided = play.turn.guidedPicks
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        if (count == 0) {
            val size = side.coerceAtMost(110.dp)
            Box(
                Modifier.size(size).border(3.dp, Color(0xFFE5CC9C), RoundedCornerShape(size * .2f))
                    .semantics { contentDescription = play.lang.text("Empty group", "קבוצה ריקה", "Пустая группа") },
                contentAlignment = Alignment.Center,
            ) {
                if (numbers) Words("0", with(LocalDensity.current) { (size * .5f).toSp() }, face = Print, color = Muted)
            }
        }
        var remaining = 0
        for (row in 0 until rows(count, cols)) {
            Row(horizontalArrangement = Arrangement.Center) {
                for (index in row * cols until minOf((row + 1) * cols, count)) {
                    val order = play.picked.indexOf(index)
                    val removed = kind == Kind.SUBTRACT && order != -1
                    if (!removed) remaining++
                    val badge = when {
                        order >= 0 && !removed -> order + 1
                        removed || kind == Kind.MAKE -> null
                        numbers && !play.counting -> remaining
                        else -> null
                    }
                    val label = "${strings.picture(play.objectName).replaceFirstChar { it.uppercase() }} ${index + 1}"
                    val button = when {
                        removed -> Modifier.semantics { contentDescription = play.lang.text("$label taken away", "הוסר: $label", "Убрано: $label") }
                        active && (order < 0 || kind == Kind.MAKE) -> Modifier.semantics { selected = order >= 0 }
                            .tap(label) { play.pick(index) }
                        else -> Modifier
                    }
                    CountObject(play.objectName, side, badge, removed, index in guided, button)
                }
            }
        }
    }
}

@Composable
internal fun CountObject(
    picture: String,
    side: Dp,
    badge: Int?,
    removed: Boolean = false,
    hint: Boolean = false,
    button: Modifier = Modifier,
) {
    val change by animateFloatAsState(
        if (removed || badge != null) 1f else 0f,
        tween(if (LocalCalm.current) 0 else 225), label = "count object",
    )
    Box(
        Modifier.size(side).then(button)
            .background(if (hint) Trail.MATH.wash else Color.Transparent, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Picture(
            picture,
            Modifier.size(side * .82f).graphicsLayer {
                scaleX = 1f - change * if (removed) .28f else .1f
                scaleY = scaleX
                alpha = if (removed) 1f - change * .78f else 1f
                rotationZ = -change * 8f
            },
        )
        if (removed) Icon(Mark.CLOSE, side * .53f, Ink)
        else if (badge != null) {
            Box(
                Modifier.align(Alignment.BottomEnd).size(side * .39f).background(Teal, CircleShape),
                contentAlignment = Alignment.Center,
            ) { Words("$badge", with(LocalDensity.current) { (side * .23f).toSp() }, color = Color.White, face = Display) }
        }
    }
}
