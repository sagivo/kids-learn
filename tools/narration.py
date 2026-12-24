"""Optional authoring tool. The APK includes the audio and never runs a TTS model.

Pass a directory containing Kokoro-82M config.json (kokoro.json), community
onnx/model.onnx (kokoro.onnx) and voices/af_heart.bin. See docs/ASSETS.md.
"""
import json
import os
from pathlib import Path
import re
import sys

MAIN = Path(__file__).resolve().parents[1] / "app/src/main"
lines = {
    "buddy": "Pick a buddy to learn with you!",
    "who": "Who's learning today?",
    "home": "What shall we explore? Reading, or math?",
    "game_home": "What shall we explore? Reading, math, or a thinking game?",
    "game_pick": "Choose a thinking game.",
    "game_memory": "Turn over two cards. Can you find all the pairs?",
    "game_puzzle": "Tap two pieces to swap them. Make the picture match.",
    "game_pattern": "Look for what repeats. Which picture comes next?",
    "game_shape": "Find the same shape.",
    "game_count": "Find the same number of shapes.",
    "game_break": "Time for a break. Let's put the screen away.",
    "game_socks": "Can you find two socks that match?",
    "game_draw": "Draw a picture on paper. Ask a grown-up to make it into a puzzle.",
    "game_clap": "Try a pattern with your hands. Clap, tap, clap, tap.",
    "game_sort": "Sort some toys by size. Now sort them by color.",
    "ollie": "Hi, I'm Ollie! What's your name?",
    "pip": "Hi, I'm Pip! What's your name?",
    "clover": "Hi, I'm Clover! What's your name?",
    "maple": "Hi, I'm Maple! What's your name?",
    "dot": "Start at the dot. Follow the path with your finger.",
    "new_dot": "Find the new dot.",
    "watch": "Watch the dot. Then try it yourself.",
    "try_it": "Tap the white arrow to try it yourself.",
    "resume": "Start at the dot, and keep going.",
    "copy": "Use your finger to write it. Tap the check mark when you're done.",
    "fix_lines": "Check your lines. You can add a line, or tap undo to take one back.",
    "sound": "Which letter makes this sound?",
    "match": "Find the little letter that goes with capital...",
    "pair": "Look at the pair. Both letters are...",
    "gap_0": "Which letter makes the first sound in...",
    "gap_1": "Which letter makes the middle sound in...",
    "gap_2": "Which letter makes the last sound in...",
    "qu": "Which letter goes with U to make this sound?",
    "qu_pair": "Q and U together can say...",
    "start_sound": "Listen to the first sound in...",
    "last_sound": "Listen to the last two sounds in...",
    "middle": "Listen to the sounds in...",
    "says": "can say...",
    "blend": "Tap the letters from left to right. Say each sound.",
    "join_sounds": "Listen. I'll put two sounds together to read a word.",
    "split_sounds": "Listen to the word. I'll say each sound and show its letter.",
    "word_at": "{ˈæt}.",
    "listen_for": "Listen for...",
    "picture_a": "That picture shows a...",
    "together": "Put the sounds together. Which picture matches?",
    "build": "Let's build the word...",
    "tiles": "Tap the letters in order, or slide them up.",
    "next_tile": "Find the letter for this sound.",
    "bulb": "Want a hint? Tap the light bulb.",
    "clock": "You can tap the clock to try this one later.",
    "pick_more": "Try picking more apples. Then check again.",
    "put_back": "Tap some of the apples you picked to put them back.",
    "read_word": "Read the word. Which picture matches?",
    "read_story": "Read this little story.",
    "count": "Tap each apple once. Count out loud with me!",
    "chose": "You chose...",
    "any_apples": "Look again. Can you see any apples?",
    "last_number": "Look at the last number you counted. That tells you how many.",
    "one_forward": "Count one step forward.",
    "one_back": "Count one step back.",
    "how_many": "How many apples are there?",
    "total": "How many are there altogether?",
    "left": "How many apples are left?",
    "more": "Which group has more apples?",
    "fewer": "Which group has fewer apples?",
    "more_help": "More means a bigger number. Count both groups.",
    "fewer_help": "Fewer means a smaller number. Count both groups.",
    "more_than": "is more than",
    "less_than": "is less than",
    "compare": "Count the apples in each group.",
    "join": "Put the groups together.",
    "add_model": "Plus means we put the groups together.",
    "remove_model": "Minus means we take some away.",
    "nothing_left": "There are none left. That's zero.",
    "join_touch": "Tap each extra one to put the groups together.",
    "story_left": "How many are left?",
    "operation": "Do we add, or take away?",
    "more_join": "More join the group. We add.",
    "some_leave": "Some leave the group. We take away.",
    "count_objects": "Count the ones in the group, one at a time.",
    "check_left": "Look again. Count only the ones that are left.",
    "start_at": "Start with...",
    "fill_hint": "The orange dots stay. Tap an empty space to add a green dot.",
    "need_more": "Try adding some more dots.",
    "too_many": "That is too many. Tap a green dot to take it back.",
    "added": "How many did you add? Count just the green dots.",
    "take": "Take away...",
    "plus": "plus",
    "minus": "minus",
    "equals": "equals",
    "empty": "There are no apples here. That's zero.",
    "none": "Pick no apples. Just tap the check mark.",
    "check": "Then tap the check mark.",
    "check_now": "Ready? Tap the check mark.",
    "count_hint": "Count one apple at a time.",
    "tap_again": "Tap an apple again to put it back.",
    "look": "Look for this one.",
    "listen": "Let's listen again.",
    "try": "Let's try that again.",
    "later": "We can try that one another time.",
    "yes": "That's it!",
    "wrote": "You wrote it!",
    "rest_letters": "Time for a break. Can you write this letter in the air?",
    "rest_words": "Time for a break. Tell someone a story about this picture!",
    "rest_numbers": "Time for a break. Can you show this number with your fingers?",
    "rest_math": "Time for a break. Find two spoons. Add one more. How many now?",
}

