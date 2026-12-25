@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class, kotlinx.cinterop.BetaInteropApi::class)

package dev.littlegrove

import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine
import platform.Foundation.*

internal actual val usagePlatform = "ios"

private val usageSession by lazy {
    val config = NSURLSessionConfiguration.ephemeralSessionConfiguration
    config.HTTPShouldSetCookies = false
    config.timeoutIntervalForResource = 10.0
    NSURLSession.sessionWithConfiguration(config)
}

internal actual suspend fun postUsage(payload: String): Int = suspendCancellableCoroutine { continuation ->
    val request = NSMutableURLRequest.requestWithURL(NSURL.URLWithString(POSTHOG_CAPTURE)!!)
    request.HTTPMethod = "POST"
    request.setValue("application/json", forHTTPHeaderField = "Content-Type")
    request.setValue("PipAndMaple/iOS", forHTTPHeaderField = "User-Agent")
    request.HTTPBody = NSString.create(string = payload).dataUsingEncoding(NSUTF8StringEncoding)
    val task = usageSession.dataTaskWithRequest(request) { _, response, error ->
        val status = (response as? NSHTTPURLResponse)?.statusCode?.toInt()
        continuation.resume(if (error == null) status ?: 0 else 0)
    }
    continuation.invokeOnCancellation { task.cancel() }
    task.resume()
}
