@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package dev.littlegrove.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.viewinterop.UIKitView
import dev.littlegrove.mediaUrl
import kotlinx.cinterop.readBytes
import kotlinx.cinterop.readValue
import kotlinx.coroutines.delay
import org.jetbrains.skia.Image
import platform.AVFoundation.*
import platform.CoreGraphics.CGRectZero
import platform.CoreMedia.*
import platform.Foundation.NSData
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSOperationQueue
import platform.Foundation.dataWithContentsOfURL
import platform.UIKit.UIView

@Composable
internal actual fun storyStill(file: String): ImageBitmap = remember(file) {
    val data = checkNotNull(NSData.dataWithContentsOfURL(mediaUrl(file)))
    Image.makeFromEncoded(data.bytes!!.readBytes(data.length.toInt())).toComposeImageBitmap()
}

private class MovieView(player: AVPlayer) : UIView(frame = CGRectZero.readValue()) {
    private val video = AVPlayerLayer.playerLayerWithPlayer(player)
    init { layer.addSublayer(video) }
    override fun layoutSubviews() {
        super.layoutSubviews()
        video.frame = bounds
    }
}

@Composable
internal actual fun Movie(
    file: String, elapsed: Int, duration: Int, playing: Boolean, sound: Boolean, calm: Boolean,
    progress: (Int) -> Unit, failed: () -> Unit, still: @Composable () -> Unit,
) {
    val player = remember(file) { AVPlayer(uRL = mediaUrl(file)) }
    var ready by remember(player) { mutableStateOf(false) }
    DisposableEffect(player) {
        if (elapsed > 0) player.seekToTime(CMTimeMake(elapsed.toLong(), 1000))
        val center = NSNotificationCenter.defaultCenter
        val done = center.addObserverForName(AVPlayerItemDidPlayToEndTimeNotification, player.currentItem, NSOperationQueue.mainQueue) {
            progress(duration)
        }
        val error = center.addObserverForName(AVPlayerItemFailedToPlayToEndTimeNotification, player.currentItem, NSOperationQueue.mainQueue) {
            failed()
        }
        onDispose {
            player.pause()
            center.removeObserver(done)
            center.removeObserver(error)
            player.replaceCurrentItemWithPlayerItem(null)
        }
    }
    SideEffect { player.muted = !sound }
    LaunchedEffect(player, playing) { if (playing) player.play() else player.pause() }
    LaunchedEffect(player) {
        while (true) {
            delay(100)
            when (player.currentItem?.status) {
                AVPlayerItemStatusFailed -> { failed(); break }
                AVPlayerItemStatusReadyToPlay -> {
                    ready = true
                    val seconds = CMTimeGetSeconds(player.currentTime())
                    if (seconds.isFinite()) progress((seconds * 1000).toInt().coerceIn(0, duration))
                }
            }
        }
    }
    if (!calm && ready) UIKitView(factory = { MovieView(player) }, modifier = Modifier.fillMaxSize())
    else still()
}
