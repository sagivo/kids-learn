package dev.littlegrove

import dev.littlegrove.games.*
import dev.littlegrove.learn.Buddy
import dev.littlegrove.learn.Language
import dev.littlegrove.learn.recordings
import dev.littlegrove.learn.Point
import dev.littlegrove.learn.picture
import org.junit.Assert.*
import org.junit.Test
import java.io.File
import kotlin.random.Random

class GamesTest {
    @Test fun allBoardsCanBeCompletedWithHintsWithoutChangingSolvedBoards() {
        for (age in 3..6) for (game in Game.entries) repeat(100) { seed ->
            var board = game.round(age, Random(seed))
            assertFalse(board.solved)
            assertEquals(board, board.tap(-1))
            assertEquals(board, board.tap(1000))
            var moves = 0
            while (!board.solved) {
                assertTrue("$game $age $seed", ++moves <= 16)
                val next = board.hint().first()
                board = board.tap(next)
                if (board is Drawing && board.hint().isEmpty()) board = board.finish()
            }
            assertTrue(board.hint().isEmpty())
            assertEquals(board, board.tap(0))
        }
    }

    @Test fun drawingIsOpenEndedAndKeepsUndoAndClearLocalToEachSheet() {
        for (age in 3..6) {
            val start = Game.DRAWING.round(age) as Drawing
            assertEquals(age * 2, start.colorCount)
            assertFalse(start.finish().solved)
            if (age < 6) assertEquals(start, start.choose(Paint.SKY))
            val red = start.tap(0)
            assertEquals(red, red.tap(0))
            val blue = red.choose(Paint.BLUE).tap(0)
            assertEquals(Paint.BLUE, blue.picture.fills[0])
            assertEquals(red.picture, blue.undo().picture)
            val blank = blue.open(Sheet.BLANK)
            assertFalse(blank.canUndo)
            assertEquals(blank, blank.tap(0))
            assertEquals(blank, blank.draw(emptyList()))
            assertEquals(blank, blank.draw(listOf(Point(Float.NaN, 30f))))
            val dot = blank.draw(listOf(Point(20f, 30f)))
            val marks = dot.draw(listOf(Point(0f, 0f), Point(80f, 100f)))
            assertEquals(Paint.BLUE, marks.picture.strokes.last().paint)
            assertTrue(marks.clear().picture.empty)
            assertEquals(marks, marks.clear().undo())
            assertEquals(dot, marks.undo())
            assertEquals(blue.picture, marks.open(start.sheet).picture)
            assertEquals(marks, marks.open(start.sheet).open(Sheet.BLANK))
            val done = marks.finish()
            assertTrue(done.solved)
            assertEquals(done, done.clear().undo().open(Sheet.FISH).choose(Paint.GREEN).draw(listOf(Point(8f, 9f))))
        }
    }

    @Test fun coloringEveryRegionIsOptionalAndUndoNeverDropsOlderMarks() {
        for (sheet in Sheet.entries - Sheet.BLANK) {
            var drawing = Drawing(6, sheet)
            for (index in sheet.areas.indices) {
                assertEquals(setOf(index), drawing.hint())
                drawing = drawing.tap(index)
                assertTrue(drawing.finish().solved)
            }
            assertTrue(drawing.hint().isEmpty())
            assertFalse(drawing.solved)
            repeat(50) { drawing = drawing.draw(listOf(Point(it.toFloat(), 50f))) }
            repeat(40) { drawing = drawing.undo() }
            assertFalse(drawing.canUndo)
            assertEquals(10, drawing.picture.strokes.size)
        }
    }

    @Test fun memoryMismatchesWaitForAnotherChoiceAndPairsStayVisible() {
        val memory = Memory(listOf("cat", "sun", "sun", "cat"))
        val first = memory.tap(1)
        assertEquals(first, first.tap(1))
        val different = first.tap(3)
        assertTrue(different.matched.isEmpty())
        assertEquals(listOf(1, 3), different.open)
        assertEquals(listOf(3), different.tap(3).open)
        val match = different.tap(0).tap(3)
        assertEquals(setOf(0, 3), match.matched)
        assertEquals(match, match.tap(0))
        assertTrue(match.tap(2).tap(1).solved)
        for (age in 3..6) {
            val board = Game.MEMORY.round(age) as Memory
            assertEquals(listOf(4, 6, 8, 12)[age - 3], board.cards.size)
            assertTrue(board.cards.groupingBy { it }.eachCount().values.all { it == 2 })
        }
    }

