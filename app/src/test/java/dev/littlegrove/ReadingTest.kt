package dev.littlegrove

import dev.littlegrove.learn.*
import org.junit.Assert.*
import org.junit.Test

class ReadingTest {
    private val lessons = Curriculum.reading
    private fun turn(item: Exercise, level: Int, seed: Int = 5) = Turn(item, seed, level, level > 1, choiceVersion = 3)

    @Test fun firstWordNeedsOnlyThreeLettersAndNoMotorPrerequisite() {
        val first = lessons.first { it.kind == Kind.BLEND }
        assertEquals("map", first.value)
        assertTrue(lessons.indexOf(first) < 14)
        val print = "AMP".flatMap { listOf("MATCH:$it", "SOUND:$it") }.associateWith { Record(strength = 2) }
        val earlier = lessons.takeWhile { it != first }.filter { it.kind == Kind.TRACE || it.kind == Kind.HEAR }
            .associate { it.id to Record(attempts = 1, strength = if (it.kind == Kind.HEAR) 2 else 0, due = 50) }
        val progress = Progress(records = earlier + print)
        assertEquals(first, Coach.recommend(Trail.READING, progress))
        for (kind in listOf(Kind.SOUND, Kind.MATCH)) {
            val once = progress.copy(records = progress.records + ("$kind:P" to Record(strength = 1)))
            assertNotEquals(first, Coach.recommend(Trail.READING, once))
        }
        assertNotEquals(first, Coach.recommend(Trail.READING, progress.copy(records = progress.records - "MATCH:P")))
    }

    @Test fun listeningAndTheFirstWordStartWithSoundsThatCanBeHeld() {
        assertTrue(listeningWords.take(5).all { it.first() in "aeioufhlmnrsvz" })
        assertEquals('m', lessons.first { it.kind == Kind.BLEND }.word.first())
        // Listening comes before the first letters are combined, never after.
        val heard = lessons.indexOfFirst { it.kind == Kind.HEAR }
        assertTrue(heard < lessons.indexOfFirst { it.kind == Kind.MATCH })
        assertTrue(lessons.indexOf(Exercise(Kind.HEAR, "map")) < lessons.indexOf(Exercise(Kind.BLEND, "map")))
        for (lang in Language.entries) for (item in Curriculum.topic(Topic.LISTENING, lang)) for (seed in 0..40) {
            for (level in 0..3) {
                val options = turn(item, level, seed).options()
                assertEquals(1, options.count { it == item.value })
                assertEquals(options, options.distinct())
                assertTrue(turn(item, level, seed).canAnswer)
            }
            // Every picture opens differently, or the question has two answers.
            if (lang != Language.EN) {
                val words = lang.primer!!.words
                val target = words.getValue(item.value).opening
                assertTrue(item.id, turn(item, 3, seed).options().filter { it != item.value }.none { words.getValue(it).opening == target })
            }
        }
        val hebrew = Language.HE.primer!!.words
        assertEquals(hebrew.getValue("כלב").opening, hebrew.getValue("קן").opening)
        val russian = Language.RU.primer!!.words
        assertEquals(russian.getValue("мак").opening, russian.getValue("мяч").opening)
        assertNotEquals(russian.getValue("сок").opening, russian.getValue("сыр").opening)
    }

    @Test fun theFirstLetterAloneIsNotEnoughToFindThePicture() {
        for (item in Curriculum.topic(Topic.WORDS)) {
            val first = item.symbols.first()
            val alike = pictures.getValue(item.word).filter { it.graphemes().first() == first }
            for (seed in 0..40) {
                val foil = turn(item, 0, seed).options().single { it != item.word }
                if (alike.isNotEmpty()) assertTrue("${item.word}: $foil", foil in alike)
            }
        }
        val covered = Curriculum.topic(Topic.WORDS).count { item ->
            pictures.getValue(item.word).any { it.graphemes().first() == item.symbols.first() }
        }
        assertTrue("$covered words have a picture with the same first sound", covered >= 36)
    }

    @Test fun oneLetterChangesBetweenTwoWordsTheChildCanRead() {
        for (lang in Language.entries) {
            val swaps = Curriculum.topic(Topic.CHANGING, lang)
            assertTrue(swaps.size >= 3)
            for (item in swaps) {
                val before = item.fromLetters.map { it.filter(Char::isLetter) }
                assertEquals(before.size, item.symbols.size)
                assertEquals(item.id, 1, before.indices.count { before[it] != item.symbols[it] })
                for (seed in 0..40) {
                    val choices = turn(item, 3, seed).options()
                    assertEquals(4, choices.distinct().size)
                    assertTrue(turn(item, 3, seed).answer in choices)
                    assertFalse("${item.id} offers the letter already there", before[item.gap].uppercase() in choices)
                }
            }
        }
        assertEquals(setOf(0, 1, 2), Curriculum.topic(Topic.CHANGING).map { it.gapPosition }.toSet())
    }

    @Test fun anExperiencedReaderFindsTheLetterBeforeChangingIt() {
        val item = Exercise(Kind.SWAP, "cap:map")
        val marked = turn(item, 1)
        assertFalse(marked.locating)
        assertTrue(marked.canAnswer)
        val searching = turn(item, 2)
        assertTrue(searching.locating)
        assertFalse(searching.canAnswer)
        val stuck = Progress(session = Session(4, searching))
        assertEquals(stuck, Coach.finish(stuck, false))
        val found = searching.locate(0)
        assertTrue(found.canAnswer && !found.supported)
        val missed = searching.locate(2)
        assertEquals(1, missed.misses)
        assertTrue("A miss marks the letter instead of asking again", missed.canAnswer)
        assertEquals(missed, missed.locate(1))
    }

