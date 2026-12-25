package dev.littlegrove

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.util.Log

internal class AndroidAudio(context: Context) : GuideAudio {
    private val assets = context.assets
    private var playing: MediaPlayer? = null

    override fun stop() {
        playing?.release()
        playing = null
    }

    override fun play(file: String, started: () -> Unit, finished: () -> Unit) {
        val player = MediaPlayer()
        playing = player
        try {
            player.setAudioAttributes(
                AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build(),
            )
            assets.openFd(file).use { player.setDataSource(it.fileDescriptor, it.startOffset, it.length) }
            player.setOnPreparedListener {
                if (playing === it) {
                    started()
                    it.start()
                }
            }
            player.setOnCompletionListener { if (playing === it) finished() }
            player.setOnErrorListener { mp, what, _ ->
                Log.w("Voice", "Playback error $what for $file")
                if (playing === mp) finished()
                true
            }
            player.prepareAsync()
        } catch (e: Exception) {
            Log.w("Voice", "Cannot play $file", e)
            finished()
        }
    }
}
