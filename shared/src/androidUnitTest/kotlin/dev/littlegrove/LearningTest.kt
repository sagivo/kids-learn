package dev.littlegrove

import dev.littlegrove.learn.*
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test
import java.io.File

class LearningTest {
    private val child = Child("unique", "Sam", 4, Buddy.Pip)

    private fun Child.play(trail: Trail, support: Boolean = false, focus: Topic? = null): Child {
        val p = Coach.begin(this, trail, focus)
        val focused = focus != null
        val attempted = if (support) p.updateTurn(focused) { it.copy(hints = 1) } else p
        val task = attempted.active(focused)!!.turn.item
        val solved = if (task.spelled) {
            val ready = attempted.updateTurn(focused) { it.prepareAnswer() }
            task.symbols.fold(ready) { current, letter -> Coach.placeLetter(current, focused, letter) }
        } else Coach.finish(attempted.updateTurn(focused) { it.prepareAnswer() }, focused)
        assertTrue(solved.active(focused)!!.turn.solved)
        assertEquals(solved, Coach.finish(solved, focused))
        return update(trail, Coach.next(update(trail, solved), trail, focused))
    }

    @Test fun completeCurriculumIsReachableWithAppropriateAlternatives() {
        for (trail in Trail.entries) {
            val bank = Curriculum.trail(trail)
            assertEquals(bank.size, bank.distinctBy { it.id }.size)
            var player = child
            repeat(bank.size * 3) {
                val turn = Coach.begin(player, trail).session!!.turn
                if (turn.item.kind !in setOf(Kind.TRACE, Kind.COPY, Kind.MAKE, Kind.BUILD, Kind.HEART)) {
                    val options = turn.options()
                    assertTrue(turn.item.label, options.size in 2..4)
                    assertEquals(options.distinct(), options)
                    assertEquals(1, options.count { it == turn.answer })
                }
                if (turn.item.kind in setOf(Kind.BLEND, Kind.GAP, Kind.BUILD, Kind.SWAP, Kind.HEART)) {
                    assertTrue(turn.item.symbols.map { it.uppercase() }.all {
                        player.reading.records.getValue("SOUND:$it").strength > 0 &&
                            (it in digraphs || player.reading.records.getValue("MATCH:$it").strength > 0)
                    })
                }
                if (turn.item.kind in setOf(Kind.BUILD, Kind.GAP, Kind.SWAP)) {
                    assertTrue(player.reading.records.getValue("BLEND:${turn.item.word}").strength > 0)
                }
                if (turn.item.kind == Kind.SWAP) assertTrue(player.reading.records.getValue("BLEND:${turn.item.from}").strength > 0)
                if (turn.item.kind == Kind.STORY) {
                    val words = turn.item.story.words.map { word -> word.filter(Char::isLetter).lowercase() }
                    assertTrue(words.filter { it in trickyWords }.all { player.reading.records.getValue("HEART:$it").strength > 0 })
                }
                if (turn.item.kind in setOf(Kind.ADD, Kind.SUBTRACT, Kind.PROBLEM)) {
                    for (n in listOf(turn.item.a, turn.item.b, turn.item.result)) {
                        assertTrue(player.math.records.getValue("COUNT:$n").strength > 0)
                    }
                    if (turn.item.kind == Kind.PROBLEM) {
                        assertTrue(player.math.records.getValue(turn.item.problem.fact.id).strength > 0)
                    }
                }
                if (turn.item.kind in setOf(Kind.BEFORE, Kind.AFTER, Kind.PART)) {
                    val quantities = if (turn.item.kind == Kind.PART) listOf(turn.item.a, turn.item.b, turn.item.total)
                        else listOf(turn.item.a, turn.item.result)
                    assertTrue(quantities.all { player.math.records.getValue("COUNT:$it").strength > 0 })
                }
                player = player.play(trail)
            }
            assertEquals(bank.map { it.id }.toSet(), player.progress(trail).records.keys)
        }
    }

