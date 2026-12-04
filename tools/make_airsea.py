"""TWD 2.4: the rescue helicopter, the speedboat and the yacht (plus their kits and keys)."""
import json, math, os, sys
sys.path.insert(0, os.path.dirname(__file__))
from make_vehicles2 import V, mats, interior, A
from make_supercars import smooth


def helicopter():
    v = V('helicopter', 256, 256)
    M = mats((230, 120, 20), (240, 240, 240), interior=(40, 40, 44), seat=(60, 60, 66))
    M['red'] = ((200, 30, 30), 'paint'); M['rotor'] = ((40, 40, 44), 'matte')
    # skids
    for s in (-1, 1):
        v.c((s * 9 - 0.8, 0, -18), (1.6, 1.4, 34), 'black'); v.c((s * 9 - 0.8, 0.6, -20), (1.6, 1.2, 2.5), 'black', rot=(-30, 0, 0), pivot=(s * 9, 1, -18))
        for z in (-10, 8): v.c((s * 7.5 - 0.5, 1.2, z), (1.0, 4.5, 1.0), 'black', rot=(0, 0, s * 20), pivot=(s * 7.5, 1.2, z))
    # cabin: rounded nose, big glass bubble, body, engine hump
    for i, (z, w, y0, y1) in enumerate([(-24, 6, 7, 13), (-22, 9, 5.5, 15), (-19, 11, 5, 17), (-15, 12, 5, 18.5), (-10, 12.5, 5, 19), (-4, 12.5, 5, 19), (2, 12, 5, 18.6), (8, 11, 5.5, 17.5), (13, 9, 6.5, 16)]):
        z2 = [-22, -19, -15, -10, -4, 2, 8, 13, 16][i]
        glass = z < -8
        v.c((-w, y0, z), (2 * w, 4, z2 - z), 'paint')
        if glass:
            v.c((-w + 0.2, y0 + 4, z), (2 * w - 0.4, y1 - y0 - 4, z2 - z), 'glass')
        else:
            v.c((-w, y0 + 4, z), (2 * w, y1 - y0 - 4, z2 - z), 'paint')
            if -6 < z < 8:
                for s in (-1, 1): v.c((s * w - (0.2 if s > 0 else 0), y0 + 6, z + 0.6), (0.25, 6, z2 - z - 1.2), 'glass')            # side windows
    v.c((-12.6, 9, -4), (25.2, 1.4, 12), 'white')                                                    # stripe
    for s in (-1, 1): v.c((s * 12.6 - (0.2 if s > 0 else 0), 11, -2), (0.2, 3, 3), 'red', deco='sidecross')
    v.c((-6, 19, -6), (12, 4, 18), 'paint'); v.c((-4, 20, 10), (8, 3, 4), 'grille')                 # engine housing, exhaust
    interior(v, 20, 8, -20, 6, rear=True)
    # tail boom, fins, tail rotor
    v.c((-2.5, 13, 16), (5, 4, 30), 'paint'); v.c((-1.5, 13.6, 45), (3, 3, 6), 'paint')
    v.c((-0.5, 15, 46), (1, 9, 5), 'paint', rot=(-18, 0, 0), pivot=(0, 15, 49)); v.c((-6, 14, 40), (12, 0.8, 4), 'paint')
    v.c((-1.2, 13, 30), (2.4, 1.2, 4), 'red'); v.c((-2.6, 14, 25), (0.1, 2, 10), 'white', deco='sidetext:RESCUE:202020')
    v.bone('w1', pivot=(2.2, 19, 48))
    v.c((2, 13, 47.5), (0.4, 12, 1.2), 'rotor', 'w1'); v.c((2, 18.4, 42.5), (0.4, 1.2, 11), 'rotor', 'w1'); v.c((1.8, 18.4, 47.4), (0.8, 1.2, 1.2), 'chrome', 'w1')
    # main rotor: mast, hub, four long blades
    v.c((-0.8, 23, -0.8), (1.6, 3, 1.6), 'chrome')
    v.bone('w0', pivot=(0, 26, 0))
    v.c((-1.6, 25.6, -1.6), (3.2, 1.2, 3.2), 'chrome', 'w0')
    for a in (0, 90):
        v.c((-30, 26, -1.0), (60, 0.4, 2.0), 'rotor', 'w0', rot=(0, a, 0), pivot=(0, 26, 0))
    # lights
    v.c((-1, 4.4, -18), (2, 0.6, 2), 'head'); v.c((-0.4, 13, 50.5), (0.8, 0.8, 0.8), 'red')
    v.save(M, ['w0', 'w1'])
    # its own animation: the main rotor spins round the mast, the tail rotor sideways
    anim = json.load(open(f'{A}/geckolib/animations/entity/helicopter.animation.json'))
    anim['animations']['move.drive'] = {"loop": True, "animation_length": 0.25, "bones": {
        "w0": {"rotation": {"0.00": [0, 0, 0], "0.125": [0, -180, 0], "0.25": [0, -360, 0]}},
        "w1": {"rotation": {"0.00": [0, 0, 0], "0.125": [-180, 0, 0], "0.25": [-360, 0, 0]}},
        "body": {"position": {"0.00": [0, 0, 0], "0.125": [0, 0.08, 0], "0.25": [0, 0, 0]}}}}
    json.dump(anim, open(f'{A}/geckolib/animations/entity/helicopter.animation.json', 'w'), indent=1)


