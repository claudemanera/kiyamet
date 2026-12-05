package com.kiyamet.space;

import com.kiyamet.Kiyamet;
import com.kiyamet.registry.ModItems;
import com.kiyamet.skill.Skill;
import com.kiyamet.skill.SkillManager;
import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.BossEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.level.Level;

import java.util.*;

/**
 * TWD 2.5: the protective space suit and its oxygen. Air runs out on the Moon and in space: wear all four suit
 * pieces and plug oxygen tanks into the suit's back (up to three). Tanks of one hour each keep you out for hours.
 * An Oxygen Generator fills the air around it and refills suits.
 */
public final class SpaceSuit {
    public static final ArmorMaterial MATERIAL = new ArmorMaterial(40,
            Map.of(ArmorType.BOOTS, 3, ArmorType.LEGGINGS, 6, ArmorType.CHESTPLATE, 7, ArmorType.HELMET, 3, ArmorType.BODY, 7),
            14, SoundEvents.ARMOR_EQUIP_IRON, 2f, 0.1f, ItemTags.REPAIRS_IRON_ARMOR,
            net.minecraft.resources.ResourceKey.create(EquipmentAssets.ROOT_ID, Kiyamet.id("space_suit")));
    public static Item HELMET, CHEST, LEGS, BOOTS;
    public static final int BASE_AIR = 1200, MAX_TANKS = 3;

    public enum Tank {
        SMALL("oxygen_tank", "Oxygen Tank", 6000), LARGE("large_oxygen_tank", "Large Oxygen Tank", 24000), PRESSURIZED("pressurized_oxygen_tank", "Pressurized Oxygen Tank", 72000);
        public final String id, title; public final int air;
        Tank(String id, String title, int air) { this.id = id; this.title = title; this.air = air; }
    }

    /** where the air generators stand, per level */
    public static final AttachmentType<List<Long>> GENERATORS = AttachmentRegistry.create(Kiyamet.id("oxygen_generators"),
            b -> b.initializer(List::of).persistent(Codec.LONG.listOf()));
    static final Map<UUID, ServerBossEvent> BARS = new HashMap<>();

