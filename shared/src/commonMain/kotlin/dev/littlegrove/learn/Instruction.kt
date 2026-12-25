package dev.littlegrove.learn

/** Model a different word so the next task still requires reading or spelling. */
internal data class WordExample(
    val prompt: String,
    val first: List<String>,
    val second: List<String>,
) {
    // Stretch the word after its sounds, then say it at a natural speed.
    val finish = if (first.size > 1 && second.single() == "am") listOf("word_am") else emptyList()
    val clips = (first + second).map {
        when {
            it.length > 1 -> if (finish.isEmpty()) wordClip(it) else "slow_$it"
            it.single() in 'a'..'z' -> "@$it"
            else -> "name_$it"
        }
    }
}

internal val Turn.wordExample: WordExample?
    get() {
        if (!modeling || item.kind !in listOf(Kind.BLEND, Kind.BUILD)) return null
        // English opens with two sounds that can be held: "aaammm".
        val word = item.language.text("am", "אב", "от")
        val parts = word.map { "$it" }
        val whole = listOf(item.language.text("am", "אָב", "от"))
        return if (item.kind == Kind.BLEND) WordExample("join_sounds", parts, whole)
        else WordExample("split_sounds", whole, parts)
    }

internal val Exercise.examplePosition get() = when (value) {
    "Ы", "Ъ" -> 1
    "Ь", "ך", "ם", "ן", "ף", "ץ" -> 2
    else -> 0
}

internal val Exercise.exampleQuestion get() = when (value) {
    "Ъ" -> "hard"
    "Ь" -> "soft"
    else -> listOf("initial", "inside", "ending")[examplePosition]
}

internal val Exercise.exampleInstruction get() = when (value) {
    "Ъ" -> "Найди твёрдый знак."
    "Ь" -> "Найди мягкий знак."
    else -> language.findLetter(examplePosition)
}

/** Name a letter or a pair, then give its sound. */
internal fun String.soundIntroduction(): List<String> {
    val part = lowercase()
    return when {
        this == "Q" -> listOf("qu_pair")
        this in digraphs -> listOf("${part}_pair")
        else -> listOf("name_$part", "says")
    } + soundClip(part)
}

internal data class Correction(val instruction: String, val audio: List<String>)

/** Draw attention to the chosen sound, the clue in the text, or a way to
 * check a quantity. A retry leaves the decision and all the tiles in place. */
internal fun Turn.correction(option: String, lang: Language = item.language): Correction? {
    if (!canAnswer || option == answer || option !in options()) return null
    val lower = option.lowercase()
    if (item.language != Language.EN) when (item.kind) {
        Kind.SOUND -> return Correction(item.exampleInstruction, listOf("name_$lower", item.exampleQuestion, wordClip(item.example)))
        Kind.MATCH -> return Correction(
            if (lang == Language.HE) "חפשו את הצורה הסופית של ${item.pairStart}." else "Найди маленькую ${item.value.lowercase()}.",
            listOf("name_$lower", "match", "name_${item.pairStart.lowercase()}"),
        )
        Kind.GAP, Kind.SWAP -> return Correction(lang.findLetter(item.gapPosition),
            listOf("name_$lower", "gap_${item.gapPosition}", wordClip(item.word)))
        Kind.HEAR -> return Correction(lang.text("", "הקשיבו שוב להתחלה.", "Послушай начало ещё раз."),
            listOf(wordClip(option), "hear") + item.listenClips)
        else -> Unit
    }
    return when (item.kind) {
        Kind.HEAR -> Correction("Listen to every sound.", listOf("word_$option", "listen") + item.listenClips + item.smoothClips)
        Kind.SOUND, Kind.GAP, Kind.SWAP -> {
            val sound = option.soundIntroduction()
            if (item.kind != Kind.SOUND) Correction(
                lang.text("Check the ${item.position} sound.", "בדקו את הצליל ${lang.soundPosition(item.gapPosition)}.", "Проверь ${lang.soundPosition(item.gapPosition)} звук."),
                sound + "gap_${item.gapPosition}" + "word_${item.word}",
            ) else when (item.value) {
                // Contrast the sound they picked with the sound being sought.
                // Keep the written clue about the picture that is still on screen.
                "X" -> Correction(lang.text("Check the end of fox.", "בדקו את סוף המילה fox.", "Послушай конец слова fox."), sound + listOf("last_sound", "word_fox", "@x"))
                "Q" -> Correction(lang.text("What goes with u in queen?", "מה בא לפני u במילה queen?", "Какая буква перед u в слове queen?"), sound + listOf("qu", "@q", "word_queen"))
                "CK" -> Correction("How does duck end?", sound + listOf("listen_for", soundClip("ck"), "end_sound", "word_duck"))
                else -> Correction(
                    lang.text("How does ${item.example} start?", "איך מתחילה המילה ${item.example}?", "С чего начинается ${item.example}?"),
                    sound + listOf("listen_for", "@${answer.lowercase()}", "word_${item.example}"),
                )
            }
        }
        Kind.MATCH -> Correction(lang.text("Look for the little ${item.value}.", "חפשו את ${item.value} הקטנה.", "Найди маленькую ${item.value}."), listOf("name_$lower", "match", "name_${item.value.lowercase()}"))
        Kind.BLEND -> Correction(lang.text("Check each sound.", "קראו שוב את המילה.", "Прочитай слово ещё раз."), listOf("picture_a", "word_$option", "read_word"))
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
        Kind.TENS -> Correction(lang.text("Start at ten. Count on.", "התחילו מעשר וספרו הלאה.", "Считай дальше от десяти."), listOf("start_at", "n10", "total"))
        Kind.BRIDGE_ADD -> Correction(lang.text("Fill the first ten, then count on.", "השלימו לעשר ואז המשיכו לספור.", "Собери десяток и считай дальше."), item.mathPrompt(hint = true))
        Kind.BRIDGE_SUBTRACT -> Correction(lang.text("Count only dots without a cross.", "ספרו רק נקודות בלי איקס.", "Считай только незачёркнутые точки."), listOf("check_left"))
        Kind.GROUPS -> Correction(lang.text("Add ${item.b} for each group.", "הוסיפו ${item.b} לכל קבוצה.", "Прибавляй по ${item.b} за каждую группу."), listOf("count_objects", "total"))
        Kind.SHARE -> Correction(lang.text("Count just one group.", "ספרו קבוצה אחת בלבד.", "Сосчитай точки в одной группе."), listOf("count_objects"))
        Kind.TRACE, Kind.COPY, Kind.BUILD, Kind.HEART, Kind.MAKE -> null
    }
}
