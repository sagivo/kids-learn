package dev.littlegrove

import kotlinx.coroutines.*

// Public capture token, not a personal API key. Keep web/usage.js in sync.
internal const val POSTHOG_CAPTURE = "https://us.i.posthog.com/batch/"
private const val PROJECT_TOKEN = "phc_AFbVaNT753YUMx68BQb4Lrwc3o67ddobXWYySgEQ6ehL"
internal expect suspend fun postUsage(payload: String): Int

internal interface UsageStorage {
    val installationId: String
    var pendingUsage: String
}

/** A bounded, ordered outbox. Storage and upload never block the UI or profile saves. */
internal class UsageDelivery(
    private val scope: CoroutineScope,
    private val storage: UsageStorage,
    private val upload: suspend (String) -> Int = ::postUsage,
) {
    private val writer = Dispatchers.IO.limitedParallelism(1)
    private val pending by lazy {
        val saved = runCatching { storage.pendingUsage }.getOrDefault("")
        ArrayDeque(saved.lines().filter { it.isNotBlank() }.takeLast(1000))
    }
    private var sending: Job? = null

    fun enqueue(event: String) {
        scope.launch(writer) {
            if (pending.size >= 1000) pending.removeFirst()
            pending.addLast(event)
            save()
            if (sending?.isActive != true) sending = scope.launch(writer) { flush() }
        }
    }

    private fun save() {
        runCatching { storage.pendingUsage = pending.joinToString("\n") }
    }

    private suspend fun flush() {
        delay(750) // Coalesce related transitions, including cold start and first screen.
        var retryMs = 5_000L
        while (pending.isNotEmpty()) {
            val batch = pending.take(50)
            val body = """{"api_key":"$PROJECT_TOKEN","batch":[${batch.joinToString(",")}]}"""
            val status = try {
                withContext(Dispatchers.IO) { upload(body) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                0 // Offline or timed out. Retry with the same event UUIDs.
            }
            if (status in 200..299 || status in 400..499 && status !in listOf(408, 429)) {
                // Entries may have been evicted while this request was in flight.
                for (event in batch) if (pending.firstOrNull() == event) pending.removeFirst()
                save()
                retryMs = 5_000L
            } else {
                delay(retryMs)
                retryMs = (retryMs * 2).coerceAtMost(300_000L)
            }
        }
    }
}
