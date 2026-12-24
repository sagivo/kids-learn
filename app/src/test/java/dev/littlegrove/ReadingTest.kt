package dev.littlegrove

import dev.littlegrove.learn.*
import org.junit.Assert.*
import org.junit.Test

class ReadingTest {
    @Test fun firstWordNeedsOnlyThreeLettersAndNoMotorPrerequisite() {
        val first = Curriculum.reading.first { it.kind == Kind.BLEND }
        assertEquals("cat", first.value)
        assertTrue(Curriculum.reading.indexOf(first) < 12)
        val print = "ATC".flatMap { listOf("MATCH:$it", "SOUND:$it") }.associateWith { Record(strength = 2) }
        val earlier = Curriculum.reading.takeWhile { it != first }.filter { it.kind == Kind.TRACE }
            .associate { it.id to Record(attempts = 1, due = 50) }
        val progress = Progress(records = earlier + print)
        assertEquals(first, Coach.recommend(Trail.READING, progress))
        for (kind in listOf(Kind.SOUND, Kind.MATCH)) {
            val once = progress.copy(records = progress.records + ("$kind:C" to Record(strength = 1)))
            assertNotEquals(first, Coach.recommend(Trail.READING, once))
        }
        assertNotEquals(first, Coach.recommend(Trail.READING, progress.copy(records = progress.records - "MATCH:C")))
    }

    @Test fun soundBoxesNeverAskForASilentLetterOrConfuseShortVowelsWithConsonants() {
        val exercises = Curriculum.topic(Topic.SEGMENTING)
        assertEquals(setOf(0, 1, 2), exercises.map { it.gap }.toSet())
        assertEquals("aeiou".toSet(), exercises.filter { it.gap == 1 }.map { it.word[1] }.toSet())
        for (item in exercises) {
            assertTrue(item.word in pictures)
            assertTrue(item.word.matches(Regex("[b-df-hj-np-tv-z][aeiou][b-df-hj-np-tv-wz]")))
            assertFalse('x' in item.word)
            for (seed in 1..50) {
                val turn = Turn(item, seed, 3, false, choiceVersion = 2)
                val choices = turn.options()
                assertEquals(4, choices.distinct().size)
                assertEquals(item.word[item.gap].uppercase(), turn.answer)
                assertTrue(turn.answer in choices)
                assertTrue(choices.all { (it.single() in "AEIOU") == (item.gap == 1) })
                assertFalse(choices.containsAll(listOf("C", "K")))
                assertEquals(choices, turn.copy(hints = 2, misses = 1).options())
            }
        }
    }

    @Test fun everyStoryCanBeFollowedWordByWordAndHasTwoDistinctPictureAnswers() {
        assertEquals(stories.keys, Curriculum.topic(Topic.STORIES).map { it.value }.toSet())
        for ((key, story) in stories) {
            assertEquals("${story.first} ${story.second}", story.words.joinToString(" "))
            assertTrue(story.words.map(::wordClip).all { it.matches(Regex("word_[a-z]+")) })
            val turn = Turn(Exercise(Kind.STORY, key), 14, 0, false)
            assertEquals(setOf(story.answer, story.other), turn.options().toSet())
            assertTrue(story.words.map(::wordClip).contains(wordClip(story.answer)))
        }
    }

    @Test fun addedLetterTypesDoNotDisturbSavedRacks() {
        for (word in pictures.keys) {
            for (version in 1..2) {
                val turn = Turn(Exercise(Kind.BUILD, word), 64, 3, true, choiceVersion = version)
                assertTrue(turn.tiles().containsAll(word.toList()))
                assertEquals(4, turn.tiles().distinct().size)
                assertEquals(turn.tiles(), turn.copy(letterCount = 1).tiles())
            }
        }
    }
}
