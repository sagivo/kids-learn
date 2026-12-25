package dev.littlegrove

import dev.littlegrove.learn.Language
import dev.littlegrove.learn.Session
import dev.littlegrove.ui.InstalledApp
import kotlin.time.Clock
import kotlin.time.Instant
import kotlin.uuid.Uuid
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject

internal expect val usagePlatform: String

// Assign once, independently of the local profiles. Never rotate on a new visit.
internal fun installationId(saved: String?, save: (String) -> Unit): String =
    saved ?: Uuid.random().toString().also(save)

internal enum class UsageAction {
    PROFILE_CREATED, PROFILE_EDITED, PROFILE_REMOVED, PROFILE_SELECTED, GAME_SETTINGS_SAVED,
    LESSON_EXITED, ACTIVITY_RETRY, ACTIVITY_SOLVED, ACTIVITY_DEFERRED, HINT_REQUESTED, READ_ALONG,
    STORY_OPENED, STORY_CLOSED, STORY_FINISHED, STORY_REPLAYED, GAME_HINT, GAME_FINISHED, GAME_EXITED,
}

/** Only product-level dimensions. Pages and turns can contain private data; never serialize them. */
internal class Usage(
    private val installationId: String,
    private val app: InstalledApp,
    private var language: Language,
    private val clock: Clock = Clock.System,
    private val send: (String) -> Unit,
) {
    private var session: String? = null
    private var started = 0L
    private var last = 0L
    private var timestamp = 0L
    private var step = 0
    private var screen = "launch"
    private var enteredAt = clock.now().toEpochMilliseconds()
    private var pausedAt: Long? = null
    private var feature: String? = null
    private var practice: Boolean? = null
    private var topic: String? = null
    private var kind: String? = null
    private var position: Int? = null

    fun reset() { session = null }
    fun appOpened() = capture("app_opened")
    fun action(action: UsageAction) = capture(action.name.lowercase())
    fun sound(enabled: Boolean) = capture(if (enabled) "sound_enabled" else "sound_disabled")
    fun motion(reduced: Boolean) = capture(if (reduced) "motion_reduced" else "motion_restored")

    fun language(next: Language) {
        if (next == language) return
        language = next
        capture("language_changed")
    }

    fun foreground(active: Boolean) {
        val now = clock.now().toEpochMilliseconds()
        if (active) {
            val paused = pausedAt ?: return
            enteredAt += (now - paused).coerceAtLeast(0)
            pausedAt = null
            capture("app_resumed")
        } else if (pausedAt == null) {
            pausedAt = now
            capture("app_paused")
        }
    }

    fun entered(page: Page) {
        // Attribute completion to the lesson (and its last activity), not the break screen.
        if (page is Page.Break) capture("lesson_finished")
        val previous = screen
        val previousMs = (clock.now().toEpochMilliseconds() - enteredAt).coerceAtLeast(0)
        feature = when (page) {
            is Page.Playing -> page.game.name.lowercase()
            is Page.GameBreak -> page.game.name.lowercase()
            is Page.Lesson -> page.trail.name.lowercase()
            is Page.Break -> page.item.topic.trail.name.lowercase()
            else -> null
        }
        practice = (page as? Page.Lesson)?.focused
        topic = null
        kind = null
        position = null
        val event = when (page) {
            Page.Buddies -> "buddy_picker_viewed"
            Page.Profiles -> "profiles_viewed"
            is Page.Create -> "profile_form_viewed"
            Page.Home -> "home_viewed"
            is Page.Gate -> "grown_ups_gate_viewed"
            Page.Parents -> "grown_ups_viewed"
            Page.Edit -> "profile_editor_viewed"
            is Page.GameControls -> "game_controls_viewed"
            Page.Games -> "games_viewed"
            is Page.Playing -> "game_started"
            is Page.GameBreak -> "game_break_viewed"
            is Page.Lesson -> "lesson_opened"
            is Page.Break -> "lesson_break_viewed"
        }
        screen = event.substringBeforeLast('_')
        enteredAt = clock.now().toEpochMilliseconds()
        capture(event, previous, previousMs)
    }

    fun activity(current: Session, resumed: Boolean = false) {
        topic = current.turn.item.topic.name.lowercase()
        kind = current.turn.item.kind.name.lowercase()
        position = current.past.size + 1
        capture(if (resumed) "activity_resumed" else "activity_started")
    }

    @OptIn(kotlin.uuid.ExperimentalUuidApi::class)
    private fun capture(event: String, previous: String? = null, previousMs: Long = 0) {
        val now = clock.now().toEpochMilliseconds()
        if (session == null || now < last || now - last >= 30 * 60_000 || now - started >= 86_400_000) {
            session = Uuid.generateV7NonMonotonicAt(Instant.fromEpochMilliseconds(now)).toString()
            started = now
            step = 0
            timestamp = now - 1
        }
        last = now
        // Preserve the action order even for transitions within the same millisecond.
        timestamp = maxOf(now, timestamp + 1)
        step++
        val payload = buildJsonObject {
            put("uuid", Uuid.random().toString())
            put("event", event)
            put("timestamp", Instant.fromEpochMilliseconds(timestamp).toString())
            put("distinct_id", installationId)
            putJsonObject("properties") {
                put("\$session_id", session)
                put("step", step)
                put("platform", usagePlatform)
                put("\$app_version", app.version)
                put("channel", app.channel.name.lowercase())
                put("language", language.tag)
                put("screen", screen)
                put("screen_ms", (now - enteredAt).coerceAtLeast(0))
                if (previous != null) {
                    put("previous_screen", previous)
                    put("previous_screen_ms", previousMs)
                }
                feature?.let { put("feature", it) }
                practice?.let { put("practice", it) }
                topic?.let { put("topic", it) }
                kind?.let { put("activity_type", it) }
                position?.let { put("activity_number", it) }
                put("\$geoip_disable", true)
                put("\$ip", "127.0.0.1")
            }
        }
        send(payload.toString())
    }
}
