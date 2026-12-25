package dev.littlegrove.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Switch
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.littlegrove.GroveModel
import dev.littlegrove.Page
import dev.littlegrove.games.gameSettingsTitle
import dev.littlegrove.learn.*
import kotlin.random.Random

private const val SUPPORT_EMAIL = "support@pipandmaple.com"

@Composable
fun AdultGate(model: GroveModel, gate: Page.Gate) {
    val s = LocalStage.current
    var a by rememberSaveable { mutableIntStateOf(Random.nextInt(22, 58)) }
    val b by rememberSaveable { mutableIntStateOf(Random.nextInt(13, 38)) }
    var firstDigit by rememberSaveable { mutableStateOf("") }
    val beside = s.short && s.w >= 520.dp
    val spacing = Arrangement.spacedBy(s.unit(14).coerceAtLeast(9.dp))
    val prompt = @Composable { modifier: Modifier ->
        Column(modifier, verticalArrangement = spacing, horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Mark.LOCK, s.unit(40), Teal)
            Words(strings.gate, s.font(38), face = Display, fit = true)
            Words(strings.enterAnswer, s.font(22), color = Muted, lines = 2)
            Words(strings.formula("$a + $b = ${firstDigit.ifEmpty { "_" }}_"), s.font(43), face = Display, fit = true)
        }
    }
    val keypad = @Composable { modifier: Modifier ->
        Column(modifier, verticalArrangement = spacing) {
            for (row in listOf("123", "456", "789", " 0×")) {
                Row(horizontalArrangement = Arrangement.spacedBy(s.unit(15))) {
                    row.forEach { key ->
                        if (key == ' ') Spacer(Modifier.weight(1f))
                        else Box(
                            Modifier.weight(1f).height(s.touch).tap(if (key == '×') strings.clear else null) {
                                when {
                                    key == '×' -> firstDigit = ""
                                    firstDigit.isEmpty() -> firstDigit = "$key"
                                    "$firstDigit$key".toInt() == a + b ->
                                        if (gate.games) model.gameControls() else model.go(Page.Parents)
                                    else -> {
                                        firstDigit = ""
                                        a = Random.nextInt(22, 58)
                                    }
                                }
                            }.raised(s.unit(18), Color(0xFFE1F4ED), Color(0xFFC3E6DB), 3.dp),
                            contentAlignment = Alignment.Center,
                        ) { Words("$key", s.font(29), face = Display, fit = true) }
                    }
                }
            }
        }
    }
    TopRow { CircleAction(Mark.BACK, strings.back) { model.back() } }
    Column(
        Modifier.fillMaxSize().padding(horizontal = if (beside) s.touch + s.margin else s.margin)
            .verticalScroll(rememberScrollState()).padding(vertical = if (s.wide) s.unit(12) else s.touch + s.margin),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val card = Modifier.width(if (beside) 580.dp else s.unit(460).coerceAtLeast(298.dp))
            .raised(s.unit(40)).padding(s.unit(32).coerceAtLeast(12.dp))
        if (beside) Row(
            card, horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically,
        ) {
            prompt(Modifier.weight(1f))
            LeftToRight { keypad(Modifier.weight(1f)) }
        } else Column(card, verticalArrangement = spacing) {
            prompt(Modifier.fillMaxWidth())
            LeftToRight { keypad(Modifier.fillMaxWidth()) }
        }
    }
}