    public static class TankItem extends Item {
        final Tank tank;
        public TankItem(Properties p, Tank t) { super(p); this.tank = t; }
        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            if (!(player instanceof ServerPlayer p)) return InteractionResult.SUCCESS;
            ItemStack suit = p.getItemBySlot(EquipmentSlot.CHEST);
            if (!suit.is(CHEST)) { p.displayClientMessage(Component.literal("Wear the space suit first - the tank plugs into its back.").withStyle(ChatFormatting.YELLOW), true); return InteractionResult.FAIL; }
            CompoundTag t = tag(suit);
            int tanks = t.getIntOr("Tanks", 0);
            int max = t.getIntOr("AirMax", BASE_AIR), air = t.getIntOr("Air", BASE_AIR);
            if (tanks < MAX_TANKS) {
                t.putInt("Tanks", tanks + 1); t.putInt("AirMax", max + tank.air); t.putInt("Air", air + tank.air);
                p.displayClientMessage(Component.literal("✦ " + tank.title + " plugged into the suit (" + (tanks + 1) + "/" + MAX_TANKS + ") - " + minutes(max + tank.air) + " of air").withStyle(ChatFormatting.AQUA), false);
            } else {
                if (air >= max) { p.displayClientMessage(Component.literal("The suit's tanks are full.").withStyle(ChatFormatting.GRAY), true); return InteractionResult.FAIL; }
                t.putInt("Air", Math.min(max, air + tank.air));
                p.displayClientMessage(Component.literal("✦ Suit refilled from the " + tank.title + " (" + minutes(Math.min(max, air + tank.air)) + " of air)").withStyle(ChatFormatting.AQUA), true);
            }
            suit.set(DataComponents.CUSTOM_DATA, CustomData.of(t));
            if (!p.isCreative()) player.getItemInHand(hand).shrink(1);
            level.playSound(null, p.blockPosition(), SoundEvents.ARMOR_EQUIP_IRON.value(), SoundSource.PLAYERS, 1f, 1.4f);
            level.playSound(null, p.blockPosition(), SoundEvents.BUBBLE_COLUMN_UPWARDS_INSIDE, SoundSource.PLAYERS, 1f, 1.2f);
            SkillManager.addXp(p, Skill.ENGINEERING, 20);
            return InteractionResult.CONSUME;
        }
    }

    static String minutes(int ticks) { int m = ticks / 1200; return m >= 60 ? (m / 60) + " h " + (m % 60) + " min" : m + " min"; }
    static CompoundTag tag(ItemStack s) { return s.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag(); }

    public static boolean fullSuit(LivingEntity e) {
        return e.getItemBySlot(EquipmentSlot.HEAD).is(HELMET) && e.getItemBySlot(EquipmentSlot.CHEST).is(CHEST)
                && e.getItemBySlot(EquipmentSlot.LEGS).is(LEGS) && e.getItemBySlot(EquipmentSlot.FEET).is(BOOTS);
    }

    public static int air(ItemStack suit) { return tag(suit).getIntOr("Air", BASE_AIR); }
    public static int airMax(ItemStack suit) { return tag(suit).getIntOr("AirMax", BASE_AIR); }

    /** breathable here? (an oxygen generator within 12 blocks) */
    public static boolean breathable(ServerLevel l, BlockPos at) {
        if (l.dimension() == Space.ORBIT) return true;                     // the capsule is sealed
        for (long g : l.getAttachedOrElse(GENERATORS, List.of())) if (BlockPos.of(g).distSqr(at) <= 12 * 12) return true;
        return false;
    }

    static boolean nearGenerator(ServerLevel l, BlockPos at, int r) {
        for (long g : l.getAttachedOrElse(GENERATORS, List.of())) if (BlockPos.of(g).distSqr(at) <= r * r) return true;
        return false;
    }

    public static void addGenerator(ServerLevel l, BlockPos p) {
        List<Long> g = new ArrayList<>(l.getAttachedOrElse(GENERATORS, List.of()));
        if (!g.contains(p.asLong())) g.add(p.asLong());
        l.setAttached(GENERATORS, List.copyOf(g));
    }

    public static void removeGenerator(ServerLevel l, BlockPos p) {
        List<Long> g = new ArrayList<>(l.getAttachedOrElse(GENERATORS, List.of()));
        if (g.remove(p.asLong())) l.setAttached(GENERATORS, List.copyOf(g));
    }

    public static void init() {
        HELMET = ModItems.custom("space_helmet", p -> new Item(p.humanoidArmor(MATERIAL, ArmorType.HELMET)));
        CHEST = ModItems.custom("space_suit", p -> new Item(p.humanoidArmor(MATERIAL, ArmorType.CHESTPLATE)));
        LEGS = ModItems.custom("space_leggings", p -> new Item(p.humanoidArmor(MATERIAL, ArmorType.LEGGINGS)));
        BOOTS = ModItems.custom("space_boots", p -> new Item(p.humanoidArmor(MATERIAL, ArmorType.BOOTS)));
        for (Tank t : Tank.values()) ModItems.custom(t.id, p -> new TankItem(p.stacksTo(4).rarity(t == Tank.PRESSURIZED ? Rarity.RARE : Rarity.COMMON), t));

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            int t = server.getTickCount();
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                ServerLevel l = (ServerLevel) p.level();
                boolean airless = Space.airless(l) && !p.isCreative() && !p.isSpectator() && p.isAlive();
                ItemStack suit = p.getItemBySlot(EquipmentSlot.CHEST);
                boolean suited = fullSuit(p);
                ServerBossEvent bar = BARS.get(p.getUUID());
                if (!Space.airless(l) || !suit.is(CHEST)) { if (bar != null) { bar.removeAllPlayers(); BARS.remove(p.getUUID()); } }
                if (!airless) continue;
                BlockPos at = p.blockPosition();
                boolean fresh = breathable(l, at);
                // refilling at a generator
                if (suit.is(CHEST) && t % 5 == 0 && nearGenerator(l, at, 6)) {
                    CompoundTag tg = tag(suit);
                    int a = tg.getIntOr("Air", BASE_AIR), m = tg.getIntOr("AirMax", BASE_AIR);
                    if (a < m) { tg.putInt("Air", Math.min(m, a + 500)); suit.set(DataComponents.CUSTOM_DATA, CustomData.of(tg)); }
                }
                if (fresh) { if (t % 4 == 0) p.setAirSupply(Math.min(p.getMaxAirSupply(), p.getAirSupply() + 4)); }
                else if (suited && air(suit) > 0) {
                    // the suit breathes for you; survivors and athletes use less
                    if (t % 20 == 0) {
                        CompoundTag tg = tag(suit);
                        float save = Math.min(0.4f, SkillManager.get(p).level(Skill.SURVIVAL) / 2500f) + Math.min(0.15f, SkillManager.get(p).level(Skill.ATHLETICS) / 6000f);
                        int use = Math.max(1, Math.round(20 * (1 - save) * (p.isSprinting() ? 1.5f : 1f)));
                        int a = Math.max(0, tg.getIntOr("Air", BASE_AIR) - use);
                        tg.putInt("Air", a);
                        suit.set(DataComponents.CUSTOM_DATA, CustomData.of(tg));
                        int m = tg.getIntOr("AirMax", BASE_AIR);
                        if (a > 0 && a <= 1200 && a + use > 1200) p.displayClientMessage(Component.literal("⚠ One minute of air left!").withStyle(ChatFormatting.RED, ChatFormatting.BOLD), false);
                        if (a == 0) p.displayClientMessage(Component.literal("⚠ Your oxygen is gone - get to a generator or plug in a tank!").withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD), false);
                        if (t % 1200 == 0) SkillManager.addXp(p, Skill.SURVIVAL, 8);
                    }
                    p.setAirSupply(p.getMaxAirSupply());
                } else {
                    // no air at all
                    p.setAirSupply(Math.max(-20, p.getAirSupply() - 6));
                    if (p.getAirSupply() <= -20 && t % 20 == 0) {
                        p.hurtServer(l, p.damageSources().drown(), 2.5f);
                        if (t % 100 == 0) p.displayClientMessage(Component.literal(suited ? "Your suit has no air left!" : "There is no air here - you need the full space suit!").withStyle(ChatFormatting.RED), true);
                    }
                    if (t % 10 == 0) l.sendParticles(ParticleTypes.BUBBLE_POP, p.getX(), p.getEyeY(), p.getZ(), 3, 0.2, 0.2, 0.2, 0.02);
                }
                // the oxygen bar
                if (suit.is(CHEST) && t % 10 == 0) {
                    if (bar == null) { bar = new ServerBossEvent(Component.empty(), BossEvent.BossBarColor.BLUE, BossEvent.BossBarOverlay.NOTCHED_10); bar.addPlayer(p); BARS.put(p.getUUID(), bar); }
                    int a = air(suit), m = Math.max(1, airMax(suit));
                    float f = a / (float) m;
                    bar.setProgress(Math.max(0, Math.min(1, f)));
                    bar.setColor(fresh ? BossEvent.BossBarColor.GREEN : f > 0.5f ? BossEvent.BossBarColor.BLUE : f > 0.2f ? BossEvent.BossBarColor.YELLOW : BossEvent.BossBarColor.RED);
                    bar.setName(Component.literal((fresh ? "Breathable air · " : "") + "Oxygen " + minutes(a) + " / " + minutes(m) + (suited ? "" : "  ⚠ suit incomplete"))
                            .withStyle(fresh ? ChatFormatting.GREEN : ChatFormatting.AQUA));
                }
            }
        });
        net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.DISCONNECT.register((h, s) -> { ServerBossEvent b = BARS.remove(h.player.getUUID()); if (b != null) b.removeAllPlayers(); });
    }

    private SpaceSuit() {}
}
