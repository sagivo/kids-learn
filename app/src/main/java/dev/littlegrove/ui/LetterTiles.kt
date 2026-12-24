package dev.littlegrove.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import dev.littlegrove.learn.Language
import dev.littlegrove.learn.Trail

/** The individual letters move to their natural widths; the final label is
 * a single typeset word, including when revisiting a word without sound cues. */
@Composable
fun LetterLine(play: Play, modifier: Modifier) {
    val s = LocalStage.current
    val calm = LocalCalm.current
    val word = play.item.symbols
    val building = play.item.spelled
    val parts = if (building) play.item.letters else play.item.blendParts
    val together = play.solved || (!building && !play.blending)
    val join by animateFloatAsState(
        if (together) 1f else 0f, tween(if (calm) 0 else 480, if (calm) 0 else 120), label = "blend",
    )
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val gap = s.unit(16)
        val side = minOf((maxWidth - gap * (parts.size - 1)) / parts.size, maxHeight * .87f, s.unit(168))
        val radius = side * .17f
        val multi = !building && play.lang != Language.EN
        val font = with(LocalDensity.current) { (side * if (multi || parts.any { it.length > 1 }) .50f else .68f + join * .07f).toSp() }
        val ink = if (play.lang == Language.HE) Modifier else Modifier.offset(y = -side * .045f)
        val whole = join == 1f
        val listen = if (whole) Modifier.hear(
            if (play.solved) strings.hearWord else strings.text("Hear the sounds", "שמיעת חלקי המילה", "Послушать по частям"), onClick = play::hearLetters,
        ) else Modifier
        val backdrop = if (join == 0f) Modifier else Modifier.raised(
            radius, Teal.copy(alpha = join), DarkTeal.copy(alpha = join), s.unit(6) * join,
        )
        Row(
            Modifier.height(side * 1.1f).then(listen).then(backdrop).padding(horizontal = side * .32f * join),
            horizontalArrangement = Arrangement.spacedBy(gap * (1f - join)),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (whole) {
                if (play.voice.position < 0) Words(play.item.printedWord, font, ink, Color.White, Print)
                else parts.forEachIndexed { index, letter ->
                    val spoken = play.voice.position == index || multi && play.voice.position == 1
                    Words(letter, font, ink, if (spoken) Butter else Color.White, Print)
                }
                return@Row
            }
            parts.forEachIndexed { index, ch ->
                val next = !together && index == play.sounded
                val filled = together || index < play.sounded
                val cell = Modifier.widthIn(min = side * (1f - join)).fillMaxHeight()
                if (building && !filled) {
                    Space(cell, side, next, if (next && play.showAnswer) word[index] else null)
                } else {
                    val color by animateColorAsState(
                        if (filled) Teal else if (next) Purple else Trail.READING.wash,
                        tween(if (calm) 0 else 150), label = "letter color",
                    )
                    val sound = when {
                        together -> Modifier
                        building -> Modifier.hear(strings.hear(ch)) { play.voice.say(play.item.letterClip(word[index])) }
                        else -> Modifier.tap(if (play.voice.enabled) {
                            if (multi) strings.hear(if (index == 0) ch else play.item.printedWord) else strings.soundOf(ch)
                        } else strings.text("Select $ch", "בחירת $ch", "Выбрать $ch"), enabled = filled || next) {
                            play.letter(index)
                        }
                    }
                    Box(
                        cell.then(sound).raised(
                            radius, color, if (filled) DarkTeal else Color(0xFFCEB8E9), s.unit(6) * (1f - join),
                        ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Words(ch, font, ink, if (filled || next) Color.White else Ink, Print)
                        if (next) Box(
                            Modifier.align(Alignment.BottomCenter).padding(bottom = side * .055f)
                                .size(side * .09f).background(Butter, CircleShape),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Space(modifier: Modifier, side: Dp, next: Boolean, example: String?) {
    val shape = RoundedCornerShape(side * .17f)
    val edge = if (next) Purple else Color(0xFFDCD2EA)
    Box(
        modifier.background(if (next) Trail.READING.wash else Color.White, shape)
            .border(if (next) 3.dp else 2.dp, edge, shape),
        contentAlignment = Alignment.Center,
    ) {
        if (example != null) Words(example, with(LocalDensity.current) { (side * .64f).toSp() }, color = Purple, face = Print)
        else Box(
            Modifier.align(Alignment.BottomCenter).padding(bottom = side * .2f)
                .size(side * .42f, side * .045f).background(edge, CircleShape),
        )
    }
}

@Composable
fun LetterRack(play: Play, modifier: Modifier) {
    val s = LocalStage.current
    val used = play.item.symbols.take(play.sounded)
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val gap = s.unit(16)
        val count = play.tiles.size
        val side = minOf((maxWidth - gap * (count - 1)) / count, maxHeight * .87f, s.unit(144))
        Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
            for (ch in play.tiles) {
                val place = Modifier.size(side, side * 1.1f)
                if (ch in used) Box(place.background(Color(0xFFF0EEE6), RoundedCornerShape(side * .17f)))
                else MovableLetter(play, ch, side, place)
            }
        }
    }
}

@Composable
private fun MovableLetter(play: Play, letter: String, side: Dp, modifier: Modifier) {
    var drag by remember(letter) { mutableStateOf(Offset.Zero) }
    val radius = side * .17f
    val hint = play.showAnswer && play.item.symbols.getOrNull(play.sounded) == letter
    val wrong = play.wrong == letter
    val edge = when {
        hint -> Butter
        wrong -> Orange
        else -> Trail.READING.dark
    }
    Box(
        modifier.zIndex(if (drag == Offset.Zero) 0f else 1f)
            .pointerInput(play, letter) {
                detectDragGestures(
                    onDragCancel = { drag = Offset.Zero },
                    onDragEnd = {
                        // An upward slide places the tile in the next slot. Small hands
                        // don't need to land inside an exact rectangle.
                        if (drag.y < -size.height * .45f) play.place(letter)
                        drag = Offset.Zero
                    },
                ) { change, distance ->
                    change.consume()
                    drag += distance
                }
            }
            .graphicsLayer {
                translationX = drag.x
                translationY = drag.y
            }
            .tap(strings.text("Place $letter", "הנחת $letter", "Поставить $letter")) { play.place(letter) }
            .raised(radius, if (wrong) Color(0xFFFFECD5) else Purple, edge, side * .04f)
            .then(if (hint || wrong) Modifier.border(4.dp, edge, RoundedCornerShape(radius)) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        Words(
            letter, with(LocalDensity.current) { (side * if (letter.length > 1) .56f else .69f).toSp() }, Modifier.offset(y = -side * .045f),
            if (wrong) Ink else Color.White, Print,
        )
    }
}
