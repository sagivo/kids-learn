package dev.littlegrove

import kotlinx.coroutines.*
import kotlinx.serialization.json.*
import org.junit.Assert.*
import org.junit.Test

class UsageDeliveryTest {
    @Test(timeout = 15000) fun restoredAndNewEventsKeepTheirOrderAndIdsOnRetry() = runBlocking {
        val storage = object : UsageStorage {
            override val installationId = "test"
            override var pendingUsage = """{"event":"restored","uuid":"first"}"""
        }
        val requests = mutableListOf<JsonArray>()
        coroutineScope {
            val queue = UsageDelivery(this, storage) { body ->
                requests += Json.parseToJsonElement(body).jsonObject.getValue("batch").jsonArray
                if (requests.size == 1) error("offline")
                200
            }
            queue.enqueue("""{"event":"new","uuid":"second"}""")
        }
        assertEquals(2, requests.size)
        assertEquals(requests[0], requests[1])
        assertEquals(listOf("first", "second"), requests[1].map { it.jsonObject.getValue("uuid").jsonPrimitive.content })
        assertEquals("", storage.pendingUsage)
    }
}
