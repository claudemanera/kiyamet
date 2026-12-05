package com.kiyamet.season;

import com.kiyamet.Kiyamet;
import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * TWD 2.4: seasonal disasters. Every season has one, and when it comes it is no joke:
 * winter - WHITEOUT: a killing blizzard, snow piles up, the cold freezes anyone outside without warm clothes or a fire;
 * spring - FLOOD: rivers burst, low ground goes under water (the water drains away when it ends);
 * summer - WILDFIRE: forests around you catch fire, ash and smoke fill the sky;
 * autumn - TEMPEST: lightning strikes all around and a gale shoves everything outdoors.
 */
public final class Disasters {
    public enum Kind {
        NONE("", "", ChatFormatting.WHITE), WHITEOUT("WHITEOUT", "A killing blizzard. Wear fur or leather, stay by a fire, stay inside.", ChatFormatting.AQUA),
        FLOOD("FLOOD", "The rivers burst. Get to high ground!", ChatFormatting.BLUE), WILDFIRE("WILDFIRE", "The forests are burning. Keep away from the trees.", ChatFormatting.GOLD),
        TEMPEST("TEMPEST", "Lightning and a gale. Get under a roof.", ChatFormatting.DARK_PURPLE);
        public final String title, hint; public final ChatFormatting fmt;
        Kind(String t, String h, ChatFormatting f) { title = t; hint = h; fmt = f; }
    }

    /** "KIND:endTick" on the overworld */
    public static final AttachmentType<String> STATE = AttachmentRegistry.create(Kiyamet.id("disaster"), b -> b.initializer(() -> "NONE:0").persistent(Codec.STRING));
    static final List<BlockPos> FLOODED = new ArrayList<>();
    static Vec3 wind = new Vec3(1, 0, 0);

    public static Kind active(ServerLevel ow) {
        String[] s = ow.getAttachedOrElse(STATE, "NONE:0").split(":");
        Kind k = Kind.valueOf(s[0]);
        return k != Kind.NONE && ow.getGameTime() < Long.parseLong(s[1]) ? k : Kind.NONE;
    }

