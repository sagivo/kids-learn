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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import dev.littlegrove.R
import dev.littlegrove.learn.Kind
import dev.littlegrove.learn.Language
import dev.littlegrove.learn.digraphs
import dev.littlegrove.learn.primer
import dev.littlegrove.learn.picture

private val art = mapOf(
    "apple" to R.drawable.pic_apple, "ball" to R.drawable.pic_ball, "cat" to R.drawable.pic_cat,
    "dog" to R.drawable.pic_dog, "egg" to R.drawable.pic_egg, "fish" to R.drawable.pic_fish,
    "goat" to R.drawable.pic_goat, "hat" to R.drawable.pic_hat, "insect" to R.drawable.pic_insect,
    "juice" to R.drawable.pic_juice, "kite" to R.drawable.pic_kite, "leaf" to R.drawable.pic_leaf,
    "moon" to R.drawable.pic_moon, "nest" to R.drawable.pic_nest, "octopus" to R.drawable.pic_octopus,
    "pig" to R.drawable.pic_pig, "queen" to R.drawable.pic_queen, "rabbit" to R.drawable.pic_rabbit,
    "sun" to R.drawable.pic_sun, "turtle" to R.drawable.pic_turtle, "umbrella" to R.drawable.pic_umbrella,
    "violin" to R.drawable.pic_violin, "web" to R.drawable.pic_web, "fox" to R.drawable.pic_fox,
    "yo-yo" to R.drawable.pic_yo_yo, "zebra" to R.drawable.pic_zebra, "bat" to R.drawable.pic_bat,
    "cab" to R.drawable.pic_cab, "cap" to R.drawable.pic_cap, "map" to R.drawable.pic_map,
    "ant" to R.drawable.pic_ant, "pin" to R.drawable.pic_pin, "pot" to R.drawable.pic_pot,
    "bag" to R.drawable.pic_bag, "log" to R.drawable.pic_log, "leg" to R.drawable.pic_leg,
    "pen" to R.drawable.pic_pen, "hen" to R.drawable.pic_hen, "bed" to R.drawable.pic_bed,
    "rat" to R.drawable.pic_rat, "cup" to R.drawable.pic_cup, "bus" to R.drawable.pic_bus,
    "bug" to R.drawable.pic_bug, "nut" to R.drawable.pic_nut, "box" to R.drawable.pic_box,
    "van" to R.drawable.pic_van, "jet" to R.drawable.pic_jet,
    "camel" to R.drawable.pic_camel, "heart" to R.drawable.pic_heart, "garden" to R.drawable.pic_garden,
    "sea" to R.drawable.pic_sea, "nose" to R.drawable.pic_nose, "tree" to R.drawable.pic_tree,
    "king" to R.drawable.pic_king, "candle" to R.drawable.pic_candle, "mountain" to R.drawable.pic_mountain,
    "flower" to R.drawable.pic_flower, "flag" to R.drawable.pic_flag, "carrot" to R.drawable.pic_carrot,
    "rose" to R.drawable.pic_rose, "ring" to R.drawable.pic_ring, "house" to R.drawable.pic_house,
    "poppy" to R.drawable.pic_poppy, "crab" to R.drawable.pic_crab, "onion" to R.drawable.pic_onion,
    "cheese" to R.drawable.pic_cheese, "whale" to R.drawable.pic_whale, "balloon" to R.drawable.pic_balloon,
    "forest" to R.drawable.pic_forest, "mouth" to R.drawable.pic_mouth, "melon" to R.drawable.pic_melon,
    "banana" to R.drawable.pic_banana, "wolf" to R.drawable.pic_wolf, "mushroom" to R.drawable.pic_mushroom,
    "pine" to R.drawable.pic_pine, "hedgehog" to R.drawable.pic_hedgehog, "needle" to R.drawable.pic_needle,
    "yogurt" to R.drawable.pic_yogurt, "cake" to R.drawable.pic_cake, "duck" to R.drawable.pic_duck,
    "bread" to R.drawable.pic_bread, "brush" to R.drawable.pic_brush, "camera" to R.drawable.pic_camera,
    "ship" to R.drawable.pic_ship, "sheep" to R.drawable.pic_sheep, "sock" to R.drawable.pic_sock,
    "rock" to R.drawable.pic_rock, "lock" to R.drawable.pic_lock, "chick" to R.drawable.pic_chick,
    "thumb" to R.drawable.pic_thumb, "bath" to R.drawable.pic_bath, "frog" to R.drawable.pic_frog,
    "drum" to R.drawable.pic_drum, "sled" to R.drawable.pic_sled, "plug" to R.drawable.pic_plug,
    "hand" to R.drawable.pic_hand, "milk" to R.drawable.pic_milk, "gift" to R.drawable.pic_gift,
    "horse" to R.drawable.pic_horse, "screen" to R.drawable.pic_screen, "top" to R.drawable.pic_top,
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
