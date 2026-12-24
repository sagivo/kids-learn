package dev.littlegrove

import dev.littlegrove.learn.*
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test

class AdaptationTest {
    private val beginner = Child("first", "Mia", 3, Buddy.Pip)
    private val familyJson = Json { ignoreUnknownKeys = true }
    private fun known(last: Int) = Record(attempts = 2, independent = 2, strength = 2, due = last + 18, last = last)

    /** Play through the same saved turns used by the UI. A support request is
     * made before the answer; deferring must work even with unfinished objects. */
    private fun Child.play(trail: Trail, help: Support? = null): Child {
        val started = Coach.begin(this, trail)
        val item = started.session!!.turn.item
        val tried = started.updateTurn(false) {
            when (help) {
                Support.HINT -> it.copy(hints = 1)
                Support.RETRY -> it.copy(misses = 1)
                else -> it
            }
        }
        val done = when {
            help == Support.LATER -> Coach.next(update(trail, tried), trail, false, deferred = true)
            item.kind == Kind.BUILD -> {
                val ready = tried.updateTurn(false) { it.prepareAnswer() }
                item.value.fold(ready) { p, letter -> Coach.placeLetter(p, false, letter) }
            }
            else -> Coach.finish(tried.updateTurn(false) { it.prepareAnswer() }, false)
        }
        assertEquals(started.steps + 1, done.steps)
        val record = done.records.getValue(item.id)
        assertEquals(help, record.lastSupport)
        assertEquals(help == null, record.strength > 0)
        assertEquals(if (help == null) 1 else 0, record.independent - (started.records[item.id]?.independent ?: 0))
        return if (help == Support.LATER) update(trail, done)
        else update(trail, Coach.next(update(trail, done), trail, false))
    }

    @Test fun challengesRespondOnlyToEvidenceForThisSkill() {
        val count = Progress(records = (1..3).associate { "COUNT:$it" to known(it) }, steps = 3)
        val plus = Exercise(Kind.ADD, "1:1")
        val next = Exercise(Kind.COUNT, "4")
        assertEquals(0, Coach.level(3, plus, count))
        assertEquals(1, Coach.level(6, plus, count))
        assertEquals(2, Coach.level(3, next, count))
        assertEquals(3, Coach.level(6, next, count))
        val retry = count.copy(records = count.records + ("COUNT:3" to Record(3, last = 4)))
        assertEquals(0, Coach.level(6, next, retry))
        assertEquals(1, Coach.level(6, plus, retry))
        assertEquals(0, Coach.level(6, Exercise(Kind.COUNT, "3"), retry))
        val letters = Progress(records = mapOf("SOUND:T" to known(1), "SOUND:C" to known(2), "COPY:A" to Record(1, last = 3)))
        assertEquals(2, Coach.level(5, Exercise(Kind.SOUND, "B"), letters))
        assertEquals(0, Coach.level(5, Exercise(Kind.COPY, "T"), letters))
        assertEquals(1, Coach.level(5, Exercise(Kind.MATCH, "B"), letters))
    }

    @Test fun aChildWhoAlwaysNeedsHelpGetsAFewFamiliarSymbolsAndCanRecover() {
        for (trail in Trail.entries) {
            var kid = beginner
            val symbols = if (trail == Trail.READING) setOf("A", "T", "C") else setOf("1", "2", "3")
            var previous: String? = null
            repeat(60) { index ->
                val turn = Coach.begin(kid, trail).session!!.turn
                assertTrue(turn.item.id, turn.item.value in symbols)
                assertNotEquals(previous, turn.item.id)
                assertEquals(0, turn.level)
                previous = turn.item.id
                kid = kid.play(trail, Support.entries[index % 3])
            }
            assertTrue(kid.progress(trail).records.values.all { it.independent == 0 })
            repeat(35) { kid = kid.play(trail) }
            assertTrue(kid.progress(trail).records.containsKey(if (trail == Trail.READING) "BLEND:cat" else "ADD:1:1"))
        }
    }

