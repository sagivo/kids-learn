package dev.littlegrove.learn

import dev.littlegrove.games.Game
import dev.littlegrove.games.GameSettings
import dev.littlegrove.games.GameUse
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonNames
import kotlin.random.Random

// Earlier installations stored the guide by name in each child profile.
@OptIn(ExperimentalSerializationApi::class)
@Serializable
enum class Buddy(val animal: String) {
    @JsonNames("Ollie") Pip("fox"),
    @JsonNames("Clover") Maple("bear"),
}

@Serializable
data class Family(
    val kids: List<Child> = emptyList(),
    val sound: Boolean = true,
    val reduceMotion: Boolean = false,
)

@Serializable
data class Child(
    val id: String,
    val name: String,
    val age: Int,
    val buddy: Buddy,
    val reading: Progress = Progress(),
    val math: Progress = Progress(),
    val games: Map<Game, GameSettings> = emptyMap(),
    val gameUse: Map<Game, GameUse> = emptyMap(),
    // The original reading slot holds English, including on previously
    // localized installs: those lessons always taught English.
    val otherReading: Map<Language, Progress> = emptyMap(),
) {
    fun progress(trail: Trail, lang: Language = Language.EN) = when {
        trail == Trail.MATH -> math
        lang == Language.EN -> reading
        else -> otherReading[lang] ?: Progress(language = lang)
    }
    fun update(trail: Trail, progress: Progress) = when {
        trail == Trail.MATH -> copy(math = progress)
        progress.language == Language.EN -> copy(reading = progress)
        else -> copy(otherReading = otherReading + (progress.language to progress))
    }
}

@Serializable
enum class Support { HINT, RETRY, LATER }

@Serializable
data class Record(
    val attempts: Int = 0,
    val independent: Int = 0,
    val strength: Int = 0,
    val due: Int = 0,
    val last: Int = 0,
    val lastSupport: Support? = null,
)

