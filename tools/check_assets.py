"""Decode Pip and Maple's local media. Optionally check the APK against its source."""

import argparse
import csv
import io
import json
from pathlib import Path
import re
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


def check_ios(app):
    """Verify the Xcode build uses exactly the same set of offline lessons."""
    media = app / "media"
    expected = set()
    for source in (MAIN / "assets").rglob("*"):
        if not source.is_file() or source.name.startswith("."):
            continue
        path = media / source.relative_to(MAIN / "assets")
        if source.suffix == ".ogg":
            path = path.with_suffix(".wav")
            with soundfile.SoundFile(path) as clip:
                require((clip.format, clip.subtype, clip.channels, clip.samplerate) ==
                        ("WAV", "PCM_16", 1, 24000), f"Unexpected iOS recording format: {path}")
                original, _ = soundfile.read(source, dtype="float32")
                decoded = clip.read(dtype="float32")
                # Vorbis decoders can differ in how they trim the last packet.
                size = min(len(original), len(decoded))
                require(abs(len(original) - len(decoded)) <= 1024 and
                        np.allclose(original[:size], decoded[:size], atol=.0001), f"Wrong iOS audio: {path}")
        else:
            require(path.read_bytes() == source.read_bytes(), f"Wrong iOS media: {path}")
        expected.add(path)
    require(expected == {p for p in media.rglob("*") if p.is_file()}, "Unexpected iOS media files")
    resources = app / "compose-resources/composeResources/dev.littlegrove.resources"
    for source in (MAIN / "composeResources").glob("*/*"):
        if source.is_file() and not source.name.startswith("."):
            path = resources / source.relative_to(MAIN / "composeResources")
            require(path.read_bytes() == source.read_bytes(), f"Wrong iOS resource: {path}")
    print("iOS media, licenses, artwork and fonts match the project.")


def check(apk=None):
    if apk:
        require(apk.testzip() is None, "An APK entry failed its CRC check")
        require(len(apk.namelist()) == len(set(apk.namelist())), "Duplicate APK entries")

    check_movies(apk)

    def packaged(key):
        return apk.read(f"assets/composeResources/dev.littlegrove.resources/{key}")

    with Path(__file__).with_name("guide.tsv").open(encoding="utf-8") as script:
        prompts = list(csv.DictReader(script, delimiter="\t"))
    localized = {f"{row['key']}.ogg" for row in prompts}
    require(len(prompts) == len(localized) > 0, "Duplicate or missing guide keys")
    for row in prompts:
        require(re.search("[א-ת]", row["he"]) and re.search("[а-яА-Я]", row["ru"]), f"Missing translation: {row['key']}")
    banks = [
        ("voice", "OGG", "VORBIS", {f"{key}.ogg" for key in clips}),
        ("voice-he", "OGG", "VORBIS", localized),
        ("voice-ru", "OGG", "VORBIS", localized),
        ("reading-he", "OGG", "VORBIS", {f"{key}.ogg" for key in reading_lines("he")}),
        ("reading-ru", "OGG", "VORBIS", {f"{key}.ogg" for key in reading_lines("ru")}),
        ("phoneme", "WAV", "PCM_16", {f"{c}.wav" for c in [*ascii_lowercase, *digraphs]}),
    ]
    # The two picker cues and two self-introductions are not profile-specific.
    shared = {"buddy.ogg", "who.ogg", "pip.ogg", "maple.ogg"}
    pip_banks = [(f"pip/{name}", fmt, codec, files - shared)
                 for name, fmt, codec, files in banks if fmt == "OGG"]
    for name, format_, subtype, names in banks + pip_banks:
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
            bank = name.removeprefix("pip/")
            if bank.startswith("voice-"):
                for other in ("voice", "voice-he", "voice-ru"):
                    reference = folder.parent / other / filename
                    if bank != other and reference.exists():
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
                if format_ == "OGG":
                    require(np.max(np.abs(samples)) < 1, f"Audio would clip during PCM conversion: {src}")
                if name.startswith("pip/"):
                    maple, _ = soundfile.read(MAIN / "assets" / bank / filename, dtype="float32")
                    require(not np.array_equal(samples, maple), f"Identical buddy voices: {src}")
                if re.fullmatch(r"(?:n\d+|plus|minus|equals)\.ogg", filename):
                    # These are queued one after another for counting and arithmetic.
                    active = np.flatnonzero(np.abs(samples) > .008)
                    require(.25 < clip.frames / clip.samplerate < 1.35 and len(active) > 1 and
                            np.max(np.diff(active)) < .4 * clip.samplerate,
                            f"Check the pace and listen for extra words in {src}")
                seconds += len(samples) / clip.samplerate
        print(f"{name}: {len(files)} complete mono clips, {seconds:.1f} seconds at 24 kHz")

    artwork = [p for p in (MAIN / "composeResources/drawable").iterdir() if p.suffix in (".png", ".webp")]
    vocabulary = {p.stem for p in artwork if p.stem.startswith("pic_")}
    ui = (MAIN / "kotlin/dev/littlegrove/ui/Choices.kt").read_text()
    mapping = re.findall(r'"([a-z-]+)" to Res\.drawable\.(pic_\w+)', ui)
    primers = (MAIN / "kotlin/dev/littlegrove/learn/Primers.kt").read_text()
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
                require(packaged(f"drawable/{path.name}") == path.read_bytes(), f"APK image differs: {path}")
    print(f"images: {len(artwork)} decoded, including {len(vocabulary)} vocabulary pictures")

    for name in ("andika", "fredoka", "nunito"):
        key = f"composeResources/font/{name}.ttf"
        data = (MAIN / key).read_bytes()
        if apk:
            require(packaged(f"font/{name}.ttf") == data, f"APK font differs from source: {key}")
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
    parser.add_argument("--ios-app", type=Path, help="Path to a built PipAndMaple.app")
    args = parser.parse_args()
    if args.apk:
        with ZipFile(args.apk) as package:
            check(package)
    else:
        check()
    if args.ios_app:
        check_ios(args.ios_app)
