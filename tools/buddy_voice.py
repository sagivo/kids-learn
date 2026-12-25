"""Cast existing language recordings with the two synthetic welcome voices.

Input must be a separate set of clean source takes, not previously cast audio.
See docs/ASSETS.md. No speech model or conversion code ships in the game.
"""
import argparse
import json
from pathlib import Path

import numpy as np
from scipy.signal import resample_poly
import soundfile as sf
import torch
from openvoice.models import SynthesizerTrn

from phonics import RATE, level

REFERENCES = Path(__file__).with_name('voices')
SPEAKERS = ('pip', 'maple')
BANKS = ('voice-he', 'reading-he', 'voice-ru', 'reading-ru', 'voice')


def load(file):
    data, rate = sf.read(file, dtype='float32')
    return resample_poly(data, 22050, rate)


def spectrum(audio):
    x = torch.from_numpy(np.pad(audio, 384, mode='reflect'))[None]
    bins = torch.stft(x, 1024, 256, 1024, torch.hann_window(1024), center=False, return_complex=True)
    return (bins.abs().square() + 1e-6).sqrt()


def save_take(dest, audio):
    # Vorbis can overshoot the input peak. Check decoded samples before packaging
    # so the same recording also converts cleanly to 16-bit PCM on iOS.
    temp = dest.with_suffix('.tmp.ogg')
    for _ in range(3):
        sf.write(temp, audio, RATE, subtype='VORBIS', compression_level=.48)
        decoded, _ = sf.read(temp, dtype='float32')
        peak = np.max(np.abs(decoded))
        if peak <= .98:
            temp.replace(dest)
            return
        audio = audio * (.83 / peak)
    temp.unlink()
    raise ValueError(f'Check decoded audio level: {dest}')


class Cast:
    def __init__(self, folder):
        config = json.loads((folder / 'config.json').read_text())
        self.model = SynthesizerTrn(0, 513, n_speakers=0, **config['model'])
        state = torch.load(folder / 'checkpoint.pth', map_location='cpu', weights_only=True)
        self.model.load_state_dict(state['model'])
        self.model.eval()
        for layer in self.model.modules():
            if hasattr(layer, 'weight_g'):
                torch.nn.utils.remove_weight_norm(layer)
        self.roles = {who: self.embedding(spectrum(load(REFERENCES / f'{who}.flac'))) for who in SPEAKERS}

    def embedding(self, spec):
        return self.model.ref_enc(spec.transpose(1, 2)).unsqueeze(-1)

    def render(self, spec, source, speaker):
        length = torch.LongTensor([spec.size(-1)])
        result = self.model.voice_conversion(spec, length, source, self.roles[speaker], tau=.3)
        audio = resample_poly(result[0][0, 0].numpy(), RATE, 22050)
        if not np.isfinite(audio).all() or np.max(abs(audio)) < .01:
            raise ValueError('Silent or invalid take')
        return level(audio)

    def movies(self, original, output):
        from movie_voice import LANGUAGES, script
        output.mkdir(parents=True, exist_ok=True)
        for lang in LANGUAGES:
            for key, _ in script(lang):
                dest = output / f'{key}.ogg'
                if dest.exists():  # Keep approved direct recordings.
                    continue
                spec = spectrum(load(original / dest.name))
                # The animation leads with Pip, switches to Maple, then returns to Pip.
                speaker = 'maple' if key.endswith('-1') else 'pip'
                save_take(dest, self.render(spec, self.embedding(spec), speaker))

    def bank(self, original, output, bank):
        # Use longer prompts to stabilize the source timbre for very short words.
        sources = [self.embedding(spectrum(load(original / bank / f'{key}.ogg')))
                   for key in ('home', 'game_home', 'join_sounds', 'match', 'blend')
                   if (original / bank / f'{key}.ogg').is_file()]
        if not sources:
            sources = [self.embedding(spectrum(load(original / bank / f'{key}.ogg')))
                       for key in ('game_memory', 'game_puzzle', 'game_pattern', 'buddy', 'rest_math')]
        average = torch.stack(sources).mean(0)
        for file in sorted((original / bank).glob('*.ogg')):
            data = load(file)
            spec = spectrum(data)
            source = average if len(data) < 22050 else (average + self.embedding(spec)) / 2
            # The picker and introductions are shared; each buddy introduces itself.
            for role in SPEAKERS:
                if role == 'pip' and file.stem in ('pip', 'maple', 'buddy', 'who'):
                    continue
                dest = (output / 'pip' if role == 'pip' else output) / bank / file.name
                if dest.exists():
                    continue
                dest.parent.mkdir(parents=True, exist_ok=True)
                save_take(dest, self.render(spec, source, 'pip' if file.stem == 'pip' else role))
        print(bank, 'complete', flush=True)


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('converter', type=Path)
    parser.add_argument('original', type=Path)
    parser.add_argument('output', type=Path)
    parser.add_argument('--movies', action='store_true', help='cast the three scene takes for each short instead')
    args = parser.parse_args()
    if args.output.resolve() == args.original.resolve():
        parser.error('Choose a separate output folder')
    torch.manual_seed(91)
    torch.set_num_threads(4)
    with torch.inference_mode():
        cast = Cast(args.converter)
        if args.movies:
            cast.movies(args.original, args.output)
        else:
            for bank in BANKS:
                cast.bank(args.original, args.output, bank)
