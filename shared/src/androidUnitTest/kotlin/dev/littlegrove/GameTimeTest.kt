package dev.littlegrove

import dev.littlegrove.games.*
import dev.littlegrove.learn.Buddy
import dev.littlegrove.learn.Child
import dev.littlegrove.learn.Family
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test
import java.time.ZonedDateTime
import kotlinx.datetime.TimeZone
import kotlin.time.toKotlinInstant

private fun ZonedDateTime.day() = localDay(toInstant().toKotlinInstant(), TimeZone.of(zone.id))

class GameTimeTest {
    private val now = ZonedDateTime.parse("2026-11-12T17:05:00+02:00[Asia/Jerusalem]")
    private val day = now.toLocalDate().toEpochDay()
    private val memory = Game.MEMORY
    private val puzzle = Game.PUZZLE
    private val child = Child(
        "a", "Mia", 4, Buddy.Pip, games = mapOf(
            memory to GameSettings(true, 1),
            puzzle to GameSettings(true, 8, 5),
        ),
    )

    @Test fun olderAndNewProfilesNeedPermissionBeforePlaying() {
        val old = """{"kids":[{"id":"a","name":"Mia","age":4,"buddy":"Pip"}]}"""
        val original = Json.decodeFromString<Family>(old).kids.single()
        assertEquals(Child("a", "Mia", 4, Buddy.Pip), original)
        for (game in Game.entries) {
            assertFalse(original.settings(game).enabled)
            assertEquals(0L, PlayWindow(original, game, now.day(), 0).left(0))
        }
    }

    @Test fun separateChildrenAndGamesSurviveAColdStartAndProfileEdits() {
        val other = child.copy(id = "b")
        val used = child.record(memory, GameUse(day, 60_000)).copy(age = 6)
        val family = Family(listOf(used, other))
        val restored = Json.decodeFromString<Family>(Json.encodeToString(family))
        assertEquals(family, restored)
        val (a, b) = restored.kids
        assertEquals(0L, a.remaining(memory, day))
        assertEquals(480_000L, a.remaining(puzzle, day))
        assertEquals(60_000L, b.remaining(memory, day))
        assertEquals(5, a.settings(puzzle).level)
        assertNull(a.settings(memory).level)
    }

    @Test fun pauseResumeAndShortVisitsOnlyChargeForegroundMillis() {
        var kid = child
        var elapsed = 5_000L
        repeat(60) {
            val visit = PlayWindow(kid, memory, now.day(), elapsed)
            val remaining = (60 - it) * 1000L
            assertEquals(remaining, visit.left(elapsed))
            assertEquals(minOf(5_000L, remaining), visit.slice(elapsed))
            kid = kid.record(memory, visit.used(elapsed + 1000L))
            // No active window while the app is paused or another page is open.
            elapsed += 120_000
        }
        assertEquals(0L, PlayWindow(kid, memory, now.day(), elapsed).left(elapsed))
        assertEquals(60_000L, kid.usage(memory, day).millis)
    }

    @Test fun deadlinesClampDelayedCallbacksAndPartialReservations() {
        val kid = child.record(memory, GameUse(day, 59_777L))
        val visit = PlayWindow(kid, memory, now.day(), 2_000)
        assertEquals(223L, visit.slice(2_000))
        assertEquals(1L, visit.left(2_222))
        assertEquals(0L, visit.left(2_223))
        assertEquals(GameUse(day, 60_000), visit.used(7_000))
        val reserved = kid.record(memory, visit.used(2_000 + visit.slice(2_000)))
        assertEquals(0L, reserved.remaining(memory, day))
        assertEquals(123L, reserved.record(memory, visit.used(2_100)).remaining(memory, day))
    }

    @Test fun editingLimitsOrTogglingCannotResetUsage() {
        val used = child.record(puzzle, GameUse(day, 100_000))
        fun edit(enabled: Boolean, minutes: Int) = used.copy(games = mapOf(puzzle to GameSettings(enabled, minutes, 3)))
        assertEquals(0L, edit(false, 8).remaining(puzzle, day))
        assertEquals(0L, edit(true, 1).remaining(puzzle, day))
        assertEquals(20_000L, edit(true, 2).remaining(puzzle, day))
        assertEquals(20_000L, edit(true, 2).remaining(puzzle, day - 1))
        assertEquals(120_000L, edit(true, 2).remaining(puzzle, day + 1))
    }

    @Test fun midnightEndsThePreviousWindowAndReplenishesTheNextDay() {
        val late = now.withHour(23).withMinute(59).withSecond(59)
        val window = PlayWindow(child, memory, late.day(), 4_000)
        assertEquals(1_000L, window.slice(4_000))
        val kid = child.record(memory, window.used(6_000))
        assertEquals(1_000L, kid.usage(memory, day).millis)
        assertEquals(60_000L, PlayWindow(kid, memory, late.plusSeconds(2).day(), 6_000).left(6_000))
        val spring = ZonedDateTime.parse("2026-03-08T00:00:00-05:00[America/New_York]")
        val fall = ZonedDateTime.parse("2026-11-01T00:00:00-04:00[America/New_York]")
        assertEquals(23 * 3_600_000L, spring.day().untilTomorrow)
        assertEquals(25 * 3_600_000L, fall.day().untilTomorrow)
    }
}
