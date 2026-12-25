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
    "camel": "🐪", "heart": "❤", "garden": "🏡", "sea": "🌊", "nose": "👃",
    "tree": "🌳", "king": "🤴", "candle": "🕯", "mountain": "⛰", "flower": "🌼",
    "flag": "🚩", "carrot": "🥕", "rose": "🌹", "ring": "💍", "house": "🏠",
    "poppy": "🌺", "crab": "🦀", "onion": "🧅", "cheese": "🧀", "whale": "🐳",
    "balloon": "🎈", "mouth": "👄", "melon": "🍉", "banana": "🍌",
    "wolf": "🐺", "mushroom": "🍄", "pine": "🌲", "hedgehog": "🦔", "needle": "🪡",
    "yogurt": "🥣", "cake": "🎂", "duck": "🦆", "bread": "🍞", "brush": "🪥",
    "camera": "🎥", "horse": "🐎", "screen": "🖥",
    "ship": "🚢", "sheep": "🐑", "sock": "🧦", "rock": "🪨", "lock": "🔒", "chick": "🐤",
    "thumb": "👍", "bath": "🛁", "frog": "🐸", "drum": "🥁", "sled": "🛷", "plug": "🔌",
    "hand": "✋", "milk": "🥛", "gift": "🎁",
}
dest = Path(__file__).resolve().parents[1] / "shared/src/commonMain/composeResources/drawable"
dest.mkdir(exist_ok=True)


def download(name):
    url = f"https://raw.githubusercontent.com/googlefonts/noto-emoji/main/2D/png/512/emoji_u{ord(objects[name]):x}.png"
    file = dest / f"pic_{name}.png"
    if not file.exists():
        subprocess.run(["curl", "-fsSL", "--retry", "2", url, "-o", str(file)], check=True)


if __name__ == "__main__":
    with ThreadPoolExecutor(6) as pool:
        list(pool.map(download, objects))
    # A small group of trees distinguishes лес from the single ель.
    from PIL import Image
    tree = Image.open(dest / "pic_pine.png").convert("RGBA")
    forest = Image.new("RGBA", (512, 512))
    for x, y, size in [(-42, 34, 325), (229, 34, 325), (60, 117, 392)]:
        forest.alpha_composite(tree.resize((size, size), Image.Resampling.LANCZOS), (x, y))
    forest.save(dest / "pic_forest.png")
    # The emoji is a pair. Keep one so that the picture says "sock", not "socks".
    pair = Image.open(dest / "pic_sock.png").convert("RGBA")
    todo = {(x, y) for x in range(512) for y in range(512) if pair.getpixel((x, y))[3] > 20}
    first = max(todo, key=lambda at: -at[0])
    sock, edge = {first}, [first]
    todo.discard(first)
    while edge:
        x, y = edge.pop()
        for at in ((x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)):
            if at in todo:
                todo.discard(at)
                sock.add(at)
                edge.append(at)
    if todo:
        single = Image.new("RGBA", (512, 512))
        for at in sock:
            single.putpixel(at, pair.getpixel(at))
        single = single.crop(single.getbbox())
        size = 470 / max(single.size)
        single = single.resize((round(single.width * size), round(single.height * size)), Image.Resampling.LANCZOS)
        square = Image.new("RGBA", (512, 512))
        square.alpha_composite(single, ((512 - single.width) // 2, (512 - single.height) // 2))
        square.save(dest / "pic_sock.png")
