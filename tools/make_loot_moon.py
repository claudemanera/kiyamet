"""2.6 loot: the space center on Earth and the Moon's structures."""
import json, os, sys
sys.path.insert(0, os.path.dirname(__file__))
from make_loot24 import it, pool, VALUABLES, D
K = lambda n: 'kiyamet:' + n
SPACE = [it(K('oxygen_tank'), 10), it(K('large_oxygen_tank'), 4), it(K('rocket_fuel'), 8, 1, 3), it(K('circuit'), 10, 1, 4), it(K('metal_plate'), 10, 2, 6),
         it(K('tech_core'), 3), it(K('fuel_canister'), 8, 1, 3), it('iron_ingot', 12, 3, 9), it('redstone', 10, 4, 12), it('glass', 8, 4, 12), it('cooked_beef', 8, 2, 6)]
MOON = [it(K('helium_crystal'), 12, 2, 6), it(K('moon_iron_ingot'), 10, 2, 6), it(K('raw_moon_iron'), 10, 2, 8), it(K('moon_crystal'), 3), it(K('helium_fuel_cell'), 6, 1, 2),
        it(K('oxygen_tank'), 8, 1, 2), it(K('large_oxygen_tank'), 4), it(K('pressurized_oxygen_tank'), 1), it(K('moon_rock'), 6, 8, 24)]
TABLES = {
    'space_center': (SPACE, [it(K('rocket_engine_mk1'), 1), it(K('hull_segment'), 3), it(K('nose_cone'), 2), it(K('space_helmet'), 2), it(K('oxygen_generator'), 1)]),
    'moon_landing': (MOON, [it(K('space_boots'), 2), it(K('space_helmet'), 2), it('map', 4), it('compass', 4), it(K('rocket_fuel'), 4, 1, 2)]),
    'moon_base': (MOON, [it(K('space_suit'), 2), it(K('space_leggings'), 2), it('wheat_seeds', 8, 4, 12), it('golden_apple', 4), it(K('medkit'), 6), it('book', 6, 1, 1, book=True)]),
    'crater_mine': (MOON, [it(K('helium_crystal'), 14, 4, 10), it('diamond_pickaxe', 3, ench=True), it('tnt', 8, 2, 5), it('rail', 8, 4, 12), it(K('moon_crystal'), 4)]),
    'fallen_satellite': (MOON, [it(K('tech_core'), 8, 1, 2), it(K('energy_cell'), 8, 1, 3), it(K('lens'), 6, 1, 2), it('gold_block', 4), it(K('energy_core'), 2)]),
    'radio_telescope': (MOON, [it(K('circuit'), 12, 2, 6), it(K('lens'), 8, 1, 3), it('spyglass', 6), it('recovery_compass', 2), it(K('energy_core'), 2)]),
    'moon_temple': (MOON, [it(K('moon_crystal'), 12, 1, 3), it('amethyst_shard', 12, 4, 12), it('enchanted_golden_apple', 3), it('totem_of_undying', 3), it('nether_star', 1), it('netherite_ingot', 2)]),
    'dark_fortress': (MOON, [it(K('moon_crystal'), 14, 2, 5), it('netherite_ingot', 6, 1, 2), it('enchanted_golden_apple', 5), it('elytra', 2), it('nether_star', 3), it('totem_of_undying', 4)]),
}
for k, (base, theme) in TABLES.items():
    json.dump({"type": "minecraft:chest", "pools": [pool(2, 4, VALUABLES), pool(3, 6, base), pool(2, 4, theme)]}, open(os.path.join(D, k + '.json'), 'w'), indent=1)
print('moon loot ok', len(TABLES))
