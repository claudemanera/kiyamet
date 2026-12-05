package com.kiyamet.space;

import com.kiyamet.Kiyamet;
import com.kiyamet.end.Builder;
import com.kiyamet.element.Temples;
import com.kiyamet.npc.Faction;
import com.kiyamet.npc.HumanEntity;
import com.kiyamet.npc.ModHumans;
import com.kiyamet.npc.Profession;
import com.kiyamet.npc.Role;
import com.kiyamet.skill.Skill;
import com.kiyamet.skill.SkillManager;
import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static com.kiyamet.end.Builder.AIR;
import static com.kiyamet.end.Builder.b;

/**
 * TWD 2.5: Dr. Mira Kovac, the last rocket engineer, holds out in an abandoned space center. Reach her with
 * Engineering 500 and she joins you, gives you the Rocket Assembly Table and flies with you to the Moon.
 * Without her no rocket leaves the ground. She can't die - badly hurt, she falls back and recovers.
 */
public final class RocketEngineer {
    public static final String TAG = "rocket_engineer";
    public static final int NEED = 500;
    /** the space center: built yet?, engineer spawned yet? */
    public static final AttachmentType<String> STATE = AttachmentRegistry.create(Kiyamet.id("space_center"), b -> b.initializer(() -> "").persistent(Codec.STRING));
    static final List<Temples.Job> JOBS = new ArrayList<>();

    public static BlockPos center(ServerLevel ow) {
        Random r = new Random(ow.getSeed() ^ 0x5ACE1L);
        double a = r.nextDouble() * Math.PI * 2;
        int d = 700 + r.nextInt(300);
        return new BlockPos((int) (Math.cos(a) * d), 0, (int) (Math.sin(a) * d));
    }

