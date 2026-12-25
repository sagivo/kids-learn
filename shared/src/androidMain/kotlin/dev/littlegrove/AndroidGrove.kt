package dev.littlegrove

import android.animation.ValueAnimator
import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.edit

// Preserve the original preference file and key for in-place Android upgrades.
private class AndroidStorage(context: Context) : FamilyStorage {
    private val prefs = context.getSharedPreferences("family", Context.MODE_PRIVATE)
    private val analytics = context.getSharedPreferences("usage", Context.MODE_PRIVATE)
    override var pendingUsage: String
        get() = analytics.getString("pending", "").orEmpty()
        set(value) { check(analytics.edit().putString("pending", value).commit()) }
    override var lastAppVersion: String?
        get() = analytics.getString("lastAppVersion", null)
        set(value) { analytics.edit { putString("lastAppVersion", value) } }
    override val installationId = installationId(analytics.getString("installationId", null)) { id ->
        analytics.edit { putString("installationId", id) }
    }
    override fun read() = prefs.getString("children", null)
    override fun write(json: String): Boolean {
        val before = read()
        val saved = prefs.edit().putString("children", json).commit()
        // Even a failed commit changes the process's preferences cache.
        if (!saved) prefs.edit { putString("children", before) }
        return saved
    }
}

@Composable
fun AndroidGrove() {
    val context = LocalContext.current.applicationContext
    GroveApp(
        storage = { AndroidStorage(context) },
        audio = { AndroidAudio(context) },
        reduceMotion = { !ValueAnimator.areAnimatorsEnabled() },
    )
}
