package dev.littlegrove

import android.animation.ValueAnimator
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import dev.littlegrove.ui.*
import dev.littlegrove.learn.Trail

class MainActivity : ComponentActivity() {
    private val grove: GroveModel by viewModels()
    private val voice by lazy { Voice(applicationContext) }
    private var systemCalm by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        WindowCompat.getInsetsController(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }
        setContent { WithLanguage { MaterialTheme { LittleGrove(grove, voice, systemCalm) } } }
    }

    override fun onPause() {
        grove.gameForeground(false)
        voice.foreground = false
        super.onPause()
    }

    override fun onResume() {
        super.onResume()
        systemCalm = !ValueAnimator.areAnimatorsEnabled()
        voice.foreground = true
        grove.gameForeground(true)
    }
}

@Composable
private fun LittleGrove(model: GroveModel, voice: Voice, systemCalm: Boolean) {
    val page = model.page
    val family = model.family
    BackHandler(model.canGoBack) { model.back() }
    val language = strings
    SideEffect {
        voice.enabled = family.sound
        voice.use(language)
    }
    DisposableEffect(page) { onDispose { voice.stop() } }
    // System app-language settings can change while a reading board is open.
    if (page is Page.Lesson && page.trail == Trail.READING && page.lang != language ||
        page is Page.Break && page.item.topic.trail == Trail.READING && page.item.language != language
    ) {
        LaunchedEffect(page) { model.go(Page.Home) }
        return
    }
    if (model.saveFailed) {
        LaunchedEffect(page) {
            if (page is Page.Playing) model.go(Page.Games)
        }
        AlertDialog(
            onDismissRequest = model::dismissSaveError,
            title = { Text(strings.saveError) },
            text = { Text(strings.storageHelp) },
            confirmButton = { TextButton(onClick = model::dismissSaveError) { Text(strings.ok) } },
        )
    }
    Box(Modifier.fillMaxSize()) {
        val wide = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
        Image(
            painterResource(if (wide) R.drawable.grove else R.drawable.grove_tall),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.FillBounds,
        )
        BoxWithConstraints(Modifier.fillMaxSize().displayCutoutPadding()) {
            CompositionLocalProvider(
                LocalStage provides Stage(maxWidth, maxHeight),
                LocalVoice provides voice,
                LocalCalm provides (family.reduceMotion || systemCalm),
            ) {
                when (page) {
                    Page.Buddies -> BuddyPicker(model)
                    is Page.Create -> ProfileForm(model, page.buddy)
                    Page.Profiles -> ProfilePicker(model)
                    Page.Home -> Home(model)
                    is Page.Gate -> AdultGate(model, page)
                    Page.Parents -> ParentView(model)
                    is Page.GameControls -> GameControls(model, page)
                    Page.Games -> GamePicker(model)
                    is Page.Playing -> GameBoard(model, page)
                    is Page.GameBreak -> GameBreak(model, page.game)
                    Page.Edit -> model.current?.let { ProfileForm(model, it.buddy, it) }
                    is Page.Lesson -> Lesson(model, page)
                    is Page.Break -> Rest(model, page.item)
                }
            }
        }
    }
}