@Serializable
data class Turn(
    val item: Exercise,
    val seed: Int,
    val level: Int,
    val review: Boolean,
    val hints: Int = 0,
    val misses: Int = 0,
    val solved: Boolean = false,
    val letterCount: Int = 0,
    val picked: List<Int> = emptyList(),
    val trace: TracePosition? = null,
    // Old saves have no version. Keep their sound choices and movable letters
    // in the same places even after changing the introductory letter order.
    // Version 2 began with A, T and C.
    val choiceVersion: Int = 1,
    val operationChosen: Boolean = false,
    val partChecked: Boolean = false,
    val modeling: Boolean = false,
    // A second tracing turn uses real ink over a faint model. Keep the board
    // fixed even if practice in another session changes the letter's record.
    val outline: Boolean = false,
) {
    val supported get() = hints > 0 || misses > 0
    val freehand get() = (item.kind == Kind.COPY || outline) && hints == 0
    val showOutline get() = freehand && item.topic == Topic.LETTERS && (outline || misses > 0)
    val choices get() = (2 + level).coerceAtMost(4)
    val answer get() = when (item.kind) {
        Kind.TRACE, Kind.COPY, Kind.MATCH, Kind.SOUND, Kind.HEAR, Kind.BLEND, Kind.BUILD, Kind.HEART -> item.value
        Kind.GAP, Kind.SWAP -> item.symbols[item.gap].uppercase()
        Kind.STORY -> item.story.answer
        else -> item.result.toString()
    }

    // A turn keeps the same alternatives and positions through a retry or restart.
    fun options(): List<String> {
        val random = Random(seed)
        val foils = item.language.primer?.alternatives(item, answer, random, sameStart = choiceVersion > 2) ?: when (item.kind) {
            Kind.TRACE, Kind.COPY, Kind.BUILD, Kind.HEART, Kind.MAKE -> return emptyList()
            Kind.SOUND, Kind.MATCH -> if (item.value in digraphs) digraphFoils(answer).shuffled(random) else {
                val letters = when {
                    choiceVersion == 1 && item.kind == Kind.SOUND -> originalOrder.map { "$it" }
                    choiceVersion <= 2 -> secondOrder.map { "$it" }
                    else -> Curriculum.reading.filter { it.kind == Kind.MATCH }.map { it.value }
                }
                val bank = letters.take(maxOf(5, letters.indexOf(answer) + 2))
                // Both letters can represent /k/; don't ask the child to distinguish them by ear.
                bank.filterNot { it == answer || setOf(it, answer) == setOf("C", "K") }.shuffled(random)
            }
            Kind.GAP, Kind.SWAP -> {
                // Middle sounds contrast short vowels; the other positions
                // contrast consonants. Never offer K as an alternative to C.
                val pool = when {
                    answer in digraphs -> digraphFoils(answer)
                    item.gapPosition == 1 -> "AIOEU".map { "$it" }
                    item.gapPosition == 0 -> "TCBSNPMDGHLRFWVJZ".map { "$it" }
                    else -> "TBNPGDLSM".map { "$it" }
                }
                val taught = Curriculum.reading.takeWhile { it != item }
                    .filter { it.kind == Kind.SOUND }.map { it.value }
                pool.filter { it != answer }.shuffled(random).sortedBy { it !in taught }
            }
            Kind.HEAR -> {
                // Start with words that sound different. Later choices share
                // more of the word, so every sound in it matters.
                val near = pictures.getValue(answer)
                if (level >= 2) near.shuffled(random).sortedByDescending { alike(it) }
                else listeningWords.filterNot { it == answer || it in near }.shuffled(random).sortedBy { alike(it) }
            }
            Kind.BLEND -> if (choiceVersion <= 2) pictures.getValue(answer)
                // Beginners often read the first letter and guess. Offer a
                // picture that starts the same way whenever there is one.
                else pictures.getValue(answer).shuffled(random).sortedByDescending { alike(it) }
            Kind.STORY -> listOf(item.story.other)
            Kind.MORE, Kind.FEWER -> listOf("${item.a + item.b - item.result}")
            Kind.TENS, Kind.BRIDGE_ADD, Kind.BRIDGE_SUBTRACT, Kind.GROUPS, Kind.SHARE -> {
                val range = when (item.kind) {
                    Kind.TENS, Kind.BRIDGE_ADD -> 10..20
                    Kind.BRIDGE_SUBTRACT -> 1..10
                    Kind.SHARE -> 1..6
                    else -> 1..20
                }
                val n = item.result
                val slips = when (item.kind) {
                    Kind.GROUPS -> listOf(n - item.b, n + item.b, item.a + item.b)
                    Kind.SHARE -> listOf(item.b, n - 1, n + 1)
                    else -> listOf(n - 1, n + 1, n - 2, n + 2)
                }
                (slips.shuffled(random) + range.shuffled(random)).distinct()
                    .filter { it in range && it != n }.map { "$it" }
            }
            else -> {
                val n = item.result
                val early = item.kind in listOf(Kind.NUMBER, Kind.COUNT, Kind.QUICK) ||
                    choiceVersion >= 2 && item.a != 0
                val start = if (n in 1..3 && early) 1 else 0
                (start..10).filter { it != n }.shuffled(random).sortedBy { kotlin.math.abs(it - n) }.map { "$it" }
            }
        }
        // Leaving the word unchanged isn't an answer to "change one letter".
        val old = if (item.kind == Kind.SWAP) item.fromLetters[item.gap].filter(Char::isLetter).uppercase() else null
        return (foils.filterNot { it == old }.take(choices - 1) + answer).shuffled(random)
    }

    private fun alike(other: String): Int {
        val word = item.symbols
        val sounds = other.graphemes()
        return word.indices.count { word[it] == sounds.getOrNull(it) } + if (word.first() == sounds.first()) 2 else 0
    }

    /** An extra tile, when present, comes from a previously introduced letter. */
    fun tiles(): List<String> {
        if (!item.spelled) return emptyList()
        val random = Random(seed)
        val letters = item.symbols.toMutableList()
        if (level >= 2 && letters.size < 4) {
            val available = when {
                choiceVersion > 2 || item.language != Language.EN -> Curriculum.trail(Trail.READING, item.language)
                    .takeWhile { it != item }.filter { it.kind == Kind.SOUND }.map { it.value }
                choiceVersion == 1 -> originalOrder.take(originalLetterCount(item.value)).map { "$it" }
                else -> secondOrder.take(originalLetterCount(item.value).let { if (it <= 10) it - 1 else it }).map { "$it" }
            }
            // An extra k beside c, or h beside sh, could also look right.
            val pool = available.map { it.lowercase() }
                .filterNot { it in letters || it in listOf("q", "k", "ck") || letters.any { sound -> it in sound || sound in it } }
            pool.randomOrNull(random)?.let { letters.add(it) }
        }
        letters.shuffle(random)
        // A shuffled rack should never display the solution in reading order.
        if (letters.filter { it in item.symbols } == item.symbols) letters.reverse()
        return letters
    }

    private companion object {
        const val originalOrder = "ABCDTMSPINGOLEHRUFKXWVJYZQ"
        const val secondOrder = "ATCBSINPMOGDLEHRUFKXWVJYZQ"
        fun digraphFoils(answer: String) = (digraphs.keys + listOf("S", "H", "T", "P"))
            .filterNot { it == answer }
        fun originalLetterCount(word: String) = when (word) {
            "cat", "bat", "cab" -> 5
            "cap", "map", "ant", "pin" -> 10
            "pig", "dog", "pot", "bag" -> 12
            "log", "leg", "pen", "hen", "hat", "bed" -> 15
            "rat", "sun", "cup", "bus", "bug", "nut" -> 17
            "fox", "box" -> 20
            else -> 26
        }
    }

    val abstractMath get() = review && level >= 2 && !supported &&
        (item.kind.extendedMath || item.kind in listOf(Kind.ADD, Kind.SUBTRACT, Kind.PROBLEM, Kind.BEFORE, Kind.AFTER))
    val choosingOperation get() = item.kind == Kind.PROBLEM && !solved && !operationChosen
    val composing get() = item.kind == Kind.PART && !solved && !partChecked
    val counting get() = !solved && !choosingOperation && when (item.operation) {
        Kind.COUNT -> picked.size < item.a
        Kind.QUICK -> misses > 0 && picked.size < item.a
        Kind.ADD, Kind.SUBTRACT -> !abstractMath && picked.size < item.b
        Kind.GROUPS, Kind.SHARE -> !abstractMath && picked.size < slots
        else -> false
    }
    // A familiar quantity can look different on a later visit. Keep the
    // arrangement stable while the child counts, asks for help or restarts.
    internal val quickColumns: Int get() {
        val n = item.a
        if (!review || choiceVersion < 2) return minOf(2, n)
        return Random(seed).nextInt(if (n <= 2) 1 else 2, n + 1)
    }
    val blending get() = item.kind == Kind.BLEND && !modeling && !solved && (!review || misses > 0) &&
        hints == 0 && letterCount < item.blendParts.size
    // At first the letter to change is marked. Later the child compares the
    // two words and finds it before choosing its replacement.
    val locating get() = item.kind == Kind.SWAP && !modeling && !solved && level >= 2 && !supported && letterCount == 0
    val canAnswer get() = !solved && !modeling && !choosingOperation && !counting && !composing && !blending && !locating &&
        (!item.spelled || letterCount == item.symbols.size)
    val slots get() = when (item.operation) {
        Kind.MAKE -> if (item.a < 5) 5 else 10
        Kind.PART -> if (item.total <= 5) 5 else 10
        Kind.ADD -> item.b
        Kind.GROUPS -> item.a
        Kind.SHARE -> item.result // One round deals one to every group.
        Kind.SUBTRACT, Kind.COUNT, Kind.QUICK -> item.a
        else -> 0
    }

    // Start from the child's actual set, including nonconsecutive selections.
    // Highlight only the changes needed to get from here to the target.
    val guidedPicks: List<Int> get() {
        if (hints == 0 || solved) return emptyList()
        val target = when {
            composing -> item.b
            item.kind == Kind.MAKE -> item.a
            counting && (item.kind == Kind.COUNT || item.kind == Kind.QUICK) -> item.a
            counting && (item.kind == Kind.GROUPS || item.kind == Kind.SHARE) -> slots
            counting -> item.b
            else -> return emptyList()
        }
        if (picked.size >= target) return picked.drop(target)
        val first = if (composing) item.a else 0
        return (first until slots).filter { it !in picked }.take(target - picked.size)
    }

    fun pick(index: Int): Turn {
        val reversible = item.kind == Kind.MAKE || composing
        if (solved || (!counting && !reversible) || index !in 0 until slots) return this
        if (composing && index < item.a) return this
        if (item.kind == Kind.SHARE && index != picked.size) return this
        if (index in picked) return if (reversible) copy(picked = picked - index) else this
        return copy(picked = picked + index)
    }

    fun locate(index: Int): Turn = when {
        !locating -> this
        index == item.gap -> copy(letterCount = 1)
        else -> copy(misses = misses + 1)
    }

    fun chooseOperation(choice: Kind): Turn {
        if (!choosingOperation || choice !in listOf(Kind.ADD, Kind.SUBTRACT)) return this
        return if (choice == item.operation) copy(operationChosen = true) else copy(misses = misses + 1)
    }

    fun checkPart(): Turn {
        if (!composing) return this
        return if (picked.size == item.b) copy(partChecked = true) else copy(misses = misses + 1)
    }
}

