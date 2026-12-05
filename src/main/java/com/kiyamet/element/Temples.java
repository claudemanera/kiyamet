package com.kiyamet.element;

import com.kiyamet.Kiyamet;
import com.kiyamet.boss.BossEntity;
import com.kiyamet.boss.BossKind;
import com.kiyamet.boss.ModBosses;
import com.mojang.serialization.Codec;
import java.util.*;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.maps.MapDecorationTypes;

/**
 * One temple per element, somewhere within 50,000 blocks; one sage per element, closer in.
 * Both are built the first time a player comes near. The world remembers what it already built.
 */
public final class Temples {
    public static final AttachmentType<List<String>> BUILT = AttachmentRegistry.create(Kiyamet.id("temples_built"), b -> b.initializer(List::of).persistent(Codec.STRING.listOf()));
    public static final AttachmentType<List<String>> MAPPED = AttachmentRegistry.create(Kiyamet.id("sage_maps"), b -> b.initializer(List::of).persistent(Codec.STRING.listOf()).copyOnDeath());
    static final List<Job> JOBS = new ArrayList<>();

    static long seed(ServerLevel l) { return l.getSeed(); }

    /** 2.6: each element's temple and sage stand in that element's own world (see ElementWorlds) */
    public static BlockPos templePos(ServerLevel l, Element e) { return ElementWorlds.templePos(seed(l), e); }
    public static BlockPos sagePos(ServerLevel l, Element e) { return ElementWorlds.sagePos(seed(l), e); }

    public static List<String> mapped(ServerPlayer p) { return p.getAttachedOrElse(MAPPED, List.of()); }
    public static void markMapped(ServerPlayer p, Element e) {
        List<String> m = new ArrayList<>(mapped(p));
        if (!m.contains(e.id)) m.add(e.id);
        p.setAttached(MAPPED, List.copyOf(m));
    }

    static ItemStack map(ServerLevel l, BlockPos at, String title, ChatFormatting color, net.minecraft.core.Holder<net.minecraft.world.level.saveddata.maps.MapDecorationType> mark, byte scale) {
        ItemStack s = MapItem.create(l, at.getX(), at.getZ(), scale, true, true);
        MapItem.renderBiomePreviewMap(l, s);
        net.minecraft.world.level.saveddata.maps.MapItemSavedData.addTargetDecoration(s, at, "+", mark);
        s.set(DataComponents.ITEM_NAME, Component.literal(title).withStyle(color, ChatFormatting.BOLD));
        s.set(DataComponents.LORE, new ItemLore(List.of(Component.literal("X: " + at.getX() + "   Z: " + at.getZ()).withStyle(ChatFormatting.GRAY))));
        return s;
    }

    public static ItemStack sageMap(ServerLevel l, Element e) {
        ServerLevel h = ElementWorlds.level(l.getServer(), e);
        return withWorld(map(h, sagePos(h, e), "Map to the " + e.title + " Sage", e.fmt, MapDecorationTypes.TARGET_X, (byte) 1), e);
    }
    public static ItemStack templeMap(ServerLevel l, Element e) {
        ServerLevel h = ElementWorlds.level(l.getServer(), e);
        return withWorld(map(h, templePos(h, e), "Map of the " + e.title + " Temple", e.fmt, MapDecorationTypes.RED_X, (byte) 2), e);
    }
    static ItemStack withWorld(ItemStack s, Element e) {
        List<Component> lore = new ArrayList<>(s.getOrDefault(DataComponents.LORE, ItemLore.EMPTY).lines());
        lore.add(Component.literal("In " + ElementWorlds.world(e)).withStyle(e.fmt));
        s.set(DataComponents.LORE, new ItemLore(lore));
        return s;
    }

