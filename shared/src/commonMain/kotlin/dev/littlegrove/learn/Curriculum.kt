package dev.littlegrove.learn

import kotlinx.serialization.Serializable

enum class Trail(val title: String) { READING("Reading"), MATH("Math") }

enum class Topic(val trail: Trail, val title: String) {
    LISTENING(Trail.READING, "Listening for words"),
    LETTERS(Trail.READING, "Writing letters"),
    CASES(Trail.READING, "Big & little letters"),
    SOUNDS(Trail.READING, "Letters & sounds"),
    WORDS(Trail.READING, "Blending words"),
    SEGMENTING(Trail.READING, "Sounds in words"),
    SPELLING(Trail.READING, "Building words"),
    CHANGING(Trail.READING, "Changing a letter"),
    TRICKY(Trail.READING, "Tricky words"),
    STORIES(Trail.READING, "Little stories"),
    NUMERALS(Trail.MATH, "Writing numbers"),
    COUNTING(Trail.MATH, "Counting & sets"),
    ORDER(Trail.MATH, "Before & after"),
    COMPARING(Trail.MATH, "More & fewer"),
    ADDITION(Trail.MATH, "Adding"),
    SUBTRACTION(Trail.MATH, "Taking away"),
    PARTS(Trail.MATH, "Parts of a number"),
    PROBLEMS(Trail.MATH, "Math stories"),
    TENS(Trail.MATH, "Ten and more"),
    BRIDGING(Trail.MATH, "Across ten"),
    GROUPS(Trail.MATH, "Equal groups"),
    SHARING(Trail.MATH, "Sharing equally"),
}

enum class Kind {
    TRACE, COPY, MATCH, SOUND, HEAR, BLEND, GAP, BUILD, SWAP, HEART, STORY,
    NUMBER, COUNT, QUICK, MAKE, BEFORE, AFTER, MORE, FEWER, ADD, SUBTRACT, PART, PROBLEM,
    TENS, BRIDGE_ADD, BRIDGE_SUBTRACT, GROUPS, SHARE,
}

data class Story(
    val first: String,
    val second: String,
    val question: String,
    val answer: String,
    val other: String,
) {
    val words get() = "$first $second".split(" ")
}

fun wordClip(word: String) = "word_${word.filter { it.isLetter() || it == '-' }.lowercase()}"

// Stable keys also identify the corresponding spoken questions and passages.
val stories = linkedMapOf(
    "tap" to Story("A cat can nap.", "An ant can tap.", "Who can tap?", "ant", "cat"),
    "nap" to Story("A cat can sit.", "A bat can nap.", "Who can nap?", "bat", "cat"),
    "lap" to Story("Sam sat.", "A cat sat on Sam.", "Who sat on Sam?", "cat", "bat"),
    "pat" to Story("Sam can pat a cat.", "Pam can pat a pig.", "Who can Pam pat?", "pig", "cat"),
    "log" to Story("The cat is on the bed.", "The dog is on the log.", "Where is the dog?", "log", "bed"),
    "hop" to Story("The pig said, “I can dig.”", "The hen said, “I can hop.”", "Who can hop?", "hen", "pig"),
    "pot" to Story("A pig sat on a log.", "A cat sat in a pot.", "Who sat in a pot?", "cat", "pig"),
    "hid" to Story("A hen hid in a hat.", "A dog hid in a bag.", "Where did the hen hide?", "hat", "bag"),
    "bed" to Story("A dog hid in a bag.", "A cat hid in bed.", "Where did the cat hide?", "bed", "bag"),
    "ran" to Story("A rat ran.", "A pet dog sat.", "Which animal ran?", "rat", "dog"),
    "bus" to Story("A bug got on a bus.", "A bug sat on a man.", "What did the bug get on?", "bus", "van"),
    "sun" to Story("A dog dug in mud.", "A cat sat in hot sun.", "Who dug in mud?", "dog", "cat"),
    "pit" to Story("A dog dug a pit.", "A rat hid in it.", "Who hid in the pit?", "rat", "dog"),
    "red" to Story("A red hen can hop.", "A red fox can run.", "Who can run?", "fox", "hen"),
    "den" to Story("A fox ran to a den.", "A cub hid in a box.", "Where did the cub hide?", "box", "bed"),
    "wet" to Story("A cap got wet.", "A hat did not.", "What got wet?", "cap", "hat"),
    "van" to Story("A van hit a bump.", "A pen fell in a cup.", "What fell in a cup?", "pen", "bag"),
    "jet" to Story("A jet went up.", "A bus went past.", "What went up?", "jet", "bus"),
    "fix" to Story("A van hit a log.", "Sam can fix it.", "What did the van hit?", "log", "box"),
    "hot" to Story("The sun was hot.", "The dog got wet.", "What was hot?", "sun", "dog"),
    "get" to Story("You can get the cup.", "He can get the hat.", "What can you get?", "cup", "hat"),
    "net" to Story("The fish is in the net.", "The duck is on the ship.", "Who is on the ship?", "duck", "fish"),
    "lock" to Story("The sock is in the box.", "The lock is on the box.", "What is on the box?", "lock", "sock"),
    "bath" to Story("The chick got in the bath.", "Then it ran to the duck.", "Who ran to the duck?", "chick", "duck"),
    "jump" to Story("The frog can jump.", "The crab can dig.", "Who can jump?", "frog", "crab"),
    "gift" to Story("The gift was in the box.", "It was a drum.", "What was the gift?", "drum", "box"),
)

