"""2.5: the Moon and Orbit dimensions as data: dimension types, noise, biomes, ores, craters, timelines."""
import json, os
D = os.path.join(os.path.dirname(__file__), '..', 'src/main/resources/data')
def w(path, o):
    p = os.path.join(D, path); os.makedirs(os.path.dirname(p), exist_ok=True)
    if '/tags/' in path and os.path.exists(p) and 'values' in o:          # tags are shared: merge, never overwrite
        old = json.load(open(p)); o = dict(old, values=old['values'] + [v for v in o['values'] if v not in old['values']])
    json.dump(o, open(p, 'w'), indent=1)

# ---- sky: black all day, stars always out, the sun crossing; the vanilla moon hides behind the sun
day = json.load(open('/tmp/vd/data/minecraft/timeline/day.json'))
tr = day['tracks']
sky = {"period_ticks": 24000, "tracks": {
    "minecraft:visual/sun_angle": tr['minecraft:visual/sun_angle'],
    "minecraft:visual/moon_angle": tr['minecraft:visual/sun_angle'],
    "minecraft:visual/star_angle": tr['minecraft:visual/star_angle'],
    "minecraft:visual/star_brightness": {"keyframes": [{"ticks": 0, "value": 0.9}, {"ticks": 12000, "value": 1.0}], "modifier": "maximum"},
    "minecraft:gameplay/sky_light_level": tr['minecraft:gameplay/sky_light_level'],
    "minecraft:visual/sky_light_factor": tr['minecraft:visual/sky_light_factor'],
    "minecraft:visual/sky_light_color": tr['minecraft:visual/sky_light_color']}}
w('kiyamet/timeline/moon_sky.json', sky)
w('kiyamet/tags/timeline/in_moon.json', {"values": ["#minecraft:universal", "kiyamet:moon_sky"]})

def dim_type(height, music):
    return {"ambient_light": 0.05, "attributes": {
        "minecraft:audio/background_music": {"default": {"max_delay": 24000, "min_delay": 6000, "replace_current_music": True, "sound": music}},
        "minecraft:gameplay/bed_rule": {"can_set_spawn": "never", "can_sleep": "never", "explodes": False, "error_message": {"text": "You can't sleep up here."}},
        "minecraft:gameplay/respawn_anchor_works": False,
        "minecraft:visual/cloud_color": "#00ffffff", "minecraft:visual/cloud_height": 1000.0,
        "minecraft:visual/fog_color": "#06060a", "minecraft:visual/sky_color": "#000000"},
        "coordinate_scale": 1.0, "has_ceiling": False, "has_skylight": True, "height": height, "infiniburn": "#minecraft:infiniburn_overworld",
        "logical_height": height, "min_y": 0, "monster_spawn_block_light_limit": 0,
        "monster_spawn_light_level": {"type": "minecraft:uniform", "max_inclusive": 7, "min_inclusive": 0},
        "skybox": "overworld", "timelines": "#kiyamet:in_moon"}
w('kiyamet/dimension_type/moon.json', dim_type(256, "minecraft:music.end"))
w('kiyamet/dimension_type/orbit.json', dim_type(256, "minecraft:music.credits"))

# ---- terrain: rolling grey hills around y 96, small bumps, dark lava seas (maria) elsewhere
w('kiyamet/worldgen/noise/moon_hills.json', {"firstOctave": -8, "amplitudes": [1.0, 0.6, 0.3]})
w('kiyamet/worldgen/noise/moon_bumps.json', {"firstOctave": -4, "amplitudes": [1.0, 0.5]})
w('kiyamet/worldgen/noise/moon_maria.json', {"firstOctave": -9, "amplitudes": [1.0, 0.5]})
n = lambda k, xz=1.0: {"type": "minecraft:noise", "noise": f"kiyamet:{k}", "xz_scale": xz, "y_scale": 0.0}
final = {"type": "minecraft:add",
         "argument1": {"type": "minecraft:y_clamped_gradient", "from_y": 0, "to_y": 192, "from_value": 1.5, "to_value": -1.5},
         "argument2": {"type": "minecraft:add",
                       "argument1": {"type": "minecraft:mul", "argument1": 0.36, "argument2": n('moon_hills')},
                       "argument2": {"type": "minecraft:add",
                                     "argument1": {"type": "minecraft:mul", "argument1": 0.07, "argument2": n('moon_bumps')},
                                     "argument2": {"type": "minecraft:mul", "argument1": -0.12, "argument2": {"type": "minecraft:clamp", "input": n('moon_maria'), "min": 0.0, "max": 1.0}}}}}