@Serializable
data class Session(
    val length: Int,
    val turn: Turn,
    val past: List<Exercise> = emptyList(),
    val focus: Topic? = null,
) {
    val last get() = past.size + 1 >= length
}

@Serializable
data class Progress(
    val records: Map<String, Record> = emptyMap(),
    val steps: Int = 0,
    val session: Session? = null,
    val practice: Session? = null,
    val pausedPractice: Map<String, Session> = emptyMap(),
    val language: Language = Language.EN,
) {
    fun active(focused: Boolean) = if (focused) practice else session
    fun withSession(focused: Boolean, value: Session?) =
        if (focused) copy(practice = value) else copy(session = value)

    // Preserve the active practice slot used by 1.0. A topic and the single
    // activity suggested to a grown-up can each hold their own unfinished turn.
    private val Session.slot get() = if (length == 1) "single" else requireNotNull(focus).name
    fun practiceFor(topic: Topic?) = (topic?.name ?: "single").let { key ->
        practice?.takeIf { it.slot == key } ?: pausedPractice[key]
    }

    internal fun openPractice(topic: Topic?): Progress {
        val key = topic?.name ?: "single"
        if (practice?.slot == key) return this
        val paused = if (practice == null) pausedPractice else pausedPractice + (practice.slot to practice)
        return copy(practice = paused[key], pausedPractice = paused - key)
    }

    fun updateTurn(focused: Boolean, change: (Turn) -> Turn): Progress {
        val current = active(focused) ?: return this
        if (current.turn.solved) return this
        return withSession(focused, current.copy(turn = change(current.turn)))
    }
}

