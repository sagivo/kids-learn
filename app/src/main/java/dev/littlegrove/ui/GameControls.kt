package dev.littlegrove.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import dev.littlegrove.GroveModel
import dev.littlegrove.Page
import dev.littlegrove.games.*
import dev.littlegrove.learn.Child
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.ZonedDateTime

/** Refresh a menu left open at midnight, or resumed on a different day. */
@Composable
internal fun gameDay(): Long {
    val owner = LocalLifecycleOwner.current
    val day by produceState(LocalDate.now().toEpochDay(), owner) {
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                val now = ZonedDateTime.now()
                value = now.toLocalDate().toEpochDay()
                delay(now.untilTomorrow())
            }
        }
    }
    return day
}

@Composable
fun GameControls(model: GroveModel, page: Page.GameControls) {
    val kid = model.current ?: return
    val s = LocalStage.current
    val lang = strings
    val today = gameDay()
    val columns = if (s.w >= 820.dp && LocalDensity.current.fontScale <= 1.3f) 2 else 1
    val gap = s.unit(20).coerceAtLeast(12.dp)
    TopRow {
        CircleAction(Mark.BACK, lang.back) { model.back() }
        if (s.w < 480.dp) Words(lang.gameSettingsTitle, 18.sp, Modifier.weight(1f), face = Display, fit = true, lines = 2)
        else Heading(lang.gameSettingsTitle, s.font(38), Modifier.weight(1f))
        Action(
            if (model.savingProfile) lang.saving else lang.saveChanges,
            Modifier.widthIn(max = s.w * .42f), icon = Mark.CHECK, primary = true,
            enabled = !model.savingProfile, onClick = model::saveGames,
        )
    }
    Column(
        Modifier.fillMaxSize().padding(top = s.touch + s.top + gap, start = s.margin, end = s.margin)
            .verticalScroll(rememberScrollState()).padding(bottom = s.margin),
        verticalArrangement = Arrangement.spacedBy(gap),
    ) {
        Row(
            Modifier.fillMaxWidth().raised(22.dp).padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically,
        ) {
            Portrait(kid.buddy, s.touch)
            Column(Modifier.weight(1f)) {
                Words(kid.name, 22.sp, face = Display, align = TextAlign.Start, lines = 2)
                Words(
                    lang.text(
                        "Choose games and daily limits for this child. Time resets at local midnight. Changing a limit keeps time already used.",
                        "בחרו משחקים וזמן יומי לפרופיל הזה. הזמן מתאפס בחצות לפי השעון המקומי. שינוי המגבלה שומר את הזמן שכבר נוצל.",
                        "Выберите игры и дневные лимиты для этого ребёнка. Время обнуляется в местную полночь. Изменение лимита сохраняет уже потраченное время.",
                    ), 15.sp, color = Muted, align = TextAlign.Start, lines = Int.MAX_VALUE,
                )
            }
        }
        Game.entries.chunked(columns).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                row.forEach { game ->
                    val settings = page.draft[game] ?: GameSettings()
                    SettingsCard(kid, game, settings, today, Modifier.weight(1f)) {
                        if (!model.savingProfile) page.draft = page.draft + (game to it)
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsCard(
    child: Child, game: Game, settings: GameSettings, day: Long,
    modifier: Modifier, change: (GameSettings) -> Unit,
) {
    val lang = strings
    val name = lang.gameName(game)
    val seconds = child.usage(game, day).millis / 1000
    val time = lang.formula("${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')}")
    val used = lang.text("Used today: $time", "היום נוצלו: $time", "Сегодня: $time")
    val level = settings.level ?: child.age
    Column(
        modifier.raised(24.dp).padding(if (LocalStage.current.w < 360.dp) 12.dp else 18.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(settings.enabled, role = Role.Switch) {
                change(settings.copy(enabled = it))
            },
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Words(name, 23.sp, Modifier.weight(1f), DarkTeal, Display, TextAlign.Start, lines = 2)
            Switch(settings.enabled, onCheckedChange = null, colors = SwitchDefaults.colors(checkedTrackColor = Teal))
        }
        Words(lang.skill(game), 16.sp, color = Muted, align = TextAlign.Start, lines = Int.MAX_VALUE)
        Words(
            lang.text("Daily limit  •  $used", "מגבלה יומית  •  $used", "Лимит в день  •  $used"),
            15.sp, align = TextAlign.Start, lines = Int.MAX_VALUE,
        )
        Row(
            Modifier.fillMaxWidth().background(Color(0xFFE4F1E9), RoundedCornerShape(16.dp)),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            for (delta in listOf(-1, 1)) {
                val next = settings.minutes + delta
                val action = if (delta < 0) lang.text("One minute less", "דקה פחות", "На минуту меньше")
                    else lang.text("One minute more", "דקה יותר", "На минуту больше")
                Box(
                    Modifier.size(52.dp).tap("$name: $action", next in 1..30) { change(settings.copy(minutes = next)) },
                    contentAlignment = Alignment.Center,
                ) {
                    Words(if (delta < 0) "−" else "+", 26.sp, color = if (next in 1..30) Ink else Muted.copy(.5f), fit = true)
                }
                if (delta < 0) Words(lang.minutes(settings.minutes), 20.sp, Modifier.weight(1f), fit = true)
            }
        }
        val difficulty = lang.text("Level by age", "רמה לפי גיל", "Уровень по возрасту")
        Words("$difficulty: ${lang.challenge(game, level)}", 15.sp, align = TextAlign.Start, lines = Int.MAX_VALUE)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            for (age in listOf(null, 3, 4, 5, 6)) {
                val active = settings.level == age
                val label = age?.toString() ?: lang.autoLevel
                val width = if (age == null) Modifier.weight(1f) else Modifier.width(48.dp)
                Box(
                    width.height(48.dp).semantics { selected = active }.tap("$name: $label") { change(settings.copy(level = age)) }
                        .background(if (active) Teal else Color(0xFFE4F1E9), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center,
                ) { Words(label, 16.sp, color = if (active) Color.White else Ink, lines = 2, fit = true) }
            }
        }
    }
}
