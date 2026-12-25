package dev.littlegrove.learn

import kotlin.random.Random

// A picture key identifies artwork only. The spelling, reading direction and
// order in which symbols are introduced belong to each language.
internal data class ReaderWord(val print: String, val picture: String, val gap: Int? = null) {
    val spelling = print.filter(Char::isLetter)
    // Keep niqqud on the letter it belongs to, including during highlighting.
    val letters = Regex("\\p{L}\\p{M}*").findAll(print).map { it.value }.toList()

    // How the word starts when spoken. Several letters and vowel signs share
    // a sound, so differently spelled words can have the same opening.
    internal val opening = letters.take(2).joinToString("").let { text ->
        val hebrewVowel = text.find { it in "\u05B2\u05B7\u05B8" }?.let { 'a' } ?: text.find { it in "\u05B1\u05B5\u05B6" }?.let { 'e' }
        val first = mapOf('\u05E2' to '\u05D0', '\u05E7' to '\u05DB', '\u05D8' to '\u05EA')[text.first()] ?: text.first()
        val hard = mapOf('\u044F' to '\u0430', '\u0451' to '\u043E', '\u044E' to '\u0443', '\u0438' to '\u044B', '\u0435' to '\u044D')
        first to (hebrewVowel ?: hard[text.last()] ?: text.last())
    }
}

internal class Primer(
    val language: Language,
    val order: String,
    val examples: Map<Char, String>,
    vocabulary: List<ReaderWord>,
    val stories: Map<String, Story>,
    // Words to hear before reading, and pairs that differ by one letter.
    listening: String,
    changes: List<Pair<String, String>>,
) {
    val words = vocabulary.associateBy { it.spelling }
    val practice = vocabulary.filter { it.gap != null }
    fun alternatives(item: Exercise, answer: String, random: Random, sameStart: Boolean): List<String>? {
        if (item.kind == Kind.BLEND) return practice.map { it.spelling }.filterNot { it == answer }.shuffled(random)
            .sortedByDescending { sameStart && it.first() == answer.first() }
        if (item.kind == Kind.HEAR) return practice.filterNot { it.opening == words.getValue(answer).opening }
            .map { it.spelling }.shuffled(random)
        if (item.kind !in listOf(Kind.SOUND, Kind.MATCH, Kind.GAP, Kind.SWAP)) return null
        val inWord = item.kind == Kind.GAP || item.kind == Kind.SWAP
        val taught = lessons.takeWhile { it != item }.filter { it.kind == Kind.SOUND }.map { it.value }
        val pool = when {
            language == Language.HE && answer.single() in finals -> finals.keys.toList()
            language == Language.HE -> order.filterNot { it in finals }.toList()
            inWord && answer.single() in "АЕЁИОУЫЭЮЯ" -> "АЕЁИОУЫЭЮЯ".toList()
            inWord -> "БВГДЖЗКЛМНПРСТФХЦЧШЩ".toList()
            else -> order.toList()
        }
        // A spoken word alone may not distinguish these spellings, especially
        // silent Hebrew consonants and Russian word-final devoicing.
        val confusable = when {
            item.kind == Kind.MATCH -> emptyList()
            language == Language.HE -> listOf("אעה", "בו", "כק", "כח", "טת", "סש")
            inWord && item.gap == item.word.lastIndex ->
                listOf("БП", "ВФ", "ГК", "ДТ", "ЖШ", "ЗС", "АО")
            else -> emptyList()
        }
        return pool.filterNot { c -> c == answer.single() || confusable.any { answer in it && c in it } }
            .map { "$it" }.shuffled(random).sortedBy { it !in taught }
    }
    val lessons = buildList {
        fun add(kind: Kind, value: String) = add(Exercise(kind, value, language))
        val known = mutableSetOf<Char>()
        val read = mutableSetOf<String>()
        val passages = stories.toMutableMap()
        val pairs = changes.toMutableList()
        val spoken = listening.split(" ").iterator()
        for (letter in order) {
            known.add(letter)
            add(Kind.TRACE, "$letter")
            add(Kind.SOUND, "$letter")
            if (spoken.hasNext()) add(Kind.HEAR, spoken.next())
            if (language == Language.RU || letter in finals) add(Kind.MATCH, "$letter")
            add(Kind.COPY, "$letter")
            for (word in practice) {
                val text = word.spelling
                if (text in read || !text.uppercase().all { it in known }) continue
                read.add(text)
                add(Kind.BLEND, text)
                add(Kind.GAP, "$text:${word.gap}")
                add(Kind.BUILD, text)
            }
            pairs.removeAll { (from, to) ->
                val ready = from in read && to in read
                if (ready) add(Kind.SWAP, "$to:$from")
                ready
            }
            passages.entries.removeAll { (key, story) ->
                val ready = story.answer in read && story.other in read &&
                    story.words.all { word -> word.uppercase().all { !it.isLetter() || it in known } }
                if (ready) add(Kind.STORY, key)
                ready
            }
        }
    }
}

