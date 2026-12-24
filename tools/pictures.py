"""Download the vocabulary pictures (Apache-2.0). Run only to refresh art."""
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path
import subprocess


objects = {
    "apple": "🍎", "ball": "⚽", "cat": "🐈", "dog": "🐕", "egg": "🥚", "fish": "🐟",
    "goat": "🐐", "hat": "🎩", "insect": "🐞", "juice": "🧃", "kite": "🪁", "leaf": "🍃",
    "moon": "🌙", "nest": "🪺", "octopus": "🐙", "pig": "🐖", "queen": "👸", "rabbit": "🐇",
    "sun": "☀", "turtle": "🐢", "umbrella": "☂", "violin": "🎻", "web": "🕸", "fox": "🦊",
    "yo_yo": "🪀", "zebra": "🦓", "bat": "🦇", "cab": "🚕", "cap": "🧢", "map": "🗺",
    "ant": "🐜", "pin": "🧷", "pot": "🍲", "bag": "👜", "log": "🪵", "leg": "🦵", "pen": "🖊",
    "hen": "🐔", "bed": "🛏", "rat": "🐀", "cup": "☕", "bus": "🚌", "bug": "🐛", "nut": "🥜",
    "box": "📦", "van": "🚐", "jet": "✈",
}
dest = Path(__file__).resolve().parents[1] / "app/src/main/res/drawable-nodpi"
dest.mkdir(exist_ok=True)


def download(name):
    url = f"https://raw.githubusercontent.com/googlefonts/noto-emoji/main/2D/png/512/emoji_u{ord(objects[name]):x}.png"
    file = dest / f"pic_{name}.png"
    if not file.exists():
        subprocess.run(["curl", "-fsSL", "--retry", "2", url, "-o", str(file)], check=True)


if __name__ == "__main__":
    with ThreadPoolExecutor(6) as pool:
        list(pool.map(download, objects))