router = {k: 0.0 for k in ["barrier", "continents", "depth", "erosion", "fluid_level_floodedness", "fluid_level_spread", "lava", "preliminary_surface_level",
                          "ridges", "vegetation", "vein_gap", "vein_ridged", "vein_toggle"]}
router["temperature"] = n('moon_maria')
router["final_density"] = {"type": "minecraft:interpolated", "argument": final}
block = lambda b: {"type": "minecraft:block", "result_state": {"Name": b}}
depth = lambda off: {"type": "minecraft:stone_depth", "offset": off, "add_surface_depth": False, "secondary_depth_range": 0, "surface_type": "floor"}
biome_is = lambda b: {"type": "minecraft:biome", "biome_is": [b]}
surface = {"type": "minecraft:sequence", "sequence": [
    {"type": "minecraft:condition", "if_true": {"type": "minecraft:vertical_gradient", "random_name": "kiyamet:moon_bedrock",
                                                "true_at_and_below": {"above_bottom": 0}, "false_at_and_above": {"above_bottom": 4}}, "then_run": block("minecraft:bedrock")},
    {"type": "minecraft:condition", "if_true": depth(0), "then_run": {"type": "minecraft:sequence", "sequence": [
        {"type": "minecraft:condition", "if_true": biome_is("kiyamet:moon_maria"), "then_run": block("kiyamet:moon_basalt")},
        block("kiyamet:moon_regolith")]}},
    {"type": "minecraft:condition", "if_true": depth(3), "then_run": {"type": "minecraft:sequence", "sequence": [
        {"type": "minecraft:condition", "if_true": biome_is("kiyamet:moon_maria"), "then_run": block("kiyamet:moon_basalt")},
        block("kiyamet:moon_regolith")]}},
    {"type": "minecraft:condition", "if_true": biome_is("kiyamet:moon_maria"),
     "then_run": {"type": "minecraft:condition", "if_true": {"type": "minecraft:y_above", "anchor": {"absolute": 60}, "surface_depth_multiplier": 0, "add_stone_depth": False}, "then_run": block("kiyamet:moon_basalt")}}]}
w('kiyamet/worldgen/noise_settings/moon.json', {"aquifers_enabled": False, "default_block": {"Name": "kiyamet:moon_rock"}, "default_fluid": {"Name": "minecraft:air"},
    "disable_mob_generation": False, "legacy_random_source": False, "noise": {"height": 256, "min_y": 0, "size_horizontal": 1, "size_vertical": 2},
    "noise_router": router, "ore_veins_enabled": False, "sea_level": 0, "spawn_target": [], "surface_rule": surface})

# ---- ores and craters
def ore(name, block, size, count, lo, hi, targets=("kiyamet:moon_rock",)):
    w(f'kiyamet/worldgen/configured_feature/{name}.json', {"type": "minecraft:ore", "config": {"discard_chance_on_air_exposure": 0.0, "size": size,
        "targets": [{"state": {"Name": block}, "target": {"predicate_type": "minecraft:block_match", "block": t}} for t in targets]}})
    w(f'kiyamet/worldgen/placed_feature/{name}.json', {"feature": f"kiyamet:{name}", "placement": [{"type": "minecraft:count", "count": count}, {"type": "minecraft:in_square"},
        {"type": "minecraft:height_range", "height": {"type": "minecraft:uniform", "min_inclusive": {"absolute": lo}, "max_inclusive": {"absolute": hi}}}, {"type": "minecraft:biome"}]})