    @Test fun hardMotorWorkAloneDoesNotBlockWordsOrArithmetic() {
        for (trail in Trail.entries) {
            var kid = beginner
            var previousTrace = -4
            var firstTransfer = 0
            repeat(90) { i ->
                val item = Coach.begin(kid, trail).session!!.turn.item
                assertNotEquals(Kind.COPY, item.kind)
                if (item.kind == Kind.TRACE) {
                    assertTrue(i - previousTrace >= 4)
                    previousTrace = i
                }
                if (firstTransfer == 0 && (item.kind == Kind.STORY || item.kind == Kind.PROBLEM)) firstTransfer = i + 1
                kid = kid.play(trail, if (item.kind == Kind.TRACE) Support.LATER else null)
            }
            val goal = if (trail == Trail.READING) "STORY:nap" else "PROBLEM:pond"
            assertTrue(goal, (kid.progress(trail).records[goal]?.independent ?: 0) > 0)
            println("$trail with all tracing deferred: first story on turn $firstTransfer")
        }
    }

    @Test fun skippingWritingStillIntroducesTheSymbolBeforeTheFirstQuestion() {
        for (trail in Trail.entries) {
            val afterSkip = beginner.play(trail, Support.LATER).progress(trail)
            val turn = afterSkip.session!!.turn
            assertTrue(turn.modeling)
            assertFalse(turn.canAnswer)
            assertEquals(afterSkip, Coach.finish(afterSkip, false))
            val trying = afterSkip.updateTurn(false) { it.copy(modeling = false) }
            assertTrue(trying.session!!.turn.canAnswer)
            assertEquals(trying, Coach.begin(beginner.update(trail, trying), trail))
            assertFalse(beginner.play(trail).progress(trail).session!!.turn.modeling)
        }
    }

    @Test fun afterHelpTheGuideModelsAFamiliarComponentBeforeAnotherAttempt() {
        val fact = "SUBTRACT:2:1"
        val related = mapOf("COUNT:1" to known(1), "COUNT:2" to known(2), fact to known(5))
        val problem = Exercise(Kind.PROBLEM, "pond")
        val missed = Record(attempts = 1, due = 11, last = 10, lastSupport = Support.HINT)
        val p = Progress(records = related + (problem.id to missed), steps = 10)
        val child = beginner.copy(age = 6, math = p)
        val simpler = Coach.begin(child, Trail.MATH).session!!.turn
        assertEquals(fact, simpler.item.id)
        assertTrue(simpler.counting)
        assertFalse(simpler.abstractMath)
        assertFalse(simpler.review)
        val retry = child.play(Trail.MATH).math.session!!.turn
        assertEquals(problem, retry.item)
        assertEquals(0, retry.level)
        assertTrue(retry.choosingOperation)
        val skipped = p.copy(records = related + (problem.id to missed.copy(lastSupport = Support.LATER)))
        assertNotEquals(fact, Coach.recommend(Trail.MATH, skipped).id)
        val notReady = p.copy(records = p.records - "COUNT:1")
        assertEquals("TRACE:1", Coach.recommend(Trail.MATH, notReady).id)
    }

    @Test fun interruptedTopicsAndOneActivityKeepIndependentPlacesThroughSerialization() {
        val regular = Coach.begin(beginner, Trail.READING).updateTurn(false) { it.copy(trace = TracePosition(1, 0)) }
        val kid = beginner.copy(reading = regular)
        val rack = Coach.begin(kid, Trail.READING, Topic.SPELLING).updateTurn(true) { it.prepareAnswer() }
        val spelling = Coach.placeLetter(rack, true, 'c')
        val first = Exercise(Kind.GAP, "bed:2")
        val single = Coach.begin(kid.copy(reading = spelling), Trail.READING, first.topic, first)
            .updateTurn(true) { it.copy(hints = 1) }
        assertTrue(single.practice!!.last)
        val story = Coach.begin(kid.copy(reading = single), Trail.READING, Topic.STORIES)
        val restored = Json.decodeFromString<Progress>(Json.encodeToString(story))
        assertEquals(regular.session, restored.session)
        assertEquals(spelling.practice, restored.practiceFor(Topic.SPELLING))
        assertEquals(first, practiceIdea(Trail.READING, restored).item)
        assertTrue(practiceIdea(Trail.READING, restored).resume)
        val resumed = Coach.begin(kid.copy(reading = restored), Trail.READING, first.topic, first)
        assertEquals(single.practice, resumed.practice)
        val done = Coach.finish(resumed, true)
        val after = Coach.next(kid.copy(reading = done), Trail.READING, true)
        assertNull(after.practiceFor(null))
        assertEquals(regular.session, after.session)
        assertEquals(story.practice, after.practiceFor(Topic.STORIES))
        val letters = Coach.begin(kid.copy(reading = after), Trail.READING, Topic.SPELLING)
        assertEquals(1, letters.practice!!.turn.letterCount)
        assertEquals(spelling.practice, letters.practice)
        val idea = practiceIdea(Trail.READING, letters)
        assertEquals(first, idea.item)
        assertTrue(idea.context.contains("hint"))
        assertTrue(idea.suggestion.contains("bed"))
    }

