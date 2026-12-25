@file:OptIn(kotlin.experimental.ExperimentalNativeApi::class)

package dev.littlegrove.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import platform.Foundation.NSBundle
import kotlin.native.Platform

@Composable
internal actual fun installedApp(): InstalledApp = remember {
    val bundle = NSBundle.mainBundle
    val version = bundle.objectForInfoDictionaryKey("CFBundleShortVersionString")
    val build = bundle.objectForInfoDictionaryKey("CFBundleVersion")
    val channel = iosChannel(Platform.isDebugBinary, bundle.bundleIdentifier, bundle.appStoreReceiptURL?.lastPathComponent)
    InstalledApp("$version ($build)", channel)
}

// Receipt location is only a hint for which instructions to show, not a purchase check.
internal fun iosChannel(debug: Boolean, bundleId: String?, receipt: String?) = when {
    debug || bundleId != "dev.littlegrove" -> UpdateChannel.LOCAL
    receipt == "sandboxReceipt" -> UpdateChannel.TESTFLIGHT
    receipt == "receipt" -> UpdateChannel.APP_STORE
    else -> UpdateChannel.LOCAL
}
