package dev.littlegrove.learn

/** Three short scenes: a problem, a demonstration, and a payoff. The movie
 * renderer reads these same lines for the three narration tracks. */
class Scene(private val en: String, private val he: String, private val ru: String) {
    fun caption(language: Language) = language.text(en, he, ru)
}

enum class BuddyStory(vararg val scenes: Scene) {
    PATH(
        Scene("Can you help me get to Maple?", "פיפ רוצה לבקר את מייפל.", "Пип идёт в гости к Мейпл."),
        Scene("Start at the yellow dot. Follow the path.", "נתחיל בנקודה הצהובה ונעקוב אחרי הקו.", "Начни с жёлтой точки. Веди по линии."),
        Scene("You drew a path to Maple!", "ציירנו שביל עד למייפל!", "Вот и дорожка к Мейпл!"),
    ),
    TILES(
        Scene("Oh! I found a sign in pieces.", "פיפ מוצא שלט שהתפרק.", "Пип нашёл сломанную вывеску."),
        Scene("Let’s put the letters in order.", "מייפל מסדרת את האותיות לפי הסדר.", "Мейпл ставит буквы по порядку."),
        Scene("Cat! Look who lives here!", "דג! תראו מי גר כאן!", "Кот! Вот кто здесь живёт!"),
    ),
    KITE(
        Scene("Look! A kite is stuck in that tree.", "פיפ רואה עפיפון על עץ.", "Пип видит на дереве воздушного змея."),
        Scene("I’ll pull the string. It’s free!", "מייפל מושכת בחוט. העפיפון משתחרר!", "Мейпл тянет за нитку. Змей свободен!"),
        Scene("Who got the kite down? Maple!", "מי הוריד את העפיפון? מייפל!", "Кто снял змея? Мейпл!"),
    ),
    APPLES(
        Scene("I’m picking apples for Maple.", "פיפ קוטף תפוחים בשביל מייפל.", "Пип собирает яблоки для Мейпл."),
        Scene("Count each one. One, two, three!", "נספור יחד. אחת, שתיים, שלוש!", "Считай со мной. Раз, два, три!"),
        Scene("Three apples for Maple!", "שלושה תפוחים למייפל!", "Три яблока для Мейпл!"),
    ),
    BASKETS(
        Scene("Who picked more apples?", "מי קטף יותר תפוחים?", "Кто собрал больше яблок?"),
        Scene("Pair them up. Pip has one extra.", "נסדר בזוגות. לפיפ נשאר עוד אחד.", "Составим пары. У Пипа одно лишнее."),
        Scene("I have more. Maple has fewer.", "לפיפ יש יותר. למייפל יש פחות.", "У Пипа больше. У Мейпл меньше."),
    ),
    BALLS(
        Scene("I’ve got one ball. Want to play?", "לפיפ יש כדור אחד למשחק.", "У Пипа один мяч для игры."),
        Scene("I’ll roll two more to you, Pip!", "מייפל מגלגלת עוד שני כדורים לפיפ.", "Мейпл катит к Пипу ещё два мяча."),
        Scene("One plus two makes three balls!", "אחד ועוד שניים הם שלושה כדורים!", "Один плюс два. Три мяча!"),
    ),
    LEAVES(
        Scene("Maple found four leaves for me!", "מייפל מוצאת ארבעה עלים בשביל פיפ.", "Мейпл нашла для Пипа четыре листочка."),
        Scene("Whoosh! One blows away.", "הרוח מעיפה עלה אחד!", "Ветер унёс один листочек!"),
        Scene("Four minus one. Three leaves left!", "ארבע פחות אחת. נשארו שלושה עלים!", "Четыре минус один. Осталось три!"),
    ),
    PICNIC(
        Scene("Maple, let’s share these four nuts.", "פיפ ומייפל חולקים ארבעה אגוזים.", "Пип и Мейпл делят четыре ореха."),
        Scene("One each. Then one each again.", "אחד לכל אחד. ועוד אחד לכל אחד.", "Каждому по одному. И ещё по одному."),
        Scene("Two nuts each. Time for a picnic!", "שני אגוזים לכל אחד. זמן לפיקניק!", "Каждому по два ореха. Пора на пикник!"),
    );

    fun movie(language: Language) = "movies/${name.lowercase()}-${language.tag}.mp4"

    fun still(language: Language, index: Int): String {
        val art = if (this == TILES) "tiles-${language.tag}" else name.lowercase()
        return "movies/$art-$index.webp"
    }

    companion object {
        const val SCENE_MS = 3600
    }
}

// Teach the strategy with a separate example, never by acting on the child's board.
val Exercise.buddyStory: BuddyStory? get() = when (operation) {
    Kind.TRACE, Kind.COPY -> BuddyStory.PATH
    Kind.BLEND, Kind.BUILD, Kind.GAP -> BuddyStory.TILES
    Kind.STORY -> BuddyStory.KITE
    Kind.NUMBER, Kind.COUNT, Kind.QUICK, Kind.MAKE -> BuddyStory.APPLES
    Kind.MORE, Kind.FEWER -> BuddyStory.BASKETS
    Kind.ADD, Kind.BRIDGE_ADD, Kind.PART -> BuddyStory.BALLS
    Kind.SUBTRACT, Kind.BRIDGE_SUBTRACT -> BuddyStory.LEAVES
    Kind.SHARE, Kind.GROUPS -> BuddyStory.PICNIC
    else -> null
}

// On independent reviews, or when the film would give away this exact
// exercise, wait for a mistake, a hint or the child's own solution first.
val Turn.offeredStory: BuddyStory? get() {
    val story = item.buddyStory ?: return null
    if (solved || supported) return story
    if (review || choosingOperation) return null
    val sameExample = when (story) {
        BuddyStory.TILES -> item.word == item.language.text("cat", "דג", "кот")
        BuddyStory.APPLES -> item.a == 3
        BuddyStory.BASKETS -> setOf(item.a, item.b) == setOf(2, 3)
        BuddyStory.BALLS -> item.total == 3
        BuddyStory.LEAVES -> item.a == 4 && item.b == 1
        BuddyStory.PICNIC -> item.b == 2 && item.a == (if (item.kind == Kind.SHARE) 4 else 2)
        BuddyStory.PATH, BuddyStory.KITE -> false
    }
    return story.takeUnless { sameExample }
}
