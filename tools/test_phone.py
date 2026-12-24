"""Phone regression test on a disposable, English Android 15+ phone AVD.

Uses only the installed UI and adb. Run once per empty emulator. Leave the
profiles for inspection and restore the original rotation and input settings.
"""

import argparse
from pathlib import Path
import re

from test_tablet import PACKAGE, Tablet


class Phone(Tablet):
    def check_device(self):
        if self.shell("getprop", "ro.kernel.qemu") != "1" or int(self.shell("getprop", "ro.build.version.sdk")) < 35:
            raise RuntimeError("Use a disposable Android 15+ phone emulator")
        if self.shell("pm", "list", "packages", "-u", PACKAGE):
            raise RuntimeError("Use an empty test AVD without Pip and Maple data")
        self.width, self.height = map(int, self.shell("wm", "size").split()[-1].split("x"))
        self.density = int(self.shell("wm", "density").split()[-1]) / 160
        if not (320 <= self.width / self.density < 480 and self.height / self.density >= 568):
            raise RuntimeError("Use a portrait phone, e.g. Pixel 10 or a 320 × 568 dp compact phone")
        self.targets = 0

    def rotate(self, rotation):
        self.shell("wm", "user-rotation", "lock", rotation)
        # Android 15 can restore the old rotation when a font-scale
        # configuration change finishes. Check the display before swiping.
        if self.hierarchy().get("rotation") != str(rotation):
            self.shell("wm", "user-rotation", "lock", rotation)
            if self.hierarchy().get("rotation") != str(rotation):
                raise AssertionError(f"Display did not rotate to {rotation}")

    def hierarchy(self):
        tree = super().hierarchy()
        nodes = [n for n in tree.iter("node") if n.get("package") == PACKAGE]
        if any(n.get("content-desc") == "Save and go home" for n in nodes):
            for n in nodes:
                if n.get("clickable") == "true" and n.get("enabled") == "true":
                    x, y, right, bottom = self.bounds(n)
                    if min(right - x, bottom - y) < round(48 * self.density) - 1:
                        raise AssertionError(f"Lesson target under 48 dp: {n.attrib}")
                    self.targets += 1
        return tree

    def enter_name(self, name):
        self.click("Child’s name")
        self.shell("input", "text", name)
        form = self.view("Child’s name", name, save=f"keyboard-{name}")
        _, top, _, bottom = form["Child’s name"]
        windows = self.shell("dumpsys", "window", "displays")
        ime = re.search(r"type=ime frame=\[\d+,(\d+)\].*?visible=true", windows)
        if not ime or bottom > int(ime[1]) or bottom - top < round(48 * self.density):
            raise AssertionError("Expected a fully visible name field above the on-screen keyboard")
        self.shell("input", "keyevent", "KEYCODE_ENTER")

    def line(self, rect, start, end):
        x, y, right, bottom = rect
        side = min(right - x, bottom - y)
        if side < 195 * self.density:
            raise AssertionError(f"Too little writing space: {side / self.density:.1f} dp")

        def pixel(u, v):
            return (round((x + right) / 2 + (u - 50) * side * .0095),
                    round((y + bottom) / 2 + (v - 50) * side * .0095))

        self.stroke(*pixel(*start), *pixel(*end))

    def practice(self, topic):
        # Scroll the parent page in portrait, including when an earlier card
        # occupies most of the screen. Avoid tapping a partially visible row.
        self.rotate(0)
        self.click("Save and go home")
        parent = self.grownups()
        x = self.width // 2
        for _ in range(12):
            if topic in parent and parent[topic][1] > 85 * self.density and parent[topic][3] < self.height:
                self.tap(parent[topic])
                return
            self.shell("input", "swipe", x, int(self.height * .86), x, int(self.height * .4), 500)
            parent = self.view()
        raise AssertionError(f"Could not reach {topic}")


