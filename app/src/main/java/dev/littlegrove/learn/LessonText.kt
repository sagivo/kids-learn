package dev.littlegrove.learn

private val numberNames = mapOf(
    Language.EN to listOf("zero", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine", "ten"),
    Language.HE to listOf("אפס", "אחת", "שתיים", "שלוש", "ארבע", "חמש", "שש", "שבע", "שמונה", "תשע", "עשר"),
    Language.RU to listOf("ноль", "один", "два", "три", "четыре", "пять", "шесть", "семь", "восемь", "девять", "десять"),
)

fun Language.number(n: Int) = numberNames.getValue(this)[n]
fun Language.findNumber(n: Int) = text("Find ${number(n)}", "מצאו ${number(n)}", "Найди ${number(n)}")
fun Language.pick(value: String) = text("Pick $value", "בחרו $value", "Выбери $value")
fun Language.make(total: Int) = text("Make $total", "השלימו ל־$total", "Собери $total")
val Language.tapNumber get() = text("Tap the number.", "לחצו על המספר.", "Нажми на число.")
val Language.howMany get() = text("How many?", "כמה יש?", "Сколько?")
val Language.foxEnd get() = text("At the end of fox.", "בסוף המילה fox.", "В конце слова fox.")
val Language.choosePicture get() = text("Choose the picture.", "בחרו תמונה.", "Выбери картинку.")
val Language.chooseGroup get() = text("Choose a group.", "בחרו קבוצה.", "Выбери группу.")
val Language.correct get() = text("That’s it!", "נכון!", "Верно!")

// All exercise quantities are in 0..10.
fun Language.apples(n: Int) = when (n) {
    1 -> text("1 apple", "תפוח אחד", "1 яблоко")
    in 2..4 -> text("$n apples", "$n תפוחים", "$n яблока")
    else -> text("$n apples", "$n תפוחים", "$n яблок")
}

fun Language.dots(n: Int) = when (n) {
    1 -> text("1 dot", "נקודה אחת", "1 точка")
    in 2..4 -> text("$n dots", "$n נקודות", "$n точки")
    else -> text("$n dots", "$n נקודות", "$n точек")
}

fun Language.soundPosition(gap: Int) = when (gap) {
    0 -> text("first", "הראשון", "первый")
    1 -> text("middle", "האמצעי", "средний")
    else -> text("last", "האחרון", "последний")
}

fun Language.findSound(gap: Int): String {
    val position = soundPosition(gap)
    return text("Find the $position sound.", "מצאו את הצליל $position.", "Найди $position звук.")
}

fun Language.trace(value: String) = text("Trace $value", "עברו על $value", "Обведи $value")
fun Language.write(value: String) = text("Write $value", "כתבו $value", "Напиши $value")
fun Language.after(n: Int) = text("What comes after $n?", "מה בא אחרי $n?", "Что идёт после $n?")
fun Language.before(n: Int) = text("What comes before $n?", "מה בא לפני $n?", "Что идёт перед $n?")

fun Language.label(item: Exercise): String = with(item) {
    when (kind) {
        Kind.TRACE -> trace(value)
        Kind.COPY -> write(value)
        Kind.MATCH -> text("Match $value and ${value.lowercase()}", "התאימו בין $value ל־${value.lowercase()}", "Найди пару: $value и ${value.lowercase()}")
        Kind.SOUND -> text("The sound of $value", "הצליל של $value", "Звук буквы $value")
        Kind.BLEND -> text("Blend “$value”", "חברו צלילים למילה $value", "Прочитай по звукам «$value»")
        Kind.GAP -> text("The $position sound in “$word”", "הצליל ${soundPosition(gap)} במילה $word", "${soundPosition(gap).replaceFirstChar { it.uppercase() }} звук в слове «$word»")
        Kind.BUILD -> text("Build “$value”", "הרכיבו את המילה $value", "Составь слово «$value»")
        Kind.STORY -> story.first
        Kind.NUMBER -> text("Find $value", "מצאו את $value", "Найди $value")
        Kind.COUNT -> text("Count to $value", "ספרו עד $value", "Сосчитай до $value")
        Kind.QUICK -> text("Spot $value", "זהו $value במבט", "Узнай $value с первого взгляда")
        Kind.MAKE -> text("Make a set of $value", "צרו קבוצה של $value", "Собери группу из $value")
        Kind.AFTER -> after(a)
        Kind.BEFORE -> before(a)
        Kind.MORE, Kind.FEWER -> text("Compare $a and $b", "השוו בין $a ל־$b", "Сравни $a и $b")
        Kind.ADD -> formula("$a + $b")
        Kind.SUBTRACT -> formula("$a − $b")
        Kind.PART -> formula("$a + ? = $total")
        Kind.PROBLEM -> problemText(value).first
    }
}

/** The English passage stays in sync with its word-by-word audio. Translate the comprehension question. */
fun Language.question(id: String): String {
    val original = stories.getValue(id).question
    return when (id) {
        "nap" -> text(original, "מי יכול לנמנם?", "Кто может вздремнуть?")
        "lap" -> text(original, "מי ישב על סם?", "Кто сидел на Сэме?")
        "pat" -> text(original, "את מי פאם יכולה ללטף?", "Кого может погладить Пэм?")
        "pot" -> text(original, "מי ישב בסיר?", "Кто сидел в кастрюле?")
        "hid" -> text(original, "איפה התחבאה התרנגולת?", "Где спряталась курица?")
        "bed" -> text(original, "איפה התחבא החתול?", "Где спрятался кот?")
        "ran" -> text(original, "איזו חיה רצה?", "Какой зверёк бежал?")
        "bus" -> text(original, "על מה עלתה החיפושית?", "В какой транспорт сел жук?")
        "sun" -> text(original, "מי חפר בבוץ?", "Кто копался в грязи?")
        "pit" -> text(original, "מי התחבא בבור?", "Кто спрятался в яме?")
        "red" -> text(original, "מי יכול לרוץ?", "Кто умеет бегать?")
        "den" -> text(original, "איפה התחבא הגור?", "Где спрятался детёныш?")
        "wet" -> text(original, "מה נרטב?", "Что промокло?")
        "van" -> text(original, "מה נפל לתוך כוס?", "Что упало в чашку?")
        "jet" -> text(original, "מה עלה למעלה?", "Что поднялось вверх?")
        "fix" -> text(original, "במה התנגש הרכב?", "На что наехал фургон?")
        else -> error("Missing question: $id")
    }
}

fun Language.problemText(id: String): Pair<String, String> {
    val story = numberStories.getValue(id)
    fun lines(he1: String, he2: String, ru1: String, ru2: String) =
        text(story.first, he1, ru1) to text(story.second, he2, ru2)
    return when (id) {
        "play" -> lines("לפיפ יש כדור אחד.", "אולי מביא עוד אחד.", "У Пипа 1 мяч.", "Олли приносит ещё 1.")
        "pond" -> lines("2 דגים שוחים יחד.", "דג אחד מתרחק.", "2 рыбки плывут вместе.", "1 уплывает.")
        "snack" -> lines("למייפל יש 2 תפוחים.", "פיפ נותן לה עוד אחד.", "У Мейпл 2 яблока.", "Пип даёт ей ещё 1.")
        "wind" -> lines("על ענף יש 3 עלים.", "2 עפים ברוח.", "На ветке 3 листочка.", "Ветер уносит 2.")
        "cats" -> lines("על שטיח יושבים 2 חתולים.", "עוד 2 חתולים מצטרפים.", "На коврике сидят 2 кота.", "Приходят ещё 2 кота.")
        "sky" -> lines("4 עפיפונים עפים בשמיים.", "אחד יורד לקרקע.", "В небе 4 воздушных змея.", "1 опускается на землю.")
        "tea" -> lines("אולי מניח 3 כוסות.", "קלובר מוסיפה עוד 2.", "Олли ставит 3 чашки.", "Кловер добавляет ещё 2.")
        "nest" -> lines("בקן יש 5 ביצים.", "מכל ה־5 בקעו גוזלים.", "В гнезде 5 яиц.", "Все 5 птенцов вылупились.")
        "park" -> lines("3 כלבים משחקים בפארק.", "עוד 3 באים לשחק.", "В парке играют 3 собаки.", "Прибегают ещё 3.")
        "garden" -> lines("על עלה יש 7 חיפושיות.", "2 זוחלות משם.", "На листе сидят 7 жуков.", "2 уползают.")
        "party" -> lines("לפיפ יש 5 כובעים.", "מייפל מביאה עוד 5.", "У Пипа 5 шляп.", "Мейпл приносит ещё 5.")
        "picnic" -> lines("קלובר לוקחת 10 אגוזים.", "היא אוכלת 6 מהם.", "Кловер берёт 10 орехов.", "Она съедает 6 из них.")
        else -> error("Missing math story: $id")
    }
}

fun Language.picture(key: String) = when (key) {
    "apple" -> text(key, "תפוח", "яблоко")
    "ball" -> text(key, "כדור", "мяч")
    "cat" -> text(key, "חתול", "кот")
    "dog" -> text(key, "כלב", "собака")
    "egg" -> text(key, "ביצה", "яйцо")
    "fish" -> text(key, "דג", "рыба")
    "goat" -> text(key, "עז", "коза")
    "hat" -> text(key, "כובע", "шляпа")
    "insect" -> text(key, "חרק", "насекомое")
    "juice" -> text(key, "מיץ", "сок")
    "kite" -> text(key, "עפיפון", "воздушный змей")
    "leaf" -> text(key, "עלה", "лист")
    "moon" -> text(key, "ירח", "луна")
    "nest" -> text(key, "קן", "гнездо")
    "octopus" -> text(key, "תמנון", "осьминог")
    "pig" -> text(key, "חזיר", "свинья")
    "queen" -> text(key, "מלכה", "королева")
    "rabbit" -> text(key, "ארנב", "кролик")
    "sun" -> text(key, "שמש", "солнце")
    "turtle" -> text(key, "צב", "черепаха")
    "umbrella" -> text(key, "מטרייה", "зонт")
    "violin" -> text(key, "כינור", "скрипка")
    "web" -> text(key, "קורי עכביש", "паутина")
    "fox" -> text(key, "שועל", "лиса")
    "yo-yo" -> text(key, "יו־יו", "йо-йо")
    "zebra" -> text(key, "זברה", "зебра")
    "bat" -> text(key, "עטלף", "летучая мышь")
    "cab" -> text(key, "מונית", "такси")
    "cap" -> text(key, "כובע מצחייה", "кепка")
    "map" -> text(key, "מפה", "карта")
    "ant" -> text(key, "נמלה", "муравей")
    "pin" -> text(key, "סיכה", "булавка")
    "pot" -> text(key, "סיר", "кастрюля")
    "bag" -> text(key, "תיק", "сумка")
    "log" -> text(key, "בול עץ", "бревно")
    "leg" -> text(key, "רגל", "нога")
    "pen" -> text(key, "עט", "ручка")
    "hen" -> text(key, "תרנגולת", "курица")
    "bed" -> text(key, "מיטה", "кровать")
    "rat" -> text(key, "חולדה", "крыса")
    "cup" -> text(key, "כוס", "чашка")
    "bus" -> text(key, "אוטובוס", "автобус")
    "bug" -> text(key, "חיפושית", "жук")
    "nut" -> text(key, "אגוז", "орех")
    "box" -> text(key, "קופסה", "коробка")
    "van" -> text(key, "רכב מסחרי", "фургон")
    "jet" -> text(key, "מטוס סילון", "самолёт")
    else -> error("Missing picture: $key")
}
