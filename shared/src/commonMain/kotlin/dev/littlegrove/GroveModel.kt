package dev.littlegrove

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.littlegrove.games.*
import dev.littlegrove.learn.*
import dev.littlegrove.ui.InstalledApp
import kotlin.time.TimeSource
import kotlin.uuid.Uuid
import kotlinx.coroutines.*
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val origin = TimeSource.Monotonic.markNow()
private fun elapsedMillis() = origin.elapsedNow().inWholeMilliseconds

internal interface FamilyStorage : UsageStorage {
    var lastAppVersion: String?
    fun read(): String?
    fun write(json: String): Boolean
}

sealed interface Page {
    data object Profiles : Page
    data object Buddies : Page
    data class Create(val buddy: Buddy) : Page
    data object Home : Page
    data class Gate(val games: Boolean = false) : Page
    data object Parents : Page
    data object Edit : Page
    class GameControls(child: Child) : Page {
        var draft by mutableStateOf(child.games)
    }
    data object Games : Page
    class Playing(val game: Game, initial: Round) : Page {
        var board by mutableStateOf(initial)
    }
    data class GameBreak(val game: Game) : Page
    data class Lesson(val trail: Trail, val focused: Boolean, val lang: Language) : Page
    data class Break(val item: Exercise) : Page
}

class GroveModel internal constructor(storage: FamilyStorage, app: InstalledApp, language: Language) : ViewModel() {
    private val json = Json { ignoreUnknownKeys = true }
    private val store = FamilyStore(
        storage.read()?.let { json.decodeFromString<Family>(it) } ?: Family(),
        viewModelScope,
    ) { next ->
        withContext(Dispatchers.IO) { storage.write(json.encodeToString(next)) }
    }
    val family get() = store.family
    val savingProfile get() = store.savingProfile
    val saveFailed get() = store.saveFailed
    fun dismissSaveError() = store.dismissError()
    private var selected by mutableStateOf<String?>(null)
    val current get() = family.kids.find { it.id == selected }
    var page by mutableStateOf<Page>(if (family.kids.isEmpty()) Page.Buddies else Page.Profiles)
        private set

    private val delivery = UsageDelivery(viewModelScope, storage)
    internal val usage = Usage(storage.installationId, app, language, send = delivery::enqueue)

    init {
        val previousVersion = storage.lastAppVersion
        usage.appOpened(previousVersion)
        if (previousVersion != app.version) storage.lastAppVersion = app.version
        usage.entered(page)
    }

    // Preserve an unfinished free copy through rotation without storing a child's
    // handwriting in preferences. Discard the strokes on leaving the exercise.
    internal val copyStrokes = mutableStateListOf<Line>()

    fun toggleSound() {
        store.save(family.copy(sound = !family.sound))
        usage.sound(family.sound)
    }
    fun toggleMotion() {
        store.save(family.copy(reduceMotion = !family.reduceMotion))
        usage.motion(family.reduceMotion)
    }

    fun go(destination: Page) {
        usage.leaving(page, destination, saveFailed)
        stopClock()
        copyStrokes.clear()
        page = destination
        usage.entered(destination)
    }
    fun select(kid: Child) {
        if (selected != null && selected != kid.id) usage.reset()
        usage.action(UsageAction.PROFILE_SELECTED)
        go(Page.Home)
        selected = kid.id
    }

    fun profile(name: String, age: Int, buddy: Buddy) {
        if (name.isBlank() || age !in 3..6) return
        if (page == Page.Edit) {
            val kid = checkNotNull(current).copy(name = name.trim(), age = age, buddy = buddy)
            store.changeProfiles(withChild(kid)) {
                usage.action(UsageAction.PROFILE_EDITED)
                go(Page.Parents)
            }
        } else if (page is Page.Create) {
            val kid = Child(Uuid.random().toString(), name.trim(), age, buddy)
            store.changeProfiles(family.kids + kid) {
                usage.action(UsageAction.PROFILE_CREATED)
                select(kid)
            }
        }
    }

    fun remove() {
        if (page != Page.Edit) return
        store.changeProfiles(family.kids.filterNot { it.id == selected }) {
            usage.action(UsageAction.PROFILE_REMOVED)
            selected = null
            usage.reset()
            go(if (family.kids.isEmpty()) Page.Buddies else Page.Profiles)
        }
    }

    private fun withChild(kid: Child) = family.kids.map { if (it.id == kid.id) kid else it }
    private fun replace(kid: Child) = store.save(family.copy(kids = withChild(kid)))

    fun gameControls() {
        if (page == Page.Parents || page == Page.Gate(games = true)) {
            current?.let { go(Page.GameControls(it)) }
        }
    }

    fun saveGames() {
        val controls = page as? Page.GameControls ?: return
        val kid = current ?: return
        store.changeProfiles(withChild(kid.copy(games = controls.draft))) {
            usage.action(UsageAction.GAME_SETTINGS_SAVED)
            go(Page.Parents)
        }
    }

    private var window: PlayWindow? = null
    private var tick: Job? = null
    private var foreground = false

