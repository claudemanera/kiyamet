package com.kiyamet.space;

import com.kiyamet.Kiyamet;
import com.kiyamet.registry.ModItems;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** TWD 2.5: registers everything for the trip to the Moon. */
public final class ModSpace {
    public static EntityType<Rocket> ROCKET, LANDER;

    public static final String[] PARTS = {"rocket_engine_mk1", "rocket_engine_mk2", "rocket_engine_mk3", "fuel_tank_segment", "hull_segment", "rocket_capsule",
            "nose_cone", "landing_legs", "rocket_fuel", "helium_fuel_cell", "raw_moon_iron", "moon_iron_ingot", "helium_crystal", "moon_crystal"};

    static EntityType<Rocket> type(String id, float w, float h, boolean lander) {
        ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, Kiyamet.id(id));
        return Registry.register(BuiltInRegistries.ENTITY_TYPE, key, EntityType.Builder.<Rocket>of((t, l) -> new Rocket(t, l, lander), MobCategory.MISC)
                .sized(w, h).eyeHeight(h * 0.5f).clientTrackingRange(16).fireImmune().build(key));
    }

    public static void init() {
        ROCKET = type("rocket", 5f, 40f, false);
        LANDER = type("lunar_lander", 4f, 7f, true);
        for (EntityType<Rocket> t : java.util.List.of(ROCKET, LANDER))
            FabricDefaultAttributeRegistry.register(t, Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 500).add(Attributes.KNOCKBACK_RESISTANCE, 1.0));
        for (String p : PARTS) ModItems.custom(p, pr -> new Item(pr.rarity(p.startsWith("rocket_engine_mk3") || p.equals("moon_crystal") ? Rarity.EPIC
                : p.startsWith("rocket_engine") || p.equals("helium_crystal") ? Rarity.RARE : Rarity.COMMON).stacksTo(p.startsWith("rocket_engine") || p.equals("rocket_capsule") ? 1 : 64)));
        ModItems.custom("rocket_kit", p -> new Rocket.KitItem(p.stacksTo(1).rarity(Rarity.EPIC)));
        ModItems.custom("earth_sprite", Item::new);
        ModItems.custom("moon_sprite", Item::new);
        Registry.register(BuiltInRegistries.FEATURE, Kiyamet.id("crater"), new CraterFeature(NoneFeatureConfiguration.CODEC));
        Space.init();
        SpaceSuit.init();
        Voyage.init();
        RocketEngineer.init();
    }

    private ModSpace() {}
}