val examples = ('A'..'Z').zip(
    listOf(
        "apple", "ball", "cat", "dog", "egg", "fish", "goat", "hat", "insect",
        "juice", "kite", "leaf", "moon", "nest", "octopus", "pig", "queen",
        "rabbit", "sun", "turtle", "umbrella", "violin", "web", "fox", "yo-yo", "zebra",
    ),
).toMap()

// Two letters, one sound. Each takes one tile, as a single letter does.
val digraphs = linkedMapOf("SH" to "sheep", "CK" to "duck", "CH" to "cheese", "TH" to "thumb")
private val grapheme = Regex("sh|ch|th|ck|[a-z]")
internal fun String.graphemes() = grapheme.findAll(lowercase()).map { it.value }.toList()

// Common words whose letters don't all make the sounds a beginner knows.
// The range marks the part to learn by heart; the rest can be sounded out.
val trickyWords = linkedMapOf(
    "is" to 1..1, "to" to 1..1, "the" to 2..2, "he" to 1..1, "said" to 1..2, "was" to 1..2, "you" to 1..2,
)

// Hear a whole word before reading one. Begin with sounds that can be held.
val listeningWords = listOf("sun", "map", "leg", "fish", "hat", "bus", "dog", "cup", "bed", "pig")

// Each foil has a different meaning. Almost every word has one that begins with
// the same sound, so the first letter alone can't settle the choice.
val pictures = mapOf(
    "cat" to listOf("bat", "cap", "dog"),
    "bat" to listOf("cat", "hat", "bag"),
    "cab" to listOf("cap", "bus", "cat"),
    "cap" to listOf("cat", "map", "cab"),
    "map" to listOf("cap", "bag", "pen", "milk"),
    "ant" to listOf("bat", "pig", "cat"),
    "pin" to listOf("pen", "pig", "map"),
    "pig" to listOf("pin", "dog", "pot"),
    "dog" to listOf("log", "cat", "pig", "duck"),
    "pot" to listOf("log", "pen", "pig"),
    "bag" to listOf("bat", "bug", "cap"),
    "log" to listOf("dog", "leg", "pot"),
    "leg" to listOf("log", "bed", "pen"),
    "pen" to listOf("pin", "hen", "bed"),
    "hen" to listOf("pen", "dog", "hat"),
    "hat" to listOf("bat", "cat", "hen"),
    "bed" to listOf("bag", "pen", "leg"),
    "rat" to listOf("cat", "hat", "bat", "rock"),
    "sun" to listOf("nut", "cup", "bug", "sock"),
    "cup" to listOf("cap", "nut", "bus"),
    "bus" to listOf("bug", "cab", "van"),
    "bug" to listOf("bag", "bus", "pig"),
    "nut" to listOf("sun", "cup", "bat", "nest"),
    "fox" to listOf("box", "dog", "bat", "fish"),
    "box" to listOf("fox", "bag", "bus"),
    "web" to listOf("bed", "leg", "bug"),
    "van" to listOf("bus", "cab", "jet", "violin"),
    "jet" to listOf("van", "hen", "pen", "juice"),
    "ship" to listOf("sheep", "fish", "chick"),
    "fish" to listOf("ship", "fox", "dog"),
    "duck" to listOf("dog", "sock", "chick"),
    "sock" to listOf("rock", "sun", "lock"),
    "rock" to listOf("lock", "rat", "sock"),
    "lock" to listOf("log", "rock", "leg"),
    "chick" to listOf("duck", "ship", "cheese"),
    "bath" to listOf("bat", "bag", "hat"),
    "frog" to listOf("log", "flag", "dog"),
    "crab" to listOf("cab", "cap", "frog"),
    "flag" to listOf("frog", "bag", "leg"),
    "drum" to listOf("duck", "plug", "dog"),
    "sled" to listOf("bed", "sun", "leg"),
    "plug" to listOf("bug", "pig", "drum"),
    "nest" to listOf("nut", "bed", "hen"),
    "hand" to listOf("hat", "hen", "nut"),
    "milk" to listOf("map", "moon", "sock"),
    "gift" to listOf("goat", "fish", "pig"),
)

