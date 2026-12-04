"""2.4 extras: spawn eggs for the new animals, the End Portal Shard item, lang."""
import json, os, random
from PIL import Image
A = os.path.join(os.path.dirname(__file__), '..', 'src/main/resources/assets/kiyamet')
def jd(o, p):
    os.makedirs(os.path.dirname(f'{A}/{p}'), exist_ok=True); json.dump(o, open(f'{A}/{p}', 'w'), indent=1)
def dark(c, f): return tuple(int(v * f) for v in c)
def light(c, f): return tuple(int(v + (255 - v) * f) for v in c)
def egg(name, base, spot):
    im = Image.new('RGBA', (16, 16)); r = random.Random(name)
    for y in range(16):
        for x in range(16):
            dx, dy = (x - 7.5) / 5.6, (y - 8.6) / 7.2 + (0.12 if y < 8 else 0)
            if dx * dx + dy * dy > 1: continue
            c = base
            if r.random() < 0.18 or ((x * 5 + y * 3) % 9 == 0): c = spot
            if dx * dx + dy * dy > 0.78: c = dark(c, 0.62)
            if x < 7 and y < 7 and dx * dx + dy * dy < 0.5 and (x + y) % 5 == 0: c = light(c, 0.5)
            im.putpixel((x, y), tuple(c) + (255,))
    im.save(f'{A}/textures/item/{name}_spawn_egg.png')
    jd({"parent": "minecraft:item/generated", "textures": {"layer0": f"kiyamet:item/{name}_spawn_egg"}}, f'models/item/{name}_spawn_egg.json')
    jd({"model": {"type": "minecraft:model", "model": f"kiyamet:item/{name}_spawn_egg"}}, f'items/{name}_spawn_egg.json')
for n, a, s in (('elephant', (128, 124, 120), (210, 200, 180)), ('mammoth', (110, 70, 40), (230, 220, 200)), ('shark', (100, 116, 132), (230, 232, 236)),
                ('zombie_shark', (80, 104, 80), (150, 40, 40)), ('whale', (40, 56, 84), (200, 206, 214))):
    egg(n, a, s)

# End Portal Shard: a jagged dark-green/purple crystal with a starry eye
im = Image.new('RGBA', (16, 16))
shape = ["......##........", ".....#oo#.......", "....#oxxo#......", "...#oxxxxo##....", "...#oxexxxoo#...", "..#oxxeexxxxo#..",
         "..#oxxxeexxxo#..", ".#oxxxxexxxxo#..", ".#oxxxxxxsxo#...", "..#oxsxxxxxo#...", "..#ooxxxxxo#....", "...#ooxxxo#.....",
         "....##oxo#......", "......#o#.......", ".......#........", "................"]
pal = {'#': (16, 22, 20), 'o': (36, 92, 78), 'x': (24, 60, 54), 'e': (120, 230, 190), 's': (240, 230, 255)}
r = random.Random(4)
for y, row in enumerate(shape):
    for x, ch in enumerate(row):
        if ch == '.': continue
        c = pal[ch]
        if ch == 'x' and r.random() < 0.25: c = (64, 30, 90)
        im.putpixel((x, y), c + (255,))
im.save(f'{A}/textures/item/end_portal_shard.png')
jd({"parent": "minecraft:item/generated", "textures": {"layer0": "kiyamet:item/end_portal_shard"}}, 'models/item/end_portal_shard.json')
jd({"model": {"type": "minecraft:model", "model": "kiyamet:item/end_portal_shard"}}, 'items/end_portal_shard.json')

L = f'{A}/lang/en_us.json'; lang = json.load(open(L))
lang.update({
    'item.kiyamet.end_portal_shard': 'End Portal Shard',
    'tooltip.kiyamet.end_portal_shard': 'A piece of the dragon\'s heart|Build a closed ring of obsidian on flat ground (up to 64 wide)|and right-click it: the inside becomes an End portal|10 portals per player, unlimited for the Sage of Creation',
})
json.dump(lang, open(L, 'w'), indent=1, ensure_ascii=False)
print('ok')
