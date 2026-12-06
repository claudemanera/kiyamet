package com.kiyamet.world;

import com.kiyamet.Kiyamet;
import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

import java.util.Random;

/**
 * TWD 2.6.1: the old highways. Long straight two-lane roads cross the land north-south and east-west, about every
 * 600 blocks, so towns are always a drive away - cracked asphalt, a faded yellow line, gravel shoulders, the odd
 * abandoned car, and plank bridges over rivers. Built chunk by chunk as the world generates.
 */
public class HighwayFeature extends Feature<NoneFeatureConfiguration> {
    static final int GRID = 600, HALF = 3;      // the road is 7 wide: 3 each side of the centre line

    public HighwayFeature(Codec<NoneFeatureConfiguration> c) { super(c); }

    public static void init() {
        Registry.register(BuiltInRegistries.FEATURE, Kiyamet.id("highway"), new HighwayFeature(NoneFeatureConfiguration.CODEC));
        BiomeModifications.addFeature(BiomeSelectors.foundInOverworld().and(c -> !c.hasTag(net.minecraft.tags.BiomeTags.IS_DEEP_OCEAN)),
                GenerationStep.Decoration.LOCAL_MODIFICATIONS, ResourceKey.create(Registries.PLACED_FEATURE, Kiyamet.id("highway")));
    }

    /** the centre of road number k (in x for north-south roads, in z for east-west roads) */
    static int centre(long seed, int k, boolean ns) {
        Random r = new Random(seed * 31 + k * 9176L + (ns ? 1 : 7));
        return k * GRID + 80 + r.nextInt(GRID - 160);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel l = ctx.level();
        long seed = l.getSeed();
        int x0 = (ctx.origin().getX() >> 4) << 4, z0 = (ctx.origin().getZ() >> 4) << 4;
        boolean any = false;
        // north-south roads: a fixed x centre
        for (int k = Math.floorDiv(x0, GRID) - 1; k <= Math.floorDiv(x0 + 15, GRID) + 1; k++) {
            int cx = centre(seed, k, true);
            for (int x = Math.max(x0, cx - HALF - 1); x <= Math.min(x0 + 15, cx + HALF + 1); x++)
                for (int z = z0; z <= z0 + 15; z++) { lay(l, ctx.random(), x, z, x - cx, z); any = true; }
        }
        // east-west roads: a fixed z centre
        for (int k = Math.floorDiv(z0, GRID) - 1; k <= Math.floorDiv(z0 + 15, GRID) + 1; k++) {
            int cz = centre(seed, k, false);
            for (int z = Math.max(z0, cz - HALF - 1); z <= Math.min(z0 + 15, cz + HALF + 1); z++)
                for (int x = x0; x <= x0 + 15; x++) { lay(l, ctx.random(), x, z, z - cz, x); any = true; }
        }
        return any;
    }

    /** one block of road: off = distance from the centre line, along = position along the road */
    void lay(WorldGenLevel l, RandomSource r, int x, int z, int off, int along) {
        int top = l.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z);
        int surf = l.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);
        int sea = l.getSeaLevel();
        boolean water = surf > top + 1 || l.getBlockState(new BlockPos(x, surf - 1, z)).getFluidState().isSource();
        int a = Math.abs(off);
        if (water) {
            if (surf - top > 7) return;                                                   // open sea: the road ends at the shore
            int y = Math.max(sea, surf);
            BlockPos p = new BlockPos(x, y, z);
            if (a <= HALF) {
                l.setBlock(p, Blocks.SPRUCE_PLANKS.defaultBlockState(), 2);
                for (int h = 1; h <= 3; h++) l.setBlock(p.above(h), Blocks.AIR.defaultBlockState(), 2);
                if (along % 6 == 0 && a == 0) for (int d = top; d < y; d++) l.setBlock(new BlockPos(x, d, z), Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState(), 2);
            } else if (a == HALF + 1) {
                l.setBlock(p, Blocks.SPRUCE_PLANKS.defaultBlockState(), 2);
                l.setBlock(p.above(), Blocks.SPRUCE_FENCE.defaultBlockState(), 2);
            }
            return;
        }
        int y = surf - 1;
        if (y < sea - 1) y = sea - 1;
        BlockPos p = new BlockPos(x, y, z);
        // clear grass, flowers, snow and small bumps above the road
        for (int h = 1; h <= 4; h++) { BlockPos q = p.above(h); if (!l.getBlockState(q).is(net.minecraft.tags.BlockTags.LOGS)) l.setBlock(q, Blocks.AIR.defaultBlockState(), 2); }
        if (l.getBlockState(p.below()).isAir()) l.setBlock(p.below(), Blocks.STONE.defaultBlockState(), 2);
        BlockState s;
        if (a > HALF) s = r.nextInt(4) == 0 ? Blocks.COARSE_DIRT.defaultBlockState() : Blocks.GRAVEL.defaultBlockState();     // shoulders
        else if (a == 0 && Math.floorMod(along, 8) < 4) s = Blocks.YELLOW_TERRACOTTA.defaultBlockState();                  // faded centre line
        else {
            int n = r.nextInt(100);
            s = n < 6 ? Blocks.COBBLESTONE.defaultBlockState() : n < 12 ? Blocks.GRAVEL.defaultBlockState() : n < 18 ? Blocks.BLACKSTONE.defaultBlockState()
                    : n < 21 ? Blocks.MOSSY_COBBLESTONE.defaultBlockState() : n < 58 ? Blocks.GRAY_CONCRETE.defaultBlockState() : Blocks.BLACK_CONCRETE.defaultBlockState();
        }
        if (a == 0 && Math.floorMod(along, 8) < 4 && r.nextInt(5) == 0) s = Blocks.GRAY_CONCRETE.defaultBlockState();  // the paint has worn off
        l.setBlock(p, s, 2);
        if (a <= HALF && r.nextInt(220) == 0) l.setBlock(p.above(), Blocks.SHORT_GRASS.defaultBlockState(), 2);          // grass through the cracks
        // now and then an abandoned car on the shoulder (only a few blocks long, all inside this chunk)
        if (a == HALF - 1 && r.nextInt(900) == 0 && (x & 15) > 2 && (x & 15) < 13 && (z & 15) > 2 && (z & 15) < 13) wreck(l, r, p.above());
    }

    void wreck(WorldGenLevel l, RandomSource r, BlockPos p) {
        BlockState body = switch (r.nextInt(5)) { case 0 -> Blocks.RED_TERRACOTTA.defaultBlockState(); case 1 -> Blocks.LIGHT_BLUE_TERRACOTTA.defaultBlockState();
            case 2 -> Blocks.WHITE_TERRACOTTA.defaultBlockState(); case 3 -> Blocks.BROWN_TERRACOTTA.defaultBlockState(); default -> Blocks.GRAY_TERRACOTTA.defaultBlockState(); };
        boolean ew = r.nextBoolean();
        for (int i = -2; i <= 2; i++) {
            BlockPos q = ew ? p.east(i) : p.south(i);
            l.setBlock(q, Math.abs(i) == 2 ? Blocks.COAL_BLOCK.defaultBlockState() : body, 2);
            l.setBlock(q.above(), Math.abs(i) <= 1 ? (r.nextInt(3) == 0 ? Blocks.AIR.defaultBlockState() : Blocks.GRAY_STAINED_GLASS.defaultBlockState())
                    : Blocks.SMOOTH_STONE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM), 2);
        }
        if (r.nextInt(2) == 0) l.setBlock(p.above(2), Blocks.SMOOTH_STONE_SLAB.defaultBlockState(), 2);
    }
}