internal val finals = "ךםןףץ".zip("כמנפצ").toMap()
internal val Language.primer get() = when (this) {
    Language.HE -> hebrew
    Language.RU -> russian
    Language.EN -> null
}

private val hebrew by lazy { Primer(
    Language.HE, "אבדגלכעתמםשניןפףצץרחקזטסוהך",
    mapOf(
        'א' to "ארנב", 'ב' to "ביצה", 'ג' to "גמל", 'ד' to "דג", 'ה' to "הר",
        'ו' to "ורד", 'ז' to "זברה", 'ח' to "חתול", 'ט' to "טבעת", 'י' to "ירח",
        'כ' to "כלב", 'ל' to "לב", 'מ' to "מפה", 'נ' to "נר", 'ס' to "סיר",
        'ע' to "עט", 'פ' to "פרח", 'צ' to "צב", 'ק' to "קן", 'ר' to "רגל",
        'ש' to "שמש", 'ת' to "תיק", 'ך' to "מלך", 'ם' to "ים", 'ן' to "גן",
        'ף' to "אף", 'ץ' to "עץ",
    ),
    listOf(
        ReaderWord("דָּג", "fish", 0), ReaderWord("גָּמָל", "camel", 1),
        ReaderWord("לֵב", "heart", 1), ReaderWord("כֶּלֶב", "dog", 0),
        ReaderWord("גַּן", "garden", 1), ReaderWord("יָם", "sea", 0),
        ReaderWord("אַף", "nose", 1), ReaderWord("עֵץ", "tree", 1),
        ReaderWord("צָב", "turtle", 0), ReaderWord("מֶלֶךְ", "king", 2),
        ReaderWord("נֵר", "candle", 0), ReaderWord("הַר", "mountain", 1),
        ReaderWord("פֶּרַח", "flower", 1), ReaderWord("רֶגֶל", "leg", 1),
        ReaderWord("יָרֵחַ", "moon", 0), ReaderWord("עֵט", "pen", 1),
        ReaderWord("קֵן", "nest", 0), ReaderWord("עֵז", "goat", 1),
        ReaderWord("דֶּגֶל", "flag", 1), ReaderWord("גֶּזֶר", "carrot", 2),
        ReaderWord("אַרְנָב", "rabbit"), ReaderWord("בֵּיצָה", "egg"),
        ReaderWord("וֶרֶד", "rose"), ReaderWord("זֶבְּרָה", "zebra"),
        ReaderWord("חָתוּל", "cat"), ReaderWord("טַבַּעַת", "ring"),
        ReaderWord("מַפָּה", "map"), ReaderWord("סִיר", "pot"),
        ReaderWord("שֶׁמֶשׁ", "sun"), ReaderWord("תִּיק", "bag"),
    ),
    linkedMapOf(
        "swim" to Story("דָּג בַּיָּם.", "כֶּלֶב בַּגַּן.", "מי בים?", "דג", "כלב"),
        "walk" to Story("כֶּלֶב רָץ.", "צָב הָלַךְ.", "מי רץ?", "כלב", "צב"),
        "tree" to Story("עֵץ בַּגַּן.", "קֵן עַל הָעֵץ.", "מה על העץ?", "קן", "עץ"),
        "gift" to Story("דָּן נָתַן פֶּרַח.", "גַּל נָתַן נֵר.", "מה נתן גל?", "נר", "פרח"),
        "hill" to Story("עֵז עַל הָהַר.", "גָּמָל בַּגַּן.", "מי על ההר?", "עז", "גמל"),
        "draw" to Story("לְדָן יֵשׁ עֵט.", "דָּן צִיֵּר לֵב.", "מה צייר דן?", "לב", "עט"),
        "light" to Story("נֵר עַל הַשֻּׁלְחָן.", "יָרֵחַ בַּשָּׁמַיִם.", "מה בשמיים?", "ירח", "נר"),
        "feed" to Story("עֵז אָכְלָה גֶּזֶר.", "כֶּלֶב שָׁתָה מַיִם.", "מי אכלה גזר?", "עז", "כלב"),
        "rest" to Story("צָב נָח.", "דָּג שָׂחָה.", "מי נח?", "צב", "דג"),
        "king" to Story("מֶלֶךְ בָּא.", "הַמֶּלֶךְ רָכַב עַל גָּמָל.", "על מי רכב המלך?", "גמל", "מלך"),
        "flag" to Story("דֶּגֶל עַל הָהַר.", "פֶּרַח בַּגַּן.", "מה בגן?", "פרח", "דגל"),
        "nose" to Story("כֶּלֶב נָח.", "פֶּרַח עַל הָאַף.", "מה על האף?", "פרח", "כלב"),
        "run" to Story("גָּמָל רָץ.", "עֵז נָחָה.", "מי נחָה?", "עז", "גמל"),
        "write" to Story("לְגַל יֵשׁ גֶּזֶר.", "לְדָן יֵשׁ עֵט.", "מה יש לדן?", "עט", "גזר"),
        "wave" to Story("דָּג שָׂחָה.", "דֶּגֶל עָף בָּרוּחַ.", "מה עף ברוח?", "דגל", "דג"),
        "night" to Story("יָרֵחַ עָלָה.", "כֶּלֶב נָבַח.", "מי נבח?", "כלב", "ירח"),
    ),
    "דג גמל לב ים מלך צב נר הר פרח רגל",
    listOf("עץ" to "עט", "עט" to "עז", "עז" to "עץ"),
) }

