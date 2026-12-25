package dev.littlegrove.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import dev.littlegrove.GroveModel
import dev.littlegrove.UsageAction
import dev.littlegrove.Page
import dev.littlegrove.games.*
import dev.littlegrove.learn.correct

@Composable
fun GameBoard(model: GroveModel, page: Page.Playing) {
    val child = model.current ?: return
    val s = LocalStage.current
    val lang = strings
    val voice = LocalVoice.current
    val board = page.board
    var help by remember(board) { mutableStateOf(false) }
    fun toggleHelp() {
        help = !help
        if (help) model.usage.action(UsageAction.GAME_HINT)
    }
    val hints = if (help) board.hint() else emptySet()
    val speak = {
        if (board.solved) voice.say("yes", page.game.activity) else voice.say(board.cue)
    }
    // The open-ended drawing has no spoken task. Don't ask the child to
    // press the check mark as soon as they open an empty sketchbook.
    LaunchedEffect(board.cue, board.solved, lang) { if (board !is Drawing || board.solved) speak() }
    val gap = s.unit(24).coerceAtLeast(12.dp)
    val show = lang.text("Show me", "הדגמה", "Покажи")
    Box(Modifier.fillMaxSize().background(Color(0x32FFFAE6))) {
        if (board is Drawing && !board.solved) {
            DrawingBoard(model, board, speak)
            return@Box
        }
        TopRow {
            if (!board.solved) CircleAction(Mark.BACK, lang.back) { model.back() }
            Words(lang.gameName(page.game), s.font(40), Modifier.weight(1f), face = Display, fit = true)
            if (board.solved) {
                Action(
                    lang.text("All done", "סיימנו", "Готово"),
                    Modifier.widthIn(max = s.w * .38f), icon = Mark.HOME, primary = true,
                ) { model.back() }
            } else if (s.small) CircleAction(Mark.LIGHT, show) { toggleHelp() }
            else Action(show, icon = Mark.LIGHT) { toggleHelp() }
            SoundButton(model, speak)
        }
        val prompt = if (board.solved) lang.offscreen(page.game) else lang.direction(board)
        val guide: @Composable (Modifier) -> Unit = { modifier ->
            val size = if (s.wide) minOf(s.w * .22f, s.h * .33f) else minOf(s.w * .26f, s.h * .16f)
            val image: @Composable () -> Unit = {
                when {
                    board is Puzzle && !board.solved -> BuddyImage(
                        board.buddy, Modifier.size(size).background(PuzzleBackground, RoundedCornerShape(12)).padding(3.dp),
                        description = lang.describe(board.buddy),
                    )
                    board is RuleMatch && !board.solved -> {
                        // A non-reader playing without sound can see which attribute matters.
                        val rule = board.current
                        Box(Modifier.size(size).background(Mint, RoundedCornerShape(18)), contentAlignment = Alignment.Center) {
                            if (rule.byShape) FigureIcon(rule.sample.figure, size * .64f)
                            else Words("${rule.sample.count}", s.font(112), face = Print, color = DarkTeal, fit = true)
                        }
                    }
                    else -> BuddyImage(child.buddy, Modifier.size(size), talking = voice.speaking)
                }
            }
            val line: @Composable (Modifier) -> Unit = { space ->
                Column(space, horizontalAlignment = Alignment.CenterHorizontally) {
                    if (board.solved) Words(lang.correct, s.font(30), color = DarkTeal, face = Display, fit = true)
                    Words(prompt, s.font(28), lines = 5, fit = true)
                }
            }
            val card = modifier.hear(lang.hearDirections, speak).raised(s.unit(34)).padding(gap * .68f)
            if (s.wide) Column(
                card, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(gap * .5f),
            ) {
                image()
                line(Modifier.weight(1f, false))
            } else Row(card, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(gap * .55f)) {
                image()
                line(Modifier.weight(1f))
            }
        }
        val panel: @Composable (Modifier) -> Unit = { modifier ->
            Box(
                modifier.raised(s.unit(40)).padding(gap * .75f),
                contentAlignment = Alignment.Center,
            ) {
                when (board) {
                    is Drawing -> DrawingPaper(board)
                    is Memory -> MemoryBoard(board, hints, model::gameTap)
                    is Puzzle -> LeftToRight { PuzzleBoard(board, hints, model::gameTap) }
                    is Pattern -> PatternBoard(board, hints, model::gameTap)
                    is RuleMatch -> RuleBoard(board, hints, model::gameTap)
                }
            }
        }
        val body = Modifier.fillMaxSize().padding(
            start = s.margin, end = s.margin, top = s.top + s.touch + gap, bottom = gap * 1.25f,
        )
        if (s.wide) Row(
            body, verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(gap, Alignment.CenterHorizontally),
        ) {
            guide(Modifier.width(s.w * .29f))
            panel(Modifier.weight(1f, false).widthIn(max = s.unit(780)).fillMaxHeight())
        } else Column(
            body, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(gap),
        ) {
            guide(Modifier.fillMaxWidth().heightIn(max = s.h * .26f))
            panel(Modifier.weight(1f).fillMaxWidth())
        }
    }
}

@Composable
fun GameBreak(model: GroveModel, game: Game) {
    val child = model.current ?: return
    val s = LocalStage.current
    val voice = LocalVoice.current
    val lang = strings
    val speak = { voice.say("game_break", game.activity) }
    LaunchedEffect(lang) { speak() }
    TopRow {
        Spacer(Modifier.weight(1f))
        SoundButton(model, speak)
    }
    Box(Modifier.fillMaxSize().padding(horizontal = if (s.wide) s.touch + s.margin else s.margin), contentAlignment = Alignment.Center) {
        Column(
            Modifier.widthIn(max = 560.dp).raised(s.unit(40)).padding(s.unit(28)),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(s.unit(16)),
        ) {
            Words(lang.breakTime, s.font(42), face = Display, fit = true)
            Words("${lang.gameName(game)} · ${lang.gamesDone}", s.font(25), color = Muted, fit = true)
            BuddyImage(child.buddy, Modifier.size(minOf(s.h * .23f, s.unit(190))))
            Words(lang.offscreen(game), s.font(27), Modifier.weight(1f, false), lines = 5, fit = true)
            Action(lang.gameHome, icon = Mark.HOME, primary = true) { model.back() }
        }
    }
}
