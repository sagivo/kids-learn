package dev.littlegrove.ui

import androidx.compose.runtime.*
import dev.littlegrove.learn.Language
import platform.Foundation.NSLocale
import platform.Foundation.NSUserDefaults
import platform.Foundation.preferredLanguages

@Composable
internal actual fun WithLanguage(content: @Composable () -> Unit) {
    val defaults = NSUserDefaults.standardUserDefaults
    var selected by remember { mutableStateOf(Language.from(defaults.stringForKey("language"))) }
    val system = NSLocale.preferredLanguages.firstNotNullOfOrNull {
        Language.from((it as String).substringBefore('-'))
    }
    ProvideLanguage(selected ?: system ?: Language.EN, selected, { choice ->
        defaults.setObject(choice?.tag, forKey = "language")
        selected = choice
    }, content)
}
