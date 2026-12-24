package dev.littlegrove

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import dev.littlegrove.learn.Child
import dev.littlegrove.learn.Family
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Called on the UI thread. The supplied writer dispatches disk work to IO. */
internal class FamilyStore(
    initial: Family,
    private val scope: CoroutineScope,
    private val write: suspend (Family) -> Boolean,
) {
    private val writes = Mutex()
    var family by mutableStateOf(initial)
        private set
    var savingProfile by mutableStateOf(false)
        private set
    var saveFailed by mutableStateOf(false)
        private set

    // Let games react to a tap immediately. Serialize snapshots so an earlier
    // write cannot overwrite a newer answer or bring a removed child back.
    fun save(next: Family) {
        if (savingProfile || family == next) return
        family = next
        scope.launch {
            val saved = writes.withLock { write(next) }
            if (family === next) saveFailed = !saved
        }
    }

    // Profile changes only become visible once storage confirms the change.
    fun changeProfiles(kids: List<Child>, onSaved: () -> Unit) {
        if (savingProfile) return
        val next = family.copy(kids = kids)
        savingProfile = true
        scope.launch {
            val saved = writes.withLock { write(next) }
            savingProfile = false
            saveFailed = !saved
            if (saved) {
                family = next
                onSaved()
            }
        }
    }

    fun dismissError() { saveFailed = false }
}
