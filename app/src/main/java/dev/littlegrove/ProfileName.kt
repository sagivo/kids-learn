package dev.littlegrove

import java.text.BreakIterator
import java.util.Locale

private const val NAME_LIMIT = 16

/** Keep nicknames on one line and valid in both Android preferences and accessibility text. */
internal fun nicknameInput(input: String): String {
    val text = buildString {
        var offset = 0
        while (offset < input.length) {
            val point = input.codePointAt(offset)
            offset += Character.charCount(point)
            if (Character.isISOControl(point) || point in 0x2028..0x2029 ||
                point in 0xD800..0xDFFF || point in 0xFFFE..0xFFFF) continue
            appendCodePoint(point)
        }
    }
    if (text.length <= NAME_LIMIT) return text

    // A character can span multiple UTF-16 units, e.g. a smiley or an accented letter.
    val characters = BreakIterator.getCharacterInstance(Locale.ROOT).apply { setText(text) }
    var end = 0
    for (i in 1..NAME_LIMIT) {
        val next = characters.next()
        // Also bound a paste containing an arbitrarily long run of combining marks.
        if (next == BreakIterator.DONE || next > 256) break
        end = next
    }
    return text.take(end)
}
