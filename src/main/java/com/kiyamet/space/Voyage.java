package com.kiyamet.space;

import com.kiyamet.npc.HumanEntity;
import com.kiyamet.registry.ModBlocks;
import com.kiyamet.skill.Skill;
import com.kiyamet.skill.SkillManager;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/**
 * TWD 2.5: the ten days between the Earth and the Moon, inside the capsule. One day passes in about a minute.
 * Through the window the Earth shrinks and the Moon grows. Things go wrong on the way: meteors punch holes in the
 * hull, oxygen lines leak, the engine fails, solar storms hit. Fix them - or your Rocket Engineer will, slower.
 */
public final class Voyage {
    public static final int DAYS = 10, DAY = 1200;
    enum Trouble { NONE, METEOR, LEAK, ENGINE, STORM }

    static final class Trip {
        final int slot; final boolean toMoon; final int tier; final BlockPos home; final ServerLevel from;
        final Set<UUID> crew = new HashSet<>(); final List<UUID> companions = new ArrayList<>();
        int ticks, day; Trouble trouble = Trouble.NONE; int troubleTicks; BlockPos breach; boolean stalled;
        Display.ItemDisplay earth, moon; final ServerBossEvent bar = new ServerBossEvent(Component.empty(), BossEvent.BossBarColor.WHITE, BossEvent.BossBarOverlay.NOTCHED_10);
        Trip(int slot, boolean toMoon, int tier, BlockPos home, ServerLevel from) { this.slot = slot; this.toMoon = toMoon; this.tier = tier; this.home = home; this.from = from; }
        BlockPos base() { return new BlockPos(slot * 256, 100, 0); }
    }

    static final List<Trip> TRIPS = new ArrayList<>();
    static int nextSlot = 0;

    public static boolean owns(Entity e) { for (Trip t : TRIPS) if (e == t.earth || e == t.moon) return true; return false; }

