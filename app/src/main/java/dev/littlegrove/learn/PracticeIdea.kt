package dev.littlegrove.learn

/** One specific thing to try away from the screen. A family can also open
 * that exact activity without replacing a lesson or a skill practice. */
data class PracticeIdea(val item: Exercise, val context: String, val suggestion: String, val resume: Boolean)

fun practiceIdea(trail: Trail, progress: Progress, lang: Language = Language.EN): PracticeIdea {
    val single = progress.practiceFor(null)?.turn
    val latest = Curriculum.trail(trail, progress.language).filter { progress.records[it.id]?.strength == 0 }
        .maxByOrNull { progress.records.getValue(it.id).last }
    val item = single?.item ?: latest ?: progress.session?.turn?.takeUnless { it.solved }?.item
        ?: Coach.recommend(trail, progress)
    val context = when {
        single != null -> lang.text("One activity in progress", "פעילות אחת בתהליך", "Задание начато")
        latest == null -> lang.text("Try together", "נסו יחד", "Попробуйте вместе")
        else -> when (progress.records.getValue(item.id).lastSupport) {
            Support.HINT -> lang.text("Last time: used a hint", "בפעם הקודמת: עם רמז", "В прошлый раз: с подсказкой")
            Support.RETRY -> lang.text("Last time: tried again", "בפעם הקודמת: ניסיון נוסף", "В прошлый раз: ещё одна попытка")
            Support.LATER -> lang.text("Saved for later", "נשמר להמשך", "Отложено на потом")
            null -> lang.text("Revisit together", "חזרו על הפעילות יחד", "Повторите вместе")
        }
    }
    return PracticeIdea(item, context, item.suggestion(lang), single != null)
}

private fun Language.spoons(n: Int) = when (n) {
    1 -> text("1 spoon", "כף אחת", "1 ложку")
    in 2..4 -> text("$n spoons", "$n כפות", "$n ложки")
    else -> text("$n spoons", "$n כפות", "$n ложек")
}