# Use spoken letter names for naming. Isolated sounds are separate CC0 clips.
names = "ˈA bˈi sˈi dˈi ˈi ˈɛf ʤˈi ˈAʧ ˈI ʤˈA kˈA ˈɛl ˈɛm ˈɛn ˈO pˈi kjˈu ˈɑɹ ˈɛs tˈi jˈu vˈi dˈʌbəljˌu ˈɛks wˈI zˈi".split()
numbers = "zero one two three four five six seven eight nine ten".split()
for i, name in enumerate(names):
    c = chr(97 + i)
    lines[f"name_{c}"] = f"{{{name}}}."
    lines[f"trace_{c}"] = f"Trace the letter {{{name}}}."
    lines[f"write_{c}"] = f"Try writing the letter {{{name}}}."
for i, number in enumerate(numbers):
    lines[f"n{i}"] = f"{number.capitalize()}."
    lines[f"trace_{i}"] = f"Trace the number {number}."
    lines[f"write_{i}"] = f"Try writing the number {number}."
    lines[f"find_{i}"] = f"Find the number {number}."
    lines[f"meet_{i}"] = "This is zero. There are no apples." if i == 0 else (
        f"This is {number}. {number.capitalize()} apple{'s' if i != 1 else ''}."
    )
    lines[f"make_{i}"] = f"Pick {number} apple{'s' if i != 1 else ''}."
    lines[f"take_{i}"] = f"Tap {number} apple{'s' if i != 1 else ''} to take {'them' if i != 1 else 'it'} away."
    if i < 10:
        lines[f"after_{i}"] = f"What number comes right after {number}?"
    if i > 0:
        lines[f"before_{i}"] = f"What number comes just before {number}?"
        lines[f"remove_{i}"] = f"Tap {number} to take {'them' if i != 1 else 'it'} away."
    if i >= 2:
        lines[f"fill_{i}"] = f"Tap empty spaces to make {number}."

math_book = (MAIN / "java/dev/littlegrove/learn/NumberStories.kt").read_text()
for key, first, second in re.findall(
    r'"(\w+)" to NumberStory\("\w+", \d+, Kind\.\w+, \d+, "([^"]+)", "([^"]+)"\)', math_book
):
    lines[f"problem_{key}"] = re.sub(r"\d+", lambda m: numbers[int(m[0])], f"{first} {second}")

book = (MAIN / "java/dev/littlegrove/learn/Curriculum.kt").read_text()
words = set(re.findall(r'"([a-z-]+)"', book.split("val examples")[1].split("@Serializable")[0]))
for key, first, second, question in re.findall(r'"(\w+)" to Story\("(.+?)", "(.+?)", "(.+?)",', book):
    lines[f"story_{key}"] = f"{first} {second}"
    lines[f"ask_{key}"] = question
    words.update(re.findall(r"\w+", f"{first} {second}".lower()))
for word in words:
    lines[f"word_{word}"] = f"{word.capitalize()}."
lines["word_a"] = "{ə}."


def generate(folder):
    import espeakng_loader
    import numpy as np
    import onnxruntime as ort
    import soundfile
    from phonemizer.backend import EspeakBackend
    from phonemizer.backend.espeak.wrapper import EspeakWrapper

    os.environ["ESPEAK_DATA_PATH"] = espeakng_loader.get_data_path()
    EspeakWrapper.set_library(espeakng_loader.get_library_path())
    engine = EspeakBackend(language="en-us", preserve_punctuation=True, with_stress=True)
    options = ort.SessionOptions()
    options.intra_op_num_threads = 4
    session = ort.InferenceSession(folder / "kokoro.onnx", options, providers=["CPUExecutionProvider"])
    vocab = json.loads((folder / "kokoro.json").read_text())["vocab"]
    speaker = np.fromfile(folder / "af_heart.bin", dtype=np.float32).reshape(-1, 1, 256)
    for key, text in sorted(lines.items()):
        dest = MAIN / f"assets/voice/{key}.ogg"
        if dest.exists():
            continue
        if "{" in text:
            prefix, _, suffix = text.partition("{")
            ipa = (engine.phonemize([prefix], strip=True)[0] + " " if prefix else "") + suffix.replace("}", "")
        else:
            ipa = engine.phonemize([text], strip=True)[0]
        for raw, rep in {
            "tʃ": "ʧ", "dʒ": "ʤ", "eɪ": "A", "aɪ": "I", "oʊ": "O", "ɜː": "ɜɹ",
            "əʊ": "O", "ɚɹ": "ɚ", "r": "ɹ", "ː": "", "ɐ": "ə", "-": " ",
        }.items():
            ipa = ipa.replace(raw, rep)
        ids = [vocab[i] for i in ipa]
        audio = session.run(None, dict(
            input_ids=np.array([[0, *ids, 0]], dtype=np.int64),
            style=speaker[len(ids)],
            speed=np.array([0.88 if len(ids) > 10 else 0.82], dtype=np.float32),
        ))[0].ravel()
        # Leave room for the release of quiet final consonants.
        active = np.flatnonzero(abs(audio) > 0.003)
        audio = audio[max(0, active[0] - 1100):active[-1] + 2850]
        audio *= min(0.92 / np.max(np.abs(audio)), 0.091 / np.sqrt(np.mean(audio ** 2)))
        soundfile.write(dest, audio, 24000, format="OGG", subtype="VORBIS")
        print(key, ipa, round(len(audio) / 24000, 2))


if __name__ == "__main__":
    generate(Path(sys.argv[1]))