@Serializable
data class Exercise(val kind: Kind, val value: String, val language: Language = Language.EN) {
    val id get() = "$kind:$value"
    val topic get() = when (kind) {
        Kind.TRACE, Kind.COPY -> if (value.first().isLetter()) Topic.LETTERS else Topic.NUMERALS
        Kind.MATCH -> Topic.CASES
        Kind.SOUND -> Topic.SOUNDS
        Kind.HEAR -> Topic.LISTENING
        Kind.BLEND -> Topic.WORDS
        Kind.GAP -> Topic.SEGMENTING
        Kind.BUILD -> Topic.SPELLING
        Kind.SWAP -> Topic.CHANGING
        Kind.HEART -> Topic.TRICKY
        Kind.STORY -> Topic.STORIES
        Kind.NUMBER -> Topic.NUMERALS
        Kind.COUNT, Kind.MAKE, Kind.QUICK -> Topic.COUNTING
        Kind.BEFORE, Kind.AFTER -> Topic.ORDER
        Kind.MORE, Kind.FEWER -> Topic.COMPARING
        Kind.ADD -> Topic.ADDITION
        Kind.SUBTRACT -> Topic.SUBTRACTION
        Kind.PART -> Topic.PARTS
        Kind.PROBLEM -> Topic.PROBLEMS
        Kind.TENS -> Topic.TENS
        Kind.BRIDGE_ADD, Kind.BRIDGE_SUBTRACT -> Topic.BRIDGING
        Kind.GROUPS -> Topic.GROUPS
        Kind.SHARE -> Topic.SHARING
    }
    val problem get() = numberStories.getValue(value)
    val operation get() = if (kind == Kind.PROBLEM) problem.operation else kind
    val a get() = if (kind == Kind.PROBLEM) problem.start else value.substringBefore(':').toInt()
    val b get() = if (kind == Kind.PROBLEM) problem.change else value.substringAfter(':').toInt()
    val total get() = a + b
    val steps get() = when {
        kind == Kind.AFTER && a >= 2 -> listOf(a - 1, a, result)
        kind == Kind.BEFORE && a >= 3 -> listOf(a - 2, result, a)
        else -> listOf(a, result).sorted()
    }
    val result get() = when (kind) {
        Kind.AFTER -> a + 1
        Kind.BEFORE -> a - 1
        Kind.ADD, Kind.TENS, Kind.BRIDGE_ADD -> a + b
        Kind.SUBTRACT, Kind.BRIDGE_SUBTRACT -> a - b
        Kind.GROUPS -> a * b
        Kind.SHARE -> a / b
        Kind.PART -> b
        Kind.PROBLEM -> if (operation == Kind.ADD) a + b else a - b
        Kind.MORE -> maxOf(a, b)
        Kind.FEWER -> minOf(a, b)
        else -> a
    }
    val story get() = (language.primer?.stories ?: stories).getValue(value)
    val example get() = digraphs[value] ?: (language.primer?.examples ?: examples).getValue(value.single())
    val pairStart get() = finals[value.first()]?.toString() ?: value
    val forms get() = when {
        value in digraphs -> value.lowercase()
        value == "Q" -> "Qu  qu"
        language == Language.HE && pairStart == value -> value
        else -> "$pairStart  ${value.lowercase()}"
    }
    // SWAP keeps the word to make first, then the word to start from.
    val word get() = value.substringBefore(':')
    val from get() = value.substringAfter(':')
    val printedWord get() = language.printWord(word)
    private fun split(word: String) = language.primer?.words?.getValue(word)?.letters
        ?: if (kind == Kind.HEART) word.map { "$it" } else word.graphemes()
    val letters get() = split(word)
    val fromLetters get() = split(from)
    // Compare and place letters without their vowel points.
    val spelled get() = kind == Kind.BUILD || kind == Kind.HEART
    val symbols get() = letters.map { it.filter(Char::isLetter) }
    // English isolates phonemes. The other primers read an opening syllable
    // or consonant-vowel pair, then extend it to the whole word.
    val blendParts get() = when (language) {
        Language.EN -> letters
        Language.HE -> listOf(letters.first(), letters.drop(1).joinToString(""))
        Language.RU -> listOf(word.take(2), word.drop(2))
    }
    val blendClips get() = if (language == Language.EN) letters.map(::soundClip)
        else listOf("part_$word", wordClip(word))
    // Say the sounds without a break between them: "mmmaaap" is easier to
    // recognize than three separate sounds. Other primers extend a syllable.
    val smoothClips get() = if (language == Language.EN) listOf("slow_$word") else emptyList()
    // What the child hears in a listening task: English sounds one at a time,
    // or the opening of a Hebrew or Russian word.
    val listenClips get() = if (language == Language.EN) blendClips else blendClips.take(1)
    val listenParts get() = if (language == Language.EN) letters else listOf(blendParts.first())
    fun letterClip(part: String) = if (language == Language.EN && kind != Kind.HEART) soundClip(part) else "name_$part"
    val gap get() = if (kind == Kind.SWAP) symbols.indices.first { symbols[it] != fromLetters[it].filter(Char::isLetter) }
        else value.substringAfter(':').toInt()
    val gapPosition get() = if (gap == letters.lastIndex) 2 else minOf(gap, 1)
    val position get() = listOf("first", "middle", "last")[gapPosition]
    val label get() = language.label(this)
}

