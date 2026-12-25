package dev.littlegrove.learn

/** Language of the interface, guide and reading trail. */
enum class Language(val tag: String, val nativeName: String) {
    EN("en", "English"), HE("he", "עברית"), RU("ru", "Русский");

    companion object {
        fun from(code: String?): Language? = when (code) {
            "he", "iw" -> HE
            "ru" -> RU
            "en" -> EN
            else -> null
        }
    }

    fun text(en: String, he: String, ru: String) = when (this) {
        EN -> en
        HE -> he
        RU -> ru
    }

    // Isolate expressions embedded in Hebrew, including operators and missing digits.
    fun formula(value: String) = if (this == HE) "\u2066$value\u2069" else value

    val language get() = text("Language", "שפה", "Язык")
    val system get() = text("Device language", "שפת המכשיר", "Язык устройства")
    val back get() = text("Back", "חזרה", "Назад")
    val mute get() = text("Mute", "השתקה", "Выключить звук")
    val unmute get() = text("Turn sound on", "הפעלת צליל", "Включить звук")
    val buddyPrompt get() = text("Pick your buddy!", "עם מי נלמד?", "Выбери друга!")
    val who get() = text("Who’s learning?", "מי לומד היום?", "Кто учится?")
    val addChild get() = text("Add child", "הוספת ילד", "Добавить")
    val editProfile get() = text("Edit profile", "עריכת פרופיל", "Изменить профиль")
    val removeProfile get() = text("Remove profile", "מחיקת פרופיל", "Удалить профиль")
    val yourName get() = text("Your name", "איך קוראים לך?", "Как тебя зовут?")
    val childName get() = text("Child’s name", "שם הילד או הילדה", "Имя ребёнка")
    val nameHint get() = text("First name or nickname", "שם פרטי או כינוי", "Имя или прозвище")
    val agePrompt get() = text("How old are you?", "מה הגיל שלך?", "Сколько тебе лет?")
    val saving get() = text("Saving…", "שומרים…", "Сохранение…")
    val letsPlay get() = text("Let’s play!", "בואו נשחק!", "Играть!")
    val saveChanges get() = text("Save changes", "שמירת שינויים", "Сохранить")
    val yourBuddy get() = text("Your buddy", "החבר שלך", "Твой друг")
    val confirmRemoval get() = text("Remove this profile?", "למחוק את הפרופיל?", "Удалить этот профиль?")
    fun removalWarning(name: String) = text(
        "This erases $name’s reading and math progress on this device.",
        "כל ההתקדמות של \u2068$name\u2069 בקריאה ובחשבון תימחק מהמכשיר הזה.",
        "Весь прогресс в чтении и математике в профиле «$name» будет удалён с этого устройства.",
    )
    val keep get() = text("Keep profile", "שמירת הפרופיל", "Оставить")
    val remove get() = text("Remove", "מחיקה", "Удалить")
    val saveError get() = text("Couldn’t save on this device", "השמירה במכשיר נכשלה", "Не удалось сохранить данные")
    val storageHelp get() = text(
        "Ask a grown-up to check the available storage, then try again.",
        "כדאי לבקש ממבוגר לבדוק אם יש מקום פנוי במכשיר ואז לנסות שוב.",
        "Попроси взрослого проверить, есть ли свободное место на устройстве, и попробуй ещё раз.",
    )
    val ok get() = text("OK", "אישור", "Понятно")
    fun name(buddy: Buddy) = when (buddy) {
        Buddy.Pip -> text(buddy.name, "פיפ", "Пип")
        Buddy.Maple -> text(buddy.name, "מייפל", "Мейпл")
    }
    fun animal(buddy: Buddy) = when (buddy) {
        Buddy.Pip -> text(buddy.animal, "שועל", "лисёнок")
        Buddy.Maple -> text(buddy.animal, "דובה", "медвежонок")
    }
    fun describe(buddy: Buddy) = text("${buddy.name} the ${buddy.animal}", "${name(buddy)} ה${animal(buddy)}", "${animal(buddy)} ${name(buddy)}")
    fun greet(buddy: Buddy) = text("Hi, I’m ${buddy.name}!", "שלום, אני ${name(buddy)}!", "Привет, я ${name(buddy)}!")

