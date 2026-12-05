package com.kiyamet.space;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** TWD 2.5: the Rocket Assembly Table - engines, rocket parts, fuel, space suits and oxygen. */
public class AssemblyTableBlock extends Block {
    public AssemblyTableBlock(Properties p) { super(p); }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer sp) AssemblyMenu.open(sp);
        return InteractionResult.SUCCESS;
    }
}