fun Language.printWord(word: String) = primer?.words?.getValue(word)?.print ?: word

// ck and k sound the same; every other digraph has a recording of its own.
internal fun soundClip(part: String) = "@${if (part == "ck") "k" else part}"

object Curriculum {
    val reading = buildList {
        fun letter(c: Char, copy: Char? = null) {
            add(Exercise(Kind.TRACE, "$c"))
            if (copy != null) add(Exercise(Kind.COPY, "$copy"))
            add(Exercise(Kind.SOUND, "$c"))
            add(Exercise(Kind.MATCH, "$c"))
        }
        fun letters(set: String) = set.forEach { c ->
            letter(c)
            add(Exercise(Kind.COPY, "$c"))
        }
        fun blend(word: String) = add(Exercise(Kind.BLEND, word))
        fun spell(word: String) = add(Exercise(Kind.BUILD, word))
        fun gap(word: String, at: Int) = add(Exercise(Kind.GAP, "$word:$at"))
        fun words(vararg entries: Pair<String, Int?>) {
            // Mix decoding a new word with hearing a sound in the previous one.
            for ((i, entry) in entries.withIndex()) {
                blend(entry.first)
                if (i > 0) {
                    val (previous, at) = entries[i - 1]
                    if (at != null) gap(previous, at)
                    spell(previous)
                }
            }
            val (last, at) = entries.last()
            if (at != null) gap(last, at)
            spell(last)
        }
        fun read(story: String) = add(Exercise(Kind.STORY, story))

        fun hear(word: String) = add(Exercise(Kind.HEAR, word))
        fun swap(from: String, to: String) = add(Exercise(Kind.SWAP, "$to:$from"))
        fun tricky(word: String) = add(Exercise(Kind.HEART, word))

        // Model A/a and its sound before asking for an independent copy. The
        // first three letters make a word whose first sounds can be held:
        // "mmmaaap" is easier to join than the short, sharp start of "cat".
        add(Exercise(Kind.TRACE, "A"))
        add(Exercise(Kind.SOUND, "A"))
        hear("sun")
        add(Exercise(Kind.MATCH, "A"))
        letter('M', copy = 'A')
        hear("map")
        letter('P', copy = 'M')
        blend("map")
        add(Exercise(Kind.COPY, "P"))
        hear("leg")
        letters("T")
        gap("map", 0)
        spell("map")
        letters("C")
        words("cap" to 2, "cat" to 1)
        swap("map", "cap")
        swap("cap", "cat")
        hear("fish")
        letters("SN")
        blend("ant")
        read("tap")
        spell("ant")
        gap("cat", 0)
        letters("I")
        hear("hat")
        words("pin" to 1)
        tricky("is")
        letters("O")
        words("pot" to 0)
        tricky("to")
        letters("B")
        words("bat" to 0, "cab" to 2)
        swap("cat", "bat")
        swap("cat", "cab")
        read("nap")
        read("lap")
        hear("bus")
        letters("HG")
        words("hat" to 2, "pig" to 2, "bag" to 2)
        swap("bat", "hat")
        swap("pin", "pig")
        swap("bat", "bag")
        read("pat")
        hear("dog")
        letters("DE")
        words("dog" to 1, "bed" to 2, "pen" to 0, "hen" to 1)
        swap("pin", "pen")
        swap("pen", "hen")
        tricky("the")
        gap("map", 1)
        read("hid")
        read("bed")
        tricky("he")
        letters("L")
        words("log" to 0, "leg" to 1)
        swap("dog", "log")
        swap("log", "leg")
        read("log")
        gap("pin", 2)
        read("pot")
        tricky("said")
        read("hop")
        hear("cup")
        letters("RU")
        words("rat" to 0, "sun" to 1, "cup" to 2, "bus" to 2, "bug" to 0, "nut" to 1)
        swap("hat", "rat")
        swap("cap", "cup")
        swap("bag", "bug")
        swap("bug", "bus")
        gap("rat", 1)
        read("ran")
        read("bus")
        read("sun")
        read("pit")
        hear("bed")
        letters("FKX")
        // X represents two sounds. Keep fox and box out of sound boxes.
        words("fox" to null, "box" to null)
        swap("fox", "box")
        read("red")
        read("den")
        hear("pig")
        letters("WVJYZQ")
        words("web" to 1, "van" to 0, "jet" to 2)
        gap("cup", 1)
        tricky("was")
        read("wet")
        read("van")
        read("jet")
        read("fix")
        read("hot")
        tricky("you")
        read("get")
        // After single letters, two letters can share one sound.
        add(Exercise(Kind.SOUND, "SH"))
        words("ship" to 0, "fish" to 2)
        add(Exercise(Kind.SOUND, "CK"))
        words("duck" to 2, "sock" to 0, "rock" to 1, "lock" to 2)
        swap("sock", "rock")
        swap("rock", "lock")
        read("net")
        read("lock")
        add(Exercise(Kind.SOUND, "CH"))
        words("chick" to 0)
        add(Exercise(Kind.SOUND, "TH"))
        words("bath" to 2)
        swap("bat", "bath")
        read("bath")
        // Two consonants side by side each keep their own sound.
        words("frog" to 0, "crab" to 3, "flag" to 0, "drum" to 3, "sled" to 3, "plug" to 0)
        read("jump")
        words("nest" to 3, "hand" to 0, "milk" to 0, "gift" to 3)
        read("gift")
    }

