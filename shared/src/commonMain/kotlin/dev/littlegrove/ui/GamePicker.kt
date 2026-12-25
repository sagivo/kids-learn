package dev.littlegrove.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.littlegrove.GroveModel
import dev.littlegrove.games.*
import dev.littlegrove.resources.*
import org.jetbrains.compose.resources.painterResource

@Composable
fun GamePicker(model: GroveModel) {
    val child = model.current ?: return
    val s = LocalStage.current
    val voice = LocalVoice.current
    val lang = strings
    val day = gameDay()
    val games = Game.entries.filter { child.settings(it).enabled }
    val rest = games.all { child.remaining(it, day) == 0L }
    val speak = { voice.say(if (rest) "game_break" else "game_pick") }
    LaunchedEffect(rest, lang) { speak() }
    TopRow {
        CircleAction(Mark.HOME, lang.gameHome) { model.back() }
        Heading(if (rest) lang.breakTime else lang.gamesTitle, s.font(46), Modifier.weight(1f))
        SoundButton(model, speak)
    }
    val gap = s.unit(24).coerceAtLeast(12.dp)
    val columns = if (s.wide) 2 else 1
    val rows = (games.size + columns - 1) / columns
    val height = minOf(s.unit(200), (s.h - s.touch - s.top - gap * (rows + 1)) / rows.coerceAtLeast(1))
        .coerceAtLeast(76.dp)
    val width = minOf(s.unit(505).coerceAtLeast(300.dp), (s.w - s.margin * 2 - gap * (columns - 1)) / columns)
    Column(
        Modifier.fillMaxSize().padding(top = s.touch + s.top).verticalScroll(rememberScrollState()).padding(vertical = gap),
        verticalArrangement = Arrangement.spacedBy(gap, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        games.chunked(columns).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                row.forEach { game ->
                    val available = child.remaining(game, day) > 0L
                    val side = minOf(height * .78f, width * .29f)
                    Row(
                        Modifier.size(width, height).tap(enabled = available) { model.play(game) }
                            .raised(s.unit(34)).padding(horizontal = gap * .58f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(gap * .5f),
                    ) {
                        Box(Modifier.alpha(if (available) 1f else .5f)) { GameArt(game, side) }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Words(lang.gameName(game), s.font(33), face = Display, fit = true, lines = 2)
                            Words(
                                if (available) lang.challenge(game, child.settings(game).level ?: child.age) else lang.gamesDone,
                                s.font(21), color = Muted, fit = true, lines = 2,
                            )
                        }
                        Icon(if (available) Mark.PLAY else Mark.CLOCK, s.touch * .50f, if (available) Teal else Muted)
                    }
                }
            }
        }
    }
}

@Composable
private fun GameArt(game: Game, side: Dp) {
    val wash = when (game) {
        Game.DRAWING -> Color(0xFFFFDFED)
        Game.MEMORY -> Color(0xFFE7DEFC)
        Game.PUZZLE -> Color(0xFFD5F5ED)
        Game.PATTERN -> Color(0xFFFFE9BC)
        Game.RULES -> Color(0xFFDBEEFF)
    }
    Box(
        Modifier.size(side).clip(RoundedCornerShape(side * .21f)).background(wash),
        contentAlignment = Alignment.Center,
    ) {
        when (game) {
            Game.DRAWING -> SheetPreview(Sheet.BUTTERFLY, Modifier.size(side * .95f))
            Game.PUZZLE -> Image(painterResource(Res.drawable.games), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            Game.MEMORY -> for (i in listOf(-1, 1)) {
                Box(
                    Modifier.offset(side * (.18f * i), side * (.07f * i)).rotate(12f * i)
                        .size(side * .49f, side * .61f).raised(side * .08f, Color.White, Color(0xFFC6B6E6), side * .04f),
                    contentAlignment = Alignment.Center,
                ) { Picture("turtle", Modifier.size(side * .41f)) }
            }
            Game.PATTERN -> Column {
                repeat(2) {
                    Row {
                        Picture("apple", Modifier.size(side * .39f))
                        Picture("leaf", Modifier.size(side * .39f))
                    }
                }
            }
            Game.RULES -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                FigureIcon(Figure.TRIANGLE, side * .42f)
                Row {
                    FigureIcon(Figure.CIRCLE, side * .4f)
                    FigureIcon(Figure.SQUARE, side * .4f)
                }
            }
        }
    }
}
