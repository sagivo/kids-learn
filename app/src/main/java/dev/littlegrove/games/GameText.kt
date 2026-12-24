package dev.littlegrove.games

import dev.littlegrove.learn.Language

val Language.gamesTitle get() = text("Games", "משחקים", "Игры")
val Language.gameSettingsTitle get() = text("Game limits", "הגבלות משחק", "Лимиты игр")
val Language.gameHome get() = text("Home", "הביתה", "Домой")
val Language.gamesDone get() = text("Done for today", "סיימנו להיום", "На сегодня всё")
val Language.autoLevel get() = text("By age", "לפי גיל", "По возрасту")
fun Language.minutes(value: Int) = text("$value min", "$value דק׳", "$value мин")

fun Language.gameName(game: Game) = when (game) {
    Game.DRAWING -> text("Draw & Color", "ציור וצביעה", "Рисуй и раскрашивай")
    Game.MEMORY -> text("Memory pairs", "משחק הזיכרון", "Найди пары")
    Game.PUZZLE -> text("Picture puzzle", "פאזל תמונות", "Собери пазл")
    Game.PATTERN -> text("Patterns", "דפוסים", "Узоры")
    Game.RULES -> text("Shape or number", "צורה או כמות", "Форма или число")
}

fun Language.skill(game: Game) = when (game) {
    Game.DRAWING -> text("Choose colors and draw with your finger.", "בוחרים צבעים ומציירים באצבע.", "Выбираем цвета и рисуем пальцем.")
    Game.MEMORY -> text("Remember where pictures are.", "זוכרים איפה התמונות מסתתרות.", "Запоминаем, где спрятаны картинки.")
    Game.PUZZLE -> text("Plan where each piece fits.", "מתכננים איפה מתאים כל חלק.", "Определяем место каждой части.")
    Game.PATTERN -> text("Find and extend a repeating pattern.", "מזהים וממשיכים דפוס חוזר.", "Находим и продолжаем узор.")
    Game.RULES -> text("Focus on one rule, then switch.", "מתמקדים בכלל אחד ואז מחליפים.", "Учимся менять правило.")
}

fun Language.challenge(game: Game, age: Int): String {
    val n = if (age == 6) 6 else age - 1
    return when (game) {
        Game.DRAWING -> text("${age * 2} colors", "${age * 2} צבעים", "${age * 2} цветов")
        Game.MEMORY -> text("$n pairs", "$n זוגות", "$n ${if (n == 6) "пар" else "пары"}")
        Game.PUZZLE -> when (age) {
            3 -> text("4 pieces, 1 in place", "4 חלקים, אחד במקום", "4 части, 1 на месте")
            4 -> text("4 pieces", "4 חלקים", "4 части")
            5 -> text("6 pieces", "6 חלקים", "6 частей")
            else -> text("9 pieces", "9 חלקים", "9 частей")
        }
        Game.PATTERN -> when (age) {
            3 -> text("AB · 2 choices", "AB · שתי אפשרויות", "AB · 2 варианта")
            4 -> text("AB · 3 choices", "AB · שלוש אפשרויות", "AB · 3 варианта")
            5 -> text("Three-part patterns", "דפוסים של שלושה פריטים", "Узоры из трёх элементов")
            else -> text("Four-part patterns", "דפוסים של ארבעה פריטים", "Узоры из четырёх элементов")
        }
        Game.RULES -> when (age) {
            3 -> text("Match shapes", "התאמת צורות", "По форме")
            4 -> text("Switch rules once", "החלפת כלל אחת", "Одна смена правила")
            5 -> text("Switch rules twice", "שתי החלפות כלל", "Две смены правила")
            else -> text("Mixed rules · 3 choices", "כללים משתנים · שלוש אפשרויות", "Разные правила · 3 варианта")
        }
    }
}

