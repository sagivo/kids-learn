"""Render only missing localized guide recordings. Optional, Apple Silicon only."""

import argparse
import csv
from pathlib import Path

import mlx.core as mx
from mlx_audio.tts import load_model
import numpy as np
from scipy.signal import resample_poly
import soundfile as sf


TOOLS = Path(__file__).resolve().parent
ASSETS = TOOLS.parent / "shared/src/commonMain/assets"
DESIGNS = {
    "he": ("A warm, expressive young female teacher speaking native Israeli Hebrew, clear gentle slow storytelling for little children.",
           "שלום! בואו נשחק ביחד. תסתכלו על התמונה. כמה תפוחים יש כאן? בואו נספור ביחד!"),
    "ru": ("A warm, expressive young female teacher speaking native Russian from Moscow, clear gentle slow storytelling for little children.",
           "Привет! Давай поиграем вместе. Посмотри на картинку. Сколько здесь яблок? Давай посчитаем!"),
}


def synthesize(model, text, seed, **options):
    mx.random.seed(seed)
    result = next(model.generate(text=text, max_tokens=95, inference_timesteps=10, cfg_value=2.0, **options))
    samples = np.array(result.audio.astype(mx.float32)).ravel()
    if result.sample_rate != 48000 or len(samples) >= 95 * 7680 or not np.isfinite(samples).all():
        raise ValueError(f"Check the generated audio for {text}")
    return samples


def master(samples):
    audio = resample_poly(samples, 1, 2)
    peak = np.max(np.abs(audio))
    if peak < .01:
        raise ValueError("Silent recording")
    # Keep quiet consonants, leave a small gap between queued clips and fade only the edges.
    active = np.flatnonzero(abs(audio) > peak * .009)
    audio = audio[max(0, active[0] - 1200):active[-1] + 2900]
    fade = np.linspace(0, 1, 96)
    audio[:96] *= fade
    audio[-96:] *= fade[::-1]
    audio *= min(.87 / peak, .091 / np.sqrt(np.mean(audio ** 2)))
    return audio


def render(model, reference, text, seed, dest, continuation=None):
    if text[-1] not in ".!?":
        text += "."
    options = (dict(prompt_audio=str(reference), prompt_text=continuation + " ")
               if continuation else dict(ref_audio=str(reference)))
    audio = master(synthesize(model, text, seed, **options))
    tmp = dest.with_suffix(".tmp")
    sf.write(tmp, audio, 24000, format="OGG", subtype="VORBIS", compression_level=.4)
    tmp.replace(dest)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("model", type=Path, help="local VoxCPM2-bf16 snapshot")
    parser.add_argument("work", type=Path, help="directory for synthetic reference WAVs")
    parser.add_argument("--language", choices=DESIGNS)
    parser.add_argument("--key", action="append", help="limit to this cue (repeatable)")
    parser.add_argument("--seed", type=int, default=25)
    parser.add_argument("--continue-reference", action="store_true",
                        help="generate as a continuation of the design prompt, useful for short cues")
    args = parser.parse_args()
    args.work.mkdir(parents=True, exist_ok=True)
    with (TOOLS / "guide.tsv").open(encoding="utf-8") as script:
        rows = list(csv.DictReader(script, delimiter="\t"))
    model = load_model(str(args.model.resolve()))
    for lang, (description, prompt) in DESIGNS.items():
        if args.language and args.language != lang:
            continue
        reference = args.work / f"{lang}_25.wav"
        if not reference.exists():
            sf.write(reference, synthesize(model, prompt, 25, instruct=description), 48000)
        folder = ASSETS / f"voice-{lang}"
        folder.mkdir(exist_ok=True)
        for row in rows:
            key = row["key"]
            dest = folder / f"{key}.ogg"
            if dest.exists() or (args.key and key not in args.key):
                continue
            render(model, reference, row[lang], args.seed, dest, prompt if args.continue_reference else None)
            print(lang, key, flush=True)


if __name__ == "__main__":
    main()