def hull(v, L, wid, depth, deck, bow_rise, mat='paint', deck_mat='deck'):
    """a V hull sliced front to back: narrow sharp bow, wide flat stern"""
    z = -L / 2; dz = 1.5
    while z < L / 2 - 0.01:
        zc = z + dz / 2
        t = (zc + L / 2) / L                                                                        # 0 at bow, 1 at stern
        w = wid * min(1.0, 0.15 + t * 2.2)
        bottom = depth * (1 - min(1, t * 1.6)) * 0.0 + max(0, (0.35 - t) * bow_rise)
        top = deck + max(0, (0.25 - t) * bow_rise * 0.8)
        for k in range(3):                                                                          # V shape: three layers, narrower at the bottom
            y0 = bottom + k * (top - bottom) / 3; ww = w * (0.55 + 0.15 * k)
            v.c((-ww, y0, z), (2 * ww, (top - bottom) / 3 + 0.05, dz), mat if k < 2 else 'white')
        v.c((-w * 0.86, top, z), (2 * w * 0.86, 0.4, dz), deck_mat)
        for s in (-1, 1): v.c((s * w * 0.86 - (0.4 if s > 0 else 0), top, z), (0.4, 1.2, dz), 'white')       # gunwale
        z += dz


def speedboat():
    v = V('speedboat', 256, 256)
    M = mats((20, 60, 160), (240, 240, 240), interior=(220, 216, 200), seat=(236, 232, 220))
    M['deck'] = ((150, 100, 60), 'fabric')
    hull(v, 52, 12, 0, 7, 8)
    v.c((-11, 8.2, -4), (22, 0.6, 1), 'chrome')
    v.c((-10, 7.4, -6), (20, 6, 0.4), 'glass', rot=(-35, 0, 0), pivot=(0, 7.4, -6))                   # windscreen
    for x in (-5, 5): v.c((x - 3, 7.4, 0), (6, 1.6, 5), 'seat'); v.c((x - 3, 9, 4.6), (6, 4.5, 1.2), 'seat')
    v.c((-9, 7.4, 10), (18, 1.6, 6), 'seat'); v.c((-9, 9, 15.4), (18, 4, 1.2), 'seat')
    v.c((-6, 7.4, -3), (4, 3, 2), 'interior'); v.c((-5.2, 10.2, -2.4), (2.4, 2.4, 0.4), 'black')        # helm
    v.c((-3, 3, 26), (6, 9, 4), 'black'); v.c((-2, 0, 27), (4, 4, 2), 'black')                        # outboard motor
    v.bone('w0', pivot=(0, 0.6, 29.6))
    for a in (0, 120, 240): v.c((-0.4, 0.6, 29.4), (0.8, 3, 0.4), 'chrome', 'w0', rot=(0, 0, a), pivot=(0, 0.6, 29.6))
    v.c((-12.2, 4, -14), (0.2, 2, 18), 'white', deco='sidetext:TWD:1a3a80'); v.c((12, 4, -14), (0.2, 2, 18), 'white', deco='sidetext:TWD:1a3a80')
    v.c((-1, 7.8, -25), (2, 1.2, 2), 'red')
    v.save(M, ['w0'])
    anim = json.load(open(f'{A}/geckolib/animations/entity/speedboat.animation.json'))
    anim['animations']['move.drive'] = {"loop": True, "animation_length": 0.3, "bones": {
        "w0": {"rotation": {"0.00": [0, 0, 0], "0.15": [0, 0, 180], "0.30": [0, 0, 360]}},
        "body": {"rotation": {"0.00": [-4, 0, 0], "0.15": [-6, 0, 0], "0.30": [-4, 0, 0]}}}}
    json.dump(anim, open(f'{A}/geckolib/animations/entity/speedboat.animation.json', 'w'), indent=1)


