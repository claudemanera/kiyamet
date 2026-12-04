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


def elephant():
    b, (hw, hh, hd, hy, hz, sd, y0, z0) = quad('elephant', L=44, W=24, H=24, legH=24, legT=7.5, head=(13, 13, 11), snout=(7, 6, 3), neck=(10, 2), neck_len=2,
                                               tail=(12, 1.4, 70), ears=(0.1, 0.1, 0.1), paws='hoof', hump=2, tw=256, th=256, body_mat='skin')
    for s, n in ((-1, 'earl'), (1, 'earr')):                                                        # the great flapping ears
        b.bone(n, 'head', pivot=(s * hw / 2, hy + 2, hz - hd + 4))
        b.cube(n, (s * hw / 2 - (0.8 if s > 0 else 0) + s * 0.6, hy - 9, hz - hd + 2), (0.8, 16, 12), 'ear', rot=(0, s * -55, 0), pivot=(s * hw / 2, hy, hz - hd + 3))
    t = trunk(b, hy, hz, hd, hh, 5, 5.6, 'skin')
    tusks(b, hy, hz, hd, hh, 12)
    b.save(M((122, 116, 112), (140, 134, 128), 'skin', skin=((122, 116, 112), 'skin'), ear=((150, 128, 126), 'skin'), hoof=((90, 86, 80), 'hoof')), big_anims(t), scale_bounds=8)


def mammoth():
    b, (hw, hh, hd, hy, hz, sd, y0, z0) = quad('mammoth', L=48, W=28, H=27, legH=26, legT=8.5, head=(14, 15, 12), snout=(7, 6, 3), neck=(11, 4), neck_len=2,
                                               tail=(9, 1.6, 70), ears=(0.1, 0.1, 0.1), paws='hoof', hump=8, tw=256, th=512, body_mat='shag')
    for s, n in ((-1, 'earl'), (1, 'earr')):
        b.bone(n, 'head', pivot=(s * hw / 2, hy + 3, hz - hd + 4))
        b.cube(n, (s * hw / 2 - (0.8 if s > 0 else 0), hy - 2, hz - hd + 4), (0.8, 7, 6), 'shag', rot=(0, s * 20, 0), pivot=(s * hw / 2, hy, hz - hd + 4))
    # long hair skirts hanging from the flanks and the dome of the head
    for s in (-1, 1): b.cube('body', (s * (28 / 2) - (1.4 if s > 0 else 0) + s * 0.4, y0 - 7, z0 + 3), (1.4, 10, 42), 'shag')
    b.cube('body', (-12, y0 - 6, z0 - 0.5), (24, 8, 1.4), 'shag')
    b.cube('head', (-hw / 2 - 0.6, hy + hh / 2 - 1, hz - hd - 0.4), (hw + 1.2, 5, hd + 0.8), 'shag')
    t = trunk(b, hy, hz, hd, hh, 6, 5, 'shag')
    tusks(b, hy, hz, hd, hh, 26)                                                                    # great curving tusks
    top = y0 + 27 + 8
    # saddle: a rider seat in front, a wide bench behind (shown only when saddled)
    b.bone('saddle', 'body', pivot=(0, top, 0))
    b.cube('saddle', (-15, top - 2.5, z0 + 4), (30, 2.4, 36), 'cloth')
    for s in (-1, 1): b.cube('saddle', (s * 15 - (1 if s > 0 else 0), top - 12, z0 + 6), (1, 10, 30), 'cloth')
    b.cube('saddle', (-5, top - 0.2, z0 + 6), (10, 1.6, 8), 'leather'); b.cube('saddle', (-5, top + 1.2, z0 + 13), (10, 3, 1.4), 'leather')
    b.cube('saddle', (-12, top - 0.2, z0 + 18), (24, 1.6, 14), 'leather'); b.cube('saddle', (-12, top + 1.2, z0 + 32), (24, 4, 1.4), 'leather')
    for x in (-12.5, 11.5): b.cube('saddle', (x, top - 0.2, z0 + 18), (1, 4, 15), 'leather')
    b.cube('saddle', (-16, top - 3, z0 + 5), (32, 0.6, 1), 'gold'); b.cube('saddle', (-16, top - 3, z0 + 39), (32, 0.6, 1), 'gold')
    # packs: bags and a rolled tent hanging on both sides (shown only with a chest)
    b.bone('packs', 'body', pivot=(0, top - 6, 0))
    for s in (-1, 1):
        x = s * 16 - (6 if s < 0 else 0)
        b.cube('packs', (x, top - 16, z0 + 10), (6, 10, 9), 'leather'); b.cube('packs', (x, top - 15, z0 + 22), (6, 9, 9), 'cloth2')
        b.cube('packs', (x + (0 if s > 0 else 0), top - 7, z0 + 10), (6, 1, 22), 'leather')
    b.cube('packs', (-14, top + 0.2, z0 + 36), (28, 4, 4), 'cloth2')
    b.save(M((96, 62, 38), (120, 84, 56), 'mane', shag=((96, 62, 38), 'shag'), skin=((70, 60, 56), 'skin'), hoof=((60, 50, 44), 'hoof'), horn=((236, 224, 196), 'horn'),
             cloth=((150, 30, 36), 'cloth'), cloth2=((60, 90, 140), 'cloth'), leather=((110, 70, 40), 'skin'), gold=((220, 180, 60), 'metal')), big_anims(t, slow=1.8), scale_bounds=10)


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