    val math = buildList {
        fun card(kind: Kind, a: Int, b: Int? = null) {
            add(Exercise(kind, if (b == null) "$a" else "$a:$b"))
        }
        fun problem(key: String) = add(Exercise(Kind.PROBLEM, key))
        fun part(start: Int, whole: Int) = card(Kind.PART, start, whole - start)
        // Meet two different quantities in the first short session. Return to
        // each symbol after a delay, interleaving formation, recognition and use.
        card(Kind.TRACE, 1)
        card(Kind.NUMBER, 1)
        card(Kind.TRACE, 2)
        card(Kind.COUNT, 2)
        card(Kind.COPY, 1)
        card(Kind.NUMBER, 2)
        card(Kind.COUNT, 1)
        card(Kind.AFTER, 1)
        card(Kind.COPY, 2)
        card(Kind.MORE, 1, 2)
        card(Kind.QUICK, 1)
        card(Kind.MAKE, 1)
        card(Kind.ADD, 1, 1)
        card(Kind.BEFORE, 2)
        for (n in 3..4) {
            card(Kind.TRACE, n)
            card(Kind.QUICK, n - 1)
            card(Kind.NUMBER, n)
            card(Kind.MAKE, n - 1)
            card(Kind.COUNT, n)
            card(Kind.AFTER, n - 1)
            card(Kind.SUBTRACT, n - 1, 1)
            card(if (n == 3) Kind.FEWER else Kind.MORE, n, 2)
            problem(if (n == 3) "play" else "pond")
            card(Kind.COPY, n)
            card(Kind.BEFORE, n)
            card(Kind.ADD, n - 1, 1)
            part(1, n - 1)
        }
        card(Kind.TRACE, 0)
        card(Kind.SUBTRACT, 3, 2)
        card(Kind.NUMBER, 0)
        problem("snack")
        card(Kind.COUNT, 0)
        card(Kind.BEFORE, 1)
        card(Kind.FEWER, 0, 3)
        card(Kind.COPY, 0)
        card(Kind.AFTER, 0)
        card(Kind.ADD, 2, 2)
        part(2, 3)
        problem("wind")
        card(Kind.TRACE, 5)
        card(Kind.QUICK, 4)
        card(Kind.NUMBER, 5)
        card(Kind.MAKE, 0)
        card(Kind.COUNT, 5)
        card(Kind.AFTER, 4)
        card(Kind.MAKE, 4)
        card(Kind.COPY, 5)
        card(Kind.BEFORE, 5)
        part(2, 4)
        problem("cats")
        card(Kind.ADD, 3, 2)
        card(Kind.MAKE, 5)
        card(Kind.SUBTRACT, 4, 1)
        part(2, 5)
        card(Kind.ADD, 4, 1)
        problem("sky")
        card(Kind.SUBTRACT, 5, 5)
        part(3, 5)
        problem("tea")
        for (n in 6..10) {
            card(Kind.TRACE, n)
            card(Kind.SUBTRACT, n - 1, 1)
            card(Kind.NUMBER, n)
            card(Kind.COUNT, n)
            card(Kind.AFTER, n - 1)
            card(if (n % 2 == 0) Kind.MORE else Kind.FEWER, n - 2, n)
            card(Kind.COPY, n)
            card(Kind.ADD, n - 3, 3)
            card(Kind.MAKE, n)
            card(Kind.BEFORE, n)
            part(listOf(4, 3, 5, 4, 3)[n - 6], n)
            card(Kind.SUBTRACT, n, 2)
            when (n) {
                6 -> problem("nest")
                7 -> problem("park")
                8 -> problem("garden")
                9 -> part(1, 5)
                10 -> part(4, 5)
            }
            card(Kind.ADD, n - 1, 1)
        }
        card(Kind.ADD, 0, 4)
        card(Kind.SUBTRACT, 10, 1)
        card(Kind.SUBTRACT, 6, 4)
        card(Kind.ADD, 5, 5)
        card(Kind.SUBTRACT, 10, 6)
        problem("party")
        part(5, 10)
        problem("picnic")
        // Complete every positive pair that makes five or ten.
        for (start in listOf(9, 2, 6, 1, 8, 4, 7)) part(start, 10)

        // Read a full ten and a second frame, then use ten as a stepping stone.
        for (ones in 1..10) card(Kind.TENS, 10, ones)
        val bridges = listOf(9 to 2, 8 to 3, 9 to 4, 7 to 5, 8 to 6, 6 to 5,
            9 to 7, 7 to 8, 8 to 9, 6 to 7, 9 to 9, 7 to 7)
        for (pair in bridges.chunked(2)) {
            for ((a, b) in pair) card(Kind.BRIDGE_ADD, a, b)
            for ((a, b) in pair) card(Kind.BRIDGE_SUBTRACT, a + b, b)
        }
        for (groups in 2..4) for (each in 2..5) card(Kind.GROUPS, groups, each)
        for (groups in 2..4) for (each in 2..5) card(Kind.SHARE, groups * each, groups)
    }

    fun trail(trail: Trail, lang: Language = Language.EN) =
        if (trail == Trail.READING) lang.primer?.lessons ?: reading else math
    fun topic(topic: Topic, lang: Language = Language.EN) = trail(topic.trail, lang).filter { it.topic == topic }
}
