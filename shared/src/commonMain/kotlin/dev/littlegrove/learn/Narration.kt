package dev.littlegrove.learn

private val readingPrompts = setOf(
    "home", "game_home", "blend", "join_sounds", "split_sounds", "next_tile",
    "initial", "ending", "inside", "hard", "soft", "gap_0", "gap_1", "gap_2", "match", "pair",
    "hear", "this_says", "swap", "swap_find",
)

private fun readingFile(key: String) = buildString {
    for (c in key) if (c.code > 127) append(c.code) else append(c)
}

internal fun Language.recordings(key: String): List<String> {
    if (this == Language.EN) return listOf(
        if (key.startsWith('@')) "phoneme/${key.drop(1)}.wav" else "voice/$key.ogg",
    )

    val action = key.substringBefore('_')
    val letter = key.substringAfter('_').singleOrNull()
    if ((action == "trace" || action == "write") && letter?.isLetter() == true) {
        return listOf("voice-$tag/${action}_letter.ogg") + recordings("name_$letter")
    }
    if (key in readingPrompts ||
        action in listOf("name", "word", "ask", "part") || action == "story" && key != "story_left"
    ) return listOf("reading-$tag/${readingFile(key)}.ogg")
    return listOf("voice-$tag/$key.ogg")
}
