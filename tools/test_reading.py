"""Exercise a multilingual profile on a fresh, English API 35 Pixel Tablet emulator."""
import argparse
from pathlib import Path
import re

from test_tablet import Tablet


class ReadingTablet(Tablet):
    def hierarchy(self):
        # Changing the system app language recreates the Activity. Android
        # sometimes reports a null root on the first dump during that change.
        try:
            return super().hierarchy()
        except RuntimeError as error:
            if "null root node" not in str(error):
                raise
            return super().hierarchy()


def practice(device, adults, topic):
    device.click(adults)
    keypad = device.view()
    equation = next(label for label in keypad if " + " in label)
    for digit in str(sum(map(int, re.findall(r"\d+", equation)))):
        device.tap(keypad[digit])
    topics = device.view()
    if topic not in topics or topics[topic][3] - topics[topic][1] < 30:
        device.shell("input", "swipe", 1220, 1410, 1220, 260, 450)
    device.click(topic)


def prepare_upgrade(device):
    device.click("Reading")
    device.view("Trace A", "Start at the dot.")
    device.stroke(1670, 526, 1346, 1298)
    device.view("Continue at the dot.")
    device.click("Save and go home", "Language", "עברית")
    device.view("קריאה באנגלית")
    device.stop()


def hebrew(device):
    device.click("קריאה")
    board = device.view("עברו על א", "עברו על א מהנקודה הצהובה", save="alef")
    left, top, right, bottom = board["עברו על א מהנקודה הצהובה"]
    u = min(right - left, bottom - top) * .0095
    x, y = (right + left) / 2, (bottom + top) / 2
    device.stroke(round(x - 26*u), round(y - 28*u), round(x + 26*u), round(y + 26*u))
    device.view("המשיכו מהנקודה.")
    device.click("שמירה וחזרה הביתה")
    practice(device, "למבוגרים", "בניית מילים")
    device.click("ננסה")
    device.click("הנחת ד")
    device.view("הנחת ג", save="fish-partial")
    device.click("שמירה וחזרה הביתה")


def russian(device, upgraded):
    device.click("שפה", "Русский", "Чтение")
    device.view("Обведи А", "Начни с точки.", save="cyrillic")
    device.click("Сохранить и вернуться домой")
    practice(device, "Взрослым", "Составляем слова")
    device.click("Попробовать", "Поставить к", "Поставить о", "Поставить т")
    device.view("Слово готово!", "кот", save="cat")
    device.click("Сохранить и вернуться домой")
    practice(device, "Взрослым", "Короткие рассказы")
    device.view("Вот", "дом.", "Там", "кот.", "Кто в доме?", save="russian-story")
    device.click("Читаем вместе", "Сохранить и вернуться домой", "Язык", "English", "Reading")
    device.view("Trace A", "Continue at the dot." if upgraded else "Start at the dot.")


def resume(device):
    device.click("Save and go home", "Language", "עברית")
    device.restart()
    device.click("Alex", "קריאה")
    device.view("עברו על א", "המשיכו מהנקודה.")
    device.click("שמירה וחזרה הביתה")
    practice(device, "למבוגרים", "בניית מילים")
    device.click("הנחת ג")
    device.view("דָּג", "הרכבתם מילה!", save="fish")
    device.click("שמירה וחזרה הביתה")
    practice(device, "למבוגרים", "סיפורים קצרים")
    device.view("דָּג", "בַּיָּם.", "כֶּלֶב", "בַּגַּן.", "מי בים?", save="hebrew-story")
    # The answer pictures share the words' accessibility labels. Compare
    # the printed text nodes themselves when checking reading direction.
    page = {node.get("text"): device.bounds(node) for node in device.hierarchy().iter("node")}
    assert page["דָּג"][0] > page["בַּיָּם."][0]
    assert page["כֶּלֶב"][0] > page["בַּגַּן."][0]
    device.click("נקרא יחד")
    device.view("עצירה")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--serial", required=True)
    parser.add_argument("--apk", type=Path, required=True)
    parser.add_argument("--upgrade-from", type=Path, help="Optional 1.4 preview signed with the same key")
    parser.add_argument("--screenshots", type=Path)
    args = parser.parse_args()
    tablet = ReadingTablet(args.serial, args.screenshots)
    tablet.check_device()
    tablet.start(args.upgrade_from or args.apk)
    tablet.view("Pip")
    tablet.create("Pip", "Alex", 5)
    if args.upgrade_from:
        prepare_upgrade(tablet)
        tablet.start(args.apk)
        tablet.click("Alex")
    else:
        tablet.click("Language", "עברית")
    hebrew(tablet)
    russian(tablet, bool(args.upgrade_from))
    resume(tablet)
