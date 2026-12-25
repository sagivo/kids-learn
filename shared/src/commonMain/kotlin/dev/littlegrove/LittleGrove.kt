@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)

package dev.littlegrove

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.backhandler.BackHandler
import androidx.compose.ui.layout.ContentScale
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.littlegrove.learn.Trail
import dev.littlegrove.resources.*
import dev.littlegrove.ui.*
import org.jetbrains.compose.resources.painterResource

@Composable
internal fun GroveApp(
    storage: () -> FamilyStorage,
    audio: () -> GuideAudio,
    reduceMotion: () -> Boolean,
) {
    WithLanguage {
        val app = installedApp()
        val language = strings
        val model = viewModel { GroveModel(storage(), app, language) }
        val voice = remember { Voice(audio()) }
        var systemCalm by remember { mutableStateOf(reduceMotion()) }
        LifecycleResumeEffect(model, voice) {
            systemCalm = reduceMotion()
            voice.foreground = true
            model.gameForeground(true)
            onPauseOrDispose {
                model.gameForeground(false)
                voice.foreground = false
            }
        }
        GroveFonts { MaterialTheme { LittleGrove(model, voice, systemCalm) } }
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
        model.usage.language(language)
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
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth >= maxHeight
        Image(
            painterResource(if (wide) Res.drawable.grove else Res.drawable.grove_tall),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.FillBounds,
        )
        // Leave keyboard insets to the scrollable profile form.
        val safeArea = WindowInsets.systemBars.union(WindowInsets.displayCutout)
        BoxWithConstraints(Modifier.fillMaxSize().windowInsetsPadding(safeArea)) {
            val stage = Stage(maxWidth, maxHeight)
            SideEffect { model.usage.layout(stage) }
            CompositionLocalProvider(
                LocalStage provides stage,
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
