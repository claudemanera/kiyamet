"""TWD 2.4: the elephant, the woolly mammoth (saddle + packs + four seats), the shark, the walker shark and the whale.
Sizes are real-scale-ish: the elephant stands ~3.3 blocks, the mammoth ~4, the shark is ~4 blocks long, the whale ~16."""
import json, os, sys
sys.path.insert(0, os.path.dirname(__file__))
from make_animals import Beast, quad, anims, M, dark, light, mix
A = os.path.join(os.path.dirname(__file__), '..', 'src/main/resources/assets/kiyamet')


def trunk(b, hy, hz, hd, hh, segs, w, mat):
    """an elephant trunk: segments that hang and curl, each its own bone"""
    parent = 'head'; y = hy - hh / 2 + 1; z = hz - hd - 0.5
    for i in range(segs):
        n = f'trunk{i}'
        b.bone(n, parent, pivot=(0, y, z))
        ww = w - i * (w * 0.5 / segs)
        b.cube(n, (-ww / 2, y - 4.2, z - ww / 2), (ww, 4.4, ww), mat)
        parent = n; y -= 4.0
    return [f'trunk{i}' for i in range(segs)]


def tusks(b, hy, hz, hd, hh, long, mat='horn'):
    for s in (-1, 1):
        x = s * 2.6
        b.cube('head', (x - 0.9, hy - hh / 2 - 1, hz - hd - 1), (1.8, 1.8, long * 0.5), mat, rot=(25, s * -8, 0), pivot=(x, hy - hh / 2, hz - hd))
        b.cube('head', (x - 0.8 + s * 1.2, hy - hh / 2 - 7, hz - hd - long * 0.45), (1.6, 1.6, long * 0.5), mat, rot=(-30, s * -18, 0), pivot=(x, hy - hh / 2 - 6, hz - hd - long * 0.3))


def big_anims(trunks, gait=14, run=24, slow=1.6):
    a = anims(gait=gait, run=run, jaw=8, tail_sway=8)
    for name in ('misc.idle', 'move.walk', 'move.run'):
        if name not in a: continue
        cl = a[name]; n = cl["animation_length"]
        if name == 'move.walk':                                                                     # heavy, slow steps
            cl["animation_length"] = n * slow
            for bone in cl["bones"].values():
                for ch in bone.values():
                    if isinstance(ch, dict):
                        for k in list(ch.keys()): ch[f'{float(k) * slow:.2f}'] = ch.pop(k)
            n = cl["animation_length"]
        for i, t in enumerate(trunks):                                                              # the trunk curls and swings
            amp = 6 + i * 4
            cl["bones"][t] = {"rotation": {"0.00": [amp * 0.6, -amp * 0.3, 0], f'{n / 2:.2f}': [-amp * 0.4, amp * 0.3, 0], f'{n:.2f}': [amp * 0.6, -amp * 0.3, 0]}}
        cl["bones"].setdefault("earl", {"rotation": {"0.00": [0, -6, 0], f'{n / 2:.2f}': [0, 14, 0], f'{n:.2f}': [0, -6, 0]}})
        cl["bones"].setdefault("earr", {"rotation": {"0.00": [0, 6, 0], f'{n / 2:.2f}': [0, -14, 0], f'{n:.2f}': [0, 6, 0]}})
    return a


import math


def seg(b, bone, p, q, t, mat, t2=None):
    """a square rod from point p to point q (pixels), as one rotated cube"""
    dx, dy, dz = q[0] - p[0], q[1] - p[1], q[2] - p[2]
    l = math.sqrt(dx * dx + dy * dy + dz * dz)
    ry = math.degrees(math.asin(max(-1, min(1, dx / l))))
    rx = math.degrees(math.atan2(-dy / l, -dz / l))
    b.cube(bone, (p[0] - t / 2, p[1] - t / 2, p[2] - l), (t, t, l + 0.4), mat, rot=(round(rx, 2), round(ry, 2), 0), pivot=p)


