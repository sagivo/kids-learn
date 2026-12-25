"""Render the three-beat buddy shorts. Requires Pillow, ffmpeg with x264, and movie_voice.py output."""
from functools import lru_cache
from math import cos, pi, sin
from pathlib import Path
import subprocess
import sys

from PIL import Image, ImageDraw, ImageFont, ImageOps

from movie_voice import LANGUAGES, MAIN, SECONDS, STORIES

ART = MAIN / 'composeResources/drawable'
OUT = MAIN / 'assets/movies'
SIZE = (960, 540)
FPS = 20
BEAT = round(SECONDS * FPS)
TEAL, INK, GOLD = '#087f6e', '#153f45', '#ffcc4e'
MEADOW = ImageOps.fit(Image.open(ART / 'grove.webp'), SIZE).convert('RGB')


def ease(t):
    t = min(1, max(0, t))
    return t * t * (3 - 2 * t)


@lru_cache(None)
def sprite(name, width):
    if name == 'leaf':
        # The vocabulary icon depicts a pair. Draw a single countable leaf instead.
        leaf = Image.new('RGBA', (120, 120))
        brush = ImageDraw.Draw(leaf)
        brush.ellipse((30, 5, 90, 100), '#238456')
        brush.pieslice((30, 5, 90, 100), 90, 270, '#7abd33')
        brush.line((60, 26, 60, 114), '#285e39', 5)
        for y in (50, 72, 94):
            brush.line([(43, y-18), (60, y), (77, y-18)], '#285e39', 4)
        return leaf.rotate(-36, resample=Image.Resampling.BICUBIC)
    file = ART / (name + '.webp' if name.startswith(('pip', 'maple')) else f'pic_{name}.png')
    return Image.open(file).convert('RGBA').resize((width, width), Image.Resampling.LANCZOS)


@lru_cache(None)
def font(size):
    return ImageFont.truetype(MAIN / 'composeResources/font/andika.ttf', size)


