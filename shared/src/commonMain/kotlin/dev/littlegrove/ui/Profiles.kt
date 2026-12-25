package dev.littlegrove.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreInterceptKeyBeforeSoftKeyboard
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import dev.littlegrove.GroveModel
import dev.littlegrove.Page
import dev.littlegrove.learn.Buddy
import dev.littlegrove.learn.Child
import dev.littlegrove.nicknameInput
import dev.littlegrove.resources.*
import org.jetbrains.compose.resources.painterResource

@Composable
fun BuddyPicker(model: GroveModel) {
    Picker(model, strings.buddyPrompt, "buddy", Buddy.entries.size) { i, width ->
        val buddy = Buddy.entries[i]
        OnStump(buddy, strings.name(buddy), width) { model.go(Page.Create(buddy)) }
    }
}

@Composable
fun ProfilePicker(model: GroveModel) {
    val kids = model.family.kids
    Picker(model, strings.who, "who", kids.size + 1) { i, width ->
        val kid = kids.getOrNull(i)
        if (kid == null) OnStump(null, strings.addChild, width) { model.go(Page.Buddies) }
        else OnStump(kid.buddy, kid.name, width) { model.select(kid) }
    }
}

@Composable
private fun Picker(
    model: GroveModel,
    title: String,
    cue: String,
    count: Int,
    choice: @Composable (Int, Dp) -> Unit,
) {
    val s = LocalStage.current
    val voice = LocalVoice.current
    LaunchedEffect(cue, strings) { voice.say(cue) }
    TopRow {
        if (model.canGoBack) CircleAction(Mark.BACK, strings.back) { model.back() } else Brand()
        Spacer(Modifier.weight(1f))
        LanguageButton()
        SoundButton(model) { voice.say(cue) }
    }
    val across = if (s.wide) 4 else 2
    val rows = (count + across - 1) / across
    val scroll = rows > (if (s.wide) 1 else 2)
    val w = when {
        s.wide -> minOf(s.w * .22f, s.h * .39f)
        else -> minOf(s.w * .421f, s.h * .276f)
    }
    Column(
        Modifier.fillMaxSize().padding(top = s.top + s.touch + s.unit(8)),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (!scroll) Spacer(Modifier.weight(.48f))
        Pop {
            Heading(title, s.font(if (s.wide) 69 else 56), Modifier.padding(horizontal = s.margin))
        }
        Spacer(Modifier.height(if (scroll || s.small) s.unit(21) else s.unit(48)))
        Column(
            Modifier.fillMaxWidth().then(if (scroll) Modifier.weight(1f) else Modifier)
                .verticalScroll(rememberScrollState()).padding(bottom = s.unit(14)),
            verticalArrangement = Arrangement.spacedBy(s.unit(32)),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            for (row in 0 until rows) {
                Row(horizontalArrangement = Arrangement.spacedBy(s.unit(11))) {
                    for (i in row * across until minOf((row + 1) * across, count)) {
                        Pop(wait = 55 + (i % 4) * 62) { choice(i, w) }
                    }
                }
            }
        }
        if (!scroll) Spacer(Modifier.weight(1f))
    }
}

