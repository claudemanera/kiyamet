"""TWD 2.6: what lives on the Moon - the astronaut walker, the Crater Crawler, the Regolith Golem, the Watcher of the Dark
Side (boss) - and the six-wheeled Lunar Rover. GeckoLib models, textures, animations, eggs, kit/keys items, lang."""
import json, math, os, random, sys
sys.path.insert(0, os.path.dirname(__file__))
from PIL import Image, ImageDraw
from make_animals import Beast, dark, light, mix
from make_vehicles2 import V, mats, wheel, A

GEO = f'{A}/geckolib/models/entity'; ANI = f'{A}/geckolib/animations/entity'; TEX = f'{A}/textures/entity'


def humanoid_anims(slow=1.0, arms_up=False):
    s = slow
    return {
        "misc.idle": {"loop": True, "animation_length": 3.0, "bones": {
            "body": {"position": {"0.00": [0, 0, 0], "1.50": [0, -0.3, 0], "3.00": [0, 0, 0]}},
            "arm_r": {"rotation": {"0.00": [-80 if arms_up else -10, 0, 0], "1.50": [-86 if arms_up else -14, 0, 4], "3.00": [-80 if arms_up else -10, 0, 0]}},
            "arm_l": {"rotation": {"0.00": [-80 if arms_up else 0, 0, 0], "1.50": [-74 if arms_up else 4, 0, -4], "3.00": [-80 if arms_up else 0, 0, 0]}},
            "head": {"rotation": {"0.00": [0, 0, 0], "1.00": [6, 12, 4], "2.00": [-2, -10, -4], "3.00": [0, 0, 0]}}}},
        "move.walk": {"loop": True, "animation_length": 1.2 * s, "bones": {
            "leg_r": {"rotation": {"0.00": [28, 0, 0], f"{0.6 * s:.2f}": [-28, 0, 0], f"{1.2 * s:.2f}": [28, 0, 0]}},
            "leg_l": {"rotation": {"0.00": [-28, 0, 0], f"{0.6 * s:.2f}": [28, 0, 0], f"{1.2 * s:.2f}": [-28, 0, 0]}},
            "arm_r": {"rotation": {"0.00": [-85 if arms_up else -25, 0, 0], f"{0.6 * s:.2f}": [-75 if arms_up else 15, 0, 0], f"{1.2 * s:.2f}": [-85 if arms_up else -25, 0, 0]}},
            "arm_l": {"rotation": {"0.00": [-75 if arms_up else 25, 0, 0], f"{0.6 * s:.2f}": [-85 if arms_up else -15, 0, 0], f"{1.2 * s:.2f}": [-75 if arms_up else 25, 0, 0]}},
            "body": {"position": {"0.00": [0, 0, 0], f"{0.3 * s:.2f}": [0, 0.5, 0], f"{0.6 * s:.2f}": [0, 0, 0], f"{0.9 * s:.2f}": [0, 0.5, 0], f"{1.2 * s:.2f}": [0, 0, 0]}}}},
        "attack.swing": {"loop": False, "animation_length": 0.6, "bones": {
            "arm_r": {"rotation": {"0.00": [-60, 0, 0], "0.20": [-150, 10, 0], "0.40": [20, -10, 0], "0.60": [-60, 0, 0]}},
            "arm_l": {"rotation": {"0.00": [-60, 0, 0], "0.25": [-140, -10, 0], "0.45": [20, 10, 0], "0.60": [-60, 0, 0]}},
            "body": {"rotation": {"0.00": [0, 0, 0], "0.20": [-8, 10, 0], "0.40": [10, -12, 0], "0.60": [0, 0, 0]}}}}}