def yacht():
    v = V('yacht', 256, 256)
    M = mats((246, 246, 246), (30, 40, 70), interior=(200, 180, 150), seat=(30, 40, 70))
    M['deck'] = ((176, 128, 80), 'fabric'); M['dark'] = ((30, 40, 70), 'paint')
    hull(v, 64, 14, 0, 9, 9, mat='paint')
    for s in (-1, 1): v.c((s * 14 - (0.2 if s > 0 else 0), 3, -12), (0.2, 1.4, 40), 'dark')          # waterline stripe
    # main cabin with dark windows, a sun deck above, the flybridge with its helm
    v.c((-10, 9.4, -14), (20, 7, 30), 'paint'); v.c((-10.2, 11.5, -12), (20.4, 3, 26), 'glass')
    v.c((-10, 16.4, -16), (20, 0.8, 34), 'paint'); v.c((-9, 9.4, -15.4), (18, 7, 0.4), 'glass', rot=(-25, 0, 0), pivot=(0, 9.4, -15))
    v.c((-7, 17.2, -10), (14, 5, 14), 'paint'); v.c((-7.2, 18.8, -9), (14.4, 2.6, 12), 'glass')
    v.c((-6, 22.2, -12), (12, 0.6, 18), 'paint')
    v.c((-1, 22.8, -4), (2, 7, 2), 'chrome'); v.c((-4, 28, -3.5), (8, 1, 1), 'chrome'); v.c((-0.6, 29.6, -3.2), (1.2, 1.2, 1.2), 'red')   # radar mast
    v.c((-4, 17.2, 6), (8, 1.6, 4), 'seat'); v.c((-2, 17.2, 4), (4, 3, 1.4), 'interior')
    for s in (-1, 1):
        for z in range(-26, 30, 4): v.c((s * 12.5 - (0.3 if s > 0 else 0), 9.4, z), (0.3, 2.6, 0.3), 'chrome')   # rails
        v.c((s * 12.5 - (0.3 if s > 0 else 0), 11.8, -26), (0.3, 0.3, 56), 'chrome')
    v.c((-8, 9.4, 20), (16, 1.6, 6), 'seat'); v.c((-8, 11, 25.4), (16, 3.6, 1.2), 'seat')            # aft lounge
    v.c((-6, 9.4, 30), (12, 0.6, 3), 'deck')                                                          # swim platform
    for x in (-5, 3):
        v.c((x, 0.2, 31), (2, 2, 2), 'black')
        v.bone(f'w{0 if x < 0 else 1}', pivot=(x + 1, 1.2, 33.2))
        for a in (0, 120, 240): v.c((x + 0.6, 1.2, 33), (0.8, 2.6, 0.4), 'chrome', f'w{0 if x < 0 else 1}', rot=(0, 0, a), pivot=(x + 1, 1.2, 33.2))
    v.c((-14.2, 6, -20), (0.2, 2, 20), 'white', deco='sidetext:TWD SEA:1e2846'); v.c((14, 6, -20), (0.2, 2, 20), 'white', deco='sidetext:TWD SEA:1e2846')
    v.save(M, ['w0', 'w1'])
    anim = json.load(open(f'{A}/geckolib/animations/entity/yacht.animation.json'))
    anim['animations']['move.drive'] = {"loop": True, "animation_length": 0.4, "bones": {
        "w0": {"rotation": {"0.00": [0, 0, 0], "0.20": [0, 0, 180], "0.40": [0, 0, 360]}}, "w1": {"rotation": {"0.00": [0, 0, 0], "0.20": [0, 0, -180], "0.40": [0, 0, -360]}},
        "body": {"rotation": {"0.00": [-1.5, 0, 1], "0.20": [-2, 0, -1], "0.40": [-1.5, 0, 1]}}}}
    anim['animations']['misc.idle'] = {"loop": True, "animation_length": 4.0, "bones": {"body": {"rotation": {"0.00": [0, 0, 1.5], "2.00": [0, 0, -1.5], "4.00": [0, 0, 1.5]}}}}
    json.dump(anim, open(f'{A}/geckolib/animations/entity/yacht.animation.json', 'w'), indent=1)


