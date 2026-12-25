package dev.littlegrove.ui

import android.app.LocaleManager
import android.content.Context
import android.os.Build
import android.os.LocaleList
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.edit
import dev.littlegrove.learn.Language

@Composable
internal actual fun WithLanguage(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val locales = LocalConfiguration.current.locales
    val prefs = remember(context) { context.getSharedPreferences("language", Context.MODE_PRIVATE) }
    val legacy = remember(prefs) { Language.from(prefs.getString("tag", null)) }
    val manager = if (Build.VERSION.SDK_INT >= 33) context.getSystemService(LocaleManager::class.java) else null
    val system = if (Build.VERSION.SDK_INT >= 33 && manager != null) manager.systemLocales else locales
    var selected by remember(locales) {
        mutableStateOf(if (Build.VERSION.SDK_INT >= 33 && manager != null) {
            Language.from(manager.applicationLocales[0]?.language) ?: legacy
        } else legacy)
    }
    val select: (Language?) -> Unit = { choice ->
        if (Build.VERSION.SDK_INT >= 33 && manager != null) {
            manager.applicationLocales = LocaleList.forLanguageTags(choice?.tag.orEmpty())
            prefs.edit { remove("tag") }
        } else {
            prefs.edit { putString("tag", choice?.tag) }
        }
        // Selecting the current system language may leave the configuration unchanged.
        selected = choice
    }
    // Transfer a stored choice once when a device upgrades to Android 13.
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33 && manager != null && legacy != null) select(selected)
    }
    val language = selected ?: (0 until system.size()).firstNotNullOfOrNull { Language.from(system[it].language) } ?: Language.EN
    ProvideLanguage(language, selected, select, content)
}
