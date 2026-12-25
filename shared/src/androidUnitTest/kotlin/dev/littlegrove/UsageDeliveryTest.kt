package dev.littlegrove

import kotlin.uuid.Uuid
import kotlinx.coroutines.*
import kotlinx.serialization.json.*
import org.junit.Assert.*
import org.junit.Test

class UsageDeliveryTest {
    private open class Storage(override var pendingUsage: String = "") : UsageStorage {
        override val installationId = "test"
    }

    private fun event(name: String) = buildJsonObject {
        put("event", name)
        put("distinct_id", "test")
        put("uuid", Uuid.random().toString())
        putJsonObject("properties") {}
    }.toString()
    private fun batch(body: String) = Json.parseToJsonElement(body).jsonObject.getValue("batch").jsonArray
    private fun names(body: String) = batch(body).map { it.jsonObject.getValue("event").jsonPrimitive.content }

    @Test(timeout = 5000) fun projectErrorsAndOfflineRetriesPreserveOrderAndIds() = runBlocking {
        val storage = Storage(event("restored"))
        val requests = mutableListOf<JsonArray>()
        val waits = mutableListOf<Long>()
        coroutineScope {
            val queue = UsageDelivery(this, storage, wait = { waits.add(it) }) { body ->
                requests += batch(body)
                when (requests.size) {
                    1 -> error("offline")
                    2 -> 403
                    3 -> 429
                    4 -> 503
                    else -> 200
                }
            }
            queue.enqueue(event("new"))
        }
        assertEquals(listOf(750L, 5000L, 10000L, 20000L, 40000L), waits)
        assertEquals(5, requests.size)
        assertEquals(1, requests.distinct().size)
        assertEquals(listOf("restored", "new"), requests.first().map { it.jsonObject.getValue("event").jsonPrimitive.content })
        assertEquals("", storage.pendingUsage)
    }

    @Test(timeout = 5000) fun oneServerRejectedEventCannotDiscardItsNeighbors() = runBlocking {
        val storage = Storage(listOf("first", "bad", "second").joinToString("\n") { event(it) })
        val accepted = mutableListOf<String>()
        val rejected = mutableListOf<List<String>>()
        coroutineScope {
            val queue = UsageDelivery(this, storage, wait = {}) { body ->
                val batch = names(body)
                if ("bad" in batch) {
                    rejected.add(batch)
                    400
                } else {
                    accepted.addAll(batch)
                    200
                }
            }
            queue.enqueue(event("third"))
        }
        assertTrue(rejected.contains(listOf("bad")))
        assertEquals(listOf("first", "second", "third"), accepted)
        assertEquals("", storage.pendingUsage)
    }

    @Test(timeout = 5000) fun corruptedOrForeignQueueLinesAreNotPosted() = runBlocking {
        val storage = Storage("broken\n${event("other").replace("test", "foreign")}\n${event("valid")}")
        val requests = mutableListOf<String>()
        coroutineScope {
            UsageDelivery(this, storage, wait = {}) { body -> requests.add(body); 200 }.enqueue(event("new"))
        }
        val body = requests.single()
        assertEquals(listOf("valid", "new"), names(body))
        val props = batch(body).last().jsonObject.getValue("properties").jsonObject
        assertEquals(2, props.getValue("delivery_invalid_event").jsonPrimitive.int)
    }

    @Test(timeout = 5000) fun temporaryStorageFailureDoesNotOverwriteTheOldQueue() = runBlocking {
        var disk = event("restored")
        var readable = false
        val storage = object : Storage() {
            override var pendingUsage: String
                get() = if (readable) disk else error("locked")
                set(value) { check(readable); disk = value }
        }
        val requests = mutableListOf<String>()
        coroutineScope {
            UsageDelivery(this, storage, wait = { readable = true }) { body -> requests.add(body); 200 }
                .enqueue(event("new"))
        }
        assertEquals(listOf("restored", "new"), names(requests.single()))
        assertEquals("", disk)
    }
}
