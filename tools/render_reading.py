"""Render new Hebrew and Russian lesson audio using the guide voices."""
import argparse
from pathlib import Path

from guide import ASSETS, DESIGNS, load_model, render
from primer import reading_lines


def retakes(lang):
    # Pronunciation cues for the multilingual renderer only. These select the
    # vowel in unpointed homographs such as פה (peh here) and מפה (map).
    if lang == "ru":
        return {f"name_{ord(c)}": (t, 141) for c, t in zip("бтуэ", ("бэ", "тэ", "у", "э"), strict=True)}
    result = {}
    for kind, words, spellings, seed in [
        ("name", "גדהוזחכספתךםןףץ",
         "гимель далет хэй вав заин хэт каф самэх пэй тав каф-софит мэм-софит нун-софит пэй-софит цади-софит", 217),
        ("name", "במלנקרט", "Bet Mem Lahmed Noon Kof Raysh Tet", 83),
        ("word", ["מפה", "זברה"], "мапа зебра", 217),
        ("word", ["רץ"], "Rahtz", 83),
        ("word", ["טבעת", "נתן", "ורד", "קן"], "Tahba-at Nahtahn Vered Ken", 2170),
        ("part", "לב כלב ים עץ צב ירח עט קן עז".split(), "лэ кэ я э ца я э кэ э", 141),
        ("part", "נר פרח רגל דגל גזר".split(), "нэ пэ рэ дэ гэ", 73),
    ]:
        for word, text in zip(words, spellings.split(), strict=True):
            key = kind + "_" + "".join(str(ord(c)) for c in word)
            result[key] = (text.replace("-софит", " софит"), seed)
    return result


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("model", type=Path)
    parser.add_argument("work", type=Path)
    args = parser.parse_args()
    model = load_model(str(args.model.resolve()))
    for lang in DESIGNS:
        folder = ASSETS / f"reading-{lang}"
        folder.mkdir(exist_ok=True)
        selected = retakes(lang)
        for key, text in reading_lines(lang).items():
            dest = folder / f"{key}.ogg"
            if dest.exists():
                continue
            text, first_seed = selected.get(key, (text, 25))
            # Isolated CV cues use the guide that reads the phonetic spelling
            # most consistently. The complete word always uses the local guide.
            speaker = "ru" if key in selected and key.startswith("part_") else lang
            for seed in [first_seed, 83, 147]:
                try:
                    render(model, args.work / f"{speaker}_25.wav", text, seed, dest,
                           DESIGNS[lang][1] if len(text) < 9 and key not in selected and not key.startswith("part_") else None)
                    break
                except ValueError as error:
                    print(error, flush=True)
            else:
                raise RuntimeError(f"Could not render {lang}/{key}")
            print(lang, key, text, flush=True)