ore('moon_iron_ore', 'kiyamet:moon_iron_ore', 9, 14, 4, 130, ("kiyamet:moon_rock", "kiyamet:moon_basalt"))
ore('helium_ore', 'kiyamet:helium_ore', 5, 9, 50, 150, ("kiyamet:moon_rock", "kiyamet:moon_regolith", "kiyamet:moon_basalt"))
ore('moon_crystal_ore', 'kiyamet:moon_crystal_ore', 3, 3, 4, 48)
w('kiyamet/worldgen/configured_feature/crater.json', {"type": "kiyamet:crater", "config": {}})
w('kiyamet/worldgen/placed_feature/crater.json', {"feature": "kiyamet:crater", "placement": [{"type": "minecraft:rarity_filter", "chance": 2}, {"type": "minecraft:in_square"},
    {"type": "minecraft:heightmap", "heightmap": "WORLD_SURFACE_WG"}, {"type": "minecraft:biome"}]})

def biome(name, sky_fog, monsters):
    feats = [[] for _ in range(11)]
    feats[2] = ["kiyamet:crater"]                                    # local modifications
    feats[6] = ["kiyamet:moon_iron_ore", "kiyamet:helium_ore", "kiyamet:moon_crystal_ore"]  # underground ores
    w(f'kiyamet/worldgen/biome/{name}.json', {"attributes": {"minecraft:visual/sky_color": "#000000", "minecraft:visual/fog_color": sky_fog},
        "carvers": [], "downfall": 0.0, "effects": {"water_color": "#3f76e4"}, "features": feats, "has_precipitation": False, "spawn_costs": {},
        "spawners": {"ambient": [], "axolotls": [], "creature": [], "misc": [], "monster": monsters, "underground_water_creature": [], "water_ambient": [], "water_creature": []},
        "temperature": 0.5})
MOON_MOBS = []   # filled in 2.6 (make_moon_mobs.py rewrites these two files)
biome('moon_highlands', "#0a0a0e", MOON_MOBS)
biome('moon_maria', "#08080b", MOON_MOBS)
w('kiyamet/worldgen/biome/orbit.json', {"attributes": {"minecraft:visual/sky_color": "#000000"}, "carvers": [], "downfall": 0.0, "effects": {"water_color": "#3f76e4"},
    "features": [], "has_precipitation": False, "spawn_costs": {}, "spawners": {}, "temperature": 0.5})
P = lambda t: {"temperature": t, "humidity": 0.0, "continentalness": 0.0, "erosion": 0.0, "weirdness": 0.0, "depth": 0.0, "offset": 0.0}
w('kiyamet/dimension/moon.json', {"type": "kiyamet:moon", "generator": {"type": "minecraft:noise", "settings": "kiyamet:moon",
    "biome_source": {"type": "minecraft:multi_noise", "biomes": [{"biome": "kiyamet:moon_highlands", "parameters": P([-1.0, 0.2])},
                                                                 {"biome": "kiyamet:moon_maria", "parameters": P([0.2, 1.0])}]}}})
w('kiyamet/dimension/orbit.json', {"type": "kiyamet:orbit", "generator": {"type": "minecraft:flat", "settings": {"layers": [], "biome": "kiyamet:orbit", "lakes": False, "features": False, "structure_overrides": []}}})

# ---- mining tags and block loot
TAG = 'minecraft/tags/block/mineable/pickaxe.json'
blocks = ["moon_rock", "moon_basalt", "moon_rock_bricks", "polished_moon_rock", "moon_iron_ore", "helium_ore", "moon_crystal_ore", "meteorite", "moon_iron_block",
          "launch_pad", "rocket_assembly_table", "oxygen_generator"]
