package dev.littlegrove.ui

import androidx.compose.runtime.Composable
import dev.littlegrove.learn.Language

internal data class InstalledApp(val version: String, val channel: UpdateChannel)

@Composable
internal expect fun installedApp(): InstalledApp

// Only the distributor can install updates. Never poll a server from the game or
// send a preview user to a differently signed Play build.
internal enum class UpdateChannel(val url: String? = null) {
    PLAY("https://play.google.com/store/apps/details?id=dev.littlegrove"),
    APP_STORE("https://apps.apple.com/app/id6851915075"),
    TESTFLIGHT,
    PREVIEW("https://pipandmaple.com/#install"),
    LOCAL;

    fun instructions(lang: Language) = when (this) {
        PLAY -> lang.text(
            "For automatic updates, open this app in Google Play, tap ⋮ and turn on Enable auto update.",
            "לעדכונים אוטומטיים, פתחו את דף האפליקציה ב-Google Play, לחצו על ⋮ והפעילו עדכון אוטומטי.",
            "Чтобы получать обновления автоматически, откройте приложение в Google Play, нажмите ⋮ и включите автообновление.",
        )
        APP_STORE -> lang.text(
            "For automatic updates, find App Store in Settings and turn on App Updates.",
            "לעדכונים אוטומטיים, חפשו את App Store בהגדרות והפעילו עדכוני יישומים.",
            "Для автоматических обновлений найдите App Store в настройках и включите обновления приложений.",
        )
        TESTFLIGHT -> lang.text(
            "Open Pip and Maple in TestFlight and turn on Automatic Updates.",
            "פתחו את Pip and Maple ב-TestFlight והפעילו עדכונים אוטומטיים.",
            "Откройте Pip and Maple в TestFlight и включите автоматические обновления.",
        )
        PREVIEW -> lang.text(
            "Preview APKs don’t update automatically. Install a newer preview over this copy. Uninstalling erases progress.",
            "גרסת התצוגה המקדימה לא מתעדכנת אוטומטית. התקינו גרסה חדשה מעל הגרסה הקיימת. הסרת האפליקציה תמחק את ההתקדמות.",
            "Предварительная версия APK не обновляется автоматически. Установите новую версию поверх этой. При удалении приложения прогресс будет потерян.",
        )
        LOCAL -> lang.text(
            "For this installation, get updates from the original installer. Don’t uninstall the app or you’ll lose progress.",
            "לקבלת עדכונים, פנו למקור שממנו הותקנה האפליקציה. הסרת האפליקציה תמחק את ההתקדמות.",
            "Обновляйте приложение из того же источника, откуда вы его установили. При удалении приложения прогресс будет потерян.",
        )
    }
}
