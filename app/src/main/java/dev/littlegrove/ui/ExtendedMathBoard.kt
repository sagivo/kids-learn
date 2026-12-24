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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.littlegrove.learn.*

@Composable
internal fun ColumnScope.ExtendedMathBoard(play: Play) {
    val s = LocalStage.current
    val item = play.item
    val groups = item.kind == Kind.GROUPS || item.kind == Kind.SHARE
    val concrete = !play.abstractMath || play.solved
    val answer = if (play.solved) "${item.result}" else "?"
    val size = s.unit(if (concrete) 51 else 75)
    Words(strings.formula("${item.equation} = $answer"), with(LocalDensity.current) { size.toSp() }, face = Print, fit = true)
    if (concrete) {
        val middle = Modifier.weight(1.3f).fillMaxWidth()
        LeftToRight {
            if (groups) GroupPlates(play, middle) else DoubleFrame(play, middle)
        }
        if (item.strategy != item.equation && (play.turn.level == 0 || play.turn.supported || play.solved)) {
            Words(strings.formula(item.strategy), with(LocalDensity.current) { s.unit(34).toSp() },
                color = DarkTeal, face = Print, fit = true)
        }
    }
    val lower = Modifier.weight(1f).fillMaxWidth()
    when {
        !play.counting -> Pop(lower) { Options(play, Modifier.fillMaxSize()) }
        item.kind == Kind.SHARE -> Box(lower, contentAlignment = Alignment.Center) {
            val remaining = item.a - item.b * play.picked.size
            Row(Modifier.widthIn(max = s.unit(640)), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(s.unit(20), Alignment.CenterHorizontally)) {
                // Keep the pool's width fixed as it empties so the deal button stays put.
                BoxWithConstraints(Modifier.weight(1f).widthIn(max = s.unit(330)), contentAlignment = Alignment.Center) {
                    val frames = if (item.a > 10) 2 else 1
                    val width = minOf(maxWidth / (frames + .15f), maxHeight, s.unit(160))
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        LeftToRight {
                            Row(horizontalArrangement = Arrangement.spacedBy(width * .1f)) {
                                repeat(frames) { DotPattern((remaining - 10 * it).coerceIn(0, 10), width) }
                            }
                        }
                        Words(strings.text("$remaining left", "נותרו $remaining", "Осталось: $remaining"),
                            s.font(32), Modifier.weight(1f, false), color = Muted, fit = true)
                    }
                }
                Action(strings.text("1 each", "אחת לכל קבוצה", "По одной"), Modifier.weight(1f, false), icon = Mark.PLUS, primary = true) {
                    play.pick(play.picked.size)
                }
            }
        }
        else -> Box(lower, contentAlignment = Alignment.Center) {
            Words(strings.progress(play.picked.size, item.a), s.font(38), face = Display, color = Muted)
        }
    }
}

/** The same two ten-frames support three strategies. Newly added dots have
 * a plus as well as a different color. Removed dots stay visible under an X. */
@Composable
private fun DoubleFrame(play: Play, modifier: Modifier) {
    val s = LocalStage.current
    val item = play.item
    val subtract = item.kind == Kind.BRIDGE_SUBTRACT
    val full = maxOf(item.a, item.result)
    val description = strings.text(
        "${item.a} starting dots, ${item.b} ${if (subtract) "removed" else "added"}",
        "בהתחלה ${item.a} נקודות, ${if (subtract) "הוסרו" else "נוספו"} ${item.b}",
        "Сначала ${item.a} точек, ${if (subtract) "убрали" else "добавили"} ${item.b}",
    )
    BoxWithConstraints(modifier.semantics { contentDescription = description }, contentAlignment = Alignment.Center) {
        val cell = minOf(maxWidth / 10.8f, maxHeight / 2.3f, s.unit(81))
        val shape = RoundedCornerShape(cell * .16f)
        Row(horizontalArrangement = Arrangement.spacedBy(cell * .36f)) {
            repeat(2) { frame ->
                Column(Modifier.background(Color(0xFFB6D6C8), shape).padding(cell * .04f)) {
                    repeat(2) { row ->
                        Row {
                            repeat(5) { col ->
                                val i = frame * 10 + row * 5 + col
                                val added = i >= item.a
                                val removed = subtract && i >= item.result
                                Box(Modifier.size(cell).padding(cell * .035f).background(Color.White, shape),
                                    contentAlignment = Alignment.Center) {
                                    if (i < full) {
                                        val color = when {
                                            removed -> Color(0xFFFFD4AC)
                                            added -> Teal
                                            else -> Orange
                                        }
                                        Box(Modifier.size(cell * .77f).background(color, CircleShape), contentAlignment = Alignment.Center) {
                                            if (removed) Icon(Mark.CLOSE, cell * .6f, Ink)
                                            else if (added) Icon(Mark.PLUS, cell * .47f, Color.White)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** In multiplication, collect whole groups. In division each tap deals one
 * more dot to every plate. The plate count never changes during a turn. */
@Composable
private fun GroupPlates(play: Play, modifier: Modifier) {
    val item = play.item
    val share = item.kind == Kind.SHARE
    val groups = if (share) item.b else item.a
    val each = when {
        !share -> item.b
        play.solved -> item.result
        else -> play.picked.size
    }
    val s = LocalStage.current
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val side = minOf(maxWidth / (groups + .3f), maxHeight, s.unit(179))
        Row(horizontalArrangement = Arrangement.spacedBy(side * .07f)) {
            repeat(groups) { index ->
                val picked = index in play.picked
                val active = !share && play.counting && !picked
                val highlight = if (share) index == 0 && !play.counting else picked || play.solved
                val edge = when {
                    highlight -> Teal
                    active -> Orange
                    else -> Color(0xFFA1BFB4)
                }
                val label = strings.text("Group ${index + 1}", "קבוצה ${index + 1}", "Группа ${index + 1}") + ": " + strings.dots(each)
                val touch = if (active) Modifier.tap(label) { play.pick(index) }
                    else Modifier.semantics { contentDescription = label }
                val bg = when {
                    highlight -> Color(0xFFDBF5EA)
                    active && play.turn.hints > 0 -> Butter
                    else -> Color.White
                }
                Box(Modifier.size(side).then(touch).background(bg, CircleShape)
                    .border(if (highlight) 3.dp else 2.dp, edge, CircleShape), contentAlignment = Alignment.Center) {
                    PlateDots(each, side)
                    if (active || !share && picked) {
                        Box(Modifier.align(Alignment.BottomEnd).size(side * .31f).background(edge, CircleShape),
                            contentAlignment = Alignment.Center) {
                            Icon(if (active) Mark.PLUS else Mark.CHECK, side * .23f, Color.White)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlateDots(count: Int, side: Dp) {
    // A familiar dice pattern makes small groups easy to recognize.
    val spots = buildList {
        if (count >= 2) addAll(listOf(Alignment.TopStart, Alignment.BottomEnd))
        if (count >= 4) addAll(listOf(Alignment.TopEnd, Alignment.BottomStart))
        if (count % 2 == 1) add(Alignment.Center)
    }
    Box(Modifier.size(side * .61f)) {
        for (spot in spots) Pop(Modifier.align(spot).size(side * .19f)) {
            Box(Modifier.fillMaxSize().background(DarkTeal, CircleShape))
        }
    }
}
