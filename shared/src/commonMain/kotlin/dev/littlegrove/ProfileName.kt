package dev.littlegrove

private const val NAME_LIMIT = 16

/** Keep nicknames on one line and valid in storage and accessibility text. */
internal fun nicknameInput(input: String): String {
    val text = buildString {
        var offset = 0
        while (offset < input.length) {
            val c = input[offset++]
            if (c.isHighSurrogate() && input.getOrNull(offset)?.isLowSurrogate() == true) {
                append(c).append(input[offset++])
            } else if (!c.isSurrogate() && !c.isISOControl() && c.code !in 0x2028..0x2029 && c.code < 0xFFFE) {
                append(c)
            }
        }
    }
    return if (text.length <= NAME_LIMIT) text else characterPrefix(text, NAME_LIMIT)
}

// Use each OS's grapheme boundaries; also cap pathological runs of combining marks.
internal expect fun characterPrefix(text: String, limit: Int): String