    public static HumanEntity engineerOf(ServerPlayer p, double r) {
        for (HumanEntity h : p.level().getEntitiesOfClass(HumanEntity.class, p.getBoundingBox().inflate(r), h -> h.getTags().contains(TAG) && h.isOwnedBy(p))) return h;
        return null;
    }

    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            ServerLevel ow = server.overworld();
            if (!JOBS.isEmpty() && JOBS.get(0).step(ow, 20000)) JOBS.remove(0);
            if (server.getTickCount() % 40 != 11) return;
            BlockPos c = center(ow);
            String st = ow.getAttachedOrElse(STATE, "");
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                if (p.level() != ow) continue;
                double dx = p.getX() - c.getX(), dz = p.getZ() - c.getZ(), d2 = dx * dx + dz * dz;
                if (st.isEmpty() && d2 < 140 * 140 && ow.hasChunkAt(c)) {
                    int y = ow.getHeight(Heightmap.Types.WORLD_SURFACE, c.getX(), c.getZ()) - 1;
                    ow.setAttached(STATE, "built:" + y); st = "built:" + y;
                    JOBS.add(plan(ow, new BlockPos(c.getX(), y, c.getZ())).job());
                }
                if (st.startsWith("built:") && d2 < 40 * 40 && JOBS.isEmpty()) {
                    int y = Integer.parseInt(st.substring(6));
                    spawn(ow, new BlockPos(c.getX() - 9, y + 1, c.getZ()));
                    ow.setAttached(STATE, "spawned"); st = "spawned";
                }
                // a voice on the radio, once you know enough about engines
                if (!p.getTags().contains("twd_engineer_radio") && SkillManager.get(p).level(Skill.ENGINEERING) >= 400) {
                    p.addTag("twd_engineer_radio");
                    p.sendSystemMessage(Component.literal("📻 \"...if anyone can hear this... this is Dr. Mira Kovac at the old space center, X " + c.getX() + " Z " + c.getZ()
                            + ". The rocket is still here. I can't fly it alone...\"").withStyle(ChatFormatting.LIGHT_PURPLE));
                    ow.playSound(null, p.blockPosition(), SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 1f, 0.7f);
                }
            }
        });

        // talking to her
        UseEntityCallback.EVENT.register((player, level, hand, e, hit) -> {
            if (!(e instanceof HumanEntity h) || !h.getTags().contains(TAG) || hand != InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer p)) return InteractionResult.PASS;
            if (h.isOwnedBy(p)) return InteractionResult.PASS;           // her normal companion menu
            if (h.owner() != null) { p.displayClientMessage(Component.literal("Mira: I'm already flying with someone else.").withStyle(ChatFormatting.GRAY), true); return InteractionResult.SUCCESS; }
            int eng = SkillManager.get(p).level(Skill.ENGINEERING);
            if (eng < NEED) {
                p.sendSystemMessage(Component.literal("Mira: You want to go up there? Then learn how engines work first. Come back with Engineering " + NEED + " (you have " + eng + ").").withStyle(ChatFormatting.LIGHT_PURPLE));
                return InteractionResult.SUCCESS;
            }
            h.setOwner(p);
            h.setOrder(HumanEntity.Order.FOLLOW);
            ItemStack table = new ItemStack(com.kiyamet.registry.ModBlocks.ROCKET_ASSEMBLY_TABLE.asItem());
            if (!p.getInventory().add(table)) p.drop(table, false);
            p.connection.send(new ClientboundSetTitleTextPacket(Component.literal("ROCKET ENGINEER").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD)));
            p.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal("Mira Kovac joins you").withStyle(ChatFormatting.GRAY)));
            p.sendSystemMessage(Component.literal("Mira: Finally. Here - my assembly table. Build the engine, the tanks, the hull, a capsule, then we fly. And make us both space suits - there's no air on the Moon.").withStyle(ChatFormatting.LIGHT_PURPLE));
            level.playSound(null, h.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1f, 1f);
            SkillManager.addXp(p, Skill.ENGINEERING, 800);
            return InteractionResult.SUCCESS;
        });

        // she doesn't die: she falls back and recovers
        ServerLivingEntityEvents.ALLOW_DEATH.register((e, src, amount) -> {
            if (!(e instanceof HumanEntity h) || !h.getTags().contains(TAG)) return true;
            h.setHealth(h.getMaxHealth() * 0.5f);
            h.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.REGENERATION, 200, 2));
            h.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.RESISTANCE, 200, 3));
            if (h.ownerPlayer() != null) h.ownerPlayer().displayClientMessage(Component.literal("Mira is badly hurt and falls back - protect her!").withStyle(ChatFormatting.RED), true);
            return false;
        });

        CommandRegistrationCallback.EVENT.register((d, ctx, env) -> d.register(Commands.literal("twd").then(Commands.literal("buildspacecenter").executes(c -> {
            if (c.getSource().getPlayer() != null && !c.getSource().getPlayer().isCreative()) return 0;
            BlockPos at = BlockPos.containing(c.getSource().getPosition());
            JOBS.add(plan(c.getSource().getLevel(), at).job());
            spawn(c.getSource().getLevel(), at.offset(-9, 1, 0));
            c.getSource().sendSuccess(() -> Component.literal("Building the space center at " + at.toShortString()), true);
            return 1;
        })).then(Commands.literal("spacecenter").executes(c -> {
            ServerLevel ow = c.getSource().getServer().overworld();
            BlockPos at = center(ow);
            ServerPlayer p = c.getSource().getPlayer();
            if (p != null && !p.isCreative() && SkillManager.get(p).level(Skill.ENGINEERING) < 400) {
                c.getSource().sendFailure(Component.literal("You don't know where it is yet (Engineering 400 and listen to the radio)."));
                return 0;
            }
            if (p != null && p.isCreative()) p.teleportTo(ow, at.getX() + 0.5, ow.getHeight(Heightmap.Types.MOTION_BLOCKING, at.getX(), at.getZ()) + 2, at.getZ() + 0.5, java.util.Set.of(), 0, 0, true);
            c.getSource().sendSuccess(() -> Component.literal("The space center: X " + at.getX() + " Z " + at.getZ()), false);
            return 1;
        }))));
    }

    static HumanEntity spawn(ServerLevel l, BlockPos at) {
        HumanEntity h = ModHumans.HUMAN.create(l, EntitySpawnReason.EVENT);
        if (h == null) return null;
        h.setProfession(Profession.ENGINEER);
        h.setup(Faction.SURVIVOR, Role.MEMBER, 40, null);
        h.addTag(TAG);
        h.setCustomName(Component.literal("Dr. Mira Kovac").withStyle(ChatFormatting.LIGHT_PURPLE));
        h.setCustomNameVisible(true);
        h.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 90, 0);
        h.setPersistenceRequired();
        l.addFreshEntity(h);
        return h;
    }

    // ---------------------------------------------------------------- the space center
    static Builder plan(ServerLevel l, BlockPos at) {
        Builder s = new Builder(l, at, at.asLong());
        s.loadChunks(48);
        BlockState apron = b("light_gray_concrete"), line = b("yellow_concrete"), white = b("white_concrete"), glass = b("light_blue_stained_glass"),
                iron = b("iron_block"), bars = b("iron_bars"), black = b("black_concrete"), floor = b("polished_andesite"), lamp = b("sea_lantern");
        // clear the ground and lay the apron
        s.fill(-26, 1, -26, 26, 40, 26, AIR);
        s.fill(-26, -3, -26, 26, -1, 26, b("stone"));
        s.fill(-26, 0, -26, 26, 0, 26, apron);
        for (int i = -24; i <= 24; i += 4) { s.set(i, 0, 14, line); s.set(i + 1, 0, 14, line); s.set(i, 0, -14, line); s.set(i + 1, 0, -14, line); }
        for (int r = 0; r < 26; r++) { if (s.r.nextInt(5) == 0) s.set(-26 + s.r.nextInt(53), 0, -26 + s.r.nextInt(53), b("cracked_stone_bricks")); }
        // the launch pad with its rusty service tower
        s.fill(10, 0, -4, 20, 0, 4, b("smooth_stone"));
        s.fill(14, 0, -1, 16, 0, 1, b("kiyamet:launch_pad"));
        for (int x = 10; x <= 20; x++) { s.set(x, 0, -4, line); s.set(x, 0, 4, black); }
        for (int y = 1; y <= 34; y++) {
            for (int[] c : new int[][]{{19, -2}, {21, -2}, {19, 2}, {21, 2}}) s.set(c[0], y, c[1], y % 6 == 0 ? b("red_concrete") : b("cut_copper"));
            if (y % 6 == 0) { s.fill(19, y, -2, 21, y, 2, b("waxed_exposed_cut_copper")); s.set(18, y, 0, bars); s.set(17, y, 0, y % 12 == 0 ? bars : AIR); }
            if (s.r.nextInt(7) == 0) s.set(20, y, -2 + s.r.nextInt(5), b("weathered_cut_copper"));
        }
        s.set(20, 35, 0, b("lightning_rod")); s.set(20, 36, 0, b("redstone_lamp"));
        // the control building
        s.fill(-24, 1, -10, -4, 9, 10, white);
        s.fill(-23, 1, -9, -5, 8, 9, AIR);
        s.fill(-23, 0, -9, -5, 0, 9, floor);
        for (int z = -8; z <= 8; z += 2) { s.set(-4, 4, z, glass); s.set(-4, 5, z, glass); s.set(-24, 4, z, glass); s.set(-24, 5, z, glass); }
        for (int x = -22; x <= -6; x += 2) { s.set(x, 4, -10, glass); s.set(x, 4, 10, glass); s.set(x, 5, -10, glass); s.set(x, 5, 10, glass); }
        s.fill(-4, 1, -1, -4, 3, 1, AIR);                                                  // the doors facing the pad
        s.fill(-23, 9, -9, -5, 9, 9, b("smooth_quartz"));
        for (int x = -21; x <= -7; x += 4) for (int z = -7; z <= 7; z += 7) s.set(x, 8, z, lamp);
        // mission control: two rows of consoles facing the big window
        for (int z = -7; z <= 7; z++) {
            s.set(-7, 1, z, z % 2 == 0 ? b("observer") : b("dispenser"));
            s.set(-7, 2, z, z % 3 == 0 ? b("redstone_lamp") : b("daylight_detector"));
            s.set(-11, 1, z, b("polished_blackstone"));
            s.set(-11, 2, z, z % 2 == 0 ? b("target") : b("crafter"));
            if (z % 2 == 0) { s.set(-8, 1, z, b("quartz_stairs[facing=west]")); s.set(-12, 1, z, b("quartz_stairs[facing=west]")); }
        }
        // the engineer's corner: her bed, her desk, the drawings
        s.set(-22, 1, 8, b("red_bed[facing=east,part=head]")); s.set(-23, 1, 8, b("red_bed[facing=east,part=foot]"));
        s.set(-22, 1, 6, b("lectern[facing=east]")); s.set(-21, 1, 6, b("crafting_table")); s.set(-20, 1, 6, b("cartography_table"));
        s.set(-22, 1, -8, b("bookshelf")); s.set(-22, 2, -8, b("bookshelf")); s.set(-21, 1, -8, b("bookshelf")); s.set(-20, 1, -8, b("barrel"));
        s.chest(-23, 1, -6, "kiyamet:chests/space_center");
        s.chest(-23, 1, -4, "kiyamet:chests/space_center");
        s.set(-23, 1, 0, b("kiyamet:oxygen_generator"));
        // the radar dish on the roof
        s.cyl(-14, 10, 0, 1, 3, iron, false);
        s.disc(-14, 13, 0, 4, b("white_concrete"));
        s.ring(-14, 14, 0, 5, 4, b("white_concrete"));
        s.set(-14, 14, 0, iron); s.set(-14, 15, 0, b("lightning_rod"));
        // the hangar with rocket parts lying around
        s.fill(-24, 1, 14, 4, 12, 26, b("gray_concrete"));
        s.fill(-23, 1, 15, 3, 11, 25, AIR);
        s.fill(-23, 12, 15, 3, 12, 25, b("smooth_stone_slab"));
        s.fill(-10, 1, 14, -2, 9, 14, AIR);                                                // the big door
        for (int x = -20; x <= -6; x++) for (int y = 2; y <= 5; y++) for (int z = 18; z <= 21; z++)
            if ((y - 3.5) * (y - 3.5) + (z - 19.5) * (z - 19.5) <= 4.5) s.set(x, y, z, x == -20 || x == -6 ? b("black_concrete") : (x % 5 == 0 ? b("red_concrete") : white));
        for (int x = -6; x <= -3; x++) s.set(x, 3, 19 + (x == -3 ? 1 : 0), b("iron_block"));     // a nozzle
        for (int[] c : new int[][]{{0, 16}, {1, 16}, {0, 17}, {-22, 24}, {-21, 24}, {2, 24}}) s.set(c[0], 1, c[1], b("barrel"));
        s.chest(-22, 1, 16, "kiyamet:chests/space_center");
        s.set(2, 1, 22, b("anvil")); s.set(2, 1, 20, b("smithing_table")); s.set(2, 1, 18, b("blast_furnace[facing=west]"));
        for (int x = -22; x <= 2; x += 6) s.set(x, 11, 20, lamp);
        // walkers wander the apron
        for (int i = 0; i < 6; i++) s.mob(-20 + s.r.nextInt(40), 1, -22 + s.r.nextInt(10), (EntityType) com.kiyamet.entity.ModEntities.ZOMBIES.get(com.kiyamet.entity.ZombieKind.RUNNER));
        return s;
    }

    private RocketEngineer() {}
}
