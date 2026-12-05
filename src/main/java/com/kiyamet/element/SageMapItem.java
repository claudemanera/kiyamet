package com.kiyamet.element;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** A torn map piece from a city. Unfold it: it shows where one of the sages lives. */
public class SageMapItem extends Item {
    public SageMapItem(Properties p) { super(p); }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!(player instanceof ServerPlayer p)) return InteractionResult.SUCCESS;
        // 2.6: the map always shows the next sage on your road, in order (Flame first)
        Element e = ElementWorlds.next(p);
        if (e == null) e = ElementWorlds.ORDER.get(p.getRandom().nextInt(ElementWorlds.ORDER.size()));
        Temples.markMapped(p, e);
        ItemStack map = Temples.sageMap(p.level(), e);
        player.getItemInHand(hand).shrink(1);
        if (!p.getInventory().add(map)) p.drop(map, false);
        level.playSound(null, p.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1f, 0.8f);
        p.sendSystemMessage(Component.literal("The torn map shows the way to the " + e.title + " Sage - in " + ElementWorlds.world(e) + ".").withStyle(e.fmt, ChatFormatting.BOLD));
        return InteractionResult.SUCCESS;
    }
}
