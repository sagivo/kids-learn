package dev.littlegrove.ui

import android.graphics.BitmapFactory
import android.graphics.SurfaceTexture
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.view.Surface
import android.view.TextureView
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import dev.littlegrove.GroveModel
import dev.littlegrove.R
import dev.littlegrove.learn.BuddyStory
import dev.littlegrove.learn.BuddyStory.Companion.SCENE_MS
import kotlinx.coroutines.delay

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
        if (!compact) Image(painterResource(R.drawable.buddies_logo), null, Modifier.size(s.touch * .84f))
    }
}

/** Staying inside the current turn preserves the board, including unsaved ink. */
@Composable
internal fun StoryPlayer(model: GroveModel, story: BuddyStory, close: () -> Unit) {
    BackHandler(onBack = close)
    val s = LocalStage.current
    val lang = strings
    val calm = LocalCalm.current
    val assets = LocalContext.current.assets
    val lifecycle by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    var paused by rememberSaveable { mutableStateOf(false) }
    var elapsed by rememberSaveable { mutableIntStateOf(0) }
    val duration = story.scenes.size * SCENE_MS
    val done = elapsed >= duration
    val playing = !paused && !done && lifecycle == Lifecycle.State.RESUMED
    val scene = (elapsed / SCENE_MS).coerceAtMost(story.scenes.lastIndex)
    var texture by remember { mutableStateOf<SurfaceTexture?>(null) }
    var ready by remember(texture, calm) { mutableStateOf<MediaPlayer?>(null) }
    var failed by remember { mutableStateOf(false) }
    val sound = model.family.sound

    // In reduced motion the same soundtrack drives still illustrations, without
    // attaching a video surface. Release both resources on exit or surface loss.
    val active = !failed && !done && (calm || texture != null)
    if (active) {
        DisposableEffect(texture, calm) {
            val surface = if (calm) null else texture?.let(::Surface)
            val player = MediaPlayer()
            try {
                player.setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
                player.setSurface(surface)
                assets.openFd(story.movie(lang)).use {
                    player.setDataSource(it.fileDescriptor, it.startOffset, it.length)
                }
                player.setOnErrorListener { _, _, _ -> failed = true; true }
                player.setOnCompletionListener { elapsed = duration }
                player.setOnPreparedListener {
                    if (elapsed > 0) it.seekTo(elapsed.toLong(), MediaPlayer.SEEK_CLOSEST)
                    ready = it
                }
                player.prepareAsync()
            } catch (_: Exception) {
                failed = true
            }
            onDispose {
                ready = null
                player.release()
                surface?.release()
            }
        }
    }
    val player = ready
    if (active && player != null) {
        LaunchedEffect(player, sound) {
            val volume = if (sound) 1f else 0f
            player.setVolume(volume, volume)
        }
        LaunchedEffect(player, playing) {
            if (playing) {
                player.start()
                while (true) {
                    delay(100)
                    if (elapsed >= duration || failed) break
                    elapsed = player.currentPosition.coerceIn(0, duration)
                }
            } else if (player.isPlaying) player.pause()
        }
    } else if (failed && playing) {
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
            if (!calm && !failed && !done) StoryScreen { texture = it }
            if (calm || failed || done || player == null) {
                val still = remember(story, lang, scene) {
                    assets.open(story.still(lang, scene)).use { BitmapFactory.decodeStream(it).asImageBitmap() }
                }
                Image(still, null, Modifier.fillMaxSize())
            }
        }
        Box(Modifier.height(s.unit(100).coerceAtLeast(58.dp)).widthIn(max = s.unit(920))
            .raised(s.unit(26)).padding(horizontal = s.unit(25)), contentAlignment = Alignment.Center) {
            Words(story.scenes[scene].caption(lang), s.font(32), lines = 2, fit = true)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(s.unit(16)), verticalAlignment = Alignment.CenterVertically) {
            SoundButton(model)
            when {
                done -> CircleAction(Mark.RETRY, lang.text("Watch again", "צפייה חוזרת", "Ещё раз")) {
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
private fun StoryScreen(onTexture: (SurfaceTexture?) -> Unit) {
    AndroidView(modifier = Modifier.fillMaxSize(), factory = { context ->
        TextureView(context).apply {
            surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) = onTexture(surface)
                override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
                    onTexture(null)
                    return true
                }
                override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) = Unit
                override fun onSurfaceTextureUpdated(surface: SurfaceTexture) = Unit
            }
        }
    })
}
