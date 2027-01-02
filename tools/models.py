"""All block and item models with their material textures. Run from the repository root, after the other tools."""
import json
import math
import random
from PIL import Image, ImageDraw, ImageFont

R = 'src/main/resources/assets/maniak/'
T = 64  # pixels of a material texture


# ------------------------------------------------------------------ materials
def clamp(v):
    return max(0, min(255, int(v)))


def base(color, noise=6, alpha=255, seed=1):
    random.seed(seed)
    im = Image.new('RGBA', (T, T))
    px = im.load()
    for y in range(T):
        for x in range(T):
            k = random.gauss(0, noise)
            px[x, y] = (clamp(color[0] + k), clamp(color[1] + k), clamp(color[2] + k), alpha)
    return im


def shade(im, box, delta):
    px = im.load()
    for y in range(max(0, box[1]), min(T, box[3])):
        for x in range(max(0, box[0]), min(T, box[2])):
            r, g, b, a = px[x, y]
            px[x, y] = (clamp(r + delta), clamp(g + delta), clamp(b + delta), a)


def bevel(im, strength=38, width=3):
    for i in range(width):
        k = strength * (width - i) // width
        shade(im, (i, i, T - i, i + 1), k)
        shade(im, (i, i, i + 1, T - i), k // 2)
        shade(im, (i, T - 1 - i, T - i, T - i), -k)
        shade(im, (T - 1 - i, i, T - i, T - i), -k // 2)


def rivets(im, color):
    d = ImageDraw.Draw(im)
    for x in (7, T - 8):
        for y in (7, T - 8):
            d.ellipse((x - 3, y - 3, x + 3, y + 3), fill=tuple(clamp(c - 45) for c in color) + (255,))
            d.ellipse((x - 2, y - 2, x + 1, y + 1), fill=tuple(clamp(c + 55) for c in color) + (255,))


def scratches(im, n, delta, seed):
    random.seed(seed)
    for _ in range(n):
        x, y, length = random.randrange(T), random.randrange(T), random.randrange(3, 14)
        for i in range(length):
            shade(im, (x + i, y + i // 3, x + i + 1, y + i // 3 + 1), delta)


def grime(im, color, n, seed):
    random.seed(seed)
    px = im.load()
    for _ in range(n):
        cx, cy = random.randrange(T), random.randrange(T)
        for _ in range(40):
            x, y = int(cx + random.gauss(0, 3)) % T, int(cy + random.gauss(0, 3)) % T
            r, g, b, a = px[x, y]
            px[x, y] = ((r * 2 + color[0]) // 3, (g * 2 + color[1]) // 3, (b * 2 + color[2]) // 3, a)


def paint(color, seed, rust=4):
    """Lacquered sheet metal: light from the top, scratches, a little rust, riveted corners."""
    im = base(color, 4, seed=seed)
    for y in range(T):
        shade(im, (0, y, T, y + 1), 16 - 30 * y // T)
    scratches(im, 16, 30, seed + 1)
    grime(im, (110, 62, 30), rust, seed + 2)
    bevel(im)
    rivets(im, color)
    return im


def brushed(color, seed):
    random.seed(seed)
    im = Image.new('RGBA', (T, T))
    px = im.load()
    for y in range(T):
        line = random.gauss(0, 12)
        for x in range(T):
            k = line + random.gauss(0, 4) + 26 * math.sin((x + y) / 14.0)
            px[x, y] = tuple(clamp(c + k) for c in color) + (255,)
    bevel(im, 34, 2)
    return im


def ribbed(color, seed, step=8):
    im = base(color, 4, seed=seed)
    for y in range(0, T, step):
        shade(im, (0, y, T, y + 2), 30)
        shade(im, (0, y + step - 3, T, y + step), -28)
    return im


def wood(color, seed):
    random.seed(seed)
    im = Image.new('RGBA', (T, T))
    px = im.load()
    for y in range(T):
        for x in range(T):
            k = 18 * math.sin(y / 3.0 + 3 * math.sin(x / 19.0)) + random.gauss(0, 5)
            px[x, y] = tuple(clamp(c + k) for c in color) + (255,)
    for y in (0, 21, 42):
        shade(im, (0, y, T, y + 2), -45)
    bevel(im, 26, 2)
    return im


def glow(color, seed):
    im = base(color, 3, seed=seed)
    px = im.load()
    for y in range(T):
        for x in range(T):
            d = math.hypot(x - T / 2, y - T / 2) / T
            r, g, b, a = px[x, y]
            k = max(0, 0.55 - d) * 1.3
            px[x, y] = (clamp(r + (255 - r) * k), clamp(g + (255 - g) * k), clamp(b + (255 - b) * k), a)
    return im


def hazard(seed):
    im = base((228, 176, 24), 5, seed=seed)
    d = ImageDraw.Draw(im)
    for x in range(-T, T * 2, 24):
        d.polygon([(x, 0), (x + 12, 0), (x + 12 - T, T), (x - T, T)], fill=(28, 26, 28, 255))
    grime(im, (90, 60, 40), 6, seed + 1)
    bevel(im, 22, 2)
    return im


def grille(seed):
    im = base((38, 40, 46), 3, seed=seed)
    d = ImageDraw.Draw(im)
    for y in range(4, T, 9):
        d.rounded_rectangle((6, y, T - 7, y + 4), 2, fill=(9, 9, 11, 255))
        d.line((8, y + 5, T - 9, y + 5), fill=(92, 96, 106, 255))
    bevel(im)
    return im


def leather(color, seed):
    im = base(color, 9, seed=seed)
    d = ImageDraw.Draw(im)
    for x in range(4, T - 4, 7):
        for y in (5, T - 7):
            d.line((x, y, x + 4, y), fill=tuple(clamp(c + 70) for c in color) + (255,), width=2)
    grime(im, (30, 18, 12), 8, seed + 1)
    bevel(im, 30)
    return im


MATERIALS = {
    'red': paint((182, 34, 32), 11), 'yellow': paint((226, 172, 30), 12), 'blue': paint((36, 82, 160), 13),
    'green': paint((48, 122, 62), 14), 'olive': paint((92, 104, 60), 15, 7), 'white': paint((220, 222, 228), 16, 2),
    'gray': paint((104, 110, 122), 17), 'dark': paint((44, 46, 54), 18, 2), 'orange': paint((214, 106, 24), 19),
    'purple': paint((104, 48, 140), 20), 'rusty': paint((96, 78, 70), 21, 22),
    'steel': brushed((150, 156, 168), 22), 'chrome': brushed((204, 210, 222), 23), 'iron': brushed((90, 92, 100), 24),
    'gold': brushed((216, 166, 46), 25), 'brass': brushed((176, 134, 62), 26), 'copper': brushed((182, 100, 60), 27),
    'rubber': ribbed((30, 30, 34), 28, 10), 'ribs': ribbed((120, 124, 134), 29), 'wood': wood((138, 90, 48), 30),
    'darkwood': wood((86, 52, 30), 31), 'leather': leather((118, 70, 38), 32), 'blackleather': leather((40, 34, 32), 33),
    'cloth': base((226, 222, 208), 9, seed=34), 'burlap': leather((158, 126, 76), 35), 'bone': base((214, 204, 176), 8, seed=36),
    'blood': base((124, 10, 12), 14, seed=37), 'glass': glow((110, 176, 214), 38), 'glow_green': glow((52, 232, 92), 39),
    'glow_red': glow((236, 40, 34), 40), 'glow_amber': glow((255, 170, 30), 41), 'glow_cyan': glow((44, 214, 240), 42),
    'glow_white': glow((236, 244, 255), 43), 'glow_purple': glow((170, 70, 240), 44), 'hazard': hazard(45),
    'grille': grille(46), 'black': base((16, 16, 20), 3, seed=47),
}


def art(name, background, painter):
    im = base(background, 3, seed=sum(map(ord, name)))
    painter(ImageDraw.Draw(im))
    im.save(R + f'textures/blocks/m_{name}.png')


FONT = ImageFont.load_default()


def text(d, at, value, color, scale=1):
    d.text(at, value, fill=color, font=FONT)


def screen_off(d):
    d.rectangle((0, 0, 63, 63), fill=(12, 14, 18, 255))
    d.polygon([(6, 6), (26, 6), (8, 30)], fill=(30, 36, 46, 255))


def screen_win(d):
    d.rectangle((0, 0, 63, 63), fill=(6, 26, 14, 255))
    d.rectangle((0, 0, 63, 8), fill=(30, 130, 60, 255))
    random.seed(5)
    for y in range(12, 58, 6):
        x = 4
        while x < 52:
            w = random.randrange(3, 12)
            d.rectangle((x, y, min(58, x + w), y + 2), fill=(70, 255, 130, 255))
            x += w + 4
    d.rectangle((18, 22, 45, 44), fill=(6, 26, 14, 255), outline=(255, 190, 40, 255), width=2)
    d.arc((26, 25, 37, 37), 180, 360, fill=(255, 190, 40, 255), width=3)
    d.rectangle((24, 31, 39, 41), fill=(255, 190, 40, 255))


def screen_done(d):
    d.rectangle((0, 0, 63, 63), fill=(8, 60, 110, 255))
    d.ellipse((16, 12, 47, 43), outline=(120, 255, 160, 255), width=4)
    d.line([(23, 28), (30, 35), (42, 20)], fill=(120, 255, 160, 255), width=5)
    d.rectangle((10, 50, 53, 55), fill=(120, 255, 160, 255))


def keys(d):
    for row in range(4):
        for col in range(9):
            x, y = 3 + col * 6 + row, 8 + row * 12
            d.rectangle((x, y, x + 4, y + 8), fill=(30, 32, 38, 255))
            d.line((x, y, x + 4, y), fill=(120, 126, 140, 255))


def radar(d):
    d.rectangle((0, 0, 63, 63), fill=(4, 30, 16, 255))
    for r in (10, 20, 29):
        d.ellipse((32 - r, 32 - r, 32 + r, 32 + r), outline=(40, 170, 80, 255))
    d.line((32, 2, 32, 61), fill=(30, 120, 60, 255))
    d.line((2, 32, 61, 32), fill=(30, 120, 60, 255))
    d.line((32, 32, 54, 14), fill=(150, 255, 170, 255), width=2)
    d.ellipse((42, 36, 47, 41), fill=(255, 220, 60, 255))


def dial(d):
    d.ellipse((2, 2, 61, 61), fill=(232, 228, 210, 255), outline=(40, 40, 46, 255), width=4)
    for a in range(-135, 140, 30):
        c, s = math.sin(math.radians(a)), -math.cos(math.radians(a))
        d.line((32 + c * 20, 32 + s * 20, 32 + c * 26, 32 + s * 26), fill=(40, 40, 46, 255), width=2)
    d.arc((8, 8, 55, 55), -10, 45, fill=(200, 40, 40, 255), width=5)
    d.line((32, 32, 46, 18), fill=(200, 30, 30, 255), width=3)
    d.ellipse((28, 28, 36, 36), fill=(40, 40, 46, 255))


def helipad(d):
    d.rectangle((0, 0, 63, 63), outline=(232, 190, 30, 255), width=4)
    d.ellipse((7, 7, 56, 56), outline=(236, 236, 240, 255), width=4)
    for x in (20, 39):
        d.rectangle((x, 18, x + 5, 45), fill=(236, 236, 240, 255))
    d.rectangle((24, 29, 40, 34), fill=(236, 236, 240, 255))


def neutral(d):
    d.rectangle((0, 0, 63, 63), outline=(30, 70, 140, 255), width=5)
    d.ellipse((8, 8, 55, 55), outline=(90, 200, 255, 255), width=3)
    d.polygon([(32, 14), (50, 31), (44, 31), (44, 48), (36, 48), (36, 38), (28, 38), (28, 48), (20, 48), (20, 31), (14, 31)],
              fill=(230, 244, 255, 255))


def spawn_person(d):
    d.rectangle((0, 0, 63, 63), outline=(16, 60, 30, 255), width=5)
    d.ellipse((8, 8, 55, 55), outline=(110, 255, 130, 255), width=3)
    d.ellipse((27, 15, 37, 25), fill=(230, 255, 230, 255))
    d.rectangle((24, 27, 40, 39), fill=(230, 255, 230, 255))
    d.rectangle((25, 40, 30, 50), fill=(230, 255, 230, 255))
    d.rectangle((34, 40, 39, 50), fill=(230, 255, 230, 255))


def pentagram(d):
    d.rectangle((0, 0, 63, 63), fill=(26, 14, 18, 255))
    d.ellipse((3, 3, 60, 60), outline=(236, 60, 24, 255), width=3)
    d.ellipse((8, 8, 55, 55), outline=(150, 26, 16, 255))
    pts = [(32 + 26 * math.sin(math.radians(a)), 32 - 26 * math.cos(math.radians(a))) for a in (180, 324, 108, 252, 36)]
    d.line(pts + [pts[0]], fill=(255, 130, 30, 255), width=3)


def loot(d):
    d.rectangle((0, 0, 63, 63), outline=(150, 110, 20, 255), width=5)
    d.ellipse((12, 12, 51, 51), outline=(255, 210, 60, 255), width=3)
    d.rectangle((28, 20, 35, 36), fill=(255, 224, 90, 255))
    d.rectangle((28, 40, 35, 46), fill=(255, 224, 90, 255))


def reader(on):
    def painter(d):
        d.rectangle((6, 4, 57, 59), fill=(26, 28, 34, 255), outline=(170, 176, 190, 255), width=2)
        d.rectangle((12, 9, 51, 22), fill=((40, 200, 90) if on else (190, 36, 36)) + (255,))
        text(d, (20, 10), 'OPEN' if on else 'LOCK', (255, 255, 255, 255))
        for y in range(27, 46, 7):
            for x in (15, 28, 41):
                d.rectangle((x, y, x + 8, y + 4), fill=(186, 190, 204, 255))
        d.rectangle((12, 50, 51, 53), fill=(5, 5, 8, 255))
    return painter


def terminal(d):
    d.rectangle((0, 0, 63, 63), fill=(10, 16, 12, 255))
    for i, w in enumerate((34, 22, 40, 16, 28, 36)):
        y = 6 + i * 9
        d.polygon([(4, y), (9, y + 3), (4, y + 6)], fill=(255, 170, 30, 255))
        d.rectangle((13, y + 1, 13 + w, y + 4), fill=(90, 255, 130, 255))


for n, p in (('screen_off', screen_off), ('screen_win', screen_win), ('screen_done', screen_done), ('keys', keys),
             ('radar', radar), ('dial', dial), ('helipad', helipad), ('neutral', neutral), ('spawn_person', spawn_person),
             ('pentagram', pentagram), ('loot', loot), ('reader_off', reader(False)), ('reader_on', reader(True)),
             ('terminal', terminal)):
    art(n, (40, 42, 50), p)
for name, im in MATERIALS.items():
    im.save(R + f'textures/blocks/m_{name}.png')

# ------------------------------------------------------------------ model building
FACES = ('north', 'south', 'east', 'west', 'up', 'down')


def span(a, b):
    """Texture coordinates that follow the size of a face, so nothing is stretched."""
    size = min(16, b - a)
    start = a % 16
    if start + size > 16:
        start = 16 - size
    return round(start, 2), round(start + size, 2)


class Model:
    def __init__(self):
        self.elements = []

    def box(self, x1, y1, z1, x2, y2, z2, mat, rot=None, faces=None, fit=False):
        f = {}
        for face in FACES:
            if face in ('north', 'south'):
                u, v = span(x1, x2), span(16 - y2, 16 - y1)
            elif face in ('east', 'west'):
                u, v = span(z1, z2), span(16 - y2, 16 - y1)
            else:
                u, v = span(x1, x2), span(z1, z2)
            uv = [0, 0, 16, 16] if fit else [u[0], v[0], u[1], v[1]]
            f[face] = {'texture': '#' + mat, 'uv': uv}
        for face, m in (faces or {}).items():
            f[face] = {'texture': '#' + m, 'uv': [0, 0, 16, 16]}
        e = {'from': [round(v, 3) for v in (x1, y1, z1)], 'to': [round(v, 3) for v in (x2, y2, z2)], 'faces': f}
        if rot:
            axis, angle, origin = rot
            e['rotation'] = {'origin': origin, 'axis': axis, 'angle': angle}
        self.elements.append(e)
        return self

    def soft(self, x1, y1, z1, x2, y2, z2, mat, r=0.5):
        """A box with its edges cut back."""
        self.box(x1, y1 + r, z1 + r, x2, y2 - r, z2 - r, mat)
        self.box(x1 + r, y1, z1 + r, x2 - r, y2, z2 - r, mat)
        return self.box(x1 + r, y1 + r, z1, x2 - r, y2 - r, z2, mat)

    def tube(self, axis, a, b, ca, cb, r, mat):
        """An eight sided rod along an axis from a to b, centred on (ca, cb) in the other two."""
        k = r * 0.924
        for turn, shrink in ((0, 0), (45, 0.012)):
            lo, hi = a + shrink, b - shrink
            for w, h in ((k, k * 0.414), (k * 0.414, k)):
                e = 0.004 if w < h else 0
                if axis == 'x':
                    self.box(lo + e, ca - w, cb - h, hi - e, ca + w, cb + h, mat,
                             ('x', turn, [8, ca, cb]) if turn else None)
                elif axis == 'y':
                    self.box(ca - w, lo + e, cb - h, ca + w, hi - e, cb + h, mat,
                             ('y', turn, [ca, 8, cb]) if turn else None)
                else:
                    self.box(ca - w, cb - h, lo + e, ca + w, cb + h, hi - e, mat,
                             ('z', turn, [ca, cb, 8]) if turn else None)
        return self

    def save(self, path, display=None, parent=None, particle=None):
        used = sorted({f['texture'][1:] for e in self.elements for f in e['faces'].values()})
        textures = {m: f'maniak:blocks/m_{m}' for m in used}
        textures['particle'] = textures[particle or used[0]]
        data = {'textures': textures, 'elements': self.elements}
        if parent:
            data['parent'] = parent
        if display:
            data['display'] = display
        json.dump(data, open(R + path, 'w'), separators=(',', ':'))


def dump(path, data):
    json.dump(data, open(R + path, 'w'), separators=(',', ':'))


def block(name, model, item=True, display=None):
    model.save(f'models/block/{name}.json', display, parent='block/block')
    if item:
        dump(f'models/item/{name}.json', {'parent': f'maniak:block/{name}'})


# ------------------------------------------------------------------ generator
def generator(on):
    m = Model()
    for z in (2.5, 12):
        m.tube('x', 0, 16, 1.2, z + 0.75, 0.9, 'iron')  # skid tubes
    m.soft(0.5, 1.8, 2, 15.5, 3, 14, 'dark', 0.3)
    m.soft(1, 3, 3.5, 9.5, 10, 12.5, 'red', 0.8)  # engine block
    for i in range(5):
        m.box(1.6 + i * 1.5, 3.4, 3, 2.4 + i * 1.5, 8.4, 13, 'ribs')
    m.soft(1.5, 10.2, 3, 10.5, 14, 13, 'yellow', 1.0)  # tank
    m.tube('y', 14, 15, 4, 8, 1.3, 'chrome').tube('y', 15, 15.6, 4, 8, 1.6, 'rubber')
    m.box(1.45, 11.3, 5, 1.6, 12.8, 11, 'hazard')
    m.tube('x', 9.5, 14.6, 6.3, 8, 3.2, 'gray')  # alternator
    m.tube('x', 14.6, 15.4, 6.3, 8, 2.4, 'iron').tube('x', 15.4, 15.8, 6.3, 8, 0.9, 'chrome')
    m.soft(10.6, 9.8, 3, 15, 14.4, 8, 'dark', 0.5)  # control box
    m.box(11.2, 11.6, 2.8, 13, 13.6, 3, 'dial', faces={'north': 'dial'})
    m.box(13.5, 12.5, 2.6, 14.4, 13.4, 3, 'glow_green' if on else 'glow_red')
    m.box(13.5, 10.6, 2.5, 14.3, 11.8, 3, 'glow_white' if on else 'black')
    m.tube('y', 3, 14.8, 2.2, 13.4, 0.8, 'rusty').tube('y', 14.8, 15.6, 2.2, 13.4, 1.15, 'iron')  # exhaust
    m.tube('z', 12.5, 14.2, 2.2, 4.5, 0.8, 'rusty')
    for x in (0.6, 15):
        m.box(x, 3, 2.2, x + 0.5, 15.2, 2.9, 'chrome').box(x, 3, 13.1, x + 0.5, 15.2, 13.8, 'chrome')
        m.box(x, 15.2, 2.2, x + 0.5, 15.8, 13.8, 'chrome')
    m.tube('x', 0.6, 15.5, 15.5, 2.55, 0.45, 'chrome')
    m.box(9.8, 3, 11.5, 10.4, 10, 12.1, 'glow_amber' if on else 'copper', ('x', 22.5, [10, 6.5, 11.8]))
    return m


block('generator_off', generator(False), False)
block('generator_on', generator(True), False)
dump('models/item/generator.json', {'parent': 'maniak:block/generator_off'})


# ------------------------------------------------------------------ computer
def computer(screen):
    m = Model()
    m.soft(0, 7.6, 1, 16, 9, 15, 'darkwood', 0.3)  # desk
    for x in (0.6, 14.2):
        for z in (1.6, 13.2):
            m.box(x, 0, z, x + 1.2, 7.6, z + 1.2, 'iron')
        m.box(x + 0.2, 2, 2.8, x + 1, 2.8, 13.2, 'iron')
    m.soft(2, 10.4, 9, 14, 17.6, 11, 'dark', 0.4)  # monitor
    m.box(2.6, 11, 8.9, 13.4, 17, 9, screen, faces={'north': screen})
    m.box(3, 11.4, 11, 13, 16.6, 12, 'gray')
    m.box(7, 9, 10, 9, 11, 11.4, 'dark').soft(5, 9, 8.8, 11, 9.6, 12.6, 'dark', 0.2)
    m.box(12.6, 10.55, 8.85, 13.2, 10.85, 9.1, 'glow_red' if screen == 'screen_off' else 'glow_green')
    m.soft(2.4, 9, 2, 11.6, 9.9, 6, 'dark', 0.3)  # keyboard
    m.box(2.8, 9.9, 2.3, 11.2, 9.95, 5.7, 'keys', faces={'up': 'keys'})
    m.soft(12.6, 9, 3, 14.4, 10, 5.6, 'gray', 0.4).box(13.3, 10, 3.2, 13.7, 10.2, 4.2, 'glow_cyan')
    m.soft(10.8, 0.4, 7, 14, 7, 13.6, 'gray', 0.5)  # tower
    m.box(11.4, 1.4, 6.85, 13.4, 3.6, 7, 'grille', faces={'north': 'grille'})
    m.box(12, 5.4, 6.8, 12.8, 6.2, 7, 'glow_cyan')
    m.tube('y', 9, 11.2, 1.4, 4, 0.9, 'white').box(1.1, 10.4, 4.6, 1.7, 11.2, 5.3, 'white')  # mug
    m.box(12, 7, 13.6, 12.5, 12, 14.1, 'black').box(8, 11.5, 12, 12.5, 12, 14.1, 'black')  # cables
    return m


for state, screen in (('off', 'screen_off'), ('win', 'screen_win'), ('done', 'screen_done')):
    block('computer_' + state, computer(screen), False)
dump('models/item/computer.json', {'parent': 'maniak:block/computer_win'})


# ------------------------------------------------------------------ locker and wardrobe
def cabinet(upper, mat, trim, glass):
    m = Model()
    m.box(1, 0, 13.6, 15, 16, 14.6, mat)
    for x in (1, 14):
        m.box(x, 0, 2.6, x + 1, 16, 13.6, mat)
        m.box(x - 0.3, 0, 2.3, x + 1.3, 16, 3.3, trim)
        m.box(x - 0.3, 0, 13.9, x + 1.3, 16, 14.9, trim)
    m.box(7.6, 0, 2.4, 8.4, 16, 3, trim)
    for x1, x2, handle in ((2, 7.6, 6.2), (8.4, 14, 8.9)):
        m.box(x1 + 0.15, 0.4 if not upper else 0, 2.7, x2 - 0.15, 16 if not upper else 15.6, 3.4, mat)
        if upper:
            if glass:
                m.box(x1 + 1, 3, 2.55, x2 - 1, 13, 2.7, 'glass')
                m.box(x1 + 0.8, 2.8, 2.45, x2 - 0.8, 3.2, 2.7, trim).box(x1 + 0.8, 12.8, 2.45, x2 - 0.8, 13.2, 2.7, trim)
            else:
                for i in range(5):
                    m.box(x1 + 0.9, 7 + i * 1.5, 2.45, x2 - 0.9, 7.6 + i * 1.5, 2.7, 'black')
                    m.box(x1 + 0.9, 7.6 + i * 1.5, 2.3, x2 - 0.9, 7.9 + i * 1.5, 2.7, 'steel')
            m.box(handle, 0.6, 1.6, handle + 0.9, 3, 2.7, 'chrome')
        else:
            m.box(x1 + 0.7, 2, 2.5, x2 - 0.7, 13, 2.7, trim if glass else 'dark')
            m.box(x1 + 1.1, 2.4, 2.4, x2 - 1.1, 12.6, 2.6, mat)
            m.box(handle, 12.5, 1.6, handle + 0.9, 16, 2.7, 'chrome')
        for y in (2, 12):
            x = x1 + 0.15 if x1 < 8 else x2 - 0.55
            m.box(x, y, 2.3, x + 0.4, y + 2, 2.7, 'steel')
    if upper:
        m.soft(0.3, 15.4, 2, 15.7, 16.8, 15.2, trim, 0.4)
        if glass:
            m.box(5, 16.8, 2.4, 11, 18.4, 3.2, trim).box(6.5, 18.4, 2.5, 9.5, 19.6, 3.1, 'gold')
        else:
            m.box(6, 14, 2.45, 10, 15.2, 2.7, 'white')
    else:
        m.soft(0.3, 0, 2, 15.7, 1.2, 15.2, trim, 0.4)
    return m


for half, up in (('lower', False), ('upper', True)):
    block('locker_' + half, cabinet(up, 'olive', 'iron', False), False)
    block('wardrobe_' + half, cabinet(up, 'darkwood', 'brass', True), False)
dump('models/item/locker.json', {'parent': 'maniak:block/locker_lower'})
dump('models/item/wardrobe.json', {'parent': 'maniak:block/wardrobe_lower'})


# ------------------------------------------------------------------ floor marks, altar, vent
def plate(face, rim, lamp):
    m = Model()
    m.box(0, 0, 0, 16, 0.8, 16, 'dark')
    m.box(2, 0.8, 2, 14, 1.0, 14, face, faces={'up': face})
    for a, b in ((0, 1.4), (14.6, 16)):
        m.box(a, 0.8, 1.4, b, 1.5, 14.6, rim).box(1.4, 0.8, a, 14.6, 1.5, b, rim)
    for x in (0, 14):
        for z in (0, 14):
            m.soft(x, 0.8, z, x + 2, 2.2, z + 2, 'iron', 0.3).box(x + 0.6, 2.2, z + 0.6, x + 1.4, 2.6, z + 1.4, lamp)
    return m


block('loot_spawn', plate('loot', 'brass', 'glow_amber'))
block('neutral_spawn', plate('neutral', 'steel', 'glow_cyan'))
block('helipad', plate('helipad', 'hazard', 'glow_green'))

m = Model()  # player spawn: a full glowing block
m.box(1.5, 1.5, 1.5, 14.5, 14.5, 14.5, 'green')
for x in (0, 13.5):
    for z in (0, 13.5):
        m.soft(x, 0, z, x + 2.5, 16, z + 2.5, 'steel', 0.6)
for y in (0, 14):
    m.box(2.5, y, 0.4, 13.5, y + 2, 2, 'iron').box(2.5, y, 14, 13.5, y + 2, 15.6, 'iron')
    m.box(0.4, y, 2.5, 2, y + 2, 13.5, 'iron').box(14, y, 2.5, 15.6, y + 2, 13.5, 'iron')
m.box(2.5, 14.5, 2.5, 13.5, 16, 13.5, 'spawn_person', faces={'up': 'spawn_person'})
for f in ((3, 3, 1.3, 13, 13, 1.5, 'north'), (3, 3, 14.5, 13, 13, 14.7, 'south'), (1.3, 3, 3, 1.5, 13, 13, 'west'),
          (14.5, 3, 3, 14.7, 13, 13, 'east')):
    m.box(*f[:6], 'spawn_person', faces={f[6]: 'spawn_person'})
block('player_spawn', m)

m = Model()  # maniac altar
m.soft(0, 0, 0, 16, 3, 16, 'iron', 0.5).soft(1.5, 3, 1.5, 14.5, 4.5, 14.5, 'rusty', 0.4)
m.box(3, 4.5, 3, 13, 11, 13, 'black')
for f in ((4, 5, 2.8, 12, 10.5, 3, 'north'), (4, 5, 13, 12, 10.5, 13.2, 'south'), (2.8, 5, 4, 3, 10.5, 12, 'west'),
          (13, 5, 4, 13.2, 10.5, 12, 'east')):
    m.box(*f[:6], 'pentagram', faces={f[6]: 'pentagram'})
m.soft(1, 11, 1, 15, 13.6, 15, 'rusty', 0.6)
m.box(2.5, 13.6, 2.5, 13.5, 16, 13.5, 'pentagram', faces={'up': 'pentagram'})
for x in (0.4, 13.6):
    for z in (0.4, 13.6):
        m.tube('y', 3, 17, x + 1, z + 1, 0.9, 'blackleather').soft(x, 17, z, x + 2, 19, z + 2, 'bone', 0.5)
        m.box(x + 0.7, 19, z + 0.7, x + 1.3, 20.8, z + 1.3, 'bone')
for i in range(6):
    m.box(3 + i * 1.8, 12.4 - math.sin(i / 5 * math.pi) * 1.6, 0.3, 4.4 + i * 1.8, 13.2 - math.sin(i / 5 * math.pi) * 1.6,
          0.9, 'gold')
m.soft(6.6, 6, 1.4, 9.4, 9, 2.8, 'bone', 0.5)
m.box(7, 7.3, 1.2, 7.7, 8.1, 1.4, 'glow_red').box(8.3, 7.3, 1.2, 9, 8.1, 1.4, 'glow_red')
block('maniac_spawn', m)

m = Model()  # vent grate
for a, b in ((0, 2), (14, 16)):
    m.box(a, 0, 0, b, 16, 2, 'gray').box(2, a, 0, 14, b, 2, 'gray')
for i in range(5):
    m.box(2, 2.7 + i * 2.4, 0.6, 14, 3.7 + i * 2.4, 1.8, 'steel', ('x', 22.5, [8, 3.2 + i * 2.4, 1.2]))
m.box(7.6, 2, 0.2, 8.4, 14, 0.7, 'iron')
for x in (0.5, 14.3):
    for y in (0.5, 14.3):
        m.box(x, y, -0.3, x + 1.2, y + 1.2, 0, 'chrome')
block('vent', m)

m = Model()  # meat hook
m.soft(3, 0, 3, 13, 1.5, 13, 'iron', 0.4).soft(5, 1.5, 9.5, 11, 3, 14.5, 'rusty', 0.4)
m.tube('y', 3, 30, 8, 12, 1.2, 'darkwood')
for y in (8, 18):
    m.tube('y', y, y + 1.4, 8, 12, 1.55, 'iron')
m.soft(6.6, 28.8, 4, 9.4, 31.4, 13.6, 'darkwood', 0.4)
m.box(7.5, 22, 9.6, 8.5, 29, 10.6, 'iron', ('x', -45, [8, 29, 10]))
for i in range(4):
    y = 26.6 - i * 1.3
    if i % 2:
        m.box(7.7, y, 4.9, 8.3, y + 1.7, 6.7, 'steel')
    else:
        m.box(7.0, y, 5.5, 9.0, y + 1.7, 6.1, 'steel')
m.box(7.5, 28, 5.4, 8.5, 29, 6.4, 'iron')
m.tube('y', 18.6, 22.4, 8, 5.8, 0.55, 'chrome').tube('z', 5.8, 8.6, 8, 18.8, 0.55, 'chrome')
m.tube('y', 18.8, 21, 8, 8.6, 0.45, 'chrome').box(7.75, 21, 8.35, 8.25, 22, 8.85, 'blood')
m.box(7.3, 18.1, 6.3, 8.7, 18.6, 8, 'blood')
model_hook = m
block('hook', m, False)
model_hook.save('models/item/hook.json', {'gui': {'rotation': [30, 45, 0], 'translation': [0, -3, 0], 'scale': [0.42] * 3},
                                          'ground': {'scale': [0.3] * 3}})


# ------------------------------------------------------------------ reader, command block, radio, monitor, ride icons
def card_reader(state):
    m = Model()
    m.soft(1, 0, 1, 15, 16, 15, 'gray', 0.8)
    m.box(2.5, 1.5, 0.4, 13.5, 14.5, 1, state, faces={'north': state})
    m.soft(3, 0.6, -0.2, 13, 1.8, 1, 'chrome', 0.2).box(4, 14.6, 0.2, 12, 15.4, 1, 'glow_green' if state.endswith('on') else 'glow_red')
    for f in ((0.6, 4, 4, 1, 12, 12, 'grille'), (15, 4, 4, 15.4, 12, 12, 'grille')):
        m.box(*f[:6], f[6])
    return m


block('card_reader', card_reader('reader_off'))
block('card_reader_on', card_reader('reader_on'), False)

m = Model()  # command chain block
m.box(1.5, 1.5, 1.5, 14.5, 14.5, 14.5, 'orange')
for x in (0, 13):
    for y in (0, 13):
        m.soft(x, y, 0, x + 3, y + 3, 16, 'dark', 0.6)
        m.soft(0, y, x, 16, y + 3, x + 3, 'dark', 0.6)
    for z in (0, 13):
        m.box(x + 0.2, 3, z + 0.2, x + 2.8, 13, z + 2.8, 'dark')
for f in ((3.5, 3.5, 1, 12.5, 12.5, 1.5, 'north'), (3.5, 3.5, 14.5, 12.5, 12.5, 15, 'south'), (1, 3.5, 3.5, 1.5, 12.5, 12.5, 'west'),
          (14.5, 3.5, 3.5, 15, 12.5, 12.5, 'east')):
    m.box(*f[:6], 'terminal', faces={f[6]: 'terminal'})
m.soft(5, 14.5, 5, 11, 15.6, 11, 'chrome', 0.3).box(6.5, 15.6, 6.5, 9.5, 16.4, 9.5, 'glow_amber')
block('macro_block', m)

m = Model()  # radio station with its mast
m.soft(0.5, 0, 2, 15.5, 1.2, 14, 'iron', 0.3)
m.soft(1, 1.2, 4, 12.5, 11, 12.5, 'olive', 0.8)
m.box(2, 6.2, 3.8, 7.6, 10, 4, 'radar', faces={'north': 'radar'})
m.box(8.4, 7.4, 3.8, 11.6, 10.2, 4, 'dial', faces={'north': 'dial'})
m.box(2, 2, 3.7, 7.6, 5.4, 4, 'grille', faces={'north': 'grille'})
for i in range(3):
    for k in range(2):
        m.box(8.4 + i * 1.2, 2.2 + k * 1.5, 3.4, 9.3 + i * 1.2, 3.2 + k * 1.5, 4, 'chrome')
m.tube('z', 2.9, 4, 9, 6.2, 0.8, 'rubber').box(10.6, 5.4, 3.6, 11.6, 6.4, 4, 'glow_green')
m.soft(12.8, 2.5, 4.5, 14, 8, 6.5, 'black', 0.4).box(13.1, 1.2, 5, 13.7, 2.5, 5.6, 'black')  # hand microphone
for x, z in ((12.8, 9), (14.8, 9), (12.8, 11), (14.8, 11)):
    m.box(x, 1.2, z, x + 0.5, 26, z + 0.5, 'red')
for y in range(3, 26, 4):
    mat = 'white' if (y // 4) % 2 else 'red'
    m.box(12.8, y, 9, 15.3, y + 0.5, 9.5, mat).box(12.8, y, 11, 15.3, y + 0.5, 11.5, mat)
    m.box(12.8, y, 9, 13.3, y + 0.5, 11.5, mat).box(14.8, y, 9, 15.3, y + 0.5, 11.5, mat)
m.tube('y', 26, 31, 14, 10.25, 0.35, 'chrome').soft(13.3, 31, 9.55, 14.7, 32, 10.95, 'glow_red', 0.3)
m.tube('z', 9.4, 10.6, 18.4, 14, 2.4, 'white').tube('z', 8, 9.4, 18.4, 14, 0.5, 'iron')
m.box(15, 13.5, 10.6, 18.9, 14.5, 11.2, 'iron')
block('radio', m, True, {'gui': {'rotation': [30, 225, 0], 'translation': [0, -3, 0], 'scale': [0.42] * 3}})

m = Model()  # monitor icon (the real screen is drawn in the world)
m.soft(3, 0, 6, 13, 1, 11, 'dark', 0.3).box(7, 1, 8, 9, 5, 9.5, 'steel')
m.soft(0, 4, 7, 16, 15, 9.5, 'dark', 0.6).box(1, 5, 6.8, 15, 14, 7, 'terminal', faces={'north': 'terminal'})
block('monitor', m)

m = Model()  # ferris wheel icon
for i in range(8):
    a = i * math.pi / 4
    x, y = 8 + 6.2 * math.sin(a), 9 + 6.2 * math.cos(a)
    m.soft(x - 1.3, y - 1.3, 7, x + 1.3, y + 1.3, 9.6, ('red', 'yellow', 'blue', 'green', 'purple', 'orange')[i % 6], 0.4)
for angle in (0, 45, -45):
    m.box(2, 8.7, 8, 14, 9.3, 8.6, 'white', ('z', angle, [8, 9, 8]) if angle else None)
m.box(7.7, 3, 8.05, 8.3, 15, 8.55, 'white').tube('z', 6.8, 9.8, 8, 9, 1.4, 'chrome')
m.box(5, 0, 7.5, 6, 9.5, 8.5, 'steel', ('z', -22.5, [5.5, 0, 8])).box(10, 0, 7.5, 11, 9.5, 8.5, 'steel', ('z', 22.5, [10.5, 0, 8]))
block('ferris_wheel', m)


# ------------------------------------------------------------------ 3d coaster track
def ties(m, lift):
    """Sleepers and two tube rails running along z; lift is the height as a function of z."""
    for i in range(5):
        z = 0.6 + i * 3.2
        m.box(1, lift(z), z, 15, lift(z) + 1, z + 1.6, 'iron')
    for k in range(8):
        z = k * 2
        h = lift(z + 1)
        for x in (3.2, 12.8):
            m.box(x - 0.8, h + 1.1, z, x + 0.8, h + 2.5, z + 2, 'red')
            m.box(x - 0.45, h + 2.5, z, x + 0.45, h + 2.85, z + 2, 'chrome')
    return m


block('coaster_flat', ties(Model(), lambda z: 0), False)
block('coaster_ne', ties(Model(), lambda z: max(0, min(15.5, 16 - z))), False)
block('coaster_sw', ties(Model(), lambda z: max(0, min(15.5, z))), False)
m = Model()  # turn from south to east, around the corner (16, 16)
for i in range(1, 12, 2):
    a = math.radians(180 + i * 7.5)
    cx, cz = 16 + 8 * math.cos(a), 16 + 8 * math.sin(a)
    angle = 45 if i in (5, 7) else 0
    if i < 6:
        m.box(cx - 6.5, 0, cz - 0.7, cx + 6.5, 1, cz + 0.7, 'iron', ('y', -22.5, [cx, 0, cz]) if i > 2 else None)
    else:
        m.box(cx - 0.7, 0.02, cz - 6.5, cx + 0.7, 1.02, cz + 6.5, 'iron', ('y', 22.5, [cx, 0, cz]) if i < 10 else None)
for radius in (3.2, 12.8):
    steps = 14
    for i in range(steps):
        a = math.radians(180 + (i + 0.5) * 90 / steps)
        x, z = 16 + radius * math.cos(a), 16 + radius * math.sin(a)
        half = radius * math.pi / 2 / steps / 2 + 0.15
        up = 1.1 + i * 0.004
        if i < steps / 2:
            m.box(x - 0.8, up, z - half, x + 0.8, up + 1.4, z + half, 'red')
            m.box(x - 0.45, up + 1.4, z - half, x + 0.45, up + 1.75, z + half, 'chrome')
        else:
            m.box(x - half, up, z - 0.8, x + half, up + 1.4, z + 0.8, 'red')
            m.box(x - half, up + 1.4, z - 0.45, x + half, up + 1.75, z + 0.45, 'chrome')
block('coaster_curved', m, False)
m = ties(Model(), lambda z: 0)
m.save('models/item/coaster_rail.json', {'gui': {'rotation': [30, 45, 0], 'translation': [0, 2, 0], 'scale': [0.62] * 3},
                                         'ground': {'scale': [0.3] * 3},
                                         'thirdperson_righthand': {'rotation': [20, 0, 0], 'scale': [0.35] * 3}})


# ------------------------------------------------------------------ items
def item(name, m, hold=None, gui=0.95, gui_turn=(30, 45, 0), lift=0):
    """hold: (scale, x turn, y turn, z turn, translation) for the third person hand."""
    scale, rx, ry, rz, move = hold or (0.6, 0, -90, 0, (0, 2.5, 0.5))
    display = {'gui': {'rotation': list(gui_turn), 'translation': [0, lift, 0], 'scale': [gui] * 3},
               'ground': {'translation': [0, 2, 0], 'scale': [0.5] * 3},
               'fixed': {'rotation': [0, 90, 0], 'scale': [0.8] * 3},
               'thirdperson_righthand': {'rotation': [rx, ry, rz], 'translation': list(move), 'scale': [scale] * 3},
               'firstperson_righthand': {'rotation': [0, -75, 8], 'translation': [0, 2.5, 0], 'scale': [scale] * 3}}
    m.save(f'models/item/{name}.json', display)


# tool box, carried by its handle: the handle sits in the fist and the box hangs below
m = Model()
m.soft(1, 0, 4.5, 15, 6.5, 11.5, 'red', 0.7).soft(0.7, 6.5, 4.2, 15.3, 9, 11.8, 'red', 0.7)
m.box(0.6, 6.3, 4.1, 15.4, 6.9, 11.9, 'chrome')
for x in (3.5, 11):
    m.box(x, 5.4, 3.8, x + 1.5, 8, 4.3, 'chrome').box(x + 0.4, 5.8, 3.6, x + 1.1, 7, 3.9, 'iron')
for x in (4, 11):
    m.box(x, 9, 7, x + 1, 12.6, 9, 'chrome')
m.soft(4, 12, 6.8, 12, 13.8, 9.2, 'rubber', 0.5)
for x in (0.9, 13.6):
    m.box(x, 0, 4.3, x + 1.5, 1.5, 11.7, 'iron')
item('toolbox', m, (0.65, 0, 0, 0, (0, -3.2, 0.5)), 0.9)

m = Model()  # hacking chip on a little board
m.soft(1.5, 2, 6.5, 14.5, 14, 8, 'green', 0.3)
m.soft(4.5, 5, 5.4, 11.5, 11, 6.5, 'black', 0.3).box(6.5, 7, 5.2, 9.5, 9, 5.4, 'glow_cyan')
for i in range(5):
    m.box(5 + i * 1.3, 11, 5.8, 5.6 + i * 1.3, 12.6, 6.5, 'gold').box(5 + i * 1.3, 3.4, 5.8, 5.6 + i * 1.3, 5, 6.5, 'gold')
    m.box(2.8, 5.4 + i * 1.1, 5.8, 4.5, 5.9 + i * 1.1, 6.5, 'gold').box(11.5, 5.4 + i * 1.1, 5.8, 13.2, 5.9 + i * 1.1, 6.5, 'gold')
m.box(4, 0, 6.8, 12, 2, 7.7, 'gold').box(12, 12, 5.8, 13.4, 13.4, 6.5, 'glow_red')
for x, y in ((2.2, 2.6), (13, 2.6), (2.2, 12.2)):
    m.tube('z', 5.9, 6.5, x + 0.4, y + 0.6, 0.7, 'chrome')
m.tube('x', 2.5, 5.5, 13, 6, 0.6, 'blue').tube('x', 6.2, 7.2, 13, 6, 0.6, 'copper').box(7.6, 5.6, 4.6, 8.4, 10.4, 5.2, 'chrome')
item('hackchip', m, None, 1.0, (15, 25, 0))

m = Model()  # petrol can
m.soft(3, 0, 5, 13, 12, 11, 'red', 1.0)
for z in (4.7, 11):
    m.box(4, 5.3, z, 12, 6.2, z + 0.3, 'dark', ('z', 45, [8, 5.7, z]))
    m.box(4, 5.3, z, 12, 6.2, z + 0.3, 'dark', ('z', -45, [8, 5.7, z]))
for x in (4, 7.2):
    m.box(x, 12, 6.5, x + 0.9, 14.6, 9.5, 'red')
m.soft(3.8, 14, 6.3, 9, 15.4, 9.7, 'red', 0.3)
m.box(10, 11.5, 7, 12, 14, 9, 'iron', ('z', -22.5, [11, 12, 8])).box(10.3, 14, 7.2, 12.5, 15.6, 8.8, 'yellow', ('z', -22.5, [11, 12, 8]))
item('canister', m, (0.7, 0, -90, 0, (0, -2.5, 0.5)))

m = Model()  # bandage roll
m.tube('z', 4.5, 11.5, 8, 7, 4.6, 'cloth').tube('z', 4.3, 11.7, 8, 7, 1.6, 'bone')
m.box(11.5, 1.5, 4.8, 12.3, 7, 11.2, 'cloth').box(12, 0.8, 4.8, 15, 1.8, 11.2, 'cloth')
m.box(7, 11.1, 6, 9, 11.8, 10, 'glow_red')
item('bandage', m)

m = Model()  # first aid case
m.soft(1.5, 1, 4.5, 14.5, 11.5, 11.5, 'white', 1.0)
m.box(6.8, 3.2, 4.2, 9.2, 9.8, 4.5, 'red').box(4.7, 5.3, 4.15, 11.3, 7.7, 4.45, 'red')
m.box(1.3, 7.8, 4.3, 14.7, 8.4, 11.7, 'gray')
for x in (5, 10):
    m.box(x, 11.5, 7, x + 1, 13.4, 9, 'dark')
m.soft(5, 13, 6.8, 11, 14.4, 9.2, 'rubber', 0.4)
for x in (3, 11.5):
    m.box(x, 7.2, 3.9, x + 1.5, 9, 4.5, 'chrome')
item('medkit', m, (0.6, 0, 0, 0, (0, -3, 0.5)))

m = Model()  # exorcism cross
m.soft(6.8, 0, 7, 9.2, 16, 9, 'gold', 0.4).soft(2.5, 9.6, 7, 13.5, 12, 9, 'gold', 0.4)
m.box(7.4, 1, 6.7, 8.6, 15, 7.1, 'darkwood').box(3.5, 10.2, 6.7, 12.5, 11.4, 7.05, 'darkwood')
m.soft(6.6, 9.4, 6.2, 9.4, 12.2, 7, 'brass', 0.3).box(7.4, 10.2, 5.9, 8.6, 11.4, 6.3, 'glow_red')
for x, y in ((6.2, 15), (2, 9.2), (12.2, 9.2), (6.2, -0.4)):
    w, h = (3.6, 1.6) if y in (15, -0.4) else (1.8, 3.2)
    m.soft(x, y, 6.8, x + w, y + h, 9.2, 'gold', 0.4)
for angle in (45, -45):
    m.box(7.6, 7.4, 7.6, 8.4, 14.2, 8.4, 'glow_amber', ('z', angle, [8, 10.8, 8]))
m.tube('y', 1.4, 5.4, 8, 8, 1.45, 'blackleather')
item('cross', m, (0.75, 0, -90, 0, (0, 4.5, 0.5)), 0.9, (0, 0, -30))

m = Model()  # shocker
def stun(dead):
    m = Model()
    m.soft(5, 0, 5.5, 11, 6, 10.5, 'rubber', 0.6)
    m.soft(4, 6, 4.5, 12, 12, 11.5, 'yellow', 0.8).box(3.8, 8, 4.3, 12.2, 9.4, 11.7, 'hazard')
    m.box(4.4, 6.4, 4.2, 7.6, 7.6, 4.5, 'glow_red' if dead else 'glow_green')
    for x in (4.6, 10):
        m.box(x, 12, 7, x + 1.4, 15, 9, 'chrome').box(x + 0.3, 15, 7.3, x + 1.1, 16, 8.7, 'copper')
    m.box(7, 12, 7, 9, 13, 9, 'iron').box(10.8, 2, 7, 11.6, 4.5, 9, 'red')
    if not dead:
        m.box(6, 14.4, 7.8, 8.2, 14.8, 8.2, 'glow_cyan', ('z', 22.5, [7, 14.6, 8]))
        m.box(7.8, 14.4, 7.8, 10, 14.8, 8.2, 'glow_cyan', ('z', -22.5, [9, 14.6, 8]))
    return m
item('stunner', stun(False), (0.65, 0, -90, 0, (0, 3, 0.5)))
item('stunner_dead', stun(True), (0.65, 0, -90, 0, (0, 3, 0.5)))

m = Model()  # pepper spray
m.tube('y', 0, 10, 8, 8, 2.8, 'red').tube('y', 2.5, 7, 8, 8, 2.9, 'black')
m.tube('y', 10, 11, 8, 8, 2.3, 'chrome').tube('y', 11, 13, 8, 8, 1.6, 'black')
m.box(7, 13, 6.2, 9, 14.4, 9, 'black').box(7.6, 13.3, 5.6, 8.4, 14.1, 6.2, 'glow_red')
m.box(8.8, 7, 7.2, 11.3, 12.2, 8.8, 'iron').box(10.6, 3, 7.4, 11.4, 7, 8.6, 'iron')
m.box(6.5, 3.5, 5.0, 9.5, 6, 5.3, 'yellow')
item('pepper', m, (0.7, 0, -90, 0, (0, 3, 0.5)))

m = Model()  # chainsaw, blade along +z
m.soft(5, 3.5, 2, 11, 10.5, 10, 'red', 0.9).soft(5.6, 10.5, 3, 10.4, 11.8, 8, 'dark', 0.4)
for i in range(4):
    m.box(4.7, 5 + i * 1.2, 3, 5, 5.6 + i * 1.2, 7, 'black')
m.tube('x', 3.8, 5, 6.5, 5, 1.6, 'gray').box(3.2, 6, 4.2, 3.9, 7, 5.8, 'rubber')
m.box(11, 5, 3, 12.6, 8, 7, 'rusty').tube('z', 1.2, 3, 12, 6, 0.6, 'iron')
for y in (3, 9):
    m.box(6.8, y, -3, 9.2, y + 1, 2, 'black')
m.box(6.8, 3, -4, 9.2, 10, -3, 'black').box(7.4, 6, -1.4, 8.6, 7.6, -0.6, 'glow_amber')
for x in (4.4, 10.8):
    m.box(x, 7, 7.6, x + 0.8, 14.4, 8.6, 'black')
m.tube('x', 4.4, 11.6, 14.4, 8.1, 0.8, 'rubber')
m.soft(5.4, 7.5, 10, 10.6, 12.5, 11, 'orange', 0.3)
m.box(7.5, 4.4, 10, 8.5, 8.8, 25, 'steel').box(7.5, 5.4, 25, 8.5, 7.8, 26.2, 'steel').box(7.35, 6, 11, 7.5, 7.2, 23, 'iron')
for i in range(8):
    z = 11 + i * 1.8
    m.box(7.7, 8.8, z, 8.3, 9.9, z + 0.8, 'chrome').box(7.7, 3.3, z + 0.9, 8.3, 4.4, z + 1.7, 'chrome')
m.box(7.6, 7.8, 23, 8.4, 8.8, 25.5, 'blood')
item('chainsaw', m, (0.95, 0, 0, 0, (0, 1, 2)), 0.55, (30, -60, 0))

m = Model()  # cleaver
m.tube('y', -2, 5, 8, 8, 1.1, 'darkwood').soft(6.6, -3, 6.8, 9.4, -1.6, 9.2, 'iron', 0.3)
for y in (0, 2.4):
    m.box(6.7, y, 7.4, 9.3, y + 0.6, 8.6, 'brass')
m.box(6.5, 5, 6.8, 9.5, 6.4, 9.2, 'iron')
m.box(7.5, 6.4, 3, 8.5, 17, 11.5, 'steel').box(7.35, 14.5, 3.4, 8.65, 16.4, 11.2, 'iron')
m.box(7.7, 6.4, 2, 8.3, 16.4, 3, 'chrome').box(7.45, 8, 2.6, 8.55, 11.5, 5.4, 'blood').box(7.45, 6.6, 5.4, 8.55, 8.6, 7, 'blood')
m.box(7.4, 14.2, 8.8, 8.6, 15.8, 10.4, 'black')
item('cleaver', m, (0.85, 0, 180, 0, (0, 3.5, 1)), 0.75, (0, 90, -35), -1)

m = Model()  # reaper scythe
m.tube('y', -6, 20, 8, 8, 0.8, 'darkwood')
for y in (-2, 6, 15):
    m.tube('y', y, y + 1, 8, 8, 1.05, 'iron')
m.soft(6.4, 19, 6.4, 9.6, 22, 9.6, 'bone', 0.6)
m.box(6.9, 20, 6.2, 7.7, 20.9, 6.4, 'glow_purple').box(8.3, 20, 6.2, 9.1, 20.9, 6.4, 'glow_purple')
m.box(7.6, 20, 9, 8.4, 22.4, 15, 'iron').box(7.7, 18.6, 13, 8.3, 21.4, 19, 'steel', ('x', 22.5, [8, 21, 13]))
m.box(7.75, 14.4, 17, 8.25, 17.4, 21, 'chrome', ('x', 45, [8, 17, 17])).box(7.65, 19, 10, 8.35, 19.8, 16, 'glow_purple', ('x', 22.5, [8, 21, 13]))
item('reaper', m, (0.75, 0, 0, 0, (0, 2, 0.5)), 0.5, (0, 90, -35), 0)

m = Model()  # sack
m.soft(2.5, 0, 3.5, 13.5, 8, 12.5, 'burlap', 1.8).soft(3.5, 7, 4.5, 12.5, 11, 11.5, 'burlap', 1.2)
m.soft(5.5, 10.5, 6.5, 10.5, 12, 9.5, 'leather', 0.4).soft(4.8, 12, 5.8, 11.2, 14.6, 10.2, 'burlap', 0.8)
m.box(2.3, 2, 5, 2.6, 6, 9, 'cloth').box(9, 1, 3.2, 11.5, 3.5, 3.5, 'blood').box(10.4, 7, 9.5, 10.9, 12, 10, 'leather')
item('sack', m, (0.8, 0, 0, 0, (0, -3, 0)))

m = Model()  # key card on a lanyard
m.soft(1, 2.5, 7.2, 15, 11.5, 8.8, 'white', 0.4).box(1.2, 8.8, 6.9, 14.8, 10.8, 7.2, 'red')
m.box(1.2, 2.7, 6.95, 14.8, 3.6, 7.2, 'blue')
m.soft(2.4, 4.4, 6.4, 6.6, 7.9, 7.2, 'gold', 0.3).box(3, 5.9, 6.2, 6, 6.4, 6.4, 'brass').box(4.3, 4.8, 6.2, 4.8, 7.5, 6.4, 'brass')
for y, w in ((7.4, 6), (6, 4.5), (4.6, 5.4)):
    m.box(7.6, y, 6.9, 7.6 + w, y + 0.6, 7.2, 'black')
m.box(12.6, 4.6, 6.8, 13.8, 5.8, 7.2, 'glow_green')
m.soft(6.5, 11, 7, 9.5, 12.8, 9, 'chrome', 0.3)
m.box(5, 12.4, 7.6, 6, 16, 8.4, 'leather', ('z', 22.5, [6, 12.4, 8])).box(10, 12.4, 7.6, 11, 16, 8.4, 'leather', ('z', -22.5, [10, 12.4, 8]))
item('keycard', m, None, 1.0, (10, 20, 0))

m = Model()  # dismantling wrench
m.soft(7, 0, 7.2, 9, 11, 8.8, 'chrome', 0.3).box(6.7, 0.5, 6.9, 9.3, 5, 9.1, 'rubber')
m.soft(4.6, 10.5, 7, 11.4, 13, 9, 'steel', 0.4)
m.soft(4.4, 12.5, 7, 6.8, 16.5, 9, 'steel', 0.4).soft(9.2, 12.5, 7, 11.6, 15, 9, 'steel', 0.4)
m.tube('z', 6.8, 9.2, 8, 11.6, 0.9, 'brass').tube('z', 6.9, 9.1, 8, 0.8, 0.8, 'iron')
item('wrench', m, (0.75, 0, -90, 0, (0, 4, 0.5)), 0.9, (0, 0, -40))

m = Model()  # control panel tablet
m.soft(1.5, 2, 6.8, 14.5, 14, 8.8, 'dark', 0.6).box(2.6, 4.6, 6.6, 13.4, 12.8, 6.8, 'radar', faces={'north': 'radar'})
for i, mat in enumerate(('glow_green', 'glow_amber', 'glow_red')):
    m.box(4 + i * 3, 2.8, 6.5, 6 + i * 3, 4, 6.8, mat)
for x in (1, 13.4):
    for y in (1.5, 12.9):
        m.box(x, y, 6.6, x + 1.6, y + 1.6, 9, 'rubber')
m.tube('y', 14, 17, 12.5, 7.8, 0.4, 'chrome')
item('panel', m, None, 0.95, (15, 25, 0))

m = Model()  # gate placer: a little gate
for x in (0.5, 13.5):
    m.box(x, 0, 6.5, x + 2, 14, 9.5, 'hazard')
m.box(0, 14, 6.2, 16, 16, 9.8, 'gray').box(4, 16, 7.4, 5.6, 17.4, 8.8, 'glow_green').box(10.4, 16, 7.4, 12, 17.4, 8.8, 'glow_red')
for i in range(8):
    m.box(2.8 + i * 1.45, 0.5, 7.6, 3.3 + i * 1.45, 13.5, 8.4, 'chrome')
for y in (2, 7, 12):
    m.box(2.5, y, 7.4, 13.5, y + 0.8, 8.6, 'steel')
item('gate_placer', m, None, 0.85, (20, 25, 0))

m = Model()  # phase: a floating violet shard cage
m.soft(5.5, 5.5, 5.5, 10.5, 10.5, 10.5, 'glow_purple', 1.2)
for angle in (45, -45):
    m.box(7.3, 0.5, 7.3, 8.7, 15.5, 8.7, 'glow_purple', ('z', angle, [8, 8, 8]))
for x, y in ((1, 7), (13, 7), (7, 13.5), (7, 0.5)):
    m.soft(x, y, 7, x + 2, y + 2, 9, 'obsidian' if False else 'dark', 0.4)
m.tube('z', 7.6, 8.4, 8, 8, 7, 'black') if False else None
item('phase', m, None, 0.9, (15, 30, 0))

m = Model()  # scream: a howling skull
m.soft(3.5, 6, 4.5, 12.5, 15, 11.5, 'bone', 1.4).soft(5, 2, 5, 11, 4.5, 10, 'bone', 0.7)
m.box(5, 9.5, 4.2, 7, 12, 4.6, 'black').box(9, 9.5, 4.2, 11, 12, 4.6, 'black')
m.box(5.6, 10.2, 4, 6.4, 11, 4.3, 'glow_red').box(9.6, 10.2, 4, 10.4, 11, 4.3, 'glow_red')
m.box(7.5, 8, 4.2, 8.5, 9.2, 4.6, 'black').box(5.8, 4.5, 5.6, 10.2, 6, 9.4, 'blood')
for i in range(4):
    m.box(5.8 + i * 1.2, 6, 4.9, 6.6 + i * 1.2, 7.2, 5.5, 'white').box(5.8 + i * 1.2, 3.8, 4.9, 6.6 + i * 1.2, 4.8, 5.5, 'white')
item('scream', m, None, 1.0, (10, 20, 0))

# the four accessory items of the admin
m = Model()
m.soft(3, 2, 6, 13, 6, 10, 'blackleather', 0.5)
for s, x in ((-1, 3.5), (1, 10.5)):
    m.box(x, 5, 7, x + 2, 10, 9, 'blood', ('z', 22.5 * -s, [x + 1, 5, 8]))
    m.box(x + s * 1.6 + 0.2, 9, 7.2, x + s * 1.6 + 1.8, 13.5, 8.8, 'bone', ('z', 0, [x, 9, 8]))
    m.box(x + s * 1.2 + 0.5, 13, 7.5, x + s * 1.2 + 1.5, 15.5, 8.5, 'bone')
item('horns', m, None, 1.0)
m = Model()
m.soft(3, 2, 6, 13, 14, 9, 'white', 1.4).box(4.5, 8.5, 5.7, 7, 10.5, 6, 'black').box(9, 8.5, 5.7, 11.5, 10.5, 6, 'black')
for x, y in ((5.5, 5), (7.5, 4.6), (9.5, 5), (7.5, 12)):
    m.box(x, y, 5.7, x + 1, y + 1, 6, 'iron')
m.box(1.5, 8, 8, 3, 9, 12, 'leather').box(13, 8, 8, 14.5, 9, 12, 'leather').box(7.6, 11, 5.8, 8.4, 14, 6, 'red')
item('mask', m, None, 1.0, (10, 30, 0))
m = Model()
m.soft(3, 0, 5, 13, 13, 11, 'blue', 1.5).soft(4.5, 1.5, 3, 11.5, 7, 5, 'blue', 0.8).box(4.4, 6, 2.8, 11.6, 6.8, 4, 'dark')
for x in (4, 10.5):
    m.box(x, 2, 11, x + 1.5, 12, 12.5, 'blackleather')
m.box(6, 13, 7, 10, 14.5, 9, 'dark').box(7.5, 4, 2.7, 8.5, 5.5, 3, 'chrome').soft(3, 9, 4, 13, 13.4, 11.4, 'blue', 1.2)
item('backpack', m, None, 0.95, (20, 30, 0))
m = Model()
m.soft(3, 4, 5, 13, 7, 11, 'blackleather', 0.6).tube('z', 2.5, 5, 8, 8.5, 3, 'iron').tube('z', 2, 2.5, 8, 8.5, 2.4, 'glow_white')
m.tube('z', 1.8, 2, 8, 8.5, 3.2, 'chrome') if False else None
m.box(2, 4.5, 6, 3, 6.5, 14, 'rubber').box(13, 4.5, 6, 14, 6.5, 14, 'rubber').box(3, 4.5, 13, 13, 6.5, 14, 'rubber')
item('headlamp', m, None, 1.0)

# ------------------------------------------------------------------ the four traps of the maniac
def floor(name, m, turn=(30, 45, 0)):
    m.save(f'models/block/{name}.json', parent='block/block')


def bear(sprung):
    m = Model()
    m.tube('y', 0, 0.7, 8, 8, 3.2, 'iron').tube('y', 0.7, 1.2, 8, 8, 1.8, 'blood' if sprung else 'rusty')
    for x in (0.6, 14):
        m.box(x, 0, 6.5, x + 1.4, 1.4, 9.5, 'steel')
        m.box(x + 0.2, 1.4, 7.4, x + 1.2, 2.4, 8.6, 'copper')
    m.box(2, 0.1, 7.4, 14, 0.6, 8.6, 'iron')
    for side in (-1, 1):
        if sprung:
            # the jaws stand up and meet in the middle
            z = 8 + side * 0.9
            m.box(2.2, 0.6, z - 0.4, 3.4, 7, z + 0.4, 'steel').box(12.6, 0.6, z - 0.4, 13.8, 7, z + 0.4, 'steel')
            m.box(2.2, 6, z - 0.4, 13.8, 7.2, z + 0.4, 'steel')
            for i in range(6):
                x = 3.6 + i * 1.6 + (0.8 if side > 0 else 0)
                m.box(x, 7.2, z - 0.3, x + 0.7, 9.4, z + 0.3, 'chrome').box(x + 0.1, 8.6, z - 0.35, x + 0.6, 9.5, z + 0.35, 'blood')
        else:
            z = 8 + side * 6
            m.box(2.2, 0.3, z - 0.6, 13.8, 1.3, z + 0.6, 'steel')
            for x in (2.2, 12.6):
                m.box(x, 0.3, min(8, z), x + 1.2, 1.2, max(8, z), 'steel')
            for i in range(6):
                x = 3.4 + i * 1.7
                m.box(x, 1.3, z - 0.3, x + 0.7, 3.4, z + 0.3, 'chrome')
    return m


def net(sprung):
    m = Model()
    for x, z in ((0.5, 0.5), (13.5, 0.5), (0.5, 13.5), (13.5, 13.5)):
        m.soft(x, 0, z, x + 2, 2.4, z + 2, 'iron', 0.5).box(x + 0.6, 2.4, z + 0.6, x + 1.4, 3, z + 1.4, 'glow_amber')
    if sprung:
        for i in range(5):
            a = 2 + i * 3
            m.box(a - 0.25, 0.4, 1.8, a + 0.25, 11, 2.3, 'burlap').box(a - 0.25, 0.4, 13.7, a + 0.25, 11, 14.2, 'burlap')
            m.box(1.8, 0.4, a - 0.25, 2.3, 11, a + 0.25, 'burlap').box(13.7, 0.4, a - 0.25, 14.2, 11, a + 0.25, 'burlap')
            m.box(a - 0.25, 10.8, 2, a + 0.25, 11.3, 14, 'leather').box(2, 10.8, a - 0.25, 14, 11.3, a + 0.25, 'leather')
        for y in (3.5, 7):
            m.box(2, y, 1.8, 14, y + 0.5, 2.3, 'leather').box(2, y, 13.7, 14, y + 0.5, 14.2, 'leather')
            m.box(1.8, y, 2, 2.3, y + 0.5, 14, 'leather').box(13.7, y, 2, 14.2, y + 0.5, 14, 'leather')
    else:
        for i in range(6):
            a = 2.4 + i * 2.2
            m.box(a, 0.1, 2, a + 0.45, 0.45, 14, 'burlap').box(2, 0.3, a, 14, 0.65, a + 0.45, 'leather')
    return m


def gas(sprung):
    m = Model()
    m.tube('y', 0, 1, 8, 8, 5.4, 'dark').tube('y', 1, 3, 8, 8, 4.4, 'olive').tube('y', 3, 3.6, 8, 8, 4.6, 'hazard')
    m.tube('y', 3.6, 4.6, 8, 8, 3, 'olive')
    if sprung:
        m.tube('y', 4.6, 5.4, 8, 8, 2, 'glow_green')
        for x, y, z, r in ((5, 6, 6, 1.6), (9, 8, 9, 2.2), (7, 11, 7, 1.4), (11, 6, 5, 1.2), (4, 8.5, 10, 1.1)):
            m.soft(x - r, y - r, z - r, x + r, y + r, z + r, 'glow_green', r * 0.5)
    else:
        m.tube('y', 4.6, 5.4, 8, 8, 1.4, 'chrome').tube('y', 5.4, 6, 8, 8, 0.8, 'glow_red')
    for x, z in ((2, 7.4), (13, 7.4), (7.4, 2), (7.4, 13)):
        m.box(x, 0.4, z, x + 1, 2.6, z + 1.2, 'chrome')
    return m


def alarm(sprung):
    m = Model()
    for x in (0.5, 13.5):
        m.soft(x, 0, 6.8, x + 2, 1, 9.2, 'dark', 0.3).tube('y', 1, 5, x + 1, 8, 0.6, 'steel')
    if sprung:
        m.box(2, 0.2, 7.9, 7, 0.5, 8.1, 'glow_red').box(9, 0.2, 7.9, 14, 0.5, 8.1, 'glow_red')
    else:
        m.box(2, 3.4, 7.9, 14, 3.7, 8.1, 'chrome')
    lamp = 'glow_red' if sprung else 'glow_amber'
    m.soft(12.8, 5, 6.4, 16, 8.4, 9.6, 'yellow', 0.5).soft(13.4, 8.4, 7, 15.4, 10, 9, lamp, 0.5)
    m.soft(0, 4.6, 6.8, 3, 7.4, 9.2, 'red', 0.4).box(0.7, 5.3, 6.5, 2.3, 6.7, 6.8, 'grille')
    if sprung:
        for a in (-45, 0, 45):
            m.box(14.2, 10.6, 7.8, 14.6, 13, 8.2, 'glow_red', ('z', a, [14.4, 8.8, 8]))
    return m


for trap_name, build, scale in (('bear_trap', bear, 0.9), ('net_trap', net, 0.85), ('gas_trap', gas, 1.0),
                                ('alarm_trap', alarm, 0.85)):
    floor(trap_name, build(False))
    floor(trap_name + '_sprung', build(True))
    item(trap_name, build(False), (0.55, 0, 0, 0, (0, 1.5, 0.5)), scale, (30, 45, 0), 2)


# invisible vent trigger, shown only as an item
m = Model()
for a, b in ((1, 2), (14, 15)):
    m.box(a, 1, 7, b, 15, 9, 'glow_cyan').box(2, a, 7, 14, b, 9, 'glow_cyan')
for i in range(3):
    m.box(4, 4.5 + i * 3, 7.5, 12, 5.5 + i * 3, 8.5, 'glass')
item('vent_hidden', m, None, 0.9, (10, 30, 0))


# ------------------------------------------------------------------ dark see-through creative windows
def window(width, height, slots, extra=None):
    im = Image.new('RGBA', (256, 256), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    d.rectangle((0, 0, width - 1, height - 1), fill=(14, 14, 18, 190))
    d.rectangle((0, 0, width - 1, 16), fill=(150, 152, 166, 215))  # the title is printed in dark grey
    d.rectangle((0, 17, width - 1, 18), fill=(176, 24, 24, 255))
    for x, y in slots:
        d.rectangle((x - 1, y - 1, x + 16, y + 16), fill=(70, 70, 80, 220))
        d.rectangle((x, y, x + 15, y + 15), fill=(12, 12, 16, 200))
    if extra:
        extra(d)
    return im


GUI = 'src/main/resources/assets/minecraft/textures/gui/container/creative_inventory/'
import os
os.makedirs(GUI, exist_ok=True)
grid = [(9 + c * 18, 18 + r * 18) for r in range(5) for c in range(9)]
hotbar = [(9 + c * 18, 112) for c in range(9)]
track = lambda d: d.rectangle((174, 17, 187, 129), fill=(46, 46, 56, 220))
window(195, 136, grid + hotbar, track).save(GUI + 'tab_items.png')


def search(d):
    track(d)
    d.rectangle((80, 3, 172, 15), fill=(0, 0, 0, 255), outline=(176, 24, 24, 255))


window(195, 136, grid + hotbar, search).save(GUI + 'tab_item_search.png')
own = [(9 + c * 18, 54 + r * 18) for r in range(3) for c in range(9)] + hotbar + [
    (54, 6), (54, 33), (108, 6), (108, 33), (35, 20), (173, 112)]


def body(d):
    d.rectangle((72, 5, 105, 49), fill=(40, 40, 50, 210), outline=(176, 24, 24, 255))
    d.line((176, 115, 185, 124), fill=(220, 50, 50, 255), width=2)
    d.line((185, 115, 176, 124), fill=(220, 50, 50, 255), width=2)


window(195, 136, own, body).save(GUI + 'tab_inventory.png')
tabs = Image.new('RGBA', (256, 256), (0, 0, 0, 0))
d = ImageDraw.Draw(tabs)
for col in range(6):
    for v, color, top in ((0, (36, 36, 44, 200), True), (32, (90, 26, 30, 230), True),
                          (64, (36, 36, 44, 200), False), (96, (90, 26, 30, 230), False)):
        x = col * 28
        if top:
            d.rectangle((x + 1, v + 2, x + 26, v + 31 if v else v + 27), fill=color, outline=(130, 130, 145, 255))
        else:
            d.rectangle((x + 1, v if v == 96 else v + 4, x + 26, v + 29), fill=color, outline=(130, 130, 145, 255))
for x, color in ((232, (190, 40, 40, 255)), (244, (90, 90, 100, 255))):
    d.rectangle((x, 0, x + 11, 14), fill=color, outline=(230, 230, 236, 255))
tabs.save(GUI + 'tabs.png')
