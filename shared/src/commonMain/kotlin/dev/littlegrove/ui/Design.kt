package dev.littlegrove.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.littlegrove.GroveModel
import dev.littlegrove.Voice
import dev.littlegrove.learn.Buddy
import dev.littlegrove.learn.Trail
import dev.littlegrove.resources.*
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.Font
import org.jetbrains.compose.resources.FontResource
import org.jetbrains.compose.resources.painterResource

data class Stage(val w: Dp, val h: Dp) {
    val wide = w >= h
    val small = minOf(w, h) < 540.dp
    val short = wide && h < 480.dp
    // A phone on its side has room for navigation above the guide.
    // Keep at least 280 dp beside it for the board, including a five-column frame.
    val sideNavigation = short && w >= 520.dp
    private val factor = (if (wide) minOf(w.value / 1200, h.value / 750)
        else minOf(w.value / 740, h.value / 1110)).coerceIn(.45f, 1.55f)
    fun unit(n: Int) = (factor * n).dp
    fun font(n: Int) = (maxOf(.62f, factor) * n).sp
    val touch = unit(60).coerceAtLeast(48.dp)
    val margin = unit(30).coerceAtLeast(14.dp)
    val top = unit(22).coerceAtLeast(10.dp)
}

val LocalStage = staticCompositionLocalOf<Stage> { error("No stage") }
val LocalVoice = staticCompositionLocalOf<Voice> { error("No guide") }
val LocalCalm = staticCompositionLocalOf { false }

val Ink = Color(0xFF153F45)
val Muted = Color(0xFF4D6867)
val Cream = Color(0xFFFFFCF2)
val Teal = Color(0xFF087F6E)
val DarkTeal = Color(0xFF096457)
val Purple = Color(0xFF7952CE)
val Orange = Color(0xFFDE681F)
val Butter = Color(0xFFFFCC4E)
val Trail.accent get() = if (this == Trail.READING) Purple else Orange
val Trail.wash get() = if (this == Trail.READING) Color(0xFFF0E8FF) else Color(0xFFFFECCB)
val Trail.dark get() = if (this == Trail.READING) Color(0xFF553999) else Color(0xFFAC461C)

@Composable
private fun rounded(res: FontResource, weight: Int) = FontFamily(
    Font(res, weight = FontWeight(weight), variationSettings = FontVariation.Settings(FontVariation.weight(weight))),
)
private val LocalDisplay = staticCompositionLocalOf<FontFamily> { FontFamily.Default }
private val LocalBody = staticCompositionLocalOf<FontFamily> { FontFamily.Default }
private val LocalPrint = staticCompositionLocalOf<FontFamily> { FontFamily.Default }
val Display @Composable get() = LocalDisplay.current
val Body @Composable get() = LocalBody.current
val Print @Composable get() = LocalPrint.current

@Composable
internal fun GroveFonts(content: @Composable () -> Unit) {
    CompositionLocalProvider(
        LocalDisplay provides rounded(Res.font.fredoka, 630),
        LocalBody provides rounded(Res.font.nunito, 790),
        LocalPrint provides FontFamily(Font(Res.font.andika, FontWeight.Bold)),
        content = content,
    )
}

