package dev.littlegrove

import androidx.compose.ui.unit.dp
import dev.littlegrove.games.Game
import dev.littlegrove.learn.*
import dev.littlegrove.ui.InstalledApp
import dev.littlegrove.ui.Stage
import dev.littlegrove.ui.UpdateChannel
import kotlin.test.*
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.serialization.json.*

class UsageTest {
    private var now = 1_800_000_000_000L
    private val clock = object : Clock {
        override fun now() = Instant.fromEpochMilliseconds(now)
    }
    private val sent = mutableListOf<JsonObject>()
    private fun tracker(id: String) = Usage(id, InstalledApp("1.5.2 (9)", UpdateChannel.LOCAL), Language.EN, clock) {
        sent.add(Json.parseToJsonElement(it).jsonObject)
    }
    private val JsonObject.props get() = getValue("properties").jsonObject
    private val JsonObject.visit get() = props.getValue("\$session_id").jsonPrimitive.content

    @Test fun returningInstallationSurvivesTimeoutProfileChangeAndRelaunch() {
        var saved: String? = null
        val first = installationId(saved) { saved = it }
        val usage = tracker(first)
        usage.appOpened()
        usage.entered(Page.Home)
        assertEquals(sent[0].visit, sent[1].visit)
        assertEquals('7', sent[0].visit[14])
        assertEquals(2, sent[1].props.getValue("step").jsonPrimitive.int)
        now += 30 * 60_000
        usage.entered(Page.Games)
        usage.reset()
        usage.entered(Page.Home)
        tracker(installationId(saved) { fail("Replaced an existing installation") }).appOpened()
        assertEquals(4, sent.map { it.visit }.distinct().size)
        assertEquals(setOf(first), sent.map { it.getValue("distinct_id").jsonPrimitive.content }.toSet())
        assertEquals(sent.size, sent.map { it.getValue("uuid") }.distinct().size)
    }

    @Test fun lessonFinishesWithPracticeAndActiveTimeBeforeTheBreak() {
        val usage = tracker("installation")
        usage.entered(Page.Lesson(Trail.READING, true, Language.EN))
        now += 3_000
        usage.foreground(false)
        now += 60_000
        usage.foreground(true)
        now += 5_000
        usage.entered(Page.Break(Exercise(Kind.TRACE, "A")))
        val finish = sent.single { it.getValue("event").jsonPrimitive.content == "lesson_finished" }
        assertTrue(finish.props.getValue("practice").jsonPrimitive.boolean)
        assertEquals(8_000, finish.props.getValue("screen_ms").jsonPrimitive.int)
        assertEquals(8_000, sent.last().props.getValue("previous_screen_ms").jsonPrimitive.int)
        assertFalse("practice" in sent.last().props)
    }

    @Test fun journeyRecordsMeaningfulActionsButNotProfileOrExerciseValues() {
        val usage = tracker("installation")
        val child = Child("private-profile", "PrivateName", 5, Buddy.Maple)
        usage.entered(Page.GameControls(child))
        usage.entered(Page.Lesson(Trail.READING, false, Language.EN))
        usage.activity(Coach.begin(child, Trail.READING).session!!)
        now += 2_000
        usage.foreground(false)
        now += 90_000
        usage.foreground(true)
        usage.hint(HintSource.SHOW_ME)
        assertEquals("hint_requested", sent.last().getValue("event").jsonPrimitive.content)
        val props = sent.last().props
        assertEquals("reading", props.getValue("feature").jsonPrimitive.content)
        assertEquals("trace", props.getValue("activity_type").jsonPrimitive.content)
        assertEquals(2_000, props.getValue("screen_ms").jsonPrimitive.int)
        assertTrue(props.getValue("\$geoip_disable").jsonPrimitive.boolean)
        assertFalse(sent.toString().contains(child.name))
        assertFalse(sent.toString().contains(child.id))
        assertTrue(sent.all { event -> event.props.keys.none { it in setOf("answer", "value", "age", "buddy", "name", "strokes") } })
        assertTrue(sent.map { Instant.parse(it.getValue("timestamp").jsonPrimitive.content) }.zipWithNext().all { (a, b) -> a < b })
    }

