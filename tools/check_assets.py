"""Decode Pip and Maple's local media. Optionally check the APK against its source."""

import argparse
import csv
import io
import json
import os
from pathlib import Path
import re
import shutil
from string import ascii_lowercase
import subprocess
from zipfile import ZIP_STORED, ZipFile

import numpy as np
from PIL import Image, ImageFont
import soundfile

from movie_voice import LANGUAGES, SECONDS, STORIES
from narration import MAIN, clips, digraphs, lines
from primer import reading_lines


def require(condition, message):
    if not condition:
        raise ValueError(message)


def resource_files(apk):
    """Resolve resource names through the compiled table. Preview builds shorten ZIP paths."""
    sdk = os.getenv("ANDROID_HOME") or os.getenv("ANDROID_SDK_ROOT")
    aapt = shutil.which("aapt2")
    if not aapt and sdk:
        aapt = shutil.which("aapt2", path=str(Path(sdk) / "build-tools/35.0.0"))
    require(aapt, "Set ANDROID_HOME to the SDK with Build Tools 35.0.0 or put aapt2 on PATH")
    table = subprocess.check_output([aapt, "dump", "resources", apk.filename], encoding="utf-8")
    entries = {}
    key = None
    for line in table.splitlines():
        resource = re.match(r"\s*resource \S+ (\S+)", line)
        if resource:
            key = resource[1]
        file = re.match(r"\s*\((?:nodpi)?\) \(file\) (res/\S+)", line)
        if key and file:
            entries.setdefault(key, []).append(file[1])
    return entries


def check_movies(apk):
    folder = MAIN / 'assets/movies'
    movies = {f'{name.lower()}-{lang}.mp4' for name in STORIES for lang in LANGUAGES}
    require(movies and movies == {p.name for p in folder.glob('*.mp4')}, 'Movie inventory mismatch')
    for file in folder.iterdir():
        if file.suffix not in {'.mp4', '.webp'}:
            continue
        if apk:
            path = file.relative_to(MAIN).as_posix()
            require(apk.read(path) == file.read_bytes(), f'APK movie asset differs: {path}')
            if file.suffix == '.mp4':
                require(apk.getinfo(path).compress_type == ZIP_STORED, f'Cannot open movie: {path}')
        if file.suffix == '.webp':
            with Image.open(file) as still:
                still.load()
                require(still.size == (480, 270), f'Invalid story illustration: {file}')
            continue
        info = subprocess.check_output(['ffprobe', '-v', 'error', '-show_streams', '-of', 'json', file])
        video, audio = json.loads(info)['streams']
        require(video['codec_name'] == 'h264' and audio['codec_name'] == 'aac', f'Wrong codecs: {file}')
        for track in (video, audio):
            require(abs(float(track['duration']) - SECONDS * 3) < .05, f'Wrong duration: {file}')
        # Decode both streams and check for speech in each scene, not just the opening.
        data = subprocess.check_output(['ffmpeg', '-v', 'error', '-xerror', '-i', file, '-map', '0:v',
                                        '-f', 'null', '-', '-map', '0:a', '-ar', '24000', '-ac', '1', '-f', 'f32le', '-'])
        samples = np.frombuffer(data, dtype='<f4')
        span = round(SECONDS * 24000)
        for i in range(3):
            require(np.max(np.abs(samples[i*span:(i+1)*span])) > .01, f'Silent scene {i}: {file}')
    print(f'movies: {len(movies)} narrated shorts and their reduced-motion illustrations')


