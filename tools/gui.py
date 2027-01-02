"""The atlas every window of the mod is built from. Run from the repository root.

Sprites are drawn at two pixels per interface pixel; Ui.java cuts them into nine parts and stretches the middles.
"""
import math
import random
from PIL import Image, ImageDraw, ImageFilter

OUT = 'src/main/resources/assets/maniak/textures/gui/ui.png'
atlas = Image.new('RGBA', (512, 512), (0, 0, 0, 0))


def clamp(v):
    return max(0, min(255, int(v)))


def noisy(w, h, top, bottom, noise=5, alpha=255, seed=1):
    """A vertical gradient with grain."""
    random.seed(seed)
    im = Image.new('RGBA', (w, h))
    px = im.load()
    for y in range(h):
        t = y / max(1, h - 1)
        for x in range(w):
            k = random.gauss(0, noise)
            px[x, y] = tuple(clamp(a + (b - a) * t + k) for a, b in zip(top, bottom)) + (alpha,)
    return im


def rounded(im, radius):
    mask = Image.new('L', im.size, 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, im.width - 1, im.height - 1), radius, fill=255)
    out = Image.new('RGBA', im.size, (0, 0, 0, 0))
    out.paste(im, (0, 0), mask)
    return out


def rivet(d, x, y):
    d.ellipse((x - 4, y - 4, x + 4, y + 4), fill=(14, 14, 18, 255))
    d.ellipse((x - 3, y - 3, x + 3, y + 3), fill=(120, 124, 138, 255))
    d.ellipse((x - 2, y - 3, x + 1, y), fill=(214, 220, 234, 255))


def frame():
    """96x96, border 32 (16 interface pixels): riveted gunmetal round a dark glass middle."""
    metal = rounded(noisy(96, 96, (104, 108, 122), (46, 48, 58), 7, seed=2), 14)
    d = ImageDraw.Draw(metal)
    d.rounded_rectangle((0, 0, 95, 95), 14, outline=(6, 6, 8, 255), width=2)
    d.rounded_rectangle((2, 2, 93, 93), 12, outline=(178, 184, 200, 255), width=1)
    d.rounded_rectangle((10, 10, 85, 85), 8, fill=(8, 8, 11, 255))
    d.rounded_rectangle((12, 12, 83, 83), 7, outline=(176, 22, 26, 255), width=2)
    glass = noisy(68, 68, (24, 24, 31), (24, 24, 31), 0.4, 238, seed=3)
    metal.paste(glass, (14, 14), rounded(glass, 5))
    for x in (7, 88):
        for y in (7, 88):
            rivet(d, x, y)
    return metal


def header():
    """128x36, border 12: a lacquered plate, drawn in greys so that the code can tint it."""
    im = rounded(noisy(128, 36, (246, 246, 246), (110, 110, 110), 5, seed=4), 10)
    d = ImageDraw.Draw(im)
    gloss = Image.new('RGBA', im.size, (0, 0, 0, 0))
    ImageDraw.Draw(gloss).rounded_rectangle((4, 3, 123, 15), 7, fill=(255, 255, 255, 60))
    im.alpha_composite(gloss)
    d.rounded_rectangle((0, 0, 127, 35), 10, outline=(12, 10, 12, 255), width=2)
    d.rounded_rectangle((2, 2, 125, 33), 8, outline=(255, 255, 255, 150), width=1)
    for x in (9, 118):
        rivet(d, x, 18)
    return im


def button(kind):
    """128x40, border 12: 0 resting, 1 under the mouse, 2 unavailable."""
    top, bottom = (((86, 88, 104), (34, 35, 44)), ((170, 44, 46), (84, 10, 16)), ((56, 56, 60), (38, 38, 42)))[kind]
    im = rounded(noisy(128, 40, top, bottom, 4, seed=5 + kind), 9)
    d = ImageDraw.Draw(im)
    if kind < 2:
        gloss = Image.new('RGBA', im.size, (0, 0, 0, 0))
        ImageDraw.Draw(gloss).rounded_rectangle((4, 3, 123, 17), 6, fill=(255, 255, 255, 34))
        im.alpha_composite(gloss)
    edge = ((170, 174, 192), (255, 170, 120), (90, 90, 96))[kind]
    d.rounded_rectangle((0, 0, 127, 39), 9, outline=(6, 6, 8, 255), width=2)
    d.rounded_rectangle((2, 2, 125, 37), 7, outline=edge + (255,), width=1)
    d.line((12, 34, 115, 34), fill=((176, 22, 26), (255, 208, 96), (60, 60, 64))[kind] + (255,), width=2)
    return im


def slot():
    """36x36: one pocket of an inventory."""
    im = rounded(noisy(36, 36, (92, 94, 108), (164, 170, 188), 4, seed=8), 5)
    d = ImageDraw.Draw(im)
    d.rounded_rectangle((0, 0, 35, 35), 5, outline=(6, 6, 8, 255), width=1)
    inner = noisy(32, 32, (8, 8, 11), (30, 30, 39), 2, seed=9)
    im.paste(inner, (2, 2), rounded(inner, 3))
    d.line((6, 30, 29, 30), fill=(176, 22, 26, 150), width=1)
    return im


def inset():
    """48x48, border 12: a sunken screen."""
    im = rounded(noisy(48, 48, (6, 6, 9), (20, 21, 28), 2, seed=10), 8)
    d = ImageDraw.Draw(im)
    d.rounded_rectangle((0, 0, 47, 47), 8, outline=(4, 4, 6, 255), width=2)
    d.rounded_rectangle((2, 2, 45, 45), 6, outline=(74, 78, 94, 255), width=1)
    return im


def hazard():
    """64x8 tile of warning stripes."""
    im = Image.new('RGBA', (64, 8), (232, 176, 26, 255))
    d = ImageDraw.Draw(im)
    for x in range(-16, 80, 16):
        d.polygon([(x, 0), (x + 8, 0), (x, 8), (x - 8, 8)], fill=(20, 18, 22, 255))
    return im


def glow():
    """64x64 soft white dot, tinted by the code."""
    im = Image.new('RGBA', (64, 64), (255, 255, 255, 0))
    px = im.load()
    for y in range(64):
        for x in range(64):
            d = math.hypot(x - 31.5, y - 31.5) / 32
            px[x, y] = (255, 255, 255, clamp(255 * max(0, 1 - d) ** 2))
    return im


def sheen():
    """32x16 slanted light that runs along the bars."""
    im = Image.new('RGBA', (32, 16), (255, 255, 255, 0))
    px = im.load()
    for y in range(16):
        for x in range(32):
            d = abs(x - 20 + y / 2) / 8
            px[x, y] = (255, 255, 255, clamp(120 * max(0, 1 - d)))
    return im


atlas.paste(frame(), (0, 0))
atlas.paste(header(), (100, 0))
for i in range(3):
    atlas.paste(button(i), (100, 40 + i * 44))
atlas.paste(slot(), (0, 100))
atlas.paste(inset(), (40, 100))
atlas.paste(hazard(), (0, 180))
atlas.paste(glow(), (0, 200))
atlas.paste(sheen(), (70, 200))
atlas.save(OUT)
