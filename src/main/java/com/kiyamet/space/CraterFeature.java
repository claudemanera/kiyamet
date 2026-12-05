package com.kiyamet.space;

import com.kiyamet.registry.ModBlocks;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** TWD 2.5: a Moon crater - a bowl with a raised rim, dark rock at the bottom and sometimes a meteorite in the middle. */
public class CraterFeature extends Feature<NoneFeatureConfiguration> {
    public CraterFeature(Codec<NoneFeatureConfiguration> c) { super(c); }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel l = ctx.level();
        RandomSource r = ctx.random();
        BlockPos o = ctx.origin();
        // keep inside the chunks we may touch (this chunk and its neighbours): radius up to 7
        int rad = 3 + r.nextInt(5);
        int cx = o.getX(), cz = o.getZ();
        int top = l.getHeight(Heightmap.Types.WORLD_SURFACE_WG, cx, cz);
        if (top < 8) return false;
        double depth = rad * (0.45 + r.nextDouble() * 0.25);
        BlockState rock = ModBlocks.MOON_ROCK.defaultBlockState(), dust = ModBlocks.MOON_REGOLITH.defaultBlockState(), basalt = ModBlocks.MOON_BASALT.defaultBlockState();
        for (int dx = -rad - 2; dx <= rad + 2; dx++) for (int dz = -rad - 2; dz <= rad + 2; dz++) {
            double d = Math.sqrt(dx * dx + dz * dz) / rad;
            int x = cx + dx, z = cz + dz;
            int h = l.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);
            if (d < 1) {
                int dig = (int) Math.round(depth * (1 - d * d));
                for (int y = h - 1; y >= h - dig; y--) l.setBlock(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState(), 2);
                BlockPos floor = new BlockPos(x, h - dig - 1, z);
                if (!l.getBlockState(floor).isAir()) l.setBlock(floor, d < 0.5 ? basalt : dust, 2);
            } else if (d < 1.35) {
                int rim = (int) Math.round((1.35 - d) / 0.35 * Math.max(1, rad / 3.0));
                for (int y = h; y < h + rim; y++) l.setBlock(new BlockPos(x, y, z), y == h + rim - 1 ? dust : rock, 2);
            }
        }
        if (rad >= 6 && r.nextInt(3) == 0) {
            int h = l.getHeight(Heightmap.Types.WORLD_SURFACE_WG, cx, cz);
            for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) for (int dy = 0; dy <= 1; dy++)
                if (Math.abs(dx) + Math.abs(dz) + dy <= 2) l.setBlock(new BlockPos(cx + dx, h + dy, cz + dz), ModBlocks.METEORITE.defaultBlockState(), 2);
        }
        return true;
    }
}
