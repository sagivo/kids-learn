package dev.littlegrove.learn

private val numberNames = mapOf(
    Language.EN to listOf("zero", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine", "ten",
        "eleven", "twelve", "thirteen", "fourteen", "fifteen", "sixteen", "seventeen", "eighteen", "nineteen", "twenty"),
    Language.HE to listOf("אפס", "אחת", "שתיים", "שלוש", "ארבע", "חמש", "שש", "שבע", "שמונה", "תשע", "עשר",
        "אחת עשרה", "שתים עשרה", "שלוש עשרה", "ארבע עשרה", "חמש עשרה", "שש עשרה", "שבע עשרה", "שמונה עשרה", "תשע עשרה", "עשרים"),
    Language.RU to listOf("ноль", "один", "два", "три", "четыре", "пять", "шесть", "семь", "восемь", "девять", "десять",
        "одиннадцать", "двенадцать", "тринадцать", "четырнадцать", "пятнадцать", "шестнадцать", "семнадцать", "восемнадцать", "девятнадцать", "двадцать"),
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

// Apple activities use quantities up to ten.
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

fun Language.findLetter(position: Int) = when (position) {
    0 -> text("Find the first letter.", "מצאו את האות הראשונה.", "Найди первую букву.")
    1 -> text("Find the middle letter.", "מצאו את האות האמצעית.", "Найди среднюю букву.")
    else -> text("Find the last letter.", "מצאו את האות האחרונה.", "Найди последнюю букву.")
}

fun Language.trace(value: String) = text("Trace $value", "עברו על $value", "Обведи $value")
fun Language.write(value: String) = text("Write $value", "כתבו $value", "Напиши $value")
fun Language.after(n: Int) = text("What comes after $n?", "מה בא אחרי $n?", "Что идёт после $n?")
fun Language.before(n: Int) = text("What comes before $n?", "מה בא לפני $n?", "Что идёт перед $n?")

fun Language.label(item: Exercise): String = with(item) {
    when (kind) {
        Kind.TRACE -> trace(value)
        Kind.COPY -> write(value)
        Kind.MATCH -> text("Match $value and ${value.lowercase()}", "התאימו בין $pairStart ל־$value", "Найди пару: $value и ${value.lowercase()}")
        Kind.HEAR -> text("Listen for “$word”", "הקשיבו לתחילת המילה $printedWord", "Послушай начало слова «$word»")
        Kind.SWAP -> text("Change “$from” to “$word”", "החליפו אות: מ־${language.printWord(from)} ל־$printedWord", "Замени букву: «$from» → «$word»")
        Kind.HEART -> "Spell “$value”"
        Kind.SOUND -> text("The sound of ${if (value in digraphs) value.lowercase() else value}", "האות $value במילה ${language.printWord(example)}", "Буква $value в слове «$example»")
        Kind.BLEND -> text("Blend “$value”", "קראו את המילה $printedWord", "Прочитай «$value»")
        Kind.GAP -> text("The $position sound in “$word”", "האות החסרה במילה $printedWord", "Пропущенная буква в слове «$word»")
        Kind.BUILD -> text("Build “$value”", "הרכיבו את המילה $printedWord", "Составь слово «$value»")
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
        Kind.TENS, Kind.BRIDGE_ADD, Kind.BRIDGE_SUBTRACT, Kind.GROUPS, Kind.SHARE ->
            "${title(topic)}: ${formula(equation)}"
    }
}

fun Language.question(id: String) = (primer?.stories ?: stories).getValue(id).question

fun Language.problemText(id: String): Pair<String, String> {
    val story = numberStories.getValue(id)
    fun lines(he1: String, he2: String, ru1: String, ru2: String) =
        text(story.first, he1, ru1) to text(story.second, he2, ru2)
    return when (id) {
        "play" -> lines("לפיפ יש כדור אחד.", "מייפל מביאה עוד אחד.", "У Пипа 1 мяч.", "Мейпл приносит ещё 1.")
        "pond" -> lines("2 דגים שוחים יחד.", "דג אחד מתרחק.", "2 рыбки плывут вместе.", "1 уплывает.")
        "snack" -> lines("למייפל יש 2 תפוחים.", "פיפ נותן לה עוד אחד.", "У Мейпл 2 яблока.", "Пип даёт ей ещё 1.")
        "wind" -> lines("על ענף יש 3 עלים.", "2 עפים ברוח.", "На ветке 3 листочка.", "Ветер уносит 2.")
        "cats" -> lines("על שטיח יושבים 2 חתולים.", "עוד 2 חתולים מצטרפים.", "На коврике сидят 2 кота.", "Приходят ещё 2 кота.")
        "sky" -> lines("4 עפיפונים עפים בשמיים.", "אחד יורד לקרקע.", "В небе 4 воздушных змея.", "1 опускается на землю.")
        "tea" -> lines("פיפ מניח 3 כוסות.", "מייפל מוסיפה עוד 2.", "Пип ставит 3 чашки.", "Мейпл добавляет ещё 2.")
        "nest" -> lines("בקן יש 5 ביצים.", "מכל ה־5 בקעו גוזלים.", "В гнезде 5 яиц.", "Все 5 птенцов вылупились.")
        "park" -> lines("3 כלבים משחקים בפארק.", "עוד 3 באים לשחק.", "В парке играют 3 собаки.", "Прибегают ещё 3.")
        "garden" -> lines("על עלה יש 7 חיפושיות.", "2 זוחלות משם.", "На листе сидят 7 жуков.", "2 уползают.")
        "party" -> lines("לפיפ יש 5 כובעים.", "מייפל מביאה עוד 5.", "У Пипа 5 шляп.", "Мейпл приносит ещё 5.")
        "picnic" -> lines("מייפל לוקחת 10 אגוזים.", "היא אוכלת 6 מהם.", "Мейпл берёт 10 орехов.", "Она съедает 6 из них.")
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
    "ship" -> text(key, "אונייה", "корабль")
    "sheep" -> text(key, "כבשה", "овца")
    "duck" -> text(key, "ברווז", "утка")
    "sock" -> text(key, "גרב", "носок")
    "rock" -> text(key, "סלע", "камень")
    "lock" -> text(key, "מנעול", "замок")
    "chick" -> text(key, "אפרוח", "цыплёнок")
    "cheese" -> text(key, "גבינה", "сыр")
    "thumb" -> text(key, "אגודל", "большой палец")
    "bath" -> text(key, "אמבטיה", "ванна")
    "frog" -> text(key, "צפרדע", "лягушка")
    "crab" -> text(key, "סרטן", "краб")
    "flag" -> text(key, "דגל", "флаг")
    "drum" -> text(key, "תוף", "барабан")
    "sled" -> text(key, "מזחלת", "санки")
    "plug" -> text(key, "תקע", "вилка")
    "hand" -> text(key, "יד", "рука")
    "milk" -> text(key, "חלב", "молоко")
    "gift" -> text(key, "מתנה", "подарок")
    else -> error("Missing picture: $key")
}
