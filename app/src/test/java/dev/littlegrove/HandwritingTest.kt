package dev.littlegrove

import dev.littlegrove.learn.*
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test

class HandwritingTest {
    private val original = ('A'..'Z').map { "$it" } + (0..10).map { "$it" }
    private val all = original + "אבגדהוזחטיכךלמםנןסעפףצץקרשתАБВГДЕЁЖЗИЙКЛМНОПРСТУФХЦЧШЩЪЫЬЭЮЯ".map { "$it" }

    @Test fun everyGuidedShapeCanBeDrawnWithLiftsAndSparseTouchEvents() {
        for (symbol in all) {
            val glyph = Handwriting[symbol]
            val guide = Guide(glyph, 8f)
            for ((i, line) in glyph.withIndex()) {
                assertTrue(symbol, guide.down(line.first()))
                for (j in line.indices step 5) {
                    if (j > line.size / 3 && j < line.size / 2) {
                        guide.lift()
                        assertTrue(guide.down(guide.dot))
                    }
                    guide.move(line[j])
                }
                guide.move(line.last())
                guide.lift()
                assertEquals(symbol, i + 1, guide.stroke)
            }
            assertTrue(symbol, guide.finished)
        }
    }

    @Test fun rejectsShortcutsAndTaps() {
        val guide = Guide(Handwriting["O"], 10f)
        assertFalse(guide.down(Point(50f, 88f)))
        assertTrue(guide.down(guide.dot))
        guide.move(Point(50f, 88f))
        guide.move(Point(50f, 12f))
        assertFalse(guide.finished)
        assertTrue(guide.index < 5)
        val a = Guide(Handwriting["A"], 10f)
        a.down(a.dot)
        a.move(Point(82f, 88f))
        assertEquals(0, a.stroke)
    }

    @Test fun tracedPortionSurvivesReloadWithoutSavingFingerCoordinates() {
        val strokes = Handwriting["A"]
        val guide = Guide(strokes, 10f)
        guide.down(strokes[0].first())
        guide.move(strokes[0].last())
        guide.lift()
        guide.down(strokes[1].first())
        guide.move(strokes[1][strokes[1].size / 2])
        guide.lift()
        val turn = Turn(Exercise(Kind.TRACE, "A"), 87, 1, false, trace = guide.position)
        val saved = Json.encodeToString(turn)
        val resumed = Guide(strokes, 10f, Json.decodeFromString<Turn>(saved).trace)
        assertEquals(1, resumed.stroke)
        assertEquals(guide.dot, resumed.dot)
        assertTrue(resumed.down(guide.dot))
        resumed.move(strokes[1].last())
        assertEquals(2, resumed.stroke)
        assertFalse(resumed.finished)
    }

    @Test fun copyAllowsSmallHandsToChangePositionSizeAndStrokeOrder() {
        for (symbol in all) {
            val glyph = Handwriting[symbol]
            val copy = glyph.reversed().map { stroke ->
                stroke.reversed().map { Point(it.x * .6f + 12f, it.y * .72f + 8f) }
            }
            assertTrue(symbol, matchesCopy(glyph, copy, 6))
        }
    }

    @Test fun copyAllowsWobbleAndACrossbarOnTheMiddleRule() {
        for (symbol in all) {
            val glyph = Handwriting[symbol]
            val wave = glyph.map { stroke ->
                stroke.mapIndexed { index, p ->
                    Point(p.x + 2.5f * kotlin.math.sin(index * .16f), p.y + 2f * kotlin.math.cos(index * .2f))
                }
            }
            assertTrue(symbol, matchesCopy(glyph, wave, 6))
        }
        val a = Handwriting["A"]
        for (height in listOf(50f, 60f)) {
            val ink = a.take(2) + listOf(listOf(Point(30f, height), Point(70f, height)))
            assertTrue(matchesCopy(a, ink, 5))
        }
    }

    @Test fun aClearCopyOfAnotherSymbolIsNotCredited() {
        for (target in original) for (other in original) {
            // A handwritten zero and a capital O can have identical contours.
            if (target == other || (target in "O0" && other in "O0")) continue
            assertFalse("$other for $target", matchesCopy(Handwriting[target], Handwriting[other], 3))
        }
    }

    @Test fun copyIsMoreThanPresenceOfInk() {
        val glyph = Handwriting["A"]
        assertFalse(matchesCopy(glyph, emptyList(), 3))
        assertFalse(matchesCopy(glyph, glyph.take(2), 3))
        assertFalse(matchesCopy(glyph, Handwriting["Z"], 3))
        assertFalse(matchesCopy(glyph, List(8) { glyph[0] } + glyph, 3))
        assertFalse(matchesCopy(Handwriting["1"], Handwriting["T"], 4))
    }
}
