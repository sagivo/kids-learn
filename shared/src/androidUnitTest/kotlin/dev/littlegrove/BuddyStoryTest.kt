package dev.littlegrove

import dev.littlegrove.learn.*
import org.junit.Assert.*
import org.junit.Test
import java.io.File

class BuddyStoryTest {
    @Test fun everyStoryIsReachableInEachLanguage() {
        for (language in Language.entries) {
            val items = Curriculum.trail(Trail.READING, language) + Curriculum.math
            assertEquals(BuddyStory.entries.toSet(), items.mapNotNull { it.buddyStory }.toSet())
            for (item in items.filter { it.kind == Kind.PROBLEM }) {
                val expected = if (item.problem.operation == Kind.ADD) BuddyStory.BALLS else BuddyStory.LEAVES
                assertEquals(item.id, expected, item.buddyStory)
            }
        }
        assertEquals(BuddyStory.PATH, Exercise(Kind.TRACE, "1").buddyStory)
        assertEquals(BuddyStory.TILES, Exercise(Kind.BUILD, "cat").buddyStory)
        assertNull(Exercise(Kind.MATCH, "A").buddyStory)
    }

    @Test fun offerExamplesWithoutGivingAwayIndependentAnswers() {
        val intro = Turn(Exercise(Kind.TRACE, "A"), 1, 0, review = false)
        assertEquals(BuddyStory.PATH, intro.offeredStory)
        for (turn in listOf(
            intro.copy(review = true),
            intro.copy(item = Exercise(Kind.PROBLEM, "play")),
            intro.copy(item = Exercise(Kind.BUILD, "cat")),
            intro.copy(item = Exercise(Kind.GAP, "דג:0", Language.HE)),
            intro.copy(item = Exercise(Kind.BLEND, "кот", Language.RU)),
            intro.copy(item = Exercise(Kind.ADD, "1:2")),
        )) {
            assertNull(turn.offeredStory)
            assertNotNull(turn.copy(misses = 1).offeredStory)
            assertNotNull(turn.copy(hints = 1).offeredStory)
            assertNotNull(turn.copy(solved = true).offeredStory)
        }
        for (lang in Language.entries) {
            val items = Curriculum.trail(Trail.READING, lang) + Curriculum.math
            assertEquals(BuddyStory.entries.toSet(), items.mapNotNull { intro.copy(item = it).offeredStory }.toSet())
        }
    }

    @Test fun moviesHaveLocalizedCaptionsAndStillFrames() {
        val assets = File("src/commonMain/assets")
        val expected = mutableSetOf<String>()
        for (story in BuddyStory.entries) {
            assertEquals(3, story.scenes.size)
            assertTrue(story.scenes.size * BuddyStory.SCENE_MS <= 12000)
            for (lang in Language.entries) {
                assertTrue(expected.add(story.movie(lang)))
                val script = when (lang) {
                    Language.EN -> Regex("[A-Za-z]")
                    Language.HE -> Regex("[א-ת]")
                    Language.RU -> Regex("[а-яА-Я]")
                }
                story.scenes.forEachIndexed { i, line ->
                    assertTrue(script.containsMatchIn(line.caption(lang)))
                    expected.add(story.still(lang, i))
                }
            }
        }
        val files = File(assets, "movies").listFiles()!!.filterNot { it.isHidden }
        assertEquals(expected, files.map { it.relativeTo(assets).invariantSeparatorsPath }.toSet())
        files.forEach { assertTrue(it.name, it.length() > 1000) }
    }
}
