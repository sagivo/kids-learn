package dev.littlegrove

import dev.littlegrove.learn.*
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

    @Test fun everyActivityHasLocalizedGuidanceWithoutChangingTheLesson() {
        for (lang in translations) {
            val script = if (lang == Language.HE) Regex("[א-ת]") else Regex("[а-яА-Я]")
            fun check(text: String) = assertTrue(text, script.containsMatchIn(text))
            for (topic in Topic.entries) check(lang.title(topic))
            for (item in Curriculum.reading + Curriculum.math) {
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
                val turn = Turn(item, 1, 3, false, choiceVersion = 2).prepareAnswer()
                for (option in turn.options().filter { it != turn.answer }) {
                    val correction = requireNotNull(turn.correction(option, lang))
                    check(correction.instruction)
                    assertEquals(turn.correction(option)?.audio, correction.audio)
                }
            }
            for (picture in File("src/main/res/drawable-nodpi").listFiles()!!.filter { it.name.startsWith("pic_") }) {
                check(lang.picture(picture.nameWithoutExtension.removePrefix("pic_").replace('_', '-')))
            }
        }
    }

    @Test fun everyPromptCanUseAnOfflineVoiceButEnglishPhonicsAndPassagesStayRecorded() {
        for (clip in File("src/main/assets/voice").listFiles()!!) {
            val key = clip.nameWithoutExtension
            assertNull(Language.EN.narration(key))
            for (lang in translations) {
                val recording = key.startsWith("word_") || key.startsWith("name_") ||
                    (key.startsWith("story_") && key != "story_left")
                assertEquals(key, recording, lang.narration(key).isNullOrBlank())
            }
        }
        for (lang in translations) for (c in 'a'..'z') {
            assertNull(lang.narration("@$c"))
            assertEquals("name_$c", letterNameAfter("trace_$c"))
            assertEquals("name_$c", letterNameAfter("write_$c"))
        }
        assertNull(letterNameAfter("write_10"))
    }

    @Test fun countsUseTheRightNounForm() {
        assertEquals("1 яблоко", Language.RU.apples(1))
        assertEquals("4 яблока", Language.RU.apples(4))
        assertEquals("5 яблок", Language.RU.apples(5))
        assertEquals("0 яблок", Language.RU.apples(0))
        assertEquals("תפוח אחד", Language.HE.apples(1))
        assertEquals("2 תפוחים", Language.HE.apples(2))
    }
}