@Composable
fun Words(
    text: String,
    size: TextUnit,
    modifier: Modifier = Modifier,
    color: Color = Ink,
    face: FontFamily = Body,
    align: TextAlign = TextAlign.Center,
    lines: Int = 1,
    shadow: Shadow? = null,
    fit: Boolean = false,
) {
    val style = TextStyle(
        fontFamily = face,
        fontWeight = if (face == Body) FontWeight(790) else if (face == Print) FontWeight.Bold else FontWeight(630),
        fontSize = size,
        lineHeight = if (face == Print) 1.4.em else 1.2.em,
        shadow = shadow,
        textAlign = align,
    )
    if (!fit) {
        Text(text, modifier, color, style = style, maxLines = lines, overflow = TextOverflow.Ellipsis)
        return
    }
    // Buttons and the guide share a fixed amount of space with the play area.
    // Honor the requested text size whenever it fits. Scrollable prose can wrap.
    BoxWithConstraints(modifier, propagateMinConstraints = true) {
        val measure = rememberTextMeasurer()
        val density = LocalDensity.current
        val bounds = constraints.copy(minWidth = 0, minHeight = 0)
        val fitted = remember(text, style, lines, bounds, measure) {
            fun fits(font: TextUnit) = !measure.measure(
                text, style.copy(fontSize = font), maxLines = lines, constraints = bounds,
            ).hasVisualOverflow
            if (fits(size)) size else {
                var low = minOf(with(density) { 12.dp.toSp().value }, size.value).sp
                var high = size
                repeat(6) {
                    val mid = ((low.value + high.value) / 2).sp
                    if (fits(mid)) low = mid else high = mid
                }
                low
            }
        }
        Text(text, color = color, style = style.copy(fontSize = fitted), maxLines = lines)
    }
}

enum class Mark(val svg: String, val solid: Boolean = false) {
    GLOBE("M22 12A10 10 0 1 1 2 12A10 10 0 1 1 22 12 M2 12H22 M12 2C6 7 6 17 12 22C18 17 18 7 12 2"),
    SOUND("M3 9H7L12 5V19L7 15H3Z M16 8Q20 12 16 16 M19 5Q26 12 19 19"),
    MUTE("M3 9H7L12 5V19L7 15H3Z M16 9L22 15M22 9L16 15"),
    BACK("M19 12H5 M12 5L5 12L12 19"),
    ARROW("M5 12H19 M12 5L19 12L12 19"),
    RIGHT("M9 5L16 12L9 19"),
    DOWN("M5 9L12 16L19 9"),
    LOCK("M6 10H18Q20 10 20 12V19Q20 21 18 21H6Q4 21 4 19V12Q4 10 6 10 M7 10V7A5 5 0 0 1 17 7V10 M12 15V16"),
    PLUS("M12 4V20 M4 12H20"),
    CLOSE("M5 5L19 19 M5 19L19 5"),
    PAUSE("M8 5V19 M16 5V19"),
    PLAY("M6 5Q6 2 9 3.5L21 10Q24 12 21 14L9 20.5Q6 22 6 19Z", true),
    CHECK("M4 12L10 18L21 6"),
    HOME("M3 11L11 4Q12 3 13 4L21 11 M5 10V19Q5 21 7 21H10V15H14V21H17Q19 21 19 19V10"),
    RETRY("M4 4V10H10 M4 10A8 8 0 1 1 5 17"),
    CLOCK("M12 3A9 9 0 1 1 12 21A9 9 0 1 1 12 3 M12 7V12L16 14"),
    UNDO("M9 4L4 9L9 14 M4 9H15A5 5 0 1 1 15 19H11"),
    LIGHT("M9 17C9 14 5 14 5 9A7 7 0 1 1 19 9C19 14 15 14 15 17Z M10 21H14 M9 9Q9 6 12 6"),
    EDIT("M15 5L19 9 M4 20L5 15L17 3Q18 2 19 3L21 5Q22 6 21 7L9 19Z"),
}

