@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class, kotlinx.cinterop.BetaInteropApi::class)

package dev.littlegrove

import androidx.compose.ui.window.ComposeUIViewController
import kotlinx.cinterop.useContents
import platform.Foundation.*
import platform.UIKit.*

fun mainViewController(): UIViewController = ComposeUIViewController {
    GroveApp(::IosStorage, ::IosAudio) { UIAccessibilityIsReduceMotionEnabled() }
}

// Keep progress on device, outside the user-visible Documents directory. Atomic
// replacement leaves the previous family intact if a save fails (e.g. disk full).
private class IosStorage : FamilyStorage {
    private val folder = NSURL.fileURLWithPath(NSHomeDirectory() + "/Library/Application Support/Grove")
    private val path = folder.path + "/children.json"

    private val defaults = NSUserDefaults.standardUserDefaults
    private val queue = folder.path + "/usage.jsonl"
    private val identity = folder.path + "/installation-id"
    private val files = NSFileManager.defaultManager

    // Defaults can follow a backup to another phone. Only migrate a legacy key
    // when this device still has the original, backup-excluded app data.
    override val installationId: String = run {
        val current = NSString.stringWithContentsOfFile(identity, NSUTF8StringEncoding, null)
        val legacy = defaults.stringForKey("installationId")
        val localData = files.fileExistsAtPath(path) || files.fileExistsAtPath(queue)
        var saved = true
        val id = installationId(current, legacy, localData) {
            saved = writeFile(identity, it)
            if (!localData) defaults.removeObjectForKey("lastAppVersion")
        }
        if (saved) defaults.removeObjectForKey("installationId")
        else println("PostHog delivery: installation_id_write_failed")
        id
    }

    override var lastAppVersion: String?
        get() = defaults.stringForKey("lastAppVersion")
        set(value) { defaults.setObject(value, forKey = "lastAppVersion") }

    override var pendingUsage: String
        get() = if (!files.fileExistsAtPath(queue)) "" else
            checkNotNull(NSString.stringWithContentsOfFile(queue, NSUTF8StringEncoding, null))
        set(value) { check(writeFile(queue, value)) }

    override fun read(): String? = NSString.stringWithContentsOfFile(path, NSUTF8StringEncoding, null)

    override fun write(json: String) = writeFile(path, json)

    private fun writeFile(path: String, json: String): Boolean {
        if (!NSFileManager.defaultManager.createDirectoryAtURL(folder, true, null, null)) return false
        if (!folder.setResourceValue(NSNumber(bool = true), NSURLIsExcludedFromBackupKey, null)) return false
        return NSString.create(string = json).writeToFile(path, true, NSUTF8StringEncoding, null)
    }
}

internal actual fun characterPrefix(text: String, limit: Int): String {
    val string = NSString.create(string = text)
    var end = 0
    repeat(limit) {
        if (end == text.length) return text
        val next = string.rangeOfComposedCharacterSequenceAtIndex(end.toULong()).useContents {
            (location + length).toInt()
        }
        if (next > 256) return text.take(end)
        end = next
    }
    return text.take(end)
}

internal fun mediaUrl(file: String) = NSURL.fileURLWithPath("${NSBundle.mainBundle.resourcePath}/media/$file")
