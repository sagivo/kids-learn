package dev.littlegrove.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.littlegrove.GroveModel
import dev.littlegrove.UsageAction
import dev.littlegrove.Page
import dev.littlegrove.learn.*
import dev.littlegrove.resources.*
import org.jetbrains.compose.resources.painterResource

@Composable
fun Lesson(model: GroveModel, page: Page.Lesson) {
    val kid = model.current ?: return
    val session = kid.progress(page.trail, page.lang).active(page.focused) ?: return
    val voice = LocalVoice.current
    val lang = strings
    key(kid.id, session.turn.seed, session.turn.item, lang) {
        val play = remember { Play(model, voice, page, session.turn, kid.age, lang) }
        val story = session.turn.offeredStory
        var watching by rememberSaveable { mutableStateOf(false) }
        if (watching && story != null) {
            StoryPlayer(model, story) {
                model.usage.action(UsageAction.STORY_CLOSED)
                watching = false
            }
        } else {
            LessonBoard(model, play, session, kid.buddy) {
                voice.stop()
                model.usage.action(UsageAction.STORY_OPENED)
                watching = true
            }
        }
    }
}

@Composable
private fun LessonBoard(model: GroveModel, play: Play, session: Session, buddy: Buddy, watch: () -> Unit) {
    val s = LocalStage.current
    val lang = play.lang
    LaunchedEffect(Unit) { play.replay() }
    Box(Modifier.fillMaxSize().background(Color(0x32FFFAE6))) {
        val navigation: @Composable RowScope.() -> Unit = {
            CircleAction(Mark.HOME, lang.text("Save and go home", "שמירה וחזרה הביתה", "Сохранить и вернуться домой")) { model.back() }
            Spacer(Modifier.weight(1f))
            StepBar(session, play.page.trail)
            Spacer(Modifier.weight(1f))
            SoundButton(model, play::replay)
        }
        if (!s.sideNavigation) TopRow(content = navigation)
        val margin = if (s.wide && !s.small) s.unit(60) else s.margin
        val body = Modifier.fillMaxSize().padding(
            start = margin,
            end = margin,
            top = if (s.sideNavigation) s.top else s.touch + s.top + s.unit(22),
            bottom = s.unit(when { s.short -> 29; s.wide -> 50; else -> 38 }),
        )
        if (s.wide) {
            val guideWidth = when {
                s.sideNavigation -> (s.w * .32f).coerceIn(192.dp, s.unit(520))
                s.small -> minOf(s.w * .31f, s.unit(500))
                else -> s.unit(322)
            }
            Row(
                body, verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(s.unit(if (s.short) 30 else 45), Alignment.CenterHorizontally),
            ) {
                Column(
                    Modifier.width(guideWidth).fillMaxHeight(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (s.sideNavigation) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, content = navigation)
                        Spacer(Modifier.height(s.unit(22)))
                    }
                    SpeechBubble(play)
                    GuideOnStump(buddy, play, Modifier.weight(1f, false))
                    Controls(play, session.last, watch)
                }
                val board = Modifier.weight(1f, false).fillMaxHeight()
                Board(play, if (s.sideNavigation) board else board.widthIn(max = s.unit(if (s.short) 865 else 770)))
            }
        } else {
            Column(
                body,
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(s.unit(22)),
            ) {
                Row(
                    Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(s.unit(18)),
                ) {
                    BuddyImage(
                        buddy, Modifier.size(minOf(s.w * .24f, s.h * .142f)).hear(lang.hearDirections, play::replay),
                        happy = play.solved, talking = play.voice.speaking,
                    )
                    SpeechBubble(play)
                }
                Board(play, Modifier.weight(1f).fillMaxWidth())
                Controls(play, session.last, watch)
            }
        }
    }
}