def rod(b, bone, pts, t0, t1, mat):
    for i in range(len(pts) - 1):
        seg(b, bone, pts[i], pts[i + 1], t0 + (t1 - t0) * i / max(1, len(pts) - 2), mat)


def trunk_chain(b, parent, pts, t0, t1, mat, tip='nose'):
    """each trunk piece is its own bone (pivot at its top) so the trunk can curl and swing"""
    names = []
    for i in range(len(pts) - 1):
        n = f'trunk{i}'
        b.bone(n, parent, pivot=pts[i])
        seg(b, n, pts[i], pts[i + 1], t0 + (t1 - t0) * i / max(1, len(pts) - 2), mat)
        parent = n; names.append(n)
    e = pts[-1]
    b.cube(names[-1], (e[0] - t1 / 2 + 0.2, e[1] - t1 / 2 + 0.2, e[2] - 0.6), (t1 - 0.4, t1 - 0.4, 0.6), tip)
    return names


def pachy_legs(b, y0, spots, legT, mat, foot, nail, hair=None):
    for n, x, z in spots:
        b.bone(n, 'body', pivot=(x, y0 + 12, z))
        h = legT / 2
        b.cube(n, (x - h - 0.6, y0 - 2, z - h - 0.6), (legT + 1.2, 14, legT + 1.2), mat)          # upper leg, part of the body mass
        b.cube(n, (x - h, 2, z - h), (legT, y0 - 2, legT), mat)                                     # column
        b.cube(n, (x - h - 0.3, y0 * 0.45, z - h - 0.3), (legT + 0.6, 2, legT + 0.6), mat)          # knee
        b.cube(n, (x - h - 0.6, 0, z - h - 0.6), (legT + 1.2, 2.4, legT + 1.2), foot)                # round foot pad
        for i in range(3): b.cube(n, (x - h + 0.6 + i * (legT - 2.4) / 2, 0.2, z - h - 0.9), (1.4, 1.5, 0.5), nail)
        if hair:
            for k, (ox, oz, w, d) in enumerate(((-h - 1, -h - 1, legT + 2, 1), (-h - 1, h, legT + 2, 1), (-h - 1, -h, 1, legT), (h, -h, 1, legT))):
                b.cube(n, (x + ox, y0 * 0.42, z + oz), (w, y0 * 0.5, d), hair)