fun Language.direction(board: Round) = when (board) {
    is Drawing -> if (board.sheet == Sheet.BLANK) text(
        "Draw with your finger.", "ציירו באצבע.", "Рисуй пальцем.",
    ) else text("Tap to color. Drag to draw.", "לחצו לצביעה. גררו כדי לצייר.", "Нажми, чтобы раскрасить. Веди пальцем, чтобы рисовать.")
    is Memory -> if (board.open.size == 2) text(
        "Remember these. Pick a card.", "זכרו איפה הם. בחרו קלף.", "Запомни их. Выбери карточку.",
    ) else text("Turn over two cards. Find the pairs.", "הפכו שני קלפים ומצאו זוגות.", "Открой две карточки. Найди пары.")
    is Puzzle -> text("Tap two pieces to swap them.", "לחצו על שני חלקים כדי להחליף ביניהם.", "Нажми на две части, чтобы поменять их местами.")
    is Pattern -> text("What comes next?", "מה בא עכשיו?", "Что дальше?")
    is RuleMatch -> if (board.current.byShape) text("Find the same shape.", "מצאו את אותה צורה.", "Найди такую же форму.")
        else text("Find the same number of shapes.", "מצאו את אותה כמות של צורות.", "Найди столько же фигур.")
}

fun Language.offscreen(game: Game) = when (game) {
    Game.MEMORY -> text("Can you find two socks that match?", "תוכלו למצוא שני גרביים זהים?", "Сможешь найти два одинаковых носка?")
    Game.DRAWING, Game.PUZZLE -> text(
        "Draw a picture on paper. Ask a grown-up to make it into a puzzle.",
        "ציירו ציור על נייר. בקשו ממבוגר להכין ממנו פאזל.",
        "Нарисуй картинку на бумаге. Попроси взрослого сделать из неё пазл.",
    )
    Game.PATTERN -> text("Try a pattern: clap, tap, clap, tap.", "ננסה דפוס: מחיאה, טפיחה, מחיאה, טפיחה.", "Повтори узор: хлопок, стук, хлопок, стук.")
    Game.RULES -> text(
        "Sort some toys by size. Now sort them by color.",
        "מיינו צעצועים לפי גודל. עכשיו מיינו אותם לפי צבע.",
        "Разложи игрушки по размеру. А теперь по цвету.",
    )
}

fun Language.describe(symbols: Symbols): String {
    val name = when (symbols.figure) {
        Figure.CIRCLE -> text("Circle", "עיגול", "Круг")
        Figure.SQUARE -> text("Square", "ריבוע", "Квадрат")
        Figure.TRIANGLE -> text("Triangle", "משולש", "Треугольник")
    }
    return "$name × ${symbols.count}"
}

fun Language.describe(sheet: Sheet) = when (sheet) {
    Sheet.BUTTERFLY -> text("Butterfly", "פרפר", "Бабочка")
    Sheet.FISH -> text("Fish", "דג", "Рыбка")
    Sheet.FLOWER -> text("Flower", "פרח", "Цветок")
    Sheet.BLANK -> text("Free drawing", "ציור חופשי", "Свободное рисование")
}

fun Language.describe(paint: Paint) = when (paint) {
    Paint.RED -> text("Red", "אדום", "Красный")
    Paint.ORANGE -> text("Orange", "כתום", "Оранжевый")
    Paint.YELLOW -> text("Yellow", "צהוב", "Жёлтый")
    Paint.GREEN -> text("Green", "ירוק", "Зелёный")
    Paint.BLUE -> text("Blue", "כחול", "Синий")
    Paint.PURPLE -> text("Purple", "סגול", "Фиолетовый")
    Paint.PINK -> text("Pink", "ורוד", "Розовый")
    Paint.TEAL -> text("Teal", "טורקיז", "Бирюзовый")
    Paint.BROWN -> text("Brown", "חום", "Коричневый")
    Paint.BLACK -> text("Black", "שחור", "Чёрный")
    Paint.LIME -> text("Light green", "ירוק בהיר", "Салатовый")
    Paint.SKY -> text("Sky blue", "תכלת", "Голубой")
}