    /** everyone who rode the rocket goes into the capsule */
    public static void start(ServerLevel from, List<Entity> riders, boolean toMoon, int tier, BlockPos home) {
        ServerLevel orbit = from.getServer().getLevel(Space.ORBIT);
        if (orbit == null) return;
        Trip t = new Trip(nextSlot++, toMoon, tier, home, from);
        build(orbit, t.base());
        BlockPos b = t.base();
        int i = 0;
        for (Entity e : riders) {
            Vec3 at = new Vec3(b.getX() + 0.5 + (i % 3) - 1, b.getY() + 1, b.getZ() + 1.5 + (i / 3));
            Entity moved = e.teleport(new TeleportTransition(orbit, at, Vec3.ZERO, 180f, 0f, TeleportTransition.DO_NOTHING));
            if (moved instanceof ServerPlayer p) {
                t.crew.add(p.getUUID()); t.bar.addPlayer(p);
                p.addTag(toMoon ? "twd_voyage_moon" : "twd_voyage_home");
                p.connection.send(new ClientboundSetTitleTextPacket(Component.literal(toMoon ? "TO THE MOON" : "HOMEWARD").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD)));
                p.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal("10 days · 384,400 km").withStyle(ChatFormatting.GRAY)));
            } else if (moved != null) t.companions.add(moved.getUUID());
            i++;
        }
        // the view through the window: the Earth behind us and the Moon ahead
        t.earth = Space.sprite(orbit, "earth_sprite", toMoon ? 70f : 5f, b.getX() - 30, b.getY() + 8, b.getZ() - 70);
        t.moon = Space.sprite(orbit, "moon_sprite", toMoon ? 5f : 70f, b.getX() + 30, b.getY() + 6, b.getZ() - 70);
        TRIPS.add(t);
        say(orbit, t, "Engineer: Orbit reached. Engines steady. Ten days to go - eat, sleep, and keep an eye on the panels.", ChatFormatting.LIGHT_PURPLE);
    }

    // ---------------------------------------------------------------- the capsule
    static void build(ServerLevel l, BlockPos b) {
        l.getChunk(b); l.getChunk(b.offset(0, 0, 8));
        BlockState wall = ModBlocks.CAPSULE_WALL.defaultBlockState(), win = ModBlocks.CAPSULE_WINDOW.defaultBlockState(),
                light = ModBlocks.CAPSULE_LIGHT.defaultBlockState(), panel = ModBlocks.CAPSULE_PANEL.defaultBlockState();
        // inside: x -3..3, y 1..4, z 0..8 ; the window wall is z = -1 (looking north into space)
        for (int x = -4; x <= 4; x++) for (int y = 0; y <= 5; y++) for (int z = -1; z <= 9; z++) {
            boolean shell = x == -4 || x == 4 || y == 0 || y == 5 || z == -1 || z == 9;
            BlockPos p = b.offset(x, y, z);
            if (!shell) { l.setBlock(p, Blocks.AIR.defaultBlockState(), 3); continue; }
            BlockState s = wall;
            if (z == -1 && y >= 2 && y <= 4 && Math.abs(x) <= 3) s = win;                          // the big window
            if ((x == -4 || x == 4) && y == 3 && (z == 2 || z == 5)) s = win;                        // portholes
            if (y == 5 && (z == 2 || z == 6) && (x == -2 || x == 2)) s = light;
            l.setBlock(p, s, 3);
        }
        // the cockpit: panels under the window and seats facing it
        for (int x = -3; x <= 3; x++) l.setBlock(b.offset(x, 1, 0), panel, 3);
        for (int x : new int[]{-2, 0, 2}) l.setBlock(b.offset(x, 1, 2), Blocks.QUARTZ_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.SOUTH), 3);
        // the shielded bunk room at the back (lead-grey walls): shelter here from solar storms
        for (int x = -3; x <= 3; x++) for (int y = 1; y <= 4; y++) if (Math.abs(x) >= 2 || y == 4) l.setBlock(b.offset(x, y, 6), Blocks.POLISHED_DEEPSLATE.defaultBlockState(), 3);
        l.setBlock(b.offset(-3, 1, 8), Blocks.WHITE_BED.defaultBlockState().setValue(net.minecraft.world.level.block.BedBlock.FACING, Direction.WEST)
                .setValue(net.minecraft.world.level.block.BedBlock.PART, net.minecraft.world.level.block.state.properties.BedPart.HEAD), 3);
        l.setBlock(b.offset(-2, 1, 8), Blocks.WHITE_BED.defaultBlockState().setValue(net.minecraft.world.level.block.BedBlock.FACING, Direction.WEST)
                .setValue(net.minecraft.world.level.block.BedBlock.PART, net.minecraft.world.level.block.state.properties.BedPart.FOOT), 3);
        l.setBlock(b.offset(3, 1, 8), Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.WEST), 3);
        if (l.getBlockEntity(b.offset(3, 1, 8)) instanceof ChestBlockEntity c) {
            c.setItem(0, new ItemStack(Items.COOKED_BEEF, 16)); c.setItem(1, new ItemStack(Items.BREAD, 16)); c.setItem(2, new ItemStack(Items.POTION, 6));
            c.setItem(3, new ItemStack(com.kiyamet.registry.ModItems.get("metal_plate"), 6)); c.setItem(4, new ItemStack(com.kiyamet.registry.ModItems.get("medkit"), 2));
            c.setItem(5, new ItemStack(com.kiyamet.registry.ModItems.get("oxygen_tank"), 2));
        }
        l.setBlock(b.offset(3, 1, 7), Blocks.BARREL.defaultBlockState(), 3);
        l.setBlock(b.offset(0, 4, 8), Blocks.SEA_LANTERN.defaultBlockState(), 3);
    }

    static void clear(ServerLevel l, BlockPos b) {
        for (int x = -4; x <= 4; x++) for (int y = 0; y <= 5; y++) for (int z = -1; z <= 9; z++) {
            BlockPos p = b.offset(x, y, z);
            if (l.getBlockEntity(p) instanceof ChestBlockEntity c) c.clearContent();
            l.setBlock(p, Blocks.AIR.defaultBlockState(), 2 | 16);
        }
    }

    // ---------------------------------------------------------------- the days
    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            ServerLevel orbit = server.getLevel(Space.ORBIT);
            if (orbit == null) return;
            for (Iterator<Trip> it = TRIPS.iterator(); it.hasNext(); ) {
                Trip t = it.next();
                if (tick(server, orbit, t)) { it.remove(); }
            }
            // stranded after a restart: anyone in orbit without a trip arrives right away
            if (server.getTickCount() % 100 == 50) for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                if (p.level() != orbit) continue;
                boolean inTrip = false;
                for (Trip t : TRIPS) inTrip |= t.crew.contains(p.getUUID());
                if (!inTrip) arrive(server, p, !p.getTags().contains("twd_voyage_home"), null);
            }
        });
        // fixing things: the panels, the hull breach
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            if (!(player instanceof ServerPlayer p) || level.dimension() != Space.ORBIT || hand != net.minecraft.world.InteractionHand.MAIN_HAND) return InteractionResult.PASS;
            Trip t = tripOf(p);
            if (t == null) return InteractionResult.PASS;
            BlockState s = level.getBlockState(hit.getBlockPos());
            if (s.is(ModBlocks.HULL_BREACH) && t.trouble == Trouble.METEOR) {
                ItemStack h = p.getMainHandItem();
                if (!h.is(com.kiyamet.registry.ModItems.get("metal_plate")) && !h.is(Items.IRON_INGOT) && !h.is(Items.IRON_BLOCK)) {
                    p.displayClientMessage(Component.literal("Patch the hole with a Metal Plate or an iron ingot!").withStyle(ChatFormatting.RED), true);
                    return InteractionResult.FAIL;
                }
                if (!p.isCreative()) h.shrink(1);
                fixed((ServerLevel) level, t, p);
                return InteractionResult.SUCCESS;
            }
            if (s.is(ModBlocks.CAPSULE_PANEL) && (t.trouble == Trouble.LEAK || t.trouble == Trouble.ENGINE)) {
                if (t.trouble == Trouble.ENGINE && SkillManager.get(p).level(Skill.ENGINEERING) < 700) {
                    p.displayClientMessage(Component.literal("This needs Engineering 700. Your engineer is on it.").withStyle(ChatFormatting.YELLOW), true);
                    return InteractionResult.FAIL;
                }
                fixed((ServerLevel) level, t, p);
                return InteractionResult.SUCCESS;
            }
            return InteractionResult.PASS;
        });
    }

    static Trip tripOf(ServerPlayer p) { for (Trip t : TRIPS) if (t.crew.contains(p.getUUID())) return t; return null; }

    static List<ServerPlayer> crew(MinecraftServer s, Trip t) {
        List<ServerPlayer> l = new ArrayList<>();
        for (UUID u : t.crew) { ServerPlayer p = s.getPlayerList().getPlayer(u); if (p != null && p.level().dimension() == Space.ORBIT) l.add(p); }
        return l;
    }

    static void say(ServerLevel l, Trip t, String msg, ChatFormatting c) {
        for (ServerPlayer p : crew(l.getServer(), t)) p.sendSystemMessage(Component.literal(msg).withStyle(c));
    }

    /** returns true when the trip is over */
    static boolean tick(MinecraftServer server, ServerLevel orbit, Trip t) {
        List<ServerPlayer> crew = crew(server, t);
        if (crew.isEmpty()) { finish(server, orbit, t); return true; }
        BlockPos b = t.base();
        if (t.trouble != Trouble.NONE) trouble(orbit, t, crew);
        if (!t.stalled) t.ticks++;
        int day = Math.min(DAYS, t.ticks / DAY + 1);
        float f = Math.min(1f, t.ticks / (float) (DAYS * DAY));
        if (t.ticks % 20 == 0) {
            double km = t.toMoon ? 384400 * (1 - f) : 384400 * (1 - f);
            t.bar.setProgress(f);
            t.bar.setName(Component.literal("Day " + day + " / " + DAYS + "  ·  " + String.format("%,d", (long) km) + " km to the " + (t.toMoon ? "Moon" : "Earth")
                    + (t.stalled ? "  ·  ENGINE DOWN" : t.trouble != Trouble.NONE ? "  ·  ⚠ " + t.trouble.name() : "")));
            t.bar.setColor(t.trouble != Trouble.NONE ? BossEvent.BossBarColor.RED : BossEvent.BossBarColor.WHITE);
            // the view changes
            float near = 5 + 65 * f, far = 70 - 65 * f;
            if (t.earth != null && !t.earth.isRemoved()) Space.scale(t.earth, t.toMoon ? far : near);
            if (t.moon != null && !t.moon.isRemoved()) Space.scale(t.moon, t.toMoon ? near : far);
            for (ServerPlayer p : crew) { p.setAirSupply(p.getMaxAirSupply()); p.getFoodData().setSaturation(Math.max(p.getFoodData().getSaturationLevel(), 1f)); }
        }
        if (day != t.day) {
            t.day = day;
            if (day > 1) newDay(orbit, t, crew, day);
        }
        if (t.ticks >= DAYS * DAY && t.trouble == Trouble.NONE) {
            for (ServerPlayer p : crew) arrive(server, p, t.toMoon, t);
            finish(server, orbit, t);
            return true;
        }
        if (t.ticks % 200 == 0) orbit.playSound(null, b.offset(0, 2, 4), SoundEvents.BEACON_AMBIENT, SoundSource.AMBIENT, 0.6f, 0.6f);
        return false;
    }

    static final String[] CALM = {
            "Engineer: The Earth looks so quiet from up here. You'd never know.",
            "Engineer: Burn check done. We're right on course.",
            "Engineer: Get some sleep in the bunk. I'll keep watch.",
            "Engineer: Halfway. No turning back now.",
            "Engineer: I used to dream of this, before the dead came. Funny how it worked out.",
            "Engineer: Moon's getting bigger. See the dark patches? Old lava seas.",
            "Engineer: Almost there. Suits on before we land - there's no air down there."};

    static void newDay(ServerLevel orbit, Trip t, List<ServerPlayer> crew, int day) {
        for (ServerPlayer p : crew) {
            p.connection.send(new ClientboundSetTitleTextPacket(Component.literal("DAY " + day).withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD)));
            p.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal(day == DAYS ? "Final approach" : (DAYS - day + 1) + " days to go").withStyle(ChatFormatting.GRAY)));
            SkillManager.addXp(p, Skill.EXPLORATION, 120);
        }
        float chance = t.tier >= 3 ? 0.3f : 0.55f;
        Random r = new Random(orbit.getGameTime() ^ t.slot);
        if (day < DAYS && r.nextFloat() < chance) {
            Trouble k = Trouble.values()[1 + r.nextInt(4)];
            startTrouble(orbit, t, k);
        } else say(orbit, t, CALM[Math.min(CALM.length - 1, Math.max(0, day - 2) * CALM.length / DAYS)], ChatFormatting.LIGHT_PURPLE);
    }

    static void startTrouble(ServerLevel l, Trip t, Trouble k) {
        t.trouble = k; t.troubleTicks = 0;
        BlockPos b = t.base();
        switch (k) {
            case METEOR -> {
                Random r = new Random();
                t.breach = b.offset(r.nextBoolean() ? -4 : 4, 2 + r.nextInt(2), 1 + r.nextInt(7));
                l.setBlock(t.breach, ModBlocks.HULL_BREACH.defaultBlockState(), 3);
                l.playSound(null, t.breach, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 2f, 0.8f);
                say(l, t, "⚠ METEOR STRIKE! The hull is breached - patch the hole with a Metal Plate or iron! The air is going!", ChatFormatting.RED);
            }
            case LEAK -> say(l, t, "⚠ An oxygen line is leaking! Turn the valve on a control panel (right-click it)!", ChatFormatting.GOLD);
            case ENGINE -> { t.stalled = true; say(l, t, "⚠ ENGINE FAILURE! We're drifting. Engineering 700 can fix it at the panel - or wait for the engineer.", ChatFormatting.RED); }
            case STORM -> say(l, t, "⚠ SOLAR STORM in 20 seconds! Get into the shielded bunk room at the back!", ChatFormatting.YELLOW);
        }
    }

    static void trouble(ServerLevel l, Trip t, List<ServerPlayer> crew) {
        t.troubleTicks++;
        BlockPos b = t.base();
        switch (t.trouble) {
            case METEOR -> {
                if (t.breach != null && t.troubleTicks % 4 == 0) l.sendParticles(ParticleTypes.CLOUD, t.breach.getX() + 0.5, t.breach.getY() + 0.5, t.breach.getZ() + 0.5, 6, 0.3, 0.3, 0.3, 0.15);
                if (t.troubleTicks % 20 == 0) l.playSound(null, t.breach, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 1f, 0.6f);
                for (ServerPlayer p : crew) if (!SpaceSuit.fullSuit(p)) { p.setAirSupply(Math.max(-20, p.getAirSupply() - 6)); if (p.getAirSupply() <= -20 && t.troubleTicks % 20 == 0) p.hurtServer(l, p.damageSources().drown(), 2f); }
                if (t.troubleTicks > 1800) fixed(l, t, null);
            }
            case LEAK -> {
                if (t.troubleTicks % 6 == 0) l.sendParticles(ParticleTypes.CLOUD, b.getX() + 0.5, b.getY() + 2, b.getZ() + 1, 4, 3, 0.2, 0.2, 0.08);
                if (t.troubleTicks > 600 && t.troubleTicks % 40 == 0) for (ServerPlayer p : crew) p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 0));
                if (t.troubleTicks > 1400) fixed(l, t, null);
            }
            case ENGINE -> { if (t.troubleTicks > 800) fixed(l, t, null); }
            case STORM -> {
                if (t.troubleTicks > 400 && t.troubleTicks < 1000) {
                    if (t.troubleTicks % 30 == 0) for (ServerPlayer p : crew) {
                        boolean safe = p.getZ() >= b.getZ() + 6.9;
                        if (!safe) { p.hurtServer(l, l.damageSources().magic(), 2f); p.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 100, 0)); p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 400, 0)); }
                    }
                    if (t.troubleTicks % 10 == 0) l.sendParticles(ParticleTypes.ELECTRIC_SPARK, b.getX() + 0.5, b.getY() + 3, b.getZ() + 3, 20, 3, 1, 2, 0.2);
                }
                if (t.troubleTicks == 400) say(l, t, "⚠ The storm hits!", ChatFormatting.RED);
                if (t.troubleTicks >= 1000) { say(l, t, "Engineer: Storm's passed. Everyone still in one piece?", ChatFormatting.LIGHT_PURPLE); t.trouble = Trouble.NONE; for (ServerPlayer p : crew) SkillManager.addXp(p, Skill.SURVIVAL, 300); }
            }
            default -> {}
        }
    }

    static void fixed(ServerLevel l, Trip t, ServerPlayer by) {
        if (t.trouble == Trouble.METEOR && t.breach != null) { l.setBlock(t.breach, ModBlocks.CAPSULE_WALL.defaultBlockState(), 3); t.breach = null; }
        if (t.trouble == Trouble.ENGINE) t.stalled = false;
        l.playSound(null, t.base().offset(0, 2, 3), SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.8f, 1.2f);
        say(l, t, by != null ? "✔ " + by.getName().getString() + " fixed it. Good work." : "✔ Engineer: Got it fixed. That was close.", ChatFormatting.GREEN);
        if (by != null) { SkillManager.addXp(by, Skill.ENGINEERING, 400); SkillManager.addXp(by, Skill.SURVIVAL, 150); }
        t.trouble = Trouble.NONE;
    }

    static void finish(MinecraftServer server, ServerLevel orbit, Trip t) {
        t.bar.removeAllPlayers();
        if (t.earth != null) t.earth.discard();
        if (t.moon != null) t.moon.discard();
        // the companions come along
        for (UUID u : t.companions) {
            Entity e = orbit.getEntity(u);
            ServerPlayer lead = null;
            for (UUID c : t.crew) { lead = server.getPlayerList().getPlayer(c); if (lead != null) break; }
            if (e != null && lead != null) e.teleport(new TeleportTransition((ServerLevel) lead.level(), lead.position().add(1, 0, 1), Vec3.ZERO, lead.getYRot(), 0, TeleportTransition.DO_NOTHING));
        }
        clear(orbit, t.base());
    }

    // ---------------------------------------------------------------- arrival
    static void arrive(MinecraftServer server, ServerPlayer p, boolean toMoon, Trip t) {
        p.removeTag("twd_voyage_moon"); p.removeTag("twd_voyage_home");
        if (toMoon) {
            ServerLevel moon = server.getLevel(Space.MOON);
            if (moon == null) return;
            BlockPos site = landing(moon, t);
            p.teleport(new TeleportTransition(moon, Vec3.atBottomCenterOf(site.offset(2, 0, 0)), Vec3.ZERO, 0, 0, TeleportTransition.DO_NOTHING));
            p.connection.send(new ClientboundSetTitleTextPacket(Component.literal("THE MOON").withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD)));
            p.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal("One small step...").withStyle(ChatFormatting.GRAY)));
            if (!p.getTags().contains("twd_moon_first")) {
                p.addTag("twd_moon_first");
                SkillManager.addXp(p, Skill.EXPLORATION, 5000);
                p.sendSystemMessage(Component.literal("✦ You walked on the Moon. The lander waits here: fill it with 4 Helium Fuel Cells to fly home. Helium glows blue in the Moon rock.").withStyle(ChatFormatting.GOLD));
            }
        } else {
            ServerLevel home = server.overworld();
            BlockPos to = t != null && t.from.dimension() == Level.OVERWORLD ? t.home : null;
            if (to == null) {
                var rd = p.getRespawnConfig();
                to = rd != null ? rd.respawnData().pos() : home.getRespawnData().pos();
            }
            int y = home.getHeight(Heightmap.Types.MOTION_BLOCKING, to.getX(), to.getZ());
            p.teleport(new TeleportTransition(home, new Vec3(to.getX() + 0.5, y + 60, to.getZ() + 0.5), Vec3.ZERO, p.getYRot(), 0, TeleportTransition.DO_NOTHING));
            p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 400, 0));
            p.connection.send(new ClientboundSetTitleTextPacket(Component.literal("HOME").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD)));
            p.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal("Parachutes out").withStyle(ChatFormatting.GRAY)));
            SkillManager.addXp(p, Skill.EXPLORATION, 1500);
        }
        // ten days really passed (only when everyone online flew)
        if (t != null && server.getPlayerList().getPlayers().stream().allMatch(q -> t.crew.contains(q.getUUID())) && p.getUUID().equals(t.crew.iterator().next()))
            for (ServerLevel l : server.getAllLevels()) if (l.dimension() == Level.OVERWORLD) l.setDayTime(l.getDayTime() + (long) DAYS * 24000L);
    }

    /** where the lander comes down: near the middle of the Moon's near side */
    static BlockPos landing(ServerLevel moon, Trip t) {
        Random r = new Random(t != null ? t.slot * 7919L + moon.getGameTime() / 24000 : 1);
        int x = r.nextInt(400) - 200, z = r.nextInt(400) - 200;
        moon.getChunk(x >> 4, z >> 4);
        int y = moon.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
        BlockPos at = new BlockPos(x, Math.max(y, 40), z);
        if (t != null && t.toMoon) {
            Rocket lander = ModSpace.LANDER.create(moon, EntitySpawnReason.EVENT);
            if (lander != null && moon.getEntitiesOfClass(Rocket.class, new net.minecraft.world.phys.AABB(at).inflate(20)).isEmpty()) {
                lander.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
                moon.addFreshEntity(lander);
                // an emergency oxygen generator beside it
                moon.setBlock(at.offset(-3, 0, 0), ModBlocks.OXYGEN_GENERATOR.defaultBlockState(), 3);
                moon.setBlock(at.offset(-3, -1, 0), ModBlocks.MOON_ROCK.defaultBlockState(), 3);
            }
        }
        return at;
    }

    private Voyage() {}
}