def elephant():
    import make_animals; make_animals.LAST_LEG = 24
    b = Beast('elephant', 256, 512)
    y0 = 24
    b.bone('root'); b.bone('body', 'root', pivot=(0, y0 + 12, 0))
    S = 'skin'
    b.cube('body', (-12, y0 + 3, -19), (24, 18, 38), S)                    # barrel
    b.cube('body', (-10.5, y0 + 21, -18), (21, 2.5, 34), S)                # rounded back
    b.cube('body', (-8.5, y0 + 23.5, -18.5), (17, 2.6, 13), S)             # high shoulders
    b.cube('body', (-7, y0 + 23.5, 4), (14, 1.2, 11), S)                   # rump peak
    b.cube('body', (-10.5, y0, -16), (21, 3.5, 31), S)                     # belly
    b.cube('body', (-8, y0 - 1.4, -12), (16, 1.6, 22), S)
    b.cube('body', (-10.5, y0 + 3, -21.2), (21, 17, 2.4), S)               # chest
    b.cube('body', (-10.5, y0 + 3, 18.8), (21, 17, 2.4), S)                # rump
    b.cube('body', (-8, y0 + 19.5, 18.6), (16, 3, 2), S)
    for sx in (-1, 1): b.cube('body', (sx * 12.4 - 0.4, y0 + 6, -15), (0.8, 12, 30), S)  # flank bulge
    pachy_legs(b, y0, (('fl', -7, -13.5), ('fr', 7, -13.5), ('bl', -7, 13), ('br', 7, 13)), 8, S, 'foot', 'nail')
    # head, close to the chest, a little below the shoulders
    b.bone('neck', 'body', pivot=(0, y0 + 18, -20))
    b.bone('head', 'neck', pivot=(0, y0 + 18, -20))
    b.cube('head', (-7.5, y0 + 8, -31), (15, 16, 11), S)                   # skull
    b.cube('head', (-6.5, y0 + 10, -22), (13, 14, 3), S)                   # back of the head into the neck
    b.cube('head', (-6, y0 + 24, -30), (12, 2.4, 9), S)                    # forehead dome
    b.cube('head', (-8.3, y0 + 9, -29), (16.6, 8, 7), S)                   # cheeks
    b.cube('head', (-5, y0 + 6, -33), (10, 11, 2.4), S)                    # face / trunk root
    b.cube('head', (-6.5, y0 + 17.6, -31.6), (13, 1.6, 1.4), S)            # brow
    for sx in (-1, 1):
        b.cube('head', (sx * 5.6 - 0.7, y0 + 15.4, -31.25), (1.4, 1.3, 0.3), 'eye')
        b.cube('head', (sx * 3.6 - 1.6, y0 + 5, -33.6), (3.2, 3, 2.2), S)  # tusk sheath
        rod(b, 'head', [(sx * 3.6, y0 + 6, -33), (sx * 4.2, y0 + 1.5, -35.5), (sx * 4.6, y0 - 1, -40), (sx * 4.4, y0 + 1, -44.5)], 2.2, 1.4, 'horn')
    b.bone('jaw', 'head', pivot=(0, y0 + 8, -27))
    b.cube('jaw', (-3.5, y0 + 4.4, -31), (7, 3, 6), S)
    b.cube('jaw', (-2.5, y0 + 7.1, -31.2), (5, 0.5, 0.4), 'mouth')
    t = trunk_chain(b, 'head', [(0, y0 + 11, -33.6), (0, y0 + 5, -34.6), (0, y0 - 1, -35.2), (0, y0 - 7, -35.2), (0, y0 - 12.5, -34.8),
                                (0, y0 - 17, -34.6), (0, y0 - 20, -35.8), (0, y0 - 21.4, -38.6)], 6.4, 2.8, S)
    # the great ears, spread wide beside the head
    for sx, n in ((-1, 'earl'), (1, 'earr')):
        x = sx * 8.4; pv = (x, y0 + 19, -29)
        b.bone(n, 'head', pivot=pv)
        ox = x - (1.2 if sx < 0 else 0)
        r = (0, -sx * 68, 0)
        b.cube(n, (ox, y0 + 5, -29), (1.2, 19, 14), 'skin', rot=r, pivot=pv)
        b.cube(n, (ox, y0 + 1, -27), (1.2, 4, 9), 'skin', rot=r, pivot=pv)
        b.cube(n, (ox, y0 + 24, -27.5), (1.2, 2, 10), 'skin', rot=r, pivot=pv)
        b.cube(n, (ox, y0 + 8, -16), (1.2, 13, 2), 'skin', rot=r, pivot=pv)
        b.cube(n, ((ox + 1.2) if sx < 0 else (x - 0.3), y0 + 7, -27.5), (0.3, 15, 11), 'earin', rot=r, pivot=pv)
    b.bone('tail', 'body', pivot=(0, y0 + 20, 21), rot=(-72, 0, 0))
    b.cube('tail', (-0.8, y0 + 19.2, 21), (1.6, 1.6, 8), S)
    b.bone('tail2', 'tail', pivot=(0, y0 + 20, 28.8), rot=(-8, 0, 0))
    b.cube('tail2', (-0.7, y0 + 19.3, 28.6), (1.4, 1.4, 5), S)
    b.cube('tail2', (-1.2, y0 + 18.8, 33), (2.4, 2.4, 3), 'tuft')
    grey = (118, 112, 108)
    b.save(M(grey, (104, 98, 94), 'wrinkle', skin=(grey, 'wrinkle'), foot=((92, 86, 82), 'skin'), nail=((214, 204, 184), 'horn'), earin=((170, 136, 132), 'skin'),
             horn=((238, 228, 204), 'horn'), tuft=((40, 34, 30), 'mane'), eye=((10, 10, 10), 'eye')), big_anims(t), scale_bounds=8)


