package dev.littlegrove

import java.text.BreakIterator
import java.util.Locale

internal actual fun characterPrefix(text: String, limit: Int): String {
    val characters = BreakIterator.getCharacterInstance(Locale.ROOT).apply { setText(text) }
    var end = 0
    for (i in 1..limit) {
        val next = characters.next()
        // Also bound a paste containing an arbitrarily long run of combining marks.
        if (next == BreakIterator.DONE || next > 256) break
        end = next
    }
    return text.take(end)
}
