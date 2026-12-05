package com.kiyamet.registry;

import com.kiyamet.Kiyamet;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.WebBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.material.MapColor;

/** Base-defense blocks + ruby ore. Durability values (zombie break time) live in DefenseRules (phase 7). */
public final class ModBlocks {
    public static final List<Block> ALL = new ArrayList<>();

    public static final Block REINFORCED_PLANKS = reg("reinforced_planks", Block::new,
            BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_PLANKS).strength(4f, 6f));
    public static final Block STEEL_BLOCK = reg("steel_block", Block::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(8f, 12f).sound(SoundType.METAL).requiresCorrectToolForDrops());
    public static final Block STEEL_GRATE = reg("steel_grate", Block::new,
            BlockBehaviour.Properties.ofFullCopy(Blocks.GLASS).strength(7f, 10f).sound(SoundType.METAL).requiresCorrectToolForDrops());
    public static final Block RUBY_BLOCK = reg("ruby_block", Block::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED).strength(10f, 20f).sound(SoundType.AMETHYST)
                    .lightLevel(s -> 4).requiresCorrectToolForDrops());
    public static final Block TITANIUM_BLOCK = reg("titanium_block", Block::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_GRAY).strength(15f, 1200f).sound(SoundType.NETHERITE_BLOCK).requiresCorrectToolForDrops());
    public static final Block ENERGY_WALL = reg("energy_wall", Block::new,
            BlockBehaviour.Properties.ofFullCopy(Blocks.GLASS).strength(50f, 3600000f).lightLevel(s -> 10).requiresCorrectToolForDrops());
    public static final Block STEEL_GATE = reg("steel_gate", p -> new DoorBlock(BlockSetType.IRON, p),
            BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_DOOR).strength(9f, 12f));
    public static final Block BARBED_WIRE = reg("barbed_wire", WebBlock::new,
            BlockBehaviour.Properties.ofFullCopy(Blocks.COBWEB).strength(2f).sound(SoundType.CHAIN));
    public static final Block RAZOR_WIRE = reg("razor_wire", WebBlock::new,
            BlockBehaviour.Properties.ofFullCopy(Blocks.COBWEB).strength(3f).sound(SoundType.CHAIN));
    public static final Block ELECTRIC_FENCE = reg("electric_fence", Block::new,
            BlockBehaviour.Properties.ofFullCopy(Blocks.TRIPWIRE).strength(2f).sound(SoundType.CHAIN));
    public static final Block SPIKE_TRAP = reg("spike_trap", Block::new,
            BlockBehaviour.Properties.ofFullCopy(Blocks.TRIPWIRE).strength(1.5f).sound(SoundType.METAL));
    public static final Block RUBY_ORE = reg("ruby_ore", p -> new DropExperienceBlock(UniformInt.of(3, 7), p),
            BlockBehaviour.Properties.ofFullCopy(Blocks.DIAMOND_ORE));
    public static final Block DEEPSLATE_RUBY_ORE = reg("deepslate_ruby_ore", p -> new DropExperienceBlock(UniformInt.of(3, 7), p),
            BlockBehaviour.Properties.ofFullCopy(Blocks.DEEPSLATE_DIAMOND_ORE));

    public static final Block GUN_BENCH = reg("gun_bench", com.kiyamet.gunsmith.GunBenchBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(3f, 6f).sound(SoundType.WOOD));
    public static final Block VEHICLE_WORKSHOP = reg("vehicle_workshop", com.kiyamet.vehicle.WorkshopBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(4f, 8f).sound(SoundType.METAL));
    public static final Block LAB_TABLE = reg("lab_table", com.kiyamet.lab.LabTableBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(4f, 8f).sound(SoundType.METAL).noOcclusion());

    public static final Block GENERATOR = reg("generator", com.kiyamet.defense.GeneratorBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(5f, 10f).sound(SoundType.METAL).requiresCorrectToolForDrops()
                    .lightLevel(s -> s.getValue(com.kiyamet.defense.GeneratorBlock.LIT) && s.getValue(com.kiyamet.defense.GeneratorBlock.ON) ? 9 : 0));

    // 2.2: the Temple of Wisdom in the End - white, glowing, and nothing can break it
    public static final Block WISDOM_STONE = reg("wisdom_stone", Block::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.SNOW).strength(-1f, 3600000f).lightLevel(s -> 5).sound(SoundType.CALCITE).noLootTable()
                    .pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK));
    public static final Block WISDOM_GLASS = reg("wisdom_glass", net.minecraft.world.level.block.TransparentBlock::new,
            BlockBehaviour.Properties.ofFullCopy(Blocks.GLASS).strength(-1f, 3600000f).lightLevel(s -> 9).noLootTable().noOcclusion()
                    .pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK));
    public static final Block WISDOM_LIGHT = reg("wisdom_light", Block::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.SNOW).strength(-1f, 3600000f).lightLevel(s -> 15).sound(SoundType.AMETHYST).noLootTable()
                    .pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK));
    public static final Block CREATION_TABLE = reg("creation_table", com.kiyamet.creation.CreationTableBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.SNOW).strength(-1f, 3600000f).lightLevel(s -> 15).sound(SoundType.AMETHYST).noLootTable().noOcclusion()
                    .pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK));
    public static final Block CREATION_ALTAR = reg("creation_altar", com.kiyamet.creation.CreationAltarBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.SNOW).strength(6f, 3600000f).lightLevel(s -> 15).sound(SoundType.AMETHYST).noOcclusion()
                    .pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK));

    // 2.2: plates - put food on them like an item frame on the table
    public static final Block PLATE = reg("plate", com.kiyamet.food.PlateBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.SNOW).strength(0.4f).sound(SoundType.DECORATED_POT).noOcclusion());

    // 2.5: the Moon
    public static final Block MOON_REGOLITH = reg("moon_regolith", Block::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_GRAY).strength(0.6f).sound(SoundType.SAND));
    public static final Block MOON_ROCK = reg("moon_rock", Block::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(1.6f, 6f).sound(SoundType.TUFF).requiresCorrectToolForDrops());
    public static final Block MOON_BASALT = reg("moon_basalt", Block::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(1.8f, 6f).sound(SoundType.BASALT).requiresCorrectToolForDrops());
    public static final Block MOON_ROCK_BRICKS = reg("moon_rock_bricks", Block::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(2f, 6f).sound(SoundType.TUFF_BRICKS).requiresCorrectToolForDrops());
    public static final Block POLISHED_MOON_ROCK = reg("polished_moon_rock", Block::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(2f, 6f).sound(SoundType.POLISHED_TUFF).requiresCorrectToolForDrops());
    public static final Block MOON_IRON_ORE = reg("moon_iron_ore", p -> new net.minecraft.world.level.block.DropExperienceBlock(net.minecraft.util.valueproviders.UniformInt.of(1, 3), p),
            BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(3f, 6f).sound(SoundType.TUFF).requiresCorrectToolForDrops());
    public static final Block HELIUM_ORE = reg("helium_ore", p -> new net.minecraft.world.level.block.DropExperienceBlock(net.minecraft.util.valueproviders.UniformInt.of(2, 5), p),
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE).strength(3f, 6f).sound(SoundType.AMETHYST).requiresCorrectToolForDrops().lightLevel(s -> 7));
    public static final Block MOON_CRYSTAL_ORE = reg("moon_crystal_ore", p -> new net.minecraft.world.level.block.DropExperienceBlock(net.minecraft.util.valueproviders.UniformInt.of(4, 8), p),
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(4.5f, 8f).sound(SoundType.AMETHYST).requiresCorrectToolForDrops().lightLevel(s -> 5));
    public static final Block METEORITE = reg("meteorite", Block::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(5f, 12f).sound(SoundType.ANCIENT_DEBRIS).requiresCorrectToolForDrops());
    public static final Block MOON_IRON_BLOCK = reg("moon_iron_block", Block::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(5f, 8f).sound(SoundType.METAL).requiresCorrectToolForDrops());
    public static final Block LAUNCH_PAD = reg("launch_pad", Block::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(5f, 12f).sound(SoundType.METAL).requiresCorrectToolForDrops());
    public static final Block ROCKET_ASSEMBLY_TABLE = reg("rocket_assembly_table", com.kiyamet.space.AssemblyTableBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(4f, 8f).sound(SoundType.METAL).noOcclusion());
    public static final Block OXYGEN_GENERATOR = reg("oxygen_generator", com.kiyamet.space.OxygenGeneratorBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(4f, 8f).sound(SoundType.METAL).lightLevel(s -> 8));
    public static final Block HULL_BREACH = reg("hull_breach", Block::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(-1f, 3600000f).sound(SoundType.METAL).noLootTable().lightLevel(s -> 4));
    public static final Block CAPSULE_WALL = reg("capsule_wall", Block::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.SNOW).strength(-1f, 3600000f).sound(SoundType.METAL).noLootTable());
    public static final Block CAPSULE_WINDOW = reg("capsule_window", net.minecraft.world.level.block.TransparentBlock::new,
            BlockBehaviour.Properties.ofFullCopy(Blocks.GLASS).strength(-1f, 3600000f).noLootTable().noOcclusion());
    public static final Block CAPSULE_LIGHT = reg("capsule_light", Block::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.SNOW).strength(-1f, 3600000f).sound(SoundType.METAL).noLootTable().lightLevel(s -> 15));
    public static final Block CAPSULE_PANEL = reg("capsule_panel", Block::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(-1f, 3600000f).sound(SoundType.METAL).noLootTable().lightLevel(s -> 6));

    private static Block reg(String name, Function<BlockBehaviour.Properties, Block> factory, BlockBehaviour.Properties props) {
        ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, Kiyamet.id(name));
        Block block = Registry.register(BuiltInRegistries.BLOCK, key, factory.apply(props.setId(key)));
        ALL.add(block);
        return block;
    }

    public static void init() {}
    private ModBlocks() {}
}