internal fun Exercise.suggestion(lang: Language = Language.EN): String = when (kind) {
    Kind.TRACE -> lang.text(
        "Draw a big $value in the air. Take turns following the same path with a finger.",
        "כתבו $value בגדול באוויר. עברו בתורות עם האצבע על אותו מסלול.",
        "Нарисуйте в воздухе большой знак $value. По очереди повторите движение пальцем.",
    )
    Kind.COPY -> lang.text(
        "Write $value on paper side by side. Ask where each line starts, then try it from memory.",
        "שבו זה לצד זה וכתבו $value על נייר. שאלו איפה מתחיל כל קו ונסו לכתוב מהזיכרון.",
        "Сядьте рядом и напишите $value на бумаге. Спросите, где начинается каждая линия. Попробуйте написать по памяти.",
    )
    Kind.MATCH -> lang.text(
        "Write $value and ${value.lowercase()} on two cards. Can your child find both shapes in a book?",
        "כתבו $pairStart ו־$value על שני כרטיסים. חפשו בספר את הצורה הרגילה ואת הצורה הסופית.",
        "Напишите $value и ${value.lowercase()} на двух карточках. Предложите ребёнку найти обе буквы в книге.",
    )
    Kind.HEAR -> lang.text(
        "Play I Spy with sounds: “I spy a ${letters.joinToString(" … ")}.” Let your child guess the word. Then swap roles.",
        "אמרו רק את תחילת המילה $printedWord ובקשו להשלים אותה. אחר כך התחלפו.",
        "Произнесите только начало слова «$word» и попросите закончить его. Потом поменяйтесь ролями.",
    )
    Kind.SWAP -> lang.text(
        "Write “$from”. Ask your child to change one letter to make “$word”. Read both words and ask what changed.",
        "כתבו ${language.printWord(from)}. בקשו להחליף אות אחת כדי לקבל $printedWord. קראו את שתי המילים ושאלו מה השתנה.",
        "Напишите «$from». Попросите заменить одну букву, чтобы получилось «$word». Прочитайте оба слова: что изменилось?",
    )
    Kind.HEART -> "Write “$word” and circle ${trickyWords.getValue(word).let { word.substring(it) }}, the tricky part. " +
        "Spell it aloud together. Cover it and write it again."
    Kind.SOUND -> when (value) {
        in digraphs -> "Write “${value.lowercase()}”. Two letters, one sound! Say “$example” slowly and listen for it. Look for more words with ${value.lowercase()} in a book."
        "X" -> lang.text(
            "Say “fox” slowly. Listen for the two sounds at the end. Point to x as you say them.",
            "אמרו לאט את המילה fox. הקשיבו לשני הצלילים בסוף והצביעו על x כשאתם אומרים אותם.",
            "Медленно скажите «fox». Прислушайтесь к двум последним звукам. Произнесите их, указывая на x.",
        )
        "Q" -> lang.text(
            "Write “queen” and point to qu. Say it slowly together. Can you hear how “quick” starts the same way?",
            "כתבו queen והצביעו על qu. אמרו יחד את המילה לאט. האם גם המילה quick מתחילה באותם צלילים?",
            "Напишите «queen» и покажите qu. Медленно произнесите слово вместе. Слышите, как похоже начинается «quick»?",
        )
        else -> lang.text(
            "Say “$example” slowly. Ask what sound comes first, then point to ${value.lowercase()} in a book.",
            "אמרו לאט את המילה ${language.printWord(example)}. כתבו אותה ובקשו להצביע על האות $value.",
            "Медленно скажите «$example». Напишите это слово и попросите найти букву ${value.lowercase()}.",
        )
    }
    Kind.BLEND -> lang.text(
        "Write “$word”. Point under each letter as you say its sound, then slide a finger across and say the word.",
        "כתבו $printedWord. הצביעו על כל אות ועל הניקוד שלה. החליקו אצבע מימין לשמאל ואמרו את כל המילה.",
        "Напишите «$word». Покажите каждую букву и произнесите её звук. Проведите пальцем под словом и прочитайте его целиком.",
    )
    Kind.GAP -> lang.text(
        "Say “$word” slowly. Tap once for each sound. Ask which sound comes ${if (gap == 1) "in the middle" else position}.",
        "כתבו $printedWord. הסתירו את האות ${word[gap]} ובקשו להשלים את המילה.",
        "Напишите «$word». Закройте букву «${word[gap]}» и попросите её назвать.",
    )
    Kind.BUILD -> lang.text(
        "Make a paper tile for each letter in “$word”. Mix them up. Say the word and let your child build it.",
        "הכינו כרטיס לכל אות במילה $printedWord. ערבבו את הכרטיסים, אמרו את המילה ובקשו להרכיב אותה.",
        "Сделайте карточки с буквами слова «$word». Перемешайте их. Произнесите слово, а ребёнок пусть его соберёт.",
    )
    Kind.STORY -> {
        // Speech inside a quoted passage takes single quotation marks.
        val passage = "${story.first} ${story.second}".replace('“', '‘').replace('”', '’')
        val ask = lang.question(value)
        lang.text(
            "Read together: “$passage” $ask Ask your child to point to the clue.",
            "קראו יחד: ״$passage״ $ask בקשו להצביע על הרמז בסיפור.",
            "Прочитайте вместе: «$passage» $ask Попросите показать подсказку в тексте.",
        )
    }
    Kind.NUMBER -> lang.text(
        "Write $value and one other number. Say “$value” and let your child point. Switch places and try again.",
        "כתבו $value ועוד מספר אחד. אמרו $value ובקשו להצביע עליו. התחלפו ונסו שוב.",
        "Напишите $value и ещё одно число. Назовите $value и попросите ребёнка показать его. Поменяйтесь ролями.",
    )
    Kind.COUNT, Kind.QUICK, Kind.MAKE -> when (a) {
        0 -> lang.text("Hide all the spoons under a towel. Ask how many you can see. Write 0 for none.",
            "החביאו את כל הכפות מתחת למגבת. שאלו כמה רואים. כתבו 0 כי לא רואים אף כף.",
            "Спрячьте все ложки под полотенцем. Спросите, сколько видно. Напишите 0 — ни одной.")
        1 -> lang.text("Ask for just one spoon. Hold up one finger and write the number 1 together.",
            "בקשו כף אחת בלבד. הרימו אצבע אחת וכתבו יחד את המספר 1.",
            "Попросите одну ложку. Покажите один палец и вместе напишите число 1.")
        else -> lang.text("Count out ${lang.spoons(a)}, touching each once. Spread them apart. Ask if there are still $a.",
            "ספרו ${lang.spoons(a)} וגעו בכל כף פעם אחת. הרחיקו אותן זו מזו. האם יש עדיין $a?",
            "Отсчитайте ${lang.spoons(a)}, касаясь каждой один раз. Раздвиньте их. Спросите, осталось ли их столько же.")
    }
    Kind.AFTER, Kind.BEFORE -> lang.text(
        "Put cards from ${steps.first()} to ${steps.last()} in order. Turn $result face down. Ask which number is hiding.",
        "סדרו כרטיסים מ־${steps.first()} עד ${steps.last()}. הפכו את הכרטיס של $result. שאלו איזה מספר מסתתר.",
        "Разложите карточки от ${steps.first()} до ${steps.last()} по порядку. Переверните $result. Какое число спряталось?",
    )
    Kind.MORE, Kind.FEWER -> lang.text(
        "Make rows of ${lang.spoons(a)} and ${lang.spoons(b)}. Pair them up. Which row has ${if (kind == Kind.MORE) "more" else "fewer"}?",
        "סדרו ${lang.spoons(a)} בשורה אחת ו־${lang.spoons(b)} בשנייה. צרו זוגות. באיזו שורה יש ${if (kind == Kind.MORE) "יותר" else "פחות"} כפות?",
        "Выложите в один ряд ${lang.spoons(a)}, в другой — ${lang.spoons(b)}. Составьте пары. В каком ряду ложек ${if (kind == Kind.MORE) "больше" else "меньше"}?",
    )
    Kind.ADD -> lang.text("Start with ${lang.spoons(a)}. Add ${lang.spoons(b)}. Count them together, then ask how many there are in all.",
        "הניחו ${lang.spoons(a)}. הוסיפו ${lang.spoons(b)}. ספרו יחד ושאלו כמה כפות יש בסך הכול.",
        "Положите ${lang.spoons(a)}. Добавьте ${lang.spoons(b)}. Посчитайте вместе и спросите, сколько всего ложек.")
    Kind.SUBTRACT -> lang.text("Set out ${lang.spoons(a)}. Cover ${lang.spoons(b)} with a towel. Ask how many are still showing.",
        "הניחו ${lang.spoons(a)}. כסו ${lang.spoons(b)} במגבת. שאלו כמה כפות עדיין רואים.",
        "Выложите ${lang.spoons(a)}. Накройте полотенцем ${lang.spoons(b)}. Спросите, сколько ложек ещё видно.")
    Kind.PART -> lang.text("Show ${lang.spoons(total)}. Hide $b under a towel, leaving $a in view. Ask how many are hidden. Check together.",
        "הראו ${lang.spoons(total)}. החביאו $b מתחת למגבת כך שיישארו $a גלויות. שאלו כמה מוסתרות ובדקו יחד.",
        "Покажите ${lang.spoons(total)}. Спрячьте $b под полотенцем, оставив на виду $a. Сколько спрятано? Проверьте вместе.")
    Kind.TENS -> lang.text(
        "Line up ten blocks. Put $b more beside them. Count on from ten, then write $result together.",
        "סדרו עשר קוביות בשורה. הוסיפו עוד $b בצד. ספרו מעשר וכתבו יחד $result.",
        "Выложите десять кубиков в ряд. Добавьте ещё $b. Считайте дальше от десяти и вместе напишите $result.",
    )
    Kind.BRIDGE_ADD -> lang.text(
        "Put $a blocks in one row and $b in another. Move ${10 - a} to finish the first ten. How many more are there?",
        "סדרו $a קוביות בשורה ועוד $b בשורה אחרת. העבירו ${10 - a} כדי להשלים לעשר. כמה נשארו בשורה השנייה?",
        "Положите $a кубиков в один ряд и $b в другой. Переложите ${10 - a}, чтобы получить десяток. Сколько ещё осталось?",
    )
    Kind.BRIDGE_SUBTRACT -> lang.text(
        "Start with $a blocks. Take away ${a - 10} to leave ten, then take away ${10 - result} more. How many are left?",
        "התחילו עם $a קוביות. הורידו ${a - 10} כדי שיישארו עשר, ואז הורידו עוד ${10 - result}. כמה נשארו?",
        "Возьмите $a кубиков. Уберите ${a - 10}, чтобы осталось десять, затем ещё ${10 - result}. Сколько осталось?",
    )
    Kind.GROUPS -> lang.text(
        "Put $b blocks on each of $a plates. Count by groups of $b. How many blocks altogether?",
        "הניחו $b קוביות על כל אחת מ־$a צלחות. ספרו בקבוצות של $b. כמה קוביות יש בסך הכול?",
        "Возьмите $a тарелки. Разложите на них кубики, по $b на каждую. Сколько всего кубиков?",
    )
    Kind.SHARE -> lang.text(
        "Share $a blocks among $b plates, one per plate each round. Check that every plate has the same number.",
        "חלקו $a קוביות בין $b צלחות, אחת לכל צלחת בכל סבב. בדקו שיש כמות שווה בכל צלחת.",
        "Разложите $a кубиков поровну на $b тарелки, по одному за круг. Проверьте, везде ли поровну.",
    )
    Kind.PROBLEM -> {
        val (first, second) = lang.problemText(value)
        lang.text("Act it out with toys: “$first $second” Ask what changed and how many there are now.",
            "המחיזו בעזרת צעצועים: ״$first $second״ שאלו מה השתנה וכמה יש עכשיו.",
            "Разыграйте с игрушками: «$first $second» Спросите, что изменилось и сколько теперь предметов.")
    }
}
