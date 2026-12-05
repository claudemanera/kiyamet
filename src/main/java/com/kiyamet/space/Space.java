package com.kiyamet.space;

import com.kiyamet.Kiyamet;
import com.mojang.math.Transformation;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Brightness;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.*;

/**
 * TWD 2.5: the Moon and the space between. Low gravity on the Moon, no air (see {@link SpaceSuit}),
 * and the Earth hanging huge in the black sky.
 */
public final class Space {
    public static final ResourceKey<Level> MOON = ResourceKey.create(Registries.DIMENSION, Kiyamet.id("moon"));
    public static final ResourceKey<Level> ORBIT = ResourceKey.create(Registries.DIMENSION, Kiyamet.id("orbit"));

    static final AttributeModifier GRAVITY = new AttributeModifier(Kiyamet.id("moon_gravity"), -0.7, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    static final AttributeModifier SAFE_FALL = new AttributeModifier(Kiyamet.id("moon_safe_fall"), 9, AttributeModifier.Operation.ADD_VALUE);
    static final AttributeModifier FALL_DMG = new AttributeModifier(Kiyamet.id("moon_fall"), -0.6, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);

    public static boolean airless(Level l) { return l.dimension() == MOON || l.dimension() == ORBIT; }
    public static boolean onMoon(Entity e) { return e.level().dimension() == MOON; }

    /** the sprites in the sky, one per player: the Earth seen from the Moon */
    static final Map<UUID, Display.ItemDisplay> EARTH = new HashMap<>();

    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            int t = server.getTickCount();
            ServerLevel moon = server.getLevel(MOON);
            if (moon != null && t % 20 == 3) for (Entity e : moon.getAllEntities()) if (e instanceof LivingEntity le) lowGravity(le, true);
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                if (t % 20 == 3 && !onMoon(p)) lowGravity(p, false);
                earth(p);
            }
        });
    }

    static void lowGravity(LivingEntity e, boolean on) {
        mod(e.getAttribute(Attributes.GRAVITY), GRAVITY, on);
        mod(e.getAttribute(Attributes.SAFE_FALL_DISTANCE), SAFE_FALL, on);
        mod(e.getAttribute(Attributes.FALL_DAMAGE_MULTIPLIER), FALL_DMG, on);
    }

    static void mod(AttributeInstance a, AttributeModifier m, boolean on) {
        if (a == null) return;
        boolean has = a.hasModifier(m.id());
        if (on && !has) a.addTransientModifier(m);
        else if (!on && has) a.removeModifier(m.id());
    }

    /** a huge flat picture that always faces you, far away in the sky */
    public static Display.ItemDisplay sprite(ServerLevel l, String item, float scale, double x, double y, double z) {
        Display.ItemDisplay d = new Display.ItemDisplay(EntityType.ITEM_DISPLAY, l);
        d.setItemStack(new ItemStack(com.kiyamet.registry.ModItems.get(item)));
        d.setItemTransform(ItemDisplayContext.FIXED);
        d.setBillboardConstraints(Display.BillboardConstraints.CENTER);
        d.setBrightnessOverride(new Brightness(15, 15));
        d.setViewRange(16f);
        d.setPosRotInterpolationDuration(5);
        d.setTransformationInterpolationDuration(20);
        scale(d, scale);
        d.setPos(x, y, z);
        d.addTag("kiyamet_sky");
        l.addFreshEntity(d);
        return d;
    }

    public static void scale(Display.ItemDisplay d, float s) {
        d.setTransformation(new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(s, s, s), new Quaternionf()));
        d.setTransformationInterpolationDelay(0);
    }

    static void earth(ServerPlayer p) {
        Display.ItemDisplay d = EARTH.get(p.getUUID());
        boolean want = onMoon(p) && p.isAlive();
        if (d != null && (!want || d.isRemoved() || d.level() != p.level())) { d.discard(); EARTH.remove(p.getUUID()); d = null; }
        if (!want) return;
        // the Earth stands still in the Moon's sky: high in the north-east, about 110 blocks away
        double x = p.getX() + 60, y = p.getY() + 82, z = p.getZ() - 60;
        if (d == null) { EARTH.put(p.getUUID(), sprite((ServerLevel) p.level(), "earth_sprite", 44f, x, y, z)); return; }
        if (p.tickCount % 5 == 0) d.teleportTo(x, y, z);
    }

    /** clear stray sky sprites after a restart */
    public static void cleanup(ServerLevel l) {
        for (Entity e : l.getAllEntities()) if (e.getTags().contains("kiyamet_sky") && !EARTH.containsValue(e) && !Voyage.owns(e)) e.discard();
    }

    private Space() {}
}