/**
 * Review intervals count learning opportunities, never seconds or consecutive days.
 * Criteria are local to an exercise: writing A cannot demonstrate decoding "cat".
 */
object Coach {
    private const val FIRST_LETTER_GAP = 3
    private val recognition = setOf(Kind.SOUND, Kind.MATCH)

    private fun Progress.recognizes(letter: String): Boolean {
        val symbol = letter.uppercase()
        val hasPair = symbol !in digraphs && (language != Language.HE || letter.single() in finals)
        return (records["SOUND:$symbol"]?.strength ?: 0) >= 2 &&
            (!hasPair || (records["MATCH:$symbol"]?.strength ?: 0) >= 2)
    }

    private fun ready(item: Exercise, progress: Progress): Boolean {
        fun known(kind: Kind, value: String, needed: Int = 1) = (progress.records["$kind:$value"]?.strength ?: 0) >= needed
        fun sounds(letters: List<String>) = letters.all { progress.recognizes(it) }
        fun reads(text: String) = text.split(" ").all { token ->
            val word = token.filter(Char::isLetter).lowercase()
            when {
                item.language != Language.EN -> sounds(word.map { "$it" })
                word in trickyWords -> known(Kind.HEART, word)
                else -> sounds(word.graphemes())
            }
        }
        return when (item.kind) {
            Kind.SOUND -> item.value !in digraphs || sounds(item.value.map { "$it" })
            Kind.COPY -> known(Kind.TRACE, item.value, if (item.topic == Topic.LETTERS) 2 else 1)
            Kind.BLEND, Kind.HEART -> sounds(item.symbols)
            Kind.BUILD, Kind.GAP -> known(Kind.BLEND, item.word) && sounds(item.symbols)
            Kind.SWAP -> known(Kind.BLEND, item.word) && known(Kind.BLEND, item.from) && sounds(item.symbols)
            Kind.STORY -> known(Kind.BLEND, item.story.answer) && known(Kind.BLEND, item.story.other) &&
                reads(item.story.first) && reads(item.story.second)
            Kind.QUICK, Kind.MAKE -> known(Kind.COUNT, item.value)
            Kind.BEFORE, Kind.AFTER -> listOf(item.a, item.result).all { known(Kind.COUNT, "$it") }
            Kind.ADD, Kind.SUBTRACT -> listOf(item.a, item.b, item.result).all { known(Kind.COUNT, "$it") }
            Kind.PART -> listOf(item.a, item.b, item.total).all { known(Kind.COUNT, "$it") }
            Kind.PROBLEM -> known(item.operation, item.problem.fact.value) && ready(item.problem.fact, progress)
            Kind.MORE, Kind.FEWER -> known(Kind.COUNT, "${item.a}") && known(Kind.COUNT, "${item.b}")
            Kind.TENS, Kind.BRIDGE_ADD, Kind.BRIDGE_SUBTRACT, Kind.GROUPS, Kind.SHARE ->
                item.foundation.all { known(it.kind, it.value) }
            else -> true
        }
    }

