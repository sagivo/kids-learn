package dev.littlegrove.learn

/** Checkpoints are derived from saved evidence, not age, time, or a second score.
 * An occasional miss doesn't erase a milestone. Current strength still determines
 * whether a specific fact is ready to use in another problem. */
enum class MathStage {
    FIRST, FIVE, TEN, TEENS, BRIDGE, GROUPS, SHARING;

    fun title(lang: Language) = when (this) {
        FIRST -> lang.text("Meet 1, 2, 3", "נכיר את 1, 2, 3", "Знакомимся с 1, 2, 3")
        FIVE -> lang.text("Numbers to 5", "מספרים עד 5", "Числа до 5")
        TEN -> lang.text("Numbers to 10", "מספרים עד 10", "Числа до 10")
        TEENS -> lang.text("Numbers to 20", "מספרים עד 20", "Числа до 20")
        BRIDGE -> lang.title(Topic.BRIDGING)
        GROUPS -> lang.title(Topic.GROUPS)
        SHARING -> lang.title(Topic.SHARING)
    }
}

internal val Exercise.mathStage: MathStage get() = when (kind) {
    Kind.TENS -> MathStage.TEENS
    Kind.BRIDGE_ADD, Kind.BRIDGE_SUBTRACT -> MathStage.BRIDGE
    Kind.GROUPS -> MathStage.GROUPS
    Kind.SHARE -> MathStage.SHARING
    else -> {
        val high = if (kind == Kind.PART) total else maxOf(a, b, result)
        when {
            high > 5 -> MathStage.TEN
            high > 3 || minOf(a, b, result) == 0 -> MathStage.FIVE
            else -> MathStage.FIRST
        }
    }
}

fun Progress.mathStage(): MathStage {
    fun passed(key: String) = (records[key]?.independent ?: 0) > 0
    fun paired(n: Int) = passed("NUMBER:$n") && passed("COUNT:$n")
    if (!(1..3).all(::paired)) return MathStage.FIRST
    if (!paired(0) || !paired(5) || !paired(4) || (1..5).count { passed("MAKE:$it") } < 2) return MathStage.FIVE
    fun successes(kind: Kind) = records.count { (id, r) -> id.startsWith("$kind:") && r.independent > 0 }
    if (!paired(10) || (6..9).count(::paired) < 3 || successes(Kind.ADD) < 3 ||
        successes(Kind.SUBTRACT) < 3 || (1..9).count { passed("PART:$it:${10 - it}") } < 2
    ) return MathStage.TEN
    if (successes(Kind.TENS) < 5) return MathStage.TEENS
    if (successes(Kind.BRIDGE_ADD) < 3 || successes(Kind.BRIDGE_SUBTRACT) < 3) return MathStage.BRIDGE
    if (successes(Kind.GROUPS) < 4) return MathStage.GROUPS
    return MathStage.SHARING
}

/** Keep the first few lessons in their teaching order. After that, use at
 * most every other turn for a checkpoint, leaving space for varied practice
 * and review. A hint, miss or deferral pauses acceleration immediately. */
internal fun Progress.mathChallenge(available: List<Exercise>): Exercise? {
    if (steps % 2 != 0 || records.values.count { steps - it.last in 0..2 && it.strength > 0 } < 3) return null
    val stage = mathStage()
    if (stage < MathStage.TEN) return null
    val candidates = available.filter { it.id !in records && it.mathStage == stage }
    return when (stage) {
        // Sample numeral/quantity pairs, then ways to make ten. Never grant
        // credit for skipped variants; they still appear on ordinary turns.
        MathStage.TEN -> candidates.firstOrNull {
            it.kind == Kind.NUMBER || it.kind == Kind.COUNT || it.kind == Kind.PART && it.total == 10
        }
        MathStage.BRIDGE, MathStage.GROUPS, MathStage.SHARING -> {
            // Follow an addition with its inverse. If no new challenge is
            // ready, teach a missing component rather than bypassing it.
            candidates.firstOrNull { it.kind == Kind.BRIDGE_SUBTRACT } ?: candidates.firstOrNull()
                ?: Curriculum.math.asSequence().filter { it.mathStage == stage && it.id !in records }
                    .flatMap { it.foundation }.firstOrNull { it.id !in records && it in available }
        }
        else -> candidates.firstOrNull()
    }
}

/** These are also the concrete examples to revisit after a difficult turn. */
internal val Exercise.foundation: List<Exercise> get() {
    fun quantity(n: Int) = if (n <= 10) Exercise(Kind.COUNT, "$n") else Exercise(Kind.TENS, "10:${n - 10}")
    return when (kind) {
        Kind.TENS -> listOf(quantity(10), quantity(b))
        Kind.BRIDGE_ADD -> listOf(Exercise(Kind.PART, "$a:${10 - a}"), quantity(result), quantity(b))
        Kind.BRIDGE_SUBTRACT -> listOf(Exercise(Kind.BRIDGE_ADD, "$result:$b"), quantity(a))
        Kind.GROUPS -> listOf(quantity(b), quantity(a), quantity(result))
        Kind.SHARE -> listOf(Exercise(Kind.GROUPS, "$b:$result"), quantity(a))
        else -> emptyList()
    }
}

internal val Kind.extendedMath get() = when (this) {
    Kind.TENS, Kind.BRIDGE_ADD, Kind.BRIDGE_SUBTRACT, Kind.GROUPS, Kind.SHARE -> true
    else -> false
}

internal val Exercise.equation: String get() = when (kind) {
    Kind.TENS, Kind.BRIDGE_ADD -> "$a + $b"
    Kind.BRIDGE_SUBTRACT -> "$a − $b"
    Kind.GROUPS -> "$a × $b"
    Kind.SHARE -> "$a ÷ $b"
    else -> error("Not an extended math exercise: $id")
}

// Break a jump into two exact steps, or show multiplication as repeated addition.
internal val Exercise.strategy: String get() = when (kind) {
    Kind.BRIDGE_ADD -> "$a + ${10 - a} + ${result - 10}"
    Kind.BRIDGE_SUBTRACT -> "$a − ${a - 10} − ${10 - result}"
    Kind.GROUPS -> List(a) { "$b" }.joinToString(" + ")
    else -> equation
}

// The offline guide has numerals through ten. Use equivalent sums for
// larger quantities rather than asking the audio player for a missing clip.
internal fun Exercise.mathPrompt(hint: Boolean = false): List<String> = when (kind) {
    Kind.TENS, Kind.BRIDGE_ADD -> if (hint) listOf("start_at", "n10", "plus", "n${result - 10}", "total")
        else listOf("n$a", "plus", "n$b", "total")
    Kind.BRIDGE_SUBTRACT -> if (hint) listOf("start_at", "n10", "minus", "n${10 - result}", "story_left")
        else listOf("n10", "plus", "n${a - 10}", "minus", "n$b", "story_left")
    Kind.GROUPS -> List(2 * a - 1) { if (it % 2 == 0) "n$b" else "plus" } + "total"
    Kind.SHARE -> listOf("count_objects")
    else -> error("Missing prompt: $id")
}

internal fun Exercise.mathSuccess(): List<String> = if (result <= 10) listOf("yes", "n$result")
    else listOf("yes", "n10", "plus", "n${result - 10}")
