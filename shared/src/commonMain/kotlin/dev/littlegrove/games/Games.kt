package dev.littlegrove.games

import dev.littlegrove.learn.Buddy
import kotlin.random.Random

enum class Game(val activity: String) {
    MEMORY("game_socks"), PUZZLE("game_draw"), PATTERN("game_clap"), RULES("game_sort"), DRAWING("game_draw");

    fun round(age: Int, random: Random = Random.Default): Round {
        require(age in 3..6)
        val pictures = listOf("apple", "cat", "fish", "kite", "moon", "leaf", "sun", "turtle", "ball", "bus")
        return when (this) {
            DRAWING -> Drawing(age * 2)
            MEMORY -> {
                val pairs = if (age == 6) 6 else age - 1
                val faces = pictures.shuffled(random).take(pairs)
                Memory((faces + faces).shuffled(random))
            }
            PUZZLE -> {
                val cols = if (age < 5) 2 else 3
                val count = cols * if (age == 6) 3 else 2
                val tiles = MutableList(count) { it }
                // Leave one piece in place at three. Three movable pieces
                // still require a choice between possible swaps. Otherwise
                // shuffle every piece, with no accidental solved squares.
                val moving = tiles.shuffled(random).take(if (age == 3) 3 else count)
                var shuffled: List<Int>
                do {
                    shuffled = moving.shuffled(random)
                } while (moving.indices.any { moving[it] == shuffled[it] })
                moving.forEachIndexed { i, slot -> tiles[slot] = shuffled[i] }
                Puzzle(Buddy.entries.random(random), cols, tiles)
            }
            PATTERN -> {
                val motif = when (age) {
                    3, 4 -> "AB"
                    5 -> listOf("AAB", "ABB", "ABC").random(random)
                    else -> listOf("ABAC", "ABBC", "AABC", "ABCC").random(random)
                }
                val options = pictures.shuffled(random).take(if (age == 3) 2 else 3)
                Pattern(motif.map { options[it - 'A'] }, options.shuffled(random), if (age == 4) 3 else motif.length)
            }
            RULES -> {
                val rules = when (age) {
                    3 -> "SSS"
                    4 -> "SSNN"
                    5 -> "SSNNS"
                    else -> listOf("SNSNNS", "NSSNSN", "SNSSNS").random(random)
                }
                // Even when the rule repeats, a new sample makes a successful
                // choice visible without a sound effect or reward animation.
                var previous: Figure? = null
                RuleMatch(rules.map { rule ->
                    val shape = Figure.entries.filterNot { it == previous }.random(random)
                    previous = shape
                    val (other, third) = (Figure.entries - shape).shuffled(random)
                    val (count, different, extra) = (1..3).shuffled(random)
                    val choices = buildList {
                        add(Symbols(shape, if (age == 3) 1 else different))
                        add(Symbols(other, if (age == 3) 1 else count))
                        if (age == 6) add(Symbols(third, extra))
                    }
                    Match(rule == 'S', Symbols(shape, if (age == 3) 1 else count), choices.shuffled(random))
                })
            }
        }
    }
}

/** A round ends on its last move. No points, deadlines or automatic replay. */
sealed interface Round {
    val solved: Boolean
    val cue: String
    fun tap(index: Int): Round
}

/** Highlight one possible next move without turning a card or placing a piece. */
fun Round.hint(): Set<Int> {
    if (solved) return emptySet()
    return when (this) {
        is Drawing -> sheet.areas.indices.firstOrNull { it !in picture.fills }?.let(::setOf) ?: emptySet()
        is Memory -> {
            val picked = open.singleOrNull()
            val first = picked ?: cards.indices.first { it !in matched }
            cards.indices.filter { it != picked && cards[it] == cards[first] }.toSet()
        }
        is Puzzle -> {
            val first = selected ?: tiles.indices.first { tiles[it] != it }
            if (selected == null) setOf(first) else setOf(tiles[first])
        }
        is Pattern -> setOf(options.indexOf(motif[filled % motif.size]))
        is RuleMatch -> setOf(current.options.indexOfFirst(current::matches))
    }
}

data class Memory(
    val cards: List<String>,
    val matched: Set<Int> = emptySet(),
    val open: List<Int> = emptyList(),
) : Round {
    override val solved get() = matched.size == cards.size
    override val cue get() = "game_memory"

    override fun tap(index: Int): Memory {
        if (index !in cards.indices || index in matched) return this
        // Two different cards stay visible until the child starts another pair.
        if (open.size != 1) return copy(open = listOf(index))
        val first = open.single()
        if (first == index) return this
        return if (cards[first] == cards[index]) copy(matched = matched + first + index, open = emptyList())
        else copy(open = listOf(first, index))
    }
}

data class Puzzle(
    val buddy: Buddy,
    val columns: Int,
    val tiles: List<Int>,
    val selected: Int? = null,
) : Round {
    val rows get() = tiles.size / columns
    override val solved get() = tiles.indices.all { tiles[it] == it }
    override val cue get() = "game_puzzle"

    override fun tap(index: Int): Puzzle {
        if (index !in tiles.indices || tiles[index] == index) return this
        val first = selected ?: return copy(selected = index)
        val swapped = tiles.toMutableList()
        swapped[first] = tiles[index]
        swapped[index] = tiles[first]
        return copy(tiles = swapped, selected = null)
    }
}

data class Pattern(
    val motif: List<String>,
    val options: List<String>,
    val missing: Int,
    val filled: Int = 0,
    val retry: Int? = null,
) : Round {
    override val solved get() = filled == missing
    override val cue get() = "game_pattern"
    override fun tap(index: Int): Pattern {
        if (solved || index !in options.indices) return this
        return if (options[index] == motif[filled % motif.size]) copy(filled = filled + 1, retry = null)
        else copy(retry = index)
    }
}

enum class Figure { CIRCLE, SQUARE, TRIANGLE }
data class Symbols(val figure: Figure, val count: Int)

data class Match(val byShape: Boolean, val sample: Symbols, val options: List<Symbols>) {
    fun matches(choice: Symbols) =
        if (byShape) choice.figure == sample.figure else choice.count == sample.count
}

data class RuleMatch(val turns: List<Match>, val step: Int = 0, val retry: Int? = null) : Round {
    override val solved get() = step == turns.size
    val current get() = turns[minOf(step, turns.lastIndex)]
    override val cue get() = if (current.byShape) "game_shape" else "game_count"
    override fun tap(index: Int): RuleMatch {
        if (solved || index !in current.options.indices) return this
        return if (current.matches(current.options[index])) copy(step = step + 1, retry = null)
        else copy(retry = index)
    }
}