    /** Keep the first few symbols in reach if a beginner needs repeated
     * support. Motor control doesn't decide when to learn another sound. */
    private fun available(trail: Trail, progress: Progress): List<Exercise> {
        val records = progress.records
        val bank = Curriculum.trail(trail, progress.language)
        val stage = if (trail == Trail.MATH) progress.mathStage() else null
        // After two different examples need support, consolidate that skill
        // instead of piling on more unfamiliar examples of the same kind.
        val pauseNew = if (stage == null) emptySet() else bank.asSequence()
            .filter { it.mathStage <= stage && records[it.id]?.strength == 0 }
            .groupingBy { it.kind }.eachCount().filterValues { it >= 2 }.keys
        val checks = if (trail == Trail.READING) recognition else setOf(Kind.COUNT, Kind.NUMBER)
        // Digraphs come after the letters they are made from.
        val symbols = bank.filter { it.kind == Kind.TRACE || it.kind == Kind.SOUND }.map { it.value }.distinct()
        val familiar = symbols.filter { symbol ->
            if (trail == Trail.MATH) checks.any { (records["$it:$symbol"]?.independent ?: 0) > 0 }
            else progress.recognizes(symbol)
        }
        // Listening needs no letters, so it can continue beside them. Hold
        // back further words while two are still hard to hear.
        val words = bank.filter { it.kind == Kind.HEAR }
        val heard = words.filter { (records[it.id]?.strength ?: 0) > 0 }
        val listening = heard + words.filterNot { it in heard }.take(2)
        val open = familiar + symbols.filterNot { it in familiar }.take(3)
        // If writing was skipped or two different shapes needed help, space
        // all writing tasks apart, even when several other traces are due.
        val writing = bank.filter { it.kind == Kind.TRACE || it.kind == Kind.COPY }
            .mapNotNull { records[it.id] }.sortedByDescending { it.last }.take(2)
        val restHand = writing.isNotEmpty() && progress.steps - writing.first().last < 3 &&
            (writing.first().lastSupport == Support.LATER || writing.size == 2 && writing.all { it.strength == 0 })
        return bank.filter { item ->
            if (stage != null && item.mathStage > stage) return@filter false
            val motor = item.kind == Kind.TRACE || item.kind == Kind.COPY
            if (!motor && item.kind !in checks && item.kind in pauseNew && item.id !in records) return@filter false
            val introduction = item.kind in checks || motor
            if (item.kind == Kind.HEAR) return@filter item in listening || item.id in records
            !(motor && restHand) && (!introduction || item.value in open || item.id in records) && ready(item, progress)
        }
    }