w(TAG, {"replace": False, "values": [f"kiyamet:{b}" for b in blocks]})
w('minecraft/tags/block/mineable/shovel.json', {"replace": False, "values": ["kiyamet:moon_regolith"]})
w('minecraft/tags/block/needs_iron_tool.json', {"replace": False, "values": ["kiyamet:moon_iron_ore", "kiyamet:helium_ore", "kiyamet:meteorite", "kiyamet:moon_iron_block"]})
w('minecraft/tags/block/needs_diamond_tool.json', {"replace": False, "values": ["kiyamet:moon_crystal_ore"]})
def self_drop(b):
    w(f'kiyamet/loot_table/blocks/{b}.json', {"type": "minecraft:block", "pools": [{"rolls": 1, "conditions": [{"condition": "minecraft:survives_explosion"}],
                                                                                 "entries": [{"type": "minecraft:item", "name": f"kiyamet:{b}"}]}]})
def ore_drop(b, item, lo, hi):
    w(f'kiyamet/loot_table/blocks/{b}.json', {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:alternatives", "children": [
        {"type": "minecraft:item", "name": f"kiyamet:{b}", "conditions": [{"condition": "minecraft:match_tool", "predicate": {"predicates": {"minecraft:enchantments": [{"enchantments": "minecraft:silk_touch", "levels": {"min": 1}}]}}}]},
        {"type": "minecraft:item", "name": item, "functions": [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": lo, "max": hi}},
            {"function": "minecraft:apply_bonus", "enchantment": "minecraft:fortune", "formula": "minecraft:ore_drops"}, {"function": "minecraft:explosion_decay"}]}]}]}]})
for b in ["moon_regolith", "moon_basalt", "moon_rock_bricks", "polished_moon_rock", "meteorite", "moon_iron_block", "launch_pad", "rocket_assembly_table", "oxygen_generator"]: self_drop(b)
w('kiyamet/loot_table/blocks/moon_rock.json', {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": "kiyamet:moon_rock"}]}]})
ore_drop('moon_iron_ore', 'kiyamet:raw_moon_iron', 1, 2)
ore_drop('helium_ore', 'kiyamet:helium_crystal', 1, 3)
ore_drop('moon_crystal_ore', 'kiyamet:moon_crystal', 1, 1)
# recipes: smelting + building blocks
R = 'kiyamet/recipe/'
for k, kind, t in (('blasting', 'minecraft:blasting', 100), ('smelting', 'minecraft:smelting', 200)):
    w(f'{R}moon_iron_ingot_{k}.json', {"type": kind, "category": "misc", "ingredient": "kiyamet:raw_moon_iron", "result": {"id": "kiyamet:moon_iron_ingot"}, "experience": 1.0, "cookingtime": t})
w(f'{R}polished_moon_rock.json', {"type": "minecraft:smelting", "category": "blocks", "ingredient": "kiyamet:moon_rock", "result": {"id": "kiyamet:polished_moon_rock"}, "experience": 0.1, "cookingtime": 200})
w(f'{R}moon_rock_bricks.json', {"type": "minecraft:crafting_shaped", "category": "building", "pattern": ["##", "##"], "key": {"#": "kiyamet:polished_moon_rock"}, "result": {"id": "kiyamet:moon_rock_bricks", "count": 4}})
w(f'{R}moon_iron_block.json', {"type": "minecraft:crafting_shaped", "category": "building", "pattern": ["###", "###", "###"], "key": {"#": "kiyamet:moon_iron_ingot"}, "result": {"id": "kiyamet:moon_iron_block"}})
w(f'{R}moon_iron_from_block.json', {"type": "minecraft:crafting_shapeless", "category": "misc", "ingredients": ["kiyamet:moon_iron_block"], "result": {"id": "kiyamet:moon_iron_ingot", "count": 9}})
w('c/tags/block/ores.json', {"replace": False, "values": ["kiyamet:moon_iron_ore", "kiyamet:helium_ore", "kiyamet:moon_crystal_ore"]})
print('moon data ok')