    @Test fun puzzleKeepsPlacedPiecesAndAllowsDeselecting() {
        for (age in 3..6) {
            val board = Game.PUZZLE.round(age) as Puzzle
            assertEquals(listOf(4, 4, 6, 9)[age - 3], board.tiles.size)
            assertEquals(board.tiles.indices.toList(), board.tiles.sorted())
            val fixed = board.tiles.indices.filter { board.tiles[it] == it }
            assertEquals(if (age == 3) 1 else 0, fixed.size)
            fixed.forEach { assertEquals(board, board.tap(it)) }
            val first = board.hint().single()
            assertEquals(board, board.tap(first).tap(first))
            val moved = board.tap(first).tap(board.tiles[first])
            assertEquals(board.tiles[first], moved.tiles[board.tiles[first]])
        }
    }

    @Test fun patternRequiresTheEntireExtensionAndPreservesChoicesOnRetry() {
        for (age in 3..6) repeat(16) {
            var board = Game.PATTERN.round(age) as Pattern
            val options = board.options
            assertTrue(board.motif.toSet().size >= 2)
            assertEquals(options.distinct(), options)
            repeat(board.missing) { i ->
                val next = board.motif[i % board.motif.size]
                val retry = options.indexOfFirst { it != next }
                val miss = board.tap(retry)
                assertEquals(board.copy(retry = retry), miss)
                board = miss.tap(options.indexOf(next))
                assertNull(board.retry)
                assertEquals(i + 1, board.filled)
            }
            assertTrue(board.solved)
        }
    }

    @Test fun exactlyOneChoiceMatchesEachRuleEvenWhenTheOtherAttributeConflicts() {
        for (age in 3..6) repeat(50) {
            var board = Game.RULES.round(age) as RuleMatch
            assertEquals(age, board.turns.size)
            assertTrue(board.turns.zipWithNext().all { (a, b) -> a.sample != b.sample })
            val changes = board.turns.zipWithNext().count { (a, b) -> a.byShape != b.byShape }
            assertEquals(listOf(0, 1, 2, 4)[age - 3], changes)
            for (match in board.turns) {
                assertEquals(match, board.current)
                val right = match.options.single { match.matches(it) }
                if (age > 3) assertFalse(match.copy(byShape = !match.byShape).matches(right))
                val wrong = match.options.indexOfFirst { !match.matches(it) }
                assertEquals(board.copy(retry = wrong), board.tap(wrong))
                board = board.tap(match.options.indexOf(right))
            }
            assertTrue(board.solved)
        }
    }

    @Test fun gameInstructionsAreLocalizedAndUseBundledPicturesAndCues() {
        val cues = mutableSetOf("game_break", "game_home", "game_pick")
        val pictures = mutableSetOf<String>()
        for (game in Game.entries) for (age in 3..6) repeat(12) {
            val board = game.round(age)
            cues += game.activity
            cues += board.cue
            when (board) {
                is Memory -> pictures += board.cards
                is Pattern -> pictures += board.options
                is RuleMatch -> board.turns.forEachIndexed { i, _ -> cues += board.copy(step = i).cue }
                is Drawing, is Puzzle -> Unit
            }
            for (lang in Language.entries) {
                assertTrue(lang.gameName(game).isNotBlank())
                assertTrue(lang.direction(board).isNotBlank())
                assertTrue(lang.challenge(game, age).isNotBlank())
                assertTrue(lang.offscreen(game).isNotBlank())
            }
        }
        for (lang in Language.entries) {
            for (cue in cues + "yes") {
                val recordings = Buddy.entries.map { lang.recordings(cue, it).single() }
                assertEquals("$lang: $cue", Buddy.entries.size, recordings.distinct().size)
                for (path in recordings) assertTrue(path, File("src/commonMain/assets", path).length() > 1000)
            }
            for (picture in pictures) {
                assertTrue(lang.picture(picture).isNotBlank())
                assertTrue(File("src/commonMain/composeResources/drawable/pic_$picture.png").exists())
            }
        }
    }
}