    // After difficulty, put a relevant, already familiar example in the gap
    // before a retry. Never force a child straight back into a skipped task.
    private fun simplerExample(item: Exercise): List<Exercise> = when (item.kind) {
        Kind.COPY -> listOf(Exercise(Kind.TRACE, item.value))
        Kind.BLEND, Kind.HEART -> item.symbols.map { Exercise(Kind.SOUND, it.uppercase()) }
        Kind.GAP -> listOf(Exercise(Kind.SOUND, item.symbols[item.gap].uppercase()), Exercise(Kind.BLEND, item.word))
        Kind.SWAP -> listOf(item.word, item.from).map { Exercise(Kind.BLEND, it) }
        Kind.BUILD -> listOf(Exercise(Kind.BLEND, item.word))
        Kind.STORY -> listOf(item.story.answer, item.story.other).map { Exercise(Kind.BLEND, it) }
        Kind.QUICK, Kind.MAKE -> listOf(Exercise(Kind.COUNT, item.value))
        Kind.AFTER, Kind.BEFORE, Kind.MORE, Kind.FEWER, Kind.ADD, Kind.SUBTRACT ->
            listOf(item.result, item.a).map { Exercise(Kind.COUNT, "$it") }
        Kind.PART -> listOf(Exercise(Kind.COUNT, "${item.total}"))
        Kind.PROBLEM -> listOf(item.problem.fact)
        Kind.TENS, Kind.BRIDGE_ADD, Kind.BRIDGE_SUBTRACT, Kind.GROUPS, Kind.SHARE -> item.foundation
        else -> emptyList()
    }.map { it.copy(language = item.language) }

    private data class Plan(val item: Exercise, val modelAgain: Boolean = false)