# ---------------------------------------------------------------- the astronaut walker
def astronaut():
    b = Beast('astronaut_zombie', 128, 128)
    b.bone('root')
    b.bone('body', 'root', pivot=(0, 24, 0)); b.bone('head', 'body', pivot=(0, 24, 0))
    b.bone('arm_r', 'body', pivot=(-5, 22, 0)); b.bone('arm_l', 'body', pivot=(5, 22, 0))
    b.bone('leg_r', 'root', pivot=(-2, 12, 0)); b.bone('leg_l', 'root', pivot=(2, 12, 0))
    b.cube('body', (-4.4, 12, -2.4), (8.8, 12, 4.8), 'suit')
    b.cube('body', (-2.6, 17, -2.9), (5.2, 4, 0.6), 'panel')                # chest control box
    b.cube('body', (-4.6, 12, -2.6), (9.2, 1.4, 5.2), 'dark')               # belt
    b.cube('body', (-3.6, 13, 2.4), (7.2, 10, 3.4), 'pack')                 # life-support pack
    b.cube('body', (-3.2, 22.6, 2.6), (2, 2, 2), 'dark'); b.cube('body', (1.2, 22.6, 2.6), (2, 2, 2), 'dark')
    b.cube('body', (1.5, 19.5, -2.7), (2, 1.4, 0.3), 'patch')
    b.cube('head', (-3.5, 24.5, -3.5), (7, 7, 7), 'skin')                   # the rotten face inside
    b.cube('head', (-2.4, 28, -3.6), (1.6, 1, 0.2), 'eye'); b.cube('head', (0.8, 28, -3.6), (1.6, 1, 0.2), 'eye')
    b.cube('head', (-1.6, 25.6, -3.6), (3.2, 0.8, 0.2), 'mouth')
    b.cube('head', (-5, 24, -5), (10, 10, 10), 'helmet')                    # the helmet shell
    b.cube('head', (-4, 25.5, -5.3), (8, 6.2, 0.4), 'visor')                # cracked visor
    b.cube('head', (-5.4, 23.4, -5.4), (10.8, 1.4, 10.8), 'dark')           # neck ring
    b.cube('head', (4.9, 31, -1), (0.8, 2.6, 0.8), 'light')
    for n, x in (('arm_r', -8.4), ('arm_l', 4.4)):
        b.cube(n, (x, 12, -2.2), (4, 12, 4.4), 'suit')
        b.cube(n, (x - 0.2, 12, -2.4), (4.4, 3, 4.8), 'glove')
        b.cube(n, (x - 0.1, 19, -2.3), (4.2, 1, 4.6), 'stripe')
    for n, x in (('leg_r', -4.2), ('leg_l', 0.2)):
        b.cube(n, (x, 0, -2.2), (4, 12, 4.4), 'suit')
        b.cube(n, (x - 0.3, 0, -2.8), (4.6, 3.2, 5.4), 'glove')
        b.cube(n, (x - 0.1, 6, -2.3), (4.2, 1, 4.6), 'stripe')
    M = {'suit': ((214, 214, 206), 'cloth'), 'panel': ((176, 178, 186), 'metal'), 'dark': ((60, 60, 68), 'metal'), 'pack': ((200, 200, 196), 'metal'),
         'patch': ((190, 40, 40), 'skin'), 'skin': ((112, 132, 96), 'skin'), 'eye': ((10, 10, 10), 'eye'), 'mouth': ((70, 24, 24), 'mouth'),
         'helmet': ((230, 230, 226), 'metal'), 'visor': ((196, 150, 50), 'glow'), 'light': ((80, 220, 120), 'glow'), 'glove': ((150, 150, 146), 'cloth'),
         'stripe': ((60, 90, 170), 'skin'), 'belly': ((214, 214, 206), 'cloth')}
    b.save(M, humanoid_anims(1.25, arms_up=True), scale_bounds=3)
    # dirty the suit: moon dust, torn patches, blood
    im = Image.open(f'{TEX}/astronaut_zombie.png').convert('RGBA'); px = im.load(); r = random.Random(3)
    for _ in range(900):
        x, y = r.randrange(im.width), r.randrange(im.height)
        if px[x, y][3] == 0: continue
        c = px[x, y]
        if c[0] > 180 and c[1] > 180: px[x, y] = (150, 146, 136, 255) if r.random() < 0.7 else (110, 30, 26, 255)
    im.save(f'{TEX}/astronaut_zombie.png')
    # the helmet's front is open glass: clear it so the visor and the face behind show
    hel = b.uvs[[i for i, u in enumerate(b.uvs) if u[2] == 'helmet'][0]]
    (u, v), (w, h, d), _, _ = hel
    for yy in range(v + math.ceil(d) + 2, v + math.ceil(d) + math.ceil(h) - 1):
        for xx in range(u + math.ceil(d) + 1, u + math.ceil(d) + math.ceil(w) - 1): px[xx, yy] = (0, 0, 0, 0)
    # the visor is mostly see-through: let the face show
    vis = b.uvs[[i for i, u in enumerate(b.uvs) if u[2] == 'visor'][0]]
    (u, v), (w, h, d), _, _ = vis
    for yy in range(v + math.ceil(d), v + math.ceil(d) + math.ceil(h)):
        for xx in range(u + math.ceil(d), u + math.ceil(d) + math.ceil(w)):
            c = px[xx, yy]
            x0, y0 = u + math.ceil(d), v + math.ceil(d)
            edge = xx in (x0, x0 + math.ceil(w) - 1) or yy in (y0, y0 + math.ceil(h) - 1)
            crack = (xx - u + yy - v) % 5 == 0 and r.random() < 0.6
            px[xx, yy] = (c[0], c[1], c[2], 255) if edge else (230, 230, 240, 255) if crack else (0, 0, 0, 0)
    im.save(f'{TEX}/astronaut_zombie.png')