    val switchProfile get() = text("Switch profile", "החלפת פרופיל", "Сменить профиль")
    val adults get() = text("Grown-ups", "למבוגרים", "Взрослым")
    val hearBuddy get() = text("Hear your buddy", "לשמוע את החבר", "Послушать друга")
    val explore get() = text("Let’s explore!", "מה נלמד היום?", "Что изучим?")
    fun progress(n: Int, total: Int) = text("$n of $total", "$n מתוך $total", "$n из $total")
    fun step(n: Int, total: Int) = text("Step $n of $total", "שלב $n מתוך $total", "Шаг $n из $total")
    fun resume(n: Int, total: Int) = text("Continue • $n of $total", "ממשיכים • $n מתוך $total", "Продолжить • $n из $total")
    val letters get() = text("Letters", "אותיות", "Буквы")
    val numbers get() = text("Numbers", "מספרים", "Числа")
    val soundsWords get() = text("Sounds & words", "צלילים ומילים", "Звуки и слова")
    val countAdd get() = text("Count & add", "ספירה וחיבור", "Счёт и сложение")
    val readingSummary get() = text("Letters, sounds & words", "אותיות, צלילים ומילים", "Буквы, звуки и слова")
    val mathSummary get() = text("Numbers & counting", "מספרים וספירה", "Числа и счёт")
    fun title(trail: Trail) = when (trail) {
        Trail.READING -> text(trail.title, "קריאה", "Чтение")
        Trail.MATH -> text(trail.title, "חשבון", "Математика")
    }
    fun title(topic: Topic) = when (topic) {
        Topic.LISTENING -> text(topic.title, "מקשיבים למילים", "Слушаем слова")
        Topic.LETTERS -> text(topic.title, "כתיבת אותיות", "Пишем буквы")
        Topic.CASES -> text(topic.title, "אותיות סופיות", "Большие и маленькие буквы")
        Topic.SOUNDS -> text(topic.title, "אותיות וצלילים", "Буквы и звуки")
        Topic.WORDS -> text(topic.title, "קריאת מילים", "Читаем слова")
        Topic.SEGMENTING -> text(topic.title, "אותיות במילים", "Буквы в словах")
        Topic.SPELLING -> text(topic.title, "בניית מילים", "Составляем слова")
        Topic.CHANGING -> text(topic.title, "מחליפים אות", "Меняем букву")
        Topic.TRICKY -> text(topic.title, "מילים מיוחדות", "Особые слова")
        Topic.STORIES -> text(topic.title, "סיפורים קצרים", "Короткие рассказы")
        Topic.NUMERALS -> text(topic.title, "כתיבת מספרים", "Пишем числа")
        Topic.COUNTING -> text(topic.title, "ספירה וקבוצות", "Счёт и группы")
        Topic.ORDER -> text(topic.title, "לפני ואחרי", "До и после")
        Topic.COMPARING -> text(topic.title, "יותר ופחות", "Больше и меньше")
        Topic.ADDITION -> text(topic.title, "חיבור", "Сложение")
        Topic.SUBTRACTION -> text(topic.title, "חיסור", "Вычитание")
        Topic.PARTS -> text(topic.title, "חלקי המספר", "Состав числа")
        Topic.PROBLEMS -> text(topic.title, "סיפורי חשבון", "Задачи в историях")
        Topic.TENS -> text(topic.title, "עשר ועוד", "Десять и ещё")
        Topic.BRIDGING -> text(topic.title, "מעבר לעשר", "Переход через десяток")
        Topic.GROUPS -> text(topic.title, "קבוצות שוות", "Равные группы")
        Topic.SHARING -> text(topic.title, "חלוקה שווה", "Делим поровну")
    }