    @Test fun earlyTasksAndAgeAppropriateLengths() {
        val firstSessions = mapOf(
            Trail.READING to listOf("TRACE:A", "SOUND:A", "HEAR:sun", "MATCH:A"),
            Trail.MATH to listOf("TRACE:1", "NUMBER:1", "TRACE:2", "COUNT:2"),
        )
        for ((trail, expected) in firstSessions) {
            val p = Coach.begin(child, trail)
            assertEquals(4, p.session!!.length)
            assertEquals(5, Coach.begin(child.copy(age = 6), trail).session!!.length)
            var player = child
            for (id in expected) {
                assertEquals(id, Coach.begin(player, trail).session!!.turn.item.id)
                player = player.play(trail)
            }
            assertNull(player.progress(trail).session)
        }
    }

    @Test fun assistanceSchedulesEasierPracticeAndDoesNotGiveIndependentCredit() {
        val r = Trail.READING
        val afterHelp = child.play(r, support = true)
        val missed = afterHelp.reading.records.getValue("TRACE:A")
        assertEquals(0, missed.independent)
        assertEquals("SOUND:A", afterHelp.reading.session!!.turn.item.id)
        val afterSound = afterHelp.play(r).reading.session!!.turn
        assertEquals("TRACE:A", afterSound.item.id)
        assertEquals(0, afterSound.level)
        // Two successes in other activities shouldn't make this first match harder.
        assertEquals(0, child.play(r).play(r).reading.session!!.turn.level)
    }

    @Test fun deferredTurnReturnsWithoutIndependentCredit() {
        val p = Coach.begin(child, Trail.MATH)
        val later = Coach.finish(p, false, deferred = true)
        val record = later.records.getValue("TRACE:1")
        assertEquals(0, record.independent)
        assertTrue(record.due > later.steps)
        val next = Coach.next(child.copy(math = later), Trail.MATH, false)
        assertEquals("NUMBER:1", next.session!!.turn.item.id)
        assertEquals(next, Coach.next(child.copy(math = next), Trail.MATH, false))
    }

    @Test fun adultPracticeCannotBypassRegularPrerequisites() {
        val advanced = Progress(
            records = mapOf("STORY:nap" to Record(attempts = 1), "BUILD:cat" to Record(attempts = 1)),
            steps = 2,
        )
        assertEquals("TRACE:A", Coach.recommend(Trail.READING, advanced).id)
        assertEquals("STORY:nap", Coach.recommend(Trail.READING, advanced, Topic.STORIES).id)
        assertEquals("BUILD:cat", Coach.recommend(Trail.READING, advanced, Topic.SPELLING).id)
    }

    @Test fun allSymbolsAndWordFamiliesHaveSeparateTasks() {
        val numbers = (0..10).map { "$it" }.toSet()
        val letters = ('A'..'Z').map { "$it" }.toSet()
        fun bank(trail: Trail, kind: Kind) = Curriculum.trail(trail).filter { it.kind == kind }.map { it.value }.toSet()
        for (kind in listOf(Kind.TRACE, Kind.COPY, Kind.MATCH)) assertEquals(letters, bank(Trail.READING, kind))
        assertEquals(letters + digraphs.keys, bank(Trail.READING, Kind.SOUND))
        assertEquals(trickyWords.keys, bank(Trail.READING, Kind.HEART))
        assertEquals(listeningWords.toSet(), bank(Trail.READING, Kind.HEAR))
        for (kind in listOf(Kind.TRACE, Kind.COPY, Kind.NUMBER, Kind.COUNT, Kind.MAKE)) {
            assertEquals(numbers, bank(Trail.MATH, kind))
        }
        assertEquals(pictures.keys, bank(Trail.READING, Kind.BLEND))
        assertEquals(pictures.keys, bank(Trail.READING, Kind.BUILD))
        assertEquals(stories.keys, bank(Trail.READING, Kind.STORY))
        for (story in stories.values) {
            assertNotEquals(story.answer, story.other)
            assertTrue(story.answer in pictures && story.other in pictures)
        }
    }