SEATS_Y = {}


def mammoth():
    b = Beast('mammoth', 256, 512)
    y0 = 24
    b.bone('root'); b.bone('body', 'root', pivot=(0, y0 + 12, 0))
    H = 'shag'
    b.cube('body', (-14, y0 + 2, -20), (28, 22, 22), H)                     # front body
    b.cube('body', (-13.5, y0 + 2, 2), (27, 19, 18), H)                     # the back slopes down
    b.cube('body', (-12, y0 + 24, -20), (24, 6, 18), H)                     # shoulder hump
    b.cube('body', (-9, y0 + 30, -18), (18, 4, 12), H)
    b.cube('body', (-6, y0 + 34, -16), (12, 2, 7), H)
    b.cube('body', (-12, y0 + 21, -2), (24, 4, 12), H)                      # slope
    b.cube('body', (-11, y0 + 4, 19.6), (22, 15, 2.6), H)                   # rump
    b.cube('body', (-12, y0, -16), (24, 2.5, 32), H)                        # belly
    b.cube('body', (-12, y0 + 3, -22.4), (24, 22, 2.6), H)                  # chest
    r = __import__('random').Random(7)
    for sx in (-1, 1):                                                       # long hair skirts down the flanks
        for z in range(-20, 19, 3):
            ln = 9 + r.random() * 4
            b.cube('body', (sx * 14.1 - (1.6 if sx > 0 else 0) + sx * 0.8, y0 + 4 - ln, z), (1.6, ln, 3.4), 'hair')
    for x in range(-12, 12, 3):                                              # chest beard and the rear fringe
        ln = 10 + r.random() * 5
        b.cube('body', (x, y0 + 6 - ln, -23.6), (3.2, ln, 1.6), 'hair')
        b.cube('body', (x, y0 + 8 - 8, 21.4), (3.2, 8 + r.random() * 3, 1.4), 'hair')
    pachy_legs(b, y0, (('fl', -8, -13.5), ('fr', 8, -13.5), ('bl', -8, 13.5), ('br', 8, 13.5)), 9, H, 'foot', 'nail', hair='hair')
    b.bone('neck', 'body', pivot=(0, y0 + 22, -21))
    b.bone('head', 'neck', pivot=(0, y0 + 22, -21))
    b.cube('head', (-8, y0 + 10, -32), (16, 18, 11), H)                     # skull
    b.cube('head', (-6.5, y0 + 28, -31), (13, 6, 9), H)                     # the high domed crown
    b.cube('head', (-4.5, y0 + 34, -30), (9, 3, 6), H)
    b.cube('head', (-8.8, y0 + 11, -30), (17.6, 8, 7), H)                   # cheeks
    b.cube('head', (-5.5, y0 + 6, -34.4), (11, 12, 2.6), 'face')            # face
    for sx in (-1, 1):
        b.cube('head', (sx * 9.2 - (1.4 if sx > 0 else 0) + sx * 0.4, y0 + 4, -31), (1.4, 12, 8), 'hair')   # cheek fringe
    b.cube('head', (-7, y0 + 27, -21.6), (14, 9, 1.6), 'hair')              # mane down the back of the crown
    b.cube('head', (-6.5, y0 + 20, -32.6), (13, 1.6, 1.4), 'face')          # brow
    for sx in (-1, 1):
        b.cube('head', (sx * 4.8 - 0.6, y0 + 18, -32.3), (1.2, 1.1, 0.3), 'eye')
        b.cube('head', (sx * 4.2 - 1.8, y0 + 5, -34.8), (3.6, 3.4, 2.4), 'face')  # tusk sheath
        rod(b, 'head', [(sx * 4.2, y0 + 7, -34), (sx * 5.5, y0 + 0, -37), (sx * 8, y0 - 6, -42.5), (sx * 11, y0 - 8.5, -49), (sx * 12.6, y0 - 6.5, -56),
                        (sx * 11.6, y0 - 1.5, -61.5), (sx * 8.6, y0 + 3.5, -63.5), (sx * 5.4, y0 + 6.5, -62.5)], 3.4, 1.4, 'horn')
    b.bone('jaw', 'head', pivot=(0, y0 + 10, -28))
    b.cube('jaw', (-4, y0 + 3.4, -32), (8, 4, 7), H)
    b.cube('jaw', (-3, y0 + 7.1, -32.2), (6, 0.5, 0.4), 'mouth')
    t = trunk_chain(b, 'head', [(0, y0 + 11, -34.8), (0, y0 + 5, -35.8), (0, y0 - 1, -36.4), (0, y0 - 7, -36.4), (0, y0 - 12.5, -36),
                                (0, y0 - 17, -35.6), (0, y0 - 20, -36.8), (0, y0 - 21.4, -39.6)], 7, 3, 'face')
    for sx, n in ((-1, 'earl'), (1, 'earr')):                                # small round furry ears (against the cold)
        x = sx * 8.4
        b.bone(n, 'head', pivot=(x, y0 + 24, -25))
        b.cube(n, (x - (1.4 if sx > 0 else 0), y0 + 20, -26), (1.4, 5, 5), H, rot=(0, -sx * 20, 0), pivot=(x, y0 + 24, -26))
    b.bone('tail', 'body', pivot=(0, y0 + 18, 22.4), rot=(-70, 0, 0))
    b.cube('tail', (-0.9, y0 + 17.1, 22.4), (1.8, 1.8, 6), H)
    b.bone('tail2', 'tail', pivot=(0, y0 + 18, 28.2), rot=(-6, 0, 0))
    b.cube('tail2', (-1.4, y0 + 16.6, 28), (2.8, 2.8, 3.4), 'hair')
    # saddle (shown only when saddled): the driver sits up on the hump, three more on a howdah behind it
    b.bone('saddle', 'body', pivot=(0, y0 + 30, 0))
    b.cube('saddle', (-9.6, y0 + 34, -18.6), (19.2, 0.6, 13.2), 'cloth')            # blanket over the hump
    for sx in (-1, 1):
        b.cube('saddle', (sx * 12.3 - (0.6 if sx > 0 else 0), y0 + 18, -19.4), (0.6, 12, 16), 'cloth')
        b.cube('saddle', (sx * 12.3 - (0.6 if sx > 0 else 0), y0 + 18, -19.6), (0.6, 0.6, 16.4), 'gold')
    b.cube('saddle', (-5, y0 + 36, -16), (10, 1.6, 8), 'leather')                     # driver's seat
    b.cube('saddle', (-5, y0 + 37.6, -8.8), (10, 3, 1.2), 'leather')
    b.cube('saddle', (-12.5, y0 + 25, -2.5), (25, 2.2, 19), 'wood')                    # howdah floor
    for x in (-12.5, 11.5):
        b.cube('saddle', (x, y0 + 27.2, -2.5), (1, 3, 19), 'wood')
        b.cube('saddle', (x, y0 + 13, 1), (1, 12, 1.2), 'wood')                        # posts on the flanks
        b.cube('saddle', (x, y0 + 13, 12), (1, 12, 1.2), 'wood')
    b.cube('saddle', (-12.5, y0 + 27.2, 15.5), (25, 3, 1), 'wood')
    b.cube('saddle', (-12, y0 + 27.2, -2.4), (24, 1.6, 9), 'cloth')                   # cushions
    b.cube('saddle', (-5, y0 + 27.2, 8.4), (10, 1.6, 7), 'cloth')
    b.cube('saddle', (-13, y0 + 24.4, -3), (26, 0.6, 20), 'gold')
    SEATS_Y['front'] = (y0 + 37.6) / 16 - 0.05; SEATS_Y['back'] = (y0 + 28.8) / 16 - 0.05
    # packs (shown only with a chest): bags and a rolled tent
    b.bone('packs', 'body', pivot=(0, y0 + 16, 0))
    for sx in (-1, 1):
        x = sx * 14.6 - (6 if sx < 0 else 0) + sx * 0.6
        b.cube('packs', (x, y0 + 8, 1), (6, 10, 8), 'leather'); b.cube('packs', (x, y0 + 9, 10), (6, 9, 8), 'cloth2')
        b.cube('packs', (x, y0 + 18, 1), (6, 1, 17), 'leather')
    b.cube('packs', (-13, y0 + 21.4, 17), (26, 4, 4), 'cloth2')
    brown = (98, 62, 38)
    b.save(M(brown, (120, 84, 56), 'shag', shag=(brown, 'shag'), hair=(dark(brown, 0.82), 'mane'), face=((72, 50, 36), 'shag'), foot=((52, 44, 40), 'skin'),
             nail=((150, 140, 120), 'horn'), horn=((236, 224, 196), 'horn'), cloth=((150, 30, 36), 'cloth'), cloth2=((60, 90, 140), 'cloth'),
             leather=((110, 70, 40), 'skin'), wood=((120, 84, 50), 'skin'), gold=((220, 180, 60), 'metal'), eye=((10, 10, 10), 'eye')), big_anims(t, slow=1.8), scale_bounds=10)
    print('mammoth seats', SEATS_Y)


