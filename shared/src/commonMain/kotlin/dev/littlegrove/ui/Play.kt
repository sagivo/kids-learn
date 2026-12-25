package dev.littlegrove.ui

import androidx.compose.runtime.*
import dev.littlegrove.GroveModel
import dev.littlegrove.HintSource
import dev.littlegrove.UsageAction
import dev.littlegrove.Page
import dev.littlegrove.Voice
import dev.littlegrove.learn.*

data class Cue(val title: String, val instruction: String, val audio: List<String>)

/** A single lesson turn. Only momentary feedback is kept outside the saved session. */
class Play(
    private val model: GroveModel,
    val voice: Voice,
    val page: Page.Lesson,
    private val initial: Turn,
    val age: Int,
    val lang: Language,
) {
    val turn get() = model.current?.progress(page.trail, page.lang)?.active(page.focused)?.turn ?: initial
    val item = initial.item
    val options = initial.options()
    val tiles = initial.tiles()
    private val writingWasDeferred = item.kind in listOf(Kind.TRACE, Kind.COPY) &&
        model.current?.progress(page.trail, page.lang)?.records?.filterKeys { it.startsWith("TRACE:") || it.startsWith("COPY:") }
            ?.values?.maxByOrNull { it.last }?.lastSupport == Support.LATER
    val solved get() = turn.solved
    val offerLater get() = writingWasDeferred || turn.hints > 0 || turn.misses >= 2
    val showAnswer get() = !solved && (turn.hints >= (if (voice.enabled) 2 else 1) ||
        turn.misses >= 2 && (item.kind == Kind.SOUND || item.kind == Kind.MATCH))
    val copying get() = turn.freehand
    val copyStrokes get() = model.copyStrokes
    val abstractMath get() = turn.abstractMath
    val picked get() = turn.picked
    val sounded get() = turn.letterCount
    val soundOnly get() = item.kind == Kind.SOUND && turn.review && turn.level > 1 &&
        !turn.supported && voice.enabled && !solved
    val listeningSmoothly get() = !solved && turn.level < 2 && !turn.supported && item.smoothClips.isNotEmpty()
    var wrong by mutableStateOf<String?>(null)
        private set
    internal val correction get() = wrong?.let { turn.correction(it, lang) }
    var readingWord by mutableIntStateOf(-1)
        private set
    val blending get() = turn.blending
    val counting get() = turn.counting

    private val value = item.value
    private val small = value.lowercase()
    private val storyClips get() = item.story.words.map(::wordClip)
    private val sounds get() = if (item.kind == Kind.BLEND) item.blendClips else item.symbols.map(item::letterClip)
    // Hear the word stretched at first. A later turn gives separate sounds to join.
    private val listenClips get() = if (listeningSmoothly) item.smoothClips else item.listenClips
    private val stepClips get() = item.steps.map { "n$it" }
    private val question get() = when {
        item.operation == Kind.ADD -> "total"
        item.kind == Kind.PROBLEM -> "story_left"
        else -> "left"
    }

    private fun calculation(): Cue {
        val story = item.kind == Kind.PROBLEM
        val plus = item.operation == Kind.ADD
        val prefix = if (story) listOf("problem_$value") else
            listOf("n${item.a}", if (plus) "plus" else "minus", "n${item.b}")
        if (turn.choosingOperation) return Cue(
            lang.text("Math story", "סיפור חשבון", "Задача"),
            lang.text("Add or take away?", "להוסיף או להוריד?", "Прибавить или убрать?"), prefix + "operation",
        )
        if (counting) {
            val left = item.b - picked.size
            val model = !story && !turn.review && picked.isEmpty() && item.b == 1 &&
                ((plus && item.a == 1) || (!plus && item.a == 2))
            if (plus) return Cue(
                lang.text("Add $left", "הוסיפו $left", "Добавь $left"),
                lang.text("Tap to join the groups.", "לחצו כדי לחבר את הקבוצות.", "Нажимай, чтобы соединить группы."),
                prefix + if (model) listOf("add_model", "join_touch") else listOf("join_touch"),
            )
            val clip = if (story) "remove_$left" else "take_$left"
            val direction = when {
                model -> prefix + "remove_model" + clip
                story || picked.isEmpty() -> prefix + clip
                else -> listOf(clip)
            }
            return Cue(lang.text("Take away $left", "הורידו $left", "Убери $left"),
                lang.text("Tap to take away.", "לחצו כדי להוריד.", "Нажимай, чтобы убрать."), direction)
        }
        return Cue(
            if (plus) lang.text("How many in all?", "כמה בסך הכול?", "Сколько всего?")
            else lang.text("How many left?", "כמה נשארו?", "Сколько осталось?"),
            lang.tapNumber, prefix + question,
        )
    }

    private fun teachSound(): List<String> {
        if (lang != Language.EN) {
            val clips = listOf("name_$small", wordClip(item.example))
            return if (value == "Ъ" || value == "Ь") clips + item.exampleQuestion else clips
        }
        return value.soundIntroduction() + "word_${item.example}"
    }

    private fun soundCue(): List<String> {
        if (lang != Language.EN) return listOf(item.exampleQuestion, wordClip(item.example))
        val question = when (value) {
            "Q" -> "qu"
            in digraphs -> "letters_sound"
            else -> "sound"
        }
        return if (soundOnly) listOf(question, soundClip(small))
        else listOf(question, soundClip(small), "word_${item.example}")
    }

    val cue: Cue get() {
        if (solved) return success()
        if (turn.modeling) {
            val arrow = lang.text("Tap the white arrow.", "לחצו על החץ הלבן.", "Нажми на белую стрелку.")
            turn.wordExample?.let {
                val title = if (item.kind == Kind.BLEND) lang.text("Join the sounds", "חברו אותיות", "Соедини буквы")
                    else lang.text("Hear each sound", "נפרק לאותיות", "Послушай буквы")
                return Cue(title, arrow, listOf(it.prompt))
            }
            if (item.kind == Kind.HEART) return Cue("Learn “$value”", "The orange part is tricky.", listOf("tricky"))
            val audio = if (item.kind == Kind.NUMBER) listOf("meet_$value") else teachSound()
            val name = if (value in digraphs) small else value
            return Cue(lang.text("Meet $name", "הכירו את $value", "Знакомься: $value"), arrow, audio + "try_it")
        }
        return when (item.kind) {
            Kind.TRACE, Kind.COPY -> when {
                copying && wrong != null -> Cue(lang.write(value), lang.text("Check your lines. Add or undo one.", "בדקו את הקווים. אפשר להוסיף או לבטל קו.", "Проверь линии. Добавь или отмени линию."), listOf("fix_lines"))
                turn.showOutline -> Cue(lang.write(value), lang.text("Follow the pale lines.", "עברו על הקווים הבהירים.", "Проведи по светлым линиям."), listOf("write_$small"))
                copying -> Cue(lang.write(value), lang.text("Try it on your own.", "נסו בעצמכם.", "Попробуй без подсказки."), listOf("write_$small", "copy"))
                turn.trace != null -> Cue(lang.trace(value), lang.text("Continue at the dot.", "המשיכו מהנקודה.", "Продолжи от точки."), listOf("trace_$small", "resume"))
                else -> Cue(lang.trace(value), lang.text("Start at the dot.", "התחילו מהנקודה.", "Начни с точки."), listOf("trace_$small", "dot"))
            }
            Kind.MATCH -> Cue(lang.text("Make a pair", "מצאו זוג", "Найди пару"), lang.text("Find the little letter.", "מצאו את האות הסופית.", "Найди маленькую букву."), listOf("match", "name_${item.pairStart.lowercase()}"))
            Kind.HEAR -> Cue(
                lang.text("Listen for a word", "הקשיבו למילה", "Послушай слово"),
                when {
                    voice.enabled -> lang.text("Which picture is it?", "איזו תמונה מתחילה כך?", "Что начинается так?")
                    // With the guide muted, someone can say the printed sounds.
                    else -> lang.text("Ask a grown-up to say the sounds.", "בקשו ממבוגר לומר את ההתחלה.", "Попроси взрослого прочитать начало слова.")
                },
                listOf("hear"),
            )
            Kind.SOUND -> Cue(
                if (value in digraphs) "Which letters?" else lang.text("Which letter?", "איזו אות?", "Какая буква?"),
                when {
                    lang != Language.EN -> item.exampleInstruction
                    value == "Q" -> lang.text("Which goes with u?", "מה מתאים ל־u?", "Какая идёт вместе с u?")
                    soundOnly -> lang.text("Listen to the sound.", "הקשיבו לצליל.", "Послушай звук.")
                    value == "X" -> lang.foxEnd
                    value == "CK" -> lang.findSound(2)
                    else -> lang.findSound(0)
                },
                soundCue(),
            )
            Kind.BLEND -> when {
                blending -> Cue(lang.text("Sound it out", "נקרא יחד", "Читаем по частям"), lang.text("Tap each letter.", "לחצו מימין לשמאל.", "Нажимай слева направо."), listOf("blend"))
                turn.review -> Cue(lang.text("Read the word", "קראו את המילה", "Прочитай слово"), lang.choosePicture, listOf("read_word"))
                else -> Cue(lang.text("Blend it!", "חברו צלילים!", "Соедини звуки!"), lang.choosePicture, listOf("together"))
            }
            Kind.GAP -> Cue(lang.text("Missing sound", "איזו אות חסרה?", "Какой буквы нет?"),
                if (lang == Language.EN) lang.findSound(item.gapPosition) else lang.findLetter(item.gapPosition),
                listOf("gap_${item.gapPosition}", wordClip(item.word)))
            Kind.SWAP -> Cue(
                // Printing the new word here would let the child copy it.
                lang.text("Change a letter", "החליפו אות", "Замени букву"),
                if (turn.locating) lang.text("Tap the letter to change.", "לחצו על האות שצריך להחליף.", "Нажми на букву, которую надо заменить.")
                else lang.text("Choose the new letter.", "בחרו את האות החדשה.", "Выбери новую букву."),
                listOf("this_says", wordClip(item.from), "swap", wordClip(item.word)) + if (turn.locating) listOf("swap_find") else emptyList(),
            )
            Kind.HEART -> Cue("Spell the word", "Tap or slide the letters.", listOf("spell", "word_$value", "tiles"))
            Kind.BUILD -> Cue(lang.text("Build a word", "הרכיבו מילה", "Составь слово"), lang.text("Tap or slide the letters.", "לחצו על האותיות או גררו אותן למעלה.", "Нажимай на буквы или тяни их вверх."), listOf("build", "word_$value", "tiles"))
            Kind.STORY -> Cue(lang.text("Read with me", "נקרא יחד", "Читаем вместе"), lang.question(value), listOf("read_story", "ask_$value"))
            Kind.NUMBER -> Cue(lang.findNumber(item.a), lang.tapNumber, listOf("find_$value"))
            Kind.COUNT, Kind.QUICK -> when {
                counting -> Cue(lang.text("Let’s count", "בואו נספור", "Считаем"), lang.text("Tap each apple once.", "לחצו פעם אחת על כל תפוח.", "Нажми на каждое яблоко один раз."), listOf("count"))
                item.kind == Kind.QUICK && picked.isEmpty() -> Cue(lang.howMany, lang.text("Look at the apples.", "הסתכלו על התפוחים.", "Посмотри на яблоки."), listOf("how_many"))
                else -> Cue(lang.howMany, lang.tapNumber, listOf("how_many"))
            }
            Kind.MAKE -> if (picked.size > item.a) Cue(lang.pick(value), lang.text("Tap to put some back.", "לחצו כדי להחזיר כמה תפוחים.", "Нажми, чтобы вернуть лишние."), listOf("make_$value", "put_back"))
                else Cue(lang.pick(value), lang.text("Tap apples, then check.", "בחרו תפוחים ולחצו על בדיקה.", "Выбери яблоки и нажми «Проверить»."), listOf("make_$value", "check"))
            Kind.AFTER -> Cue(lang.text("After ${item.a}", "אחרי ${item.a}", "После ${item.a}"), lang.text("What comes next?", "מה בא אחר כך?", "Что идёт дальше?"), listOf("after_${item.a}"))
            Kind.BEFORE -> Cue(lang.text("Before ${item.a}", "לפני ${item.a}", "Перед ${item.a}"), lang.text("What comes just before?", "מה בא ממש לפני?", "Что идёт прямо перед ним?"), listOf("before_${item.a}"))
            Kind.PART -> when {
                !turn.composing -> Cue(lang.text("How many more?", "כמה הוספתם?", "Сколько добавили?"), lang.text("Count the green dots.", "ספרו את הנקודות הירוקות.", "Сосчитай зелёные точки."), listOf("added"))
                picked.size > item.b -> Cue(lang.make(item.total), lang.text("Tap green dots to undo.", "לחצו על נקודות ירוקות כדי להסיר אותן.", "Нажми на лишние зелёные точки."), listOf("too_many"))
                picked.size == item.b -> Cue(lang.make(item.total), lang.text("Ready? Tap Check.", "מוכנים? לחצו על בדיקה.", "Готово? Нажми «Проверить»."), listOf("check_now"))
                else -> Cue(
                    lang.make(item.total), lang.text("Tap empty spaces.", "לחצו על משבצות ריקות.", "Нажимай на пустые клетки."), listOf("start_at", "n${item.a}", "fill_${item.total}", "check"),
                )
            }
            Kind.MORE -> Cue(lang.text("Which has more?", "איפה יש יותר?", "Где больше?"), lang.chooseGroup, listOf("more"))
            Kind.FEWER -> Cue(lang.text("Which has fewer?", "איפה יש פחות?", "Где меньше?"), lang.chooseGroup, listOf("fewer"))
            Kind.ADD, Kind.SUBTRACT, Kind.PROBLEM -> calculation()
            Kind.TENS, Kind.BRIDGE_ADD, Kind.BRIDGE_SUBTRACT, Kind.GROUPS, Kind.SHARE -> extendedCue()
        }
    }

    private fun extendedCue(): Cue {
        val title = lang.title(item.topic)
        val total = lang.text("How many in all?", "כמה בסך הכול?", "Сколько всего?")
        if (abstractMath) return Cue(title, lang.tapNumber, item.mathPrompt())
        return when (item.kind) {
            Kind.TENS -> Cue(total, lang.text("Start at ten. Count on.", "התחילו מעשר וספרו הלאה.", "Считай дальше от десяти."), item.mathPrompt())
            Kind.BRIDGE_ADD -> Cue(total, lang.text("Make ten first.", "השלימו קודם לעשר.", "Сначала собери десяток."), item.mathPrompt())
            Kind.BRIDGE_SUBTRACT -> Cue(lang.text("How many left?", "כמה נשארו?", "Сколько осталось?"),
                lang.text("Go back to ten first.", "חזרו קודם לעשר.", "Сначала вернись к десяти."), item.mathPrompt())
            Kind.GROUPS -> if (counting) Cue(title,
                lang.text("Tap each group once.", "לחצו פעם אחת על כל קבוצה.", "Нажми на каждую группу один раз."), listOf("join_touch"))
                else Cue(total, lang.tapNumber, item.mathPrompt())
            else -> if (counting) Cue(title,
                lang.text("Give one to each group.", "תנו אחת לכל קבוצה.", "Дай каждой группе по одной точке."), listOf("need_more"))
                else Cue(lang.text("How many each?", "כמה בכל קבוצה?", "Сколько в каждой?"), lang.tapNumber, item.mathPrompt())
        }
    }

    private fun success(): Cue = when (item.kind) {
        Kind.TRACE, Kind.COPY, Kind.SOUND, Kind.MATCH -> when (item.topic.trail) {
            Trail.READING -> Cue(
                item.forms,
                if (value == "X") lang.foxEnd else lang.text("As in ${item.example}.", "כמו במילה ${lang.printWord(item.example)}.", "Как в слове «${item.example}»."),
                teachSound(),
            )
            Trail.MATH -> Cue(lang.text("You wrote $value!", "כתבתם $value!", "Получилось $value!"), lang.number(item.a).replaceFirstChar { it.uppercase() }, listOf("wrote", "n$value"))
        }
        Kind.HEAR -> Cue(item.printedWord, lang.text("You heard the word!", "זיהיתם את המילה!", "Слово угадано!"), item.listenClips + wordClip(item.word))
        Kind.SWAP -> Cue(item.printedWord, lang.text("One letter made a new word!", "אות אחת יצרה מילה חדשה!", "Одна буква — и новое слово!"), sounds + wordClip(item.word))
        Kind.HEART -> Cue(item.printedWord, "You spelled it!", listOf("word_$value"))
        Kind.BLEND -> Cue(item.printedWord, lang.text("You read a word!", "קראתם מילה!", "Слово прочитано!"), listOf("word_$value"))
        Kind.GAP -> Cue(item.printedWord, lang.text("You found the sound!", "מצאתם את האות!", "Буква найдена!"), sounds + "word_${item.word}")
        Kind.BUILD -> Cue(item.printedWord, lang.text("You built a word!", "הרכבתם מילה!", "Слово готово!"), listOf("word_$value"))
        Kind.STORY -> Cue(lang.correct, lang.printWord(item.story.answer).replaceFirstChar { it.uppercase() }, listOf("yes", "story_$value"))
        Kind.BEFORE, Kind.AFTER -> Cue(item.result.toString(), lang.text("In order!", "לפי הסדר!", "Всё по порядку!"), stepClips)
        Kind.ADD, Kind.SUBTRACT, Kind.PART, Kind.PROBLEM -> {
            val add = item.operation != Kind.SUBTRACT
            val result = if (item.kind == Kind.PART) item.total else item.result
            Cue(
                lang.formula("${item.a} ${if (add) "+" else "−"} ${item.b} = $result"),
                if (add) lang.text("Altogether!", "בסך הכול!", "Вот сколько всего!") else lang.text("That’s what’s left.", "זה מה שנשאר.", "Вот сколько осталось."),
                listOf("n${item.a}", if (add) "plus" else "minus", "n${item.b}", "equals", "n$result"),
            )
        }
        Kind.TENS, Kind.BRIDGE_ADD, Kind.BRIDGE_SUBTRACT, Kind.GROUPS, Kind.SHARE -> Cue(
            lang.formula("${item.equation} = ${item.result}"),
            lang.number(item.result).replaceFirstChar { it.uppercase() }, item.mathSuccess(),
        )
        Kind.MORE, Kind.FEWER -> {
            val other = item.a + item.b - item.result
            val more = item.kind == Kind.MORE
            Cue(
                lang.apples(item.result),
                if (more) lang.text("More than $other.", "יותר מ־$other.", "Больше, чем $other.")
                else lang.text("Fewer than $other.", "פחות מ־$other.", "Меньше, чем $other."),
                listOf("n${item.result}", if (more) "more_than" else "less_than", "n$other"),
            )
        }
        else -> Cue(
            lang.apples(item.a), lang.correct,
            if (item.a == 0) listOf("empty") else listOf("yes", "n$value"),
        )
    }

    fun replay() {
        val example = turn.wordExample
        when {
            example != null -> voice.follow(example.clips, then = example.finish + "try_it", before = listOf(example.prompt))
            solved && item.kind == Kind.HEAR -> voice.follow(item.listenClips, listOf(wordClip(item.word)))
            item.kind == Kind.HEAR -> voice.follow(listenClips, before = listOf("hear"))
            turn.modeling && item.kind == Kind.HEART ->
                voice.follow(sounds, then = listOf("word_$value", "try_it"), before = listOf("tricky", "word_$value"))
            else -> voice.say(cue.audio)
        }
    }

    fun tryIt() {
        if (!turn.modeling) return
        model.tryIt()
        replay()
    }

    fun help() {
        if (solved) return
        wrong = null
        readingWord = -1
        if (copying) copyStrokes.clear()
        model.hint()
        model.usage.hint(HintSource.SHOW_ME)
        val clips = when (item.kind) {
            Kind.TRACE, Kind.COPY -> listOf("watch")
            Kind.MATCH -> listOf("pair", "name_$small", "word_${item.example}")
            Kind.SOUND -> if (showAnswer || value == "Q" || lang != Language.EN) teachSound()
                else listOf(when (value) { "X" -> "last_sound"; "CK" -> "end_sound"; else -> "start_sound" }, "word_${item.example}", soundClip(small))
            Kind.HEAR -> if (showAnswer) listOf(wordClip(value)) else listOf("hear") + listenClips
            Kind.BLEND -> item.smoothClips + if (showAnswer) "word_$value" else "together"
            Kind.GAP -> listOf("word_${item.word}")
            Kind.SWAP -> listOf("swap", wordClip(item.word))
            Kind.BUILD -> listOf("word_$value", "next_tile", item.letterClip(item.symbols[sounded]))
            Kind.HEART -> listOf("word_$value", item.letterClip(item.symbols[sounded]))
            Kind.STORY -> listOf("ask_$value")
            Kind.NUMBER, Kind.COUNT, Kind.QUICK -> when {
                item.a == 0 -> listOf("empty")
                counting -> listOf("count_hint")
                else -> (1..item.a).map { "n$it" }
            }
            Kind.TENS, Kind.BRIDGE_ADD, Kind.BRIDGE_SUBTRACT, Kind.GROUPS, Kind.SHARE ->
                if (counting) cue.audio else item.mathPrompt(hint = true)
            Kind.MAKE -> when {
                picked.size > item.a -> listOf("make_$value", "put_back")
                item.a == 0 -> listOf("none")
                else -> listOf("make_$value", "tap_again")
            }
            Kind.MORE, Kind.FEWER -> listOf(if (item.kind == Kind.MORE) "more_help" else "fewer_help") + cue.audio
            Kind.BEFORE, Kind.AFTER -> emptyList()
            Kind.PART -> when {
                !turn.composing -> listOf("added")
                picked.size > item.b -> listOf("too_many")
                picked.size == item.b -> listOf("check_now")
                else -> listOf("fill_hint", "fill_${item.total}")
            }
            Kind.ADD, Kind.SUBTRACT, Kind.PROBLEM -> when {
                turn.choosingOperation -> listOf(if (item.operation == Kind.ADD) "more_join" else "some_leave")
                counting -> calculation().audio
                item.result == 0 -> listOf("nothing_left")
                else -> listOf("count_objects")
            }
        }
        val prompt = if (showAnswer && options.isNotEmpty() && !counting && !turn.composing) clips + "look" else clips
        when (item.kind) {
            Kind.STORY -> voice.follow(storyClips, prompt)
            Kind.GAP, Kind.BLEND -> voice.follow(sounds, prompt)
            Kind.SWAP -> voice.follow(item.fromLetters.map { item.letterClip(it.filter(Char::isLetter)) }, prompt)
            Kind.HEAR -> voice.follow(item.listenClips, prompt)
            Kind.BEFORE, Kind.AFTER -> voice.follow(stepClips, prompt)
            else -> voice.say(prompt)
        }
        if (turn.hints == 2) voice.append("clock")
    }

    fun letter(index: Int) {
        if (!blending || index > sounded) return
        val next = index == sounded
        if (next) model.soundLetter()
        voice.readingPart(sounds[index], follows = next && index > 0)
        if (index == sounds.lastIndex) {
            item.smoothClips.forEach { voice.append(it) }
            voice.append(if (lang == Language.EN) "together" else "read_word")
        }
    }

    fun hearLetters() {
        if (solved) return replay()
        if (!voice.enabled || item.kind != Kind.BLEND) return
        if (turn.hints == 0) model.hint()
        model.usage.hint(HintSource.LETTER_SOUNDS)
        voice.follow(sounds, item.smoothClips)
    }

    fun locate(index: Int) {
        if (!turn.locating) return
        model.locate(index)
        if (turn.locating || turn.misses > 0) {
            wrong = ""
            voice.say("this_says", wordClip(item.from), "swap", wordClip(item.word))
            offerHelp()
        } else {
            wrong = null
            voice.say("gap_${item.gapPosition}", wordClip(item.word))
        }
    }

    fun place(letter: String) {
        if (solved || letter !in tiles || letter in item.symbols.take(sounded)) return
        val previous = sounded
        model.placeLetter(letter)
        if (sounded == previous) {
            wrong = letter
            voice.say(item.letterClip(letter), "listen", "word_$value")
            offerHelp()
        } else {
            wrong = null
            voice.readingPart(item.letterClip(letter), follows = previous > 0)
            if (solved) voice.append("word_$value")
        }
    }

    fun word(index: Int, word: String) {
        if (voice.enabled && !solved) {
            model.usage.hint(HintSource.WORD_AUDIO)
            if (turn.hints == 0) model.hint()
        }
        readingWord = index
        voice.say(wordClip(word))
    }

    fun readAlong() {
        if (!voice.enabled) return
        model.usage.action(UsageAction.READ_ALONG)
        if (!solved) {
            model.usage.hint(HintSource.READ_ALONG)
            if (turn.hints == 0) model.hint()
        }
        readingWord = -1
        voice.follow(storyClips, if (solved) emptyList() else listOf("ask_$value"))
    }

    fun chooseOperation(choice: Kind) {
        if (!turn.choosingOperation) return
        model.chooseOperation(choice)
        if (turn.choosingOperation) {
            wrong = choice.name
            voice.say("problem_$value", "operation")
            offerHelp()
        } else {
            wrong = null
            voice.say(calculation().audio.last())
        }
    }

    fun checkPart() {
        if (!turn.composing) return
        model.checkPart()
        if (turn.composing) {
            wrong = "${picked.size}"
            voice.say(if (picked.size < item.b) "need_more" else "too_many")
            offerHelp()
        } else {
            wrong = null
            voice.say("added")
        }
    }

    fun pick(index: Int) {
        if (solved) return
        val before = picked
        model.pick(index)
        if (picked == before) return
        wrong = null
        when (item.operation) {
            Kind.COUNT, Kind.QUICK, Kind.ADD, Kind.SUBTRACT -> {
                if (before.isEmpty()) voice.stop()
                val count = if (item.operation == Kind.ADD) item.a + picked.size else picked.size
                voice.append("n$count")
                if (!counting) voice.append(if (item.kind == Kind.COUNT || item.kind == Kind.QUICK) "how_many" else question)
            }
            Kind.GROUPS, Kind.SHARE -> {
                if (!counting) replay()
                else if (item.kind == Kind.GROUPS) voice.say("n${item.b}")
                else voice.say("n${picked.size}")
            }
            Kind.MAKE -> voice.say("n${picked.size}")
            Kind.PART -> voice.say("n${item.a + picked.size}")
            else -> Unit
        }
    }

    fun answer(option: String) {
        if (!turn.canAnswer) return
        if (option == turn.answer) correct()
        else if (item.kind == Kind.MAKE) retry(option, if (picked.size < item.a) "pick_more" else "put_back")
        else retry(option)
    }

    fun retry(choice: String = "", audio: String? = null) {
        if (solved) return
        wrong = choice
        model.miss()
        when {
            audio != null -> voice.say(audio)
            turn.blending || turn.counting -> replay()
            else -> voice.say(correction?.audio ?: listOf("try"))
        }
        offerHelp()
    }

    private fun offerHelp() {
        if (turn.misses == 2) voice.append(if (turn.hints == 0) "bulb" else "clock")
    }

    fun resetFeedback() { wrong = null }
    fun trace(position: TracePosition?) {
        val stroke = turn.trace?.stroke ?: 0
        model.trace(position)
        if (position != null && position.stroke > stroke && (!turn.review || turn.supported)) voice.say("new_dot")
    }

    fun correct() {
        if (solved) return
        wrong = null
        model.solve()
        when (item.kind) {
            Kind.GAP, Kind.SWAP -> voice.follow(sounds, listOf("word_${item.word}"))
            Kind.HEAR -> replay()
            Kind.AFTER, Kind.BEFORE -> voice.follow(stepClips)
            else -> voice.say(success().audio)
        }
    }

    fun later() = model.advance(deferred = true)
    fun next() = model.advance()
}
