#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-3.0-only
"""Generates PadCTS's launcher icons from the 1024x1024 master PNG.

Usage: python3 tools/make_icons.py /path/to/padfont-icon.png
Writes mipmap-{mdpi,hdpi,xhdpi,xxhdpi,xxxhdpi} legacy PNGs, adaptive foreground PNGs
(108dp canvas) and monochrome PNGs, plus docs/icon.png.
"""
import sys
from pathlib import Path

from PIL import Image, ImageDraw, ImageFilter

ROOT = Path(__file__).resolve().parent.parent
LEGACY = {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}
LAYER = {"mdpi": 108, "hdpi": 162, "xhdpi": 216, "xxhdpi": 324, "xxxhdpi": 432}
FG_SCALE = 0.90  # icon covers 97dp of the 108dp adaptive layer; visible mask ~72dp stays interior


def scaled_canvas(master, size, scale):
    inner = round(size * scale)
    im = master.resize((inner, inner), Image.LANCZOS)
    canvas = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    off = (size - inner) // 2
    canvas.paste(im, (off, off))
    return canvas


def circle_mask(im):
    size = im.size[0]
    mask = Image.new("L", (size, size), 0)
    d = ImageDraw.Draw(mask)
    pad = max(1, size // 64)
    d.ellipse((pad, pad, size - pad - 1, size - pad - 1), fill=255)
    out = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    out.paste(im, (0, 0), mask)
    return out


def monochrome(master, size):
    rgb = master.convert("RGB")
    lum = rgb.convert("L")
    # The amber glyph is bright against the dark slate background: use luminance as alpha.
    alpha = lum.point(lambda v: max(0, min(255, int((v - 70) * 255 / 70))))
    alpha = alpha.filter(ImageFilter.GaussianBlur(0.6))
    white = Image.new("RGBA", rgb.size, (255, 255, 255, 255))
    white.putalpha(alpha)
    inner = round(size * FG_SCALE)
    im = white.resize((inner, inner), Image.LANCZOS)
    canvas = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    off = (size - inner) // 2
    canvas.paste(im, (off, off), im)
    return canvas


def main():
    src = Path(sys.argv[1]) if len(sys.argv) > 1 else Path("/workspace/downloads/padcts-icon.png")
    master = Image.open(src).convert("RGB")
    if master.size != (1024, 1024):
        master = master.resize((1024, 1024), Image.LANCZOS)

    for dpi, px in LEGACY.items():
        folder = ROOT / "res" / f"mipmap-{dpi}"
        folder.mkdir(parents=True, exist_ok=True)
        square = master.resize((px, px), Image.LANCZOS).convert("RGBA")
        square.save(folder / "ic_launcher.png", optimize=True)
        circle_mask(square).save(folder / "ic_launcher_round.png", optimize=True)

    for dpi, px in LAYER.items():
        folder = ROOT / "res" / f"mipmap-{dpi}"
        folder.mkdir(parents=True, exist_ok=True)
        scaled_canvas(master, px, FG_SCALE).save(folder / "ic_launcher_foreground.png", optimize=True)
        monochrome(master, px).save(folder / "ic_launcher_monochrome.png", optimize=True)

    docs = ROOT / "docs"
    docs.mkdir(exist_ok=True)
    master.resize((512, 512), Image.LANCZOS).save(docs / "icon.png", optimize=True)
    print("icons written to", ROOT / "res")


if __name__ == "__main__":
    main()
