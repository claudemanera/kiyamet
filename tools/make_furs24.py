"""TWD 2.5: five new furs from the new animals - pelt items, fur armor layers (worn over armor), equipment assets, lang."""
import json, math, os, random, sys
sys.path.insert(0, os.path.dirname(__file__))
from make_space_art import Img, mix, sh, dark, vnoise, item_files, jd, A, T

BASES = ["leather", "chainmail", "iron", "gold", "diamond", "netherite", "copper", "turtle_scute", "armadillo_scute"]

# palette: base, dark, light, accent ; pattern
FURS = {
    'elephant': (((128, 122, 118), (92, 86, 82), (158, 152, 146), (236, 226, 200)), 'wrinkle', 'elephant_hide', 'Elephant Hide'),
    'mammoth': (((112, 72, 42), (70, 44, 26), (150, 104, 66), (230, 220, 196)), 'shag', 'mammoth_wool', 'Mammoth Wool'),
    'shark': (((104, 122, 140), (70, 86, 102), (140, 156, 172), (236, 238, 240)), 'shark', 'shark_skin', 'Shark Skin'),
    'walker_shark': (((92, 112, 88), (60, 76, 58), (122, 140, 110), (150, 36, 32)), 'rot', 'walker_shark_hide', 'Walker Shark Hide'),
    'whale': (((44, 56, 80), (28, 36, 54), (70, 84, 112), (196, 202, 210)), 'pleats', 'whale_hide', 'Whale Hide'),
}


def fpx(pal, pat, r, x, y, n):
    base, dk, lt, acc = pal
    v = r.random()
    c = lt if v > 0.84 else dk if v < 0.25 else base
    if pat == 'wrinkle':
        if (y + int(1.4 * math.sin(x * 0.8))) % 3 == 0: c = dk
    elif pat == 'shag':
        c = sh(c, r.randint(-14, 14))
        if (x * 3 + y) % 5 == 0: c = dk
    elif pat == 'shark':
        if n(x, y) > 0.62: c = lt
    elif pat == 'rot':
        if r.random() < 0.06: c = acc                                          # wounds
        elif n(x, y) > 0.65: c = mix(c, (120, 110, 70), 0.5)
    elif pat == 'pleats':
        if x % 3 == 0: c = mix(c, acc, 0.35)                                   # throat grooves
        if r.random() < 0.03: c = (210, 210, 200)                              # barnacles
    return c


def pelt_icon(k, pal, pat):
    im = Img(); r = random.Random(k); n = vnoise(len(k), 2.5)
    shape = ["....xxxxxxx.....", "..xxxxxxxxxxx...", ".xxxxxxxxxxxxx..", "xxxxxxxxxxxxxxx.", ".xxxxxxxxxxxxxxx", "..xxxxxxxxxxxxx.",
             "...xxxxxxxxxxx..", "..xxxxxxxxxxxx..", ".xxxxxxxxxxxxxx.", "xxxxxxxxxxxxxxx.", ".xxx.xxxxxx.xxx.", "..x...xxxx...x.."]
    if k == 'shark' or k == 'walker_shark':
        shape[0] = "......x........."; shape[1] = ".....xxx........"                    # a dorsal fin poking out
    for j, row in enumerate(shape):
        for i, ch in enumerate(row):
            if ch == 'x':
                c = fpx(pal, pat, r, i, j, n)
                if k == 'shark' and j > 8: c = pal[3]                               # white belly
                im.px(i, j + 2, c)
    if k == 'elephant':
        for (x, y) in ((3, 6), (4, 7), (11, 6), (12, 7)): im.px(x, y, pal[3])     # ivory clasps
    if k == 'mammoth':
        for x in range(2, 14, 2): im.px(x, 14, pal[1]); im.px(x + 1, 15, pal[1])  # long hair fringe
    if k == 'walker_shark':
        for (x, y) in ((5, 8), (6, 9), (7, 8), (8, 9), (9, 8)): im.px(x, y, (220, 210, 190))   # stitches
    im.outline(0.35)
    return im