    static boolean built(ServerLevel l, String key) { return l.getAttachedOrElse(BUILT, List.of()).contains(key); }
    static void markBuilt(ServerLevel l, String key) { List<String> b = new ArrayList<>(l.getAttachedOrElse(BUILT, List.of())); b.add(key); l.setAttached(BUILT, List.copyOf(b)); }

    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            ServerLevel ow = server.overworld();
            // run queued building work (spread over ticks)
            if (!JOBS.isEmpty()) {
                Job j = JOBS.get(0);
                if (j.step(ow, 30000)) JOBS.remove(0);
            }
            if (server.getTickCount() % 40 != 0) return;
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                ServerLevel lv = (ServerLevel) p.level();
                for (Element e : Element.values()) {
                    if (ElementWorlds.home(e) != lv.dimension()) continue;
                    BlockPos sp = sagePos(lv, e), tp = templePos(lv, e);
                    if (!built(lv, "sage:" + e.id) && horiz(p.blockPosition(), sp) < 72 * 72 && lv.hasChunkAt(sp)) { markBuilt(lv, "sage:" + e.id); buildCamp(lv, e, sp); }
                    if (!built(lv, "temple:" + e.id) && horiz(p.blockPosition(), tp) < 140 * 140) { markBuilt(lv, "temple:" + e.id); JOBS.add(new TempleBuilder(lv, e, tp).job()); }
                    // a sealed temple pushes you away
                    if (!ElementWorlds.unlocked(p, e) && horiz(p.blockPosition(), tp) < 36 * 36 && !p.isSpectator()) { ElementWorlds.ward(p, e, tp); continue; }
                    if (built(lv, "temple:" + e.id) && horiz(p.blockPosition(), tp) < 30 * 30 && !p.getTags().contains("temple_" + e.id)) {
                        p.addTag("temple_" + e.id);
                        com.kiyamet.skill.SkillManager.addXp(p, com.kiyamet.skill.Skill.EXPLORATION, 2500);
                        p.connection.send(new ClientboundSetTitleTextPacket(Component.literal("TEMPLE OF " + e.title.toUpperCase()).withStyle(e.fmt, ChatFormatting.BOLD)));
                        p.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal("Its lord waits at the very bottom").withStyle(ChatFormatting.GRAY)));
                        lv.playSound(null, p.blockPosition(), SoundEvents.ELDER_GUARDIAN_CURSE, SoundSource.HOSTILE, 0.6f, 0.7f);
                    }
                }
            }
        });
        // creative helpers: /twd temple <element> (teleport), /twd sage <element>
        CommandRegistrationCallback.EVENT.register((d, ctx, env) -> {
            var temple = Commands.literal("temple");
            var sage = Commands.literal("sage");
            var build = Commands.literal("buildtemple");
            for (Element e : Element.values()) {
                temple.then(Commands.literal(e.id).executes(c -> tp(c.getSource().getPlayerOrException(), e, templePos(c.getSource().getLevel(), e), 30)));
                sage.then(Commands.literal(e.id).executes(c -> tp(c.getSource().getPlayerOrException(), e, sagePos(c.getSource().getLevel(), e), 6)));
                build.then(Commands.literal(e.id).executes(c -> {        // testing: build this temple right here (console or creative)
                    if (c.getSource().getPlayer() != null && !c.getSource().getPlayer().isCreative()) return 0;
                    JOBS.add(new TempleBuilder(c.getSource().getLevel(), e, BlockPos.containing(c.getSource().getPosition())).job());
                    c.getSource().sendSuccess(() -> Component.literal("Building the " + e.title + " Temple..."), true);
                    return 1;
                }));
            }
            d.register(Commands.literal("twd").then(temple).then(sage).then(build));
        });
    }

    static int tp(ServerPlayer p, Element e, BlockPos at, int back) {
        if (!p.isCreative()) { p.sendSystemMessage(Component.literal("Creative mode only - follow the maps!").withStyle(ChatFormatting.RED)); return 0; }
        ServerLevel l = ElementWorlds.level(p.level().getServer(), e);
        l.getChunk(at.getX() >> 4, (at.getZ() + back) >> 4);
        int y = ground(l, at.getX(), at.getZ() + back) + 1;
        p.teleportTo(l, at.getX() + 0.5, y + 1, at.getZ() + back + 0.5, java.util.Set.of(), 180, 0, true);
        return 1;
    }

    static long horiz(BlockPos a, BlockPos b) { long dx = a.getX() - b.getX(), dz = a.getZ() - b.getZ(); return dx * dx + dz * dz; }

    /** the sage's little camp: a tent in the element's colour, a campfire, a lantern */
    /** the ground level to build on in each world: the Nether and the End get a fixed height and a base of their own */
    public static int ground(ServerLevel l, int x, int z) {
        if (l.dimension() == net.minecraft.world.level.Level.NETHER) return 72;
        if (l.dimension() == net.minecraft.world.level.Level.END) return 70;
        return Math.max(l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), Math.max(40, l.getSeaLevel()));
    }

    static void buildCamp(ServerLevel l, Element e, BlockPos at) {
        l.getChunk(at.getX() >> 4, at.getZ() >> 4);
        int y = ground(l, at.getX(), at.getZ());
        BlockPos o = new BlockPos(at.getX(), y, at.getZ());
        boolean nether = l.dimension() == net.minecraft.world.level.Level.NETHER, end = l.dimension() == net.minecraft.world.level.Level.END;
        if (nether || end) {
            // a cleared cave in the Nether, a little floating island in the End
            for (int x = -9; x <= 9; x++) for (int z = -9; z <= 9; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d > 9) continue;
                if (nether) for (int h = 0; h < 9; h++) l.setBlock(o.offset(x, h, z), Blocks.AIR.defaultBlockState(), 2);
                int depth = end ? (int) (6 * (1 - d / 9.5)) + 1 : 3;
                for (int h = 1; h <= depth; h++) l.setBlock(o.offset(x, -h, z), nether ? Blocks.BLACKSTONE.defaultBlockState() : Blocks.END_STONE.defaultBlockState(), 2);
            }
        }
        BlockState wool = TempleBuilder.wool(e);
        for (int x = -5; x <= 5; x++) for (int z = -5; z <= 5; z++) {
            for (int h = 0; h < 6; h++) l.setBlock(o.offset(x, h, z), Blocks.AIR.defaultBlockState(), 2);
            l.setBlock(o.offset(x, -1, z), nether ? ((Math.abs(x) + Math.abs(z)) % 5 == 0 ? Blocks.CRIMSON_NYLIUM.defaultBlockState() : Blocks.POLISHED_BLACKSTONE.defaultBlockState())
                    : end ? ((Math.abs(x) + Math.abs(z)) % 5 == 0 ? Blocks.PURPUR_BLOCK.defaultBlockState() : Blocks.END_STONE_BRICKS.defaultBlockState())
                    : l.dimension() == com.kiyamet.space.Space.MOON ? ((Math.abs(x) + Math.abs(z)) % 5 == 0 ? com.kiyamet.registry.ModBlocks.MOON_ROCK_BRICKS.defaultBlockState() : com.kiyamet.registry.ModBlocks.POLISHED_MOON_ROCK.defaultBlockState())
                    : (Math.abs(x) + Math.abs(z)) % 5 == 0 ? Blocks.COARSE_DIRT.defaultBlockState() : Blocks.PODZOL.defaultBlockState(), 2);
        }
        for (int z = -3; z <= 0; z++) for (int x = -3; x <= 3; x++) {
            int h = 3 - Math.abs(x);
            if (h >= 0) l.setBlock(o.offset(x, h, z), wool, 2);
            if (z == -3 && h >= 0) for (int k = 0; k < h; k++) l.setBlock(o.offset(x, k, z), wool, 2);
        }
        for (int k = 0; k < 4; k++) { l.setBlock(o.offset(-4, k, 1), Blocks.OAK_FENCE.defaultBlockState(), 2); l.setBlock(o.offset(4, k, 1), Blocks.OAK_FENCE.defaultBlockState(), 2); }
        l.setBlock(o.offset(-4, 4, 1), Blocks.LANTERN.defaultBlockState(), 3);
        l.setBlock(o.offset(4, 4, 1), Blocks.LANTERN.defaultBlockState(), 3);
        l.setBlock(o.offset(0, 0, 3), Blocks.CAMPFIRE.defaultBlockState(), 3);
        l.setBlock(o.offset(2, 0, -2), Blocks.BARREL.defaultBlockState(), 3);
        l.setBlock(o.offset(-2, 0, -2), Blocks.LECTERN.defaultBlockState(), 3);
        for (int x : new int[]{-2, 2}) l.setBlock(o.offset(x, 0, 4), Blocks.OAK_LOG.defaultBlockState(), 3);
        Sage s = ElementMobs.SAGES.get(e).create(l, EntitySpawnReason.STRUCTURE);
        if (s != null) {
            s.snapTo(o.getX() + 0.5, o.getY(), o.getZ() + 1.5, 180, 0);
            s.setCustomName(Component.literal(e.title + " Sage").withStyle(e.fmt));
            s.setCustomNameVisible(true);
            l.addFreshEntity(s);
        }
    }

    /** a long job done a slice per tick */
    public interface Job { boolean step(ServerLevel l, int budget); }

    private Temples() {}
}
