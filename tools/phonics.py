"""Shape Kokoro's word recordings for early reading.

A child joining sounds needs to hear where each one starts and stops. Slowing
the model down doesn't help: it adds a hum before the word and stretches stops
into "puh". These functions edit a clean, natural-speed recording instead.
"""
import numpy as np

RATE = 24000


def trim(audio):
    # Leave room for the release of quiet final consonants.
    active = np.flatnonzero(abs(audio) > .003)
    return audio[max(0, active[0] - 1100):active[-1] + 2850]


def level(audio):
    return audio * min(.92 / np.max(np.abs(audio)), .091 / np.sqrt(np.mean(audio ** 2)))


def soften_ending(audio, most):
    """Keep the puff of a final stop short, so "cup" doesn't sound like "cuppy".

    `most` limits its loudness relative to the vowel. Lips need less than the
    tongue: /t/ becomes hard to tell from /d/ without its burst.
    """
    n = 120
    count = len(audio) // n
    loud = np.sqrt((audio[:count * n].reshape(count, n) ** 2).mean(1))
    loud = np.convolve(loud, np.ones(3) / 3, "same")
    top = loud.max()
    last = np.flatnonzero(loud > .02 * top)[-1]
    first = max(int(np.argmax(loud)), last - 56)
    tail = loud[first:last + 1]
    # The lips or tongue close at the quietest point with louder sound on each side.
    closures = [(min(tail[i:].max(), tail[:i].max()) / max(tail[i], 1e-5), i) for i in range(2, len(tail) - 2)
                if min(tail[i:].max(), tail[:i].max()) > 1.5 * tail[i]]
    if not closures:
        return audio
    closed = max(closures)[1]
    start = (first + closed) * n
    gain = min(1, most * top / tail[closed:].max())
    t = np.arange(len(audio) - start) / RATE
    fade = np.where(t < .012, 1 - (1 - gain) * t / .012, gain) * np.where(t < .03, 1, np.exp(-(t - .03) / .015))
    return np.concatenate([audio[:start], audio[start:] * fade])


def stretch(audio, hold=.42, stop_first=False, most=5.5):
    """Hold each steady sound for about `hold` seconds, as in "mmmaaap".

    Closures, bursts and the glides between sounds keep their natural speed.
    Set stop_first for a word such as "cat" that opens with a stop.
    """
    hop, win, seek = 192, 768, 170
    pad = win + seek + hop
    x = np.concatenate([np.zeros(pad), np.asarray(audio, dtype=np.float64), np.zeros(pad)])
    n = len(x) // hop - 4
    frames = np.array([x[k * hop:k * hop + 512] for k in range(n)])
    spectrum = np.abs(np.fft.rfft(frames * np.hanning(512), axis=1))
    edges = [1, 5, 10, 16, 24, 36, 54, 80, 120, 180, 257]
    bands = np.array([spectrum[:, a:b].mean(1) for a, b in zip(edges, edges[1:])]).T
    loud = np.sqrt((spectrum ** 2).mean(1))
    loud /= loud.max()
    logs = np.log(bands + .02 * bands.max(0).mean() + 1e-6)
    change = np.zeros(n)
    change[2:-2] = np.abs(logs[4:] - logs[:-4]).mean(1)
    change = np.convolve(change, np.ones(3) / 3, "same")
    noisy = (np.diff(np.signbit(frames), axis=1) != 0).mean(1) > .25
    steady = (change < .62) & (loud > .05)
    # Gliding vowels never look steady. Slow every voiced sound at least a little.
    factor = np.where(~noisy & (loud > .18), 2.2, 1.0)
    voice = np.flatnonzero(loud > .05)[0]
    k = 0
    while k < n:
        if not steady[k]:
            k += 1
            continue
        end = k
        while end < n and steady[end]:
            end += 1
        # Air released after a stop is part of its burst, not a sound to hold.
        burst = noisy[k:end].mean() > .5 and (
            stop_first and k - voice < 8 or (loud[max(voice, k - 14):k] < .09).any())
        if end - k >= 3 and not burst:
            factor[k:end] = np.clip(np.maximum(factor[k:end], hold / ((end - k) * hop / RATE)), 1, most)
        k = end
    factor = np.convolve(np.pad(factor, 2, mode="edge"), np.ones(5) / 5, "valid")

    # Overlap short windows. Voiced ones line up with the wave before them;
    # hissing ones start at random offsets so repeats don't buzz.
    rng = np.random.default_rng(5)
    window = np.hanning(win + 1)[:win]
    out = np.zeros(int(len(x) * most) + 4 * win)
    weight = np.zeros_like(out)
    t, o, last = float(seek), 0, None
    while t + win + seek + hop < len(x):
        base = int(t)
        f = min(n - 1, max(0, base + win // 2 - 256) // hop)
        if last is None:
            at = base
        elif noisy[f]:
            at = base + int(rng.integers(-seek, seek)) if factor[f] > 1.3 else base
        else:
            target = x[last + hop:last + hop + win]
            near = x[base - seek:base + seek + win]
            match = np.correlate(near, target, "valid")
            energy = np.sqrt(np.convolve(near ** 2, np.ones(win), "valid") + 1e-6)
            at = base - seek + int(np.argmax(match / energy))
        out[o:o + win] += x[at:at + win] * window
        weight[o:o + win] += window
        last = at
        o += hop
        t += hop / factor[f]
    return out[:o] / np.maximum(weight[:o], .3)


def opening(audio, hold=None):
    """Cut the breathy first sound from a word: "sh" from "ship".

    `hold` gives a hiss a comfortable length. Leave a burst such as "ch" alone.
    """
    n = 120
    count = len(audio) // n
    frames = audio[:count * n].reshape(count, n)
    loud = np.sqrt((frames ** 2).mean(1))
    hiss = (np.diff(np.signbit(frames), axis=1) != 0).mean(1) > .2
    first = next(k for k in range(count) if loud[k] > .008 and hiss[k:k + 4].all())
    last = first
    while hiss[last]:
        last += 1
    # Stop before the vowel begins to color the hiss.
    sound = audio[first * n:(last - 1) * n]
    if hold:
        rng = np.random.default_rng(5)
        win = min(len(sound) // 2, 960)
        window = np.hanning(win + 1)[:win]
        hop = win // 2
        out = np.zeros(int(hold * RATE) + win)
        weight = np.zeros_like(out)
        steady = sound[len(sound) // 6:]
        for o in range(0, len(out) - win, hop):
            at = int(rng.integers(0, len(steady) - win))
            out[o:o + win] += steady[at:at + win] * window
            weight[o:o + win] += window ** 2
        # Random hiss adds in power, not amplitude.
        sound = (out / np.sqrt(np.maximum(weight, .2)))[hop:int(hold * RATE)]
        rise, fall = int(.06 * RATE), int(.12 * RATE)
    else:
        rise, fall = int(.002 * RATE), int(.02 * RATE)
    sound = sound.copy()
    sound[:rise] *= np.linspace(0, 1, rise)
    sound[-fall:] *= np.linspace(1, 0, fall)
    return np.concatenate([np.zeros(720), sound, np.zeros(1200)])