    @Test fun soundAlternativesNeverIncludeBothSpellingsForHardK() {
        for (item in Curriculum.topic(Topic.SOUNDS)) {
            for (seed in 0..50) {
                val options = Turn(item, seed, 3, true).options()
                assertEquals(4, options.size)
                if (item.value == "K" || item.value == "C") assertFalse(options.containsAll(listOf("C", "K")))
            }
        }
    }

    @Test fun parentPracticeLeavesTheRegularSessionAndOtherChildIntact() {
        val one = child.play(Trail.READING)
        val two = child.copy(id = "other").play(Trail.MATH)
        val practiced = one.play(Trail.READING, focus = Topic.WORDS)
        assertEquals(one.reading.session, practiced.reading.session)
        assertEquals(Kind.BLEND, practiced.reading.practice!!.turn.item.kind)
        val family = Family(listOf(practiced, two))
        val roundTrip = Json.decodeFromString<Family>(Json.encodeToString(family))
        assertEquals(family, roundTrip)
        assertEquals(Progress(), roundTrip.kids[0].math)
        assertEquals(Progress(), roundTrip.kids[1].reading)
    }

    @Test fun allPicturesAndSpeechExamplesArePackaged() {
        val base = File("src/commonMain")
        fun clip(key: String) = assertTrue(key, File(base, "assets/voice/$key.ogg").length() > 1000)
        for ((key, value) in examples) {
            assertTrue(File(base, "assets/phoneme/${key.lowercase()}.wav").length() > 1000)
            clip("name_${key.lowercase()}")
            clip("word_$value")
        }
        for (k in examples.keys.map { it.lowercase() } + (0..10).map { "$it" }) {
            clip("trace_$k"); clip("write_$k")
        }
        for (n in 0..10) {
            clip("n$n"); clip("find_$n"); clip("make_$n"); clip("take_$n"); clip("meet_$n")
        }
        for ((pair, value) in digraphs) {
            clip("${pair.lowercase()}_pair")
            clip("word_$value")
            assertTrue(File(base, "${soundClip(pair.lowercase()).replace("@", "assets/phoneme/")}.wav").length() > 1000)
        }
        for (word in pictures.keys + "am") clip("slow_$word")
        for (word in trickyWords.keys) clip("word_$word")
        for (key in listOf("hear", "this_says", "swap", "swap_find", "letters_sound", "end_sound", "tricky", "spell", "rest_spell")) clip(key)
        for (key in listOf("build", "tiles", "next_tile", "bulb", "fix_lines", "put_back", "pick_more", "more_than", "less_than",
            "gap_0", "gap_1", "gap_2", "match", "pair")) clip(key)
        for ((key, story) in stories) {
            clip("ask_$key"); clip("story_$key")
            for (word in "${story.first} ${story.second}".split(" ")) clip(wordClip(word))
        }
        for (key in listOf("join_touch", "story_left", "operation", "more_join", "some_leave", "count_objects",
            "start_at", "fill_hint", "need_more", "too_many", "added", "add_model", "remove_model",
            "nothing_left", "check_now", "try_it", "clock", "new_dot")) clip(key)
        for (n in 0..9) clip("after_$n")
        for (n in 1..10) {
            clip("before_$n"); clip("remove_$n")
            if (n > 1) clip("fill_$n")
        }
        for (key in numberStories.keys) clip("problem_$key")
        for (picture in pictures.keys + pictures.values.flatten() + examples.values + digraphs.values + numberStories.values.map { it.picture }) {
            clip("word_$picture")
            assertTrue(picture, File(base, "composeResources/drawable/pic_${picture.replace('-', '_')}.png").exists())
        }
    }
}
