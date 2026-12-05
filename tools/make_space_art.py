"""TWD 2.5 art: Moon blocks, ores, machines, rocket parts, fuel, space suit + armor layer, oxygen tanks, the Earth and the Moon in the sky."""
import json, math, os, random
from PIL import Image, ImageDraw
A = os.path.join(os.path.dirname(__file__), '..', 'src/main/resources/assets/kiyamet')
T = f'{A}/textures'
for d in ('block', 'item', 'entity/equipment/humanoid', 'entity/equipment/humanoid_leggings'): os.makedirs(f'{T}/{d}', exist_ok=True)


def cl(v): return max(0, min(255, int(v)))
def mix(a, b, t): return tuple(cl(a[i] + (b[i] - a[i]) * t) for i in range(3))
def sh(c, n): return tuple(cl(v + n) for v in c[:3])
def dark(c, k): return tuple(cl(v * k) for v in c[:3])


class Img:
    def __init__(s, w=16, h=16, fill=None):
        s.w, s.h = w, h
        s.im = Image.new('RGBA', (w, h), (fill + (255,)) if fill else (0, 0, 0, 0))
        s.p = s.im.load()
    def px(s, x, y, c, a=255):
        x, y = int(x), int(y)
        if 0 <= x < s.w and 0 <= y < s.h: s.p[x, y] = tuple(cl(v) for v in c[:3]) + (a,)
    def get(s, x, y): return s.p[int(x) % s.w, int(y) % s.h]
    def save(s, path): s.im.save(path)
    def outline(s, k=0.35):
        src = s.im.copy(); sp = src.load()
        for y in range(s.h):
            for x in range(s.w):
                if sp[x, y][3]: continue
                for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    if 0 <= x + a < s.w and 0 <= y + b < s.h and sp[x + a, y + b][3]:
                        s.px(x, y, dark(sp[x + a, y + b], k)); break


def vnoise(seed, sc=4.0):
    r = random.Random(seed); g = {}
    def val(ix, iy):
        k = (ix % 64, iy % 64)
        if k not in g: g[k] = r.random()
        return g[k]
    def f(x, y):
        x /= sc; y /= sc; ix, iy = int(math.floor(x)), int(math.floor(y)); fx, fy = x - ix, y - iy
        fx, fy = fx * fx * (3 - 2 * fx), fy * fy * (3 - 2 * fy)
        a = val(ix, iy) * (1 - fx) + val(ix + 1, iy) * fx
        b = val(ix, iy + 1) * (1 - fx) + val(ix + 1, iy + 1) * fx
        return a * (1 - fy) + b * fy
    return f


# ================================================================ blocks
def stone_like(name, base, seed, spread=14, cracks=0, pores=0, specks=0, blotch=0.5):
    r = random.Random(seed); n1 = vnoise(seed, 5); n2 = vnoise(seed + 1, 2.2)
    im = Img(16, 16)
    for y in range(16):
        for x in range(16):
            v = (n1(x, y) - 0.5) * spread * 2 * blotch + (n2(x, y) - 0.5) * spread + r.randint(-4, 4)
            im.px(x, y, sh(base, v))
    for _ in range(pores):                                   # vesicles: dark holes with a lit lower rim
        x, y = r.randrange(16), r.randrange(15)
        im.px(x, y, dark(base, 0.55)); im.px(x, y + 1, sh(base, 18))
        if r.random() < 0.4: im.px(x + 1, y, dark(base, 0.65))
    for _ in range(cracks):
        x, y = r.randrange(16), r.randrange(16)
        for i in range(r.randint(3, 6)):
            im.px(x, y, dark(base, 0.62)); im.px(x + 1, y, sh(base, 10))
            x += r.choice((-1, 0, 1)); y += 1
    for _ in range(specks):
        im.px(r.randrange(16), r.randrange(16), sh(base, 34))
    return im


def regolith():
    im = stone_like('regolith', (170, 170, 166), 11, spread=8, specks=10, blotch=0.4)
    r = random.Random(3)
    for _ in range(9):                                       # pebbles
        x, y = r.randrange(15), r.randrange(15)
        c = (128, 128, 124) if r.random() < 0.6 else (196, 196, 192)
        im.px(x, y, c); im.px(x + 1, y, sh(c, -10)); im.px(x, y + 1, sh(c, -22))
    for _ in range(5):                                       # footprint-like dimples
        x, y = r.randrange(16), r.randrange(16)
        im.px(x, y, (150, 150, 146))
    return im


def ore(base_im, col, seed, clusters, glow=False, crystal=False):
    im = base_im; r = random.Random(seed)
    spots = [(3, 3), (10, 2), (2, 10), (11, 11), (7, 7), (13, 6)][:clusters]
    for (cx, cy) in spots:
        cx += r.randint(-1, 1); cy += r.randint(-1, 1)
        shape = [(0, 0), (1, 0), (0, 1), (1, 1), (2, 1), (1, 2)] if not crystal else [(1, 0), (1, 1), (0, 1), (2, 1), (1, 2), (0, 2), (2, 2), (1, 3)]
        for (dx, dy) in shape:
            if r.random() < 0.85:
                t = (dx + dy) / 4
                c = mix(sh(col, 50 if glow else 40), dark(col, 0.6), t)
                im.px(cx + dx, cy + dy, c)
        im.px(cx, cy, sh(col, 90 if glow else 60))                      # highlight
        im.px(cx + 2, cy + 2, dark(col, 0.45))                          # shadow
        if glow:
            for (dx, dy) in ((-1, 1), (3, 1), (1, -1), (1, 3)):
                o = im.get(cx + dx, cy + dy); im.px(cx + dx, cy + dy, mix(o, col, 0.35))
    return im


