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
import dev.littlegrove.learn.letterNameAfter
import dev.littlegrove.learn.narration

/** One interruptible stream for the child's guide. An @ prefix means an isolated sound. */
class Voice(context: Context) {
    private data class Clip(val key: String, val position: Int = -1)

    private val app = context.applicationContext
    private val assets = context.assets
    private var language = Language.EN
    private var guide: OfflineGuide? = null
    private var narrating = false
    private val queue = ArrayDeque<Clip>()
    private var playing: MediaPlayer? = null
    private var playingPhoneme = false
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
        close()
        language = next
    }

    fun close() {
        stop()
        guide?.close()
        guide = null
    }

    fun say(vararg clips: String) = say(clips.toList())
    fun say(clips: List<String>) {
        stop()
        append(*clips.toTypedArray())
    }

    fun follow(parts: List<String>, then: List<String> = emptyList(), before: List<String> = emptyList()) {
        stop()
        if (!enabled || !foreground) return
        before.forEach { queue.add(Clip(it)) }
        parts.forEachIndexed { index, key -> queue.add(Clip(key, index)) }
        append(*then.toTypedArray())
    }

    /** Rapid successive taps should still sound out the entire word in order. */
    fun phoneme(letter: Char, follows: Boolean) {
        if (!follows || !playingPhoneme || queue.any { !it.key.startsWith('@') }) stop()
        append("@$letter")
    }

    fun append(vararg clips: String) {
        if (!enabled || !foreground) return
        clips.forEach { queue.add(Clip(it)) }
        if (playing == null && !narrating) next()
    }

    fun stop() {
        queue.clear()
        guide?.stop()
        narrating = false
        playing?.release()
        playing = null
        playingPhoneme = false
        position = -1
        speaking = false
    }

    private fun next() {
        playing?.release()
        playing = null
        val clip = queue.removeFirstOrNull()
        if (clip == null) {
            playingPhoneme = false
            position = -1
            speaking = false
            return
        }
        val text = language.narration(clip.key)
        if (text == null) {
            recording(clip)
            return
        }
        playingPhoneme = false
        narrating = true
        val speaker = guide ?: OfflineGuide(app, language).also { guide = it }
        speaker.speak(text, onStart = {
            position = clip.position
            speaking = true
        }) { success ->
            narrating = false
            if (success) {
                letterNameAfter(clip.key)?.let { queue.addFirst(Clip(it)) }
                next()
            } else recording(clip)
        }
    }

    private fun recording(clip: Clip) {
        val key = clip.key
        playingPhoneme = key.startsWith('@')
        val file = if (playingPhoneme) "phoneme/${key.drop(1)}.wav" else "voice/$key.ogg"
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