    public static void start(MinecraftServer server, Kind k, int seconds) {
        ServerLevel ow = server.overworld();
        ow.setAttached(STATE, k.name() + ":" + (ow.getGameTime() + seconds * 20L));
        double a = ow.random.nextDouble() * Math.PI * 2; wind = new Vec3(Math.cos(a), 0, Math.sin(a));
        switch (k) {
            case WHITEOUT, FLOOD, TEMPEST -> ow.setWeatherParameters(0, seconds * 20, true, k != Kind.WHITEOUT);
            case WILDFIRE -> ow.setWeatherParameters(seconds * 20, 0, false, false);
            default -> {}
        }
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            p.connection.send(new ClientboundSetTitleTextPacket(Component.literal(k.title).withStyle(k.fmt, ChatFormatting.BOLD)));
            p.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal(k.hint).withStyle(ChatFormatting.GRAY)));
            p.sendSystemMessage(Component.literal("⚠ DISASTER: " + k.title + " - " + k.hint).withStyle(k.fmt, ChatFormatting.BOLD));
            p.level().playSound(null, p.blockPosition(), SoundEvents.ELDER_GUARDIAN_CURSE, SoundSource.AMBIENT, 0.6f, 0.6f);
        }
    }

    static void end(MinecraftServer server) {
        ServerLevel ow = server.overworld();
        Kind was = Kind.valueOf(ow.getAttachedOrElse(STATE, "NONE:0").split(":")[0]);
        ow.setAttached(STATE, "NONE:0");
        if (was != Kind.NONE) com.kiyamet.skill.Skills24.survived(server);
        // the flood drains away
        for (BlockPos p : FLOODED) if (ow.isLoaded(p) && ow.getBlockState(p).is(Blocks.WATER)) ow.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
        FLOODED.clear();
        if (was != Kind.NONE) for (ServerPlayer p : server.getPlayerList().getPlayers())
            p.sendSystemMessage(Component.literal("✔ The " + was.title.toLowerCase() + " is over.").withStyle(ChatFormatting.GREEN));
    }

    static boolean warmClothes(ServerPlayer p) {
        int n = 0;
        for (var slot : new net.minecraft.world.entity.EquipmentSlot[]{net.minecraft.world.entity.EquipmentSlot.HEAD, net.minecraft.world.entity.EquipmentSlot.CHEST,
                net.minecraft.world.entity.EquipmentSlot.LEGS, net.minecraft.world.entity.EquipmentSlot.FEET}) {
            var s = p.getItemBySlot(slot);
            if (s.is(Items.LEATHER_HELMET) || s.is(Items.LEATHER_CHESTPLATE) || s.is(Items.LEATHER_LEGGINGS) || s.is(Items.LEATHER_BOOTS)
                    || net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(s.getItem()).getPath().contains("fur") || com.kiyamet.farm.Fur.kind(s) != null) n++;
            if (com.kiyamet.farm.Fur.kind(s) == com.kiyamet.farm.Fur.Kind.MAMMOTH) return true;          // mammoth wool laughs at blizzards
        }
        return n >= 2;
    }

    static void tickPlayer(ServerLevel l, ServerPlayer p, Kind k) {
        if (p.isCreative() || p.isSpectator()) return;
        boolean outside = l.canSeeSky(p.blockPosition().above());
        var r = l.random;
        switch (k) {
            case WHITEOUT -> {
                l.sendParticles(p, ParticleTypes.SNOWFLAKE, true, false, p.getX(), p.getY() + 2, p.getZ(), 60, 6, 3, 6, 0.08);
                if (outside) {
                    p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 1, true, false));
                    if (!warmClothes(p) && !Seasons.warmNear(l, p.blockPosition(), 5)) p.setTicksFrozen(Math.min(p.getTicksRequiredToFreeze() + 60, p.getTicksFrozen() + 50));
                    p.push(wind.x * 0.04, 0, wind.z * 0.04); p.hurtMarked = true;
                }
                for (int i = 0; i < 6; i++) {                                                               // the snow piles up
                    BlockPos at = l.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, p.blockPosition().offset(r.nextInt(33) - 16, 0, r.nextInt(33) - 16));
                    BlockState st = l.getBlockState(at);
                    if (st.is(Blocks.SNOW) && st.getValue(SnowLayerBlock.LAYERS) < 4) l.setBlock(at, st.setValue(SnowLayerBlock.LAYERS, st.getValue(SnowLayerBlock.LAYERS) + 1), 3);
                    else if (st.isAir() && Blocks.SNOW.defaultBlockState().canSurvive(l, at)) l.setBlock(at, Blocks.SNOW.defaultBlockState(), 3);
                }
            }
            case FLOOD -> {
                if (outside) l.sendParticles(p, ParticleTypes.SPLASH, true, false, p.getX(), p.getY(), p.getZ(), 30, 5, 0.5, 5, 0.2);
                if (FLOODED.size() > 1500) break;
                int sea = l.getSeaLevel();
                for (int i = 0; i < 10; i++) {                                                              // low ground goes under water
                    BlockPos at = l.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, p.blockPosition().offset(r.nextInt(49) - 24, 0, r.nextInt(49) - 24));
                    if (at.getY() > sea + 3 || !l.getBlockState(at).isAir()) continue;
                    BlockState below = l.getBlockState(at.below());
                    if (!(below.is(BlockTags.DIRT) || below.is(Blocks.SAND) || below.is(Blocks.GRAVEL) || below.is(Blocks.GRASS_BLOCK) || below.is(Blocks.WATER))) continue;
                    l.setBlock(at, Blocks.WATER.defaultBlockState(), 3);
                    FLOODED.add(at.immutable());
                }
                if (p.isInWater()) { p.push(wind.x * 0.05, 0, wind.z * 0.05); p.hurtMarked = true; }   // the current drags you
            }
            case WILDFIRE -> {
                l.sendParticles(p, ParticleTypes.ASH, true, false, p.getX(), p.getY() + 3, p.getZ(), 80, 10, 4, 10, 0.01);
                l.sendParticles(p, ParticleTypes.LARGE_SMOKE, true, false, p.getX() + wind.x * 30, p.getY() + 12, p.getZ() + wind.z * 30, 20, 12, 4, 12, 0.02);
                if (outside) p.addEffect(new MobEffectInstance(MobEffects.HUNGER, 60, 0, true, false));
                if (r.nextInt(3) == 0) {                                                                    // a tree catches fire, far enough from you and your home
                    double a = r.nextDouble() * Math.PI * 2; int d = 40 + r.nextInt(40);
                    BlockPos at = l.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, p.blockPosition().offset((int) (Math.cos(a) * d), 0, (int) (Math.sin(a) * d)));
                    var home = p.getRespawnConfig();
                    if (home != null && home.respawnData().pos().closerThan(at, 48)) break;
                    if (l.getBlockState(at.below()).is(BlockTags.LEAVES) && l.getBlockState(at).isAir()) l.setBlock(at, Blocks.FIRE.defaultBlockState(), 3);
                }
            }
            case TEMPEST -> {
                if (outside) { p.push(wind.x * 0.07, 0, wind.z * 0.07); p.hurtMarked = true; }
                l.sendParticles(p, ParticleTypes.CLOUD, true, false, p.getX(), p.getY() + 2, p.getZ(), 20, 8, 3, 8, 0.3);
                if (r.nextInt(4) == 0) {                                                                    // lightning all around (never right on you)
                    double a = r.nextDouble() * Math.PI * 2; int d = 12 + r.nextInt(30);
                    BlockPos at = l.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, p.blockPosition().offset((int) (Math.cos(a) * d), 0, (int) (Math.sin(a) * d)));
                    LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(l, EntitySpawnReason.EVENT);
                    if (bolt != null) { bolt.snapTo(Vec3.atBottomCenterOf(at)); l.addFreshEntity(bolt); }
                }
            }
            default -> {}
        }
    }

    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            ServerLevel ow = server.overworld();
            if (ow == null || server.getTickCount() % 20 != 0) return;
            Kind k = active(ow);
            String raw = ow.getAttachedOrElse(STATE, "NONE:0");
            if (k == Kind.NONE && !raw.startsWith("NONE")) end(server);
            if (k == Kind.NONE) {
                // roughly once every few in-game days, the season's disaster comes
                if (server.getTickCount() % 1200 == 0 && ow.random.nextInt(60) == 0 && !server.getPlayerList().getPlayers().isEmpty()) {
                    Kind pick = switch (Seasons.season(ow)) { case WINTER -> Kind.WHITEOUT; case SPRING -> Kind.FLOOD; case SUMMER -> Kind.WILDFIRE; case AUTUMN -> Kind.TEMPEST; };
                    start(server, pick, 240 + ow.random.nextInt(180));
                }
                return;
            }
            for (ServerPlayer p : server.getPlayerList().getPlayers()) if (p.level() == ow) tickPlayer(ow, p, k);
        });
        // testing: /twd disaster <whiteout|flood|wildfire|tempest|stop>
        CommandRegistrationCallback.EVENT.register((d, ctx, env) -> {
            var cmd = Commands.literal("disaster");
            for (Kind k : Kind.values()) {
                if (k == Kind.NONE) continue;
                cmd.then(Commands.literal(k.name().toLowerCase()).executes(c -> {
                    if (c.getSource().getPlayer() != null && !c.getSource().getPlayer().isCreative()) return 0;
                    start(c.getSource().getServer(), k, 300); return 1;
                }));
            }
            cmd.then(Commands.literal("stop").executes(c -> {
                if (c.getSource().getPlayer() != null && !c.getSource().getPlayer().isCreative()) return 0;
                c.getSource().getServer().overworld().setAttached(STATE, "NONE:1"); end(c.getSource().getServer()); return 1;
            }));
            d.register(Commands.literal("twd").then(cmd));
        });
    }

    private Disasters() {}
}
