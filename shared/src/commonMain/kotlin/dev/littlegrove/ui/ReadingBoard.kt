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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.littlegrove.learn.Kind
import dev.littlegrove.learn.Language
import dev.littlegrove.learn.soundClip
import dev.littlegrove.learn.wordClip
import dev.littlegrove.learn.Trail
import dev.littlegrove.learn.WordExample

/** Show how two letters form a word and how to split them back into tiles. */
@Composable
internal fun WordDemonstration(play: Play, example: WordExample) {
    val s = LocalStage.current
    BoxWithConstraints(Modifier.fillMaxSize().padding(s.unit(26)), contentAlignment = Alignment.Center) {
        val side = minOf(maxWidth / 2.45f, maxHeight / 2.86f, s.unit(190))
        val font = with(LocalDensity.current) { (side * .68f).toSp() }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(side * .12f),
        ) {
            listOf(example.first, example.second).forEachIndexed { row, parts ->
                if (row > 0) Icon(Mark.DOWN, side * .38f, DarkTeal)
                Row(horizontalArrangement = Arrangement.spacedBy(side * .14f)) {
                    parts.forEachIndexed { index, part ->
                        val key = if (row == 0) index else example.first.size + index
                        val active = play.voice.position == key
                        val whole = part.length > 1
                        val color = if (active) Butter else if (whole) Teal else Purple
                        val edge = if (whole) DarkTeal else Trail.READING.dark
                        val label = if (whole) "${strings.hearWord} $part" else strings.hear(part)
                        Box(
                            Modifier.size(if (whole) side * 1.8f else side, side * 1.05f)
                                .hear(label) { play.voice.say(example.clips[key]) }
                                .raised(side * .18f, color, edge, side * .045f),
                            contentAlignment = Alignment.Center,
                        ) { Words(part, font, color = if (active) Ink else Color.White, face = Print) }
                    }
                }
            }
        }
    }
}

@Composable
fun ReadingBoard(play: Play) {
    val s = LocalStage.current
    val story = play.item.kind == Kind.STORY
    val compactStory = story && s.small
    val inset = when {
        !compactStory -> s.unit(32)
        s.wide -> 4.dp
        else -> ((s.w - s.margin * 2 - 288.dp) / 2).coerceIn(2.dp, s.unit(32))
    }
    Column(
        Modifier.fillMaxSize().padding(horizontal = inset, vertical = if (compactStory) 9.dp else s.unit(32)),
        verticalArrangement = Arrangement.spacedBy(s.unit(21)),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val upper = Modifier.weight(when {
            compactStory && !s.wide -> 1.7f
            story -> 1.45f
            s.wide -> 1.23f
            else -> 1f
        }).fillMaxWidth()
        if (play.item.spelled) {
            val space by animateFloatAsState(
                if (play.solved) .02f else 1f, tween(if (LocalCalm.current) 0 else 400), label = "rack space",
            )
            KeyPicture(play, upper)
            LetterLine(play, Modifier.weight(1f).fillMaxWidth())
            if (!play.solved) LetterRack(play, Modifier.weight(space).fillMaxWidth())
            else Spacer(Modifier.weight(space))
            return@Column
        }
        when (play.item.kind) {
            Kind.SOUND -> KeyPicture(play, upper)
            Kind.HEAR -> SoundBoxes(play, upper)
            Kind.MATCH, Kind.GAP, Kind.SWAP -> MissingLetter(play, upper)
            Kind.BLEND -> LetterLine(play, upper)
            Kind.STORY -> StoryPage(play, upper)
            else -> Unit
        }
        val space by animateFloatAsState(
            if (play.blending) .46f else 1f, tween(if (LocalCalm.current) 0 else 370), label = "picture space",
        )
        if (play.blending) {
            Row(
                Modifier.weight(space).fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                val parts = play.item.blendParts
                for (i in parts.indices) {
                    Box(Modifier.size(s.unit(24)).background(if (i < play.sounded) Teal else Color(0xFFDED2F3), CircleShape))
                    if (i < parts.lastIndex) Box(Modifier.width(s.unit(95)).height(4.dp).background(Color(0xFFDED2F3)))
                }
            }
        } else if (play.turn.locating) {
            // Decide which sound changed before seeing the new letters.
            Spacer(Modifier.weight(space))
        } else Pop(Modifier.weight(space), wait = if (play.item.kind == Kind.BLEND && !play.turn.review) 225 else 0) {
            Options(play, Modifier.fillMaxSize().padding(horizontal = s.unit(32) - inset))
        }
    }
}

/** One box for each sound, with no letters until the child has heard the
 * word. Then the letters appear in the boxes that held their sounds. */