@Composable
private fun OnStump(buddy: Buddy?, name: String, width: Dp, choose: () -> Unit) {
    val s = LocalStage.current
    val labelSize = (width.value * when {
        name.length > 11 -> .081f
        name.length > 8 -> .092f
        else -> .116f
    }).coerceIn(14f, 42f).sp
    Box(
        Modifier.width(width).height(width * 1.22f).tap(onClick = choose),
        contentAlignment = Alignment.TopCenter,
    ) {
        Image(
            painterResource(Res.drawable.stump), null,
            Modifier.width(width).height(width * .375f).offset(y = width * .81f),
        )
        if (buddy != null) BuddyImage(buddy, Modifier.size(width), description = strings.animal(buddy))
        else Box(
            Modifier.offset(y = width * .21f).size(width * .65f).clip(CircleShape)
                .background(Cream.copy(alpha = .9f)).border(s.unit(6), Color.White, CircleShape),
            contentAlignment = Alignment.Center,
        ) { Icon(Mark.PLUS, width * .32f, Teal) }
        Row(
            Modifier.offset(y = width * .964f).widthIn(min = width * .62f, max = width * .94f)
                .height((width * .22f).coerceAtLeast(35.dp))
                .raised(width, depth = s.unit(5)).padding(horizontal = width * .063f),
            horizontalArrangement = Arrangement.spacedBy(width * .03f, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Words(name, labelSize, Modifier.weight(1f, false), face = Display, fit = true)
            Icon(Mark.RIGHT, width * .08f, Teal)
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun ProfileForm(model: GroveModel, initial: Buddy, existing: Child? = null) {
    val s = LocalStage.current
    val voice = LocalVoice.current
    val focus = LocalFocusManager.current
    val lang = strings
    var name by rememberSaveable { mutableStateOf(existing?.name.orEmpty()) }
    var buddy by rememberSaveable { mutableStateOf(initial) }
    var age by rememberSaveable { mutableIntStateOf(existing?.age ?: 0) }
    var removing by rememberSaveable { mutableStateOf(false) }
    val saving = model.savingProfile
    val introduction = { voice.say(buddy.name.lowercase()) }
    LaunchedEffect(Unit) { if (existing == null) introduction() }
    val navigation: @Composable RowScope.() -> Unit = {
        CircleAction(Mark.BACK, strings.back) { model.back() }
        Spacer(Modifier.weight(1f))
        if (existing != null) Action(strings.removeProfile, enabled = !saving, onClick = { removing = true })
        else if (!saving) SoundButton(model, introduction)
    }
    val side = s.sideNavigation
    val buddyOptions = @Composable {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            Buddy.entries.forEach { option ->
                val picked = option == buddy
                Box(
                    Modifier.size(if (side) s.touch else s.unit(80).coerceAtLeast(52.dp))
                        .semantics { selected = picked }
                        .tap(strings.describe(option), enabled = !saving) { buddy = option }
                        .border(if (picked) 4.dp else 0.dp, if (picked) Teal else Color.Transparent, CircleShape),
                    contentAlignment = Alignment.Center,
                ) { Portrait(option, if (side) 40.dp else s.unit(66).coerceAtLeast(42.dp)) }
            }
        }
    }
    val profileCard = @Composable {
        Column(
            Modifier.width(s.unit(if (s.wide) 496 else 595).coerceAtLeast(312.dp)).raised(s.unit(44))
                .padding(if (side) 12.dp else s.unit(36).coerceAtLeast(18.dp)),
            verticalArrangement = Arrangement.spacedBy(if (side) 6.dp else s.unit(19).coerceAtLeast(11.dp)),
        ) {
            if (existing != null && !side) {
                Words(strings.editProfile, s.font(40), face = Display, fit = true)
                buddyOptions()
            }
            Words(strings.yourName, s.font(30), face = Display, fit = true)
            BasicTextField(
                name,
                enabled = !saving,
                onValueChange = { name = nicknameInput(it) },
                modifier = Modifier.fillMaxWidth().height(s.unit(72).coerceAtLeast(54.dp))
                    .semantics { contentDescription = lang.childName }
                    .onPreInterceptKeyBeforeSoftKeyboard { event ->
                        // Keep both halves of a hardware Enter in this field.
                        // Moving focus on key-down can send key-up to Back.
                        val enter = event.key == Key.Enter || event.key == Key.NumPadEnter
                        if (enter && event.type == KeyEventType.KeyUp) focus.clearFocus()
                        enter
                    }
                    .background(Color.White, RoundedCornerShape(s.unit(20)))
                    .border(2.dp, Color(0xFFB6D8CC), RoundedCornerShape(s.unit(20))),
                singleLine = true,
                textStyle = TextStyle(color = Ink, fontSize = s.font(27), fontFamily = Body, fontWeight = FontWeight.ExtraBold),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words, autoCorrectEnabled = false, imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
                cursorBrush = SolidColor(Teal),
                decorationBox = { field ->
                    Box(
                        Modifier.padding(horizontal = s.unit(20)),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        if (name.isEmpty()) Words(strings.nameHint, s.font(23), color = Muted, fit = true)
                        field()
                    }
                },
            )
            Words(strings.agePrompt, s.font(30), face = Display, fit = true)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(s.unit(13))) {
                for (years in 3..6) {
                    val picked = years == age
                    Box(
                        Modifier.weight(1f).height(s.unit(76).coerceAtLeast(50.dp))
                            .semantics { selected = picked }
                            .tap(enabled = !saving) {
                                age = years
                                focus.clearFocus()
                                voice.say("n$years")
                            }
                            .raised(
                                s.unit(20), if (picked) Teal else Color(0xFFFFE8AD),
                                if (picked) DarkTeal else Color(0xFFEFC773), s.unit(4),
                            ),
                        contentAlignment = Alignment.Center,
                    ) { Words("$years", s.font(36), color = if (picked) Color.White else Ink, face = Display, fit = true) }
                }
            }
            if (!side) Spacer(Modifier.height(s.unit(2)))
            Action(
                if (saving) strings.saving else if (existing == null) strings.letsPlay else strings.saveChanges, Modifier.fillMaxWidth(),
                if (existing == null) Mark.ARROW else Mark.CHECK,
                primary = true, enabled = !saving && name.isNotBlank() && age != 0, iconEnd = true,
            ) {
                focus.clearFocus()
                model.profile(name, age, buddy)
            }
        }
    }
    if (side) {
        // A landscape keyboard may leave only 80 dp above it. Give the
        // focused field that entire height, without a toolbar above it.
        Row(
            Modifier.fillMaxSize().padding(horizontal = s.margin),
            horizontalArrangement = Arrangement.spacedBy(s.margin, Alignment.CenterHorizontally),
        ) {
            Column(
                Modifier.width((s.w * .39f).coerceAtMost(316.dp)).fillMaxHeight().padding(vertical = s.top),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp), content = navigation)
                Spacer(Modifier.weight(.2f))
                Words(
                    if (existing == null) strings.greet(buddy) else strings.editProfile,
                    s.font(39), Modifier.raised(s.unit(37)).padding(horizontal = 12.dp, vertical = 6.dp),
                    face = Display, fit = true,
                )
                BuddyImage(buddy, Modifier.weight(1f, false).size(s.unit(362)), talking = voice.speaking)
                Spacer(Modifier.weight(.2f))
                if (existing != null) buddyOptions()
            }
            Box(
                Modifier.weight(1f, false).fillMaxHeight().imePadding()
                    .verticalScroll(rememberScrollState()).padding(vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) { profileCard() }
        }
    } else {
        TopRow(content = navigation)
        StandardProfileLayout(existing, buddy, profileCard)
    }
    if (removing) {
        val cancel = { if (!saving) removing = false }
        Dialog(
            onDismissRequest = cancel,
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Column(
                Modifier.padding(16.dp).widthIn(max = 480.dp).fillMaxWidth().raised(24.dp)
                    .verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Words(strings.confirmRemoval, 23.sp, face = Display, lines = Int.MAX_VALUE)
                Words(strings.removalWarning(existing?.name.orEmpty()), 17.sp, lines = Int.MAX_VALUE)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton(modifier = Modifier.weight(1.4f), enabled = !saving, onClick = cancel) {
                        Words(strings.keep, 17.sp, fit = true)
                    }
                    TextButton(modifier = Modifier.weight(1f), enabled = !saving, onClick = { model.remove() }) {
                        Words(strings.remove, 17.sp, color = Color(0xFFAC341E), fit = true)
                    }
                }
            }
        }
    }
}

