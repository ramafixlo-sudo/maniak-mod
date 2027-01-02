"""Textures and item/block models of the Collector, the hook, the sack, the chainsaw and the pepper spray."""
import json
import random
from PIL import Image, ImageDraw

random.seed(21)
R = 'src/main/resources/assets/maniak/'
S = 4
import os
os.makedirs(R + 'textures/entity', exist_ok=True)

skin, cloth, leather = (132, 112, 100), (78, 64, 50), (92, 52, 34)
iron, burlap, black, amber = (78, 78, 84), (150, 118, 72), (30, 24, 22), (255, 176, 40)


def paint(im, box, color, spread=12, stains=0, seams=False, rust=False):
    x0, y0, x1, y1 = [v * S for v in box]
    d = ImageDraw.Draw(im)
    for y in range(y0, y1):
        for x in range(x0, x1):
            k = random.randint(-spread, spread) - 18 * (y - y0) // max(1, y1 - y0)
            if (x // 2 + y // 3) % 5 == 0:
                k -= 8
            im.putpixel((x, y), tuple(max(0, min(255, c + k)) for c in color) + (255,))
    for _ in range(stains):
        x, y = random.randrange(x0, x1 - 6), random.randrange(y0, y1 - 6)
        shade = (130, 66, 30) if rust else (52, 30, 22)
        for _ in range(26):
            px, py = x + int(random.gauss(3, 2.4)), y + int(random.gauss(3, 2.4))
            if x0 <= px < x1 and y0 <= py < y1:
                im.putpixel((px, py), shade + (255,))
    if seams:
        for y in range(y0 + 26, y1, 34):
            d.line([(x0, y), (x1 - 1, y)], fill=(34, 24, 18, 255), width=2)
            for x in range(x0 + 4, x1 - 4, 10):
                d.line([(x, y - 4), (x + 3, y + 4)], fill=(205, 186, 140, 255), width=2)


def entity(name, coat, apron, legs, sackcloth, glow, extra_seed):
    random.seed(extra_seed)
    im = Image.new('RGBA', (128 * S, 128 * S))
    paint(im, (0, 0, 64, 32), coat, stains=40, seams=True)
    paint(im, (64, 0, 96, 32), apron, stains=22, seams=True)
    paint(im, (96, 0, 128, 32), legs, stains=14, seams=True)
    paint(im, (0, 32, 32, 64), skin, stains=18, seams=True)
    paint(im, (32, 32, 72, 64), skin, stains=10)
    paint(im, (72, 32, 128, 64), sackcloth, spread=22, stains=24, seams=True)
    paint(im, (0, 64, 64, 80), iron, spread=16, stains=34, rust=True)
    paint(im, (64, 64, 104, 88), black, spread=7)
    paint(im, (104, 64, 120, 80), glow, spread=30)
    paint(im, (0, 80, 64, 96), (112, 112, 120), spread=26, stains=12, rust=True)
    # face behind the cage: stitched mouth and a sunken dead eye; head front face is u41..50, v41..51
    d = ImageDraw.Draw(im)


    def face(x0, y0, x1, y1, color):
        d.rectangle([x0 * S, y0 * S, x1 * S - 1, y1 * S - 1], fill=color)


    face(42, 43, 45, 45, (18, 10, 10, 255))
    face(46, 43, 49, 45, (18, 10, 10, 255))
    face(43, 47, 48, 49, (30, 12, 12, 255))
    for x in range(43, 49):
        d.line([(x * S + 1, 46 * S + 2), (x * S + 3, 49 * S + 1)], fill=(210, 190, 150, 255), width=2)
    # chainsaw paint and steel, then the holiday things
    paint(im, (0, 96, 48, 114), (176, 34, 26), spread=12, stains=14, rust=False)
    paint(im, (48, 96, 88, 116), (168, 172, 182), spread=20, stains=8, rust=True)
    paint(im, (88, 96, 128, 112), (188, 24, 36), spread=10)
    paint(im, (0, 114, 48, 128), (236, 238, 244), spread=18)
    for i, color in enumerate(((255, 40, 40), (40, 230, 70), (60, 130, 255), (255, 220, 40))):
        paint(im, (64 + i * 8, 88, 72 + i * 8, 96), color, spread=20)
    im.save(R + 'textures/entity/' + name)





entity('collector.png', cloth, leather, (58, 52, 50), burlap, amber, 21)
entity('collector_newyear.png', (170, 26, 34), (28, 110, 52), (130, 20, 30), (178, 32, 40), (120, 220, 255), 21)


def cube(a, b, texture):
    faces = {f: {'texture': '#' + texture, 'uv': [0, 0, 16, 16]} for f in ('north', 'south', 'east', 'west', 'up', 'down')}
    return {'from': a, 'to': b, 'faces': faces}


def model(path, parts, display=None):
    used = sorted({p['faces']['up']['texture'][1:] for p in parts})
    textures = {m: f'maniak:items/mat_{m}' for m in used}
    textures['particle'] = textures[used[0]]
    data = {'textures': textures, 'elements': parts}
    if display:
        data['display'] = display
    json.dump(data, open(R + path, 'w'), indent=1)


def hand(scale, gui):
    return {'gui': {'rotation': [30, 45, 0], 'scale': [gui] * 3},
            'ground': {'translation': [0, 2, 0], 'scale': [0.5] * 3},
            'thirdperson_righthand': {'rotation': [0, -90, 0], 'translation': [0, 3, 0], 'scale': [scale] * 3},
            'firstperson_righthand': {'rotation': [0, -80, 10], 'translation': [0, 3, 0], 'scale': [scale] * 3}}


saw = [cube([5, 4, 3], [11, 10, 9], 'red'), cube([5.5, 10, 4], [6.5, 12.5, 8], 'black'), cube([9.5, 10, 4], [10.5, 12.5, 8], 'black'),
       cube([5.5, 12, 4], [10.5, 13, 8], 'black'), cube([6, 3, 3], [10, 4, 9], 'iron'), cube([11, 5, 4], [12, 9, 8], 'black'),
       cube([7.3, 5, 9], [8.7, 9, 24], 'steel'), cube([7.5, 5.5, 24], [8.5, 8.5, 25], 'steel'),
       cube([4.5, 6, 4], [5, 8, 6], 'iron'), cube([6, 4.5, 1], [10, 7.5, 3], 'black')]
for z in range(10, 24, 2):
    saw.append(cube([7.6, 9, z], [8.4, 10, z + 1], 'iron'))
    saw.append(cube([7.6, 4, z + 1], [8.4, 5, z + 2], 'iron'))
model('models/item/chainsaw.json', saw, hand(0.9, 0.6))
model('models/item/sack.json', [cube([3, 0, 4], [13, 9, 12], 'leather'), cube([4, 9, 5], [12, 11, 11], 'leather'),
                                cube([6, 11, 7], [10, 12.5, 9], 'iron'), cube([5, 12.5, 6], [11, 14, 10], 'leather'),
                                cube([2.6, 2, 5], [3, 6, 9], 'cloth')], hand(0.75, 0.85))
model('models/item/pepper.json', [cube([5.5, 0, 5.5], [10.5, 10, 10.5], 'red'), cube([5.3, 3, 5.3], [10.7, 6, 10.7], 'black'),
                                  cube([6.5, 10, 6.5], [9.5, 11.5, 9.5], 'steel'), cube([6, 11.5, 6], [10, 13.5, 10], 'black'),
                                  cube([7.5, 12, 5], [8.5, 13, 6], 'iron')], hand(0.7, 1.0))
hook = [cube([3, 0, 3], [13, 2, 13], 'iron'), cube([7, 2, 11], [9, 30, 13], 'leather'), cube([7, 28, 4], [9, 30, 11], 'leather'),
        cube([7.5, 22, 5], [8.5, 28, 6], 'steel'), cube([7.5, 20, 5], [8.5, 22, 9], 'steel'), cube([7.5, 22, 8], [8.5, 24, 9], 'steel'),
        cube([6.5, 14, 10.5], [9.5, 16, 13.5], 'iron'), cube([6.8, 26, 10.8], [9.2, 27, 13.2], 'blood')]
model('models/block/hook.json', hook, {'gui': {'rotation': [30, 45, 0], 'translation': [0, -3, 0], 'scale': [0.42] * 3}})
json.dump({'parent': 'maniak:block/hook'}, open(R + 'models/item/hook.json', 'w'))
json.dump({'variants': {'normal': {'model': 'maniak:hook'}}}, open(R + 'blockstates/hook.json', 'w'))

lang = {'tile.maniak.hook.name': 'Крюк', 'item.maniak.sack.name': 'Мешок маньяка', 'item.maniak.chainsaw.name': 'Бензопила',
        'item.maniak.pepper.name': 'Перцовый баллончик', 'entity.maniak.collector.name': 'Коллекционер',
        'maniak.msg.notdowned': 'Рядом нет раненого выжившего', 'maniak.msg.grabbed': '%s в мешке. Отнеси на крюк (ПКМ по крюку)',
        'maniak.msg.hooked': '%s повешен на крюк!', 'maniak.msg.struggle': 'Вырываешься из мешка: %s%%',
        'maniak.msg.escapefail': 'Не вышло! Осталось попыток: %s', 'maniak.msg.escapedhook': 'Ты вырвался!',
        'maniak.hud.hooked': 'Ты на крюке: %s сек. R - попытаться сорваться',
        'maniak.hud.sack': 'Ты в мешке. Жми R, чтобы вырваться'}
for name in ('ru_ru', 'en_us'):
    path = R + f'lang/{name}.lang'
    text = open(path).read().rstrip('\n')
    open(path, 'w').write(text + '\n' + ''.join(f'{k}={v}\n' for k, v in lang.items() if k + '=' not in text))
