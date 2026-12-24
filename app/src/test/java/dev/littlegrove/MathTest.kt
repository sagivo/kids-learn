package dev.littlegrove

import dev.littlegrove.learn.*
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test

/** Exercise the actual turn transitions needed before the answer tiles appear. */
internal fun Turn.prepareAnswer(): Turn {
    val first = when {
        modeling -> copy(modeling = false)
        choosingOperation -> chooseOperation(item.operation)
        else -> this
    }
    return when {
        first.blending -> first.copy(letterCount = item.blendParts.size)
        first.locating -> first.locate(item.gap)
        first.composing -> (item.a until item.total).fold(first, Turn::pick).checkPart()
        first.counting -> (0 until first.slots).fold(first, Turn::pick)
        item.kind == Kind.MAKE -> (0 until item.a).fold(first, Turn::pick)
        else -> first
    }
}

class MathTest {
    private fun roundTrip(turn: Turn) = Json.decodeFromString<Turn>(Json.encodeToString(turn))
    private fun progress(turn: Turn) = Progress(session = Session(4, turn))
    private fun finish(turn: Turn) = Coach.finish(progress(turn), focused = false)

    @Test fun smallSetsCanChangeShapeBetweenReviewsAndBecomeCountableAfterAMiss() {
        for (item in Curriculum.math.filter { it.kind == Kind.QUICK }) {
            val arrangements = mutableSetOf<Int>()
            for (seed in 0..30) {
                val glance = Turn(item, seed, 3, true, choiceVersion = 2)
                arrangements.add(glance.quickColumns)
                assertEquals(minOf(item.a, 2), glance.copy(choiceVersion = 1).quickColumns)
                assertTrue(glance.quickColumns in 1..item.a)
                assertTrue(glance.canAnswer)
                assertEquals(glance, glance.pick(0))
                var retry = glance.copy(misses = 1)
                for (i in item.a - 1 downTo 0) {
                    assertTrue(retry.counting)
                    assertFalse(retry.canAnswer)
                    assertEquals(progress(retry), finish(retry))
                    assertEquals((0..i).toList(), retry.copy(hints = 1).guidedPicks)
                    retry = roundTrip(retry.pick(i))
                    assertEquals(retry, retry.pick(i))
                    assertEquals(glance.quickColumns, retry.quickColumns)
                }
                assertTrue(retry.canAnswer)
                assertEquals(glance.options(), retry.options())
                assertEquals(Support.RETRY, finish(retry).records.getValue(item.id).lastSupport)
            }
            if (item.a > 1) assertTrue(arrangements.size > 1)
        }
    }

    @Test fun neighborsCoverBothDirectionsWithoutGoingOutsideZeroToTen() {
        val items = Curriculum.topic(Topic.ORDER)
        assertEquals((0..9).toList(), items.filter { it.kind == Kind.AFTER }.map { it.a }.sorted())
        assertEquals((1..10).toList(), items.filter { it.kind == Kind.BEFORE }.map { it.a }.sorted())
        for (item in items) {
            assertEquals(item.a + (if (item.kind == Kind.AFTER) 1 else -1), item.result)
            assertTrue(item.steps.all { it in 0..10 })
            assertTrue(item.steps.containsAll(listOf(item.result, item.a)))
            assertTrue(item.steps.zipWithNext().all { (a, b) -> b - a == 1 })
            val review = Turn(item, 3, 2, true)
            assertTrue(review.abstractMath)
            assertFalse(review.copy(hints = 1).abstractMath)
        }
    }

    @Test fun eachStoryTransfersAPreviouslyTaughtFactAndAsksForTheOperationFirst() {
        val problems = Curriculum.topic(Topic.PROBLEMS)
        assertEquals(numberStories.keys, problems.map { it.value }.toSet())
        assertEquals(6, problems.count { it.operation == Kind.ADD })
        assertEquals(6, problems.count { it.operation == Kind.SUBTRACT })
        for (item in problems) {
            assertTrue(item.problem.fact in Curriculum.math.takeWhile { it != item })
            assertEquals(item.problem.fact.result, item.result)
            val asking = Turn(item, 339, 0, false)
            assertTrue(asking.choosingOperation)
            assertFalse(asking.canAnswer)
            assertFalse(asking.counting)
            assertEquals(asking, asking.pick(0))
            assertEquals(asking, asking.chooseOperation(Kind.COUNT))
            assertEquals(progress(asking), finish(asking))
            val wrong = asking.chooseOperation(if (item.operation == Kind.ADD) Kind.SUBTRACT else Kind.ADD)
            assertTrue(wrong.choosingOperation)
            assertTrue(wrong.supported)
            val correct = roundTrip(wrong.chooseOperation(item.operation))
            assertFalse(correct.choosingOperation)
            assertEquals(correct, correct.chooseOperation(item.operation))
            assertTrue(correct.counting)
            assertEquals(0, finish(correct.prepareAnswer()).records.getValue(item.id).independent)
            assertEquals(1, finish(asking.prepareAnswer()).records.getValue(item.id).independent)
        }
    }

