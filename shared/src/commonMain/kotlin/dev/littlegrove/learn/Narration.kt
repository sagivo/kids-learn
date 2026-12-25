package dev.littlegrove.learn

private val readingPrompts = setOf(
    "home", "game_home", "blend", "join_sounds", "split_sounds", "next_tile",
    "initial", "ending", "inside", "hard", "soft", "gap_0", "gap_1", "gap_2", "match", "pair",
    "hear", "this_says", "swap", "swap_find",
)

private fun readingFile(key: String) = buildString {
    for (c in key) if (c.code > 127) append(c.code) else append(c)
}

// The original banks hold Maple's lines and the four pre-profile prompts.
// Introductions are always spoken by the named buddy, even during a profile switch.
private val sharedCues = setOf("buddy", "who", "pip", "maple")

internal fun Language.recordings(key: String, buddy: Buddy = Buddy.Maple): List<String> {
    if (this == Language.EN && key.startsWith('@')) return listOf("phoneme/${key.drop(1)}.wav")
    val root = if (buddy == Buddy.Pip && key !in sharedCues) "pip/" else ""
    if (this == Language.EN) return listOf("${root}voice/$key.ogg")

    val action = key.substringBefore('_')
    val letter = key.substringAfter('_').singleOrNull()
    if ((action == "trace" || action == "write") && letter?.isLetter() == true) {
        return listOf("${root}voice-$tag/${action}_letter.ogg") + recordings("name_$letter", buddy)
    }
    if (key in readingPrompts ||
        action in listOf("name", "word", "ask", "part") || action == "story" && key != "story_left"
    ) return listOf("${root}reading-$tag/${readingFile(key)}.ogg")
    return listOf("${root}voice-$tag/$key.ogg")
}