    fun gameForeground(active: Boolean) {
        usage.foreground(active)
        foreground = active
        if (active) startClock() else stopClock()
    }

    fun play(game: Game) {
        val kid = current ?: return
        if (page != Page.Games || !foreground || saveFailed ||
            kid.remaining(game, localDay().number) == 0L) return
        go(Page.Playing(game, game.round(kid.settings(game).level ?: kid.age)))
        startClock()
    }

    private fun startClock() {
        val playing = page as? Page.Playing ?: return
        if (playing.board.solved || window != null) return
        val clock = PlayWindow(current ?: return, playing.game, localDay(), elapsedMillis())
        window = clock
        tick = viewModelScope.launch {
            while (window === clock) {
                val now = elapsedMillis()
                val slice = clock.slice(now)
                if (slice == 0L) {
                    go(Page.GameBreak(clock.game))
                    return@launch
                }
                replace(checkNotNull(current).record(clock.game, clock.used(now + slice)))
                delay(slice)
            }
        }
    }

    private fun stopClock() {
        val clock = window ?: return
        window = null
        tick?.cancel()
        tick = null
        current?.let { replace(it.record(clock.game, clock.used(elapsedMillis()))) }
    }

    fun gameTap(index: Int) = move { it.tap(index) }

    fun editDrawing(edit: (Drawing) -> Drawing) = move { if (it is Drawing) edit(it) else it }

    private fun move(change: (Round) -> Round) {
        val playing = page as? Page.Playing ?: return
        val clock = window ?: return
        if (saveFailed || clock.left(elapsedMillis()) == 0L) {
            go(Page.GameBreak(playing.game))
            return
        }
        playing.board = change(playing.board)
        if (playing.board.solved) {
            stopClock()
            usage.action(UsageAction.GAME_FINISHED)
        }
    }

    fun start(trail: Trail, lang: Language, focus: Topic? = null, first: Exercise? = null) {
        val kid = current ?: return
        val previous = kid.progress(trail, lang)
        val progress = Coach.begin(kid, trail, focus, first, lang)
        replace(kid.update(trail, progress))
        go(Page.Lesson(trail, focus != null, lang))
        val saved = if (focus == null) previous.session else previous.practiceFor(if (first == null) focus else null)
        progress.active(focus != null)?.let { usage.activity(it, resumed = it === saved) }
    }

    private fun interact(update: (Turn) -> Turn) = change { progress, focused -> progress.updateTurn(focused, update) }
    fun hint() = interact { it.copy(hints = it.hints + 1) }
    fun tryIt() = interact { it.copy(modeling = false) }
    fun miss() = interact { it.copy(misses = it.misses + 1) }
    fun soundLetter() = interact { it.copy(letterCount = it.letterCount + 1) }
    fun placeLetter(letter: String) = change { progress, focused -> Coach.placeLetter(progress, focused, letter) }
    fun locate(index: Int) = interact { it.locate(index) }
    fun pick(index: Int) = interact { it.pick(index) }
    fun chooseOperation(choice: Kind) = interact { it.chooseOperation(choice) }
    fun checkPart() = interact { it.checkPart() }
    fun trace(position: TracePosition?) = interact { it.copy(trace = position) }
    fun solve() = change { progress, focused -> Coach.finish(progress, focused) }

    private fun change(update: (Progress, Boolean) -> Progress) {
        val lesson = page as? Page.Lesson ?: return
        val kid = current ?: return
        val progress = kid.progress(lesson.trail, lesson.lang)
        val next = update(progress, lesson.focused)
        replace(kid.update(lesson.trail, next))
        val before = progress.active(lesson.focused)?.turn ?: return
        val after = next.active(lesson.focused)?.turn ?: return
        if (after.misses > before.misses) usage.action(UsageAction.ACTIVITY_RETRY)
        if (after.solved && !before.solved) usage.action(UsageAction.ACTIVITY_SOLVED)
    }

    fun advance(deferred: Boolean = false) {
        val lesson = page as? Page.Lesson ?: return
        val kid = current ?: return
        val progress = kid.progress(lesson.trail, lesson.lang)
        val session = progress.active(lesson.focused) ?: return
        val next = Coach.next(kid, lesson.trail, lesson.focused, deferred, lesson.lang)
        if (next == progress) return
        copyStrokes.clear()
        replace(kid.update(lesson.trail, next))
        if (deferred) usage.action(UsageAction.ACTIVITY_DEFERRED)
        if (session.last) go(Page.Break(session.turn.item))
        else next.active(lesson.focused)?.let { usage.activity(it) }
    }

    val canGoBack get() = when (page) {
        Page.Buddies -> family.kids.isNotEmpty()
        Page.Profiles -> current != null
        Page.Home -> false
        else -> true
    }

    fun back() {
        if (!canGoBack || savingProfile) return
        go(when (val from = page) {
            is Page.Create -> Page.Buddies
            Page.Buddies -> Page.Profiles
            Page.Edit -> Page.Parents
            is Page.GameControls -> Page.Parents
            is Page.Playing -> if (from.board.solved) Page.Home else Page.Games
            else -> Page.Home
        })
    }
}
