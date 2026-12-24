package dev.littlegrove

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import dev.littlegrove.learn.Language
import dev.littlegrove.learn.recordings

/** One interruptible stream for the child's guide. An @ prefix means an isolated sound. */
class Voice(context: Context) {
    private data class Clip(val file: String, val position: Int, val readingPart: Boolean)

    private val assets = context.assets
    private var language = Language.EN
    private val queue = ArrayDeque<Clip>()
    private var playing: MediaPlayer? = null
    private var playingPart = false
    private var soundOn by mutableStateOf(true)
    var speaking by mutableStateOf(false)
        private set
    // The index follows actual playback, including repeated words. There is
    // no timer that could get ahead of a slow device or an interrupted lesson.
    var position by mutableIntStateOf(-1)
        private set
    var enabled: Boolean
        get() = soundOn
        set(value) {
            soundOn = value
            if (!value) stop()
        }
    var foreground = true
        set(value) {
            field = value
            if (!value) stop()
        }

    fun use(next: Language) {
        if (next == language) return
        stop()
        language = next
    }

    private fun enqueue(key: String, position: Int = -1, readingPart: Boolean = false) {
        language.recordings(key).forEach { queue.add(Clip(it, position, readingPart)) }
    }

    fun say(vararg clips: String) = say(clips.toList())
    fun say(clips: List<String>) {
        stop()
        append(*clips.toTypedArray())
    }

    fun follow(parts: List<String>, then: List<String> = emptyList(), before: List<String> = emptyList()) {
        stop()
        if (!enabled || !foreground) return
        before.forEach { enqueue(it) }
        parts.forEachIndexed { index, key -> enqueue(key, index) }
        append(*then.toTypedArray())
    }

    /** Rapid successive taps should still sound out the entire word in order. */
    fun readingPart(key: String, follows: Boolean) {
        if (!enabled || !foreground) return
        if (!follows || !playingPart || queue.any { !it.readingPart }) stop()
        enqueue(key, readingPart = true)
        if (playing == null) next()
    }

    fun append(vararg clips: String) {
        if (!enabled || !foreground) return
        clips.forEach { enqueue(it) }
        if (playing == null) next()
    }

    fun stop() {
        queue.clear()
        playing?.release()
        playing = null
        playingPart = false
        position = -1
        speaking = false
    }

    private fun next() {
        playing?.release()
        playing = null
        val clip = queue.removeFirstOrNull()
        if (clip == null) {
            playingPart = false
            position = -1
            speaking = false
            return
        }
        val file = clip.file
        playingPart = clip.readingPart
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
                    position = clip.position
                    speaking = true
                    it.start()
                }
            }
            player.setOnCompletionListener { if (playing === it) next() }
            player.setOnErrorListener { mp, what, _ ->
                Log.w("Voice", "Playback error $what for $file")
                if (playing === mp) next()
                true
            }
            player.prepareAsync()
        } catch (e: Exception) {
            Log.w("Voice", "Cannot play $file", e)
            next()
        }
    }
}