    val gate get() = text("For grown-ups", "למבוגרים", "Для взрослых")
    val enterAnswer get() = text("Enter the answer.", "הקלידו את התשובה.", "Введите ответ.")
    val clear get() = text("Clear", "ניקוי", "Очистить")
    val backToLearning get() = text("Back to learning", "חזרה ללמידה", "Вернуться к занятиям")
    fun age(years: Int) = text("Age $years  •  Saved on this device", "גיל $years  •  נשמר במכשיר הזה", "Возраст: $years  •  Сохранено на устройстве")
    val progressHelp get() = text(
        "Counts show activities finished at least once on the first try without a hint. Tap a skill to practice together. Each lesson keeps its place.",
        "המספרים מציינים כמה פעילויות הושלמו לפחות פעם אחת בניסיון הראשון וללא רמז. לחצו על נושא כדי לתרגל יחד. המיקום בכל שיעור נשמר.",
        "Здесь указано, сколько заданий удалось выполнить хотя бы раз с первой попытки без подсказки. Выберите тему, чтобы позаниматься вместе. Место в каждом уроке сохраняется.",
    )
    val researchLink get() = text(
        "Research behind the lessons · Opens in your browser",
        "המחקר שמאחורי השיעורים · נפתח בדפדפן באנגלית",
        "Исследования в основе уроков · Откроется в браузере на английском языке",
    )
    val emailSupport get() = text("Email support", "פנייה לתמיכה בדוא״ל", "Написать в поддержку")
    val emailUnavailable get() = text(
        "Couldn’t open an email app. Use the address above.",
        "לא ניתן לפתוח אפליקציית דוא״ל. אפשר להשתמש בכתובת שלמעלה.",
        "Не удалось открыть почту. Используйте адрес выше.",
    )
    val privacyLink get() = text(
        "Privacy policy · Opens in your browser",
        "מדיניות פרטיות · נפתח בדפדפן באנגלית",
        "Политика конфиденциальности · Откроется в браузере на английском языке",
    )
    val termsLink get() = text(
        "Terms of use · Opens in your browser",
        "תנאי שימוש · נפתח בדפדפן באנגלית",
        "Условия использования · Откроется в браузере на английском языке",
    )
    val browserUnavailable get() = text(
        "Couldn’t open the browser. Visit:",
        "לא ניתן לפתוח את הדפדפן. הכתובת היא:",
        "Не удалось открыть браузер. Адрес страницы:",
    )
    val guideHelp get() = text(
        "The guide uses prerecorded synthetic speech. Try the sounds and stories together. Drawing checks are approximate; use Show me or Try later if needed.",
        "ההדרכה בעברית הוקלטה מראש בקול שנוצר בבינה מלאכותית. קראו יחד מימין לשמאל. בדיקת הכתיבה משוערת. אפשר לבחור ב״הדגמה״ או ב״אחר כך״.",
        "Подсказки на русском заранее озвучены с помощью ИИ. Слушайте звуки и рассказы вместе. Проверка письма приблизительная. Можно нажать «Покажи» или «Позже».",
    )
    val bookTitle get() = text("Share a real book", "קראו יחד ספר", "Почитайте вместе книгу")
    val bookHelp get() = text(
        "This app practices letters and words. Stories and conversation build the language your child will read. Pick any book. Ask an open question, such as “What’s happening here?” Repeat the answer and add a word or two. Then ask your child to say the longer sentence, or link it to something you’ve done together.",
        "האפליקציה מתרגלת אותיות ומילים. סיפורים ושיחה מעשירים את השפה שהילד או הילדה יפגשו בקריאה. בחרו ספר ושאלו שאלה פתוחה, למשל: ״מה קורה כאן?״ חזרו על התשובה והוסיפו מילה או שתיים. בקשו לומר את המשפט הארוך יותר, או קשרו אותו למשהו שעשיתם יחד.",
        "Приложение тренирует буквы и слова. Истории и разговоры развивают речь, которую ребёнок потом встретит в книгах. Возьмите любую книгу и задайте открытый вопрос: «Что здесь происходит?» Повторите ответ, добавив одно-два слова. Попросите сказать фразу целиком или вспомните похожий случай из жизни.",
    )
    val reduceMotion get() = text("Reduce motion", "הפחתת תנועה", "Меньше анимации")
    val next get() = text("Next", "הבא", "Дальше")
    val inProgress get() = text("In progress", "בתהליך", "В процессе")
    fun practice(label: String) = text("Practice $label", "תרגול: $label", "Потренироваться: $label")
    val continueActivity get() = text("Continue activity", "המשך הפעילות", "Продолжить задание")
    val tryActivity get() = text("Try this activity", "ננסה את הפעילות", "Попробовать задание")
    val continuePractice get() = text("Continue practice", "המשך התרגול", "Продолжить тренировку")

    val tryAgain get() = text("Try again", "נסו שוב", "Попробуй ещё раз")
    val hearDirections get() = text("Hear directions", "שמיעת ההוראות", "Послушать задание")
    val hearWord get() = text("Hear the word", "שמיעת המילה", "Послушать слово")
    fun soundOf(value: Any) = text("Sound $value", "הצליל של $value", "Звук $value")
    fun hear(value: Any) = text("Hear $value", "שמיעת $value", "Послушать $value")
    val check get() = text("Check", "בדיקה", "Проверить")
    val breakTime get() = text("Time for a break", "זמן להפסקה", "Пора отдохнуть")
    val restWords get() = text("Tell someone a story about this picture.", "ספרו למישהו סיפור על התמונה הזאת.", "Расскажи кому-нибудь историю об этой картинке.")
    val restMath get() = text("Find two spoons. Add one more. How many now?", "מצאו שתי כפות. הוסיפו עוד אחת. כמה יש עכשיו?", "Найди две ложки. Добавь ещё одну. Сколько теперь?")
}