@Composable
fun ParentView(model: GroveModel) {
    val kid = model.current ?: return
    val s = LocalStage.current
    val largePrint = LocalDensity.current.fontScale > 1.3f
    val separateSwitch = s.w < if (largePrint) 820.dp else 620.dp
    TopRow {
        CircleAction(Mark.BACK, strings.backToLearning) { model.back() }
        if (s.w >= 520.dp) Spacer(Modifier.weight(1f))
        val button = if (s.w < 520.dp) Modifier.weight(1f) else Modifier
        Action(strings.gameSettingsTitle, button, icon = Mark.CLOCK, onClick = model::gameControls)
        Action(strings.editProfile, button, icon = Mark.EDIT) { model.go(Page.Edit) }
    }
    Column(
        Modifier.fillMaxSize().padding(top = s.touch + s.top + s.unit(18), start = s.margin, end = s.margin)
            .verticalScroll(rememberScrollState()).padding(bottom = s.margin),
        verticalArrangement = Arrangement.spacedBy(s.unit(18)),
    ) {
        Column(
            Modifier.fillMaxWidth().raised(s.unit(32)).padding(s.unit(22)),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Portrait(kid.buddy, s.touch)
                Column(Modifier.weight(1f)) {
                    Words(kid.name, s.font(31), face = Display, lines = 2, align = TextAlign.Start)
                    Words(strings.age(kid.age), 15.sp, color = Muted, align = TextAlign.Start, lines = Int.MAX_VALUE)
                }
                if (!separateSwitch) MotionSetting(model)
            }
            if (separateSwitch) MotionSetting(model)
            Words(
                strings.progressHelp,
                16.sp, color = Muted, align = TextAlign.Start, lines = Int.MAX_VALUE,
            )
            ExternalLink(strings.researchLink, "https://pipandmaple.com/research")
        }
        if (s.wide && s.w >= (if (largePrint) 1000.dp else 720.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(s.unit(22))) {
                for (trail in Trail.entries) ProgressCard(model, kid, trail, Modifier.weight(1f))
            }
        } else for (trail in Trail.entries) ProgressCard(model, kid, trail, Modifier.fillMaxWidth())
        Column(
            Modifier.fillMaxWidth().raised(s.unit(32)).padding(s.unit(22).coerceAtLeast(14.dp)),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Words(strings.bookTitle, 22.sp, color = Trail.READING.dark, face = Display, align = TextAlign.Start, lines = 2)
            Words(strings.bookHelp, 16.sp, align = TextAlign.Start, lines = Int.MAX_VALUE)
        }
        Words(
            strings.guideHelp,
            15.sp, Modifier.fillMaxWidth().background(Cream, RoundedCornerShape(24.dp)).padding(18.dp),
            color = Muted, align = TextAlign.Start, lines = Int.MAX_VALUE,
        )
        Column(
            Modifier.fillMaxWidth().raised(s.unit(32)).padding(s.unit(22)),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            val app = installedApp()
            val title = strings.text("App updates", "עדכוני אפליקציה", "Обновления приложения")
            Words("$title · ${strings.formula(app.version)}", 20.sp, face = Display, align = TextAlign.Start, lines = Int.MAX_VALUE)
            Words(app.channel.instructions(strings), 16.sp, align = TextAlign.Start, lines = Int.MAX_VALUE)
            app.channel.url?.let { url ->
                val label = when (app.channel) {
                    UpdateChannel.PREVIEW -> strings.text("Preview downloads", "הורדת גרסאות תצוגה מקדימה", "Предварительные версии")
                    UpdateChannel.PLAY -> "Google Play"
                    else -> "App Store"
                }
                ExternalLink(label, url)
            }
        }
        Column(Modifier.fillMaxWidth().raised(s.unit(32)).padding(horizontal = s.unit(22), vertical = 8.dp)) {
            ExternalLink(
                "${strings.emailSupport}\n\u2066$SUPPORT_EMAIL\u2069",
                "mailto:$SUPPORT_EMAIL",
                strings.emailUnavailable,
            )
            Words(
                strings.text(
                    "The app automatically sends usage events to PostHog. A shared installation ID links visits across all profiles. Names, answers and drawings stay on this device.",
                    "האפליקציה שולחת נתוני שימוש באופן אוטומטי ל־PostHog. מזהה התקנה משותף מקשר בין ביקורים בכל הפרופילים. שמות, תשובות וציורים נשארים במכשיר הזה.",
                    "Приложение автоматически отправляет данные об использовании в PostHog. Общий идентификатор установки связывает посещения всех профилей. Имена, ответы и рисунки остаются на устройстве.",
                ),
                15.sp, color = Muted, align = TextAlign.Start, lines = Int.MAX_VALUE,
            )
            ExternalLink(strings.privacyLink, "https://pipandmaple.com/privacy")
            ExternalLink(strings.termsLink, "https://pipandmaple.com/terms")
        }
    }
}

@Composable
private fun ExternalLink(
    label: String,
    url: String,
    failureMessage: String = "${strings.browserUnavailable}\n$url",
) {
    val uriHandler = LocalUriHandler.current
    var unavailable by remember { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).tap {
            try {
                uriHandler.openUri(url)
                unavailable = false
            } catch (_: Exception) {
                unavailable = true // External apps may be restricted on a child's device.
            }
        },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(Mark.GLOBE, 22.dp, DarkTeal)
        Words(label, 16.sp, color = DarkTeal, align = TextAlign.Start, lines = Int.MAX_VALUE)
    }
    if (unavailable) Words(
        failureMessage,
        15.sp, color = Muted, align = TextAlign.Start, lines = Int.MAX_VALUE,
    )
}

