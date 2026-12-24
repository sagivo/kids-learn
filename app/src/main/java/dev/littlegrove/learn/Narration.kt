package dev.littlegrove.learn

/** Only the English material being taught is shared. Every guide cue has a local recording. */
internal fun Language.recordings(key: String): List<String> {
    if (key.startsWith('@')) return listOf("phoneme/${key.drop(1)}.wav")
    if (this == Language.EN || key.startsWith("word_") || key.startsWith("name_") ||
        (key.startsWith("story_") && key.removePrefix("story_") in stories)
    ) return listOf("voice/$key.ogg")

    // Use a native instruction followed by the same English letter name heard in the lesson.
    val action = key.substringBefore('_')
    val letter = key.substringAfter('_').singleOrNull()
    if ((action == "trace" || action == "write") && letter != null && letter in 'a'..'z') {
        return listOf("voice-$tag/${action}_letter.ogg", "voice/name_$letter.ogg")
    }
    return listOf("voice-$tag/$key.ogg")
}
