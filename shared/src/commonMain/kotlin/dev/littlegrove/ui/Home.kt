package dev.littlegrove.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.littlegrove.GroveModel
import dev.littlegrove.Page
import dev.littlegrove.games.gamesTitle
import dev.littlegrove.learn.Child
import dev.littlegrove.learn.Language
import dev.littlegrove.learn.Trail
import dev.littlegrove.learn.mathStage
import dev.littlegrove.resources.*
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

@Composable
fun Home(model: GroveModel) {
    val child = model.current ?: return
    val lang = strings
    val s = LocalStage.current
    val voice = LocalVoice.current
    val profileWidth = minOf(s.w * .41f, s.w - s.margin * 2 - s.touch * 3 - 40.dp).coerceAtLeast(s.touch)
    val gamesOn = child.games.values.any { it.enabled }
    val cue = if (gamesOn) "game_home" else "home"
    LaunchedEffect(child.id, strings, cue) { voice.say(cue) }
    TopRow {
        Row(
            Modifier.height(s.touch).widthIn(max = profileWidth).tap(strings.switchProfile) { model.go(Page.Profiles) }
                .raised(s.touch, depth = s.unit(5)).padding(start = s.unit(5), end = s.unit(15)),
            horizontalArrangement = Arrangement.spacedBy(s.unit(10)), verticalAlignment = Alignment.CenterVertically,
        ) {
            Portrait(child.buddy, s.touch * .84f)
            Words(child.name, s.font(25), Modifier.weight(1f, false), face = Display, fit = true)
            Icon(Mark.DOWN, s.touch * .34f)
        }
        Spacer(Modifier.weight(1f))
        LanguageButton()
        SoundButton(model) { voice.say(cue) }
        if (s.small) CircleAction(Mark.LOCK, strings.adults) { model.go(Page.Gate()) }
        else Action(strings.adults, icon = Mark.LOCK) { model.go(Page.Gate()) }
    }
    val cardWidth = if (s.wide) minOf(s.w * .293f, s.h * .55f) else minOf(s.w * .79f, s.h * .298f)
    val cards: @Composable () -> Unit = {
        Trail.entries.forEachIndexed { i, trail ->
            Pop(wait = 80 + i * 95) {
                Cover(cardWidth, trail, child) { model.start(trail, lang) }
            }
        }
        Pop(wait = 270) {
            val label = if (gamesOn) strings.text("Puzzles & more", "פאזלים ועוד", "Пазлы и другое")
                else strings.text("Ask a grown-up", "בקשו ממבוגר", "Спроси взрослых")
            CoverCard(
                cardWidth, Res.drawable.games, strings.gamesTitle, label, Teal, DarkTeal,
                if (gamesOn) Mark.PLAY else Mark.LOCK, compact = !s.wide,
            ) { model.go(if (gamesOn) Page.Games else Page.Gate(games = true)) }
        }
    }
    Column(
        Modifier.fillMaxSize().padding(top = s.touch + s.top, bottom = s.unit(if (s.wide) 50 else 30)),
        verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Pop {
            Row(
                Modifier.hear(strings.hearBuddy) { voice.say(cue) },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BuddyImage(child.buddy, Modifier.size(s.h * if (s.wide) .183f else .10f), talking = voice.speaking)
                Heading(strings.explore, s.font(if (s.wide) 58 else 48))
            }
        }
        Spacer(Modifier.height(s.unit(18)))
        if (s.wide) Row(horizontalArrangement = Arrangement.spacedBy(s.unit(34))) { cards() }
        else Column(verticalArrangement = Arrangement.spacedBy(s.unit(25))) { cards() }
    }
}

@Composable
private fun Cover(width: Dp, trail: Trail, child: Child, start: () -> Unit) {
    val reading = trail == Trail.READING
    val session = child.progress(trail, strings).session
    val cover = when {
        !reading -> Res.drawable.math
        strings == Language.HE -> Res.drawable.reading_he
        strings == Language.RU -> Res.drawable.reading_ru
        else -> Res.drawable.reading
    }
    val short = LocalDensity.current.fontScale > 1.3f || width < 275.dp
    val subtitle = when {
        short && session != null -> strings.step(session.past.size + 1, session.length)
        session != null -> strings.resume(session.past.size + 1, session.length)
        !reading && child.math.steps > 0 -> child.math.mathStage().title(strings)
        width < 230.dp -> if (reading) strings.letters else strings.numbers
        short -> if (reading) strings.soundsWords else strings.countAdd
        reading -> strings.readingSummary
        else -> strings.mathSummary
    }
    CoverCard(
        width, cover, strings.title(trail),
        subtitle, trail.accent, trail.dark, Mark.PLAY, start = start,
    )
}

@Composable
private fun CoverCard(
    width: Dp, image: DrawableResource, title: String, subtitle: String, accent: Color, dark: Color,
    mark: Mark, compact: Boolean = false, start: () -> Unit,
) {
    val r = width * .108f
    val border = width * .019f
    Column(
        Modifier.width(width).tap(onClick = start).raised(r, Cream, Color(0xFFE8DCBD), width * .023f)
            .padding(border),
    ) {
        if (!compact) Image(
            painterResource(image), null,
            contentScale = ContentScale.FillBounds,
            modifier = Modifier.fillMaxWidth().aspectRatio(540f / 370f)
                .clip(RoundedCornerShape(r - border, r - border, width * .038f, width * .038f)),
        )
        Row(
            Modifier.fillMaxWidth().height(width * if (compact) .32f else .274f)
                .padding(start = width * if (compact) .01f else .054f, end = width * .054f),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (compact) Image(
                painterResource(image), null, Modifier.padding(end = border * 2).size(width * .30f)
                    .clip(RoundedCornerShape(r - border)), contentScale = ContentScale.Crop,
            )
            Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.Center) {
                Words(
                    title, (width.value * .105f).sp, Modifier.weight(1.7f, false),
                    color = dark, face = Display, align = TextAlign.Start, fit = true,
                )
                if (!compact || width >= 270.dp) {
                    Words(
                        subtitle, (width.value * .047f).coerceAtLeast(12f).sp, Modifier.weight(1f, false),
                        color = Muted, align = TextAlign.Start, fit = true,
                    )
                }
            }
            Box(
                Modifier.size(width * .166f).raised(width, accent, dark, width * .011f),
                contentAlignment = Alignment.Center,
            ) { Icon(mark, width * .083f, Color.White) }
        }
    }
}
