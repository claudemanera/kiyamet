package com.kiyamet.end;

import com.kiyamet.Kiyamet;
import com.kiyamet.element.Temples;
import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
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
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.*;
import java.util.function.Consumer;

/** TWD 2.4: the fifteen Nether structures and the three sea structures (coastal towns, shipwrecks, islands). */
public final class WorldSites {
    public enum Kind {
        ASHEN_CITADEL("ashen_citadel", "The Ashen Citadel", "Walls of blackstone over the lava sea.", Designs24::ashenCitadel, true),
        MAGMA_FOUNDRY("magma_foundry", "The Magma Foundry", "The furnaces never went out.", Designs24::magmaFoundry, true),
        TEMPLE_OF_EMBERS("temple_of_embers", "The Temple of Embers", "A fire that has burned for a thousand years.", Designs24::templeOfEmbers, true),
        BURNT_LIBRARY("burnt_library", "The Burnt Library", "Some of the books survived.", Designs24::burntLibrary, true),
        BLOOD_PIT("blood_pit", "The Blood Pit", "Something was fed down there.", Designs24::bloodPit, true),
        BASALT_VIADUCT("basalt_viaduct", "The Basalt Viaduct", "A railway across the lava.", Designs24::basaltViaduct, true),
        WARPED_SANCTUARY("warped_sanctuary", "The Warped Sanctuary", "A quiet place in a loud world.", Designs24::warpedSanctuary, true),
        SPIRE_OF_SOULS("spire_of_souls", "The Spire of Souls", "Blue fire, and voices in it.", Designs24::spireOfSouls, true),
        DEBRIS_MINE("debris_mine", "The Debris Mine", "Someone dug for netherite here.", Designs24::debrisMine, true),
        PIT_OF_THE_DAMNED("pit_of_the_damned", "The Pit of the Damned", "Don't look down.", Designs24::pitOfTheDamned, true),
        PIGLIN_BAZAAR("piglin_bazaar", "The Piglin Bazaar", "Gold changes hands here.", Designs24::piglinBazaar, true),
        OBSIDIAN_OBELISKS("obsidian_obelisks", "The Obsidian Obelisks", "Seven stones that weep.", Designs24::obsidianObelisks, true),
        GHAST_GALLEON("ghast_galleon", "The Ghast Galleon", "A ship that sailed the lava.", Designs24::ghastGalleon, true),
        RUINED_OUTPOST("ruined_outpost", "The Ruined Outpost", "The last soldiers held it to the end.", Designs24::ruinedOutpost, true),
        SKULL_THRONE("skull_throne", "The Skull Throne", "A king of bone waits on it.", Designs24::skullThrone, true),
        COASTAL_TOWN("coastal_town", "A Coastal Town", "Fishing boats, empty houses, a lighthouse.", Designs24::coastalTown, false),
        SHIPWRECK("shipwreck", "A Shipwreck", "It went down with its cargo.", Designs24::shipwreck, false),
        SURVIVOR_ISLAND("survivor_island", "A Survivor Island", "Someone lived here, cut off from the dead.", Designs24::survivorIsland, false);

        public final String id, title, hint; final Consumer<Builder> design; final boolean nether;
        Kind(String id, String title, String hint, Consumer<Builder> design, boolean nether) { this.id = id; this.title = title; this.hint = hint; this.design = design; this.nether = nether; }
    }

    static final int NETHER_CELL = 384, SEA_CELL = 640;
    static final List<Temples.Job> JOBS = new ArrayList<>();
    public static final AttachmentType<List<String>> BUILT = AttachmentRegistry.create(Kiyamet.id("world_sites_built"), b -> b.initializer(List::of).persistent(Codec.STRING.listOf()));
    static final List<Kind> NETHER = Arrays.stream(Kind.values()).filter(k -> k.nether).toList();

    record Site(String key, int x, int z, Kind kind) {}

    static Site netherSite(long seed, int cx, int cz) {
        Random r = new Random(seed ^ (cx * 73428767L) ^ (cz * 912931L) ^ 0x4E7L);
        if (r.nextFloat() < 0.25f) return null;
        int x = cx * NETHER_CELL + 64 + r.nextInt(NETHER_CELL - 128), z = cz * NETHER_CELL + 64 + r.nextInt(NETHER_CELL - 128);
        if (Math.abs(x) < 120 && Math.abs(z) < 120) return null;
        return new Site("n" + cx + "," + cz, x, z, NETHER.get(Math.floorMod(cx * 7 + cz * 3 + r.nextInt(15), NETHER.size())));
    }

    static Site seaSite(long seed, int cx, int cz) {
        Random r = new Random(seed ^ (cx * 19349663L) ^ (cz * 83492791L) ^ 0x5EAL);
        if (r.nextFloat() < 0.3f) return null;
        return new Site("s" + cx + "," + cz, cx * SEA_CELL + 48 + r.nextInt(SEA_CELL - 96), cz * SEA_CELL + 48 + r.nextInt(SEA_CELL - 96), null);
    }