    @Test fun twoLettersThatShareASoundStayTogether() {
        assertEquals(listOf("f", "i", "sh"), Exercise(Kind.BLEND, "fish").letters)
        assertEquals(listOf("ch", "i", "ck"), Exercise(Kind.BUILD, "chick").symbols)
        assertEquals(listOf("f", "r", "o", "g"), Exercise(Kind.BLEND, "frog").letters)
        assertEquals(listOf("@d", "@u", "@k"), Exercise(Kind.BLEND, "duck").blendClips)
        val built = Exercise(Kind.BUILD, "ship").let { item ->
            item.symbols.fold(Progress(session = Session(4, turn(item, 1)))) { p, tile -> Coach.placeLetter(p, false, tile) }
        }
        assertTrue(built.session!!.turn.solved)
        for (item in Curriculum.topic(Topic.SOUNDS).filter { it.value in digraphs }) for (seed in 0..40) {
            val choices = turn(item, 3, seed).options()
            assertEquals(4, choices.distinct().size)
            // c, k and ck can all make the sound at the end of "duck".
            if (item.value == "CK") assertTrue(choices.none { it == "C" || it == "K" })
        }
        // A pair waits for the letters it is made from.
        val alphabet = ('A'..'Z').flatMap { listOf("SOUND:$it", "MATCH:$it") }.associateWith { Record(1, 1, 2, 900) }
        val start = Progress(records = lessons.filter { it.topic != Topic.SOUNDS }.associate { it.id to Record(1, 1, 2, 900) } + alphabet)
        assertEquals("SOUND:SH", Coach.recommend(Trail.READING, start).id)
        val withoutH = start.copy(records = start.records + ("SOUND:H" to Record(1, 0, 0, 900)))
        assertNotEquals("SOUND:SH", Coach.recommend(Trail.READING, withoutH).id)
    }

    @Test fun trickyWordsAreIntroducedSpelledAndNeededInAStory() {
        val used = stories.values.flatMap { it.words }.map { it.filter(Char::isLetter).lowercase() }.toSet()
        for ((word, part) in trickyWords) {
            assertTrue("$word never appears in a story", word in used)
            assertTrue(part.first >= 0 && part.last < word.length)
            val item = Exercise(Kind.HEART, word)
            assertEquals(word.map { "$it" }, item.symbols)
            assertEquals(word.toSet().size, word.length)
            assertTrue(item.symbols.map(item::letterClip).all { it.startsWith("name_") })
        }
        val child = Child("reader", "Sam", 5, Buddy.Pip)
        val first = Coach.begin(child, Trail.READING, Topic.TRICKY)
        assertTrue(first.practice!!.turn.modeling)
        assertFalse(Coach.finish(first, true).practice!!.turn.solved)
        val known = lessons.filter { it.id != "HEART:the" && it.id != "STORY:log" }.associate { it.id to Record(1, 1, 3, 900) }
        assertEquals("HEART:the", Coach.recommend(Trail.READING, Progress(records = known)).id)
        val learned = known + ("HEART:the" to Record(1, 1, 1, 900))
        assertEquals("STORY:log", Coach.recommend(Trail.READING, Progress(records = learned)).id)
    }

    @Test fun soundBoxesNeverAskForASilentLetterOrConfuseShortVowelsWithConsonants() {
        val exercises = Curriculum.topic(Topic.SEGMENTING)
        assertEquals("aeiou".toSet(), exercises.filter { it.gap == 1 }.map { it.word[1] }.toSet())
        for (item in exercises) {
            assertTrue(item.word in pictures)
            assertTrue(item.id, item.gap in item.symbols.indices)
            assertTrue(item.word.matches(Regex("(sh|ch|[b-df-hj-np-tv-z]{1,2})[aeiou](sh|ck|th|[b-df-hj-np-tv-wz]{1,2})")))
            assertFalse('x' in item.word)
            for (seed in 1..50) {
                val turn = Turn(item, seed, 3, false, choiceVersion = 3)
                val choices = turn.options()
                assertEquals(4, choices.distinct().size)
                assertEquals(item.symbols[item.gap].uppercase(), turn.answer)
                assertTrue(turn.answer in choices)
                assertTrue(choices.all { (it in "AEIOU") == (item.gapPosition == 1) })
                assertFalse(choices.count { it in listOf("C", "K", "CK") } > 1)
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
            // Everything in print is either sounded out or taught by heart.
            val plain = story.words.map { it.filter(Char::isLetter).lowercase() }.filter { it !in trickyWords }
            assertTrue(plain.toString(), plain.all { word -> word.graphemes().joinToString("") == word })
        }
    }

    @Test fun addedLetterTypesDoNotDisturbSavedRacks() {
        for (word in pictures.keys) {
            for (version in 1..3) {
                val turn = Turn(Exercise(Kind.BUILD, word), 64, 3, true, choiceVersion = version)
                assertTrue(turn.tiles().containsAll(turn.item.symbols))
                assertEquals(4, turn.tiles().distinct().size)
                assertEquals(turn.tiles(), turn.copy(letterCount = 1).tiles())
            }
        }
    }
}