def bricks(base):
    im = Img(16, 16); r = random.Random(5); n = vnoise(9, 3)
    for y in range(16):
        for x in range(16):
            row = y // 4; off = 4 if row % 2 else 0
            mortar = y % 4 == 3 or (x + off) % 8 == 7
            c = dark(base, 0.62) if mortar else sh(base, (n(x, y) - 0.5) * 16 + r.randint(-3, 3) + (10 if y % 4 == 0 else 0) - (6 if y % 4 == 2 else 0))
            im.px(x, y, c)
    return im


def polished(base):
    im = Img(16, 16); r = random.Random(6)
    for y in range(16):
        for x in range(16):
            edge = x in (0, 15) or y in (0, 15)
            c = sh(base, r.randint(-3, 3) + (14 if x == 0 or y == 0 else -16 if edge else 0) + (4 if 2 < x < 13 and 2 < y < 13 else 0))
            im.px(x, y, c)
    return im


def metal_block(base, rivets=True, seams=True):
    im = Img(16, 16); r = random.Random(8)
    for y in range(16):
        for x in range(16):
            n = r.randint(-3, 3) + (16 if y == 0 or x == 0 else -18 if y == 15 or x == 15 else 0) + int(6 * math.sin((x + y) * 0.5))
            if seams and (y == 7) and 0 < x < 15: n -= 20
            if seams and y == 8 and 0 < x < 15: n += 10
            im.px(x, y, sh(base, n))
    if rivets:
        for (x, y) in ((2, 2), (13, 2), (2, 12), (13, 12)):
            im.px(x, y, sh(base, 40)); im.px(x + 1, y + 1, sh(base, -30))
    return im


def meteorite():
    im = stone_like('meteorite', (40, 36, 40), 21, spread=10, specks=0)
    r = random.Random(22)
    x, y = 2, 0
    for i in range(22):                                     # molten cracks
        c = (250, 150, 40) if r.random() < 0.6 else (200, 70, 20)
        im.px(x, y, c); x += r.choice((-1, 1, 1)); y += r.choice((0, 1))
        if x > 15 or y > 15: x, y = r.randrange(16), r.randrange(4)
    for _ in range(6):                                      # metal glints
        x, y = r.randrange(16), r.randrange(16); im.px(x, y, (190, 196, 210)); im.px(x + 1, y, (120, 126, 140))
    return im


