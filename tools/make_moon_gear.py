"""TWD 2.6: Moon iron tools and armor, the Lunar Blade and the Crystal Pickaxe - icons, armor layer, tags, lang."""
import json, math, os, random, sys
sys.path.insert(0, os.path.dirname(__file__))
from make_space_art import Img, mix, sh, dark, item_files, jd, A, T

IRON = (176, 192, 214); IRON_D = (100, 112, 132); HANDLE = (110, 78, 50); CRY = (200, 120, 255); CRY_L = (246, 220, 255)


def line(im, pts, col, w=1, grad=None):
    for i, (x, y) in enumerate(pts):
        c = col if grad is None else mix(grad[0], grad[1], i / max(1, len(pts) - 1))
        im.px(x, y, c)
        if w > 1: im.px(x + 1, y, dark(c, 0.75))


def diag(x0, y0, n): return [(x0 + i, y0 - i) for i in range(n)]


def handle(im, n=6, x0=2, y0=13):
    for i in range(n):
        im.px(x0 + i, y0 - i, HANDLE if i % 2 else sh(HANDLE, 20)); im.px(x0 + i + 1, y0 - i, dark(HANDLE, 0.7))


def sword(metal, light_, crystal=False):
    im = Img()
    handle(im, 4, 2, 13)
    for (x, y) in ((4, 9), (5, 10), (6, 11), (3, 8), (7, 12)): im.px(x, y, (60, 60, 70) if not crystal else (90, 60, 120))   # cross guard
    for i in range(9):
        x, y = 6 + i, 9 - i
        im.px(x, y, light_ if i < 8 else (255, 255, 255)); im.px(x + 1, y, metal); im.px(x, y + 1, dark(metal, 0.7))
    if crystal:
        for i in range(0, 9, 2): im.px(6 + i, 9 - i, (255, 240, 255))
    im.px(15, 0, (255, 255, 255))
    im.outline(0.3); return im


def pickaxe(metal, light_, crystal=False):
    im = Img()
    for i in range(10): im.px(3 + i, 13 - i, HANDLE if i % 2 else sh(HANDLE, 20)); im.px(4 + i, 13 - i, dark(HANDLE, 0.7))
    head = [(6, 2), (7, 1), (8, 1), (9, 1), (10, 1), (11, 2), (12, 3), (13, 4), (14, 5), (14, 6), (14, 7), (5, 3), (4, 3)]
    for i, (x, y) in enumerate(head):
        im.px(x, y, light_ if i < 6 else metal); im.px(x, y + 1, dark(metal, 0.7))
    if crystal: im.px(8, 1, (255, 255, 255)); im.px(13, 4, (255, 255, 255))
    im.outline(0.3); return im


def axe(metal, light_):
    im = Img()
    for i in range(10): im.px(3 + i, 13 - i, HANDLE if i % 2 else sh(HANDLE, 20)); im.px(4 + i, 13 - i, dark(HANDLE, 0.7))
    shape = ["...##..", "..####.", ".######", ".######", "..#####", "...###.", "....#.."]
    for j, row in enumerate(shape):
        for i, ch in enumerate(row):
            if ch == '#': im.px(8 + i, 0 + j, mix(light_, dark(metal, 0.8), (i + j) / 10))
    for j in range(2, 5): im.px(14, j, (255, 255, 255))
    im.outline(0.3); return im


def shovel(metal, light_):
    im = Img()
    for i in range(10): im.px(2 + i, 13 - i, HANDLE if i % 2 else sh(HANDLE, 20)); im.px(3 + i, 13 - i, dark(HANDLE, 0.7))
    for (x, y) in ((11, 3), (12, 2), (13, 1), (12, 3), (13, 2), (14, 1), (12, 4), (13, 3), (14, 2), (11, 4), (13, 4), (14, 3)):
        im.px(x, y, mix(light_, metal, (x - 11) / 3))
    im.outline(0.3); return im


def armor_icon(part, col, light_):
    im = Img()
    rect = lambda x0, y0, x1, y1: [im.px(x, y, mix(light_, dark(col, 0.7), (x - x0) / max(1, x1 - x0))) for y in range(y0, y1 + 1) for x in range(x0, x1 + 1)]
    if part == 'helmet':
        rect(3, 3, 12, 10)
        for x in range(4, 12):
            for y in range(6, 8): im.px(x, y, (40, 60, 90))
        for (x, y) in ((3, 10), (4, 10), (11, 10), (12, 10), (3, 11), (12, 11)): im.px(x, y, dark(col, 0.7))
        for x in range(4, 12): im.p[x, 10] = (0, 0, 0, 0)
        for x in range(4, 12): im.px(x, 3, light_)
        for x in range(6, 10): im.px(x, 2, CRY)
        im.px(5, 6, (120, 200, 255)); im.px(10, 6, (120, 200, 255))
    elif part == 'chestplate':
        rect(2, 2, 13, 13)
        for y in range(2, 6): im.px(6, y, (0, 0, 0)); im.px(9, y, (0, 0, 0))
        for x in range(6, 10):
            for y in range(2, 5): im.p[x, y] = (0, 0, 0, 0)
        for x in range(5, 11): im.px(x, 8, CRY)
    elif part == 'leggings':
        rect(3, 2, 12, 5)
        for y in range(5, 14):
            for x in (3, 4, 5, 6): im.px(x, y, mix(light_, col, (x - 3) / 4))
            for x in (9, 10, 11, 12): im.px(x, y, mix(light_, col, (x - 9) / 4))
        for x in range(3, 13): im.px(x, 3, CRY)
    else:
        for (x0, x1) in ((2, 6), (9, 13)):
            for y in range(6, 12):
                for x in range(x0, x1 + 1): im.px(x, y, mix(light_, col, (x - x0) / 4))
            for x in range(x0, x1 + 2): im.px(x, 12, dark(col, 0.5))
            im.px(x0 + 1, 7, CRY)
    im.outline(0.3); return im