@Composable
private fun StepBar(session: Session, trail: Trail) {
    val s = LocalStage.current
    val calm = LocalCalm.current
    val compact = s.sideNavigation && s.w < 740.dp
    val dot = if (compact) 10.dp else s.unit(22).coerceAtLeast(14.dp)
    val progress = strings.progress(session.past.size + 1, session.length)
    val description = strings.text("Activity $progress", "פעילות $progress", "Задание $progress")
    Row(
        Modifier.height(s.touch).semantics(mergeDescendants = true) {
            stateDescription = description
        }.raised(s.touch, depth = s.unit(4)).padding(horizontal = if (compact) 8.dp else s.unit(24)),
        horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else s.unit(11)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (!s.small) {
            Words(strings.title(trail), s.font(24), Modifier.widthIn(max = s.w * .32f), color = trail.dark, face = Display, fit = true)
            Spacer(Modifier.width(s.unit(4)))
        }
        repeat(session.length) { index ->
            val done = index < session.past.size || index == session.past.size && session.turn.solved
            val current = index == session.past.size && !done
            val color by animateColorAsState(
                when { done -> Teal; current -> trail.accent; else -> Color(0xFFD9E4D9) },
                tween(if (calm) 0 else 240), label = "lesson position",
            )
            Box(
                Modifier.size(dot).background(color, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                if (done) Icon(Mark.CHECK, s.unit(16), Color.White)
                if (current) Box(Modifier.size(s.unit(9)).background(Cream, CircleShape))
            }
        }
    }
}

@Composable
private fun SpeechBubble(play: Play) {
    val s = LocalStage.current
    val cue = play.cue
    val retry = play.wrong != null && !play.solved && !play.copying
    // Leave space for the buddy, help and the work itself, even at 200% text.
    val limit = when {
        s.short -> (s.h - s.top - s.touch * 2 - s.unit(51)) * .62f
        s.wide -> s.h * .37f
        else -> s.h * .215f
    }
    Box(Modifier.fillMaxWidth().heightIn(max = limit.coerceAtLeast(84.dp)).hear(strings.hearDirections, play::replay)) {
        Column(
            Modifier.fillMaxWidth().raised(s.unit(33), depth = s.unit(4))
                .padding(horizontal = s.unit(17), vertical = s.unit(20)),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(s.unit(6)),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(s.unit(10), Alignment.CenterHorizontally),
            ) {
                if (play.voice.enabled) Icon(Mark.SOUND, s.unit(28).coerceAtLeast(18.dp), Teal)
                Words(
                    cue.title, s.font(if (!s.wide || cue.title.length <= 11) 36 else 30),
                    Modifier.weight(1f, false), if (play.solved) DarkTeal else Ink,
                    if (play.solved && play.item.topic.trail == Trail.READING) Print else Display,
                    lines = if (s.small) 1 else 2, fit = true,
                )
            }
            Words(
                if (retry) play.correction?.instruction ?: "${strings.tryAgain}. ${cue.instruction}" else cue.instruction,
                s.font(if (s.wide) 22 else 25), color = Muted, lines = 3, fit = true,
            )
        }
        if (s.wide) {
            Canvas(Modifier.align(Alignment.BottomCenter).size(s.unit(34), s.unit(23)).offset(y = s.unit(19))) {
                drawPath(Path().apply { lineTo(size.width, 0f); lineTo(size.width * .43f, size.height); close() }, Cream)
            }
        }
    }
}

@Composable
private fun GuideOnStump(buddy: Buddy, play: Play, modifier: Modifier) {
    val s = LocalStage.current
    BoxWithConstraints(
        modifier.fillMaxWidth().padding(vertical = s.unit(17)).hear(strings.hearDirections, play::replay),
        contentAlignment = Alignment.Center,
    ) {
        val side = minOf(maxWidth * .91f, maxHeight / 1.18f)
        Box(Modifier.size(side, side * 1.18f)) {
            Image(painterResource(Res.drawable.stump), null, Modifier.align(Alignment.BottomCenter).width(side))
            BuddyImage(buddy, Modifier.size(side), happy = play.solved, talking = play.voice.speaking)
        }
    }
}