def launch_pad_top():
    im = metal_block((120, 124, 130), rivets=False, seams=False)
    for y in range(16):
        for x in range(16):
            if 2 <= x <= 13 and 2 <= y <= 13 and (x + y) % 4 == 0: im.px(x, y, (156, 160, 166))       # diamond tread
            if 2 <= x <= 13 and 2 <= y <= 13 and (x + y) % 4 == 1: im.px(x, y, (96, 100, 106))
            if x < 2 or x > 13 or y < 2 or y > 13:                                                    # hazard border
                im.px(x, y, (236, 190, 30) if ((x + y) // 2) % 2 == 0 else (28, 28, 30))
    return im


def assembly_top():
    im = Img(16, 16, (34, 82, 150)); r = random.Random(30)
    for y in range(16):
        for x in range(16):
            n = r.randint(-4, 4) + (10 if (x % 4 == 0 or y % 4 == 0) else 0)
            im.px(x, y, sh((34, 82, 150), n))
    W = (226, 236, 250)
    for y in range(3, 13): im.px(8, y, W); im.px(7, y, W) if 5 < y < 12 else None          # a rocket blueprint
    im.px(7, 2, W); im.px(8, 2, W); im.px(7, 3, W)
    for (x, y) in ((6, 10), (5, 11), (9, 10), (10, 11), (6, 12), (9, 12)): im.px(x, y, W)
    for x in range(2, 5): im.px(x, 14, W)
    for y in range(2, 6): im.px(13, y, W)
    for x in range(0, 16): im.px(x, 0, (90, 70, 50)); im.px(x, 15, (70, 54, 40))
    return im


def assembly_side():
    im = metal_block((96, 100, 108), rivets=True, seams=False)
    for x in range(16): im.px(x, 0, (120, 92, 60)); im.px(x, 1, (98, 74, 48))           # wooden top edge
    for (x, y, c) in ((3, 5, (200, 200, 206)), (3, 6, (200, 200, 206)), (3, 7, (120, 70, 40)), (3, 8, (120, 70, 40)),       # a wrench and a screwdriver on the side
                      (7, 5, (180, 30, 30)), (7, 6, (180, 30, 30)), (7, 7, (200, 200, 206)), (7, 8, (200, 200, 206)), (7, 9, (200, 200, 206))):
        im.px(x, y, c)
    for x in range(10, 14):
        for y in range(5, 10): im.px(x, y, (36, 40, 44) if (x + y) % 2 else (60, 64, 70))   # vent
    for x in range(1, 15): im.px(x, 12, (230, 180, 40) if x % 3 else (30, 30, 30))
    return im


def oxygen_side():
    im = metal_block((222, 226, 230), rivets=True, seams=False)
    for y in range(3, 13):                                    # a glass tube with bubbles
        for x in range(3, 7):
            c = (90, 170, 220) if x in (4, 5) else (60, 120, 170)
            if (y * 3 + x) % 7 == 0: c = (220, 246, 255)
            im.px(x, y, c)
    for x in range(9, 13):                                    # gauge
        for y in range(3, 7): im.px(x, y, (30, 34, 38) if (x - 10.5) ** 2 + (y - 4.5) ** 2 > 2.4 else (240, 240, 230))
    im.px(10, 4, (200, 30, 30)); im.px(11, 5, (200, 30, 30))
    for y in range(9, 13):
        for x in range(9, 13): im.px(x, y, (40, 44, 48) if y % 2 else (120, 124, 130))
    im.px(13, 13, (60, 230, 90)); im.px(2, 13, (60, 230, 90))
    return im


def oxygen_top():
    im = metal_block((200, 204, 210), rivets=True, seams=False)
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - 7.5, y - 7.5)
            if d < 6:
                a = math.atan2(y - 7.5, x - 7.5)
                im.px(x, y, (60, 66, 72) if (int((a + math.pi) / (math.pi / 3)) % 2 == 0 and d > 1.5) else (150, 156, 162))
            if 5.6 < d < 6.6: im.px(x, y, (90, 96, 104))
    return im


def capsule_wall():
    im = Img(16, 16); r = random.Random(41)
    for y in range(16):
        for x in range(16):
            n = r.randint(-3, 3) + (-14 if x % 8 == 7 or y % 8 == 7 else 0) + (6 if x % 8 == 0 or y % 8 == 0 else 0)
            im.px(x, y, sh((226, 228, 232), n))
    for (x, y) in ((1, 1), (6, 1), (1, 6), (6, 6), (9, 9), (14, 9), (9, 14), (14, 14), (9, 1), (14, 1), (1, 9), (1, 14), (6, 9), (6, 14), (9, 6), (14, 6)): im.px(x, y, (170, 172, 178))
    return im


def capsule_window():
    im = Img(16, 16)
    for y in range(16):
        for x in range(16):
            if x in (0, 15) or y in (0, 15): im.px(x, y, (200, 204, 210))
            elif x in (1, 14) or y in (1, 14): im.px(x, y, (120, 124, 130))
            else:
                a = 70 + (40 if abs((x - y) % 9 - 3) < 1 else 0)
                im.px(x, y, (130, 170, 210), a)
    return im


def capsule_light():
    im = Img(16, 16)
    for y in range(16):
        for x in range(16):
            edge = x in (0, 15) or y in (0, 15)
            im.px(x, y, (190, 194, 200) if edge else (255, 252, 236) if (x + y) % 5 else (240, 236, 214))
    return im


def capsule_panel():
    im = Img(16, 16, (40, 44, 50)); r = random.Random(44)
    for y in range(16):
        for x in range(16): im.px(x, y, sh((40, 44, 50), r.randint(-3, 3) + (10 if y == 0 else 0)))
    for x in range(2, 14):
        for y in range(2, 7): im.px(x, y, (20, 60, 40) if (x + y) % 2 else (24, 72, 48))          # screen
    for x in range(3, 13): im.px(x, 4 + int(1.5 * math.sin(x)), (80, 240, 140))
    for i, c in enumerate(((220, 40, 40), (240, 200, 40), (60, 220, 90), (60, 140, 240), (220, 40, 40), (240, 240, 240))):
        x = 2 + (i % 3) * 4 + 1; y = 9 + (i // 3) * 3
        im.px(x, y, c); im.px(x + 1, y, dark(c, 0.7))
    im.px(13, 10, (200, 200, 200)); im.px(13, 11, (60, 60, 60)); im.px(13, 12, (200, 200, 200))           # valve lever
    return im


def hull_breach():
    im = capsule_wall(); r = random.Random(50)
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - 7.5, y - 7.5) + r.uniform(-1.2, 1.2)
            if d < 4: im.px(x, y, (4, 4, 10) if r.random() > 0.06 else (240, 240, 255))
            elif d < 5.5: im.px(x, y, (90, 84, 80) if r.random() < 0.6 else (40, 36, 34))
    im.px(4, 3, (255, 220, 100)); im.px(12, 11, (255, 200, 80))
    return im


# ================================================================ items (16x16, shaded, outlined)
def disc(im, cx, cy, rx, ry, col, light=(-0.6, -0.6), rough=0, seed=0):
    r = random.Random(seed)
    for y in range(im.h):
        for x in range(im.w):
            dx, dy = (x + 0.5 - cx) / rx, (y + 0.5 - cy) / ry
            d = dx * dx + dy * dy
            if d <= 1:
                l = -(dx * light[0] + dy * light[1])
                c = mix(dark(col, 0.5), sh(col, 40), max(0, min(1, 0.5 + l * 0.5 + (1 - d) * 0.15)))
                if rough: c = sh(c, r.randint(-rough, rough))
                im.px(x, y, c)


def rect(im, x0, y0, x1, y1, col, grad=True):
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            t = (x - x0) / max(1, x1 - x0)
            im.px(x, y, mix(sh(col, 34), dark(col, 0.6), t) if grad else col)


def engine(tier):
    im = Img()
    body = {1: (196, 120, 70), 2: (176, 182, 192), 3: (60, 56, 70)}[tier]
    trim = {1: (140, 80, 44), 2: (110, 116, 126), 3: (220, 176, 70)}[tier]
    rect(im, 5, 1, 10, 4, body)                                           # combustion chamber
    rect(im, 4, 4, 11, 5, trim)
    for i, y in enumerate(range(6, 15)):                                  # the bell, widening downward
        w = 2 + i * 0.55
        rect(im, int(7.5 - w), y, int(8 + w), y, body)
        im.px(int(7.5 - w), y, sh(body, 50)); im.px(int(8 + w), y, dark(body, 0.5))
    for x in range(2, 14): im.px(x, 15, dark(body, 0.4))
    im.px(4, 2, trim); im.px(11, 2, trim); im.px(3, 3, trim); im.px(12, 3, trim)          # fuel lines
    if tier == 3:
        for y in range(7, 14, 2): im.px(8, y, (180, 120, 255))
    for x in range(6, 10): im.px(x, 14, (255, 180, 60) if tier >= 2 else (255, 140, 40))
    im.outline(); return im


def cylinder_item(col, band, cap=(150, 154, 160), vertical=True, label=None):
    im = Img()
    for y in range(2, 14):
        for x in range(4, 12):
            t = (x - 4) / 7
            c = mix(sh(col, 40), dark(col, 0.55), t ** 0.8)
            if y in (6, 7) and band: c = mix(sh(band, 30), dark(band, 0.6), t)
            im.px(x, y, c)
    for x in range(5, 11): im.px(x, 1, cap); im.px(x, 14, dark(cap, 0.7))
    im.px(7, 0, cap); im.px(8, 0, dark(cap, 0.8))
    if label:
        for (x, y) in label: im.px(x, y, (30, 30, 30))
    im.outline(); return im


def hull_item():
    im = Img()
    for y in range(1, 15):
        for x in range(2, 14):
            curve = int(2 * math.sin((x - 2) / 11 * math.pi))
            if y - curve < 1 or y - curve > 12: continue
            c = mix((250, 250, 252), (176, 178, 184), (x - 2) / 11)
            if (y - curve) in (4, 9): c = (30, 30, 34)
            if x in (7, 8) and (y - curve) % 3 == 0: c = (140, 140, 146)
            im.px(x, y, c)
    im.outline(); return im


def capsule_item():
    im = Img()
    for y in range(2, 15):
        w = 1 + (y - 2) * 0.45
        for x in range(int(8 - w), int(8 + w) + 1):
            t = (x - (8 - w)) / max(1, 2 * w)
            im.px(x, y, mix((252, 252, 255), (160, 162, 170), t))
    for x in range(4, 12): im.px(x, 14, (60, 60, 66))
    im.px(6, 8, (60, 120, 190)); im.px(7, 8, (90, 160, 220)); im.px(9, 8, (60, 120, 190)); im.px(10, 8, (90, 160, 220))
    im.px(8, 1, (180, 30, 30)); im.px(8, 0, (220, 60, 60))
    im.outline(); return im


def nose_item():
    im = Img()
    for y in range(1, 15):
        w = (y - 1) * 0.42
        for x in range(int(8 - w), int(8 + w) + 1):
            t = (x - (8 - w)) / max(1, 2 * w)
            c = (200, 34, 30) if y < 6 else (244, 244, 246)
            im.px(x, y, mix(sh(c, 30), dark(c, 0.6), t))
    im.outline(); return im


def legs_item():
    im = Img()
    for i in range(10):
        im.px(3 + i // 2, 3 + i, (170, 174, 182)); im.px(4 + i // 2, 3 + i, (110, 114, 122))
        im.px(12 - i // 2, 3 + i, (170, 174, 182)); im.px(11 - i // 2, 3 + i, (110, 114, 122))
    for x in range(5, 11): im.px(x, 3, (200, 204, 210)); im.px(x, 2, (130, 134, 140))
    for (x0, x1) in ((1, 5), (10, 14)):
        for x in range(x0, x1): im.px(x, 13, (150, 154, 160)); im.px(x, 14, (90, 94, 100))
    im.outline(); return im


def fuel_item():
    im = Img()
    rect(im, 3, 3, 12, 14, (200, 40, 34))
    for x in range(5, 11): im.px(x, 2, (60, 60, 64))
    im.px(10, 1, (60, 60, 64)); im.px(11, 1, (60, 60, 64))
    for (x, y) in ((7, 6), (8, 6), (6, 7), (8, 7), (9, 7), (6, 8), (7, 8), (8, 9), (7, 10), (8, 10), (9, 9)): im.px(x, y, (255, 200, 60))   # flame mark
    for (x, y) in ((7, 9), (8, 8)): im.px(x, y, (255, 240, 180))
    for x in range(3, 13): im.px(x, 12, (30, 30, 30))
    im.outline(); return im


def helium_cell():
    im = Img()
    for y in range(3, 13):
        for x in range(5, 11):
            t = (x - 5) / 5
            im.px(x, y, mix((170, 250, 255), (40, 150, 200), t), 230)
    for y in range(5, 11, 2): im.px(7, y, (240, 255, 255))
    for x in range(4, 12): im.px(x, 2, (196, 120, 70)); im.px(x, 13, (196, 120, 70)); im.px(x, 1, (140, 80, 44)); im.px(x, 14, (140, 80, 44))
    im.px(7, 0, (220, 160, 100)); im.px(8, 0, (220, 160, 100))
    im.outline(); return im


def raw_iron():
    im = Img()
    disc(im, 8, 8.5, 5.6, 4.8, (150, 156, 168), rough=10, seed=3)
    disc(im, 5.5, 6, 2.6, 2.2, (170, 176, 188), rough=6, seed=4)
    r = random.Random(5)
    for _ in range(6): im.px(r.randint(4, 11), r.randint(5, 12), (170, 100, 60))
    im.outline(); return im


def ingot(col):
    im = Img()
    for y in range(5, 12):
        inset = 11 - y if y < 8 else 0
        for x in range(2 + inset // 2, 14 - inset // 2):
            top = y < 8
            c = sh(col, 36 - (y - 5) * 4) if top else mix(col, dark(col, 0.55), (y - 8) / 3)
            if x == 2 + inset // 2 and top: c = sh(col, 60)
            im.px(x, y, c)
    im.px(5, 6, (255, 255, 255)); im.px(6, 6, sh(col, 70))
    im.outline(); return im


def crystal(col, seed):
    im = Img(); r = random.Random(seed)
    shards = [(8, 2, 13, 2.2), (5, 6, 13, 1.6), (11, 6, 13, 1.6)]
    for (cx, top, bot, w) in shards:
        for y in range(top, bot + 1):
            ww = w if y > top + 2 else w * (y - top + 1) / 3
            for x in range(int(cx - ww), int(cx + ww) + 1):
                t = (x - (cx - ww)) / max(1, 2 * ww)
                im.px(x, y, mix(sh(col, 80), dark(col, 0.5), t))
        im.px(int(cx), top + 1, (255, 255, 255))
    for x in range(4, 13): im.px(x, 14, dark(col, 0.4))
    im.outline(0.3); return im


def kit_item():
    im = Img()
    rect(im, 1, 4, 14, 14, (150, 110, 64))
    for x in range(1, 15): im.px(x, 4, (186, 140, 86)); im.px(x, 9, (110, 80, 46))
    for y in range(4, 15): im.px(1, y, (110, 80, 46)); im.px(14, y, (110, 80, 46))
    for y in range(5, 14): im.px(7, y, (244, 244, 246)); im.px(8, y, (200, 200, 206))                  # rocket stencil
    im.px(7, 4, (244, 244, 246)); im.px(6, 12, (200, 34, 30)); im.px(9, 12, (200, 34, 30)); im.px(6, 13, (200, 34, 30)); im.px(9, 13, (200, 34, 30))
    im.outline(); return im


def suit_item(part):
    im = Img(); W, G, B, Y = (240, 240, 244), (176, 178, 186), (40, 90, 200), (230, 180, 50)
    if part == 'helmet':
        disc(im, 8, 8, 6.2, 6, W)
        for y in range(6, 11):
            for x in range(4, 12):
                if (x - 8) ** 2 / 16 + (y - 8.4) ** 2 / 5 <= 1: im.px(x, y, mix((250, 210, 90), (160, 110, 30), (x - 4) / 8))
        im.px(5, 7, (255, 250, 220)); im.px(6, 7, (255, 240, 180))
        for x in range(3, 13): im.px(x, 13, G)
    elif part == 'suit':
        rect(im, 3, 2, 12, 12, W)
        for y in range(3, 12): im.px(1, y, W); im.px(2, y, sh(W, -20)); im.px(13, y, sh(W, -30)); im.px(14, y, dark(W, 0.7))
        for x in range(6, 10): im.px(x, 2, G)
        rect(im, 5, 4, 7, 6, B); im.px(10, 5, (200, 40, 40)); im.px(9, 5, (240, 240, 240)); im.px(11, 5, (40, 40, 200))
        for x in range(4, 12): im.px(x, 8, (200, 200, 206))
        im.px(6, 9, (60, 220, 90)); im.px(8, 9, (240, 200, 40)); im.px(10, 9, (220, 40, 40))
    elif part == 'leggings':
        rect(im, 4, 2, 11, 5, W)
        for y in range(5, 14):
            for x in (4, 5, 6): im.px(x, y, mix(W, G, (x - 4) / 3))
            for x in (9, 10, 11): im.px(x, y, mix(W, G, (x - 9) / 3))
        for x in range(4, 12): im.px(x, 3, B)
        im.px(5, 9, G); im.px(10, 9, G)
    else:
        for (x0, x1) in ((2, 6), (9, 13)):
            rect(im, x0, 5, x1, 10, W)
            for x in range(x0, x1 + 2): im.px(x, 11, (60, 60, 66)); im.px(x, 12, (40, 40, 44))
            for x in range(x0, x1 + 1): im.px(x, 6, B)
    im.outline(); return im


def tank_item(kind):
    col = {'small': (110, 140, 180), 'large': (70, 150, 100), 'pressurized': (50, 50, 60)}[kind]
    im = Img(); x0, x1 = (5, 10) if kind == 'small' else (4, 11)
    y0 = 4 if kind == 'small' else 2
    for y in range(y0, 14):
        for x in range(x0, x1 + 1):
            t = (x - x0) / (x1 - x0)
            c = mix(sh(col, 40), dark(col, 0.55), t)
            if kind == 'pressurized' and y in (5, 9, 12): c = mix((250, 210, 90), (160, 110, 30), t)
            im.px(x, y, c)
    for x in range(x0 + 1, x1): im.px(x, y0 - 1, sh(col, 30))
    im.px(7, y0 - 2, (180, 180, 186)); im.px(8, y0 - 2, (130, 130, 136)); im.px(9, y0 - 3, (60, 60, 66))
    if kind != 'small':
        for (x, y) in ((7, 7), (8, 7), (7, 8), (8, 8)): im.px(x, y, (240, 240, 230))
        im.px(8, 7, (200, 30, 30))
    im.px(x0 + 1, y0 + 1, (255, 255, 255))
    im.outline(); return im


def planet(name, size, seed, earth):
    im = Img(size, size); r = random.Random(seed)
    c = size / 2; R = size / 2 - 3
    land = vnoise(seed, size / 6); land2 = vnoise(seed + 1, size / 14); cloud = vnoise(seed + 2, size / 10); crat = vnoise(seed + 3, size / 9)
    for y in range(size):
        for x in range(size):
            dx, dy = (x + 0.5 - c) / R, (y + 0.5 - c) / R
            d = dx * dx + dy * dy
            if d > 1:
                if earth and d < 1.18: im.px(x, y, (120, 180, 255), int(160 * (1.18 - d) / 0.18))     # atmosphere glow
                continue
            z = math.sqrt(1 - d)
            light = max(0.08, min(1, 0.25 + 0.95 * (-dx * 0.55 - dy * 0.35 + z * 0.75)))
            # sample the surface on a sphere so continents curve at the edge
            u, v = x + dx * z * 4, y + dy * z * 4
            if earth:
                h = land(u, v) * 0.7 + land2(u, v) * 0.3
                if h > 0.56:
                    col = (86, 130, 60) if h < 0.66 else (150, 132, 86) if h < 0.72 else (120, 110, 90)
                    if abs(dy) > 0.82: col = (236, 240, 246)
                else:
                    col = (24, 70, 150) if h < 0.45 else (36, 96, 170)
                    if abs(dy) > 0.86: col = (226, 232, 240)
                cl_ = cloud(u * 1.3, v)
                if cl_ > 0.6: col = mix(col, (250, 252, 255), min(1, (cl_ - 0.6) * 3.5))
            else:
                h = land(u, v)
                col = (150, 150, 146) if h < 0.55 else (96, 96, 98)                                  # highlands / maria
                k = crat(u, v)
                if 0.7 < k < 0.74: col = sh(col, 30)
                elif 0.74 <= k < 0.8: col = sh(col, -26)
                col = sh(col, r.randint(-5, 5))
            rim = 1 - z
            col = mix(col, (0, 0, 0), (1 - light))
            if earth: col = mix(col, (130, 190, 255), rim ** 3 * 0.6)
            im.px(x, y, col)
    return im


# ================================================================ the space suit armor layer (64x32, vanilla humanoid UV)
def suit_layers():
    W, G, B, Y, D = (238, 238, 242), (190, 192, 200), (40, 90, 200), (240, 196, 70), (60, 60, 70)
    r = random.Random(77)
    h = Img(64, 32)
    def area(x0, y0, x1, y1, col, noise=4):
        for y in range(y0, y1):
            for x in range(x0, x1): h.px(x, y, sh(col, r.randint(-noise, noise)))
    # helmet: white shell, gold visor on the face
    area(0, 0, 32, 16, W)
    area(8, 0, 16, 8, sh(W, 8)); area(16, 0, 24, 8, G)
    for y in range(10, 15):
        for x in range(9, 15): h.px(x, y, mix((252, 214, 96), (170, 116, 30), (x - 9) / 6 + (y - 10) / 12))
    h.px(10, 10, (255, 250, 230)); h.px(11, 10, (255, 240, 190))
    for x in range(8, 16): h.px(x, 9, G); h.px(x, 15, G)
    for x in range(0, 32): h.px(x, 15, D)                                  # neck ring
    h.px(2, 11, (200, 40, 40)); h.px(26, 11, (60, 220, 90))                # lights on the sides
    # body: white suit, chest control box, flag, the life-support pack on the back
    area(16, 16, 40, 32, W)
    area(20, 16, 28, 20, G)
    for y in range(22, 27):
        for x in range(21, 27): h.px(x, y, (200, 202, 210))
    h.px(22, 23, (220, 40, 40)); h.px(24, 23, (240, 200, 40)); h.px(26, 23, (60, 220, 90)); h.px(22, 25, (60, 140, 240)); h.px(25, 25, D)
    for x in range(20, 28): h.px(x, 21, B)
    h.px(21, 28, (200, 40, 40)); h.px(22, 28, W); h.px(23, 28, (40, 40, 200))   # a little flag
    for y in range(20, 32):
        for x in range(32, 40): h.px(x, y, sh(G, r.randint(-3, 3)) if (x in (32, 39) or y in (20, 31)) else sh((220, 222, 228), r.randint(-3, 3)))
    for y in (23, 27):
        for x in range(33, 39): h.px(x, y, D)
    h.px(35, 25, (60, 220, 90))
    for x in range(16, 40): h.px(x, 31, D)                                 # belt
    # arms
    area(40, 16, 56, 32, W)
    for x in range(40, 56): h.px(x, 23, B); h.px(x, 30, D); h.px(x, 31, D)  # stripe + glove rings
    # boots (legs part of the main layer)
    area(0, 16, 16, 32, W)
    for x in range(0, 16): h.px(x, 28, D); h.px(x, 29, (90, 90, 96))
    for y in range(30, 32):
        for x in range(0, 16): h.px(x, y, (70, 70, 76))
    h.save(f'{T}/entity/equipment/humanoid/space_suit.png')
    lg = Img(64, 32)
    for y in range(16, 32):
        for x in range(0, 16): lg.px(x, y, sh(W, r.randint(-4, 4)))
    for x in range(0, 16): lg.px(x, 22, (190, 192, 200)); lg.px(x, 23, B)
    for y in range(16, 20):
        for x in range(16, 40): lg.px(x, y, sh(W, r.randint(-4, 4)))
    for x in range(16, 40): lg.px(x, 16, (60, 60, 70))
    lg.save(f'{T}/entity/equipment/humanoid_leggings/space_suit.png')


# ================================================================ write everything
def jd(o, p):
    os.makedirs(os.path.dirname(f'{A}/{p}'), exist_ok=True); json.dump(o, open(f'{A}/{p}', 'w'), indent=1)


def item_files(k, title, L, handheld=False):
    jd({"parent": "minecraft:item/handheld" if handheld else "minecraft:item/generated", "textures": {"layer0": f"kiyamet:item/{k}"}}, f'models/item/{k}.json')
    jd({"model": {"type": "minecraft:model", "model": f"kiyamet:item/{k}"}}, f'items/{k}.json')
    L['item.kiyamet.' + k] = title


def block_files(k, title, L, top=None, bottom=None):
    if top:
        jd({"parent": "minecraft:block/cube_bottom_top", "textures": {"top": f"kiyamet:block/{top}", "bottom": f"kiyamet:block/{bottom or top}", "side": f"kiyamet:block/{k}"}}, f'models/block/{k}.json')
    else:
        jd({"parent": "minecraft:block/cube_all", "textures": {"all": f"kiyamet:block/{k}"}}, f'models/block/{k}.json')
    jd({"variants": {"": {"model": f"kiyamet:block/{k}"}}}, f'blockstates/{k}.json')
    jd({"model": {"type": "minecraft:model", "model": f"kiyamet:block/{k}"}}, f'items/{k}.json')
    L['block.kiyamet.' + k] = title


if __name__ == '__main__':
    L = json.load(open(f'{A}/lang/en_us.json'))
    rock = (134, 134, 132)
    B = {
        'moon_regolith': ('Moon Regolith', regolith()),
        'moon_rock': ('Moon Rock', stone_like('moon_rock', rock, 12, cracks=3, specks=3)),
        'moon_basalt': ('Moon Basalt', stone_like('moon_basalt', (74, 74, 78), 13, spread=10, pores=12)),
        'moon_rock_bricks': ('Moon Rock Bricks', bricks((142, 142, 140))),
        'polished_moon_rock': ('Polished Moon Rock', polished((146, 146, 144))),
        'moon_iron_ore': ('Moon Iron Ore', ore(stone_like('moon_rock', rock, 12, cracks=2), (222, 172, 118), 14, 5)),
        'helium_ore': ('Helium-3 Ore', ore(stone_like('moon_rock', rock, 15, cracks=1), (90, 230, 255), 16, 4, glow=True)),
        'moon_crystal_ore': ('Moon Crystal Ore', ore(stone_like('moon_basalt', (66, 64, 74), 17, pores=5), (210, 130, 255), 18, 3, glow=True, crystal=True)),
        'meteorite': ('Meteorite', meteorite()),
        'moon_iron_block': ('Block of Moon Iron', metal_block((178, 188, 204))),
        'hull_breach': ('Hull Breach', hull_breach()),
        'capsule_wall': ('Capsule Wall', capsule_wall()),
        'capsule_window': ('Capsule Window', capsule_window()),
        'capsule_light': ('Capsule Light', capsule_light()),
        'capsule_panel': ('Control Panel', capsule_panel()),
    }
    for k, (t, im) in B.items(): im.save(f'{T}/block/{k}.png'); block_files(k, t, L)
    # machines with distinct faces
    metal_block((96, 100, 108), rivets=True, seams=True).save(f'{T}/block/launch_pad_side.png')
    launch_pad_top().save(f'{T}/block/launch_pad_top.png')
    jd({"parent": "minecraft:block/cube_bottom_top", "textures": {"top": "kiyamet:block/launch_pad_top", "bottom": "kiyamet:block/launch_pad_side", "side": "kiyamet:block/launch_pad_side"}}, 'models/block/launch_pad.json')
    jd({"variants": {"": {"model": "kiyamet:block/launch_pad"}}}, 'blockstates/launch_pad.json'); jd({"model": {"type": "minecraft:model", "model": "kiyamet:block/launch_pad"}}, 'items/launch_pad.json')
    L['block.kiyamet.launch_pad'] = 'Launch Pad'
    assembly_top().save(f'{T}/block/rocket_assembly_table_top.png'); assembly_side().save(f'{T}/block/rocket_assembly_table.png')
    block_files('rocket_assembly_table', 'Rocket Assembly Table', L, top='rocket_assembly_table_top', bottom='launch_pad_side')
    oxygen_side().save(f'{T}/block/oxygen_generator.png'); oxygen_top().save(f'{T}/block/oxygen_generator_top.png')
    block_files('oxygen_generator', 'Oxygen Generator', L, top='oxygen_generator_top', bottom='launch_pad_side')

    I = {'rocket_engine_mk1': ('Rocket Engine Mk I', engine(1)), 'rocket_engine_mk2': ('Rocket Engine Mk II', engine(2)), 'rocket_engine_mk3': ('Rocket Engine Mk III', engine(3)),
         'fuel_tank_segment': ('Fuel Tank Segment', cylinder_item((236, 236, 240), (232, 118, 32))), 'hull_segment': ('Hull Segment', hull_item()),
         'rocket_capsule': ('Rocket Capsule', capsule_item()), 'nose_cone': ('Nose Cone', nose_item()), 'landing_legs': ('Landing Legs', legs_item()),
         'rocket_fuel': ('Rocket Fuel', fuel_item()), 'helium_fuel_cell': ('Helium Fuel Cell', helium_cell()), 'raw_moon_iron': ('Raw Moon Iron', raw_iron()),
         'moon_iron_ingot': ('Moon Iron Ingot', ingot((176, 190, 210))), 'helium_crystal': ('Helium-3 Crystal', crystal((90, 220, 255), 5)), 'moon_crystal': ('Moon Crystal', crystal((200, 120, 255), 6)),
         'rocket_kit': ('Rocket Kit', kit_item()), 'space_helmet': ('Space Helmet', suit_item('helmet')), 'space_suit': ('Space Suit', suit_item('suit')),
         'space_leggings': ('Space Suit Leggings', suit_item('leggings')), 'space_boots': ('Space Boots', suit_item('boots')),
         'oxygen_tank': ('Oxygen Tank', tank_item('small')), 'large_oxygen_tank': ('Large Oxygen Tank', tank_item('large')), 'pressurized_oxygen_tank': ('Pressurized Oxygen Tank', tank_item('pressurized'))}
    for k, (t, im) in I.items(): im.save(f'{T}/item/{k}.png'); item_files(k, t, L)
    planet('earth', 64, 7, True).save(f'{T}/item/earth_sprite.png'); item_files('earth_sprite', 'The Earth', L)
    planet('moon', 64, 9, False).save(f'{T}/item/moon_sprite.png'); item_files('moon_sprite', 'The Moon', L)
    suit_layers()
    jd({"layers": {"humanoid": [{"texture": "kiyamet:space_suit"}], "humanoid_leggings": [{"texture": "kiyamet:space_suit"}]}}, 'equipment/space_suit.json')
    L.update({'entity.kiyamet.rocket': 'Rocket', 'entity.kiyamet.lunar_lander': 'Lunar Lander',
              'tooltip.kiyamet.rocket_kit': 'Place it on the middle block of a 3 x 3 Launch Pad|Fill it with Rocket Fuel, bring your Rocket Engineer, climb in',
              'tooltip.kiyamet.rocket_fuel': 'A Mk II rocket needs 8, a Mk III needs 6',
              'tooltip.kiyamet.helium_fuel_cell': 'Fuel for the Lunar Lander: 4 take you home',
              'tooltip.kiyamet.space_suit': 'Right-click oxygen tanks to plug them into its back (up to 3)|Wear all four pieces on the Moon',
              'tooltip.kiyamet.oxygen_tank': '5 minutes of air - right-click while wearing the space suit',
              'tooltip.kiyamet.large_oxygen_tank': '20 minutes of air - right-click while wearing the space suit',
              'tooltip.kiyamet.pressurized_oxygen_tank': 'One hour of air - right-click while wearing the space suit',
              'tooltip.kiyamet.oxygen_generator': 'Breathable air for 12 blocks around|Refills space suits within 6 blocks',
              'tooltip.kiyamet.launch_pad': 'Lay 9 of them 3 x 3 under your rocket',
              'tooltip.kiyamet.rocket_assembly_table': 'Build engines, rocket parts, fuel and space suits',
              'tooltip.kiyamet.helium_crystal': 'Glows in the Moon rock. Makes Helium Fuel Cells',
              'tooltip.kiyamet.rocket_engine_mk1': 'Test flights only', 'tooltip.kiyamet.rocket_engine_mk2': 'Reaches the Moon', 'tooltip.kiyamet.rocket_engine_mk3': 'Reaches the Moon on less fuel, safer',
              'biome.kiyamet.moon_highlands': 'Lunar Highlands', 'biome.kiyamet.moon_maria': 'Lunar Mare', 'biome.kiyamet.orbit': 'Orbit'})
    json.dump(L, open(f'{A}/lang/en_us.json', 'w'), indent=1, ensure_ascii=False)
    print('space art ok')