def items():
    from render_geo import render
    from PIL import Image, ImageDraw
    L = json.load(open(f'{A}/lang/en_us.json'))
    for n, title, c in (('helicopter', 'Rescue Helicopter', (230, 120, 20)), ('speedboat', 'Speedboat', (20, 60, 160)), ('yacht', 'Yacht', (246, 246, 246))):
        render(f'{A}/geckolib/models/entity/{n}.geo.json', f'{A}/textures/entity/{n}.png', '/tmp/_kit.png', 256, 35, 18)
        im = Image.open('/tmp/_kit.png').convert('RGBA'); im = im.crop(im.getbbox())
        s = max(im.size); sq = Image.new('RGBA', (s, s)); sq.alpha_composite(im, ((s - im.width) // 2, (s - im.height) // 2))
        sq.resize((32, 32), Image.LANCZOS).save(f'{A}/textures/item/{n}_kit.png')
        k = Image.new('RGBA', (16, 16)); d = ImageDraw.Draw(k)
        d.ellipse((1, 1, 6, 6), outline=(200, 204, 210, 255)); d.rounded_rectangle((5, 5, 14, 14), 2, fill=(26, 26, 30, 255)); d.rectangle((6, 8, 13, 10), fill=c + (255,))
        k.save(f'{A}/textures/item/{n}_keys.png')
        for it in ('kit', 'keys'):
            json.dump({"parent": "minecraft:item/generated", "textures": {"layer0": f"kiyamet:item/{n}_{it}"}}, open(f'{A}/models/item/{n}_{it}.json', 'w'))
            json.dump({"model": {"type": "minecraft:model", "model": f"kiyamet:item/{n}_{it}"}}, open(f'{A}/items/{n}_{it}.json', 'w'))
        L[f'entity.kiyamet.{n}'] = title; L[f'item.kiyamet.{n}_kit'] = title + ' Kit'; L[f'item.kiyamet.{n}_keys'] = title + ' Keys'
        L[f'tooltip.kiyamet.{n}_kit'] = 'Place it ' + ('on the water' if n != 'helicopter' else 'on open ground') + ' to get the vehicle|Built at the Vehicle Workshop (second page)'
        L[f'tooltip.kiyamet.{n}_keys'] = 'Keys for your vehicle - keep them safe'
    L['tooltip.kiyamet.helicopter_kit'] += '|Flying: W goes where you look - look up to climb, down to land; let go to hover'
    json.dump(L, open(f'{A}/lang/en_us.json', 'w'), indent=1, ensure_ascii=False)


if __name__ == '__main__':
    helicopter(); speedboat(); yacht(); items()
    print('air and sea done')
