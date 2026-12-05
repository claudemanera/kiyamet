package com.kiyamet.farm;

import com.kiyamet.Kiyamet;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.level.Level;

/**
 * TWD 1.6 fur pelts: worn OVER armor. Right-click a pelt to line the next piece of armor you wear; the armor keeps
 * its look and gets a fur layer on top (an extra equipment-asset layer), and keeps you warm in the cold.
 * Sneak + right-click with shears takes the fur off again.
 */
public final class Fur {
    public enum Kind {
        WOLF("wolf_pelt", "Wolf Fur", 4f), FOX("fox_pelt", "Fox Fur", 4.5f), POLAR("polar_pelt", "Polar Bear Fur", 6f), SHEEP("sheepskin", "Sheepskin", 3.5f),
        LION("lion_pelt", "Lion Fur", 5f), TIGER("tiger_pelt", "Tiger Fur", 5.5f), BEAR("bear_pelt", "Bear Fur", 7f), ICE_BEAR("ice_bear_pelt", "Ice Bear Fur", 9f),
        // 2.5: furs of the new animals, each with its own gift and its own season
        ELEPHANT("elephant_hide", "Elephant Hide", 3f, "Summer", "Keeps you cool and needing less water"),
        MAMMOTH("mammoth_wool", "Mammoth Wool", 12f, "Winter", "The warmest fur there is - no blizzard can freeze you"),
        SHARK("shark_skin", "Shark Skin", 2f, "Spring", "Fast in water, longer breath, swift in floods"),
        WALKER_SHARK("walker_shark_hide", "Walker Shark Hide", 3f, "Autumn", "Smells like the dead - walkers lose interest in you"),
        WHALE("whale_hide", "Whale Hide", 8f, "Autumn", "Blubber: warm, steady in storms, slow to thirst, breath for the deep");
        public final String item, title, season, gift; public final float warmth;
        Kind(String item, String title, float warmth) { this(item, title, warmth, "", ""); }
        Kind(String item, String title, float warmth, String season, String gift) { this.item = item; this.title = title; this.warmth = warmth; this.season = season; this.gift = gift; }
        public String id() { return name().toLowerCase(); }
        static Kind byName(String n) { for (Kind k : values()) if (k.name().equals(n)) return k; return null; }
    }

    /** Vanilla armor looks we can put fur on (the equipment/fur_*_<base>.json files exist for these). */
    public static final String[] BASES = {"leather", "chainmail", "iron", "gold", "diamond", "netherite", "copper", "turtle_scute", "armadillo_scute"};

