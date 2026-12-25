package dev.littlegrove.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import dev.littlegrove.learn.Kind
import dev.littlegrove.learn.Trail
import dev.littlegrove.learn.picture
import dev.littlegrove.learn.problemText

/** Show the starting quantity and let the child reason about the change
 * before disclosing a sign or presenting the numerical choices. */
@Composable
fun ColumnScope.NumberStoryPage(play: Play) {
    val s = LocalStage.current
    val story = play.item.problem
    val (first, second) = strings.problemText(play.item.value)
    BoxWithConstraints(
        Modifier.weight(1.5f).fillMaxWidth().hear(strings.text("Hear the math story", "שמיעת סיפור החשבון", "Послушать задачу"), play::replay),
        contentAlignment = Alignment.Center,
    ) {
        val size = minOf(s.unit(39), maxWidth / 13.5f, maxHeight * .19f)
        val font = with(LocalDensity.current) { size.toSp() }
        val cols = story.start.coerceAtMost(5)
        val side = minOf(maxWidth / cols, (maxHeight - size * 3.2f) / rows(story.start, cols), s.unit(136))
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            repeat(rows(story.start, cols)) { row ->
                Row {
                    repeat(minOf(story.start - row * cols, cols)) {
                        Picture(story.picture, Modifier.size(side).padding(side * .055f))
                    }
                }
            }
            Spacer(Modifier.height(size * .25f))
            Words(first, font, face = Print, fit = true)
            Words(second, font, face = Print, color = DarkTeal, fit = true)
        }
    }
    BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
        val gap = s.unit(20)
        val width = minOf((maxWidth - gap) / 2, s.unit(266))
        val height = minOf(maxHeight, width * .8f)
        val symbol = with(LocalDensity.current) { (height * .38f).toSp() }
        val label = with(LocalDensity.current) { minOf(height * .19f, width * .165f).toSp() }
        Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
            for (operation in listOf(Kind.ADD, Kind.SUBTRACT)) {
                val plus = operation == Kind.ADD
                AnswerTile(operation.name, play, Modifier.size(width, height), operation) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Words(if (plus) "+" else "−", symbol, face = Print, color = if (plus) DarkTeal else Trail.MATH.dark)
                        Words(if (plus) strings.text("Add", "להוסיף", "Добавить") else strings.text("Take away", "להוריד", "Убрать"), label, face = Display, fit = true)
                    }
                }
            }
        }
    }
}

/** The first set stays put. Each tap on a second-set object fills the
 * next spot here. This also works for zero plus a nonempty set. */
@Composable
fun JoiningGroup(play: Play, modifier: Modifier) {
    val s = LocalStage.current
    val item = play.item
    // Older solved addition turns predate the tap-to-join interaction.
    val count = if (play.solved) item.total else item.a + play.picked.size
    val numbered = play.solved || play.turn.hints > 0 && !play.counting
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val cols = minOf(5, item.total)
        val lines = rows(item.total, cols)
        val side = minOf(maxWidth / (cols + .24f), maxHeight / (lines + .24f), s.unit(152))
        val shape = RoundedCornerShape(side * .3f)
        Column(
            Modifier.background(Color(0xFFE4F5E9), shape).border(2.dp, Color(0xFFA9D5BE), shape)
                .padding(side * .12f),
        ) {
            repeat(lines) { row ->
                Row {
                    repeat(cols) { col ->
                        val i = row * cols + col
                        val badge = if (numbered) i + 1 else null
                        when {
                            i >= item.total -> Spacer(Modifier.size(side))
                            i < item.a -> CountObject(play.objectName, side, badge)
                            i < count -> Pop { CountObject(play.objectName, side, badge) }
                            else -> Box(Modifier.size(side), contentAlignment = Alignment.Center) {
                                Box(Modifier.size(side * .76f).border(2.dp, Color(0xFFA9D5BE), CircleShape))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ExtraObjects(play: Play, modifier: Modifier) {
    val s = LocalStage.current
    val count = play.turn.slots
    val picture = play.objectName
    val guided = play.turn.guidedPicks
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val side = minOf(maxWidth / count, maxHeight, s.unit(157))
        Row {
            repeat(count) { i ->
                if (i in play.picked) {
                    Spacer(Modifier.size(side))
                } else Box(
                    Modifier.size(side).tap(strings.text("Add $picture ${i + 1}", "הוספה: ${strings.picture(picture)} ${i + 1}", "Добавить: ${strings.picture(picture)} ${i + 1}")) { play.pick(i) }
                        .padding(side * .05f)
                        .raised(side * .45f, if (i in guided) Butter else Trail.MATH.wash, Color(0xFFEAC283), side * .045f),
                    contentAlignment = Alignment.Center,
                ) {
                    Picture(picture, Modifier.size(side * .68f))
                    Box(
                        Modifier.align(Alignment.BottomEnd).padding(side * .088f).size(side * .30f)
                            .background(Teal, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) { Icon(Mark.PLUS, side * .22f, Color.White) }
                }
            }
        }
    }
}