# ---------------------------------------------------------------------- the sea
def swim_anims(segs, amp=14, T=1.6, bite=True):
    """a body wave runs down the segments to the tail"""
    def wave(a, t):
        bones = {}
        for i, s in enumerate(segs):
            ph = i / max(1, len(segs) - 1) * t / 2
            def k(x): return f'{(x + ph) % t:.2f}'
            rot = {"0.00": None}
            keys = sorted({0.0, (t / 4 + ph) % t, (3 * t / 4 + ph) % t, t})
            rot = {}
            for x in (0, t / 4, t / 2, 3 * t / 4, t):
                import math
                rot[f'{x:.2f}'] = [0, a * (0.4 + i * 0.35) * math.sin(2 * math.pi * (x / t) - i * 0.9), 0]
            bones[s] = {"rotation": rot}
        return bones
    out = {"misc.idle": {"loop": True, "animation_length": T * 2, "bones": wave(amp * 0.4, T * 2)},
           "move.swim": {"loop": True, "animation_length": T, "bones": wave(amp, T)}}
    if bite:
        out["attack.bite"] = {"loop": False, "animation_length": 0.5, "bones": {"jaw": {"rotation": {"0.00": [0, 0, 0], "0.12": [40, 0, 0], "0.30": [0, 0, 0], "0.50": [0, 0, 0]}},
                                                                                     "head": {"rotation": {"0.00": [0, 0, 0], "0.12": [-14, 0, 0], "0.30": [6, 0, 0], "0.50": [0, 0, 0]}}}}
    return out


