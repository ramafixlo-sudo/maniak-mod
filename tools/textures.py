"""Draws every cosmetic texture at 4x the model's 64x32 UV grid. Run from the repository root."""
import random
from PIL import Image, ImageDraw

random.seed(7)
OUT = 'src/main/resources/assets/maniak/textures/models/'
S = 4
K, W = (20, 20, 24), (236, 236, 236)


def clamp(c, k):
    return tuple(max(0, min(255, int(v + k))) for v in c[:3]) + (255,)


def surface(im, box, color, kind='cloth'):
    """A shaded rectangle given in UV units: light falls from above, edges are darker."""
    x0, y0, x1, y1 = [int(v * S) for v in box]
    w, h = x1 - x0, y1 - y0
    streak = [random.randint(-14, 14) for _ in range(w)]
    for y in range(h):
        for x in range(w):
            k = 14 - 30 * y / max(1, h - 1)
            if x < 2 or x >= w - 2:
                k -= 16
            if kind == 'cloth':
                k += random.randint(-6, 6) + (5 if (x + y) % 3 == 0 else 0)
            elif kind == 'metal':
                k += streak[x] + (38 if (x * 2 + y) % 29 < 4 else 0)
            elif kind == 'gold':
                k += streak[x] // 2 + (60 if (x + y) % 17 < 3 else 0)
            elif kind == 'fur':
                k += random.randint(-22, 22) if (x + y // 3) % 2 else random.randint(-8, 8)
            elif kind == 'leather':
                k += random.randint(-10, 10) - (18 if random.random() < 0.05 else 0)
            elif kind == 'glow':
                k = random.randint(-8, 14) + (50 if (x - y) % 13 < 3 else 0)
            im.putpixel((x0 + x, y0 + y), clamp(color, k))


class Part:
    """One limb in the clothing texture: u is its left edge, w its width."""

    def __init__(self, im, u, w, base):
        self.im, self.d, self.u, self.w = im, ImageDraw.Draw(im), u, w
        surface(im, (u + 4, 0, u + 4 + 2 * w, 4), base)
        # right side, front, left side, back
        self.faces = [(u, 4), (u + 4, w), (u + 4 + w, 4), (u + 8 + w, w)]
        for x, width in self.faces:
            surface(im, (x, 4, x + width, 16), base)

    def band(self, y, h, color, kind='cloth'):
        for x, width in self.faces:
            surface(self.im, (x, y, x + width, y + h), color, kind)

    def rect(self, face, x, y, w, h, color, kind='cloth'):
        fx = self.faces[face][0]
        surface(self.im, (fx + x, y, fx + x + w, y + h), color, kind)

    def front(self, x, y, w, h, color, kind='cloth'):
        self.rect(1, x, y, w, h, color, kind)

    def back(self, x, y, w, h, color, kind='cloth'):
        self.rect(3, x, y, w, h, color, kind)

    def line(self, face, points, color, width=2):
        fx = self.faces[face][0]
        self.d.line([(int((fx + x) * S), int(y * S)) for x, y in points], color[:3] + (255,), width)

    def dot(self, face, x, y, color, r=0.35):
        fx = self.faces[face][0]
        box = [(fx + x - r) * S, (y - r) * S, (fx + x + r) * S, (y + r) * S]
        self.d.ellipse(box, fill=color[:3] + (255,), outline=clamp(color, -60))

    def folds(self, color):
        for face in (0, 1, 2, 3):
            width = self.faces[face][1]
            for _ in range(3):
                x, y = random.uniform(0.3, width - 1.5), random.uniform(6, 14)
                self.line(face, [(x, y), (x + random.uniform(0.6, 1.4), y + random.uniform(-0.5, 0.5))],
                          clamp(color, -28), 1)

    def seams(self, color):
        for face in (1, 3):
            width = self.faces[face][1]
            self.line(face, [(0.3, 4), (0.3, 16)], clamp(color, -35), 1)
            self.line(face, [(width - 0.3, 4), (width - 0.3, 16)], clamp(color, -35), 1)


def clothing(name, shirt, pants, sleeves, swatch_a, swatch_b, paint, kinds=('leather', 'metal')):
    im = Image.new('RGBA', (64 * S, 32 * S))
    t, a, l = Part(im, 0, 8, shirt), Part(im, 24, 4, sleeves), Part(im, 40, 4, pants)
    for part, color in ((t, shirt), (a, sleeves), (l, pants)):
        part.folds(color)
        part.seams(color)
    paint(t, a, l)
    surface(im, (0, 16, 32, 32), swatch_a, kinds[0])
    surface(im, (32, 16, 64, 32), swatch_b, kinds[1])
    im.save(OUT + f'clothes_{name}.png')


def zipper(t, color):
    t.line(1, [(4, 4), (4, 14)], color, 2)
    for y in range(5, 14):
        t.line(1, [(3.8, y), (4.2, y)], clamp(color, -70), 1)


def buttons(t, color, top=6):
    for y in range(top, 14, 2):
        t.dot(1, 4, y, color)


def pockets(part, face, color, y=7, xs=(1,), w=2):
    for x in xs:
        part.rect(face, x, y, w, 2.6, clamp(color, -18))
        part.rect(face, x, y, w, 0.7, clamp(color, 18))
        part.dot(face, x + w / 2, y + 0.9, (200, 200, 205), 0.2)


def hazmat(t, a, l):
    y = (222, 186, 24)
    for p in (t, a, l):
        p.band(13, 0.7, K)
        p.band(14, 0.7, (210, 214, 218), 'metal')
    zipper(t, (60, 60, 66))
    t.front(1, 6, 2.4, 2.4, K)
    for dx, dy in ((2.2, 6.6), (1.7, 7.7), (2.7, 7.7)):
        t.dot(1, dx, dy, y, 0.45)
    t.front(5, 6, 2, 1.4, W)
    t.line(1, [(5.3, 6.5), (6.7, 6.5)], K, 1)
    t.back(1, 6, 6, 3, K)
    for x in range(2, 7):
        t.line(3, [(x, 6.3), (x - 0.7, 8.7)], y, 3)
    a.rect(0, 1, 6, 2, 2, (200, 40, 30))


def camo(t, a, l):
    for p in (t, a, l):
        for face, (fx, width) in enumerate(p.faces):
            for _ in range(int(width * 2.2)):
                x, y = random.uniform(0, width - 0.8), random.uniform(4, 15)
                color = random.choice([(45, 62, 30), (110, 96, 58), (30, 36, 24), (128, 134, 80)])
                box = [(fx + x) * S, y * S, (fx + x + random.uniform(0.8, 2)) * S, (y + random.uniform(0.6, 1.8)) * S]
                box[2] = min(box[2], (fx + width) * S - 1)
                box[3] = min(box[3], 16 * S - 1)
                p.d.ellipse(box, fill=color + (255,))
    olive = (78, 86, 48)
    pockets(t, 1, olive, 6, (0.8, 5.2))
    pockets(t, 1, olive, 10, (0.8, 3.1, 5.4), 1.8)
    for x in (1.4, 6.0):
        t.front(x, 4, 0.8, 2.2, (55, 58, 36))
    zipper(t, (48, 52, 32))
    pockets(l, 1, olive, 7)
    a.rect(0, 1, 5.5, 2, 1.8, (150, 30, 30))


def suit(t, a, l):
    cloth = (42, 46, 62)
    for y in range(4, 12):
        half = max(0.4, (11 - y) * 0.36)
        t.front(4 - half, y, 2 * half, 1, W)
    for s in (-1, 1):
        t.line(1, [(4 + s * 2.9, 4), (4 + s * 1.2, 8), (4 + s * 0.5, 11)], clamp(cloth, -25), 4)
        t.line(1, [(4 + s * 1.3, 4), (4, 5.2)], (200, 200, 208), 3)
    t.front(3.55, 5, 0.9, 1, (170, 24, 30))
    t.front(3.7, 6, 0.6, 4.6, (190, 30, 36))
    t.line(1, [(3.6, 10.5), (4, 11.3), (4.4, 10.5)], (190, 30, 36), 3)
    t.front(5.6, 7, 1.4, 0.8, W)
    for y in (11.7, 13.2):
        t.dot(1, 4, y, (150, 140, 110), 0.35)
    for s in (0.9, 5.1):
        t.line(1, [(s, 12), (s + 2, 12)], clamp(cloth, -28), 2)
    a.band(13.2, 0.8, W)
    for p in (l,):
        p.line(1, [(2, 4), (2, 15)], clamp(cloth, 24), 2)
        p.line(3, [(2, 4), (2, 15)], clamp(cloth, 24), 2)


def neon(t, a, l):
    cyan, pink = (20, 235, 250), (255, 40, 190)
    for face in (1, 3):
        t.line(face, [(0.6, 4), (0.6, 8), (3, 10.4), (3, 15)], cyan, 4)
        t.line(face, [(7.4, 4), (7.4, 8), (5, 10.4), (5, 15)], cyan, 4)
        t.line(face, [(1.6, 6), (4, 8.4), (6.4, 6)], pink, 4)
    t.dot(1, 4, 11.6, pink, 0.9)
    t.dot(1, 4, 11.6, W, 0.4)
    for p in (a, l):
        for face in range(4):
            p.line(face, [(1, 4), (1, 9), (3, 11), (3, 16)], cyan if face % 2 else pink, 3)
        p.band(14.4, 0.5, cyan, 'glow')


def police(t, a, l):
    blue, gold = (30, 48, 112), (232, 190, 60)
    zipper(t, (14, 20, 46))
    buttons(t, gold)
    pockets(t, 1, blue, 7, (0.8, 5.2))
    t.front(5.5, 5.4, 1.4, 1.5, gold, 'gold')
    t.dot(1, 6.2, 6.1, (40, 60, 140), 0.3)
    t.front(1, 5.8, 1.8, 0.6, W)
    t.back(1, 6, 6, 1.6, W)
    for i, x in enumerate((1.5, 2.6, 3.7, 4.8, 5.9)):
        t.back(x, 6.3, 0.6, 1.0, blue)
    for s in (0.3, 6.2):
        t.front(s, 4, 1.5, 0.8, gold, 'gold')
    a.rect(0, 0.8, 5, 2.4, 2.4, gold, 'gold')
    a.rect(0, 1.3, 5.5, 1.4, 1.4, blue)
    a.band(13, 0.6, gold, 'gold')
    for face in (0, 2):
        l.line(face, [(2, 4), (2, 16)], gold, 3)


def medic(t, a, l):
    red = (205, 28, 36)
    for s in (-1, 1):
        t.line(1, [(4 + s * 2, 4), (4, 7)], (150, 170, 185), 3)
    zipper(t, (160, 170, 182))
    for face, x, y in ((1, 5.2, 6), (3, 2.5, 6)):
        big = 1 if face == 1 else 2
        t.rect(face, x + 0.55 * big, y, 0.6 * big, 1.7 * big, red)
        t.rect(face, x, y + 0.55 * big, 1.7 * big, 0.6 * big, red)
    pockets(t, 1, (225, 228, 232), 11, (0.8, 5.2))
    t.line(1, [(2, 5), (1.6, 8.5), (2.4, 10), (3.2, 8.8)], (50, 54, 62), 2)
    t.dot(1, 3.2, 9, (180, 184, 192), 0.55)
    a.band(12.6, 1, (120, 190, 200))
    l.band(13, 0.5, red)


def firefighter(t, a, l):
    refl, silver = (235, 240, 40), (215, 218, 222)
    for p, ys in ((t, (8, 13)), (a, (11,)), (l, (12,))):
        for y in ys:
            p.band(y, 0.6, refl, 'glow')
            p.band(y + 0.6, 0.6, silver, 'metal')
            p.band(y + 1.2, 0.6, refl, 'glow')
    t.line(1, [(4, 4), (4, 16)], (50, 30, 24), 4)
    for y in (6, 10.5, 12):
        t.front(3.2, y, 1.6, 0.6, silver, 'metal')
    pockets(t, 1, (160, 58, 34), 10.4, (0.6, 5.4))
    t.back(1.5, 5, 5, 1.6, refl, 'glow')


def prison(t, a, l):
    for p in (t, a, l):
        for y in (5.5, 8, 10.5, 13):
            p.band(y, 1.1, (28, 28, 32))
    for face, x, y, w in ((1, 4.6, 5.6, 2.8), (3, 2, 6, 4)):
        t.rect(face, x, y, w, 1.8, W)
        for i in range(int(w)):
            t.line(face, [(x + 0.4 + i * 0.9, y + 0.4), (x + 0.4 + i * 0.9, y + 1.4)], K, 2)
    zipper(t, (150, 80, 20))


def ninja(t, a, l):
    red, dark = (160, 22, 30), (52, 54, 66)
    for s in (-1, 1):
        t.line(1, [(4 + s * 4, 5), (4 - s * 1.5, 12)], dark, 9)
        t.line(1, [(4 + s * 4, 5), (4 - s * 1.5, 12)], (84, 86, 100), 1)
    t.band(11.6, 1.8, red)
    t.front(3.2, 11.3, 1.6, 2.4, (120, 14, 22))
    t.line(1, [(3.6, 13.4), (3, 16)], red, 4)
    t.line(1, [(4.4, 13.4), (5, 16)], red, 4)
    t.dot(3, 4, 7.5, red, 1.6)
    t.dot(3, 4, 7.5, K, 0.9)
    for y in (10.5, 11.5, 12.5, 13.5):
        a.band(y, 0.5, dark)
    for y in (11.5, 12.5):
        l.band(y, 0.5, dark)
    for x in (0.6, 2.2):
        l.rect(1, x, 6, 1.2, 1.2, (170, 176, 188), 'metal')


def astronaut(t, a, l):
    orange, blue = (235, 112, 30), (40, 80, 170)
    t.front(1.6, 6, 4.8, 4.2, (92, 100, 120), 'metal')
    t.front(2.1, 6.4, 3.8, 1.6, (18, 40, 60))
    t.line(1, [(2.3, 7.6), (3, 6.8), (3.6, 7.4), (4.4, 6.6), (5.6, 7.2)], (80, 255, 140), 2)
    for i, c in enumerate([(255, 60, 60), (255, 210, 40), (60, 220, 90), (60, 150, 255)]):
        t.dot(1, 2.4 + i * 1.05, 9, c, 0.35)
    for s in (1.2, 6.8):
        t.line(1, [(s, 4), (s, 9), (4, 12)], (150, 156, 170), 4)
    for p in (t, a, l):
        p.band(14.6, 0.5, (120, 126, 140), 'metal')
    a.band(6.5, 1, orange)
    a.rect(0, 0.8, 8.2, 2.4, 1.6, blue)
    a.rect(0, 1.2, 8.5, 0.6, 0.5, W)
    l.band(8.4, 1.2, orange)
    for x in (0.8, 3.2):
        l.dot(1, x, 6, (150, 156, 170), 0.5)


def knight(t, a, l):
    steel, gold = (168, 174, 188), (228, 186, 60)
    for p, ys in ((t, (6, 12.5, 14)), (a, (7, 9.5, 12)), (l, (6, 8, 13))):
        for y in ys:
            p.band(y, 1.4, clamp(steel, 10), 'metal')
            for face in range(4):
                p.line(face, [(0, y + 1.5), (p.faces[face][1], y + 1.5)], (60, 62, 74), 2)
                p.dot(face, 0.6, y + 0.7, (90, 92, 104), 0.25)
    t.front(1.6, 5, 4.8, 9.5, (146, 24, 32))
    t.front(3.5, 6, 1, 6, gold, 'gold')
    t.front(2.3, 7.6, 3.4, 1, gold, 'gold')
    t.line(1, [(1.6, 5), (1.6, 14.5), (6.4, 14.5), (6.4, 5)], gold, 2)
    t.back(1.6, 5, 4.8, 9.5, (146, 24, 32))


def hoodie(t, a, l):
    purple, jeans = (118, 60, 160), (62, 80, 122)
    for s in (-1, 1):
        t.line(1, [(4 + s * 2.4, 4), (4, 6.4)], clamp(purple, -38), 5)
        t.line(1, [(4 + s * 0.7, 6), (4 + s * 0.9, 9.6)], W, 2)
        t.dot(1, 4 + s * 0.9, 9.8, W, 0.25)
    t.line(1, [(1.4, 14), (2.2, 11), (5.8, 11), (6.6, 14)], clamp(purple, -40), 3)
    t.band(14.6, 1.4, clamp(purple, -30))
    a.band(13, 1.4, clamp(purple, -30))
    t.front(2.6, 7.4, 2.8, 2.4, (240, 196, 50))
    t.line(1, [(3.3, 8), (4.7, 9.2)], purple, 3)
    t.line(1, [(4.7, 8), (3.3, 9.2)], purple, 3)
    for face in (1, 3):
        l.line(face, [(2, 4), (2, 15)], clamp(jeans, -22), 1)
    l.rect(1, 0.8, 8.5, 2.2, 1, clamp(jeans, 34))
    l.band(15, 1, W)


def pirate(t, a, l):
    coat, cream, gold, brown = (126, 30, 32), (228, 216, 188), (226, 180, 56), (70, 42, 22)
    t.front(2.2, 4, 3.6, 8, cream)
    for y in (6, 7.4, 8.8):
        t.line(1, [(3.2, y), (4.8, y + 1)], brown, 2)
        t.line(1, [(4.8, y), (3.2, y + 1)], brown, 2)
    for x in (1.5, 6.5):
        t.line(1, [(x, 4), (x, 11)], gold, 3)
        for y in (6, 8, 10):
            t.dot(1, x - 0.7 if x < 4 else x + 0.7, y, gold, 0.35)
    t.line(1, [(0, 4), (8, 12)], brown, 8)
    t.band(11.5, 2, (190, 40, 40))
    t.front(3, 11.6, 2, 1.8, gold, 'gold')
    a.band(12, 1, gold, 'gold')
    a.band(13, 3, cream)
    for p in (l,):
        for face in range(4):
            p.line(face, [(1, 4), (1, 10)], clamp((45, 42, 52), 20), 1)


def sport(t, a, l):
    red = (205, 40, 70)
    zipper(t, W)
    t.band(4, 1.2, (28, 30, 44))
    for face in (1, 3):
        t.line(face, [(0, 9), (8, 7)], W, 7)
        t.line(face, [(0, 10.4), (8, 8.4)], (28, 30, 44), 3)
    for x in (5.2, 5.9):
        t.front(x, 11, 0.4, 2.6, W)
    t.front(4.9, 11, 1.7, 0.5, W)
    t.back(3, 11, 2, 3.5, W)
    t.back(3.6, 11.6, 0.8, 2.3, red)
    for p in (a, l):
        for face in (0, 2):
            for x in (1.3, 2, 2.7):
                p.line(face, [(x, 4), (x, 16)], W, 2)


clothing('hazmat', (222, 186, 24), (206, 170, 20), (222, 186, 24), (40, 40, 44), (176, 182, 190), hazmat)
clothing('camo', (82, 96, 52), (78, 88, 50), (82, 96, 52), (46, 42, 28), (90, 98, 58), camo, ('leather', 'cloth'))
clothing('suit', (42, 46, 62), (38, 42, 56), (42, 46, 62), (24, 20, 20), (222, 222, 228), suit, ('leather', 'cloth'))
clothing('neon', (26, 20, 46), (20, 18, 38), (26, 20, 46), (20, 225, 245), (255, 40, 190), neon, ('glow', 'glow'))
clothing('police', (30, 48, 112), (24, 32, 70), (30, 48, 112), (22, 22, 28), (232, 190, 60), police, ('leather', 'gold'))
clothing('medic', (234, 236, 240), (196, 202, 214), (234, 236, 240), (240, 240, 244), (205, 28, 36), medic, ('cloth', 'cloth'))
clothing('firefighter', (176, 64, 36), (62, 52, 46), (176, 64, 36), (44, 36, 32), (188, 40, 34), firefighter,
         ('leather', 'metal'))
clothing('prison', (232, 116, 26), (232, 116, 26), (232, 116, 26), (50, 40, 34), (30, 30, 34), prison,
         ('leather', 'cloth'))
clothing('ninja', (30, 30, 38), (28, 28, 36), (30, 30, 38), (36, 36, 46), (160, 22, 30), ninja, ('cloth', 'cloth'))
clothing('astronaut', (214, 218, 228), (206, 210, 222), (214, 218, 228), (150, 156, 172), (235, 112, 30), astronaut,
         ('metal', 'metal'))
clothing('knight', (112, 116, 130), (104, 108, 122), (112, 116, 130), (176, 182, 196), (228, 186, 60), knight,
         ('metal', 'gold'))
clothing('hoodie', (118, 60, 160), (62, 80, 122), (118, 60, 160), (104, 52, 142), (244, 244, 244), hoodie,
         ('cloth', 'cloth'))
clothing('pirate', (126, 30, 32), (45, 42, 52), (126, 30, 32), (64, 38, 22), (226, 180, 56), pirate,
         ('leather', 'gold'))
clothing('sport', (205, 40, 70), (32, 34, 48), (205, 40, 70), (245, 245, 248), (28, 30, 44), sport,
         ('leather', 'cloth'))


def accessory(name, main, trim, accent, kinds):
    im = Image.new('RGBA', (64 * S, 32 * S))
    surface(im, (0, 0, 64, 20), main, kinds[0])
    surface(im, (0, 20, 40, 32), trim, kinds[1])
    surface(im, (40, 20, 64, 32), accent, kinds[2])
    im.save(OUT + f'{name}.png')


accessory('horns', (120, 24, 22), (44, 30, 30), (240, 226, 200), ('leather', 'leather', 'metal'))
accessory('mask', (232, 228, 214), (170, 20, 24), (22, 18, 18), ('leather', 'leather', 'leather'))
accessory('backpack', (104, 70, 40), (62, 44, 28), (80, 112, 70), ('leather', 'leather', 'cloth'))
accessory('headlamp', (66, 70, 80), (34, 34, 40), (255, 246, 170), ('metal', 'cloth', 'glow'))
accessory('cap', (186, 34, 38), (120, 18, 24), (240, 240, 240), ('cloth', 'cloth', 'cloth'))
accessory('crown', (236, 188, 46), (150, 24, 46), (80, 220, 255), ('gold', 'cloth', 'glow'))
accessory('glasses', (30, 30, 36), (60, 60, 68), (80, 200, 230), ('metal', 'metal', 'glow'))
accessory('wings', (44, 30, 52), (112, 34, 62), (228, 220, 200), ('leather', 'leather', 'metal'))
accessory('tophat', (30, 28, 36), (168, 24, 30), (232, 190, 60), ('cloth', 'cloth', 'gold'))
accessory('halo', (255, 214, 60), (255, 246, 190), (255, 255, 255), ('glow', 'glow', 'glow'))
accessory('catears', (38, 32, 42), (240, 128, 168), (30, 26, 34), ('fur', 'fur', 'cloth'))
accessory('bunnyears', (236, 232, 228), (244, 156, 184), (214, 208, 204), ('fur', 'fur', 'cloth'))
accessory('helmet', (90, 106, 62), (48, 52, 36), (120, 210, 230), ('leather', 'leather', 'glow'))
accessory('headphones', (34, 34, 42), (62, 64, 76), (30, 220, 245), ('metal', 'leather', 'glow'))
accessory('santa', (196, 26, 32), (244, 244, 246), (255, 255, 255), ('cloth', 'fur', 'fur'))
accessory('witch', (54, 30, 76), (232, 140, 30), (240, 200, 70), ('cloth', 'leather', 'gold'))
accessory('antlers', (146, 100, 58), (96, 62, 34), (226, 206, 170), ('leather', 'fur', 'leather'))
accessory('chef', (244, 244, 240), (206, 206, 202), (244, 244, 240), ('cloth', 'cloth', 'cloth'))
accessory('respirator', (70, 76, 82), (40, 40, 46), (232, 190, 40), ('leather', 'metal', 'cloth'))
accessory('eyepatch', (26, 22, 24), (190, 30, 34), (26, 22, 24), ('leather', 'leather', 'leather'))
accessory('mustache', (74, 46, 24), (74, 46, 24), (74, 46, 24), ('fur', 'fur', 'fur'))
accessory('bandana', (176, 28, 34), (120, 18, 24), (240, 240, 240), ('cloth', 'cloth', 'cloth'))
accessory('goggles', (110, 74, 40), (46, 34, 26), (255, 160, 40), ('metal', 'leather', 'glow'))
accessory('cape', (150, 20, 32), (226, 180, 56), (255, 214, 90), ('cloth', 'gold', 'gold'))
accessory('quiver', (112, 72, 38), (66, 42, 22), (214, 60, 50), ('leather', 'leather', 'cloth'))
accessory('jetpack', (168, 174, 186), (58, 62, 74), (255, 150, 30), ('metal', 'metal', 'glow'))
accessory('shield', (40, 78, 150), (190, 196, 210), (232, 190, 60), ('metal', 'metal', 'gold'))
accessory('guitar', (190, 120, 40), (80, 48, 24), (30, 24, 20), ('leather', 'leather', 'leather'))
