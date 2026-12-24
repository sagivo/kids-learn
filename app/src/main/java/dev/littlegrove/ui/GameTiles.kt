package dev.littlegrove.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.littlegrove.R
import dev.littlegrove.games.*
import dev.littlegrove.learn.Buddy
import dev.littlegrove.learn.correct

internal val Mint = Color(0xFFDFF4E9)
internal val PuzzleBackground = Color(0xFFCFEDEB)

@Composable
private fun GameTile(
    modifier: Modifier, label: String? = null, enabled: Boolean = true,
    faceDown: Boolean = false, marked: Boolean = false, retry: Boolean = false, hint: Boolean = false,
    onTap: () -> Unit, content: @Composable () -> Unit,
) {
    val s = LocalStage.current
    val lang = strings
    val corner = s.unit(24)
    val fill = when {
        marked -> Mint
        faceDown -> Color(0xFFC1E7DA)
        else -> Color.White
    }
    val rim = when {
        hint -> Purple
        marked -> Teal
        retry -> Color(0xFFCC7624)
        faceDown -> Color(0xFF81BEB0)
        else -> Color(0xFFD4E2D9)
    }
    Box(
        modifier.semantics {
            if (marked) stateDescription = lang.correct
            if (retry) stateDescription = lang.tryAgain
        }.tap(label, enabled, onTap).raised(corner, fill, rim, s.unit(4))
            .border(if (hint || marked || retry) 3.dp else 2.dp, rim, RoundedCornerShape(corner)),
        contentAlignment = Alignment.Center,
    ) {
        content()
        if (marked || retry || hint) {
            val badge = (s.touch * .44f).coerceAtMost(32.dp)
            Box(
                Modifier.align(Alignment.TopEnd).size(badge).background(rim, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(if (hint) Mark.LIGHT else if (marked) Mark.CHECK else Mark.RETRY, badge * .68f, Color.White)
            }
        }
    }
}

@Composable
internal fun MemoryBoard(board: Memory, hints: Set<Int>, tap: (Int) -> Unit) {
    val s = LocalStage.current
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val gap = s.unit(15)
        val count = board.cards.size
        val cols = when (count) {
            4 -> 2
            6 -> if (maxWidth > maxHeight) 3 else 2
            8 -> if (maxWidth > maxHeight) 4 else 2
            else -> if (maxWidth > maxHeight) 4 else 3
        }
        val rows = count / cols
        val side = minOf((maxWidth - gap * (cols - 1)) / cols, (maxHeight - gap * (rows - 1)) / rows)
        Column(verticalArrangement = Arrangement.spacedBy(gap)) {
            board.cards.indices.chunked(cols).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                    for (i in row) {
                        val matched = i in board.matched
                        val hidden = !matched && i !in board.open
                        val label = strings.text("Card ${i + 1}", "קלף ${i + 1}", "Карточка ${i + 1}")
                        GameTile(
                            Modifier.size(side), label, enabled = !matched,
                            faceDown = hidden, marked = matched, hint = i in hints, onTap = { tap(i) },
                        ) {
                            if (hidden) Sprout(side * .45f)
                            else Picture(board.cards[i], Modifier.size(side * .73f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun PuzzleBoard(board: Puzzle, hints: Set<Int>, tap: (Int) -> Unit) {
    val painter = painterResource(when (board.buddy) {
        Buddy.Ollie -> R.drawable.ollie
        Buddy.Clover -> R.drawable.clover
        Buddy.Maple -> R.drawable.maple
        Buddy.Pip -> R.drawable.pip
    })
    val lang = strings
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val side = minOf(maxWidth, maxHeight)
        val width = side / board.columns
        val height = side / board.rows
        Column(Modifier.clip(RoundedCornerShape(side * .055f))) {
            board.tiles.indices.chunked(board.columns).forEach { row ->
                Row {
                    for (i in row) {
                        val piece = board.tiles[i]
                        val fixed = i == piece
                        val active = i == board.selected
                        val hint = i in hints
                        val label = lang.text("Space ${i + 1}", "מקום ${i + 1}", "Место ${i + 1}")
                        Box(
                            Modifier.size(width, height).background(PuzzleBackground)
                                .semantics {
                                    selected = active
                                    if (fixed) stateDescription = lang.correct
                                }.tap(label, !fixed) { tap(i) },
                        ) {
                            Canvas(Modifier.fillMaxSize()) {
                                val x = piece % board.columns
                                val y = piece / board.columns
                                val fullSize = Size(size.width * board.columns, size.height * board.rows)
                                clipRect {
                                    translate(-x * size.width, -y * size.height) {
                                        with(painter) { draw(fullSize) }
                                    }
                                }
                            }
                            if (!board.solved) {
                                val color = when {
                                    active -> Butter
                                    hint -> Purple
                                    fixed -> Teal
                                    else -> Cream
                                }
                                Box(Modifier.fillMaxSize().border(if (active || hint) 5.dp else 2.dp, color))
                                if (fixed || hint) {
                                    val badge = minOf(width, height) * .23f
                                    Box(
                                        Modifier.align(Alignment.TopEnd).size(badge).background(color, CircleShape),
                                        contentAlignment = Alignment.Center,
                                    ) { Icon(if (hint) Mark.LIGHT else Mark.CHECK, badge * .68f, Color.White) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun PatternBoard(board: Pattern, hints: Set<Int>, tap: (Int) -> Unit) {
    val s = LocalStage.current
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val gap = s.unit(15)
        val motif = board.motif
        val clues = motif.size * 2
        val answerSize = minOf((maxWidth - gap * 2) / board.options.size, maxHeight * .4f, s.unit(165))
        val slot = minOf(maxWidth / maxOf(clues, board.missing), (maxHeight - answerSize - gap * 3) / 2)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(gap),
        ) {
            Row {
                repeat(clues) { i -> Picture(motif[i % motif.size], Modifier.size(slot).padding(slot * .04f)) }
            }
            Row {
                repeat(board.missing) { i ->
                    val next = board.filled == i
                    Box(
                        Modifier.size(slot).padding(slot * .04f)
                            .background(if (next) Color(0xFFFFEDBA) else Mint, RoundedCornerShape(20)),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (i < board.filled) Picture(motif[i % motif.size], Modifier.fillMaxSize(.9f))
                        else if (next) Words("?", s.font(46), face = Display, fit = true)
                    }
                }
            }
            if (!board.solved) Row(
                Modifier.padding(top = gap),
                horizontalArrangement = Arrangement.spacedBy(gap),
            ) {
                board.options.forEachIndexed { i, picture ->
                    GameTile(Modifier.size(answerSize), hint = i in hints, retry = board.retry == i, onTap = { tap(i) }) {
                        Picture(picture, Modifier.size(answerSize * .72f))
                    }
                }
            }
        }
    }
}

@Composable
internal fun FigureIcon(figure: Figure, side: Dp) {
    Canvas(Modifier.size(side).padding(side * .06f)) {
        when (figure) {
            Figure.CIRCLE -> drawCircle(Color(0xFF247AAB))
            Figure.SQUARE -> drawRect(Color(0xFF247AAB))
            Figure.TRIANGLE -> drawPath(Path().apply {
                moveTo(size.width / 2, 0f)
                lineTo(size.width, size.height)
                lineTo(0f, size.height)
                close()
            }, Color(0xFF247AAB))
        }
    }
}

@Composable
private fun Figures(symbols: Symbols, side: Dp) {
    val description = strings.describe(symbols)
    Column(Modifier.semantics { contentDescription = description }, horizontalAlignment = Alignment.CenterHorizontally) {
        val unit = side * .33f
        if (symbols.count == 3) FigureIcon(symbols.figure, unit)
        Row { repeat(minOf(2, symbols.count)) { FigureIcon(symbols.figure, unit) } }
    }
}

@Composable
internal fun RuleBoard(board: RuleMatch, hints: Set<Int>, tap: (Int) -> Unit) {
    val s = LocalStage.current
    val target = board.current
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val gap = s.unit(16)
        val count = target.options.size
        val side = minOf((maxWidth - gap * (count - 1)) / count, (maxHeight - gap * 2) / 2, s.unit(198))
        Column(
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(gap),
        ) {
            Box(
                Modifier.size(side).background(Color(0xFFFFEDBA), RoundedCornerShape(18)),
                contentAlignment = Alignment.Center,
            ) { Figures(target.sample, side) }
            Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                target.options.forEachIndexed { i, option ->
                    GameTile(
                        Modifier.size(side), enabled = !board.solved, marked = board.solved && target.matches(option),
                        hint = i in hints, retry = board.retry == i, onTap = { tap(i) },
                    ) { Figures(option, side) }
                }
            }
        }
    }
}