@Composable
private fun MotionSetting(model: GroveModel) {
    Row(
        Modifier.heightIn(min = 48.dp).toggleable(
            model.family.reduceMotion, role = Role.Switch, onValueChange = { model.toggleMotion() },
        ),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Words(strings.reduceMotion, 16.sp, Modifier.weight(1f, false), lines = 2)
        Switch(model.family.reduceMotion, onCheckedChange = null)
    }
}

@Composable
private fun ProgressCard(model: GroveModel, kid: Child, trail: Trail, modifier: Modifier) {
    val s = LocalStage.current
    val progress = kid.progress(trail, strings)
    val current = progress.session?.turn?.takeUnless { it.solved }
    val upcoming = current?.item ?: Coach.recommend(trail, progress)
    val lang = strings
    val idea = practiceIdea(trail, progress, lang)
    val label = lang.label(idea.item)
    Column(
        modifier.raised(s.unit(32)).padding(s.unit(22).coerceAtLeast(14.dp)),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Words(lang.title(trail), s.font(32), color = trail.dark, face = Display, fit = true)
        if (trail == Trail.MATH) {
            val stage = progress.mathStage()
            val next = MathStage.entries.getOrNull(stage.ordinal + 1)
            Words(stage.title(lang), 19.sp, color = DarkTeal, face = Display, lines = 2)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                for (step in MathStage.entries) {
                    val color = when {
                        step < stage -> Teal
                        step == stage -> Orange
                        else -> Color(0xFFE3E6DA)
                    }
                    Spacer(Modifier.weight(1f).height(7.dp).background(color, RoundedCornerShape(4.dp)))
                }
            }
            if (next != null) Words(
                lang.text("Building toward", "מתקדמים לקראת", "Следующий этап") + ": " + next.title(lang),
                15.sp, color = Muted, align = TextAlign.Start, lines = Int.MAX_VALUE,
            )
        }
        Words(
            "${if (current == null) lang.next else lang.inProgress}: ${lang.label(upcoming)}",
            16.sp, color = Muted, align = TextAlign.Start, lines = Int.MAX_VALUE,
        )
        Spacer(Modifier.height(3.dp))
        Column(
            Modifier.fillMaxWidth().background(trail.wash, RoundedCornerShape(20.dp))
                .tap(lang.practice(label)) { model.start(trail, lang, idea.item.topic, idea.item) }
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Words(idea.context, 15.sp, color = trail.dark, align = TextAlign.Start, lines = Int.MAX_VALUE)
            Words(label, 20.sp, face = Display, align = TextAlign.Start, lines = Int.MAX_VALUE)
            Words(idea.suggestion, 16.sp, align = TextAlign.Start, lines = Int.MAX_VALUE)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                Icon(Mark.PLAY, 17.dp, trail.dark)
                Words(if (idea.resume) lang.continueActivity else lang.tryActivity, 16.sp, color = trail.dark, lines = Int.MAX_VALUE)
            }
        }
        Spacer(Modifier.height(3.dp))
        Topic.entries.filter { it.trail == trail }.forEach { topic ->
            // Tricky words belong to English spelling.
            val bank = Curriculum.topic(topic, lang).ifEmpty { return@forEach }
            val independent = bank.count { (progress.records[it.id]?.independent ?: 0) > 0 }
            HorizontalDivider(color = Color(0xFFE3E6DA))
            Row(
                Modifier.fillMaxWidth().heightIn(min = 48.dp).tap { model.start(trail, lang, topic) },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Column(Modifier.weight(1f)) {
                    Words(lang.title(topic), 17.sp, align = TextAlign.Start, lines = Int.MAX_VALUE)
                    if (progress.practiceFor(topic) != null) Words(lang.continuePractice, 14.sp, color = DarkTeal, lines = Int.MAX_VALUE)
                }
                Words(lang.formula("$independent / ${bank.size}"), 15.sp, color = Muted)
                Icon(Mark.RIGHT, 22.dp, trail.dark)
            }
        }
    }
}
