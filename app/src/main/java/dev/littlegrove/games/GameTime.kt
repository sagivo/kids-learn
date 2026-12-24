package dev.littlegrove.games

import dev.littlegrove.learn.Child
import kotlinx.serialization.Serializable
import java.time.Duration
import java.time.ZonedDateTime

@Serializable
data class GameSettings(
    val enabled: Boolean = false,
    val minutes: Int = 5,
    val level: Int? = null,
) {
    init {
        require(minutes in 1..30)
        require(level == null || level in 3..6)
    }

    val limitMs get() = if (enabled) minutes * 60_000L else 0L
}

@Serializable
data class GameUse(val day: Long, val millis: Long = 0)

fun Child.settings(game: Game) = games[game] ?: GameSettings()

// Keep spending if the device date moves backwards. Only a later day replenishes it.
fun Child.usage(game: Game, day: Long) = gameUse[game]?.takeIf { it.day >= day } ?: GameUse(day)
fun Child.remaining(game: Game, day: Long) =
    (settings(game).limitMs - usage(game, day).millis).coerceAtLeast(0)

fun Child.record(game: Game, usage: GameUse) = copy(gameUse = gameUse + (game to usage))

fun ZonedDateTime.untilTomorrow(): Long = Duration.between(
    this, toLocalDate().plusDays(1).atStartOfDay(zone),
).toMillis().coerceAtLeast(1)

/** One uninterrupted foreground interval. Wall time only chooses the day;
 * elapsed time measures play even if the wall clock is adjusted. */
class PlayWindow(child: Child, val game: Game, now: ZonedDateTime, private val start: Long) {
    private val day = now.toLocalDate().toEpochDay()
    private val before = child.usage(game, day)
    private val duration = minOf(child.remaining(game, day), now.untilTomorrow())

    fun left(elapsed: Long) = (duration - (elapsed - start)).coerceIn(0, duration)
    fun used(elapsed: Long) = before.copy(millis = before.millis + duration - left(elapsed))

    // Precharge a small slice, then return any unused part on pause, exit
    // or completion. A forced process stop cannot restore previously spent time.
    fun slice(elapsed: Long) = minOf(left(elapsed), 5_000L)
}