def shark(name, zombie=False):
    b = Beast(name, 256, 256)
    b.bone('root'); b.bone('head', 'root', pivot=(0, 8, -8)); b.bone('jaw', 'head', pivot=(0, 5.5, -10))
    b.bone('body', 'root', pivot=(0, 8, -8)); b.bone('tail', 'body', pivot=(0, 8, 10)); b.bone('tail2', 'tail', pivot=(0, 8, 20))
    # a torpedo: snout, head, body, tail stock, a crescent tail
    b.cube('head', (-4, 4.5, -22), (8, 6.5, 14), 'skin'); b.cube('head', (-3, 5, -27), (6, 5, 5), 'skin'); b.cube('head', (-2, 5.6, -29.5), (4, 3.6, 2.5), 'skin')
    b.cube('head', (-4.2, 4.3, -21), (8.4, 1.2, 12), 'belly')
    b.cube('jaw', (-3.6, 2.6, -24), (7.2, 2, 11), 'belly'); b.cube('jaw', (-3.2, 4.4, -24.2), (6.4, 0.6, 10), 'mouth')
    for i in range(6): b.cube('jaw', (-3.2 + i * 1.2, 4.6, -24.4), (0.5, 0.9, 0.5), 'teeth'); b.cube('head', (-3.2 + i * 1.2, 4.0, -24.4), (0.5, 0.9, 0.5), 'teeth')
    for s in (-1, 1):
        b.cube('head', (s * 4 - (0.2 if s > 0 else 0), 8, -20), (0.3, 1.2, 1.2), 'eye')
        for g in range(4): b.cube('head', (s * 4.05 - (0.2 if s > 0 else 0), 5.5, -12 - g * 1.4), (0.2, 4, 0.4), 'dark')       # gills
    b.cube('body', (-5, 3.5, -8), (10, 9, 18), 'skin'); b.cube('body', (-5.2, 3.3, -8), (10.4, 1.6, 18), 'belly')
    b.cube('body', (-1, 12, -6), (2, 7, 7), 'skin', rot=(-30, 0, 0), pivot=(0, 12, -2))                 # dorsal fin
    for s in (-1, 1):
        b.cube('body', (s * 5 - (8 if s < 0 else 0), 4, -6), (8, 1, 6), 'skin', rot=(0, s * -25, s * -20), pivot=(s * 5, 4.5, -4))   # pectoral fins
    b.cube('tail', (-3.5, 4.5, 10), (7, 7, 10), 'skin'); b.cube('tail', (-0.6, 11, 14), (1.2, 2.5, 3), 'skin')
    b.cube('tail2', (-2, 6, 20), (4, 4, 6), 'skin')
    b.cube('tail2', (-0.7, 7, 24), (1.4, 12, 4), 'skin', rot=(-40, 0, 0), pivot=(0, 8, 25))            # crescent tail
    b.cube('tail2', (-0.7, 0, 24), (1.4, 8, 3.5), 'skin', rot=(40, 0, 0), pivot=(0, 8, 25))
    mats = M((92, 104, 118), (226, 230, 232), 'skin', skin=((92, 104, 118), 'skin'))
    if zombie:                                                                                      # torn, rotting, ribs out, a glowing dead eye
        b.cube('body', (-5.3, 6, -4), (0.4, 5, 9), 'flesh'); b.cube('body', (4.9, 7, -2), (0.4, 4, 7), 'flesh')
        for i in range(4): b.cube('body', (-5.5, 6.3 + i * 1.2, -3.5), (0.6, 0.5, 8), 'bone')
        b.cube('tail', (3.3, 6, 12), (0.4, 3, 5), 'flesh'); b.cube('head', (-4.3, 9, -16), (0.4, 1.8, 4), 'flesh')
        mats = M((84, 100, 88), (170, 180, 160), 'skin', skin=((84, 100, 88), 'skin'), flesh=((130, 40, 50), 'skin'), bone=((210, 204, 180), 'teeth'), eye=((150, 255, 120), 'glow'))
    b.save(mats, swim_anims(['head', 'body', 'tail', 'tail2'], amp=12, T=1.4), scale_bounds=8)


