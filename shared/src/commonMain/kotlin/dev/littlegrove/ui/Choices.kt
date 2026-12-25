package dev.littlegrove.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import dev.littlegrove.learn.Kind
import dev.littlegrove.learn.Language
import dev.littlegrove.learn.digraphs
import dev.littlegrove.learn.picture
import dev.littlegrove.learn.primer
import dev.littlegrove.resources.*
import org.jetbrains.compose.resources.painterResource

private val art = mapOf(
    "apple" to Res.drawable.pic_apple, "ball" to Res.drawable.pic_ball, "cat" to Res.drawable.pic_cat,
    "dog" to Res.drawable.pic_dog, "egg" to Res.drawable.pic_egg, "fish" to Res.drawable.pic_fish,
    "goat" to Res.drawable.pic_goat, "hat" to Res.drawable.pic_hat, "insect" to Res.drawable.pic_insect,
    "juice" to Res.drawable.pic_juice, "kite" to Res.drawable.pic_kite, "leaf" to Res.drawable.pic_leaf,
    "moon" to Res.drawable.pic_moon, "nest" to Res.drawable.pic_nest, "octopus" to Res.drawable.pic_octopus,
    "pig" to Res.drawable.pic_pig, "queen" to Res.drawable.pic_queen, "rabbit" to Res.drawable.pic_rabbit,
    "sun" to Res.drawable.pic_sun, "turtle" to Res.drawable.pic_turtle, "umbrella" to Res.drawable.pic_umbrella,
    "violin" to Res.drawable.pic_violin, "web" to Res.drawable.pic_web, "fox" to Res.drawable.pic_fox,
    "yo-yo" to Res.drawable.pic_yo_yo, "zebra" to Res.drawable.pic_zebra, "bat" to Res.drawable.pic_bat,
    "cab" to Res.drawable.pic_cab, "cap" to Res.drawable.pic_cap, "map" to Res.drawable.pic_map,
    "ant" to Res.drawable.pic_ant, "pin" to Res.drawable.pic_pin, "pot" to Res.drawable.pic_pot,
    "bag" to Res.drawable.pic_bag, "log" to Res.drawable.pic_log, "leg" to Res.drawable.pic_leg,
    "pen" to Res.drawable.pic_pen, "hen" to Res.drawable.pic_hen, "bed" to Res.drawable.pic_bed,
    "rat" to Res.drawable.pic_rat, "cup" to Res.drawable.pic_cup, "bus" to Res.drawable.pic_bus,
    "bug" to Res.drawable.pic_bug, "nut" to Res.drawable.pic_nut, "box" to Res.drawable.pic_box,
    "van" to Res.drawable.pic_van, "jet" to Res.drawable.pic_jet,
    "camel" to Res.drawable.pic_camel, "heart" to Res.drawable.pic_heart, "garden" to Res.drawable.pic_garden,
    "sea" to Res.drawable.pic_sea, "nose" to Res.drawable.pic_nose, "tree" to Res.drawable.pic_tree,
    "king" to Res.drawable.pic_king, "candle" to Res.drawable.pic_candle, "mountain" to Res.drawable.pic_mountain,
    "flower" to Res.drawable.pic_flower, "flag" to Res.drawable.pic_flag, "carrot" to Res.drawable.pic_carrot,
    "rose" to Res.drawable.pic_rose, "ring" to Res.drawable.pic_ring, "house" to Res.drawable.pic_house,
    "poppy" to Res.drawable.pic_poppy, "crab" to Res.drawable.pic_crab, "onion" to Res.drawable.pic_onion,
    "cheese" to Res.drawable.pic_cheese, "whale" to Res.drawable.pic_whale, "balloon" to Res.drawable.pic_balloon,
    "forest" to Res.drawable.pic_forest, "mouth" to Res.drawable.pic_mouth, "melon" to Res.drawable.pic_melon,
    "banana" to Res.drawable.pic_banana, "wolf" to Res.drawable.pic_wolf, "mushroom" to Res.drawable.pic_mushroom,
    "pine" to Res.drawable.pic_pine, "hedgehog" to Res.drawable.pic_hedgehog, "needle" to Res.drawable.pic_needle,
    "yogurt" to Res.drawable.pic_yogurt, "cake" to Res.drawable.pic_cake, "duck" to Res.drawable.pic_duck,
    "bread" to Res.drawable.pic_bread, "brush" to Res.drawable.pic_brush, "camera" to Res.drawable.pic_camera,
    "ship" to Res.drawable.pic_ship, "sheep" to Res.drawable.pic_sheep, "sock" to Res.drawable.pic_sock,
    "rock" to Res.drawable.pic_rock, "lock" to Res.drawable.pic_lock, "chick" to Res.drawable.pic_chick,
    "thumb" to Res.drawable.pic_thumb, "bath" to Res.drawable.pic_bath, "frog" to Res.drawable.pic_frog,
    "drum" to Res.drawable.pic_drum, "sled" to Res.drawable.pic_sled, "plug" to Res.drawable.pic_plug,
    "hand" to Res.drawable.pic_hand, "milk" to Res.drawable.pic_milk, "gift" to Res.drawable.pic_gift,
    "horse" to Res.drawable.pic_horse, "screen" to Res.drawable.pic_screen, "top" to Res.drawable.pic_top,
)