def frame(story, language, t):
    """Time is in scenes: introduce, show how, celebrate."""
    image = MEADOW.copy()
    draw = ImageDraw.Draw(image, 'RGBA')

    def put(name, x, y, w, angle=0):
        art = sprite(name, w)
        if angle:
            art = art.rotate(angle, resample=Image.Resampling.BICUBIC, expand=True)
        image.paste(art, (round(x - art.width / 2), round(y - art.height / 2)), art)

    def oval(x, y, w, h, color):
        draw.ellipse((x-w, y-h, x+w, y+h), color)

    def card(x, y, w, h, color='#fffbee'):
        for dy, fill in ((7, '#c79053'), (0, color)):
            draw.rounded_rectangle((x-w/2, y-h/2+dy, x+w/2, y+h/2+dy), min(h/3, 32), fill)

    def text(x, y, label, size, color=INK):
        draw.text((x, y), label, color, font(size), anchor='mm')

    def reveal(label):
        if t >= 2:
            y = 112 - 24 * ease((t-2)*5)
            card(480, y, 90 if len(label) == 1 else 350, 92)
            text(480, y-5, label, 64, TEAL)

    if story == 'kite':
        put('tree', 450, 219, 385)
    if story == 'path':
        def track(u):
            return 337 + 300*u, 390 - 205*sin(pi*u)
        end = ease((t-1.18)/.72)
        for i in range(101):
            x, y = track(i/100)
            oval(x, y, 22, 22, '#fff8e2')
        for i in range(101):
            if i <= 100*end:
                oval(*track(i/100), 16, 16, TEAL)
            elif i % 4 == 0:
                oval(*track(i/100), 5, 5, '#9265cf')
        if t < 2:
            x, y = track(end)
            oval(x, y, 33, 33, 'white')
            oval(x, y, 27, 27, GOLD)
            dx, dy = 300, -205*pi*cos(pi*end)
            scale = 13/(dx*dx+dy*dy)**.5
            a, b = dx*scale, dy*scale
            draw.line([(x-a,y-b), (x+a,y+b)], INK, 5)
            draw.line([(x+b,y-a), (x+a,y+b), (x-b,y+a)], INK, 5)

    # Feet stay planted while listening; each buddy takes a turn leading the action.
    for i, buddy in enumerate(('pip', 'maple')):
        x, y = (157 if not i else 803), 342
        if story == 'path' and not i and t > 2:
            u = ease((t-2)/.64)
            x += 442*u
            y -= 154*sin(pi*u) + 21*abs(sin(4*pi*u))
        hop = sin(pi*ease((t-2-i*.08)*4))
        lean = 4*sin(2*pi*t) if i == int(t) else 0
        oval(x, y+125, 99, 16, '#385e4138')
        put(buddy + ('_happy' if t >= 2 else ''), x, y-32*hop, 296, lean)

    if story == 'path' and t > 2.6:
        put('heart', 700, 157 - 45*ease((t-2.6)*4), 94)
    elif story == 'tiles':
        letters = {'en': 'cat', 'ru': 'кот', 'he': 'דג'}[language]
        for i, c in enumerate(letters):
            u = ease((t-1-.24*i)*4)
            dest = (i - (len(letters)-1)/2) * (-116 if language == 'he' else 116)
            x = 480 + ([125, -120, 0][i]*(1-u) + dest*u)
            y = [387, 340, 438][i]*(1-u) + 146*u
            card(x, y, 102, 117, '#fffbee' if u < 1 else '#fff0bb')
            # Use the Hebrew primer's letter paths: Andika has no Hebrew glyphs.
            if c == 'ד':
                draw.line((x-29,y-31,x+29,y-31), INK, 10)
                draw.line((x+17,y-31,x+17,y+23), INK, 10)
                draw.line((x-20,y+39,x+13,y+39), INK, 5)
                oval(x-5,y-4,5,5,INK)
            elif c == 'ג':
                draw.line([(x-14,y-31), (x+4,y-31), (x+18,y+23)], INK, 10, joint='curve')
                draw.line((x+12,y+1,x-21,y+23), INK, 10)
            else:
                text(x, y-8, c, 85, '#553999')
        if t >= 2:
            put('fish' if language == 'he' else 'cat', 480, 346-40*sin(pi*ease((t-2)*3)), 196)
    elif story == 'kite':
        u = ease((t-1.18)/.65)
        x, y = 500+177*u, 95+95*sin(pi*u)+14*u+9*sin(9*t)
        draw.line((x, y, 706+22*sin(pi*u), 353), INK, 4)
        put('kite', x, y, 164, -13*sin(t*6))
    elif story == 'apples':
        card(480, 301, 410, 178)
        for i in range(3):
            x = 351+129*i
            u = ease((t-1.24-.175*i)*8)
            y = 294-20*sin(pi*u)-330*(1-ease((t-.1-i*.16)*3))
            if u:
                oval(x, 303, 61, 61, '#9ee2ca')
                oval(x, 191, 34, 34, TEAL)
                text(x, 188, str(i+1), 46, 'white')
            put('apple', x, y, 110)
        reveal('3')
    elif story == 'baskets':
        card(480, 276, 334, 376)
        for i in range(3):
            y = 163+113*i
            if t >= 1+i*.21:
                draw.rounded_rectangle((352, y-51, 608 if i < 2 else 454, y+51), 45,
                                       '#b3ecda' if i < 2 else GOLD)
            put('apple', 403, y, 93)
            if i < 2:
                put('apple', 557, y+113*(1-ease((t-1-i*.21)*6)), 93)
        if t >= 2:
            for x, n in ((180, '3'), (780, '2')):
                card(x, 113, 90, 85)
                text(x, 108, n, 64, TEAL)
    elif story == 'balls':
        for i in range(3):
            u = 1 if not i else ease((t-.75-.28*i)*2)
            x = 1020 - (709-114*i)*u
            oval(x, 465, 48, 10, '#385e4138')
            put('ball', x, 413-35*abs(sin(2*pi*u)), 110, 540*u)
        reveal('1 + 2 = 3')
    elif story == 'leaves':
        card(480, 301, 348, 275)
        for i in range(4):
            u = ease((t-1.05)/.72) if i == 3 else 0
            put('leaf', 410+140*(i%2)+590*u, 247+116*(i//2)-410*u+46*sin(3*pi*u), 120, -480*u)
        reveal('4 − 1 = 3')
    elif story == 'picnic':
        for x in (315, 645):
            oval(x, 420, 138, 74, TEAL)
            oval(x, 410, 136, 72, '#fffbee')
            if t >= 2:
                oval(x, 288, 39, 39, TEAL)
                text(x, 284, '2', 52, 'white')
        for i in range(4):
            u = ease((t-1-i*.215)*5)
            x = (480+(i-1.5)*98)*(1-u) + (262+330*(i%2)+106*(i//2))*u
            put('nut', x, 156+250*u-54*sin(pi*u), 102, -30*sin(pi*u))
    return image


def render(work, name, lang):
    story = name.lower()
    # Only the spelling scene has localized artwork. Reuse every other video stream.
    art = story + ('-' + lang if story == 'tiles' else '')
    video = work / f'{art}-silent.mp4'
    if story == 'tiles' or lang == LANGUAGES[0]:
        cmd = ['ffmpeg', '-y', '-loglevel', 'error', '-f', 'rawvideo', '-s', '960x540', '-pix_fmt', 'rgb24',
               '-r', str(FPS), '-i', '-', '-vf', 'scale=768:432', '-pix_fmt', 'yuv420p', '-c:v', 'libx264', '-profile:v', 'baseline',
               '-crf', '25', '-g', str(3*BEAT), str(video)]
        with subprocess.Popen(cmd, stdin=subprocess.PIPE) as proc:
            for n in range(3*BEAT):
                image = frame(story, lang, n/BEAT)
                proc.stdin.write(image.tobytes())
                if n % BEAT == BEAT-2:
                    image.resize((480, 270), Image.Resampling.LANCZOS).save(OUT / f'{art}-{n//BEAT}.webp', quality=82)
        if proc.returncode:
            raise RuntimeError(video)
    mux(work, story, lang, video)


def mux(work, story, lang, video):
    """Replace narration without re-encoding the animation or changing the stills."""
    cmd = ['ffmpeg', '-y', '-loglevel', 'error', '-i', str(video)]
    filters = []
    for i in range(3):
        audio = work / f'{story}-{lang}-{i}.ogg'
        duration = float(subprocess.check_output(['ffprobe', '-v', 'error', '-show_entries',
                                                 'format=duration', '-of', 'csv=p=0', audio]))
        if duration > SECONDS - .2:
            raise ValueError(f'Record a shorter take: {audio}')
        cmd.extend(['-i', str(audio)])
        filters.append(f'[{i+1}:a]adelay={round(i*SECONDS*1000)+120}[a{i}]')
    filters.append('[a0][a1][a2]amix=inputs=3:normalize=0,apad[sound]')
    subprocess.run(cmd + ['-filter_complex', ';'.join(filters), '-map', '0:v', '-map', '[sound]',
                          '-c:v', 'copy', '-c:a', 'aac', '-b:a', '80k', '-t', str(3*SECONDS),
                          '-movflags', '+faststart', str(OUT / f'{story}-{lang}.mp4')], check=True)


if __name__ == '__main__':
    OUT.mkdir(exist_ok=True)
    for story in STORIES:
        for lang in LANGUAGES:
            render(Path(sys.argv[1]), story, lang)