# ---------------------------------------------------------------- the Crater Crawler: six legs, a hard grey shell, blue eyes
def crawler():
    b = Beast('crater_crawler', 128, 128)
    b.bone('root'); b.bone('body', 'root', pivot=(0, 7, 0))
    b.cube('body', (-6, 5, -6), (12, 6, 14), 'shell')
    b.cube('body', (-5, 11, -5), (10, 2, 12), 'shell')
    b.cube('body', (-4, 13, -3), (8, 1.4, 8), 'ridge')
    for i, z in enumerate((-4, 0, 4)): b.cube('body', (-6.2, 9.6, z - 0.6), (12.4, 1, 1.2), 'ridge')
    b.cube('body', (-5, 4.4, -5), (10, 1, 12), 'belly')
    b.bone('head', 'body', pivot=(0, 8, -6))
    b.cube('head', (-4.5, 5, -12), (9, 6, 6), 'shell')
    for sx in (-1, 1):
        for i, (y, z) in enumerate(((9.2, -12.3), (7.6, -12.3))):
            b.cube('head', (sx * 2.6 - 0.8, y, z), (1.6, 1.2, 0.4), 'eye')
        b.cube('head', (sx * 2.2 - 0.6, 4.4, -15), (1.2, 1.4, 4), 'mandible', rot=(0, -sx * 18, 0), pivot=(sx * 2.2, 5, -12))
    b.bone('jaw', 'head', pivot=(0, 5, -11))
    b.cube('jaw', (-3, 3.6, -12.4), (6, 1.4, 4), 'belly')
    # six legs, three a side, bent like a spider's
    for i, z in enumerate((-4, 1, 6)):
        for sx, side in ((-1, 'l'), (1, 'r')):
            n = f'leg{i}{side}'
            b.bone(n, 'body', pivot=(sx * 6, 8, z))
            b.cube(n, (sx * 6 - (0 if sx > 0 else 7), 7.2, z - 0.8), (7, 1.6, 1.6), 'shell', rot=(0, 0, sx * 25), pivot=(sx * 6, 8, z))
            b.cube(n, (sx * 12 - 0.8, 0, z - 0.8), (1.6, 8, 1.6), 'leg', rot=(0, 0, sx * -12), pivot=(sx * 12, 8, z))
    b.bone('tail', 'body', pivot=(0, 8, 8)); b.bone('tail2', 'tail', pivot=(0, 8, 12))
    b.cube('tail', (-3, 6, 8), (6, 4, 4), 'shell'); b.cube('tail2', (-2, 6.5, 12), (4, 3, 3), 'shell'); b.cube('tail2', (-0.6, 9.5, 13), (1.2, 3, 1.2), 'glow')
    M = {'shell': ((118, 120, 126), 'scale'), 'ridge': ((84, 86, 94), 'metal'), 'belly': ((70, 70, 76), 'skin'), 'eye': ((90, 220, 255), 'glow'),
         'mandible': ((210, 206, 196), 'horn'), 'leg': ((96, 98, 104), 'metal'), 'glow': ((90, 220, 255), 'glow')}
    walk = {}
    for i in range(3):
        for side, ph in (('l', 0), ('r', 1)):
            a = 22 if (i + ph) % 2 == 0 else -22
            walk[f'leg{i}{side}'] = {"rotation": {"0.00": [0, a, 0], "0.25": [0, -a, 0], "0.50": [0, a, 0]}}
    an = {"misc.idle": {"loop": True, "animation_length": 2.0, "bones": {"body": {"position": {"0.00": [0, 0, 0], "1.00": [0, -0.3, 0], "2.00": [0, 0, 0]}},
                                                                         "jaw": {"rotation": {"0.00": [0, 0, 0], "1.00": [12, 0, 0], "2.00": [0, 0, 0]}},
                                                                         "tail": {"rotation": {"0.00": [10, 0, 0], "1.00": [20, 0, 0], "2.00": [10, 0, 0]}}}},
          "move.walk": {"loop": True, "animation_length": 0.5, "bones": dict(walk, body={"position": {"0.00": [0, 0, 0], "0.12": [0, 0.4, 0], "0.25": [0, 0, 0], "0.38": [0, 0.4, 0], "0.50": [0, 0, 0]}})},
          "attack.swing": {"loop": False, "animation_length": 0.5, "bones": {"head": {"rotation": {"0.00": [0, 0, 0], "0.15": [-25, 0, 0], "0.30": [20, 0, 0], "0.50": [0, 0, 0]}},
                                                                              "jaw": {"rotation": {"0.00": [0, 0, 0], "0.15": [35, 0, 0], "0.30": [0, 0, 0]}}}}}
    b.save(M, an, scale_bounds=3)


