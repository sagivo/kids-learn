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
    override val installationId = installationId(defaults.stringForKey("installationId")) { id ->
        defaults.setObject(id, forKey = "installationId")
    }

    private val queue = folder.path + "/usage.jsonl"
    override var pendingUsage: String
        get() = NSString.stringWithContentsOfFile(queue, NSUTF8StringEncoding, null).orEmpty()
        set(value) { writeFile(queue, value) }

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