@Composable
private fun Controls(play: Play, last: Boolean, watch: () -> Unit) {
    val s = LocalStage.current
    val later = play.offerLater
    Row(
        horizontalArrangement = Arrangement.spacedBy(s.unit(12), Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (play.turn.offeredStory != null) StoryButton(compact = s.wide && (later || s.small), watch = watch)
        if (play.turn.modeling) {
            Action(strings.text("Try it", "ננסה", "Попробовать"), Modifier.weight(1f, false), icon = Mark.ARROW, primary = true, iconEnd = true, onClick = play::tryIt)
        } else if (play.solved) {
            Pop(Modifier.weight(1f, false)) {
                Action(
                    if (last) strings.text("Finish", "סיום", "Закончить") else strings.next, Modifier.widthIn(min = s.unit(195)),
                    icon = if (last) Mark.CHECK else Mark.ARROW, primary = true, iconEnd = true, onClick = play::next,
                )
            }
        } else {
            val show = strings.text("Show me", "הדגמה", "Покажи")
            if (later) Action(strings.text("Try later", "אחר כך", "Позже"), Modifier.weight(1f, false), icon = Mark.CLOCK, onClick = play::later)
            if (later && s.wide) CircleAction(Mark.LIGHT, show, onClick = play::help)
            else Action(show, Modifier.weight(1f, false), icon = Mark.LIGHT, onClick = play::help)
        }
    }
}

@Composable
private fun Board(play: Play, modifier: Modifier) {
    val s = LocalStage.current
    Pop(modifier) {
        Box(
            Modifier.fillMaxSize().raised(s.unit(44), Cream, Color(0xFFE3D7B6), s.unit(8)),
            contentAlignment = Alignment.Center,
        ) {
            val example = play.turn.wordExample
            if (example != null) WordDemonstration(play, example)
            else if (play.turn.modeling && play.item.kind == Kind.HEART) MeetWord(play)
            else if (play.turn.modeling) MeetSymbol(play)
            else when (play.item.kind) {
                Kind.TRACE, Kind.COPY -> WritingBoard(play)
                Kind.SOUND, Kind.MATCH, Kind.HEAR, Kind.BLEND, Kind.GAP, Kind.BUILD, Kind.SWAP, Kind.HEART, Kind.STORY -> ReadingBoard(play)
                else -> MathBoard(play)
            }
        }
    }
}

/** Point out which letters to remember. The others keep their usual sounds. */
@Composable
private fun MeetWord(play: Play) {
    val s = LocalStage.current
    val word = play.item.value
    val tricky = trickyWords.getValue(word)
    BoxWithConstraints(
        Modifier.fillMaxSize().padding(s.unit(32)).hear(strings.text("Hear the example", "שמיעת הדוגמה", "Послушать пример"), play::replay),
        contentAlignment = Alignment.Center,
    ) {
        val side = minOf(maxWidth / (word.length * .8f + .4f), maxHeight * .5f, s.unit(220))
        Row(horizontalArrangement = Arrangement.spacedBy(side * .04f)) {
            word.forEachIndexed { index, letter ->
                val mark = index in tricky
                val speaking = play.voice.position == index
                Column(
                    Modifier.background(if (speaking) Butter else Color.Transparent, RoundedCornerShape(side * .14f))
                        .padding(horizontal = side * .05f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Words("$letter", with(LocalDensity.current) { (side * .8f).toSp() }, face = Print, color = if (mark) Orange else Trail.READING.dark)
                    Box(Modifier.size(side * .42f, side * .055f).background(if (mark) Orange else Color.Transparent, CircleShape))
                }
            }
        }
    }
}

@Composable
private fun MeetSymbol(play: Play) {
    val s = LocalStage.current
    val item = play.item
    val number = item.kind == Kind.NUMBER
    val print = if (number) item.value else item.forms
    val subject = item.topic.trail
    BoxWithConstraints(
        Modifier.fillMaxSize().padding(s.unit(32)).hear(strings.text("Hear the example", "שמיעת הדוגמה", "Послушать пример"), play::replay),
        contentAlignment = Alignment.Center,
    ) {
        val width = maxWidth
        val font = minOf(maxHeight * .32f, width * if (item.value == "Q") .31f else .39f, s.unit(208))
        val space = maxHeight - font * 1.54f
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (number) {
                val cols = item.a.coerceIn(1, 5)
                val side = minOf(width / cols, space / rows(item.a, cols), s.unit(176))
                ObjectGroup(play, item.a, side, cols, numbers = false)
            } else {
                val side = minOf(space, width * .77f, s.unit(278))
                Box(Modifier.size(side).background(subject.wash, CircleShape), contentAlignment = Alignment.Center) {
                    Picture(item.example, Modifier.size(side * .75f))
                }
            }
            Words(print, with(LocalDensity.current) { font.toSp() }, face = Print, color = subject.dark)
        }
    }
}

@Composable
fun Rest(model: GroveModel, item: Exercise) {
    val kid = model.current ?: return
    val s = LocalStage.current
    val voice = LocalVoice.current
    val number = item.topic.trail == Trail.MATH
    val (activity, line) = when (item.topic) {
        Topic.LETTERS, Topic.SOUNDS, Topic.CASES -> "rest_letters" to strings.text("Can you write ${if (item.value in digraphs) item.value.lowercase() else item.value} in the air?", "אפשר לכתוב ${item.value} באוויר?", "Попробуй написать ${item.value} в воздухе!")
        Topic.TRICKY -> "rest_spell" to "Can you write “${item.value}” in the air?"
        Topic.LISTENING, Topic.WORDS, Topic.SEGMENTING, Topic.SPELLING, Topic.CHANGING, Topic.STORIES -> "rest_words" to strings.restWords
        Topic.NUMERALS, Topic.COUNTING, Topic.ORDER -> "rest_numbers" to strings.text("Can you show ${item.value} with your fingers?", "אפשר להראות ${item.value} באצבעות?", "Покажи ${item.value} на пальцах!")
        else -> "rest_math" to strings.restMath
    }
    val picture = when (item.kind) {
        Kind.HEAR, Kind.BLEND, Kind.BUILD, Kind.GAP, Kind.SWAP -> item.word
        Kind.STORY -> item.story.answer
        else -> null
    }
    val speak = { voice.say(activity) }
    LaunchedEffect(Unit) { speak() }
    TopRow {
        Spacer(Modifier.weight(1f))
        SoundButton(model, speak)
    }
    val horizontal = if (s.short) s.touch + s.margin else s.margin
    val header = @Composable {
        Words(strings.breakTime, s.font(48), face = Display, fit = true)
        Row(
            Modifier.hear(strings.text("Hear the activity", "שמיעת הפעילות", "Послушать задание"), speak),
            horizontalArrangement = Arrangement.spacedBy(s.unit(32)),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BuddyImage(kid.buddy, Modifier.size(s.unit(216)), happy = true, talking = voice.speaking)
            if (picture != null) Picture(picture, Modifier.size(s.unit(143)))
            else Words(
                if (activity == "rest_math") strings.formula("2 + 1") else item.value,
                s.font(if (activity == "rest_math") 69 else 121),
                color = if (number) Trail.MATH.dark else Purple, face = Print, fit = true,
            )
        }
    }
    val suggestion: @Composable ColumnScope.() -> Unit = {
        Words(line, s.font(29), Modifier.weight(1f, false), align = TextAlign.Center, lines = 5, fit = true)
        Action(strings.text("All done", "סיימנו", "Готово"), icon = Mark.HOME, primary = true) { model.go(Page.Home) }
    }
    Box(Modifier.fillMaxSize().padding(horizontal = horizontal, vertical = s.margin), contentAlignment = Alignment.Center) {
        Pop {
            val card = Modifier.width(if (s.short) 660.dp else s.unit(660).coerceAtLeast(310.dp))
                .raised(s.unit(44)).padding(s.unit(38))
            val spacing = Arrangement.spacedBy(s.unit(20))
            if (s.short) Row(card, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = spacing) {
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = spacing) {
                    header()
                }
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = spacing) {
                    suggestion()
                }
            } else Column(card, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = spacing) {
                header()
                suggestion()
            }
        }
    }
}