    @Test fun addingAndRemovingAreConcreteBeforeReviewAndCanResumeAfterEachObject() {
        for (item in Curriculum.math.filter { it.operation == Kind.ADD || it.operation == Kind.SUBTRACT }) {
            val first = Turn(item, 113, 3, false)
            var turn = if (first.choosingOperation) first.chooseOperation(item.operation) else first
            assertEquals(if (item.operation == Kind.ADD) item.b else item.a, turn.slots)
            assertFalse(turn.abstractMath)
            assertEquals(item.result.toString(), turn.answer)
            assertTrue(item.result in 0..10)
            repeat(item.b) { i ->
                assertTrue(turn.counting)
                assertFalse(turn.canAnswer)
                assertEquals(progress(turn), finish(turn))
                val index = turn.slots - i - 1
                turn = roundTrip(turn.pick(index))
                assertEquals(i + 1, turn.picked.size)
                assertEquals(turn, turn.pick(index))
            }
            assertTrue(turn.canAnswer)
            assertFalse(turn.counting)
            assertEquals(turn, turn.pick(0))
            assertEquals(1, finish(turn).records.getValue(item.id).independent)
            val review = first.copy(review = true, operationChosen = true)
            assertTrue(review.abstractMath)
            assertTrue(review.canAnswer)
            assertTrue(review.copy(hints = 1).counting)
        }
    }

    @Test fun bondsIncludeEveryPositiveWayToMakeFiveOrTen() {
        val items = Curriculum.topic(Topic.PARTS)
        for (total in listOf(5, 10)) {
            assertEquals((1 until total).toList(), items.filter { it.total == total }.map { it.a }.sorted())
        }
        for (item in items) {
            val frame = Turn(item, 42, 1, false)
            assertEquals(if (item.total <= 5) 5 else 10, frame.slots)
            assertTrue(item.total in 2..10 && item.b in 1..9)
            assertEquals(item.b.toString(), frame.answer)
            assertTrue(frame.composing)
            assertFalse(frame.canAnswer)
            assertEquals(frame, frame.pick(0))
            val dot = frame.pick(frame.slots - 1)
            assertEquals(frame, dot.pick(frame.slots - 1))
            assertEquals(progress(dot), finish(dot))
            val wrong = frame.checkPart()
            assertTrue(wrong.composing)
            assertTrue(wrong.supported)
            val checked = roundTrip(frame.prepareAnswer())
            assertFalse(checked.composing)
            assertTrue(checked.canAnswer)
            assertEquals(checked, checked.pick(item.a))
            assertEquals(checked, checked.checkPart())
            assertEquals(1, finish(checked).records.getValue(item.id).independent)
            assertEquals(0, finish(wrong.prepareAnswer()).records.getValue(item.id).independent)
        }
    }

    @Test fun hintsAdjustToTheChildsActualSelectionsAndNeverChangeTheFixedPart() {
        for (item in Curriculum.math.filter { it.kind in listOf(Kind.PART, Kind.MAKE, Kind.SUBTRACT, Kind.ADD, Kind.COUNT) }) {
            val first = Turn(item, 0, 0, false)
            val start = if (first.composing) item.a else 0
            for (n in 0..first.slots - start) {
                val partial = (first.slots - 1 downTo first.slots - n).fold(first, Turn::pick)
                assertTrue(partial.guidedPicks.isEmpty())
                val hint = partial.copy(hints = 1)
                assertTrue(hint.guidedPicks.all { it in start until hint.slots })
                val changed = hint.guidedPicks.fold(hint, Turn::pick)
                assertTrue(changed.guidedPicks.isEmpty())
                val done = finish(changed.checkPart())
                assertEquals(item.id, 1, done.steps)
                assertEquals(0, done.records.getValue(item.id).independent)
            }
        }
    }

    @Test fun allNumericalChoicesAreUniqueStableAndWithinTheTaughtRange() {
        for (item in Curriculum.math) for (seed in 0..12) for (level in 0..3) {
            val turn = Turn(item, seed, level, false, choiceVersion = 2)
            val options = turn.options()
            if (item.kind in listOf(Kind.MAKE, Kind.TRACE, Kind.COPY)) {
                assertTrue(options.isEmpty())
            } else {
                assertTrue(options.size in 2..4)
                assertEquals(options.distinct(), options)
                val range = when (item.kind) {
                    Kind.TENS, Kind.BRIDGE_ADD -> 10..20
                    Kind.GROUPS -> 1..20
                    else -> 0..10
                }
                assertTrue(item.id, options.all { it.toInt() in range })
                assertEquals(1, options.count { it == turn.answer })
                assertEquals(options, turn.prepareAnswer().copy(hints = 1, misses = 1).options())
            }
        }
    }
}