    @Test fun migrateLegacyIdOnlyWithLocalDataAndPreferNewFileAfterMigration() {
        val previous = installationId(null) {}
        var written: String? = null
        val migrated = installationId(null, previous, hasLocalData = true) { written = it }
        assertEquals(previous, migrated)
        assertEquals(previous, written)
        val restored = installationId(null, previous, hasLocalData = false) { written = it }
        assertNotEquals(previous, restored)
        assertEquals(restored, written)
        assertEquals(restored, installationId(restored, previous, true) { fail("Rewrote existing ID") })
    }

    @Test fun openingAttemptsNeverCrossConvertAndTimersExcludeBackgroundTime() {
        val usage = tracker("installation")
        val lesson = Page.Lesson(Trail.READING, false, Language.EN)
        val session = Coach.begin(Child("local", "Name", 5, Buddy.Pip), Trail.READING).session!!
        usage.entered(lesson)
        val first = sent.last().props.getValue("attempt_id")
        usage.activity(session)
        usage.leaving(lesson, Page.Home, false)
        assertEquals(first, sent.last().props.getValue("attempt_id"))
        usage.entered(Page.Home)
        assertFalse("attempt_id" in sent.last().props)
        usage.entered(lesson)
        val second = sent.last().props.getValue("attempt_id")
        assertNotEquals(first, second)
        usage.activity(session, resumed = true)
        now += 1000
        usage.foreground(false)
        now += 50000
        usage.foreground(true)
        now += 3000
        usage.action(UsageAction.ACTIVITY_SOLVED)
        assertEquals(4000, sent.last().props.getValue("activity_ms").jsonPrimitive.int)
        usage.activity(session.copy(past = listOf(session.turn.item)))
        assertEquals(0, sent.last().props.getValue("activity_ms").jsonPrimitive.int)
        usage.entered(Page.Break(session.turn.item))
        val finish = sent[sent.lastIndex - 1]
        assertEquals(second, finish.props.getValue("attempt_id"))
        assertFalse("attempt_id" in sent.last().props)
        assertEquals(1, sent.map { it.visit }.distinct().size)
    }

    @Test fun forcedGameExitsAreNotCountedAsUserAbandonment() {
        val usage = tracker("installation")
        val game = Game.MEMORY
        val playing = Page.Playing(game, game.round(4))
        usage.entered(playing)
        val first = sent.last().props.getValue("attempt_id")
        usage.leaving(playing, Page.GameBreak(game), false)
        assertEquals("game_limit_reached", sent.last().getValue("event").jsonPrimitive.content)
        assertEquals(first, sent.last().props.getValue("attempt_id"))
        usage.entered(playing)
        assertNotEquals(first, sent.last().props.getValue("attempt_id"))
        usage.leaving(playing, Page.Games, true)
        assertEquals("game_interrupted", sent.last().getValue("event").jsonPrimitive.content)
        usage.entered(playing)
        usage.leaving(playing, Page.Games, false)
        assertEquals("game_exited", sent.last().getValue("event").jsonPrimitive.content)
        assertEquals("navigation", sent.last().props.getValue("exit_reason").jsonPrimitive.content)
    }

    @Test fun versionChangesLayoutAndHintSourcesAreExplicit() {
        val usage = tracker("installation")
        usage.appOpened("1.5.1 (8)")
        assertEquals("version_changed", sent.single().props.getValue("launch_type").jsonPrimitive.content)
        usage.layout(Stage(360.dp, 680.dp))
        usage.layout(Stage(360.dp, 680.dp))
        usage.layout(Stage(680.dp, 360.dp))
        assertEquals(2, sent.size)
        assertEquals("landscape", sent.last().props.getValue("orientation").jsonPrimitive.content)
        for (source in HintSource.entries) {
            usage.hint(source)
            assertEquals(source.name.lowercase(), sent.last().props.getValue("hint_source").jsonPrimitive.content)
        }
    }
}
