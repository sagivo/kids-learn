package dev.littlegrove.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import dev.littlegrove.learn.Language

private val LocalLanguage = staticCompositionLocalOf { Language.EN }
private val LocalSelection = staticCompositionLocalOf<Language?> { null }
private val LocalSelect = staticCompositionLocalOf<(Language?) -> Unit> { error("Missing language picker") }
val strings: Language @Composable get() = LocalLanguage.current

@Composable
internal expect fun WithLanguage(content: @Composable () -> Unit)

@Composable
internal fun ProvideLanguage(
    language: Language, selected: Language?, select: (Language?) -> Unit, content: @Composable () -> Unit,
) {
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