def exercise(d, apk, previous):
    d.rotate(0)
    d.start(previous or apk)
    d.view("Pip", "Maple", save="buddies")
    d.click("Pip")
    d.enter_name("Mia")
    d.click("5", "Let’s play!")
    d.view("Mia", "Reading", "Math", save="home")
    d.click("Reading")
    key = "Trace A from the yellow dot"
    sheet = d.view(key, save="trace")[key]
    d.line(sheet, (50, 12), (18, 88))
    d.view("Continue at the dot.", save="partial")
    d.stop()
    d.start(apk if previous else None)
    d.click("Mia", "Reading")
    d.rotate(1)
    sheet = d.view(key, "Continue at the dot.", save="landscape")[key]
    d.line(sheet, (50, 12), (82, 88))
    d.line(sheet, (31, 56), (69, 56))
    d.click("Next", "Aa", "Next", "sun", "Next")
    d.rotate(3)
    d.view("Make a pair", save="reverse")
    d.click("a", "Next")
    key = "Write A here"
    sheet = d.view(key, "Follow the pale lines.", "Check", "Undo", save="outline")[key]
    d.line(sheet, (50, 12), (18, 88))
    d.line(sheet, (50, 12), (82, 88))
    d.rotate(0)
    sheet = d.view(key, save="rotated")[key]
    d.line(sheet, (31, 56), (69, 56))
    d.click("Check", "Finish", "All done", "Switch profile", "Add child")
    d.rotate(1)
    d.shell("settings", "put", "system", "font_scale", "2.0")
    d.click("Maple")
    d.enter_name("Sam")
    d.click("4", "Let’s play!")
    d.view("Reading", "Math", save="large-home")
    d.grownups()
    d.click("Edit profile")
    d.view("Sam", "Save changes", "Pip the fox", save="edit")
    d.click("Remove profile")
    d.view("This erases Sam’s reading and math progress on this device.", "Keep profile", save="warning")
    d.click("Keep profile", "Pip the fox", "Save changes", "Back to learning", "Math")
    key = "Trace 1 from the yellow dot"
    sheet = d.view(key, save="numeral")[key]
    d.line(sheet, (50, 12), (50, 88))
    d.click("Next", "1")
    d.view("1 apple", "Next")
    d.shell("settings", "put", "system", "font_scale", "1.0")
    d.view("1 apple", "Next")
    d.practice("Counting & sets")
    d.click("Apple 2")
    d.rotate(1)
    d.click("Apple 1", "2")
    d.view("2 apples", "Next", save="counting")
    d.practice("Math stories")
    d.view("Pip has 1 ball.", "Add", "Take away", save="math-story")
    d.click("Add", "Add ball 1", "2")
    d.view("1 + 1 = 2", "Next")
    d.practice("Building words")
    d.click("Try it", "Place m")
    d.rotate(1)
    d.view("Hear m", "Place a", "Place p", save="spelling")
    d.click("Place a", "Place p")
    d.view("You built a word!")
    d.practice("Changing a letter")
    d.view("Change a letter", "cap", save="changing")
    d.rotate(1)
    d.click("c")
    d.view("One letter made a new word!")
    d.practice("Little stories")
    d.view("Who can tap?", "Read along", save="story")
    d.rotate(1)
    d.click("Read along")
    d.view("Stop", "Try later", save="reading")
    d.restart()
    d.view("Mia", "Sam", "fox", save="profiles")
    assert sum(node.get("content-desc") == "fox" for node in d.hierarchy().iter("node")) == 2
    print(f"Phone checks passed, including {d.targets} enabled lesson target measurements.")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--serial", required=True)
    parser.add_argument("--apk", type=Path, required=True)
    parser.add_argument("--upgrade-from", type=Path, help="Optional signed 1.1 preview")
    parser.add_argument("--screenshots", type=Path)
    args = parser.parse_args()
    for path in (args.apk, args.upgrade_from):
        if path and not path.is_file():
            parser.error(f"Missing APK: {path}")
    phone = Phone(args.serial, args.screenshots)
    phone.check_device()
    rotation = phone.shell("wm", "user-rotation").split()
    keys = [("system", "font_scale"), ("secure", "show_ime_with_hard_keyboard")]
    settings = {k: phone.shell("settings", "get", *k) for k in keys}
    try:
        phone.shell("settings", "put", *keys[0], "1.0")
        phone.shell("settings", "put", *keys[1], "1")
        exercise(phone, args.apk, args.upgrade_from)
    finally:
        for key, value in settings.items():
            if value == "null":
                phone.shell("settings", "delete", *key)
            else:
                phone.shell("settings", "put", *key, value)
        phone.shell("wm", "user-rotation", *rotation)
