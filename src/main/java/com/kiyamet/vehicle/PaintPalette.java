package com.kiyamet.vehicle;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** 2.3: the Paint Palette. Right-click a car: next colour. Sneak + right-click: previous colour. The first one is the factory paint. */
public class PaintPalette extends Item {
    public record Paint(String name, int rgb, ChatFormatting fmt) {}
    public static final Paint[] COLORS = {
            new Paint("Factory", 0xFFFFFF, ChatFormatting.WHITE),
            new Paint("Racing Red", 0xD8141C, ChatFormatting.RED), new Paint("Midnight Black", 0x2A2A30, ChatFormatting.DARK_GRAY),
            new Paint("Pearl White", 0xF4F4F4, ChatFormatting.WHITE), new Paint("Silver", 0xB4B8C2, ChatFormatting.GRAY),
            new Paint("Royal Blue", 0x2050E0, ChatFormatting.BLUE), new Paint("Sunburst Yellow", 0xFFD020, ChatFormatting.YELLOW),
            new Paint("Papaya Orange", 0xFF7A18, ChatFormatting.GOLD), new Paint("Lime Green", 0x60D028, ChatFormatting.GREEN),
            new Paint("British Green", 0x1E6E3C, ChatFormatting.DARK_GREEN), new Paint("Violet", 0x7A34C8, ChatFormatting.DARK_PURPLE),
            new Paint("Hot Pink", 0xF060B0, ChatFormatting.LIGHT_PURPLE), new Paint("Sky Blue", 0x60C0F8, ChatFormatting.AQUA),
            new Paint("Bronze", 0xB07838, ChatFormatting.GOLD)};

    public PaintPalette(Properties p) { super(p); }

    static InteractionResult paint(ServerPlayer p, VehicleEntity v, ItemStack palette) {
        if (!v.kind.paintable()) { p.displayClientMessage(Component.literal("This vehicle keeps its colours.").withStyle(ChatFormatting.GRAY), true); return InteractionResult.SUCCESS; }
        int next = v.paint() + (p.isShiftKeyDown() ? -1 : 1);
        v.setPaint(next);
        Paint c = COLORS[v.paint()];
        p.displayClientMessage(Component.literal("Paint: ").withStyle(ChatFormatting.GRAY).append(Component.literal(c.name()).withStyle(c.fmt(), ChatFormatting.BOLD))
                .append(Component.literal("   (" + v.paint() + "/" + (COLORS.length - 1) + ")").withStyle(ChatFormatting.DARK_GRAY)), true);
        v.level().playSound(null, v.blockPosition(), SoundEvents.DYE_USE, SoundSource.PLAYERS, 1f, 1f);
        if (v.level() instanceof net.minecraft.server.level.ServerLevel l)
            l.sendParticles(new DustParticleOptions(v.paint() == 0 ? 0xDDDDDD : c.rgb(), 2f), v.getX(), v.getY() + v.getBbHeight() * 0.6, v.getZ(), 60, v.getBbWidth() * 0.4, 0.5, v.getBbWidth() * 0.4, 0);
        if (!p.isCreative()) palette.hurtAndBreak(1, p, net.minecraft.world.entity.EquipmentSlot.MAINHAND);
        return InteractionResult.SUCCESS;
    }
}
