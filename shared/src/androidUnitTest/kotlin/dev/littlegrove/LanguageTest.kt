package dev.littlegrove

import dev.littlegrove.learn.*
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test
import java.io.File

class LanguageTest {
    private val translations = listOf(Language.HE, Language.RU)

    @Test fun androidLanguageCodesAndFallback() {
        assertEquals(Language.HE, Language.from("he"))
        assertEquals(Language.HE, Language.from("iw"))
        assertEquals(Language.RU, Language.from("ru"))
        assertEquals(Language.EN, Language.from("en"))
        assertNull(Language.from("de"))
        assertNull(Language.from(null))
        assertEquals("\u206610 − 2 = ?\u2069", Language.HE.formula("10 − 2 = ?"))
        assertEquals("10 − 2 = ?", Language.RU.formula("10 − 2 = ?"))
    }

    @Test fun everyActivityUsesTheSelectedScript() {
        for (lang in translations) {
            val script = if (lang == Language.HE) Regex("[א-ת]") else Regex("[а-яА-Я]")
            fun check(text: String) {
                assertTrue(text, script.containsMatchIn(text))
                assertFalse(text, text.any { it in 'a'..'z' || it in 'A'..'Z' })
            }
            for (topic in Topic.entries) check(lang.title(topic))
            for (item in Curriculum.trail(Trail.READING, lang) + Curriculum.math) {
                val suggestion = item.suggestion(lang)
                check(suggestion)
                assertFalse(suggestion.contains("null"))
                when (item.kind) {
                    Kind.STORY -> {
                        assertEquals(item.story.first, lang.label(item))
                        assertTrue(suggestion.contains("${item.story.first} ${item.story.second}"))
                        check(lang.question(item.value))
                    }
                    Kind.PROBLEM -> {
                        val (first, second) = lang.problemText(item.value)
                        check(first)
                        check(second)
                        assertTrue(suggestion.contains("$first $second"))
                    }
                    Kind.ADD, Kind.SUBTRACT, Kind.PART -> assertEquals(lang.formula(item.label), lang.label(item))
                    else -> check(lang.label(item))
                }
                val turn = Turn(item, 1, 3, false, choiceVersion = 3).prepareAnswer()
                for (option in turn.options().filter { it != turn.answer }) {
                    val correction = requireNotNull(turn.correction(option, lang))
                    check(correction.instruction)
                    checkClips(lang, correction.audio)
                }
            }
            val pictures = File("src/commonMain/composeResources/drawable").listFiles()!!.map { it.nameWithoutExtension }
            for (word in lang.primer!!.words.values) {
                check(word.print)
                assertTrue(word.picture, "pic_${word.picture}" in pictures)
                assertEquals(word.spelling.length, word.letters.size)
                assertEquals(word.print, word.letters.joinToString(""))
            }
            (examples.values + dev.littlegrove.learn.pictures.keys).forEach { check(lang.picture(it)) }
        }
    }

    private fun checkClips(lang: Language, keys: List<String>) {
        for (key in keys) for (path in lang.recordings(key)) {
            assertTrue(path, path.startsWith("voice-${lang.tag}/") || path.startsWith("reading-${lang.tag}/"))
            assertTrue("$key: $path", File("src/commonMain/assets", path).length() > 1000)
        }
    }

    @Test fun everyGuidePromptIsBundledInTheSelectedLanguage() {
        val script = File("../tools/guide.tsv").readLines().drop(1).map { it.substringBefore('\t') }
        for (lang in translations) {
            checkClips(lang, script + listOf("home", "game_home", "blend", "join_sounds", "split_sounds", "next_tile", "match", "pair"))
            for (item in Curriculum.trail(Trail.READING, lang)) {
                val small = item.value.lowercase()
                val clips = when (item.kind) {
                    Kind.TRACE, Kind.COPY, Kind.MATCH, Kind.SOUND -> listOf(
                        "trace_$small", "write_$small", "name_$small", wordClip(item.example), item.exampleQuestion,
                    )
                    Kind.STORY -> item.story.words.map(::wordClip) + listOf("story_${item.value}", "ask_${item.value}")
                    Kind.GAP -> listOf("gap_${item.gapPosition}", wordClip(item.word))
                    Kind.BUILD, Kind.BLEND -> {
                        val example = Turn(item, 1, 0, false, modeling = true).wordExample!!
                        example.clips + item.symbols.map(item::letterClip) + item.blendClips
                    }
                    Kind.HEAR -> listOf("hear", wordClip(item.word)) + item.listenClips
                    Kind.SWAP -> listOf("this_says", "swap", "swap_find", "gap_${item.gapPosition}", wordClip(item.word), wordClip(item.from)) +
                        (item.symbols + item.fromLetters.map { it.filter(Char::isLetter) }).map(item::letterClip)
                    else -> error(item.id)
                }
                checkClips(lang, clips)
            }
        }
    }