# ---------------------------------------------------------------- the Regolith Golem: a walking heap of Moon rock, helium glowing in its cracks
def golem():
    b = Beast('regolith_golem', 256, 256)
    b.bone('root')
    b.bone('body', 'root', pivot=(0, 26, 0)); b.bone('head', 'body', pivot=(0, 44, -2))
    b.bone('arm_r', 'body', pivot=(-12, 42, 0)); b.bone('arm_l', 'body', pivot=(12, 42, 0))
    b.bone('leg_r', 'root', pivot=(-5, 22, 0)); b.bone('leg_l', 'root', pivot=(5, 22, 0))
    b.cube('body', (-10, 24, -6), (20, 20, 12), 'rock')
    b.cube('body', (-12, 34, -7), (24, 10, 14), 'rock')                   # broad shoulders
    b.cube('body', (-8, 44, -5), (16, 3, 9), 'rock')
    for (x, y, z, w, h) in ((-6, 30, -6.3, 2, 6), (3, 36, -7.3, 2, 5), (-3, 26, -6.3, 4, 1.4), (7, 28, -6.3, 1.4, 5)):
        b.cube('body', (x, y, z), (w, h, 0.4), 'glow')                     # helium in the cracks
    for i in range(5):
        b.cube('body', (-9 + i * 4, 44, -2 + (i % 2) * 2), (2.6, 3 + (i % 3) * 2, 2.6), 'crystal', rot=(0, 0, (i - 2) * 12), pivot=(-8 + i * 4, 44, 0))
    b.cube('head', (-4.5, 42, -9), (9, 8, 8), 'rock')
    b.cube('head', (-3, 45, -9.3), (2, 1.4, 0.4), 'glow'); b.cube('head', (1, 45, -9.3), (2, 1.4, 0.4), 'glow')
    b.cube('head', (-5.5, 48, -8), (11, 2, 7), 'dark')
    for n, x in (('arm_r', -18), ('arm_l', 12)):
        b.cube(n, (x, 26, -4), (6, 18, 8), 'rock')
        b.cube(n, (x - 1, 18, -5), (8, 9, 10), 'dark')                     # the huge fists
        b.cube(n, (x + 1, 34, -4.3), (1.4, 4, 0.4), 'glow')
    for n, x in (('leg_r', -9), ('leg_l', 1)):
        b.cube(n, (x, 0, -4), (8, 22, 8), 'rock')
        b.cube(n, (x - 0.5, 0, -5), (9, 4, 10), 'dark')
    M = {'rock': ((132, 132, 130), 'scale'), 'dark': ((96, 96, 98), 'scale'), 'glow': ((90, 230, 255), 'glow'), 'crystal': ((120, 220, 255), 'glow'), 'belly': ((120, 120, 118), 'skin')}
    an = humanoid_anims(1.8)
    an["attack.swing"]["bones"] = {"arm_r": {"rotation": {"0.00": [0, 0, 0], "0.25": [-150, 0, 10], "0.45": [10, 0, 0], "0.60": [0, 0, 0]}},
                                   "arm_l": {"rotation": {"0.00": [0, 0, 0], "0.25": [-150, 0, -10], "0.45": [10, 0, 0], "0.60": [0, 0, 0]}},
                                   "body": {"rotation": {"0.00": [0, 0, 0], "0.25": [-10, 0, 0], "0.45": [14, 0, 0], "0.60": [0, 0, 0]}}}
    b.save(M, an, scale_bounds=5)