    static boolean built(ServerLevel l, String k) { return l.getAttachedOrElse(BUILT, List.of()).contains(k); }
    static void mark(ServerLevel l, String k) { List<String> b = new ArrayList<>(l.getAttachedOrElse(BUILT, List.of())); b.add(k); l.setAttached(BUILT, List.copyOf(b)); }

    public static Builder plan(ServerLevel l, Kind k, BlockPos at) {
        Builder b = new Builder(l, at, at.asLong() * 17 + k.ordinal());
        b.loadChunks(70);
        k.design.accept(b);
        return b;
    }

    /** which sea structure fits this spot, and the height to build it at; null if none */
    static Object[] seaFit(ServerLevel l, int x, int z) {
        BlockPos p = new BlockPos(x, l.getSeaLevel(), z);
        var biome = l.getBiome(p);
        if (biome.is(BiomeTags.IS_BEACH)) return new Object[]{Kind.COASTAL_TOWN, l.getHeight(Heightmap.Types.WORLD_SURFACE, x, z)};
        if (biome.is(BiomeTags.IS_DEEP_OCEAN)) return new Object[]{Kind.SURVIVOR_ISLAND, l.getSeaLevel()};
        if (biome.is(BiomeTags.IS_OCEAN)) return new Object[]{Kind.SHIPWRECK, l.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z)};
        return null;
    }

    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (!JOBS.isEmpty() && JOBS.get(0).step(null, 20000)) JOBS.remove(0);
            if (server.getTickCount() % 40 != 7) return;
            ServerLevel nether = server.getLevel(Level.NETHER), over = server.overworld();
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                ServerLevel l = (ServerLevel) p.level();
                boolean inNether = l == nether;
                if (!inNether && l != over) continue;
                int cell = inNether ? NETHER_CELL : SEA_CELL;
                int pcx = Math.floorDiv(p.getBlockX(), cell), pcz = Math.floorDiv(p.getBlockZ(), cell);
                for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
                    Site s = inNether ? netherSite(l.getSeed(), pcx + dx, pcz + dz) : seaSite(l.getSeed(), pcx + dx, pcz + dz);
                    if (s == null) continue;
                    long ex = p.getBlockX() - s.x(), ez = p.getBlockZ() - s.z(), d2 = ex * ex + ez * ez;
                    if (!built(l, s.key()) && d2 < 150L * 150L) {
                        if (!l.hasChunkAt(new BlockPos(s.x(), 64, s.z()))) continue;
                        mark(l, s.key());
                        Kind k; int y;
                        if (inNether) { k = s.kind(); y = 36 + new Random(s.x() * 31L + s.z()).nextInt(14); }
                        else { Object[] fit = seaFit(l, s.x(), s.z()); if (fit == null) continue; k = (Kind) fit[0]; y = (Integer) fit[1]; }
                        mark(l, s.key() + "=" + k.id);
                        JOBS.add(plan(l, k, new BlockPos(s.x(), y, s.z())).job());
                    }
                    if (d2 < 50L * 50L && !p.getTags().contains("ws_" + s.key())) {
                        Kind k = null;
                        for (String b : l.getAttachedOrElse(BUILT, List.of())) if (b.startsWith(s.key() + "=")) for (Kind kk : Kind.values()) if (b.endsWith("=" + kk.id)) k = kk;
                        if (k == null) continue;
                        p.addTag("ws_" + s.key());
                        com.kiyamet.skill.SkillManager.addXp(p, com.kiyamet.skill.Skill.EXPLORATION, k.nether ? 1200 : 600);
                        p.connection.send(new ClientboundSetTitleTextPacket(Component.literal(k.title.toUpperCase()).withStyle(k.nether ? ChatFormatting.RED : ChatFormatting.AQUA, ChatFormatting.BOLD)));
                        p.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal(k.hint).withStyle(ChatFormatting.GRAY)));
                        l.playSound(null, p.blockPosition(), k.nether ? SoundEvents.AMBIENT_NETHER_WASTES_MOOD.value() : SoundEvents.AMBIENT_UNDERWATER_ENTER, SoundSource.AMBIENT, 1f, 0.8f);
                    }
                }
            }
        });
        CommandRegistrationCallback.EVENT.register((d, ctx, env) -> {
            var build = Commands.literal("sitebuild");
            for (Kind k : Kind.values()) build.then(Commands.literal(k.id).executes(c -> {
                if (c.getSource().getPlayer() != null && !c.getSource().getPlayer().isCreative()) return 0;
                BlockPos at = BlockPos.containing(c.getSource().getPosition());
                JOBS.add(plan(c.getSource().getLevel(), k, at).job());
                c.getSource().sendSuccess(() -> Component.literal("Building " + k.title + " at " + at.toShortString()), true);
                return 1;
            }));
            d.register(Commands.literal("twd").then(build));
        });
    }

    private WorldSites() {}
}