def check(apk=None):
    if apk:
        require(apk.testzip() is None, "An APK entry failed its CRC check")
        require(len(apk.namelist()) == len(set(apk.namelist())), "Duplicate APK entries")
        resources = resource_files(apk)

    check_movies(apk)

    def packaged(key):
        matches = resources.get(key, [])
        require(len(matches) == 1, f"Missing or duplicate APK resource: {key}")
        return apk.read(matches[0])

    with Path(__file__).with_name("guide.tsv").open(encoding="utf-8") as script:
        prompts = list(csv.DictReader(script, delimiter="\t"))
    localized = {f"{row['key']}.ogg" for row in prompts}
    require(len(prompts) == len(localized) > 0, "Duplicate or missing guide keys")
    for row in prompts:
        require(re.search("[א-ת]", row["he"]) and re.search("[а-яА-Я]", row["ru"]), f"Missing translation: {row['key']}")
    for name, format_, subtype, names in [
        ("voice", "OGG", "VORBIS", {f"{key}.ogg" for key in clips}),
        ("voice-he", "OGG", "VORBIS", localized),
        ("voice-ru", "OGG", "VORBIS", localized),
        ("reading-he", "OGG", "VORBIS", {f"{key}.ogg" for key in reading_lines("he")}),
        ("reading-ru", "OGG", "VORBIS", {f"{key}.ogg" for key in reading_lines("ru")}),
        ("phoneme", "WAV", "PCM_16", {f"{c}.wav" for c in [*ascii_lowercase, *digraphs]}),
    ]:
        folder = MAIN / "assets" / name
        files = {p.name for p in folder.iterdir() if p.is_file() and not p.name.startswith(".")}
        require(names == files, f"{name} inventory mismatch: {names ^ files}")
        if apk:
            entries = {Path(p).name for p in apk.namelist() if p.startswith(f"assets/{name}/")}
            require(names == entries, f"APK {name} inventory mismatch: {names ^ entries}")
        seconds = 0.0
        for filename in sorted(files):
            src = folder / filename
            data = src.read_bytes()
            if name.startswith("voice-"):
                for other in ("voice", "voice-he", "voice-ru"):
                    reference = MAIN / "assets" / other / filename
                    if name != other and reference.exists():
                        require(data != reference.read_bytes(), f"Reused another language's clip: {src}")
            if apk:
                key = src.relative_to(MAIN).as_posix()
                require(apk.getinfo(key).compress_type == ZIP_STORED, f"Can't open with AssetManager.openFd: {key}")
                require(data == apk.read(key), f"APK audio differs from source: {key}")
            with soundfile.SoundFile(io.BytesIO(data)) as clip:
                require((clip.format, clip.subtype, clip.channels, clip.samplerate) ==
                        (format_, subtype, 1, 24000), f"Unexpected audio format: {src}")
                samples = clip.read(dtype="float32")
                require(len(samples) == clip.frames and clip.frames > 1200, f"Incomplete audio: {src}")
                require(np.isfinite(samples).all() and np.max(np.abs(samples)) > .01, f"Invalid or silent audio: {src}")
                if re.fullmatch(r"(?:n\d+|plus|minus|equals)\.ogg", filename):
                    # These are queued one after another for counting and arithmetic.
                    active = np.flatnonzero(np.abs(samples) > .008)
                    require(.25 < clip.frames / clip.samplerate < 1.35 and len(active) > 1 and
                            np.max(np.diff(active)) < .4 * clip.samplerate,
                            f"Check the pace and listen for extra words in {src}")
                seconds += len(samples) / clip.samplerate
        print(f"{name}: {len(files)} complete mono clips, {seconds:.1f} seconds at 24 kHz")

    artwork = [p for p in (MAIN / "res/drawable-nodpi").iterdir() if p.suffix in (".png", ".webp")]
    vocabulary = {p.stem for p in artwork if p.stem.startswith("pic_")}
    ui = (MAIN / "java/dev/littlegrove/ui/Choices.kt").read_text()
    mapping = re.findall(r'"([a-z-]+)" to R\.drawable\.(pic_\w+)', ui)
    primers = (MAIN / "java/dev/littlegrove/learn/Primers.kt").read_text()
    local_pictures = set(re.findall(r'ReaderWord\("[^"]+", "(\w+)"', primers))
    require(local_pictures <= dict(mapping).keys(), "Unmapped reading pictures")
    require(len(mapping) == len(vocabulary) == len(dict(mapping)), "Vocabulary and picture counts differ")
    for word, resource in mapping:
        require(resource == "pic_" + word.replace("-", "_") and resource in vocabulary, f"Bad picture: {word}")
        require(f"word_{word}" in lines or word in local_pictures, f"No spoken word: {word}")
    for path in artwork:
        with Image.open(path) as source:
            image = source.convert("RGBA")
            require(image.getbbox() is not None, f"Empty image: {path}")
            if apk:
                with Image.open(io.BytesIO(packaged(f"drawable/{path.stem}"))) as rendered:
                    # AAPT2 zeros the RGB of fully transparent pixels in some
                    # optimized PNGs. Check every alpha and all visible colors.
                    original = np.asarray(image)
                    compiled = np.asarray(rendered.convert("RGBA"))
                    visible = original[:, :, 3] != 0
                    require(image.size == rendered.size and
                            np.array_equal(original[:, :, 3], compiled[:, :, 3]) and
                            np.array_equal(original[visible], compiled[visible]),
                            f"APK image differs from source: {path.name}")
    print(f"images: {len(artwork)} decoded, including {len(vocabulary)} vocabulary pictures")

    for name in ("andika", "fredoka", "nunito"):
        key = f"res/font/{name}.ttf"
        data = (MAIN / key).read_bytes()
        if apk:
            require(packaged(f"font/{name}") == data, f"APK font differs from source: {key}")
        font = ImageFont.truetype(io.BytesIO(data), 36)
        require(font.getlength("Aa 0123456789") > 0, f"Could not render {name}")
    print("fonts: Andika, Fredoka, Nunito")
    if apk:
        for license_file in (MAIN / "assets/licenses").glob("*.txt"):
            require(license_file.read_bytes() == apk.read(license_file.relative_to(MAIN).as_posix()),
                    f"APK license differs from source: {license_file.name}")
        print("APK media and licenses match the project.")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("apk", type=Path, nargs="?")
    args = parser.parse_args()
    if args.apk:
        with ZipFile(args.apk) as package:
            check(package)
    else:
        check()
