package dev.littlegrove

import kotlinx.coroutines.*
import kotlinx.serialization.json.*
import org.junit.Assert.*
import org.junit.Test

class UsageDeliveryTest {
    @Test(timeout = 15000) fun restoredAndNewEventsKeepTheirOrderAndIdsOnRetry() = runBlocking {
        val first = "00000000-0000-4000-8000-000000000001"
        val second = "00000000-0000-4000-8000-000000000002"
        val storage = object : UsageStorage {
            override val installationId = "test"
            override var pendingUsage = """{"event":"restored","uuid":"$first","distinct_id":"test","properties":{}}"""
        }
        val requests = mutableListOf<JsonArray>()
        coroutineScope {
            val queue = UsageDelivery(this, storage, wait = {}) { body ->
                requests += Json.parseToJsonElement(body).jsonObject.getValue("batch").jsonArray
                if (requests.size == 1) error("offline")
                200
            }
            queue.enqueue("""{"event":"new","uuid":"$second","distinct_id":"test","properties":{}}""")
        }
        assertEquals(2, requests.size)
        assertEquals(requests[0], requests[1])
        assertEquals(listOf(first, second), requests[1].map { it.jsonObject.getValue("uuid").jsonPrimitive.content })
        assertEquals("", storage.pendingUsage)
    }
}