@Composable
private fun SoundBoxes(play: Play, modifier: Modifier) {
    val s = LocalStage.current
    val parts = play.item.listenParts
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val across = maxWidth > maxHeight * 1.6f
        val side = minOf(maxWidth / (parts.size * 1.13f + if (across) 1.7f else .1f), maxHeight * if (across) .62f else .38f, s.unit(132))
        val font = with(LocalDensity.current) { (side * .62f).toSp() }
        // Someone else can say the sounds when the guide is muted.
        val print = play.solved || !play.voice.enabled
        val speaker = @Composable {
            val size = if (across) side * 1.35f else side * 1.22f
            Box(
                Modifier.size(size).background(Trail.READING.wash, CircleShape).hear(strings.hearWord, play::replay),
                contentAlignment = Alignment.Center,
            ) {
                if (play.solved) Picture(play.item.word, Modifier.size(size * .73f))
                else Icon(if (play.voice.enabled) Mark.SOUND else Mark.MUTE, size * .5f, Purple)
            }
        }
        val boxes = @Composable {
            Row(horizontalArrangement = Arrangement.spacedBy(side * .13f)) {
                parts.forEachIndexed { index, part ->
                    // A stretched word plays as one recording through every box.
                    val speaking = play.voice.position == index || play.voice.position == 0 && play.listeningSmoothly
                    val color = when {
                        speaking -> Butter
                        play.solved -> Teal
                        else -> Color.White
                    }
                    val edge = if (play.solved) DarkTeal else Purple
                    Box(
                        Modifier.size(side, side * 1.08f).raised(side * .2f, color, edge, side * .045f)
                            .border(3.dp, edge, RoundedCornerShape(side * .2f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (print) Words(part, font, color = if (play.solved && !speaking) Color.White else Ink, face = Print, fit = true)
                        else Box(Modifier.size(side * .2f).background(if (speaking) Ink else Color(0xFFDED2F3), CircleShape))
                    }
                }
            }
        }
        if (across) Row(
            horizontalArrangement = Arrangement.spacedBy(side * .3f), verticalAlignment = Alignment.CenterVertically,
        ) { speaker(); boxes() }
        else Column(
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(side * .18f),
        ) { speaker(); boxes() }
    }
}

@Composable
private fun MissingLetter(play: Play, modifier: Modifier) {
    val s = LocalStage.current
    val item = play.item
    val pair = item.kind == Kind.MATCH
    // The old letter stays in place until the child finds a new one.
    val change = item.kind == Kind.SWAP
    val picture = if (pair) item.example else item.word
    val reveal = play.solved || if (pair) play.turn.hints > 0 else play.showAnswer
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val across = maxWidth > maxHeight * 1.6f
        val text = when {
            pair -> listOf(item.pairStart, item.value.lowercase())
            change && !reveal -> item.fromLetters
            else -> item.letters
        }
        val side = minOf(
            maxWidth / (maxOf(3, text.size) * 1.1f + if (across) 1.65f else .1f),
            if (across) maxHeight * .72f else maxHeight * .43f,
            s.unit(154),
        )
        val font = with(LocalDensity.current) { (side * .68f).toSp() }
        val example = @Composable {
            val size = if (across) side * 1.33f else side
            Box(
                Modifier.size(size).background(Trail.READING.wash, CircleShape)
                    .hear(if (pair) strings.text("Hear the letter name", "שמיעת שם האות", "Послушать название буквы") else strings.hearWord) {
                        play.voice.say(if (pair) "name_${item.pairStart.lowercase()}" else wordClip(picture))
                    },
                contentAlignment = Alignment.Center,
            ) {
                Picture(picture, Modifier.size(size * .73f))
                if (play.voice.enabled) Box(
                    Modifier.align(Alignment.BottomEnd).size(size * .31f).background(Purple, CircleShape),
                    contentAlignment = Alignment.Center,
                ) { Icon(Mark.SOUND, size * .18f, Color.White) }
            }
        }
        val line = @Composable {
            Row(
                horizontalArrangement = Arrangement.spacedBy(side * .1f),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                for ((index, letter) in text.withIndex()) {
                    if (pair && index == 1) Icon(Mark.ARROW, side * .44f, Purple)
                    val missing = !play.turn.locating && index == if (pair) 1 else item.gap
                    val hidden = missing && !reveal && !change
                    val speaking = play.voice.position == index
                    val color = when {
                        speaking -> Butter
                        missing && play.solved -> Teal
                        missing -> Trail.READING.wash
                        else -> Color.White
                    }
                    val edge = if (missing) if (play.solved) DarkTeal else Purple else Color(0xFFDBD2EF)
                    val shape = RoundedCornerShape(side * .2f)
                    val listen = when {
                        hidden -> Modifier.semantics { contentDescription = play.lang.text("Missing letter", "אות חסרה", "Пропущенная буква") }
                        pair -> Modifier.hear(strings.hear(letter)) { play.voice.say("name_${letter.lowercase()}") }
                        play.turn.locating -> Modifier.tap(strings.text("Change $letter", "החלפת $letter", "Заменить $letter")) { play.locate(index) }
                        else -> Modifier.hear(strings.hear(letter)) { play.voice.say(item.letterClip(letter.filter(Char::isLetter))) }
                    }
                    Box(
                        Modifier.size(side, side * 1.08f).then(listen)
                            .raised(side * .2f, color, edge, side * .045f)
                            .border(if (missing) 3.dp else 2.dp, edge, shape),
                        contentAlignment = Alignment.Center,
                    ) {
                        val ink = when {
                            speaking -> Ink
                            missing && play.solved -> Color.White
                            missing -> Purple
                            else -> Ink
                        }
                        Words(if (hidden) "?" else letter, font, color = ink, face = Print)
                    }
                }
            }
        }
        if (across) Row(
            horizontalArrangement = Arrangement.spacedBy(side * .27f),
            verticalAlignment = Alignment.CenterVertically,
        ) { example(); line() }
        else Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(side * .14f),
        ) { example(); line() }
    }
}

