package com.kiyamet.sea;

import com.kiyamet.Kiyamet;
import java.util.EnumMap;
import java.util.Map;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.fish.WaterAnimal;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.levelgen.Heightmap;

/** 2.4: sharks, walker sharks, whales and mammoths. */
public final class ModSea {
    public static final Map<SeaKind, EntityType<SeaAnimal>> TYPES = new EnumMap<>(SeaKind.class);
    public static final ResourceKey<EntityType<?>> MAMMOTH_KEY = ResourceKey.create(Registries.ENTITY_TYPE, Kiyamet.id("mammoth"));
    public static final EntityType<Mammoth> MAMMOTH;

    static {
        for (SeaKind k : SeaKind.values()) {
            ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, Kiyamet.id(k.id));
            EntityType<SeaAnimal> t = EntityType.Builder.<SeaAnimal>of((type, l) -> new SeaAnimal(type, l, k), MobCategory.WATER_CREATURE)
                    .sized(k.width, k.height).clientTrackingRange(k == SeaKind.WHALE ? 16 : 10).build(key);
            TYPES.put(k, Registry.register(BuiltInRegistries.ENTITY_TYPE, key, t));
        }
        MAMMOTH = Registry.register(BuiltInRegistries.ENTITY_TYPE, MAMMOTH_KEY,
                EntityType.Builder.<Mammoth>of(Mammoth::new, MobCategory.CREATURE).sized(2.8f, 3.4f).eyeHeight(3.0f).clientTrackingRange(12).build(MAMMOTH_KEY));
    }

    record Rising(ServerLevel level, net.minecraft.world.phys.Vec3 pos, long at) {}
    static final java.util.List<Rising> RISING = new java.util.ArrayList<>();

    public static void init() {
        TYPES.forEach((k, t) -> FabricDefaultAttributeRegistry.register(t, Mob.createMobAttributes().add(Attributes.MAX_HEALTH, k.hp).add(Attributes.ATTACK_DAMAGE, Math.max(1, k.damage))
                .add(Attributes.MOVEMENT_SPEED, k.speed).add(Attributes.FOLLOW_RANGE, 32).add(Attributes.KNOCKBACK_RESISTANCE, k == SeaKind.WHALE ? 1.0 : 0.4)));
        FabricDefaultAttributeRegistry.register(MAMMOTH, Mammoth.attributes());
        for (SeaKind k : SeaKind.values())
            SpawnPlacements.register(TYPES.get(k), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, WaterAnimal::checkSurfaceWaterAnimalSpawnRules);
        BiomeModifications.addSpawn(BiomeSelectors.tag(BiomeTags.IS_OCEAN), MobCategory.WATER_CREATURE, TYPES.get(SeaKind.SHARK), 4, 1, 2);
        BiomeModifications.addSpawn(BiomeSelectors.tag(BiomeTags.IS_OCEAN), MobCategory.WATER_CREATURE, TYPES.get(SeaKind.ZOMBIE_SHARK), 1, 1, 1);
        BiomeModifications.addSpawn(BiomeSelectors.tag(BiomeTags.IS_DEEP_OCEAN), MobCategory.WATER_CREATURE, TYPES.get(SeaKind.WHALE), 2, 1, 2);
        BiomeModifications.addSpawn(BiomeSelectors.includeByKey(Biomes.SNOWY_PLAINS, Biomes.SNOWY_TAIGA, Biomes.ICE_SPIKES, Biomes.GROVE, Biomes.SNOWY_SLOPES), MobCategory.CREATURE, MAMMOTH, 2, 1, 2);
        // a dead shark rises again as a walker shark
        ServerLivingEntityEvents.AFTER_DEATH.register((e, src) -> {
            if (e instanceof SeaAnimal s && s.kind == SeaKind.SHARK && e.level() instanceof ServerLevel sl && !e.isOnFire())
                RISING.add(new Rising(sl, e.position(), sl.getGameTime() + 120));
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> RISING.removeIf(r -> {
            if (r.level.getGameTime() < r.at) return false;
            SeaAnimal z = TYPES.get(SeaKind.ZOMBIE_SHARK).create(r.level, EntitySpawnReason.CONVERSION);
            if (z != null) { z.snapTo(r.pos.x, r.pos.y, r.pos.z, 0, 0); r.level.addFreshEntity(z); r.level.sendParticles(net.minecraft.core.particles.ParticleTypes.SQUID_INK, r.pos.x, r.pos.y + 0.5, r.pos.z, 30, 0.6, 0.4, 0.6, 0.02); }
            return true;
        }));
    }

    private ModSea() {}
}
