package dev.littlegrove.ui

import android.app.LocaleManager
import android.content.Context
import android.os.Build
import android.os.LocaleList
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.edit
import dev.littlegrove.learn.Language

private val LocalLanguage = staticCompositionLocalOf { Language.EN }
private val LocalSelection = staticCompositionLocalOf<Language?> { null }
private val LocalSelect = staticCompositionLocalOf<(Language?) -> Unit> { error("Missing language picker") }
val strings: Language @Composable get() = LocalLanguage.current

@Composable
fun WithLanguage(content: @Composable () -> Unit) {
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
    CompositionLocalProvider(
        LocalLanguage provides language,
        LocalSelection provides selected,
        LocalSelect provides select,
        LocalLayoutDirection provides if (language == Language.HE) LayoutDirection.Rtl else LayoutDirection.Ltr,
        content = content,
    )
}

@Composable
fun LeftToRight(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr, content = content)
}

@Composable
fun LanguageButton() {
    var open by remember { mutableStateOf(false) }
    val current = LocalSelection.current
    val select = LocalSelect.current
    val voice = LocalVoice.current
    CircleAction(Mark.GLOBE, strings.language) {
        voice.stop()
        open = true
    }
    if (open) Dialog(onDismissRequest = { open = false }) {
        Column(
            Modifier.fillMaxWidth().raised(28.dp).verticalScroll(rememberScrollState()).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Words(strings.language, 24.sp, face = Display, fit = true)
            Spacer(Modifier.height(8.dp))
            for (choice in listOf(null) + Language.entries) {
                val active = current == choice
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 52.dp).semantics { selected = active }
                        .tap {
                            open = false
                            select(choice)
                        }.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Words(choice?.nativeName ?: strings.system, 19.sp, Modifier.weight(1f), fit = true)
                    if (active) Icon(Mark.CHECK, 24.dp, Teal) else Spacer(Modifier.width(24.dp))
                }
            }
        }
    }
}