def armor_layer():
    r = random.Random(61)
    h = Img(64, 32)
    def area(x0, y0, x1, y1, col=IRON, n=6):
        for y in range(y0, y1):
            for x in range(x0, x1): h.px(x, y, sh(col, r.randint(-n, n) + (12 if y in (y0,) else 0)))
    area(0, 0, 32, 16); area(8, 0, 16, 8, sh(IRON, 14))
    for x in range(9, 15): h.px(x, 11, (40, 60, 90)); h.px(x, 12, (60, 90, 130))      # visor slit
    h.px(10, 11, (120, 200, 255)); h.px(13, 11, (120, 200, 255))
    for x in range(0, 32, 4): h.px(x, 9, CRY)
    area(16, 16, 40, 32); area(20, 16, 28, 20, sh(IRON, 12))
    for y in range(20, 32): h.px(23, y, IRON_D); h.px(24, y, IRON_D)                    # centre ridge
    for (x, y) in ((22, 23), (25, 23), (23, 26), (24, 26)): h.px(x, y, CRY)
    area(40, 16, 56, 32)
    for x in range(40, 56): h.px(x, 20, IRON_D); h.px(x, 28, CRY if x % 3 == 0 else IRON_D)
    area(0, 16, 16, 32)
    for x in range(0, 16): h.px(x, 28, IRON_D); h.px(x, 31, dark(IRON, 0.5))
    h.save(f'{T}/entity/equipment/humanoid/moon_iron.png')
    lg = Img(64, 32)
    for y in range(16, 32):
        for x in range(0, 16): lg.px(x, y, sh(IRON, r.randint(-6, 6)))
    for x in range(0, 16): lg.px(x, 22, IRON_D); lg.px(x, 23, CRY if x % 4 == 0 else IRON_D)
    for y in range(16, 20):
        for x in range(16, 40): lg.px(x, y, sh(IRON, r.randint(-6, 6)))
    lg.save(f'{T}/entity/equipment/humanoid_leggings/moon_iron.png')


if __name__ == '__main__':
    L = json.load(open(f'{A}/lang/en_us.json'))
    light_ = (226, 236, 250)
    I = {'moon_iron_sword': ('Moon Iron Sword', sword(IRON, light_)), 'moon_iron_pickaxe': ('Moon Iron Pickaxe', pickaxe(IRON, light_)),
         'moon_iron_axe': ('Moon Iron Axe', axe(IRON, light_)), 'moon_iron_shovel': ('Moon Iron Shovel', shovel(IRON, light_)),
         'lunar_blade': ('Lunar Blade', sword(CRY, CRY_L, True)), 'crystal_pickaxe': ('Crystal Pickaxe', pickaxe(CRY, CRY_L, True)),
         'moon_iron_helmet': ('Moon Iron Helmet', armor_icon('helmet', IRON, light_)), 'moon_iron_chestplate': ('Moon Iron Chestplate', armor_icon('chestplate', IRON, light_)),
         'moon_iron_leggings': ('Moon Iron Leggings', armor_icon('leggings', IRON, light_)), 'moon_iron_boots': ('Moon Iron Boots', armor_icon('boots', IRON, light_))}
    for k, (t, im) in I.items():
        im.save(f'{T}/item/{k}.png'); item_files(k, t, L, handheld=k.endswith(('sword', 'pickaxe', 'axe', 'shovel', 'blade')))
    armor_layer()
    jd({"layers": {"humanoid": [{"texture": "kiyamet:moon_iron"}], "humanoid_leggings": [{"texture": "kiyamet:moon_iron"}]}}, 'equipment/moon_iron.json')
    D = os.path.join(os.path.dirname(__file__), '..', 'src/main/resources/data')
    os.makedirs(f'{D}/kiyamet/tags/item', exist_ok=True)
    json.dump({"values": ["kiyamet:moon_iron_ingot"]}, open(f'{D}/kiyamet/tags/item/moon_iron_repair.json', 'w'))
    json.dump({"values": ["kiyamet:moon_crystal"]}, open(f'{D}/kiyamet/tags/item/moon_crystal_repair.json', 'w'))
    L.update({'tooltip.kiyamet.lunar_blade': 'Whatever it hits floats up into the sky|Longer on the Moon',
              'tooltip.kiyamet.crystal_pickaxe': 'Digs as fast as thought (Haste while held)',
              'tooltip.kiyamet.moon_iron_chestplate': 'Full Moon iron set: the Lunar Step - jump higher, fall softly'})
    json.dump(L, open(f'{A}/lang/en_us.json', 'w'), indent=1, ensure_ascii=False)
    print('moon gear ok')
