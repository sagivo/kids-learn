package dev.littlegrove

import dev.littlegrove.learn.*
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test

class InteractionTest {
    private val child = Child("test", "Sam", 5, Buddy.Pip)

    private fun roundTrip(p: Progress) = Json.decodeFromString<Progress>(Json.encodeToString(p))

    @Test fun deferringSavesTheNewStepOrEndsPracticeWithoutASuccessScreen() {
        val start = Coach.begin(child, Trail.READING).updateTurn(false) { it.copy(hints = 1) }
        val after = roundTrip(Coach.next(child.copy(reading = start), Trail.READING, false, deferred = true))
        assertEquals(Support.LATER, after.records.getValue("TRACE:A").lastSupport)
        assertEquals(1, after.steps)
        assertEquals(listOf(start.session!!.turn.item), after.session!!.past)
        assertEquals("SOUND:A", after.session.turn.item.id)
        assertFalse(after.session.turn.solved)
        assertTrue(after.session.turn.modeling)
        val task = Exercise(Kind.BLEND, "dog")
        val single = Coach.begin(child.copy(reading = after), Trail.READING, task.topic, task)
            .updateTurn(true) { it.copy(modeling = false, letterCount = 1, hints = 1) }
        val skipped = roundTrip(Coach.next(child.copy(reading = single), Trail.READING, true, deferred = true))
        assertNull(skipped.practiceFor(null))
        assertEquals(after.session, skipped.session)
        assertEquals(Support.LATER, skipped.records.getValue(task.id).lastSupport)
        assertEquals(0, skipped.records.getValue(task.id).independent)
        assertEquals(2, skipped.steps)
        val done = Coach.finish(start, false)
        assertEquals(done, Coach.next(child.copy(reading = done), Trail.READING, false, deferred = true))
    }

    @Test fun aPartialBlendOrWordCannotBeSubmittedForCredit() {
        for (kind in listOf(Kind.BLEND, Kind.BUILD)) {
            val item = Exercise(kind, "cat")
            val turn = Turn(item, 9, 1, false, letterCount = 2)
            val progress = Progress(session = Session(4, turn))
            assertFalse(turn.canAnswer)
            assertEquals(progress, Coach.finish(progress, false))
            assertTrue(turn.copy(letterCount = 3).canAnswer)
            assertEquals(kind == Kind.BLEND, turn.copy(hints = 1).canAnswer)
        }
    }

    @Test fun movableLettersAreStableSolvableAndShuffled() {
        for (item in Curriculum.topic(Topic.SPELLING)) {
            val word = item.symbols
            assertEquals(word, word.distinct())
            assertTrue(word.size in 3..4)
            for (level in 0..3) for (seed in 0..25) {
                val turn = Turn(item, seed, level, review = level > 1)
                val tiles = turn.tiles()
                assertEquals(if (level < 2) word.size else 4, tiles.size)
                assertEquals(tiles, tiles.distinct())
                assertTrue(tiles.containsAll(word))
                assertNotEquals(word, tiles.filter { it in word })
                assertEquals(tiles, turn.copy(hints = 1, letterCount = 1, misses = 1).tiles())
                val session = Progress(session = Session(4, turn))
                val result = word.fold(session) { state, letter -> Coach.placeLetter(state, false, letter) }
                assertTrue(result.session!!.turn.solved)
                assertEquals(1, result.records.getValue(item.id).independent)
                assertEquals(result, Coach.placeLetter(result, false, word.last()))
            }
        }
    }

    @Test fun wordSurvivesAnInterruptionAndOnlyCountsOnce() {
        val start = Coach.begin(child, Trail.READING, Topic.SPELLING).updateTurn(true) { it.prepareAnswer() }
        val misstep = Coach.placeLetter(start, true, "p")
        assertEquals(1, misstep.practice!!.turn.misses)
        assertEquals(0, misstep.practice.turn.letterCount)
        val first = Coach.placeLetter(misstep, true, "m")
        assertEquals(first, Coach.placeLetter(first, true, "m"))
        val resumed = Coach.begin(child.copy(reading = roundTrip(first)), Trail.READING, Topic.SPELLING)
        assertEquals(first, resumed)
        val second = Coach.placeLetter(resumed, true, "a")
        assertTrue(second.records.isEmpty())
        val done = Coach.placeLetter(second, true, "p")
        assertEquals(3, done.practice!!.turn.letterCount)
        assertTrue(done.practice.turn.solved)
        assertEquals(1, done.steps)
        assertEquals(0, done.records.getValue("BUILD:map").independent)
        assertEquals(done, Coach.finish(roundTrip(done), true))
    }

    @Test fun tappingAnAppleTwiceDoesNotCountItTwice() {
        val two = Turn(Exercise(Kind.COUNT, "2"), 1, 0, false)
        assertTrue(two.counting)
        val oneTap = two.pick(1)
        assertEquals(oneTap, oneTap.pick(1))
        assertEquals(oneTap, oneTap.pick(-1))
        assertEquals(oneTap, oneTap.pick(2))
        val final = oneTap.pick(0)
        assertFalse(final.counting)
        assertEquals(listOf(1, 0), final.picked)
        assertFalse(two.copy(item = Exercise(Kind.COUNT, "0")).counting)
    }

    @Test fun setConstructionAndSubtractionSurviveRestartIncludingAfterSuccess() {
        for (item in listOf(Exercise(Kind.MAKE, "2"), Exercise(Kind.SUBTRACT, "5:2"))) {
            val turn = Turn(item, 9, 1, false)
            val first = turn.pick(4)
            assertEquals(if (item.kind == Kind.MAKE) turn else first, first.pick(4))
            val paused = Progress(session = Session(4, first))
            val restored = Coach.begin(child.copy(math = roundTrip(paused)), Trail.MATH)
            assertEquals(paused, restored)
            val done = Coach.finish(restored.updateTurn(false) { it.pick(1) }, false)
            val result = roundTrip(done).session!!.turn
            assertTrue(result.solved)
            assertEquals(listOf(4, 1), result.picked)
            assertEquals(result, result.pick(0))
        }
    }

    @Test fun successfulReviewsCanFadeObjectsAndHelpBringsThemBack() {
        val review = Turn(Exercise(Kind.SUBTRACT, "5:2"), 9, 2, true)
        assertTrue(review.abstractMath)
        assertFalse(review.counting)
        val guided = review.copy(hints = 1)
        assertFalse(guided.abstractMath)
        assertTrue(guided.counting)
        assertFalse(guided.pick(4).pick(0).counting)
    }
}