def layers(k, pal, pat):
    r = random.Random(k + 'L'); n = vnoise(len(k) * 3, 3)
    h = Img(64, 32)
    def area(x0, y0, x1, y1, p=1.0):
        for y in range(y0, y1):
            for x in range(x0, x1):
                if r.random() < p: h.px(x, y, fpx(pal, pat, r, x, y, n))
    heavy = k in ('mammoth', 'whale')
    area(8, 0, 16, 8); area(16, 0, 24, 8, 0.7)
    area(0, 8, 32, 11 if not heavy else 12)
    for x in range(0, 32, 2): h.px(x, 12 if heavy else 11, fpx(pal, pat, r, x, 11, n))
    area(20, 16, 28, 20)
    area(16, 20, 40, 24 if heavy else 23)                                     # collar
    for y in range(23, 32):
        for x in (20, 21, 26, 27): h.px(x, y, fpx(pal, pat, r, x, y, n))
        for x in range(32, 40): h.px(x, y, fpx(pal, pat, r, x, y, n))          # back mantle
        for x in (16, 17, 18, 19, 28, 29, 30, 31):
            if r.random() < (0.85 if heavy else 0.55): h.px(x, y, fpx(pal, pat, r, x, y, n))
    area(16, 30, 40, 32)
    area(44, 16, 52, 20); area(40, 20, 56, 24 if not heavy else 26); area(40, 29, 56, 32)
    area(0, 26, 16, 29)
    for x in range(0, 16):
        if r.random() < 0.6: h.px(x, 29, fpx(pal, pat, r, x, 29, n))
    if k == 'shark':                                                           # a fin on the back, white chest
        for (x, y) in ((35, 23), (36, 23), (36, 22), (35, 24), (36, 24), (37, 24), (36, 21)): h.px(x, y, pal[1])
        for y in range(23, 28):
            for x in (22, 23, 24, 25): h.px(x, y, pal[3])
    if k == 'elephant':
        for (x, y) in ((22, 21), (25, 21)): h.px(x, y, pal[3])                  # ivory clasps on the collar
    if k == 'whale':
        for y in range(24, 31):
            for x in range(22, 26):
                if x % 2 == 0: h.px(x, y, mix(pal[0], pal[3], 0.4))
    if k == 'walker_shark':
        for (x, y) in ((24, 25), (25, 26), (26, 25), (27, 26), (34, 27), (35, 28), (36, 27)): h.px(x, y, (220, 210, 190))
    h.save(f'{T}/entity/equipment/humanoid/fur_{k}.png')
    lg = Img(64, 32)
    for y in range(20, 23):
        for x in range(0, 16): lg.px(x, y, fpx(pal, pat, r, x, y, n))
    for y in range(16, 20):
        for x in range(4, 12): lg.px(x, y, fpx(pal, pat, r, x, y, n))
    if heavy:
        for y in range(23, 27):
            for x in range(0, 16):
                if r.random() < 0.5: lg.px(x, y, fpx(pal, pat, r, x, y, n))
    lg.save(f'{T}/entity/equipment/humanoid_leggings/fur_{k}.png')


if __name__ == '__main__':
    L = json.load(open(f'{A}/lang/en_us.json'))
    for k, (pal, pat, item, title) in FURS.items():
        pelt_icon(k, pal, pat).save(f'{T}/item/{item}.png')
        item_files(item, title, L)
        layers(k, pal, pat)
        for base in BASES:
            lay = lambda: [{"texture": f"minecraft:{base}"}, {"texture": f"kiyamet:fur_{k}"}]
            jd({"layers": {"humanoid": lay(), "humanoid_leggings": lay()}}, f'equipment/fur_{k}_{base}.json')
    L.update({'tooltip.kiyamet.elephant_hide': 'Right-click to line your armor|Summer: keeps you cool, you need less water',
              'tooltip.kiyamet.mammoth_wool': 'Right-click to line your armor|Winter: the warmest fur - blizzards can\'t freeze you|Shear a tamed mammoth for more',
              'tooltip.kiyamet.shark_skin': 'Right-click to line your armor|Spring: swim fast, hold your breath longer, run through floods',
              'tooltip.kiyamet.walker_shark_hide': 'Right-click to line your armor|Autumn: walkers lose interest in you',
              'tooltip.kiyamet.whale_hide': 'Right-click to line your armor|Autumn: warm, steady in storms, slow to thirst, breath for the deep'})
    json.dump(L, open(f'{A}/lang/en_us.json', 'w'), indent=1, ensure_ascii=False)
    print('furs ok')
