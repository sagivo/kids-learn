"""Package shared media. AVAudioPlayer needs decoded PCM instead of Ogg Vorbis."""
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path
import shutil
import subprocess
import sys

SOURCE = Path(__file__).resolve().parents[1] / "shared/src/commonMain/assets"


def package(source, destination):
    destination.parent.mkdir(parents=True, exist_ok=True)
    if destination.exists() and destination.stat().st_mtime_ns >= source.stat().st_mtime_ns:
        return
    if source.suffix == ".ogg":
        # Never reuse a partially converted file after an interrupted build.
        temp = destination.with_suffix(".tmp.wav")
        subprocess.run(["ffmpeg", "-nostdin", "-loglevel", "error", "-y", "-i", source,
                        "-c:a", "pcm_s16le", temp], check=True)
        temp.replace(destination)
    else:
        shutil.copy2(source, destination)


def prepare(folder):
    if not shutil.which("ffmpeg"):
        sys.exit("Install ffmpeg to build the iOS narration (brew install ffmpeg).")
    files = {}
    for source in SOURCE.rglob("*"):
        if source.is_file() and not source.name.startswith("."):
            dest = folder / source.relative_to(SOURCE)
            files[dest.with_suffix(".wav") if source.suffix == ".ogg" else dest] = source
    with ThreadPoolExecutor(max_workers=6) as workers:
        list(workers.map(package, files.values(), files.keys()))
    for path in folder.rglob("*"):
        if path.is_file() and path not in files:
            path.unlink()


if __name__ == "__main__":
    app = Path(sys.argv[1])
    if app.suffix != ".app" or not app.is_dir():
        sys.exit("Expected the built iOS .app directory")
    prepare(app / "media")
