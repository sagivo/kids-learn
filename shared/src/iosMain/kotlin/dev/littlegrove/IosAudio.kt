@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package dev.littlegrove

import platform.AVFAudio.*
import platform.Foundation.NSError
import platform.darwin.NSObject

// AVAudioPlayer's delegate is weak. The voice retains this adapter for its lifetime.
internal class IosAudio : GuideAudio {
    private var current: AVAudioPlayer? = null
    private var completion: (() -> Unit)? = null

    override fun play(file: String, started: () -> Unit, finished: () -> Unit) {
        val url = mediaUrl(file.substringBeforeLast('.') + ".wav")
        val player = AVAudioPlayer(contentsOfURL = url, error = null)
        current = player
        completion = finished
        player.delegate = listener
        if (player.play()) started() else finished()
    }

    override fun stop() {
        current?.delegate = null
        current?.stop()
        current = null
        completion = null
    }

    private val listener = object : NSObject(), AVAudioPlayerDelegateProtocol {
        override fun audioPlayerDidFinishPlaying(player: AVAudioPlayer, successfully: Boolean) {
            if (player == current) completion?.invoke()
        }

        override fun audioPlayerDecodeErrorDidOccur(player: AVAudioPlayer, error: NSError?) {
            if (player == current) completion?.invoke()
        }
    }
}
