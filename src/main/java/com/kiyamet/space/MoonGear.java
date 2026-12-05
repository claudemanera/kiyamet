package com.kiyamet.space;

import com.kiyamet.Kiyamet;
import com.kiyamet.registry.ModItems;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAssets;

import java.util.Map;

/**
 * TWD 2.6: gear forged from the Moon. Moon iron is light and hard (between diamond and netherite); a full set gives
 * the Lunar Step - you jump higher and fall softer anywhere, and breathe slower on the Moon. Moon crystal makes the
 * Lunar Blade (it throws what it hits up into the sky) and the Crystal Pickaxe (it digs as fast as thought).
 */
public final class MoonGear {
    public static final TagKey<Item> MOON_IRON = TagKey.create(Registries.ITEM, Kiyamet.id("moon_iron_repair"));
    public static final TagKey<Item> MOON_CRYSTAL = TagKey.create(Registries.ITEM, Kiyamet.id("moon_crystal_repair"));
    public static final ToolMaterial IRON_TOOLS = new ToolMaterial(BlockTags.INCORRECT_FOR_NETHERITE_TOOL, 1900, 9.5f, 3.5f, 16, MOON_IRON);
    public static final ToolMaterial CRYSTAL_TOOLS = new ToolMaterial(BlockTags.INCORRECT_FOR_NETHERITE_TOOL, 2400, 13f, 5f, 20, MOON_CRYSTAL);
    public static final ArmorMaterial ARMOR = new ArmorMaterial(35, Map.of(ArmorType.BOOTS, 3, ArmorType.LEGGINGS, 7, ArmorType.CHESTPLATE, 8, ArmorType.HELMET, 3, ArmorType.BODY, 10),
            16, SoundEvents.ARMOR_EQUIP_NETHERITE, 2.5f, 0.05f, MOON_IRON, ResourceKey.create(EquipmentAssets.ROOT_ID, Kiyamet.id("moon_iron")));
    public static Item HELMET, CHEST, LEGS, BOOTS, BLADE, CRYSTAL_PICK;

    public static void init() {
        ModItems.custom("moon_iron_sword", p -> new Item(p.sword(IRON_TOOLS, 3f, -2.4f)));
        ModItems.custom("moon_iron_pickaxe", p -> new Item(p.pickaxe(IRON_TOOLS, 1f, -2.8f)));
        ModItems.custom("moon_iron_axe", p -> new Item(p.axe(IRON_TOOLS, 5f, -3.0f)));
        ModItems.custom("moon_iron_shovel", p -> new Item(p.shovel(IRON_TOOLS, 1.5f, -3.0f)));
        HELMET = ModItems.custom("moon_iron_helmet", p -> new Item(p.humanoidArmor(ARMOR, ArmorType.HELMET)));
        CHEST = ModItems.custom("moon_iron_chestplate", p -> new Item(p.humanoidArmor(ARMOR, ArmorType.CHESTPLATE)));
        LEGS = ModItems.custom("moon_iron_leggings", p -> new Item(p.humanoidArmor(ARMOR, ArmorType.LEGGINGS)));
        BOOTS = ModItems.custom("moon_iron_boots", p -> new Item(p.humanoidArmor(ARMOR, ArmorType.BOOTS)));
        BLADE = ModItems.custom("lunar_blade", p -> new Item(p.sword(CRYSTAL_TOOLS, 4f, -2.3f).rarity(Rarity.EPIC)));
        CRYSTAL_PICK = ModItems.custom("crystal_pickaxe", p -> new Item(p.pickaxe(CRYSTAL_TOOLS, 1f, -2.6f).rarity(Rarity.EPIC)));

        // the Lunar Blade throws what it hits up into the sky
        ServerLivingEntityEvents.AFTER_DAMAGE.register((e, src, base, taken, blocked) -> {
            if (!(src.getEntity() instanceof ServerPlayer p) || !p.getMainHandItem().is(BLADE) || src.getDirectEntity() != p) return;
            e.addEffect(new MobEffectInstance(MobEffects.LEVITATION, Space.onMoon(e) ? 50 : 25, 1));
            ((ServerLevel) e.level()).sendParticles(net.minecraft.core.particles.ParticleTypes.END_ROD, e.getX(), e.getY() + 1, e.getZ(), 14, 0.4, 0.6, 0.4, 0.06);
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTickCount() % 20 != 5) return;
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                if (fullSet(p)) {
                    p.addEffect(new MobEffectInstance(MobEffects.JUMP_BOOST, 40, 0, true, false, true));
                    p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 40, 0, true, false, true));
                }
                if (p.getMainHandItem().is(CRYSTAL_PICK)) p.addEffect(new MobEffectInstance(MobEffects.HASTE, 40, 1, true, false, true));
            }
        });
    }

    public static boolean fullSet(LivingEntity e) {
        return e.getItemBySlot(EquipmentSlot.HEAD).is(HELMET) && e.getItemBySlot(EquipmentSlot.CHEST).is(CHEST) && e.getItemBySlot(EquipmentSlot.LEGS).is(LEGS) && e.getItemBySlot(EquipmentSlot.FEET).is(BOOTS);
    }

    private MoonGear() {}
}
