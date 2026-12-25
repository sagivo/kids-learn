package dev.littlegrove.ui

import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.pm.PackageInfoCompat
import dev.littlegrove.shared.BuildConfig

@Suppress("DEPRECATION") // Compatibility overloads for Android 8–12.
@Composable
internal actual fun installedApp(): InstalledApp {
    val context = LocalContext.current
    return remember(context) {
        val pm = context.packageManager
        val id = context.packageName
        val info = pm.getPackageInfo(id, 0)
        val installer = if (Build.VERSION.SDK_INT >= 30) pm.getInstallSourceInfo(id).installingPackageName
            else pm.getInstallerPackageName(id)
        InstalledApp(
            "${info.versionName} (${PackageInfoCompat.getLongVersionCode(info)})",
            androidChannel(BuildConfig.BUILD_TYPE, installer),
        )
    }
}

internal fun androidChannel(variant: String, installer: String?) = when {
    variant == "preview" -> UpdateChannel.PREVIEW
    variant == "release" && installer == "com.android.vending" -> UpdateChannel.PLAY
    else -> UpdateChannel.LOCAL
}