    @Test fun earlierSavesWithASubjectScoreAndAnOldTurnStillLoad() {
        val old = """{"steps":4,"momentum":-2,"records":{"TRACE:A":{"attempts":1,"last":1,"due":2}},
            "practice":{"length":4,"focus":"SPELLING","turn":{"item":{"kind":"BUILD","value":"cat"},
            "seed":31,"level":2,"review":false,"letterCount":1}}}"""
        val p = familyJson.decodeFromString<Progress>(old)
        assertEquals(4, p.steps)
        assertEquals(1, p.practice!!.turn.choiceVersion)
        assertEquals(1, p.practice.turn.letterCount)
        assertEquals(p, Coach.begin(beginner.copy(reading = p), Trail.READING, Topic.SPELLING))
        assertEquals("Revisit together", practiceIdea(Trail.READING, p).context)
    }

    @Test fun independentAndMixedPathsReachAllTopicsAtBothEndsOfTheAgeRange() {
        for (age in listOf(3, 6)) for (trail in Trail.entries) for (mixed in listOf(false, true)) {
            val bank = Curriculum.trail(trail)
            var kid = beginner.copy(age = age)
            val met = mutableMapOf<Kind, Int>()
            var i = 0
            while (kid.progress(trail).records.size < bank.size && i < bank.size * 3) {
                val session = Coach.begin(kid, trail).session!!
                val item = session.turn.item
                met.putIfAbsent(item.kind, i + 1)
                assertTrue(session.length in 4..5 && session.past.size < session.length)
                val support = when {
                    !mixed -> null
                    i % 29 == 8 -> Support.LATER
                    i % 11 == 2 -> Support.HINT
                    i % 13 == 5 -> Support.RETRY
                    else -> null
                }
                kid = kid.play(trail, support)
                i++
            }
            assertEquals(bank.size, kid.progress(trail).records.size)
            if (!mixed && trail == Trail.READING) {
                assertTrue(met.getValue(Kind.BLEND) <= 14)
                assertTrue(met.getValue(Kind.STORY) <= 60)
            }
            if (!mixed && trail == Trail.MATH) {
                assertTrue(met.getValue(Kind.ADD) <= 18)
                assertTrue(met.getValue(Kind.PROBLEM) <= 34)
            }
            println("age=$age $trail mixed=$mixed all ${bank.size} reached in $i turns, first appearances $met")
        }
    }

    @Test fun familyIdeasCoverEveryLessonAndGivePriorityToRecentSupport() {
        for (trail in Trail.entries) for (item in Curriculum.trail(trail)) {
            val p = Progress(records = mapOf(item.id to Record(attempts = 1, last = 7, lastSupport = Support.LATER)))
            val idea = practiceIdea(trail, p)
            assertEquals(item, idea.item)
            assertEquals("Saved for later", idea.context)
            assertTrue(idea.suggestion.length in 35..165)
            assertFalse(idea.suggestion.contains("null"))
            val practice = Coach.begin(beginner.update(trail, p), trail, item.topic, idea.item)
            assertEquals(item, practice.practice!!.turn.item)
            assertEquals(1, practice.practice.length)
        }
    }
}