private val russian by lazy { Primer(
    Language.RU, "АКОТДМВНСУРЫЛИЖБЗПЕЁГЙХЦЧШЩЪЬЭЮЯФ",
    mapOf(
        'А' to "арбуз", 'Б' to "банан", 'В' to "волк", 'Г' to "гриб", 'Д' to "дом",
        'Е' to "ель", 'Ё' to "ёж", 'Ж' to "жук", 'З' to "зонт", 'И' to "игла",
        'Й' to "йогурт", 'К' to "кот", 'Л' to "лук", 'М' to "мак", 'Н' to "нос",
        'О' to "осьминог", 'П' to "пёс", 'Р' to "рак", 'С' to "сок", 'Т' to "торт",
        'У' to "утка", 'Ф' to "флаг", 'Х' to "хлеб", 'Ц' to "цветок", 'Ч' to "чашка",
        'Ш' to "шар", 'Щ' to "щётка", 'Ъ' to "съёмка", 'Ы' to "сыр", 'Ь' to "конь",
        'Э' to "экран", 'Ю' to "юла", 'Я' to "яблоко",
    ),
    listOf(
        ReaderWord("кот", "cat", 0), ReaderWord("дом", "house", 1),
        ReaderWord("мак", "poppy", 2), ReaderWord("нос", "nose", 0),
        ReaderWord("сок", "juice", 1), ReaderWord("рак", "crab", 0),
        ReaderWord("лук", "onion", 2), ReaderWord("сыр", "cheese", 1),
        ReaderWord("кит", "whale", 1), ReaderWord("жук", "bug", 2),
        ReaderWord("шар", "balloon", 0), ReaderWord("пёс", "dog", 1),
        ReaderWord("лес", "forest", 2), ReaderWord("мяч", "ball", 0),
        ReaderWord("суп", "pot", 2), ReaderWord("рот", "mouth", 1),
        ReaderWord("луна", "moon", 0), ReaderWord("рыба", "fish", 3),
        ReaderWord("лиса", "fox", 0), ReaderWord("коза", "goat", 3),
        ReaderWord("арбуз", "melon"), ReaderWord("банан", "banana"),
        ReaderWord("волк", "wolf"), ReaderWord("гриб", "mushroom"),
        ReaderWord("ель", "pine"), ReaderWord("ёж", "hedgehog"),
        ReaderWord("зонт", "umbrella"), ReaderWord("игла", "needle"),
        ReaderWord("йогурт", "yogurt"), ReaderWord("осьминог", "octopus"),
        ReaderWord("торт", "cake"), ReaderWord("утка", "duck"),
        ReaderWord("флаг", "flag"), ReaderWord("хлеб", "bread"),
        ReaderWord("цветок", "flower"), ReaderWord("чашка", "cup"),
        ReaderWord("щётка", "brush"), ReaderWord("съёмка", "camera"),
        ReaderWord("конь", "horse"), ReaderWord("экран", "screen"),
        ReaderWord("юла", "top"), ReaderWord("яблоко", "apple"),
    ),
    linkedMapOf(
        "home" to Story("Вот дом.", "Там кот.", "Кто в доме?", "кот", "дом"),
        "drink" to Story("У Димы сок.", "У Анны сыр.", "Что у Димы?", "сок", "сыр"),
        "sea" to Story("Кит плывёт.", "Рак ползёт.", "Кто плывёт?", "кит", "рак"),
        "rest" to Story("Кот спит.", "Пёс сидит.", "Кто сидит?", "пёс", "кот"),
        "garden" to Story("Тут мак.", "На мак сел жук.", "Кто сел на мак?", "жук", "мак"),
        "sky" to Story("В небе луна.", "В море кит.", "Что в небе?", "луна", "кит"),
        "jump" to Story("Коза бежит.", "Кот прыгает.", "Кто бежит?", "коза", "кот"),
        "soup" to Story("Вот суп.", "В супе лук.", "Что в супе?", "лук", "суп"),
        "ball" to Story("Мяч упал.", "Шар летит.", "Что упало?", "мяч", "шар"),
        "fox" to Story("Лиса идёт в лес.", "Пёс идёт домой.", "Кто идёт в лес?", "лиса", "пёс"),
        "food" to Story("Кот ест сыр.", "Пёс ест суп.", "Что ест пёс?", "суп", "сыр"),
        "hide" to Story("Жук под листом.", "Кот под столом.", "Кто под листом?", "жук", "кот"),
        "water" to Story("Рыба в воде.", "Коза на траве.", "Кто в воде?", "рыба", "коза"),
        "woods" to Story("Там лес.", "Рядом дом.", "Что рядом с лесом?", "дом", "лес"),
        "play" to Story("У Кати шар.", "У Вовы мяч.", "Что у Вовы?", "мяч", "шар"),
        "sleep" to Story("Луна взошла.", "Лиса уснула.", "Кто уснул?", "лиса", "луна"),
    ),
    "мак нос сок луна рыба жук шар дом кит рак",
    listOf("мак" to "рак", "кот" to "кит", "кот" to "рот", "лук" to "жук"),
) }
