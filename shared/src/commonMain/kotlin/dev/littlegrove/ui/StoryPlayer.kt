@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)

package dev.littlegrove.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.backhandler.BackHandler
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import dev.littlegrove.GroveModel
import dev.littlegrove.UsageAction
import dev.littlegrove.learn.BuddyStory
import dev.littlegrove.learn.BuddyStory.Companion.SCENE_MS
import dev.littlegrove.resources.*
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.painterResource

@Composable
internal fun StoryButton(compact: Boolean, watch: () -> Unit) {
    val s = LocalStage.current
    val label = strings.text("Watch a Pip and Maple story", "סיפור עם פיפ ומייפל", "История с Пипом и Мейпл")
    Row(
        Modifier.height(s.touch).widthIn(min = s.touch).tap(label, onClick = watch).raised(s.touch, Butter, Orange, s.unit(5))
            .padding(horizontal = s.touch * .23f),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Mark.PLAY, s.touch * .54f)
        if (!compact) Image(painterResource(Res.drawable.buddies_logo), null, Modifier.size(s.touch * .84f))
    }
}

/** Staying inside the current turn preserves the board, including unsaved ink. */
@Composable
internal fun StoryPlayer(model: GroveModel, story: BuddyStory, close: () -> Unit) {
    BackHandler(onBack = close)
    val s = LocalStage.current
    val lang = strings
    val calm = LocalCalm.current
    val lifecycle by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    var paused by rememberSaveable { mutableStateOf(false) }
    var elapsed by rememberSaveable { mutableIntStateOf(0) }
    val duration = story.scenes.size * SCENE_MS
    val done = elapsed >= duration
    var reported by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(done) {
        if (done && !reported) {
            reported = true
            model.usage.action(UsageAction.STORY_FINISHED)
        }
    }
    val playing = !paused && !done && lifecycle == Lifecycle.State.RESUMED
    val scene = (elapsed / SCENE_MS).coerceAtMost(story.scenes.lastIndex)
    var failed by remember { mutableStateOf(false) }
    if (failed && playing) {
        // A device without a working decoder still gets the captioned story.
        LaunchedEffect(Unit) {
            while (elapsed < duration) {
                delay(100)
                elapsed += 100
            }
        }
    }

    Column(
        Modifier.fillMaxSize().background(Ink.copy(alpha = .74f)).padding(horizontal = s.margin, vertical = s.top),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(s.unit(16), Alignment.CenterVertically),
    ) {
        Box(Modifier.weight(1f, false).aspectRatio(16f / 9).clip(RoundedCornerShape(s.unit(32)))) {
            // Keep the soundtrack in reduced motion, but show stills instead of a video surface.
            val still: @Composable () -> Unit = {
                Image(storyStill(story.still(lang, scene)), null, Modifier.fillMaxSize())
            }
            if (done || failed) still() else Movie(
                story.movie(lang), elapsed, duration, playing, model.family.sound, calm,
                progress = { elapsed = it }, failed = { failed = true }, still = still,
            )
        }
        Box(Modifier.height(s.unit(100).coerceAtLeast(58.dp)).widthIn(max = s.unit(920))
            .raised(s.unit(26)).padding(horizontal = s.unit(25)), contentAlignment = Alignment.Center) {
            Words(story.scenes[scene].caption(lang), s.font(32), lines = 2, fit = true)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(s.unit(16)), verticalAlignment = Alignment.CenterVertically) {
            SoundButton(model)
            when {
                done -> CircleAction(Mark.RETRY, lang.text("Watch again", "צפייה חוזרת", "Ещё раз")) {
                    model.usage.action(UsageAction.STORY_REPLAYED)
                    reported = false
                    elapsed = 0
                    paused = false
                }
                paused -> CircleAction(Mark.PLAY, lang.text("Play", "המשך", "Продолжить")) { paused = false }
                else -> CircleAction(Mark.PAUSE, lang.text("Pause", "השהיה", "Пауза")) { paused = true }
            }
            Action(lang.text("Back to lesson", "חזרה לשיעור", "К заданию"), Modifier.weight(1f, false),
                icon = Mark.ARROW, primary = true, iconEnd = true, onClick = close)
        }
    }
}

@Composable
internal expect fun storyStill(file: String): ImageBitmap

/** Show the current illustration until the decoder is ready, or throughout in calm mode. */
@Composable
internal expect fun Movie(
    file: String, elapsed: Int, duration: Int, playing: Boolean, sound: Boolean, calm: Boolean,
    progress: (Int) -> Unit, failed: () -> Unit, still: @Composable () -> Unit,
)
