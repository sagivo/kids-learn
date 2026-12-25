package dev.littlegrove.ui

import android.graphics.BitmapFactory
import android.graphics.SurfaceTexture
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.view.Surface
import android.view.TextureView
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.delay

@Composable
internal actual fun storyStill(file: String): ImageBitmap {
    val assets = LocalContext.current.assets
    return remember(file) { assets.open(file).use { BitmapFactory.decodeStream(it).asImageBitmap() } }
}

@Composable
internal actual fun Movie(
    file: String, elapsed: Int, duration: Int, playing: Boolean, sound: Boolean, calm: Boolean,
    progress: (Int) -> Unit, failed: () -> Unit, still: @Composable () -> Unit,
) {
    val assets = LocalContext.current.assets
    var texture by remember { mutableStateOf<SurfaceTexture?>(null) }
    var ready by remember(texture, calm) { mutableStateOf<MediaPlayer?>(null) }
    val active = calm || texture != null
    if (active) {
        DisposableEffect(file, texture, calm) {
            val surface = if (calm) null else texture?.let(::Surface)
            val player = MediaPlayer()
            try {
                player.setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
                player.setSurface(surface)
                assets.openFd(file).use {
                    player.setDataSource(it.fileDescriptor, it.startOffset, it.length)
                }
                player.setOnErrorListener { _, _, _ -> failed(); true }
                player.setOnCompletionListener { progress(duration) }
                player.setOnPreparedListener {
                    if (elapsed > 0) it.seekTo(elapsed.toLong(), MediaPlayer.SEEK_CLOSEST)
                    ready = it
                }
                player.prepareAsync()
            } catch (_: Exception) {
                failed()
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
                    progress(player.currentPosition.coerceIn(0, duration))
                }
            } else if (player.isPlaying) player.pause()
        }
    }
    if (!calm) StoryScreen { texture = it }
    if (calm || player == null) still()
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
