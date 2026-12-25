package dev.littlegrove

import kotlinx.coroutines.*
import kotlinx.serialization.json.*
import kotlin.uuid.Uuid

// Public capture token, not a personal API key. Keep web/usage.js in sync.
internal const val POSTHOG_CAPTURE = "https://us.i.posthog.com/batch/"
private const val PROJECT_TOKEN = "phc_AFbVaNT753YUMx68BQb4Lrwc3o67ddobXWYySgEQ6ehL"
internal expect suspend fun postUsage(payload: String): Int

internal interface UsageStorage {
    val installationId: String
    var pendingUsage: String
}

/** A bounded, ordered outbox. Only the single writer mutates the queue and diagnostics. */
internal class UsageDelivery(
    private val scope: CoroutineScope,
    private val storage: UsageStorage,
    private val wait: suspend (Long) -> Unit = { delay(it) },
    private val upload: suspend (String) -> Int = ::postUsage,
) {
    private val writer = Dispatchers.IO.limitedParallelism(1)
    private val pending = ArrayDeque<String>()
    private var restored = false
    private var sending: Job? = null
    private val issues = mutableMapOf<String, Int>()

    // Never log a request, response, identifier or exception text. Attach counters to the
    // next new product event, not a synthetic visit, and keep retries byte-for-byte stable.
    private fun report(reason: String) {
        val count = (issues[reason] ?: 0) + 1
        issues[reason] = count
        if (count == 1) println("PostHog delivery: $reason")
    }

    private fun validated(line: String): JsonObject? {
        val event = runCatching { Json.parseToJsonElement(line).jsonObject }.getOrNull()
        fun field(key: String) = (event?.get(key) as? JsonPrimitive)?.takeIf { it.isString }?.content
        if (field("event").isNullOrBlank() || field("distinct_id") != storage.installationId ||
            field("uuid")?.let { Uuid.parseOrNull(it) } == null || event?.get("properties") !is JsonObject
        ) {
            report("invalid_event")
            return null
        }
        return event
    }

    private fun restore() {
        if (restored) return
        val saved = try {
            storage.pendingUsage
        } catch (_: Exception) {
            report("read_failed")
            return // Don't overwrite a temporarily unreadable outbox.
        }
        val older = saved.lineSequence().filter { it.isNotBlank() && validated(it) != null }.toList()
        pending.addAll(0, older)
        restored = true
        trim()
    }

    private fun trim() {
        while (pending.size > 1000) {
            pending.removeFirst()
            report("evicted")
        }
    }

    fun enqueue(event: String) {
        scope.launch(writer) {
            restore()
            val parsed = validated(event) ?: return@launch
            val line = if (issues.isEmpty()) event else {
                val props = parsed.getValue("properties").jsonObject + issues.mapKeys { "delivery_${it.key}" }
                    .mapValues { JsonPrimitive(it.value) }
                issues.clear()
                JsonObject(parsed + ("properties" to JsonObject(props))).toString()
            }
            pending.addLast(line)
            trim()
            save()
            if (sending?.isActive != true) sending = scope.launch(writer) { flush() }
        }
    }

    private fun save() {
        if (!restored) return
        try {
            storage.pendingUsage = pending.joinToString("\n")
        } catch (_: Exception) {
            report("write_failed") // Keep the in-memory queue available for upload.
        }
    }

    private suspend fun flush() {
        wait(750) // Coalesce related transitions, including cold start and first screen.
        var retryMs = 5_000L
        var limit = 50
        while (pending.isNotEmpty()) {
            restore()
            val batch = pending.take(limit)
            val body = """{"api_key":"$PROJECT_TOKEN","batch":[${batch.joinToString(",")}]}"""
            val status = try {
                withContext(Dispatchers.IO) { upload(body) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                0 // Offline or timed out.
            }
            when (status) {
                in 200..299 -> Unit
                400, 413, 422 -> {
                    // PostHog rejects an entire invalid batch. Isolate one bad record
                    // without discarding its neighbours or changing the send order.
                    if (batch.size > 1) {
                        limit = batch.size / 2
                        continue
                    }
                    report("rejected_$status")
                }
                else -> {
                    // Auth, billing and endpoint errors affect the project, not one event.
                    report(if (status == 0) "offline" else "http_$status")
                    wait(retryMs)
                    retryMs = (retryMs * 2).coerceAtMost(300_000L)
                    continue
                }
            }
            // Entries may have been evicted while this request was in flight.
            for (event in batch) if (pending.firstOrNull() == event) pending.removeFirst()
            save()
            retryMs = 5_000L
            limit = 50
        }
    }
}
