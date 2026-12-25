"""Extract native reading recordings from the same word lists used by Android."""
from pathlib import Path
import re


def reading_lines(lang):
    source = (Path(__file__).resolve().parents[1] /
              "shared/src/commonMain/kotlin/dev/littlegrove/learn/Primers.kt").read_text()
    content = source.split(f"Language.{lang.upper()}, \"")[1].split(") }")[0]
    if lang == "he":
        names = dict(zip("אבגדהוזחטיכלמנסעפצקרשת", "אלף בית גימל דלת היי ואו זין חית טית יוד כף למד מם נון סמך עין פה צדי קוף ריש שין תו".split(), strict=True))
        for c, name in zip("ךםןףץ", "כף מם נון פה צדי".split(), strict=True):
            names[c] = name + " סופית"
        prompts = {
            "home": "מה נלמד היום? קריאה או חשבון?",
            "game_home": "מה נלמד היום? קריאה, חשבון או משחק חשיבה?",
            "blend": "לחצו מימין לשמאל. נקרא את המילה בהדרגה.",
            "join_sounds": "הקשיבו לשמות האותיות ואחר כך למילה.",
            "split_sounds": "נקשיב למילה ונפרק אותה לאותיות.",
            "next_tile": "חפשו את האות הבאה.",
            "match": "מצאו את האות הסופית שמתאימה לאות הזאת.",
            "pair": "בסוף המילה כותבים את האות כך.",
            "initial": "באיזו אות מתחילה המילה?",
            "ending": "באיזו אות מסתיימת המילה?",
            "gap_0": "איזו אות ראשונה במילה?",
            "gap_1": "איזו אות באמצע המילה?",
            "gap_2": "איזו אות אחרונה במילה?",
            "hear": "הקשיבו להתחלה. איזו מילה מתחילה כך?",
            "this_says": "כאן כתוב:",
            "swap": "החליפו אות אחת כדי לקבל את המילה:",
            "swap_find": "לחצו על האות שצריך להחליף.",
            "word_אב": "אָב",
        }
    else:
        names = dict(zip("абвгдеёжзийклмнопрстуфхцчшщъыьэюя",
                         "а бэ вэ гэ дэ е ё жэ зэ и и-краткое ка эль эм эн о пэ эр эс тэ у эф ха цэ чэ ша ща твёрдый-знак ы мягкий-знак э ю я".split(), strict=True))
        prompts = {
            "home": "Что будем изучать? Чтение или математику?",
            "game_home": "Что выберем? Чтение, математику или игру на логику?",
            "blend": "Нажимай слева направо. Прочитаем слово по частям.",
            "join_sounds": "Послушай названия букв, а потом целое слово.",
            "split_sounds": "Послушай слово, а потом названия букв.",
            "next_tile": "Найди следующую букву.",
            "match": "Найди маленькую букву, которая подходит к большой букве",
            "pair": "Посмотри на пару. Обе буквы называются",
            "initial": "С какой буквы начинается слово?",
            "ending": "На какую букву заканчивается слово?",
            "inside": "Какая буква в середине слова?",
            "hard": "Между буквами эс и ё стоит твёрдый знак. Он разделяет их.",
            "soft": "Мягкий знак смягчает согласный перед ним.",
            "gap_0": "Какая буква первая в слове?",
            "gap_1": "Какая буква в середине слова?",
            "gap_2": "Какая буква последняя в слове?",
            "hear": "Послушай начало. Какое слово так начинается?",
            "this_says": "Здесь написано:",
            "swap": "Замени одну букву, чтобы получилось слово:",
            "swap_find": "Какую букву надо заменить?",
            "word_от": "от",
        }
    for c, name in names.items():
        prompts[f"name_{c}"] = name.replace("-", " ")
    for text, _, gap in re.findall(r'ReaderWord\("([^"]+)", "(\w+)"(?:, (\d))?\)', content):
        word = "".join(c for c in text if c.isalpha())
        prompts[f"word_{word}"] = text
        if gap:
            if lang == "he":
                # The speech model reads Hebrew vowel points as extra letters.
                # Use an explicit open syllable for the first reading step.
                prefix = dict(zip("דג גמל לב כלב גן ים אף עץ צב מלך נר הר פרח רגל ירח עט קן עז דגל גזר".split(),
                                  "dah gah leh keh gah yah ah eh tsah meh neh hah peh reh yah eh keh eh deh geh".split(), strict=True))[word]
            else:
                prefix = word[:2]
            prompts[f"part_{word}"] = prefix
    for key, first, second, question in re.findall(r'"(\w+)" to Story\("([^"]+)", "([^"]+)", "([^"]+)"', content):
        passage = f"{first} {second}"
        prompts[f"story_{key}"] = passage
        prompts[f"ask_{key}"] = question
        for token in passage.lower().replace(".", "").split():
            word = "".join(c for c in token if c.isalpha())
            prompts.setdefault(f"word_{word}", token)
    if lang == "he":
        prompts = {key: re.sub("[\u0591-\u05c7]", "", text).replace("ציר", "צייר")
                   .replace("השלחן", "השולחן").replace("בשמים", "בשמיים") for key, text in prompts.items()}
    # ASCII paths survive both macOS filename normalization and APK packaging.
    return {re.sub(r"[א-תа-яё]", lambda m: str(ord(m[0])), key): text for key, text in prompts.items()}