@Composable
fun Icon(mark: Mark, size: Dp, tint: Color = Ink, modifier: Modifier = Modifier) {
    val path = remember(mark) { PathParser().parsePathString(mark.svg).toPath() }
    val mirror = LocalLayoutDirection.current == LayoutDirection.Rtl &&
        (mark == Mark.BACK || mark == Mark.ARROW || mark == Mark.RIGHT || mark == Mark.UNDO)
    Canvas(modifier.size(size).graphicsLayer { scaleX = if (mirror) -1f else 1f }) {
        scale(this.size.minDimension / 24f, pivot = Offset.Zero) {
            if (mark.solid) drawPath(path, tint)
            else drawPath(path, tint, style = Stroke(2.6f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

@Composable
fun Modifier.tap(label: String? = null, enabled: Boolean = true, onClick: () -> Unit): Modifier {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val focused by interaction.collectIsFocusedAsState()
    val calm = LocalCalm.current
    val scale by animateFloatAsState(if (pressed && !calm) .955f else 1f, spring(.68f, 680f), label = "press")
    return graphicsLayer { scaleX = scale; scaleY = scale }
        .drawWithContent {
            drawContent()
            if (focused || calm && pressed) {
                val corner = CornerRadius(12.dp.toPx())
                drawRoundRect(Cream, cornerRadius = corner, style = Stroke(6.dp.toPx()))
                drawRoundRect(Ink, cornerRadius = corner, style = Stroke(3.dp.toPx()))
            }
        }
        .then(if (label == null) Modifier else Modifier.semantics { contentDescription = label })
        .clickable(
            interactionSource = interaction,
            indication = null,
            enabled = enabled,
            role = Role.Button,
            onClick = onClick,
        )
}

@Composable
fun Modifier.hear(label: String, onClick: () -> Unit): Modifier =
    if (LocalVoice.current.enabled) tap(label, onClick = onClick) else this

fun Modifier.raised(radius: Dp, color: Color = Cream, edge: Color = Color(0xFFE9DFBE), depth: Dp = 5.dp): Modifier {
    val shape = RoundedCornerShape(radius)
    return shadow(depth * 1.6f, shape, clip = false, ambientColor = Color(0x55345039), spotColor = Color(0x78345039))
        .drawBehind {
            drawRoundRect(
                edge, topLeft = Offset(0f, depth.toPx()), size = size,
                cornerRadius = CornerRadius(radius.toPx().coerceAtMost(size.minDimension / 2)),
            )
        }
        .clip(shape).background(color)
}

@Composable
fun Pop(modifier: Modifier = Modifier, wait: Int = 0, content: @Composable BoxScope.() -> Unit) {
    val calm = LocalCalm.current
    val t = remember { Animatable(if (calm) 1f else 0f) }
    LaunchedEffect(calm) {
        if (calm) t.snapTo(1f)
        else {
            delay(wait.toLong())
            t.animateTo(1f, spring(.72f, 205f))
        }
    }
    Box(
        modifier.graphicsLayer {
            translationY = (1 - t.value) * 21.dp.toPx()
            alpha = t.value.coerceIn(0f, 1f)
            scaleX = .91f + t.value * .09f
            scaleY = scaleX
        },
        contentAlignment = Alignment.Center,
        content = content,
    )
}

@Composable
fun Action(
    title: String,
    modifier: Modifier = Modifier,
    icon: Mark? = null,
    primary: Boolean = false,
    enabled: Boolean = true,
    iconEnd: Boolean = false,
    onClick: () -> Unit,
) {
    val s = LocalStage.current
    val fg = when { !enabled -> Color(0xFF677D7B); primary -> Color.White; else -> Ink }
    val bg = when { !enabled -> Color(0xFFE1EBE5); primary -> Teal; else -> Cream }
    val rim = when { !enabled -> Color(0xFFBED5CD); primary -> DarkTeal; else -> Color(0xFFE7DDBC) }
    Row(
        modifier.height(s.touch).tap(enabled = enabled, onClick = onClick)
            .raised(s.touch, bg, rim, s.unit(5).coerceAtLeast(3.dp))
            .padding(horizontal = s.unit(21).coerceAtLeast(10.dp)),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(s.unit(10), Alignment.CenterHorizontally),
    ) {
        if (icon != null && !iconEnd) Icon(icon, s.touch * .43f, fg)
        Words(title, s.font(24), Modifier.weight(1f, fill = false), fg, Display, fit = true)
        if (icon != null && iconEnd) Icon(icon, s.touch * .45f, fg)
    }
}

@Composable
fun CircleAction(mark: Mark, label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val s = LocalStage.current
    Box(
        modifier.size(s.touch).tap(label, onClick = onClick).raised(s.touch, depth = s.unit(5)),
        contentAlignment = Alignment.Center,
    ) { Icon(mark, s.touch * .48f) }
}

@Composable
fun SoundButton(model: GroveModel, replay: () -> Unit = {}) {
    val on = model.family.sound
    val voice = LocalVoice.current
    CircleAction(if (on) Mark.SOUND else Mark.MUTE, if (on) strings.mute else strings.unmute) {
        model.toggleSound()
        voice.enabled = !on
        if (!on) replay()
    }
}

@Composable
fun Sprout(size: Dp) {
    Canvas(Modifier.size(size)) {
        scale(this.size.minDimension / 40f, pivot = Offset.Zero) {
            drawPath(PathParser().parsePathString("M20 27Q-1 31 1 10Q21 9 20 27").toPath(), Color(0xFF81BF39))
            drawPath(PathParser().parsePathString("M20 22Q15 4 39 1Q40 21 20 22").toPath(), Teal)
            drawPath(
                PathParser().parsePathString("M19 35Q19 19 31 10M19 30Q17 23 10 19").toPath(), DarkTeal,
                style = Stroke(3.6f, cap = StrokeCap.Round),
            )
        }
    }
}

@Composable
fun Brand() {
    val s = LocalStage.current
    Row(
        Modifier.height(s.touch).raised(s.touch, depth = s.unit(4)).padding(horizontal = s.unit(19)),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(s.unit(8)),
    ) {
        Image(painterResource(Res.drawable.buddies_logo), null, Modifier.size(s.touch * .78f))
        Words("Pip and Maple", s.font(27), Modifier.widthIn(max = s.w * .32f), face = Display, fit = true)
    }
}

@Composable
fun TopRow(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    val s = LocalStage.current
    Row(
        modifier.fillMaxWidth().padding(start = s.margin, end = s.margin, top = s.top),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(s.unit(16).coerceAtLeast(8.dp)),
        content = content,
    )
}

@Composable
fun Heading(text: String, size: TextUnit, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
        for (side in listOf(-1, 1)) {
            if (side == 1) {
                Words(text, size, Modifier.weight(1f, false), Ink, Display, shadow = Shadow(Color(0xB3FFFFFF), Offset(0f, 4f), 0f), fit = true)
            }
            Canvas(Modifier.size(size.value.dp)) {
                val w = this.size.width
                for (i in -1..1) {
                    val length = if (i == 0) .33f else .25f
                    drawLine(
                        Color(0xFFFFAE23),
                        Offset(w * (.5f - side * .12f), w * (.5f + i * .15f)),
                        Offset(w * (.5f + side * (length - .12f)), w * (.5f + i * .30f)),
                        w * .083f,
                        StrokeCap.Round,
                    )
                }
            }
        }
    }
}

@Composable
fun BuddyImage(
    buddy: Buddy,
    modifier: Modifier,
    happy: Boolean = false,
    talking: Boolean = false,
    description: String? = null,
) {
    val art = when (buddy) {
        Buddy.Pip -> if (happy) Res.drawable.pip_happy else Res.drawable.pip
        Buddy.Maple -> if (happy) Res.drawable.maple_happy else Res.drawable.maple
    }
    val tilt = remember { Animatable(0f) }
    val calm = LocalCalm.current
    LaunchedEffect(talking, happy, calm) {
        if ((talking || happy) && !calm) {
            tilt.animateTo(if (happy) 1.4f else 1f, tween(185))
            tilt.animateTo(0f, spring(.45f, 110f))
        } else tilt.snapTo(0f)
    }
    Image(
        painterResource(art), description, modifier.graphicsLayer {
            rotationZ = tilt.value * -4
            translationY = -size.height * .038f * tilt.value
            transformOrigin = TransformOrigin(.5f, .96f)
        },
    )
}

@Composable
fun Portrait(buddy: Buddy, size: Dp) {
    Box(
        Modifier.size(size).clip(CircleShape).background(Color(0xFFD9F4EA)),
        contentAlignment = Alignment.Center,
    ) {
        BuddyImage(buddy, Modifier.requiredSize(size * 1.08f).offset(y = size * .07f))
    }
}