# ---------------------------------------------------------------- the Watcher of the Dark Side (boss)
def watcher():
    b = Beast('dark_watcher', 256, 256)
    b.bone('root')
    b.bone('body', 'root', pivot=(0, 24, 0)); b.bone('head', 'body', pivot=(0, 24, 0))
    b.bone('arm_r', 'body', pivot=(-5, 22, 0)); b.bone('arm_l', 'body', pivot=(5, 22, 0))
    b.bone('leg_r', 'root', pivot=(-2, 12, 0)); b.bone('leg_l', 'root', pivot=(2, 12, 0))
    b.bone('weapon', 'arm_r', pivot=(-6, 11, -1)); b.bone('cape', 'body', pivot=(0, 24, 2)); b.bone('halo', 'head', pivot=(0, 34, 0))
    b.cube('body', (-4, 12, -2), (8, 12, 4), 'armor'); b.cube('body', (-4.6, 17, -2.6), (9.2, 7, 5.2), 'armor2')
    b.cube('body', (-1.4, 18.6, -2.9), (2.8, 2.8, 0.4), 'glow')
    for sx in (-1, 1):
        for i in range(3):                                                         # crystal shards on the shoulders
            b.cube('body', (sx * (4.5 + i * 0.9) - 0.6, 23 + i * 0.6, -1.2 + i * 0.8), (1.2, 3 + i, 1.2), 'crystal', rot=(0, 0, sx * (-20 - i * 12)), pivot=(sx * 4.5, 23, 0))
    b.cube('head', (-4, 24, -4), (8, 9, 8), 'armor2')
    b.cube('head', (-3.2, 28, -4.3), (2.2, 1.2, 0.4), 'eye'); b.cube('head', (1, 28, -4.3), (2.2, 1.2, 0.4), 'eye')
    b.cube('head', (-4.4, 31.5, -4.4), (8.8, 1.6, 8.8), 'armor')
    for a in range(8):                                                             # a halo of cold light
        ang = math.radians(a * 45)
        b.cube('halo', (math.cos(ang) * 6 - 0.6, 35, math.sin(ang) * 6 - 0.6), (1.2, 1.2, 1.2), 'glow')
    for n, x in (('arm_r', -8), ('arm_l', 4)):
        b.cube(n, (x, 10, -2), (4, 14, 4), 'armor'); b.cube(n, (x - 0.4, 18, -2.4), (4.8, 6, 4.8), 'armor2')
    for n, x in (('leg_r', -4), ('leg_l', 0)):
        b.cube(n, (x, 0, -2), (4, 12, 4), 'armor'); b.cube(n, (x - 0.2, 0, -2.4), (4.4, 3, 4.8), 'armor2')
    b.cube('cape', (-4.6, 0, 2.2), (9.2, 24, 0.6), 'cape')
    b.cube('weapon', (-6.6, 9.5, -2), (1.2, 2, 2), 'armor2')
    b.cube('weapon', (-6.5, 0, -1.5), (1, 24, 1), 'armor')                       # the staff, crowned with a moon crystal
    b.cube('weapon', (-7.6, 24, -2.6), (3.2, 4, 3.2), 'crystal')
    M = {'armor': ((60, 62, 72), 'metal'), 'armor2': ((40, 42, 50), 'metal'), 'glow': ((200, 240, 255), 'glow'), 'eye': ((200, 240, 255), 'glow'),
         'crystal': ((200, 130, 255), 'glow'), 'cape': ((26, 26, 34), 'cloth'), 'belly': ((60, 62, 72), 'metal')}
    an = humanoid_anims(1.3)
    an["misc.idle"]["bones"]["halo"] = {"rotation": {"0.00": [0, 0, 0], "3.00": [0, 360, 0]}}
    an["move.walk"]["bones"]["halo"] = {"rotation": {"0.00": [0, 0, 0], f"{an['move.walk']['animation_length']:.2f}": [0, 180, 0]}}
    an["misc.idle"]["bones"]["cape"] = {"rotation": {"0.00": [6, 0, 0], "1.50": [12, 0, 0], "3.00": [6, 0, 0]}}
    b.save(M, an, scale_bounds=4)


