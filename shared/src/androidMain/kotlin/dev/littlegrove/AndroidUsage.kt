package dev.littlegrove

import java.net.HttpURLConnection
import java.net.URL

internal actual val usagePlatform = "android"

internal actual suspend fun postUsage(payload: String): Int {
    val connection = URL(POSTHOG_CAPTURE).openConnection() as HttpURLConnection
    try {
        connection.requestMethod = "POST"
        connection.connectTimeout = 5000
        connection.readTimeout = 5000
        connection.instanceFollowRedirects = false
        connection.useCaches = false
        connection.doOutput = true
        connection.setRequestProperty("Content-Type", "application/json")
        connection.setRequestProperty("User-Agent", "PipAndMaple/Android")
        connection.outputStream.use { it.write(payload.encodeToByteArray()) }
        return connection.responseCode
    } finally {
        connection.disconnect()
    }
}