    private fun plan(trail: Trail, progress: Progress, focus: Topic?): Plan {
        val records = progress.records
        // A grown-up can open any topic without unlocking it for regular reviews.
        val bank = when (focus) {
            null -> available(trail, progress)
            Topic.LETTERS -> Curriculum.topic(focus, progress.language).filter { ready(it, progress) }
            else -> Curriculum.topic(focus, progress.language)
        }
        val seen = bank.filter { it.id in records }
        val challenge = if (trail == Trail.MATH && focus == null) progress.mathChallenge(bank) else null
        val fresh = challenge ?: bank.firstOrNull { it.id !in records }
        fun score(item: Exercise) = records.getValue(item.id)
        if (focus == null) {
            val recent = seen.find { score(it).last == progress.steps && score(it).strength == 0 }
            if (recent != null && score(recent).lastSupport != Support.LATER) {
                val example = simplerExample(recent).firstOrNull {
                    it in seen && score(it).strength > 0 && score(it).last < progress.steps - 1
                }
                if (example != null) return Plan(example, modelAgain = true)
            }
        }
        val due = seen.filter { score(it).due <= progress.steps }
        val byNeed = compareBy<Exercise>({ score(it).strength }, { score(it).due })
        val revisit = due.minWithOrNull(byNeed)
        // Insert a supported retry after a different task. Keep introducing new
        // material even when fine motor work is harder than sound recognition.
        if (revisit != null && score(revisit).strength == 0 && progress.steps % 3 != 0) return Plan(revisit)
        // A second encounter while the shape or sound is still familiar takes
        // priority over introducing another letter, even across short sessions.
        if (trail == Trail.READING) {
            // Older profiles could have a first trace scheduled 30 turns out.
            val repeat = seen.filter {
                (it.kind in recognition || it.kind == Kind.TRACE) &&
                    score(it).strength == 1 && progress.steps - score(it).last >= FIRST_LETTER_GAP
            }.minByOrNull { score(it).last }
            if (repeat != null) return Plan(repeat)
        }
        if (fresh != null && (revisit == null || progress.steps % 4 != 3)) return Plan(fresh)
        return Plan(revisit ?: seen.minBy { score(it).due })
    }

    fun recommend(trail: Trail, progress: Progress, focus: Topic? = null) = plan(trail, progress, focus).item

    /** Use the three most recently tried examples of this skill, plus the
     * particular exercise's own history. A count cannot raise the difficulty
     * of a subtraction, or a hard copy lower the difficulty of decoding. */
    internal fun level(age: Int, item: Exercise, progress: Progress): Int {
        val record = progress.records[item.id]
        if (record?.strength == 0) return 0
        val recent = Curriculum.topic(item.topic, item.language).filter { it.kind == item.kind }
            .mapNotNull { progress.records[it.id] }.sortedByDescending { it.last }.take(3)
        val adjustment = if (recent.isEmpty()) 0 else recent.takeWhile { it.strength > 0 }.size - 1
        val base = if (age >= 5 && item.kind != Kind.NUMBER && !item.kind.extendedMath) 1 else 0
        val strength = record?.strength ?: 0
        // Success on other letters alone shouldn't remove this letter's clues.
        val ceiling = if (item.kind in recognition || item.topic == Topic.LETTERS) strength else 3
        return (base + adjustment + strength).coerceIn(0, ceiling)
    }

    private fun turn(child: Child, progress: Progress, plan: Plan): Turn {
        val item = plan.item
        val difficulty = if (plan.modelAgain) 0 else level(child.age, item, progress)
        val strength = progress.records[item.id]?.strength
        val review = !plan.modelAgain && (strength ?: 0) > 0
        // Usually the tracing success screen already taught the symbol. Give
        // a child who skipped drawing the same introduction before the quiz.
        fun met(kind: Kind) = (progress.records["$kind:${item.value}"]?.independent ?: 0) > 0
        val remind = (item.kind in recognition || item.kind == Kind.NUMBER || item.kind == Kind.HEART) && strength == 0
        val model = remind || !met(item.kind) && !met(Kind.TRACE) && when (item.kind) {
            Kind.SOUND, Kind.NUMBER, Kind.HEART -> true
            Kind.MATCH -> !met(Kind.SOUND)
            Kind.BLEND, Kind.BUILD -> progress.records.keys.none { it.startsWith("${item.kind}:") }
            else -> false
        }
        val outline = item.topic == Topic.LETTERS && item.kind == Kind.TRACE && review && strength == 1
        return Turn(item, child.id.hashCode() + progress.steps * 31, difficulty, review,
            choiceVersion = 3, modeling = model, outline = outline)
    }

