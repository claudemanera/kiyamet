"""TWD 2.5: the rocket (about 40 blocks tall at scale 4) and the lunar lander (scale 2), GeckoLib models."""
import json, math, os, sys
sys.path.insert(0, os.path.dirname(__file__))
from make_vehicles2 import V, mats, A

WHITE = (234, 236, 238)


def ring(v, y0, h, r, mat, bone='body', deco=None):
    """an octagonal section: a square and the same square turned 45 degrees"""
    s = r * 0.93
    v.c((-s, y0, -s), (2 * s, h, 2 * s), mat, bone, deco=deco)
    v.c((-s, y0, -s), (2 * s, h, 2 * s), mat, bone, rot=(0, 45, 0), pivot=(0, y0, 0))


def ring_at(v, x, z, y0, h, r, mat, bone='body'):
    s = r * 0.93
    v.c((x - s, y0, z - s), (2 * s, h, 2 * s), mat, bone)
    v.c((x - s, y0, z - s), (2 * s, h, 2 * s), mat, bone, rot=(0, 45, 0), pivot=(x, y0, z))


def bell(v, x, z, y0, r, mat='steel', bone='body'):
    for i, k in enumerate((1.0, 0.82, 0.64, 0.5)):
        ring_at(v, x, z, y0 + i * 1.6, 1.7, r * k, mat if i < 3 else 'black', bone)


def rocket():
    v = V('rocket', 256, 256)
    M = mats(WHITE)
    M.update({'orange': ((232, 118, 32), 'paint'), 'redp': ((196, 32, 30), 'paint'), 'gold': ((214, 172, 70), 'chrome'), 'flame': ((255, 190, 70), 'light')})
    # engines: a cluster of five bells under a black thrust skirt
    for (x, z) in ((0, 0), (3.8, 0), (-3.8, 0), (0, 3.8), (0, -3.8)): bell(v, x, z, 0.5, 2.5)
    v.bone('flame', 'body', pivot=(0, 0, 0))
    ring(v, -10, 10, 3.2, 'flame', 'flame')                                     # the exhaust plume (shown while flying)
    ring(v, 7, 5, 7.4, 'black')
    # first stage: white with black roll bands and the name
    ring(v, 12, 16, 7, 'paint'); ring(v, 28, 3, 7.05, 'black'); ring(v, 31, 28, 7, 'paint', deco='seams'); ring(v, 59, 2, 7.05, 'black'); ring(v, 61, 11, 7, 'paint')
    v.c((-5.6, 42, -7.15), (11.2, 6, 0.25), 'white', deco='text:TWD:b01818')
    v.c((-5.6, 42, 6.9), (11.2, 6, 0.25), 'white', deco='text:TWD:b01818')
    v.c((-0.5, 14, -7.15), (1, 14, 0.3), 'black'); v.c((-0.5, 14, 6.85), (1, 14, 0.3), 'black')     # cable trays
    # fins
    for a in range(4):
        rot = (0, a * 90 + 45, 0)
        for i, (out, h) in enumerate(((5.5, 16), (3.8, 11), (2.2, 6))):
            v.c((-0.4, 12 + i * 2, 7 + 0), (0.8, h - i * 2, out + 0.2 * i), 'redp', rot=rot, pivot=(0, 12, 0))
    # two strap-on boosters with nose cones
    for s in (-1, 1):
        x = s * 10.6
        bell(v, x, 0, 1.2, 2.0)
        ring_at(v, x, 0, 7, 46, 3, 'paint'); ring_at(v, x, 0, 20, 2, 3.05, 'black'); ring_at(v, x, 0, 40, 2, 3.05, 'orange')
        ring_at(v, x, 0, 53, 3, 2.4, 'paint'); ring_at(v, x, 0, 56, 3, 1.6, 'paint'); ring_at(v, x, 0, 59, 2, 0.8, 'redp')
        for y in (14, 44): v.c((min(x, s * 6.6), y, -0.6), (abs(x) - 6.6, 1.2, 1.2), 'steel')
    # interstage, second stage, service module
    ring(v, 72, 4, 7.2, 'black'); ring(v, 76, 12, 6.2, 'paint'); ring(v, 88, 3, 6.25, 'orange'); ring(v, 91, 15, 6.2, 'paint', deco='seams')
    ring(v, 106, 3, 6.6, 'steel'); ring(v, 109, 3, 6.0, 'gold')
    # the capsule: a stepped cone with windows and a hatch
    for i, r in enumerate((6.0, 5.2, 4.3, 3.4)): ring(v, 112 + i * 4, 4, r, 'paint')
    v.c((-2.6, 117, -5.6), (2.2, 2.2, 0.4), 'glass'); v.c((0.4, 117, -5.6), (2.2, 2.2, 0.4), 'glass')
    v.c((-4.6, 116, -2), (0.4, 3, 4), 'black')                                  # hatch
    ring(v, 128, 2, 2, 'black')
    # the launch escape tower
    for (x, z) in ((1.3, 1.3), (-1.3, 1.3), (1.3, -1.3), (-1.3, -1.3)): v.c((x - 0.3, 130, z - 0.3), (0.6, 9, 0.6), 'redp')
    for y in (132, 135, 138): ring(v, y, 0.5, 1.9, 'redp')
    ring(v, 139, 8, 1.5, 'redp'); ring(v, 147, 2, 1.0, 'paint'); ring(v, 149, 3, 0.5, 'steel')
    v.save(M, [], spin=0)
    anim = {"format_version": "1.8.0", "animations": {
        "idle": {"loop": True, "animation_length": 2.0, "bones": {"flame": {"scale": {"0.00": [0.001, 0.001, 0.001]}}}},
        "launch": {"loop": True, "animation_length": 0.2, "bones": {
            "body": {"position": {"0.00": [0, 0, 0], "0.05": [0.15, 0, -0.1], "0.10": [-0.1, 0, 0.12], "0.15": [0.08, 0, 0.05], "0.20": [0, 0, 0]}},
            "flame": {"scale": {"0.00": [1, 1, 1], "0.10": [1.15, 1.35, 1.15], "0.20": [1, 1, 1]}}}}}}
    json.dump(anim, open(f'{A}/geckolib/animations/entity/rocket.animation.json', 'w'), indent=1)