    @Test fun switchingLanguagesKeepsSeparateLessonsAndPracticeButSharesMath() {
        val trail = Trail.READING
        var child = Child("id", "Alex", 4, Buddy.Pip)
        val english = Coach.begin(child, trail).updateTurn(false) { it.copy(trace = TracePosition(1, 0)) }
        child = child.update(trail, english).update(Trail.MATH, Coach.begin(child, Trail.MATH))
        val original = Json.encodeToString(child)
        assertFalse(original.contains("language"))
        child = Json.decodeFromString<Child>(original)
        for (lang in translations) {
            val start = Coach.begin(child, trail, lang = lang)
            assertEquals(lang.text("A", "א", "А"), start.session!!.turn.item.value)
            val next = Coach.next(child.update(trail, Coach.finish(start, false)), trail, false, lang = lang)
            child = child.update(trail, next)
            val spell = Coach.begin(child, trail, Topic.SPELLING, lang = lang).updateTurn(true) { it.copy(modeling = false) }
            child = child.update(trail, Coach.placeLetter(spell, true, spell.practice!!.turn.item.symbols.first()))
        }
        val saved = Json.decodeFromString<Child>(Json.encodeToString(child))
        assertEquals(english, Coach.begin(saved, trail))
        for (lang in translations) {
            val resumed = Coach.begin(saved, trail, Topic.SPELLING, lang = lang)
            assertEquals(1, resumed.steps)
            assertEquals(lang, resumed.session!!.turn.item.language)
            assertEquals(1, resumed.practice!!.turn.letterCount)
            assertEquals(lang, resumed.practice.turn.item.language)
            assertEquals(child.math, Coach.begin(saved, Trail.MATH, lang = lang))
        }
    }

    @Test fun completeNativeCurriculaAreReachableAndSolvable() {
        val trail = Trail.READING
        for (lang in translations) {
            val bank = Curriculum.trail(trail, lang)
            val alphabet = lang.text("", "אבגדהוזחטיכךלמםנןסעפףצץקרשת", "АБВГДЕЁЖЗИЙКЛМНОПРСТУФХЦЧШЩЪЫЬЭЮЯ")
            for (kind in listOf(Kind.TRACE, Kind.COPY, Kind.SOUND)) {
                assertEquals(alphabet.toSet(), bank.filter { it.kind == kind }.map { it.value.single() }.toSet())
            }
            assertEquals(if (lang == Language.HE) 5 else 33, bank.count { it.kind == Kind.MATCH })
            assertEquals(16, bank.count { it.kind == Kind.STORY })
            assertEquals(20, bank.count { it.kind == Kind.BUILD })
            assertEquals(bank.size, bank.distinctBy { it.id }.size)
            var child = Child("id", "Alex", 5, Buddy.Pip)
            repeat(bank.size * 3) {
                val p = Coach.begin(child, trail, lang = lang)
                val turn = p.session!!.turn
                val item = turn.item
                assertEquals(lang, item.language)
                if (item.kind == Kind.SOUND) {
                    val index = when (item.examplePosition) { 0 -> 0; 1 -> 1; else -> item.example.lastIndex }
                    assertEquals(item.value, item.example[index].uppercase())
                }
                if (item.kind == Kind.BLEND) assertEquals(item.printedWord, item.blendParts.joinToString(""))
                val ready = p.updateTurn(false) { it.prepareAnswer() }
                val solved = if (item.kind == Kind.BUILD) {
                    assertTrue(turn.tiles().containsAll(item.symbols))
                    item.symbols.fold(ready) { state, c -> Coach.placeLetter(state, false, c) }
                } else {
                    if (item.kind != Kind.TRACE && item.kind != Kind.COPY) {
                        assertEquals(1, turn.options().count { it == turn.answer })
                        assertTrue(turn.options().distinct().size in 2..4)
                    }
                    Coach.finish(ready, false)
                }
                assertTrue(item.id, solved.session!!.turn.solved)
                child = child.update(trail, Coach.next(child.update(trail, solved), trail, false, lang = lang))
            }
            assertEquals(bank.map { it.id }.toSet(), child.progress(trail, lang).records.keys)
        }
    }

    @Test fun countsUseTheRightNounForm() {
        assertEquals("1 яблоко", Language.RU.apples(1))
        assertEquals("4 яблока", Language.RU.apples(4))
        assertEquals("5 яблок", Language.RU.apples(5))
        assertEquals("0 яблок", Language.RU.apples(0))
        assertEquals("תפוח אחד", Language.HE.apples(1))
        assertEquals("2 תפוחים", Language.HE.apples(2))
    }

    @Test fun spokenCluesAvoidAmbiguousSpellings() {
        val examples = listOf(
            Exercise(Kind.SOUND, "ע", Language.HE) to "א",
            Exercise(Kind.SOUND, "כ", Language.HE) to "ק",
            Exercise(Kind.GAP, "עט:1", Language.HE) to "ת",
            Exercise(Kind.GAP, "мак:2", Language.RU) to "Г",
            Exercise(Kind.GAP, "рыба:3", Language.RU) to "О",
        )
        for ((item, foil) in examples) repeat(64) { seed ->
            val turn = Turn(item, seed, 2, true, choiceVersion = 2)
            assertFalse(item.id, foil in turn.options())
            assertEquals(4, turn.options().size)
        }
    }
}
