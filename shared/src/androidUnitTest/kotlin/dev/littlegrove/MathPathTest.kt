package dev.littlegrove

import dev.littlegrove.learn.*
import java.io.File
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test

class MathPathTest {
    private val child = Child("test", "Sam", 6, Buddy.Pip)
    private val math = Trail.MATH
    private val clean = Record(attempts = 1, independent = 1, strength = 1, last = 1, due = 7)
    private val helped = Record(attempts = 1, last = 1, due = 2, lastSupport = Support.HINT)
    private val advanced = Curriculum.math.filter { it.kind.extendedMath }

    @Test fun countingAndRecognizingMatterButHandwritingAndAgeDoNotUnlockNewNumbers() {
        val pairs = (1..3).flatMap { listOf("NUMBER:$it", "COUNT:$it") }.associateWith { clean }
        val missing = Progress(records = pairs + ("COUNT:3" to helped), steps = 7)
        assertEquals(MathStage.FIRST, missing.mathStage())
        assertEquals("COUNT:3", Coach.recommend(math, missing).id)
        assertEquals(MathStage.FIVE, Progress(records = pairs).mathStage())
        val difficult = child.copy(math = missing)
        assertEquals(0, Coach.begin(difficult, math).session!!.turn.level)
        val forgotten = missing.copy(records = pairs + ("NUMBER:3" to helped))
        assertTrue(Coach.begin(child.copy(math = forgotten), math).session!!.turn.modeling)
        val practice = Coach.begin(child, math, Topic.SHARING)
        assertEquals(Kind.SHARE, practice.practice!!.turn.item.kind)
        val solved = Coach.finish(practice.updateTurn(true) { it.prepareAnswer() }, true)
        assertEquals(MathStage.FIRST, solved.mathStage())
        assertEquals("TRACE:1", Coach.recommend(math, solved).id)
    }

    @Test fun independentPathSamplesNewSkillsBeforeExhaustingEarlierVariants() {
        var kid = child
        val stages = mutableSetOf<MathStage>()
        val first = mutableMapOf<Kind, Int>()
        repeat(Curriculum.math.size * 2) {
            val p = Coach.begin(kid, math)
            val item = p.session!!.turn.item
            stages.add(p.mathStage())
            first.putIfAbsent(item.kind, p.steps)
            assertTrue(item.id, item.mathStage <= p.mathStage())
            for (required in item.foundation) assertTrue("${item.id} needs ${required.id}",
                (p.records[required.id]?.strength ?: 0) > 0)
            val done = Coach.finish(p.updateTurn(false) { it.prepareAnswer() }, false)
            kid = kid.copy(math = Coach.next(kid.copy(math = done), math, false))
        }
        assertEquals(MathStage.entries.toList(), stages.toList())
        assertTrue(first.getValue(Kind.TENS) < Curriculum.math.indexOfFirst { it.kind == Kind.TENS })
        assertTrue(first.getValue(Kind.SHARE) < Curriculum.math.indexOfFirst { it.kind == Kind.SHARE })
        assertEquals(Curriculum.math.size, kid.math.records.size)
    }

    @Test fun newExamplesPauseAfterDifficultyAndResumeAfterIndependentPractice() {
        val early = Curriculum.math.filter { !it.kind.extendedMath }.associate { it.id to clean.copy(due = 500) }
        val p = Progress(records = early + mapOf("TENS:10:1" to helped.copy(due = 12), "TENS:10:2" to helped.copy(due = 13)), steps = 10)
        assertEquals(MathStage.TEENS, p.mathStage())
        assertTrue(Coach.recommend(math, p).id in setOf("TENS:10:1", "TENS:10:2"))
        val recovered = p.copy(records = p.records + mapOf("TENS:10:1" to clean, "TENS:10:2" to clean))
        assertEquals("TENS:10:3", Coach.recommend(math, recovered).id)
        val recent = recovered.copy(records = recovered.records + (8..10).associate {
            "COUNT:$it" to clean.copy(last = it)
        })
        assertNotNull(recent.mathChallenge(Curriculum.math))
        assertNull(recent.copy(records = recent.records + ("COUNT:10" to helped.copy(last = 10))).mathChallenge(Curriculum.math))
    }

    @Test fun crossingTenAndSharingUseExactPairsAndPlayableOfflineGuidance() {
        assertEquals((11..20).toList(), Curriculum.topic(Topic.TENS).map { it.result })
        for (item in advanced) {
            val earlier = Curriculum.math.takeWhile { it != item }
            assertTrue(item.id, item.foundation.isNotEmpty() && earlier.containsAll(item.foundation))
            when (item.kind) {
                Kind.BRIDGE_ADD -> assertEquals(item.result, item.strategy.split(" + ").sumOf { it.toInt() })
                Kind.BRIDGE_SUBTRACT -> {
                    assertEquals(item.result, item.strategy.split(" − ").map { it.toInt() }.reduce(Int::minus))
                    assertEquals(item.a, item.foundation.first().result)
                }
                Kind.GROUPS -> assertEquals(item.result, item.b * item.a)
                Kind.SHARE -> assertEquals(item.a, item.result * item.b)
                else -> assertEquals(item.result, 10 + item.b)
            }
            for (language in Language.entries) {
                assertTrue(language.number(item.result).isNotBlank())
                for (key in item.mathPrompt() + item.mathPrompt(hint = true) + item.mathSuccess()) {
                    for (file in language.recordings(key)) assertTrue(file, File("src/commonMain/assets", file).length() > 1000)
                }
            }
        }
    }

    @Test fun groupingAndDealingResumeAndReturnAfterAMissWithoutChangingChoices() {
        for (item in advanced.filter { it.kind == Kind.GROUPS || it.kind == Kind.SHARE }) {
            val review = Turn(item, 43, 3, true)
            assertTrue(review.canAnswer && review.abstractMath)
            var turn = review.copy(misses = 1)
            assertFalse(turn.abstractMath)
            val slots = if (item.kind == Kind.GROUPS) item.a else item.result
            assertEquals(slots, turn.slots)
            if (item.kind == Kind.SHARE) assertEquals(turn, turn.pick(1))
            repeat(slots) { i ->
                assertTrue(turn.counting)
                val p = Progress(session = Session(4, turn))
                assertEquals(p, Coach.finish(p, false))
                val index = if (item.kind == Kind.GROUPS) slots - i - 1 else i
                turn = Json.decodeFromString<Turn>(Json.encodeToString(turn.pick(index)))
                assertEquals(i + 1, turn.picked.size)
                assertEquals(turn, turn.pick(index))
            }
            assertTrue(turn.canAnswer)
            assertEquals(review.options(), turn.options())
            val done = Coach.finish(Progress(session = Session(4, turn)), false)
            assertEquals(0, done.records.getValue(item.id).independent)
        }
    }
}