    public static class PeltItem extends Item {
        final Kind kind;
        public PeltItem(Properties p, Kind kind) { super(p); this.kind = kind; }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            if (!(player instanceof ServerPlayer p)) return InteractionResult.SUCCESS;
            for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.CHEST, EquipmentSlot.HEAD, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                ItemStack armor = p.getItemBySlot(slot);
                if (armor.isEmpty() || kind(armor) != null) continue;
                String r = apply(armor, kind);
                if (r != null) { p.displayClientMessage(Component.literal(r).withStyle(ChatFormatting.RED), true); continue; }
                if (!p.isCreative()) player.getItemInHand(hand).shrink(1);
                level.playSound(null, p.blockPosition(), SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.PLAYERS, 1f, 0.8f);
                p.displayClientMessage(Component.literal(armor.getHoverName().getString() + " lined with " + kind.title + " (+" + fmt(kind.warmth) + "°C in the cold)").withStyle(ChatFormatting.AQUA), true);
                return InteractionResult.CONSUME;
            }
            p.displayClientMessage(Component.literal("Wear armor first - the fur goes on top of it (helmet, chestplate, leggings or boots).").withStyle(ChatFormatting.YELLOW), true);
            return InteractionResult.FAIL;
        }
    }

    static String fmt(float f) { return f == (int) f ? String.valueOf((int) f) : String.valueOf(f); }

    static CompoundTag tag(ItemStack s) { return s.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag(); }

    public static Kind kind(ItemStack s) { return Kind.byName(tag(s).getStringOr("Fur", "")); }

    /** Lines the armor with fur. Returns an error message, or null when it worked. */
    static String apply(ItemStack armor, Kind k) {
        Equippable eq = armor.get(DataComponents.EQUIPPABLE);
        if (eq == null || eq.assetId().isEmpty()) return "This can't take fur.";
        ResourceKey<EquipmentAsset> base = eq.assetId().get();
        String path = base.identifier().getPath();
        boolean known = base.identifier().getNamespace().equals("minecraft") && java.util.Arrays.asList(BASES).contains(path);
        if (!known) return "Fur doesn't fit on " + armor.getHoverName().getString() + ".";
        CompoundTag t = tag(armor);
        t.putString("Fur", k.name());
        t.putString("FurBase", base.identifier().toString());
        armor.set(DataComponents.CUSTOM_DATA, CustomData.of(t));
        armor.set(DataComponents.EQUIPPABLE, with(eq, ResourceKey.create(EquipmentAssets.ROOT_ID, Kiyamet.id("fur_" + k.id() + "_" + path))));
        List<Component> lore = new ArrayList<>(armor.getOrDefault(DataComponents.LORE, ItemLore.EMPTY).lines());
        lore.add(Component.literal("❄ Lined with " + k.title + " (+" + fmt(k.warmth) + "°C in the cold)").withStyle(st -> st.withItalic(false).withColor(ChatFormatting.AQUA)));
        if (!k.gift.isEmpty()) lore.add(Component.literal("❄ " + k.gift + " · strongest in " + k.season).withStyle(st -> st.withItalic(false).withColor(ChatFormatting.GOLD)));
        armor.set(DataComponents.LORE, new ItemLore(lore));
        return null;
    }

    /** Takes the fur off and gives the pelt back. */
    static boolean strip(ItemStack armor, Player p) {
        Kind k = kind(armor);
        if (k == null) return false;
        CompoundTag t = tag(armor);
        String base = t.getStringOr("FurBase", "minecraft:iron");
        t.remove("Fur"); t.remove("FurBase");
        if (t.isEmpty()) armor.remove(DataComponents.CUSTOM_DATA); else armor.set(DataComponents.CUSTOM_DATA, CustomData.of(t));
        Equippable eq = armor.get(DataComponents.EQUIPPABLE);
        if (eq != null) armor.set(DataComponents.EQUIPPABLE, with(eq, ResourceKey.create(EquipmentAssets.ROOT_ID, net.minecraft.resources.Identifier.parse(base))));
        List<Component> lore = new ArrayList<>();
        for (Component c : armor.getOrDefault(DataComponents.LORE, ItemLore.EMPTY).lines()) if (!c.getString().startsWith("❄")) lore.add(c);
        if (lore.isEmpty()) armor.remove(DataComponents.LORE); else armor.set(DataComponents.LORE, new ItemLore(lore));
        ItemStack pelt = new ItemStack(com.kiyamet.registry.ModItems.get(k.item));
        if (!p.getInventory().add(pelt)) p.drop(pelt, false);
        return true;
    }

    static Equippable with(Equippable e, ResourceKey<EquipmentAsset> asset) {
        return new Equippable(e.slot(), e.equipSound(), Optional.of(asset), e.cameraOverlay(), e.allowedEntities(), e.dispensable(), e.swappable(),
                e.damageOnHurt(), e.equipOnInteract(), e.canBeSheared(), e.shearingSound());
    }

    /** Extra warmth from fur-lined armor (used by Seasons). */
    public static float warmth(LivingEntity p) {
        float w = 0;
        for (EquipmentSlot es : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            Kind k = kind(p.getItemBySlot(es));
            if (k != null) w += k.warmth * (es == EquipmentSlot.CHEST ? 1.25f : 1f);
        }
        return w;
    }

    /** pieces of one kind of fur worn */
    public static int pieces(LivingEntity p, Kind k) {
        int n = 0;
        for (EquipmentSlot es : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) if (kind(p.getItemBySlot(es)) == k) n++;
        return n;
    }

    static boolean season(ServerLevel l, String name) { return com.kiyamet.season.Seasons.season(l).name().equalsIgnoreCase(name); }

    /** 2.5: thirst drain multiplier from furs (elephant and whale) */
    public static float thirst(LivingEntity p) {
        float m = 1f - 0.1f * pieces(p, Kind.ELEPHANT) - 0.05f * pieces(p, Kind.WHALE);
        if (p.level() instanceof ServerLevel l && season(l, "Summer")) m -= 0.05f * pieces(p, Kind.ELEPHANT);
        return Math.max(0.4f, m);
    }

    /** 2.5: heat from fur in hot weather - elephant hide cools you instead */
    public static float summerHeat(LivingEntity p) {
        int other = pieces(p) - pieces(p, Kind.ELEPHANT);
        return other * 2.5f - pieces(p, Kind.ELEPHANT) * 2f;
    }

    static void gifts(ServerPlayer p) {
        ServerLevel l = (ServerLevel) p.level();
        int el = pieces(p, Kind.ELEPHANT), ma = pieces(p, Kind.MAMMOTH), sh = pieces(p, Kind.SHARK), ws = pieces(p, Kind.WALKER_SHARK), wh = pieces(p, Kind.WHALE);
        if (el + ma + sh + ws + wh == 0) return;
        if (ma >= 2) p.setTicksFrozen(0);
        if (ma >= 4 && season(l, "Winter")) p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.RESISTANCE, 60, 0, true, false, true));
        if (el >= 4 && season(l, "Summer")) p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE, 60, 0, true, false, true));
        if (p.isInWater()) {
            if (sh >= 2) p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DOLPHINS_GRACE, 60, season(l, "Spring") ? 1 : 0, true, false, true));
            if (sh >= 3 || wh >= 3) p.setAirSupply(Math.min(p.getMaxAirSupply(), p.getAirSupply() + (sh >= 3 ? 30 : 20)));
            if (wh >= 4) p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.WATER_BREATHING, 60, 0, true, false, true));
        }
        if (sh >= 4 && com.kiyamet.season.Disasters.active(l.getServer().overworld()) == com.kiyamet.season.Disasters.Kind.FLOOD)
            p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.SPEED, 60, 1, true, false, true));
        if (wh >= 2) {
            var kb = p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE);
            var id = Kiyamet.id("whale_steady");
            boolean storm = com.kiyamet.season.Disasters.active(l.getServer().overworld()) == com.kiyamet.season.Disasters.Kind.TEMPEST || season(l, "Autumn");
            if (kb != null && !kb.hasModifier(id)) kb.addTransientModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(id, storm ? 0.6 : 0.3, net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE));
        }
        if (ws >= 2) {
            // walkers near you forget you, unless you hit them
            float chance = 0.12f * ws + (season(l, "Autumn") ? 0.15f : 0f);
            for (net.minecraft.world.entity.Mob m : l.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, p.getBoundingBox().inflate(12),
                    m -> m instanceof net.minecraft.world.entity.monster.Enemy && m.getTarget() == p && m.getLastHurtByMob() != p))
                if (l.random.nextFloat() < chance) m.setTarget(null);
        }
    }

    public static int pieces(LivingEntity p) {
        int n = 0;
        for (EquipmentSlot es : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) if (kind(p.getItemBySlot(es)) != null) n++;
        return n;
    }

    public static void init() {
        // shears: sneak + right-click takes all fur off your armor
        UseItemCallback.EVENT.register((player, level, hand) -> {
            ItemStack s = player.getItemInHand(hand);
            if (level.isClientSide() || !s.is(Items.SHEARS) || !player.isShiftKeyDown()) return InteractionResult.PASS;
            boolean any = false;
            for (EquipmentSlot es : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) any |= strip(player.getItemBySlot(es), player);
            if (!any) return InteractionResult.PASS;
            level.playSound(null, player.blockPosition(), SoundEvents.SHEEP_SHEAR, SoundSource.PLAYERS, 1f, 1f);
            ((ServerPlayer) player).displayClientMessage(Component.literal("You took the fur off your armor.").withStyle(ChatFormatting.GRAY), true);
            return InteractionResult.SUCCESS;
        });
        // 2.5: the gifts of the new furs, once a second
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTickCount() % 20 != 9) return;
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                var kb = p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE);
                if (kb != null) kb.removeModifier(Kiyamet.id("whale_steady"));
                if (p.isAlive()) gifts(p);
            }
        });
        // 2.5: shear a tamed mammoth for its wool, once every two days - no need to kill it
        net.fabricmc.fabric.api.event.player.UseEntityCallback.EVENT.register((player, level, hand, ent, hit) -> {
            if (!(ent instanceof com.kiyamet.sea.Mammoth m) || !m.isTamed() || !(level instanceof ServerLevel sl) || !player.getItemInHand(hand).is(Items.SHEARS)) return InteractionResult.PASS;
            long day = sl.getDayTime() / 24000L;
            String tag = m.getTags().stream().filter(t -> t.startsWith("wool_day_")).findFirst().orElse(null);
            if (tag != null && day - Long.parseLong(tag.substring(9)) < 2) { player.displayClientMessage(Component.literal("Its wool hasn't grown back yet.").withStyle(ChatFormatting.GRAY), true); return InteractionResult.FAIL; }
            if (tag != null) m.removeTag(tag);
            m.addTag("wool_day_" + day);
            m.spawnAtLocation(sl, new ItemStack(com.kiyamet.registry.ModItems.get("mammoth_wool"), 1 + sl.random.nextInt(2)));
            sl.playSound(null, m.blockPosition(), SoundEvents.SHEEP_SHEAR, SoundSource.NEUTRAL, 1f, 0.7f);
            player.getItemInHand(hand).hurtAndBreak(1, player, hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
            if (player instanceof ServerPlayer sp) com.kiyamet.skill.SkillManager.addXp(sp, com.kiyamet.skill.Skill.FARMING, 60);
            return InteractionResult.SUCCESS;
        });
        // 2.5: hides from the new animals
        ServerLivingEntityEvents.AFTER_DEATH.register((e, src) -> {
            if (!(e.level() instanceof ServerLevel level)) return;
            String item = null; int n = 1; float chance = 0.75f;
            if (e instanceof com.kiyamet.sea.Mammoth) { item = "mammoth_wool"; n = 2 + level.random.nextInt(2); chance = 1f; }
            else if (e instanceof com.kiyamet.sea.SeaAnimal sa) switch (sa.kind) {
                case SHARK -> item = "shark_skin";
                case ZOMBIE_SHARK -> { item = "walker_shark_hide"; chance = 0.6f; }
                case WHALE -> { item = "whale_hide"; n = 3; chance = 1f; }
                default -> {}
            }
            if (item != null && level.random.nextFloat() < chance) e.spawnAtLocation(level, new ItemStack(com.kiyamet.registry.ModItems.get(item), n));
        });
        // pelts from animals
        ServerLivingEntityEvents.AFTER_DEATH.register((e, src) -> {
            if (!(e.level() instanceof ServerLevel level) || !(src.getEntity() instanceof Player)) return;
            EntityType<?> t = e.getType();
            Kind k = t == EntityType.WOLF ? Kind.WOLF : t == EntityType.FOX ? Kind.FOX : t == EntityType.POLAR_BEAR ? Kind.POLAR : t == EntityType.SHEEP ? Kind.SHEEP : null;
            if (k == null) return;
            float chance = k == Kind.SHEEP ? 0.35f : 0.75f;
            if (level.random.nextFloat() < chance) e.spawnAtLocation(level, new ItemStack(com.kiyamet.registry.ModItems.get(k.item), k == Kind.POLAR ? 2 : 1));
        });
    }

    private Fur() {}
}