def whale():
    b = Beast('whale', 512, 512)
    b.bone('root'); b.bone('head', 'root', pivot=(0, 12, -30)); b.bone('jaw', 'head', pivot=(0, 6, -34))
    b.bone('body', 'root', pivot=(0, 12, -30)); b.bone('tail', 'body', pivot=(0, 12, 20)); b.bone('tail2', 'tail', pivot=(0, 12, 42)); b.bone('fluke', 'tail2', pivot=(0, 12, 58))
    # a huge rounded head with throat grooves
    b.cube('head', (-13, 2, -64), (26, 20, 34), 'skin'); b.cube('head', (-10, 4, -70), (20, 15, 6), 'skin'); b.cube('head', (-7, 6, -73), (14, 10, 3), 'skin')
    b.cube('jaw', (-12.5, -1, -66), (25, 4, 36), 'belly')
    for i in range(9): b.cube('jaw', (-11 + i * 2.7, -1.3, -64), (0.8, 0.4, 32), 'groove')
    for s in (-1, 1): b.cube('head', (s * 13 - (0.3 if s > 0 else 0), 9, -48), (0.4, 1.6, 2), 'eye')
    b.cube('head', (-1.5, 21.8, -50), (3, 0.6, 4), 'dark')                                            # blowhole
    # long body
    b.cube('body', (-14, 1, -30), (28, 22, 50), 'skin'); b.cube('body', (-13.5, 0.6, -30), (27, 3, 50), 'belly')
    for i in range(8): b.cube('body', (-12 + i * 3.2, 0.3, -28), (0.8, 0.5, 46), 'groove')
    b.cube('body', (-1.5, 23, 10), (3, 4, 8), 'skin', rot=(-25, 0, 0), pivot=(0, 23, 14))            # small dorsal fin
    for s in (-1, 1): b.cube('body', (s * 14 - (22 if s < 0 else 0), 4, -26), (22, 2, 9), 'skin', rot=(0, s * -20, s * -25), pivot=(s * 14, 5, -22))   # long flippers
    b.cube('tail', (-10, 4, 20), (20, 16, 22), 'skin')
    b.cube('tail2', (-6, 7, 42), (12, 10, 16), 'skin')
    b.cube('fluke', (-24, 10, 58), (48, 2.4, 14), 'skin'); b.cube('fluke', (-3, 9, 56), (6, 4, 4), 'skin')
    # barnacles
    import random
    r = random.Random(4)
    for _ in range(26): b.cube('body', (r.uniform(-12, 10), 22.6, r.uniform(-28, 16)), (r.uniform(1, 2.4), 0.6, r.uniform(1, 2.4)), 'barnacle')
    for _ in range(12): b.cube('head', (r.uniform(-11, 9), 21.6, r.uniform(-62, -34)), (r.uniform(1, 2.2), 0.6, r.uniform(1, 2.2)), 'barnacle')
    a = swim_anims(['head', 'body', 'tail', 'tail2', 'fluke'], amp=6, T=4.0, bite=False)
    for cl in a.values():                                                                         # whales beat their tail up and down
        for bn, ch in cl["bones"].items():
            ch["rotation"] = {k: [v[1] * 0.9, 0, 0] for k, v in ch["rotation"].items()}
    b.save(M((54, 70, 92), (196, 204, 210), 'skin', skin=((54, 70, 92), 'skin'), groove=((150, 160, 170), 'skin'), barnacle=((200, 196, 180), 'horn')), a, scale_bounds=16)


if __name__ == '__main__':
    elephant(); mammoth(); shark('shark'); shark('zombie_shark', True); whale()
    L = json.load(open(A + '/lang/en_us.json'))
    for k, t in {'elephant': 'Elephant', 'mammoth': 'Woolly Mammoth', 'shark': 'Shark', 'zombie_shark': 'Walker Shark', 'whale': 'Whale'}.items():
        L[f'entity.kiyamet.{k}'] = t; L[f'item.kiyamet.{k}_spawn_egg'] = t + ' Spawn Egg'
    json.dump(L, open(A + '/lang/en_us.json', 'w'), indent=1, ensure_ascii=False)
    print('sea done')