def lander():
    v = V('lunar_lander', 256, 256)
    M = mats(WHITE)
    M.update({'gold': ((214, 168, 60), 'chrome'), 'flame': ((255, 190, 70), 'light'), 'redp': ((196, 32, 30), 'paint')})
    bell(v, 0, 0, 6, 4)
    v.bone('flame', 'body', pivot=(0, 0, 0))
    ring(v, -4, 10, 3, 'flame', 'flame')
    # descent stage: a gold-foil octagon box
    ring(v, 13, 14, 10, 'gold', deco='seams')
    v.c((-10.5, 13, -10.5), (21, 1, 21), 'black')
    # four landing legs with pads
    for a in range(4):
        ang = math.radians(a * 90 + 45)
        cx, cz = math.cos(ang), math.sin(ang)
        fx, fz = cx * 19, cz * 19
        v.c((fx - 2.5, 0, fz - 2.5), (5, 1.2, 5), 'steel')                       # foot pad
        steps = 7
        for i in range(steps):
            t = i / steps
            x, z, y = cx * (9 + 10 * (1 - t)), cz * (9 + 10 * (1 - t)), 1 + 20 * t
            v.c((x - 0.7, y, z - 0.7), (1.4, 3.2, 1.4), 'steel')
    for i in range(8): v.c((math.cos(math.radians(45)) * 19 - 0.4 - i * 0.0, 1.2 + i * 2.5, math.sin(math.radians(45)) * 19 - 2.6), (0.8, 0.5, 1.8), 'black')  # ladder rungs
    # ascent stage: the white cabin with windows
    ring(v, 27, 8, 8, 'paint'); ring(v, 35, 6, 6.6, 'paint'); ring(v, 41, 4, 5, 'paint'); ring(v, 45, 2, 3, 'steel')
    v.c((-3.4, 30, -7.7), (2.8, 3, 0.4), 'glass'); v.c((0.6, 30, -7.7), (2.8, 3, 0.4), 'glass')
    v.c((-2.4, 27, -7.8), (4.8, 1, 0.4), 'black')
    # antenna dish and the flag
    v.c((5, 41, -0.5), (0.8, 8, 0.8), 'steel'); v.c((3, 48, -2.5), (5, 0.6, 5), 'white')
    v.c((-9.5, 27, 6), (0.5, 14, 0.5), 'steel'); v.c((-9.5, 36, 6.5), (0.3, 5, 11), 'redp', deco='text:TWD:f0f0f0')
    v.save(M, [], spin=0)
    anim = {"format_version": "1.8.0", "animations": {
        "idle": {"loop": True, "animation_length": 2.0, "bones": {"flame": {"scale": {"0.00": [0.001, 0.001, 0.001]}}}},
        "launch": {"loop": True, "animation_length": 0.2, "bones": {"flame": {"scale": {"0.00": [1, 1, 1], "0.10": [1.2, 1.4, 1.2], "0.20": [1, 1, 1]}}}}}}
    json.dump(anim, open(f'{A}/geckolib/animations/entity/lunar_lander.animation.json', 'w'), indent=1)


if __name__ == '__main__':
    rocket(); lander(); print('space models ok')
