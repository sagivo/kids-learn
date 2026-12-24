package dev.littlegrove

import android.app.Application
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.littlegrove.learn.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID

sealed interface Page {
    data object Profiles : Page
    data object Buddies : Page
    data class Create(val buddy: Buddy) : Page
    data object Home : Page
    data object Gate : Page
    data object Parents : Page
    data object Edit : Page
    data class Lesson(val trail: Trail, val focused: Boolean) : Page
    data class Break(val item: Exercise) : Page
}

class GroveModel(application: Application) : AndroidViewModel(application) {
    private val prefs = application.getSharedPreferences("family", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }
    private val store = FamilyStore(
        prefs.getString("children", null)?.let { json.decodeFromString<Family>(it) } ?: Family(),
        viewModelScope,
    ) { next ->
        withContext(Dispatchers.IO) {
            val before = prefs.getString("children", null)
            val saved = prefs.edit().putString("children", json.encodeToString(next)).commit()
            // Even a failed commit changes the process's preferences cache.
            if (!saved) prefs.edit { putString("children", before) }
            saved
        }
    }
    val family get() = store.family
    val savingProfile get() = store.savingProfile
    val saveFailed get() = store.saveFailed
    fun dismissSaveError() = store.dismissError()
    private var selected by mutableStateOf<String?>(null)
    val current get() = family.kids.find { it.id == selected }
    var page by mutableStateOf<Page>(if (family.kids.isEmpty()) Page.Buddies else Page.Profiles)
        private set

    // Preserve an unfinished free copy through rotation without storing a child's
    // handwriting in preferences. Discard the strokes on leaving the exercise.
    internal val copyStrokes = mutableStateListOf<Line>()

    fun toggleSound() = store.save(family.copy(sound = !family.sound))
    fun toggleMotion() = store.save(family.copy(reduceMotion = !family.reduceMotion))

    fun go(destination: Page) {
        copyStrokes.clear()
        page = destination
    }
    fun select(kid: Child) {
        selected = kid.id
        go(Page.Home)
    }

    fun profile(name: String, age: Int, buddy: Buddy) {
        if (name.isBlank() || age !in 3..6) return
        if (page == Page.Edit) {
            val kid = checkNotNull(current).copy(name = name.trim(), age = age, buddy = buddy)
            store.changeProfiles(withChild(kid)) { go(Page.Parents) }
        } else if (page is Page.Create) {
            val kid = Child(UUID.randomUUID().toString(), name.trim(), age, buddy)
            store.changeProfiles(family.kids + kid) { select(kid) }
        }
    }

    fun remove() {
        if (page != Page.Edit) return
        store.changeProfiles(family.kids.filterNot { it.id == selected }) {
            selected = null
            go(if (family.kids.isEmpty()) Page.Buddies else Page.Profiles)
        }
    }

    private fun withChild(kid: Child) = family.kids.map { if (it.id == kid.id) kid else it }
    private fun replace(kid: Child) = store.save(family.copy(kids = withChild(kid)))

    fun start(trail: Trail, focus: Topic? = null, first: Exercise? = null) {
        val kid = current ?: return
        replace(kid.update(trail, Coach.begin(kid, trail, focus, first)))
        go(Page.Lesson(trail, focus != null))
    }

    private fun interact(update: (Turn) -> Turn) = change { progress, focused -> progress.updateTurn(focused, update) }
    fun hint() = interact { it.copy(hints = it.hints + 1) }
    fun tryIt() = interact { it.copy(modeling = false) }
    fun miss() = interact { it.copy(misses = it.misses + 1) }
    fun soundLetter() = interact { it.copy(letterCount = it.letterCount + 1) }
    fun placeLetter(letter: Char) = change { progress, focused -> Coach.placeLetter(progress, focused, letter) }
    fun pick(index: Int) = interact { it.pick(index) }
    fun chooseOperation(choice: Kind) = interact { it.chooseOperation(choice) }
    fun checkPart() = interact { it.checkPart() }
    fun trace(position: TracePosition?) = interact { it.copy(trace = position) }
    fun solve() = change { progress, focused -> Coach.finish(progress, focused) }

    private fun change(update: (Progress, Boolean) -> Progress) {
        val lesson = page as? Page.Lesson ?: return
        val kid = current ?: return
        replace(kid.update(lesson.trail, update(kid.progress(lesson.trail), lesson.focused)))
    }

    fun advance(deferred: Boolean = false) {
        val lesson = page as? Page.Lesson ?: return
        val kid = current ?: return
        val progress = kid.progress(lesson.trail)
        val session = progress.active(lesson.focused) ?: return
        val next = Coach.next(kid, lesson.trail, lesson.focused, deferred)
        if (next == progress) return
        copyStrokes.clear()
        replace(kid.update(lesson.trail, next))
        if (session.last) go(Page.Break(session.turn.item))
    }

    val canGoBack get() = when (page) {
        Page.Buddies -> family.kids.isNotEmpty()
        Page.Profiles -> current != null
        Page.Home -> false
        else -> true
    }

    fun back() {
        if (!canGoBack || savingProfile) return
        go(when (page) {
            is Page.Create -> Page.Buddies
            Page.Buddies -> Page.Profiles
            Page.Edit -> Page.Parents
            else -> Page.Home
        })
    }
}
