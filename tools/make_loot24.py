"""2.4 loot tables: 15 End, 15 Nether and 3 sea structures.
Each table = a shared 'valuables' pool + a themed pool + (End) a rare portal shard."""
import json, os
D = os.path.join(os.path.dirname(__file__), '..', 'src/main/resources/data/kiyamet/loot_table/chests')
os.makedirs(D, exist_ok=True)

def it(name, w, lo=1, hi=1, ench=False, book=False):
    e = {"type": "minecraft:item", "name": name if ':' in name else 'minecraft:' + name, "weight": w}
    f = []
    if hi > 1:
        f.append({"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": lo, "max": hi}})
    if ench:
        f.append({"function": "minecraft:enchant_with_levels", "levels": {"type": "minecraft:uniform", "min": 20, "max": 39}})
    if book:
        f.append({"function": "minecraft:enchant_randomly"})
    if f:
        e["functions"] = f
    return e

def pool(lo, hi, entries):
    return {"rolls": {"type": "minecraft:uniform", "min": lo, "max": hi}, "entries": entries}

VALUABLES = [
    it('diamond', 8, 1, 3), it('emerald', 10, 2, 6), it('gold_ingot', 14, 2, 7), it('iron_ingot', 14, 3, 9),
    it('golden_apple', 6, 1, 2), it('enchanted_golden_apple', 1), it('book', 8, 1, 1, book=True),
    it('experience_bottle', 10, 2, 8), it('name_tag', 3), it('lapis_lazuli', 8, 4, 12),
    it('diamond_sword', 2, ench=True), it('diamond_chestplate', 2, ench=True), it('diamond_pickaxe', 2, ench=True),
    it('music_disc_pigstep', 1), it('music_disc_otherside', 1), it('music_disc_relic', 1),
    it('saddle', 4), it('totem_of_undying', 1),
]
END = [
    it('ender_pearl', 12, 2, 6), it('chorus_fruit', 12, 3, 9), it('end_rod', 8, 2, 6), it('shulker_shell', 6, 1, 2),
    it('dragon_breath', 4, 1, 3), it('purpur_block', 10, 4, 16), it('end_crystal', 3), it('ender_eye', 6, 1, 3),
    it('elytra', 1), it('dragon_head', 1), it('spire_armor_trim_smithing_template', 2), it('netherite_upgrade_smithing_template', 2),
    it('obsidian', 8, 4, 12), it('popped_chorus_fruit', 6, 2, 8),
]
NETHER = [
    it('netherite_scrap', 4, 1, 2), it('ancient_debris', 3, 1, 2), it('blaze_rod', 10, 1, 4), it('magma_cream', 8, 1, 4),
    it('ghast_tear', 5, 1, 2), it('gold_block', 3), it('crying_obsidian', 6, 2, 6), it('quartz', 10, 4, 14),
    it('nether_wart', 10, 3, 9), it('glowstone_dust', 8, 3, 9), it('fire_charge', 6, 2, 5), it('wither_skeleton_skull', 1),
    it('netherite_upgrade_smithing_template', 3), it('snout_armor_trim_smithing_template', 2), it('rib_armor_trim_smithing_template', 2),
    it('golden_carrot', 6, 2, 6), it('blackstone', 8, 6, 20),
]
SEA = [
    it('heart_of_the_sea', 2), it('nautilus_shell', 5, 1, 2), it('prismarine_shard', 10, 3, 9), it('prismarine_crystals', 8, 2, 6),
    it('trident', 1), it('turtle_scute', 4, 1, 2), it('cod', 10, 2, 6), it('salmon', 10, 2, 6), it('tnt', 3, 1, 3),
    it('map', 4), it('compass', 4), it('spyglass', 4), it('coast_armor_trim_smithing_template', 2), it('kelp', 8, 4, 12),
]
THEMES = {
    # End
    'silent_library': [it('book', 20, 3, 9), it('book', 14, 1, 1, book=True), it('writable_book', 6), it('lectern', 3), it('bookshelf', 6, 2, 6)],
    'starforge': [it('netherite_ingot', 2), it('diamond_block', 2), it('iron_block', 8, 1, 3), it('anvil', 4), it('smithing_table', 4)],
    'chorus_gardens': [it('chorus_flower', 12, 1, 4), it('bone_meal', 10, 4, 12), it('flower_pot', 6, 2, 4), it('glow_berries', 8, 3, 9)],
    'void_vault': [it('diamond_block', 4), it('emerald_block', 4), it('gold_block', 6, 1, 2), it('enchanted_golden_apple', 3), it('netherite_ingot', 2)],
    'arena_of_the_lost': [it('netherite_sword', 2, ench=True), it('shield', 8), it('crossbow', 6, ench=True), it('arrow', 10, 8, 24), it('mace', 1)],
    'void_beacon': [it('beacon', 2), it('nether_star', 1), it('sea_lantern', 8, 2, 6), it('glass', 8, 6, 16)],
    'shattered_bridges': [it('elytra', 2), it('firework_rocket', 12, 3, 9), it('feather', 8, 4, 10), it('slow_falling_potion' if False else 'phantom_membrane', 8, 1, 4)],
    'crystal_hollow': [it('amethyst_shard', 14, 4, 12), it('end_crystal', 6), it('budding_amethyst', 1), it('spyglass', 6)],
    'void_docks': [it('shulker_box', 3), it('rope' if False else 'lead', 8, 1, 3), it('compass', 6), it('recovery_compass', 3), it('shulker_shell', 8, 1, 2)],
    'monastery': [it('candle', 12, 2, 6), it('bell', 3), it('honey_bottle', 8, 1, 3), it('book', 10, 1, 1, book=True)],
    'ender_prison': [it('iron_bars', 10, 4, 12), it('iron_chain', 10, 2, 6), it('tripwire_hook', 6, 1, 3), it('ominous_trial_key', 2), it('trial_key', 4)],
    'hanging_gardens': [it('vine', 10, 3, 9), it('moss_block', 10, 2, 6), it('azalea', 6, 1, 2), it('spore_blossom', 3), it('glow_berries', 8, 2, 6)],
    'obsidian_pyramid': [it('gold_block', 6, 1, 3), it('enchanted_golden_apple', 3), it('totem_of_undying', 3), it('dragon_head', 2)],
    'fallen_city': [it('bread', 8, 2, 6), it('cooked_beef', 8, 2, 6), it('shulker_box', 3), it('lantern', 8, 1, 4), it('clock', 4)],
    'dragons_roost': [it('dragon_breath', 12, 2, 6), it('dragon_head', 4), it('elytra', 4), it('netherite_ingot', 3), it('dragon_egg', 1)],
    # Nether
    'ashen_citadel': [it('netherite_ingot', 2), it('gold_block', 6, 1, 2), it('blackstone_bricks' if False else 'polished_blackstone_bricks', 8, 8, 20), it('netherite_scrap', 6, 1, 3)],
    'magma_foundry': [it('magma_block', 12, 3, 9), it('lava_bucket', 6), it('iron_block', 8, 1, 3), it('netherite_scrap', 6, 1, 3), it('blast_furnace', 4)],
    'temple_of_embers': [it('fire_charge', 12, 3, 9), it('blaze_powder', 10, 2, 8), it('potion', 0) if False else it('blaze_rod', 10, 2, 6), it('totem_of_undying', 2)],
    'burnt_library': [it('book', 12, 1, 1, book=True), it('charcoal', 12, 3, 9), it('paper', 10, 3, 9), it('bookshelf', 4, 1, 3)],
    'blood_pit': [it('rotten_flesh', 14, 4, 12), it('bone', 12, 3, 9), it('redstone', 10, 4, 12), it('crimson_fungus', 8, 1, 4)],
    'basalt_viaduct': [it('basalt', 12, 6, 16), it('rail', 10, 4, 12), it('powered_rail', 6, 2, 6), it('minecart', 4), it('magma_cream', 8, 1, 3)],
    'warped_sanctuary': [it('warped_fungus', 12, 2, 6), it('ender_pearl', 10, 2, 5), it('twisting_vines', 8, 2, 6), it('warped_fungus_on_a_stick', 4)],
    'spire_of_souls': [it('soul_lantern', 10, 1, 4), it('soul_torch', 10, 4, 12), it('echo_shard', 3, 1, 2), it('silence_armor_trim_smithing_template', 1)],
    'debris_mine': [it('ancient_debris', 10, 1, 3), it('netherite_scrap', 8, 1, 3), it('diamond_pickaxe', 4, ench=True), it('tnt', 8, 2, 5)],
    'pit_of_the_damned': [it('wither_skeleton_skull', 4), it('coal', 12, 3, 9), it('bone_block', 8, 1, 4), it('stone_sword', 8)],
    'piglin_bazaar': [it('gold_ingot', 16, 4, 12), it('gold_block', 6, 1, 2), it('golden_carrot', 10, 2, 6), it('crossbow', 6, ench=True), it('golden_horse_armor', 4)],
    'obsidian_obelisks': [it('crying_obsidian', 12, 2, 6), it('respawn_anchor', 3), it('obsidian', 12, 4, 12), it('lodestone', 4)],
    'ghast_galleon': [it('ghast_tear', 10, 1, 3), it('gunpowder', 12, 3, 9), it('fire_charge', 10, 2, 6), it('heart_of_the_sea', 2), it('happy_ghast_spawn_egg' if False else 'dried_ghast', 2)],
    'ruined_outpost': [it('crossbow', 8), it('arrow', 12, 6, 18), it('iron_ingot', 10, 2, 6), it('cooked_porkchop', 10, 2, 5)],
    'skull_throne': [it('wither_skeleton_skull', 6, 1, 2), it('nether_star', 1), it('netherite_ingot', 3), it('golden_apple', 8, 1, 3)],
    # Sea
    'coastal_town': [it('fishing_rod', 8, ench=True), it('bread', 10, 2, 6), it('cooked_cod', 10, 2, 6), it('emerald', 8, 2, 6), it('oak_boat', 4)],
    'shipwreck': [it('gold_nugget', 12, 4, 16), it('iron_nugget', 10, 4, 16), it('emerald', 8, 1, 4), it('map', 6), it('diamond', 4, 1, 2)],
    'survivor_island': [it('coconut' if False else 'sweet_berries', 10, 2, 6), it('torch', 10, 4, 12), it('fishing_rod', 6), it('water_bucket', 4), it('bamboo', 8, 4, 12)],
}
END_IDS = list(THEMES)[:15]
NETHER_IDS = list(THEMES)[15:30]
SEA_IDS = list(THEMES)[30:]
assert len(END_IDS) == 15 and len(NETHER_IDS) == 15 and len(SEA_IDS) == 3

for k, theme in THEMES.items():
    base = END if k in END_IDS else NETHER if k in NETHER_IDS else SEA
    pools = [pool(2, 4, VALUABLES), pool(3, 6, base), pool(2, 4, theme)]
    if k in END_IDS:
        pools.append({"rolls": 1, "entries": [
            {"type": "kiyamet:end_portal_shard" if False else "minecraft:item", "name": "kiyamet:end_portal_shard", "weight": 1},
            {"type": "minecraft:empty", "weight": 39 if k != 'dragons_roost' else 7}]})
    json.dump({"type": "minecraft:chest", "pools": pools}, open(os.path.join(D, k + '.json'), 'w'), indent=1)
print('wrote', len(THEMES))
