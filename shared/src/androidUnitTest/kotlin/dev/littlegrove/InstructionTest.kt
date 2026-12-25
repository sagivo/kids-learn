package dev.littlegrove

import dev.littlegrove.learn.*
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test
import java.io.File

class InstructionTest {
    private val first = Child("new", "Mia", 4, Buddy.Pip)

    private fun checkClip(clip: String) {
        val key = if (clip.startsWith('@')) "phoneme/${clip.drop(1)}.wav" else "voice/$clip.ogg"
        assertTrue(key, File("src/commonMain/assets", key).length() > 1000)
    }

    @Test fun firstBlendAndSpellingDemonstrateOppositeDirectionsWithoutGivingTheAnswer() {
        for (topic in listOf(Topic.WORDS, Topic.SPELLING)) {
            val p = Coach.begin(first, Trail.READING, topic)
            val t = p.practice!!.turn
            val example = requireNotNull(t.wordExample)
            assertEquals("map", t.item.value)
            // Say the sounds without stopping between them, then the word.
            assertEquals(if (topic == Topic.WORDS) listOf("@a", "@m", "slow_am") else listOf("word_am", "@a", "@m"), example.clips)
            assertEquals(if (topic == Topic.WORDS) listOf("word_am") else emptyList<String>(), example.finish)
            assertFalse(example.clips.contains("word_${t.item.value}"))
            (example.clips + example.finish + example.prompt).forEach(::checkClip)
            assertFalse(t.blending || t.canAnswer)
            assertEquals(p, Coach.placeLetter(p, true, "m"))
            assertEquals(p, Coach.finish(p, true))
            val restored = Json.decodeFromString<Progress>(Json.encodeToString(p))
            assertEquals(example, restored.practice!!.turn.wordExample)
            val trying = restored.updateTurn(true) { it.copy(modeling = false) }
            val task = trying.practice!!.turn
            assertNull(task.wordExample)
            assertEquals(topic == Topic.WORDS, task.blending)
            assertEquals(0, task.letterCount)
            val done = if (topic == Topic.WORDS) {
                Coach.finish(trying.updateTurn(true) { it.copy(letterCount = 3) }, true)
            } else t.item.symbols.fold(trying) { state, c -> Coach.placeLetter(state, true, c) }
            assertEquals(1, done.records.getValue(t.item.id).independent)
            assertFalse(Coach.next(first.copy(reading = done), Trail.READING, true).practice!!.turn.modeling)
        }
    }

    @Test fun everyDistractorHasAPlayableCorrectionSpecificToTheTask() {
        val checked = mutableSetOf<String>()
        for (item in Curriculum.reading + Curriculum.math) {
            for (seed in 0..12) {
                val turn = Turn(item, seed, 3, false, choiceVersion = 3).prepareAnswer()
                assertNull(turn.correction(turn.answer))
                for (option in turn.options().filter { it != turn.answer }) {
                    val hint = requireNotNull(turn.correction(option)) { "${item.id} -> $option" }
                    assertTrue(hint.instruction.isNotBlank())
                    assertTrue(hint.audio.isNotEmpty())
                    if (hint.audio.first() == "picture_a") assertFalse(option.first() in "aeiou")
                    hint.audio.filter { checked.add(it) }.forEach(::checkClip)
                }
            }
        }
        assertTrue("check_left" in checked && "listen_for" in checked && "last_number" in checked)
    }

    @Test fun aLetterCorrectionAlwaysDirectsAttentionBackToThePicturedWord() {
        for (item in Curriculum.topic(Topic.SOUNDS)) {
            val task = Turn(item, 7, 3, true, misses = 1, choiceVersion = 2)
            for (choice in task.options().filter { it != item.value }) {
                val correction = requireNotNull(task.correction(choice))
                assertTrue(item.id, item.example in correction.instruction)
                assertTrue(item.id, "word_${item.example}" in correction.audio)
                val heard = correction.audio.filter { it.startsWith('@') }
                assertEquals(listOf(soundClip(choice.lowercase()), soundClip(item.value.lowercase())), heard)
                if (item.value == "X") assertTrue("last_sound" in correction.audio)
                if (item.value == "Q") assertTrue("qu" in correction.audio)
            }
        }
    }

    @Test fun aMissInAReviewRestoresTheUsefulStepsBeforeAnotherChoice() {
        val items = listOf(
            Exercise(Kind.ADD, "5:5"), Exercise(Kind.SUBTRACT, "10:6"),
            Exercise(Kind.PROBLEM, "play"), Exercise(Kind.BLEND, "dog"), Exercise(Kind.QUICK, "3"),
        )
        for (item in items) {
            val review = Turn(item, 42, 3, true, operationChosen = item.kind == Kind.PROBLEM)
            assertTrue(review.canAnswer)
            val retry = review.copy(misses = 1)
            assertFalse(retry.canAnswer)
            assertTrue(retry.blending || retry.counting)
            assertEquals(review.options(), retry.options())
            val tried = retry.prepareAnswer()
            assertTrue(tried.canAnswer)
            val result = Coach.finish(Progress(session = Session(4, tried)), false)
            assertEquals(Support.RETRY, result.records.getValue(item.id).lastSupport)
            assertEquals(0, result.records.getValue(item.id).independent)
        }
    }
}
