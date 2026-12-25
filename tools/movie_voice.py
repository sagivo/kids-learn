"""Optional: render the spoken scenes into a scratch directory before movies.py."""
import argparse
from pathlib import Path
import re

from narration import MAIN, generate

SOURCE = (MAIN / 'kotlin/dev/littlegrove/learn/BuddyStory.kt').read_text()
SECONDS = int(re.search(r'SCENE_MS = (\d+)', SOURCE)[1]) / 1000
STORIES = dict(re.findall(r'^    ([A-Z]+)\(\n((?:        Scene.*\n)+)', SOURCE, re.M))
LANGUAGES = ('en', 'he', 'ru')


def script(language):
    for story, body in STORIES.items():
        lines = re.findall(r'Scene\("(.+?)", "(.+?)", "(.+?)"\)', body)
        assert len(lines) == 3
        for i, line in enumerate(lines):
            yield f'{story.lower()}-{language}-{i}', line[LANGUAGES.index(language)]


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('work', type=Path)
    parser.add_argument('--kokoro', type=Path)
    parser.add_argument('--vox', type=Path)
    parser.add_argument('--references', type=Path, help='guide.py work directory')
    args = parser.parse_args()
    args.work.mkdir(exist_ok=True, parents=True)
    if args.kokoro:
        generate(args.kokoro, dict(script('en')), args.work)
    if args.vox:
        from guide import load_model, render
        model = load_model(str(args.vox.resolve()))
        retakes = {'kite-he-1': 147, 'baskets-he-1': 42, 'baskets-ru-1': 147, 'apples-he-0': 42}
        for lang in ('he', 'ru'):
            for key, text in script(lang):
                dest = args.work / f'{key}.ogg'
                if not dest.exists():
                    render(model, args.references / f'{lang}_25.wav', text, retakes.get(key, 25), dest)
                    print(key, flush=True)
