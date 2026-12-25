"""Shared vector drawing helpers for the original Pip and Maple illustrations.

Only the rendered WebP artwork ships in the app. Authoring tools use Pillow,
NumPy and resvg-py. All coordinates in the drawings are independent of pixels.
"""
from io import BytesIO
from pathlib import Path

import numpy as np
from PIL import Image
from resvg_py import svg_to_bytes


OUT = Path(__file__).resolve().parents[1] / "shared/src/commonMain/composeResources/drawable"
OUT.mkdir(exist_ok=True)


def color(c):
    return c if c == "none" or c.startswith("url(") else "#" + c


def grad(name, *colors, x=0, y=100):
    stops = "".join(f'<stop offset="{i/(len(colors)-1)}" stop-color="#{c}"/>' for i, c in enumerate(colors))
    return f'<linearGradient id="{name}" x2="{x}%" y2="{y}%">{stops}</linearGradient>'


def g(name):
    return f"url(#{name})"


def path(d, fill, a=1):
    return f'<path d="{d}" fill="{color(fill)}" opacity="{a}"/>'


def stroke(d, fill, width, a=1, dash="none"):
    return (f'<path d="{d}" stroke="{color(fill)}" opacity="{a}" fill="none" stroke-width="{width}" '
            f'stroke-linecap="round" stroke-linejoin="round" stroke-dasharray="{dash}"/>')


def oval(x, y, rx, ry, fill, a=1, angle=0):
    return (f'<ellipse cx="{x}" cy="{y}" rx="{rx}" ry="{ry}" fill="{color(fill)}" '
            f'opacity="{a}" transform="rotate({angle},{x},{y})"/>')


def dot(x, y, r, fill, a=1):
    return oval(x, y, r, r, fill, a)


def rect(x, y, w, h, r, fill, a=1):
    return f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="{r}" fill="{color(fill)}" opacity="{a}"/>'


def group(drawing, transform="", a=1):
    return f'<g transform="{transform}" opacity="{a}">{drawing}</g>'


def at(drawing, x, y, scale=1, angle=0):
    return group(drawing, f'translate({x} {y}) rotate({angle}) scale({scale})')


def clip(name, d, drawing):
    return f'<clipPath id="{name}"><path d="{d}"/></clipPath><g clip-path="url(#{name})">{drawing}</g>'


def render(name, w, h, drawing, zoom=2, grain=3.2, opaque=False):
    svg = f'<svg xmlns="http://www.w3.org/2000/svg" width="{w}" height="{h}" viewBox="0 0 {w} {h}">{drawing}</svg>'
    png = svg_to_bytes(svg_string=svg, zoom=zoom, skip_system_fonts=True)
    im = Image.open(BytesIO(png)).convert("RGB" if opaque else "RGBA")
    if grain:
        pixels = np.asarray(im).astype(np.int16)
        # Very fine paper texture, registered between poses.
        rng = np.random.default_rng(19)
        pixels[:, :, :3] += rng.normal(0, grain, (*pixels.shape[:2], 1)).astype(np.int16)
        im = Image.fromarray(pixels.clip(0, 255).astype(np.uint8))
    im.save(OUT / f"{name}.webp", quality=93, method=6)
    return im


def flower(x, y, r, petals="fffdf3", center="ffba38", angle=0):
    s = ""
    for i in range(5):
        s += group(oval(0, -6, 4.6, 6.6, petals), f"rotate({i * 72})")
    s += dot(0, 0, 4.8, center) + oval(-1, -1.8, 2.5, 1.5, "ffe798")
    return at(s, x, y, r / 12, angle)


def leaf(x, y, scale, angle, c1, c2):
    s = path("M0 0Q-18 -23 0 -49Q20 -25 0 0", c1)
    s += path("M0 0Q20 -25 0 -49Q4 -23 0 0", c2)
    return at(s, x, y, scale, angle)
