package dev.littlegrove

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import dev.littlegrove.learn.Buddy
import dev.littlegrove.learn.Language
import dev.littlegrove.learn.recordings

internal interface GuideAudio {
    fun stop()
    fun play(file: String, started: () -> Unit, finished: () -> Unit)
}

/** One interruptible stream for the child's guide. An @ prefix means an isolated sound. */
class Voice internal constructor(private val audio: GuideAudio) {
    private data class Clip(val file: String, val position: Int, val readingPart: Boolean)

    private var language = Language.EN
    private var buddy = Buddy.Maple
    private val queue = ArrayDeque<Clip>()
    private var playing: Clip? = null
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

    fun use(next: Language, guide: Buddy = buddy) {
        if (next == language && guide == buddy) return
        stop()
        language = next
        buddy = guide
    }

    private fun enqueue(key: String, position: Int = -1, readingPart: Boolean = false) {
        language.recordings(key, buddy).forEach { queue.add(Clip(it, position, readingPart)) }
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
        audio.stop()
        playing = null
        playingPart = false
        position = -1
        speaking = false
    }

    private fun next() {
        audio.stop()
        playing = null
        val clip = queue.removeFirstOrNull()
        if (clip == null) {
            playingPart = false
            position = -1
            speaking = false
            return
        }
        playingPart = clip.readingPart
        playing = clip
        audio.play(clip.file, started = {
            if (playing === clip) {
                position = clip.position
                speaking = true
            }
        }, finished = {
            if (playing === clip) next()
        })
    }
}