@Composable
fun Picture(key: String, modifier: Modifier) {
    val entry = strings.primer?.words?.get(key)
    Image(painterResource(art.getValue(entry?.picture ?: key)), contentDescription = entry?.print ?: strings.picture(key), modifier = modifier)
}

@Composable
fun AnswerTile(
    option: String,
    play: Play,
    modifier: Modifier,
    operation: Kind? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val s = LocalStage.current
    val correct = if (operation != null) operation == play.item.operation else play.turn.answer == option
    val chosen = play.solved && correct
    val help = play.showAnswer && correct
    val missed = play.wrong == option
    val calm = LocalCalm.current
    val scale = remember { Animatable(1f) }
    LaunchedEffect(chosen, missed, play.turn.misses) {
        if (!calm && (chosen || missed)) {
            scale.animateTo(if (missed) .95f else 1.06f, tween(145))
            scale.animateTo(1f, tween(180))
        }
    }
    val rim = when {
        chosen -> Teal
        missed -> Color(0xFFFFC260)
        help -> play.page.trail.accent
        else -> Color(0xFFD8E4DA)
    }
    val radius = s.unit(26)
    Box(
        modifier.graphicsLayer {
            scaleX = scale.value
            scaleY = scale.value
            alpha = if (play.solved && !correct) .49f else 1f
        }.semantics {
            when {
                chosen -> stateDescription = play.lang.text("Correct", "נכון", "Верно")
                help -> stateDescription = play.lang.text("Hint", "רמז", "Подсказка")
                missed -> stateDescription = play.lang.tryAgain
            }
        }.tap(enabled = !play.solved) {
            if (operation == null) play.answer(option) else play.chooseOperation(operation)
        }
            .raised(radius, if (chosen) Color(0xFFE3FAEF) else Color.White, rim, s.unit(6))
            .border(if (chosen || help || missed) 4.dp else 2.dp, rim, RoundedCornerShape(radius)),
        contentAlignment = Alignment.Center,
    ) {
        content()
        if (chosen || help || missed) {
            Box(
                Modifier.align(Alignment.TopEnd).padding(s.unit(6)).size(s.unit(33))
                    .background(if (chosen) Teal else Butter, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                when {
                    chosen -> Icon(Mark.CHECK, s.unit(19), Color.White)
                    missed -> Icon(Mark.RETRY, s.unit(21), Ink)
                    else -> Icon(Mark.LIGHT, s.unit(22), Ink)
                }
            }
        }
    }
}

@Composable
fun Options(play: Play, modifier: Modifier) {
    val s = LocalStage.current
    val options = play.options
    val kind = play.item.kind
    val usePictures = kind == Kind.BLEND || kind == Kind.HEAR || kind == Kind.STORY
    BoxWithConstraints(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        val gap = s.unit(18)
        val cols = if (options.size == 4 && maxHeight > maxWidth * .47f) 2 else options.size
        val rows = options.size / cols
        val room = (maxHeight - gap * (rows - 1)) / rows
        val width = minOf((maxWidth - gap * (cols - 1)) / cols, room * 1.35f, s.unit(239))
        val height = minOf(room, width * .92f)
        Column(verticalArrangement = Arrangement.spacedBy(gap)) {
            options.chunked(cols).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                    row.forEach { option ->
                        AnswerTile(option, play, Modifier.size(width, height)) {
                            if (usePictures) Picture(option, Modifier.size(height * .74f))
                            else {
                                val pair = kind == Kind.SOUND && (!play.turn.review || play.turn.supported) && play.lang != Language.HE && play.item.value !in digraphs
                                val text = when {
                                    pair -> option + option.lowercase()
                                    kind == Kind.SOUND || kind == Kind.MATCH || kind == Kind.GAP || kind == Kind.SWAP -> option.lowercase()
                                    else -> option
                                }
                                val font = if (pair) minOf(width * .48f, height * .6f) else height * if (text.length > 1) .5f else .64f
                                Words(
                                    text, with(LocalDensity.current) { font.toSp() },
                                    color = if (play.solved && option == play.turn.answer) DarkTeal else Ink,
                                    face = Print,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
