package dev.littlegrove

import dev.littlegrove.learn.Buddy
import dev.littlegrove.learn.Child
import dev.littlegrove.learn.Family
import dev.littlegrove.learn.Progress
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test

class FamilyStoreTest {
    private val one = Child("one", "Mia", 4, Buddy.Pip)
    private val two = Child("two", "Noah", 5, Buddy.Maple)
    private val initial = Family(listOf(one))

    @Test fun retiredBuddiesKeepProfilesAndAllowSharedChoices() {
        val old = """{"kids":[
            {"id":"one","name":"Mia","age":4,"buddy":"Ollie"},
            {"id":"two","name":"Noah","age":5,"buddy":"Clover"}
        ]}"""
        val family = Json.decodeFromString<Family>(old)
        assertEquals(listOf(one, two), family.kids)
        assertEquals(listOf(Buddy.Pip, Buddy.Maple), Buddy.entries)
        for (buddy in Buddy.entries) {
            val shared = family.copy(kids = family.kids.map { it.copy(buddy = buddy) })
            assertEquals(shared, Json.decodeFromString<Family>(Json.encodeToString(Family.serializer(), shared)))
        }
    }

    @Test fun nicknameLimitPreservesTheLastWholeCharacter() {
        val prefix = "AlexandriaGrove"
        for (last in listOf("😀", "e\u0301", "É", "א", "林")) {
            val name = nicknameInput(prefix + last + "x")
            assertEquals(prefix + last, name)
            assertEquals(name, String(name.toByteArray(Charsets.UTF_8), Charsets.UTF_8))
            assertEquals(name, nicknameInput(name))
        }
        assertEquals("Mia", nicknameInput("Miaa" + "\u0301".repeat(500)))
    }

    @Test fun namesKeepSpacesAndRejectBrokenTextBeforeItEntersTheProfile() {
        assertEquals("Ana María", nicknameInput("Ana \nMaría\t"))
        assertEquals("Jo", nicknameInput("\uD83DJ\uDE00\u0000\u2028o\u2029\uFFFE\uFFFF"))
        assertEquals("Max 🦊", nicknameInput("Max 🦊"))
        assertTrue(nicknameInput("\r\n\u0000").isBlank())
    }

    @Test fun profileCreationWaitsForDiskAndIgnoresDoubleTaps() = runBlocking {
        val disk = CompletableDeferred<Boolean>()
        val writes = mutableListOf<Family>()
        val store = FamilyStore(initial, this) { writes.add(it); disk.await() }
        var navigations = 0
        store.changeProfiles(listOf(one, two)) { navigations++ }
        store.changeProfiles(listOf(one, two)) { navigations++ }
        yield()
        assertTrue(store.savingProfile)
        assertEquals(initial, store.family)
        assertEquals(0, navigations)

        disk.complete(true)
        yield()
        assertFalse(store.savingProfile)
        assertEquals(listOf(one, two), store.family.kids)
        assertEquals(listOf(store.family), writes)
        assertEquals(1, navigations)
    }

    @Test fun failedEditKeepsOldProfileAndCanBeRetried() = runBlocking {
        var writable = false
        val store = FamilyStore(initial, this) { writable }
        val edited = listOf(one.copy(age = 5, buddy = Buddy.Maple))
        store.changeProfiles(edited) { fail("Left the form before the edit was saved") }
        yield()
        assertEquals(initial, store.family)
        assertTrue(store.saveFailed)
        assertFalse(store.savingProfile)
        store.dismissError()
        writable = true
        store.changeProfiles(edited) {}
        yield()
        assertFalse(store.saveFailed)
        assertEquals(edited, store.family.kids)
    }

    @Test(timeout = 5000) fun progressUpdatesImmediatelyAndCannotOverwriteLaterDeletion() = runBlocking {
        val disk = CompletableDeferred<Unit>()
        val removed = CompletableDeferred<Unit>()
        val writes = mutableListOf<Family>()
        val store = FamilyStore(initial, this) { writes.add(it); disk.await(); true }
        val first = initial.copy(kids = listOf(one.copy(math = Progress(steps = 1))))
        val second = first.copy(sound = false)
        store.save(first)
        store.save(second)
        store.changeProfiles(emptyList()) { removed.complete(Unit) }
        yield()
        assertEquals(second, store.family)
        assertEquals(listOf(first), writes)

        disk.complete(Unit)
        removed.await()
        assertEquals(listOf(first, second, Family(sound = false)), writes)
        assertEquals(writes.last(), store.family)
    }
}
