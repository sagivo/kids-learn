package dev.littlegrove

import dev.littlegrove.learn.Buddy
import dev.littlegrove.learn.Language
import kotlin.test.*

class VoiceTest {
    private class Player : GuideAudio {
        var file: String? = null
        lateinit var start: () -> Unit
        lateinit var finish: () -> Unit
        override fun stop() { file = null }
        override fun play(file: String, started: () -> Unit, finished: () -> Unit) {
            this.file = file
            start = started
            finish = finished
        }
    }

    private val player = Player()
    private val voice = Voice(player)

    @Test fun repeatedWordsAdvanceOnlyOnPlaybackAndOldCallbacksCannotInterrupt() {
        voice.follow(listOf("word_cat", "word_cat"))
        assertEquals(-1, voice.position)
        player.start()
        assertEquals(0, voice.position)
        val oldFinish = player.finish
        player.finish()
        player.start()
        oldFinish()
        assertEquals(1, voice.position)
        assertTrue(voice.speaking)
        player.finish()
        assertFalse(voice.speaking)
        assertEquals(-1, voice.position)
    }

    @Test fun fastTapsQueueButMuteLanguageAndBackgroundCancelPendingParts() {
        voice.readingPart("@c", false)
        voice.readingPart("@a", true)
        assertEquals("phoneme/c.wav", player.file)
        player.finish()
        assertEquals("phoneme/a.wav", player.file)
        voice.use(Language.HE)
        assertNull(player.file)
        voice.say("buddy", "who")
        assertEquals("voice-he/buddy.ogg", player.file)
        voice.enabled = false
        player.start()
        player.finish()
        assertFalse(voice.speaking)
        assertNull(player.file)
        voice.enabled = true
        voice.say("buddy")
        voice.foreground = false
        voice.say("who")
        assertNull(player.file)
    }

    @Test fun changingBuddiesCancelsTheOldQueueAndKeepsLanguageAndSpeakerTogether() {
        voice.use(Language.EN, Buddy.Pip)
        voice.say("game_memory", "yes")
        assertEquals("pip/voice/game_memory.ogg", player.file)
        val oldFinish = player.finish
        voice.use(Language.EN, Buddy.Maple)
        assertNull(player.file)
        voice.say("game_memory")
        oldFinish()
        assertEquals("voice/game_memory.ogg", player.file)
        voice.use(Language.RU, Buddy.Pip)
        voice.say("trace_а")
        assertEquals("pip/voice-ru/trace_letter.ogg", player.file)
        player.finish()
        assertEquals("pip/reading-ru/name_1072.ogg", player.file)
        voice.use(Language.HE)
        voice.say("game_home", "n1")
        assertEquals("pip/reading-he/game_home.ogg", player.file)
        player.finish()
        assertEquals("pip/voice-he/n1.ogg", player.file)
    }

    @Test fun introductionsAndIsolatedSoundsAreIndependentOfTheLastProfile() {
        for (buddy in Buddy.entries) {
            voice.use(Language.EN, buddy)
            voice.say("pip", "maple", "@c", "word_cat")
            assertEquals("voice/pip.ogg", player.file)
            player.finish()
            assertEquals("voice/maple.ogg", player.file)
            player.finish()
            assertEquals("phoneme/c.wav", player.file)
            player.finish()
            assertEquals(if (buddy == Buddy.Pip) "pip/voice/word_cat.ogg" else "voice/word_cat.ogg", player.file)
        }
    }
}
