package dev.littlegrove.learn

/** Use a different word for the demonstration so the next task still
 * requires decoding or spelling. A and T are among the first three sounds. */
internal data class WordExample(
    val prompt: String,
    val first: List<String>,
    val second: List<String>,
) {
    val clips = (first + second).map { if (it.length == 1) "@$it" else wordClip(it) }
}

private val blend = WordExample("join_sounds", listOf("a", "t"), listOf("at"))
private val spell = WordExample("split_sounds", listOf("at"), listOf("a", "t"))

internal val Turn.wordExample: WordExample?
    get() = if (!modeling) null else when (item.kind) {
        Kind.BLEND -> blend
        Kind.BUILD -> spell
        else -> null
    }

internal data class Correction(val instruction: String, val audio: List<String>)

/** Draw attention to the chosen sound, the clue in the text, or a way to
 * check a quantity. A retry leaves the decision and all the tiles in place. */
internal fun Turn.correction(option: String, lang: Language = Language.EN): Correction? {
    if (!canAnswer || option == answer || option !in options()) return null
    val lower = option.lowercase()
    return when (item.kind) {
        Kind.SOUND, Kind.GAP -> {
            val sound = if (option == "Q") listOf("qu_pair", "@q") else listOf("name_$lower", "says", "@$lower")
            if (item.kind == Kind.GAP) Correction(
                lang.text("Check the ${item.position} sound.", "בדקו את הצליל ${lang.soundPosition(item.gap)}.", "Проверь ${lang.soundPosition(item.gap)} звук."),
                sound + "gap_${item.gap}" + "word_${item.word}",
            ) else when (item.value) {
                // Contrast the sound they picked with the sound being sought.
                // Keep the written clue about the picture that is still on screen.
                "X" -> Correction(lang.text("Check the end of fox.", "בדקו את סוף המילה fox.", "Послушай конец слова fox."), sound + listOf("last_sound", "word_fox", "@x"))
                "Q" -> Correction(lang.text("What goes with u in queen?", "מה בא לפני u במילה queen?", "Какая буква перед u в слове queen?"), sound + listOf("qu", "@q", "word_queen"))
                else -> Correction(
                    lang.text("How does ${item.example} start?", "איך מתחילה המילה ${item.example}?", "С чего начинается ${item.example}?"),
                    sound + listOf("listen_for", "@${answer.lowercase()}", "word_${item.example}"),
                )
            }
        }
        Kind.MATCH -> Correction(lang.text("Look for the little ${item.value}.", "חפשו את ${item.value} הקטנה.", "Найди маленькую ${item.value}."), listOf("name_$lower", "match", "name_${item.value.lowercase()}"))
        Kind.BLEND -> Correction(lang.text("Check each sound.", "בדקו כל צליל.", "Проверь каждый звук."), listOf("picture_a", "word_$option", "read_word"))
        Kind.STORY -> Correction(lang.text("Read again.", "קראו שוב.", "Прочитай ещё раз.") + " " + lang.question(item.value), listOf("picture_a", "word_$option", "ask_${item.value}"))
        Kind.NUMBER -> Correction(lang.text("Count the apples.", "ספרו את התפוחים.", "Сосчитай яблоки."), listOf("chose", "n$option", "find_${item.a}"))
        Kind.COUNT, Kind.QUICK -> when {
            item.a == 0 -> Correction(lang.text("Are there any apples?", "יש כאן תפוחים?", "Здесь есть яблоки?"), listOf("any_apples"))
            picked.isNotEmpty() -> Correction(lang.text("Check the last number.", "בדקו את המספר האחרון.", "Посмотри на последнее число."), listOf("last_number"))
            else -> Correction(lang.text("Try counting them.", "נסו לספור אותם.", "Попробуй сосчитать."), listOf("count_hint", "how_many"))
        }
        Kind.AFTER -> Correction(lang.text("Count forward one.", "ספרו צעד אחד קדימה.", "Посчитай на шаг вперёд."), listOf("start_at", "n${item.a}", "one_forward"))
        Kind.BEFORE -> Correction(lang.text("Count back one.", "ספרו צעד אחד אחורה.", "Посчитай на шаг назад."), listOf("start_at", "n${item.a}", "one_back"))
        Kind.MORE -> Correction(lang.text("Look for a bigger number.", "חפשו מספר גדול יותר.", "Ищи число побольше."), listOf("more_help"))
        Kind.FEWER -> Correction(lang.text("Look for a smaller number.", "חפשו מספר קטן יותר.", "Ищи число поменьше."), listOf("fewer_help"))
        Kind.PART -> Correction(lang.text("Only count green dots.", "ספרו רק נקודות ירוקות.", "Считай только зелёные точки."), listOf("added"))
        Kind.ADD, Kind.SUBTRACT, Kind.PROBLEM -> if (item.operation == Kind.ADD) {
            Correction(lang.text("Count the whole group.", "ספרו את כל הקבוצה.", "Сосчитай всю группу."), listOf("count_objects", "total"))
        } else Correction(lang.text("Count what’s left.", "ספרו מה שנשאר.", "Сосчитай, сколько осталось."), listOf("check_left"))
        Kind.TRACE, Kind.COPY, Kind.BUILD, Kind.MAKE -> null
    }
}