@Composable
private fun StandardProfileLayout(existing: Child?, buddy: Buddy, profileCard: @Composable () -> Unit) {
    val s = LocalStage.current
    val voice = LocalVoice.current
    Box(
        Modifier.fillMaxSize().imePadding().padding(top = s.top + s.touch + s.unit(12))
            .verticalScroll(rememberScrollState()).padding(start = s.margin, end = s.margin, bottom = s.unit(28)),
        contentAlignment = Alignment.Center,
    ) {
        if (s.wide && s.w >= 580.dp) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(s.unit(94))) {
                Pop {
                    Column(Modifier.widthIn(max = s.w * .34f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Words(
                            if (existing == null) strings.greet(buddy) else strings.yourBuddy,
                            s.font(39), Modifier.raised(s.unit(37)).padding(horizontal = s.unit(28), vertical = s.unit(12)),
                            face = Display, fit = true,
                        )
                        BuddyImage(buddy, Modifier.size(s.unit(362)), talking = voice.speaking)
                    }
                }
                Pop(wait = 75) { profileCard() }
            }
        } else {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (existing == null) {
                    Heading(strings.greet(buddy), s.font(49))
                    BuddyImage(buddy, Modifier.size(minOf(s.unit(270), s.h * .22f)), talking = voice.speaking)
                }
                profileCard()
            }
        }
    }
}
