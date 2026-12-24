package dev.littlegrove.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.littlegrove.GroveModel
import dev.littlegrove.Page
import dev.littlegrove.R
import dev.littlegrove.learn.Child
import dev.littlegrove.learn.Trail

@Composable
fun Home(model: GroveModel) {
    val child = model.current ?: return
    val s = LocalStage.current
    val voice = LocalVoice.current
    val profileWidth = minOf(s.w * .41f, s.w - s.margin * 2 - s.touch * 3 - 40.dp).coerceAtLeast(s.touch)
    LaunchedEffect(child.id, strings) { voice.say("home") }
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
        SoundButton(model) { voice.say("home") }
        if (s.small) CircleAction(Mark.LOCK, strings.adults) { model.go(Page.Gate) }
        else Action(strings.adults, icon = Mark.LOCK) { model.go(Page.Gate) }
    }
    val cardWidth = if (s.wide) minOf(s.w * .345f, s.h * .55f) else minOf(s.w * .79f, s.h * .343f)
    val cards: @Composable () -> Unit = {
        Trail.entries.forEachIndexed { i, trail ->
            Pop(wait = 80 + i * 95) {
                Cover(cardWidth, trail, child) { model.start(trail) }
            }
        }
    }
    Column(
        Modifier.fillMaxSize().padding(top = s.touch + s.top, bottom = s.unit(56)),
        verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Pop {
            Row(
                Modifier.hear(strings.hearBuddy) { voice.say("home") },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BuddyImage(child.buddy, Modifier.size(s.h * if (s.wide) .183f else .10f), talking = voice.speaking)
                Heading(strings.explore, s.font(if (s.wide) 58 else 48))
            }
        }
        Spacer(Modifier.height(s.unit(18)))
        if (s.wide) Row(horizontalArrangement = Arrangement.spacedBy(s.unit(48))) { cards() }
        else Column(verticalArrangement = Arrangement.spacedBy(s.unit(38))) { cards() }
    }
}

@Composable
private fun Cover(width: Dp, trail: Trail, child: Child, start: () -> Unit) {
    val reading = trail == Trail.READING
    val session = child.progress(trail).session
    val short = LocalDensity.current.fontScale > 1.3f || width < 275.dp
    val subtitle = when {
        short && session != null -> strings.step(session.past.size + 1, session.length)
        session != null -> strings.resume(session.past.size + 1, session.length)
        width < 230.dp -> if (reading) strings.letters else strings.numbers
        short -> if (reading) strings.soundsWords else strings.countAdd
        reading -> strings.readingSummary
        else -> strings.mathSummary
    }
    val r = width * .108f
    val border = width * .019f
    Column(
        Modifier.width(width).tap(onClick = start).raised(r, Cream, Color(0xFFE8DCBD), width * .023f)
            .padding(border),
    ) {
        Image(
            painterResource(if (reading) R.drawable.reading else R.drawable.math), null,
            contentScale = ContentScale.FillBounds,
            modifier = Modifier.fillMaxWidth().aspectRatio(540f / 370f)
                .clip(RoundedCornerShape(r - border, r - border, width * .038f, width * .038f)),
        )
        Row(
            Modifier.fillMaxWidth().height(width * .274f).padding(horizontal = width * .054f),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.Center) {
                Words(
                    strings.title(trail, compact = short), (width.value * .105f).sp, Modifier.weight(1.7f, false),
                    color = trail.dark, face = Display, align = TextAlign.Start, fit = true,
                )
                Words(
                    subtitle, (width.value * .047f).coerceAtLeast(12f).sp, Modifier.weight(1f, false),
                    color = Muted, align = TextAlign.Start, fit = true,
                )
            }
            Box(
                Modifier.size(width * .166f).raised(width, trail.accent, trail.dark, width * .011f),
                contentAlignment = Alignment.Center,
            ) { Icon(Mark.PLAY, width * .076f, Color.White) }
        }
    }
}
