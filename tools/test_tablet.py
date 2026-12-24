"""Exercise the installed app through Android's UI on a fresh API 35 Pixel Tablet AVD.

Requires adb on PATH. No root, debug build, network or access to app storage.
Use an empty disposable emulator. The two sample profiles remain for inspection.
"""

import argparse
from pathlib import Path
import re
import subprocess
from xml.etree import ElementTree


PACKAGE = "dev.littlegrove"


class Tablet:
    def __init__(self, serial, screenshots):
        if not re.fullmatch(r"emulator-\d+", serial):
            raise ValueError("Select an Android emulator by serial, e.g. emulator-5554")
        self.serial = serial
        self.screenshots = screenshots

    def adb(self, *args):
        return subprocess.check_output(["adb", "-s", self.serial, *map(str, args)], timeout=60)

    def shell(self, *args):
        return self.adb("shell", *args).decode().strip()

    def check_device(self):
        if self.shell("getprop", "ro.kernel.qemu") != "1" or self.shell("getprop", "ro.build.version.sdk") != "35":
            raise RuntimeError("Use an Android 15 (API 35) emulator")
        if self.shell("pm", "list", "packages", "-u", PACKAGE):
            raise RuntimeError("This emulator already has Pip and Maple data. Use an empty test AVD.")
        if (self.shell("wm", "size") != "Physical size: 2560x1600" or
                self.shell("wm", "density") != "Physical density: 320" or
                self.shell("settings", "get", "system", "font_scale") not in {"1.0", "null"}):
            raise RuntimeError("Use a Pixel Tablet AVD at its default size, density and text scale")

    def start(self, apk=None):
        if apk:
            result = self.adb("install", "-r", apk).decode()
            if "Success" not in result:
                raise RuntimeError(result)
        self.shell("am", "start", "-W", "-n", f"{PACKAGE}/.MainActivity")

    def stop(self):
        self.shell("am", "force-stop", PACKAGE)

    def restart(self):
        self.stop()
        self.start()

    def hierarchy(self):
        raw = self.adb("exec-out", "uiautomator", "dump", "/dev/stdout")
        xml, end, _ = raw.partition(b"</hierarchy>")
        if not end:
            raise RuntimeError(raw[:300])
        return ElementTree.fromstring(xml + end)

    @staticmethod
    def bounds(node):
        return tuple(map(int, re.findall(r"-?\d+", node.get("bounds"))))

    def view(self, *expected, save=None):
        tree = self.hierarchy()
        # Android shows its own full-screen tutorial on a newly created AVD.
        for owner in ("android", "com.android.systemui"):
            if tree.find(f".//node[@resource-id='{owner}:id/immersive_cling_title']") is not None:
                self.tap(self.bounds(tree.find(f".//node[@resource-id='{owner}:id/ok']")))
                tree = self.hierarchy()
                break
        nodes = {}
        for node in tree.iter("node"):
            if node.get("package") != PACKAGE:
                continue
            rect = self.bounds(node)
            for label in (node.get("text"), node.get("content-desc")):
                if label:
                    # In counting, the same numeral can occur on an apple and
                    # on an answer button. The answer is below the apples.
                    if label not in nodes or rect[1] >= nodes[label][1]:
                        nodes[label] = rect
        if save and self.screenshots:
            self.screenshots.mkdir(parents=True, exist_ok=True)
            (self.screenshots / f"{save}.png").write_bytes(self.adb("exec-out", "screencap", "-p"))
        missing = set(expected) - nodes.keys()
        if missing:
            raise AssertionError(f"Missing {sorted(missing)}. Visible: {list(nodes)}")
        if save:
            print(f"Checked {save}: {', '.join(expected)}", flush=True)
        return nodes

    def tap(self, rect):
        left, top, right, bottom = rect
        self.shell("input", "tap", (left + right) // 2, (top + bottom) // 2)

    def click(self, *labels):
        for label in labels:
            self.tap(self.view(label)[label])

    def stroke(self, x, y, end_x, end_y):
        self.shell("input", "swipe", x, y, end_x, end_y, 540)

    def create(self, buddy, name, age, enter="KEYCODE_ENTER"):
        self.click(buddy, "Child’s name")
        self.shell("input", "text", name)
        self.view("Child’s name", name)
        if enter:
            # Releasing Enter used to activate Back and discard the form.
            self.shell("input", "keyevent", enter)
            self.view("Child’s name", name, "Let’s play!")
        self.click(str(age), "Let’s play!")
        self.view(name, "Reading", "Math", save=f"home-{name}")

    def grownups(self):
        self.click("Grown-ups")
        keypad = self.view("For grown-ups")
        equation = next(label for label in keypad if " + " in label)
        for digit in str(sum(map(int, re.findall(r"\d+", equation)))):
            self.tap(keypad[digit])
        return self.view("Edit profile")

    def practice(self, topic):
        self.click("Save and go home")
        self.open_topic(topic, self.grownups())

    def open_topic(self, topic, page):
        # Move in small steps so a row can't pass by between two looks.
        for _ in range(8):
            if topic in page and page[topic][1] > 200 and page[topic][3] - page[topic][1] >= 30:
                self.tap(page[topic])
                return
            self.shell("input", "swipe", 1990, 1200, 1990, 700, 450)
            page = self.view()
        raise AssertionError(f"Could not reach {topic}")


def finish_a(d, capture):
    # Only two more strokes should be needed after the first diagonal.
    d.stroke(1670, 526, 1994, 1298)
    d.stroke(1478, 972, 1864, 972)
    d.click("Next", "Aa", "Next")
    d.view("Listen for a word", "Which picture is it?")
    d.click("sun")
    d.view("You heard the word!")
    d.click("Next")
    d.view("Make a pair", save=capture)
    d.click("a")


def writing_and_profiles(d):
    # Create and remove only the additional profile made in this test.
    d.click("Save and go home", "Switch profile")
    before = d.view("Mia", "Sam", "Add child")
    if "Jo" in before:
        raise AssertionError("Unexpected existing profile")
    d.tap(before["Add child"])
    d.create("Maple", "Jo", 5, enter=None)
    d.restart()
    d.click("Jo", "Reading")
    d.view("Trace A", "Start at the dot.")
    d.stroke(1670, 526, 1346, 1298)
    finish_a(d, "case-Jo")
    d.click("Next")

    def draw(rect, start, end):
        # The freehand sheet has a square drawing area centered in either orientation.
        left, top, right, bottom = rect
        unit = min(right - left, bottom - top) * .0095

        def pixel(x, y):
            return round((left + right) / 2 + (x - 50) * unit), round((top + bottom) / 2 + (y - 50) * unit)

        d.stroke(*pixel(*start), *pixel(*end))

    sheet = d.view("Write A", "Follow the pale lines.", "Write A here", "Check", "Undo", save="outline")["Write A here"]
    draw(sheet, (50, 12), (50, 88))
    d.click("Check")
    d.view("Check your lines. Add or undo one.", save="retry")
    d.click("Undo")
    draw(sheet, (50, 12), (18, 88))
    draw(sheet, (50, 12), (82, 88))
    d.view("Write A", "Check", save="two-strokes")
    d.shell("wm", "user-rotation", "lock", 1)
    sheet = d.view("Write A here", save="rotated")["Write A here"]
    draw(sheet, (31, 56), (69, 56))
    d.view("Write A", "Check", save="writing")
    d.click("Check")
    d.view("Finish", "As in apple.", save="complete-copy")
    d.click("Finish", "All done")
    d.shell("wm", "user-rotation", "lock", 0)

    d.grownups()
    d.view("Jo", "Age 5  •  Saved on this device")
    d.click("Edit profile", "Pip the fox", "6", "Save changes")
    d.view("Jo", "Age 6  •  Saved on this device")
    d.restart()
    d.view("Jo", "fox", "Sam", "Mia")
    d.click("Jo")
    d.grownups()
    d.view("Jo", "Age 6  •  Saved on this device", save="edited")
    d.click("Edit profile", "Remove profile")
    warning = "This erases Jo’s reading and math progress on this device."
    d.view(warning, "Keep profile")
    d.click("Keep profile", "Remove profile")
    d.view(warning)
    d.click("Remove")
    d.view("Mia", "Sam", "Add child")
    d.restart()
    after = d.view("Mia", "Sam", "Add child", save="restored")
    if "Jo" in after or any(before[key] != after[key] for key in ("Mia", "Sam", "Add child")):
        raise AssertionError("The original profile picker was not restored")


def exercise(device, apk, upgrade_from):
    d = device
    d.start(upgrade_from or apk)
    d.view("Pip", "Maple", save="buddies")
    # On 1.0 tap the age directly; exercise both hardware keys on 1.1.
    d.create("Pip", "Mia", 4, None if upgrade_from else "KEYCODE_ENTER")
    d.click("Reading")
    d.view("Trace A")
    d.stroke(1670, 526, 1346, 1298)
    d.view("Trace A", save="before-trace")
    d.practice("Building words")
    if not upgrade_from:
        d.view("Hear each sound", "am", save="spelling-model")
    # Version 1.0 had no example. The first word was "cat" up to 1.5.
    if "Try it" in d.view():
        d.click("Try it")
    first, *rest = "cat" if upgrade_from else "map"
    d.click(f"Place {first}")
    rack = (f"Hear {first}", *(f"Place {letter}" for letter in rest))
    old = d.view(*rack, save="before-word")
    d.practice("Counting & sets")
    d.click("Apple 2")
    d.view("Apple 1", "1", save="before-count")
    d.click("Save and go home", "Switch profile", "Add child")
    d.create("Maple", "Sam", 6, None if upgrade_from else "KEYCODE_NUMPAD_ENTER")
    d.click("Math")
    d.view("Trace 1", save="numeral")
    d.stroke(1670, 526, 1670, 1298)
    d.click("Next")
    d.view("Find one", save="before-number")
    d.stop()

    # The only change between these launches is an optional in-place update.
    d.start(apk if upgrade_from else None)
    d.view("Sam", "Mia", "Add child", save="profiles")
    d.click("Sam", "Math")
    d.view("Find one", save="after-number")
    d.click("1", "Save and go home", "Switch profile", "Mia", "Reading")
    d.view("Trace A", "Continue at the dot.", save="after-trace")
    d.click("Watch a Pip and Maple story")
    d.view("Mute", "Back to lesson", save="buddy-story")
    d.click("Back to lesson")
    d.view("Trace A", "Continue at the dot.")
    finish_a(d, "case")
    d.click("Finish")
    d.view("Time for a break", save="break")
    d.click("All done", "Reading")
    d.practice("Building words")
    new = d.view(*rack, save="after-word")
    if any(old[key] != new[key] for key in rack):
        raise AssertionError("Letter tiles changed positions after restart")
    d.click(*rack[1:])
    d.view("You built a word!", save="built")
    d.practice("Counting & sets")
    d.view("Apple 1", "1", save="after-count")
    d.click("Apple 1")
    d.view("How many?", "2", save="counting")
    d.click("2")
    d.view("2 apples", "Next")
    d.practice("Blending words")
    d.view("Join the sounds", "am", save="model")
    d.click("Try it", "Sound m", "Sound a")
    d.view("Sound p", save="blending")
    d.click("Sound p", "map")
    d.view("You read a word!")
    d.practice("Sounds in words")
    d.view("Missing sound", "Find the first sound.", save="missing")
    d.click("m")
    d.view("You found the sound!")
    d.practice("Listening for words")
    d.view("Listen for a word", "Which picture is it?", save="listening")
    d.practice("Changing a letter")
    d.view("Change a letter", "Choose the new letter.", "cap", "Hear m", save="changing")
    d.click("c")
    d.view("cap", "One letter made a new word!")
    d.practice("Tricky words")
    d.view("Learn “is”", "The orange part is tricky.", save="tricky")
    d.click("Try it", "Place i", "Place s")
    d.view("You spelled it!")
    d.practice("Little stories")
    d.shell("wm", "user-rotation", "lock", 1)
    d.view("Who can tap?", "Read along", save="story")
    d.click("Read along")
    reading = d.view("Stop", "Try later", save="reading")
    d.tap(reading["Stop"])
    d.view("Read along")
    d.click("Mute", "Save and go home", "Switch profile", "Sam", "Math")
    d.view("Turn sound on", "1 apple", "Next")
    d.shell("wm", "user-rotation", "lock", 0)
    d.click("Turn sound on")
    d.practice("Math stories")
    d.view("Pip has 1 ball.", "Add", "Take away", save="math-story")
    d.click("Add", "Add ball 1", "2")
    d.view("1 + 1 = 2", "Next")
    d.click("Next")
    d.view("2 fish swim together.", "1 swims away.")
    d.click("Take away", "Fish 2")
    d.view("Fish 2 taken away", "How many left?", save="subtract")
    d.click("1")
    d.view("2 − 1 = 1", "Next")
    d.practice("Parts of a number")
    d.click("Empty space 4", "Empty space 3")
    d.view("Tap green dots to undo.", save="extra-dot")
    d.click("Check")
    d.view("Try again. Tap green dots to undo.")
    d.click("Added dot 3", "Mute")
    d.restart()
    d.click("Sam", "Math")
    d.practice("Parts of a number")
    d.view("Turn sound on", "Added dot 4", "Empty space 3", save="resumed-frame")
    d.click("Turn sound on", "Check", "1")
    d.view("1 + 1 = 2", "Next", save="completed-frame")
    d.practice("Before & after")
    d.view("After 1", "Missing number", save="order")
    d.click("2")
    d.view("In order!")
    writing_and_profiles(d)
    print("Tablet checks passed.", flush=True)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--serial", required=True)
    parser.add_argument("--apk", type=Path, required=True)
    parser.add_argument("--upgrade-from", type=Path, help="Optional signed preview, 1.0 to 1.5")
    parser.add_argument("--screenshots", type=Path)
    args = parser.parse_args()
    for path in (args.apk, args.upgrade_from):
        if path and not path.is_file():
            parser.error(f"Missing APK: {path}")
    device = Tablet(args.serial, args.screenshots)
    device.check_device()
    rotation = device.shell("wm", "user-rotation").split()
    try:
        device.shell("wm", "user-rotation", "lock", 0)
        exercise(device, args.apk, args.upgrade_from)
    finally:
        device.shell("wm", "user-rotation", *rotation)