    fun begin(child: Child, trail: Trail, focus: Topic? = null, first: Exercise? = null, lang: Language = Language.EN): Progress {
        require(focus == null || focus.trail == trail)
        require(first == null || first.topic == focus && first in Curriculum.trail(trail, lang))
        val previous = child.progress(trail, lang)
        val progress = if (focus == null) previous else previous.openPractice(if (first == null) focus else null)
        val session = progress.active(focus != null)
        if (session != null && session.focus == focus && (first == null || first == session.turn.item)) return progress
        val length = when {
            first != null -> 1
            child.age <= 4 -> 4
            else -> 5
        }
        val start = if (first == null) plan(trail, progress, focus) else Plan(first)
        return progress.withSession(focus != null, Session(length, turn(child, progress, start), focus = focus))
    }

    fun placeLetter(progress: Progress, focused: Boolean, letter: String): Progress {
        val turn = progress.active(focused)?.turn ?: return progress
        if (turn.solved || turn.modeling || !turn.item.spelled || letter !in turn.tiles()) return progress
        val word = turn.item.symbols
        if (letter in word.take(turn.letterCount)) return progress
        if (letter != word[turn.letterCount]) {
            return progress.updateTurn(focused) { it.copy(misses = it.misses + 1) }
        }
        val placed = progress.updateTurn(focused) { it.copy(letterCount = it.letterCount + 1) }
        return if (turn.letterCount == word.lastIndex) finish(placed, focused) else placed
    }

    fun finish(progress: Progress, focused: Boolean, deferred: Boolean = false): Progress {
        val turn = progress.active(focused)?.turn ?: return progress
        if (turn.solved) return progress
        if (!deferred && (!turn.canAnswer || turn.item.kind == Kind.MAKE && turn.picked.size != turn.item.a)) return progress
        val id = turn.item.id
        val old = progress.records[id] ?: Record()
        val support = when {
            deferred -> Support.LATER
            turn.hints > 0 -> Support.HINT
            turn.misses > 0 -> Support.RETRY
            else -> null
        }
        val clean = support == null
        val strength = when {
            !clean -> 0
            // Two sessions can both have a full guide open. Completing the
            // second one still leaves the outline to try before a blank copy.
            turn.item.kind == Kind.TRACE && turn.item.topic == Topic.LETTERS && !turn.outline && old.strength == 1 -> 1
            else -> (old.strength + 1).coerceAtMost(3)
        }
        val step = progress.steps + 1
        val interval = when {
            !clean -> if (old.attempts > 0 || deferred) 3 else 1
            strength == 1 && (turn.item.kind in recognition || turn.item.topic == Topic.LETTERS) -> FIRST_LETTER_GAP
            turn.item.kind == Kind.TRACE -> 30
            else -> listOf(0, 6, 18, 40)[strength]
        }
        val record = Record(old.attempts + 1, old.independent + if (clean) 1 else 0, strength, step + interval, step, support)
        return progress.updateTurn(focused) { it.copy(solved = true) }.copy(
            records = progress.records + (id to record),
            steps = step,
        )
    }

    fun next(child: Child, trail: Trail, focused: Boolean, deferred: Boolean = false, lang: Language = Language.EN): Progress {
        val previous = child.progress(trail, lang)
        val current = previous.active(focused) ?: return previous
        // Record "Try later" and move on in the same saved snapshot. A stop
        // between two writes must never make a skipped turn look successful.
        val progress = when {
            deferred && !current.turn.solved -> finish(previous, focused, deferred = true)
            !deferred && current.turn.solved -> previous
            else -> return previous
        }
        if (current.last) return progress.withSession(focused, null)
        return progress.withSession(
            focused,
            current.copy(
                past = current.past + current.turn.item,
                turn = turn(child, progress, plan(trail, progress, current.focus)),
            ),
        )
    }
}