# ---------------------------------------------------------------- the Lunar Rover
def rover():
    v = V('moon_rover', 256, 256)
    M = mats((228, 228, 230))
    M.update({'gold': ((214, 168, 60), 'chrome'), 'dish': ((236, 236, 240), 'paint'), 'mesh': ((150, 150, 156), 'grille')})
    wheels = []
    for i, z in enumerate((-12, 0, 12)):
        for s in (-1, 1):
            n = f'w{len(wheels)}'; wheels.append(n)
            wheel(v, len(wheels), s * 10.5, z, 4.2, 3, s, spokes=8, name=n)
            v.c((s * 10.5 - (0 if s > 0 else 0) - 2, 8.6, z - 4.6), (4, 0.6, 9.2), 'mesh')                   # wire-mesh fenders
    v.c((-9, 4.5, -16), (18, 2, 32), 'steel')                                                                 # chassis frame
    v.c((-8, 6.5, -14), (16, 1.2, 28), 'gold')                                                                # gold-foil deck
    for z in (-6, 6):                                                                                           # two open seats facing forward
        v.c((-6.6, 7.7, z - 2), (5, 1, 4), 'seat'); v.c((-6.6, 8.7, z + 1.4), (5, 4.5, 0.8), 'seat')
        v.c((1.6, 7.7, z - 2), (5, 1, 4), 'seat'); v.c((1.6, 8.7, z + 1.4), (5, 4.5, 0.8), 'seat')
    v.c((-4, 7.7, -15), (8, 4, 2), 'black'); v.c((-3, 11.7, -15), (6, 2.4, 0.6), 'glass')                      # control console
    v.c((-0.4, 7.7, 10), (0.8, 12, 0.8), 'steel'); v.c((-3.5, 19.5, 7), (7, 0.6, 7), 'dish')                    # antenna dish
    v.c((-0.3, 7.7, 14), (0.6, 10, 0.6), 'steel'); v.c((0, 14, 14), (0.3, 3.5, 5.5), 'red', deco='text:TWD:f0f0f0')   # the flag
    v.c((-9, 7.7, 13), (4, 3, 3), 'black'); v.c((5, 7.7, 13), (4, 3, 3), 'black')                              # tool boxes
    v.save(M, wheels, spin=-360)
    from render_geo import render
    L = json.load(open(f'{A}/lang/en_us.json'))
    render(f'{GEO}/moon_rover.geo.json', f'{TEX}/moon_rover.png', '/tmp/_kit.png', 256, 35, 18)
    im = Image.open('/tmp/_kit.png').convert('RGBA'); im = im.crop(im.getbbox())
    s = max(im.size); sq = Image.new('RGBA', (s, s)); sq.alpha_composite(im, ((s - im.width) // 2, (s - im.height) // 2))
    sq.resize((32, 32), Image.LANCZOS).save(f'{A}/textures/item/moon_rover_kit.png')
    k = Image.new('RGBA', (16, 16)); d = ImageDraw.Draw(k)
    d.ellipse((1, 1, 6, 6), outline=(200, 204, 210, 255)); d.rounded_rectangle((5, 5, 14, 14), 2, fill=(26, 26, 30, 255)); d.rectangle((6, 8, 13, 10), fill=(214, 168, 60, 255))
    k.save(f'{A}/textures/item/moon_rover_keys.png')
    for it in ('kit', 'keys'):
        json.dump({"parent": "minecraft:item/generated", "textures": {"layer0": f"kiyamet:item/moon_rover_{it}"}}, open(f'{A}/models/item/moon_rover_{it}.json', 'w'))
        json.dump({"model": {"type": "minecraft:model", "model": f"kiyamet:item/moon_rover_{it}"}}, open(f'{A}/items/moon_rover_{it}.json', 'w'))
    L.update({'entity.kiyamet.moon_rover': 'Lunar Rover', 'item.kiyamet.moon_rover_kit': 'Lunar Rover Kit', 'item.kiyamet.moon_rover_keys': 'Lunar Rover Keys',
              'tooltip.kiyamet.moon_rover_kit': 'Place it on the ground to get the rover|Built at the Rocket Assembly Table|Runs on Helium Fuel Cells (or any fuel)',
              'tooltip.kiyamet.moon_rover_keys': 'Keys for your vehicle - keep them safe'})
    json.dump(L, open(f'{A}/lang/en_us.json', 'w'), indent=1, ensure_ascii=False)


def eggs_and_lang():
    from draw_eggs import egg
    L = json.load(open(f'{A}/lang/en_us.json'))
    for n, t, base, spot in (('astronaut_zombie', 'Astronaut Walker', (220, 220, 214), (110, 132, 96)), ('crater_crawler', 'Crater Crawler', (118, 120, 126), (90, 220, 255)),
                             ('regolith_golem', 'Regolith Golem', (132, 132, 130), (90, 230, 255)), ('dark_watcher', 'The Watcher of the Dark Side', (40, 42, 50), (200, 240, 255))):
        egg(n, base, spot, 'zombie' if n == 'astronaut_zombie' else None)
        json.dump({"parent": "minecraft:item/generated", "textures": {"layer0": f"kiyamet:item/{n}_spawn_egg"}}, open(f'{A}/models/item/{n}_spawn_egg.json', 'w'))
        json.dump({"model": {"type": "minecraft:model", "model": f"kiyamet:item/{n}_spawn_egg"}}, open(f'{A}/items/{n}_spawn_egg.json', 'w'))
        L[f'entity.kiyamet.{n}'] = t; L[f'item.kiyamet.{n}_spawn_egg'] = t + ' Spawn Egg'
    json.dump(L, open(f'{A}/lang/en_us.json', 'w'), indent=1, ensure_ascii=False)


if __name__ == '__main__':
    astronaut(); crawler(); golem(); watcher(); rover(); eggs_and_lang(); print('moon mobs ok')