@Composable
private fun KeyPicture(play: Play, modifier: Modifier) {
    val building = play.item.spelled
    val picture = if (building) play.item.value else play.item.example
    val tricky = play.item.kind == Kind.HEART
    val hearOnly = play.soundOnly || tricky
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val side = minOf(maxWidth, maxHeight)
        Box(
            Modifier.size(side).hear(if (building || play.lang != Language.EN) strings.hearWord else "Hear the sound") {
                val phoneme = soundClip(play.item.value.lowercase())
                when {
                    building -> play.voice.say("word_$picture")
                    play.lang != Language.EN -> play.voice.say(wordClip(picture))
                    hearOnly -> play.voice.say(phoneme)
                    else -> play.voice.say(phoneme, "word_$picture")
                }
            }.background(Trail.READING.wash, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            // There's no picture of "was". Look at the word, then cover it.
            if (tricky && (!play.voice.enabled || play.showAnswer)) {
                Words(play.item.value, with(LocalDensity.current) { (side * .34f).toSp() }, color = Purple, face = Print, fit = true)
            } else if (hearOnly) Icon(Mark.SOUND, side * .48f, Purple)
            else Picture(picture, Modifier.size(side * .73f))
            if (!hearOnly && play.voice.enabled) {
                Box(
                    Modifier.align(Alignment.BottomEnd).size(side * .28f).background(Purple, CircleShape),
                    contentAlignment = Alignment.Center,
                ) { Icon(Mark.SOUND, side * .15f, Color.White) }
            }
        }
    }
}

@Composable
private fun StoryPage(play: Play, modifier: Modifier) {
    val s = LocalStage.current
    val story = play.item.story
    val sentences = remember(story) { listOf(story.first.split(' '), story.second.split(' ')) }
    val longest = sentences.maxOf { it.size }
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val button = if (play.voice.enabled) s.touch + s.unit(12) else 0.dp
        val beside = play.voice.enabled && maxHeight < s.touch + 110.dp && maxWidth >= button + 48.dp * longest
        val width = if (beside) maxWidth - button else maxWidth
        val room = (if (beside) maxHeight else maxHeight - button).coerceAtLeast(0.dp)
        val density = LocalDensity.current
        val measure = rememberTextMeasurer()
        val touchWidth = with(density) { minOf(48.dp, (width.roundToPx() / longest).toDp()) }
        val touchHeight = minOf(48.dp, room / 2)
        // Reserve a real target even for "a" and "A". Measure each sentence
        // including that space so the last word can never lose its ending.
        val preferred = minOf(width / 13, room / 3.45f, s.unit(54))
        val printFace = Print
        val size = remember(sentences, measure, width, preferred, printFace) {
            with(density) {
                val target = touchWidth.roundToPx()
                fun fits(size: Dp): Boolean {
                    val style = TextStyle(fontFamily = printFace, fontWeight = FontWeight.Bold, fontSize = size.toSp())
                    val padding = (size * .124f).roundToPx() * 2
                    return sentences.all { sentence ->
                        sentence.sumOf { maxOf(target, measure.measure(it, style).size.width + padding) } <= width.roundToPx()
                    }
                }
                var candidate = preferred
                while (candidate > 12.dp && !fits(candidate)) candidate -= .5.dp
                candidate
            }
        }
        val font = with(density) { size.toSp() }
        val reading = play.voice.position >= 0
        val label = if (reading) strings.text("Stop", "עצירה", "Стоп") else strings.text("Read along", "נקרא יחד", "Читаем вместе")
        val icon = if (reading) Mark.CLOSE else Mark.SOUND
        val speak = { if (reading) play.voice.stop() else play.readAlong() }
        val text = @Composable {
            Column(Modifier.widthIn(max = width)) {
                sentences.forEachIndexed { row, sentence ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        sentence.forEachIndexed { index, word ->
                            val key = if (row == 0) index else sentences.first().size + index
                            val highlight = key == if (reading) play.voice.position else play.readingWord
                            Box(
                                Modifier.widthIn(min = touchWidth).heightIn(min = touchHeight)
                                    .tap { play.word(key, word) }
                                    .background(if (highlight) Butter else Color.Transparent, RoundedCornerShape(9.dp))
                                    .padding(horizontal = size * .124f, vertical = size * .08f),
                                contentAlignment = Alignment.Center,
                            ) { Words(word, font, face = Print) }
                        }
                    }
                }
            }
        }
        if (beside) Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(s.unit(12)),
        ) {
            text()
            CircleAction(icon, label, onClick = speak)
        } else Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(s.unit(12)),
        ) {
            text()
            if (play.voice.enabled) Action(label, icon = icon, onClick = speak)
        }
    }
}
