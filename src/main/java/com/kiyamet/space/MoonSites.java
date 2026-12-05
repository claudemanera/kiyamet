package com.kiyamet.space;

import com.kiyamet.Kiyamet;
import com.kiyamet.boss.BossKind;
import com.kiyamet.element.Temples;
import com.kiyamet.end.Builder;
import com.kiyamet.end.Kit;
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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.*;
import java.util.function.Consumer;

import static com.kiyamet.end.Builder.AIR;
import static com.kiyamet.end.Builder.b;

/**
 * TWD 2.6: what people (and others) left on the Moon. Landing sites, a domed base, a helium mine, a fallen satellite,
 * a radio telescope, an ancient temple older than anyone - and, far out on the dark side, the Watcher's fortress.
 */
public final class MoonSites {
    public enum Kind {
        LANDING_SITE("moon_landing", "An Old Landing Site", "The flag is still standing.", MoonSites::landing, 3),
        MOON_BASE("moon_base", "Tranquility Base", "A dome of glass, a garden, and nobody left alive.", MoonSites::base, 2),
        CRATER_MINE("crater_mine", "The Helium Mine", "They dug for fuel here. Something dug back.", MoonSites::mine, 2),
        FALLEN_SATELLITE("fallen_satellite", "A Fallen Satellite", "It came down hard.", MoonSites::satellite, 3),
        RADIO_TELESCOPE("radio_telescope", "The Great Dish", "Still listening to the stars.", MoonSites::telescope, 2),
        ANCIENT_TEMPLE("moon_temple", "The Temple Under the Earthlight", "Built long before anyone came from Earth.", MoonSites::temple, 1),
        DARK_FORTRESS("dark_fortress", "The Dark Side Fortress", "The Watcher sees you.", MoonSites::fortress, 0);
        public final String id, title, hint; final Consumer<Builder> design; final int weight;
        Kind(String id, String title, String hint, Consumer<Builder> design, int weight) { this.id = id; this.title = title; this.hint = hint; this.design = design; this.weight = weight; }
    }

    static final int CELL = 448;
    static final List<Temples.Job> JOBS = new ArrayList<>();
    public static final AttachmentType<List<String>> BUILT = AttachmentRegistry.create(Kiyamet.id("moon_sites_built"), b -> b.initializer(List::of).persistent(Codec.STRING.listOf()));

    record Site(String key, int x, int z, Kind kind) {}

    static Site site(long seed, int cx, int cz) {
        Random r = new Random(seed ^ (cx * 49632049L) ^ (cz * 325176491L) ^ 0x4D00L);
        if (r.nextFloat() < 0.2f) return null;
        int x = cx * CELL + 60 + r.nextInt(CELL - 120), z = cz * CELL + 60 + r.nextInt(CELL - 120);
        if (Math.abs(x) < 90 && Math.abs(z) < 90) return null;
        int total = 0; for (Kind k : Kind.values()) total += k.weight;
        int pick = r.nextInt(total);
        Kind kind = Kind.LANDING_SITE;
        for (Kind k : Kind.values()) { if (pick < k.weight) { kind = k; break; } pick -= k.weight; }
        return new Site("m" + cx + "," + cz, x, z, kind);
    }

    /** the one fortress, far out on the dark side */
    public static BlockPos fortress(long seed) {
        Random r = new Random(seed ^ 0xDA4CL);
        return new BlockPos(-2600 - r.nextInt(600), 0, r.nextInt(1200) - 600);
    }

    static boolean built(ServerLevel l, String k) { return l.getAttachedOrElse(BUILT, List.of()).contains(k); }
    static void mark(ServerLevel l, String k) { List<String> b = new ArrayList<>(l.getAttachedOrElse(BUILT, List.of())); b.add(k); l.setAttached(BUILT, List.copyOf(b)); }

    public static Builder plan(ServerLevel l, Kind k, BlockPos at) {
        Builder b = new Builder(l, at, at.asLong() * 13 + k.ordinal());
        b.loadChunks(k == Kind.DARK_FORTRESS ? 60 : 40);
        k.design.accept(b);
        return b;
    }

    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            ServerLevel moon = server.getLevel(Space.MOON);
            if (moon == null) return;
            if (!JOBS.isEmpty() && JOBS.get(0).step(moon, 20000)) JOBS.remove(0);
            if (server.getTickCount() % 40 != 23) return;
            BlockPos fort = fortress(moon.getSeed());
            for (ServerPlayer p : moon.players()) {
                int pcx = Math.floorDiv(p.getBlockX(), CELL), pcz = Math.floorDiv(p.getBlockZ(), CELL);
                List<Site> near = new ArrayList<>();
                for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) { Site s = site(moon.getSeed(), pcx + dx, pcz + dz); if (s != null && s.kind != Kind.DARK_FORTRESS) near.add(s); }
                near.add(new Site("fortress", fort.getX(), fort.getZ(), Kind.DARK_FORTRESS));
                for (Site s : near) {
                    long ex = p.getBlockX() - s.x, ez = p.getBlockZ() - s.z, d2 = ex * ex + ez * ez;
                    if (!built(moon, s.key) && d2 < 150L * 150L && moon.hasChunkAt(new BlockPos(s.x, 64, s.z))) {
                        int y = moon.getHeight(Heightmap.Types.WORLD_SURFACE, s.x, s.z) - 1;
                        mark(moon, s.key); mark(moon, s.key + "=" + s.kind.id);
                        JOBS.add(plan(moon, s.kind, new BlockPos(s.x, Math.max(y, 30), s.z)).job());
                    }
                    if (d2 < 45L * 45L && built(moon, s.key) && !p.getTags().contains("ms_" + s.key)) {
                        p.addTag("ms_" + s.key);
                        com.kiyamet.skill.SkillManager.addXp(p, com.kiyamet.skill.Skill.EXPLORATION, s.kind == Kind.DARK_FORTRESS ? 4000 : 1500);
                        p.connection.send(new ClientboundSetTitleTextPacket(Component.literal(s.kind.title.toUpperCase()).withStyle(s.kind == Kind.DARK_FORTRESS ? ChatFormatting.DARK_PURPLE : ChatFormatting.WHITE, ChatFormatting.BOLD)));
                        p.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal(s.kind.hint).withStyle(ChatFormatting.GRAY)));
                        moon.playSound(null, p.blockPosition(), SoundEvents.AMBIENT_CAVE.value(), SoundSource.AMBIENT, 1f, 0.6f);
                    }
                }
                // the dark side: a warning when you cross into it
                if (p.getX() < -1800 && !p.getTags().contains("twd_dark_side")) {
                    p.addTag("twd_dark_side");
                    p.sendSystemMessage(Component.literal("✦ The Earth sinks below the horizon behind you. This is the dark side. Something watches from the west: X " + fort.getX() + " Z " + fort.getZ()).withStyle(ChatFormatting.DARK_PURPLE));
                }
            }
        });
        CommandRegistrationCallback.EVENT.register((d, ctx, env) -> {
            var build = Commands.literal("moonbuild");
            for (Kind k : Kind.values()) build.then(Commands.literal(k.id).executes(c -> {
                if (c.getSource().getPlayer() != null && !c.getSource().getPlayer().isCreative()) return 0;
                BlockPos at = BlockPos.containing(c.getSource().getPosition());
                JOBS.add(plan(c.getSource().getLevel(), k, at).job());
                c.getSource().sendSuccess(() -> Component.literal("Building " + k.title + " at " + at.toShortString()), true);
                return 1;
            }));
            d.register(Commands.literal("twd").then(build).then(Commands.literal("moonfortress").executes(c -> {
                BlockPos f = fortress(c.getSource().getServer().overworld().getSeed());
                c.getSource().sendSuccess(() -> Component.literal("The Dark Side Fortress (on the Moon): X " + f.getX() + " Z " + f.getZ()), false);
                return 1;
            })));
        });
    }

    // ================================================================ designs (origin = the ground, y 0 = surface)
    static BlockState R() { return b("kiyamet:moon_rock"); }
    @SuppressWarnings({"unchecked", "rawtypes"})
    static EntityType<? extends Mob> WALKER() { return (EntityType) com.kiyamet.entity.ModEntities.ZOMBIES.get(com.kiyamet.entity.ZombieKind.ASTRONAUT); }
    static EntityType<? extends Mob> CRAWLER() { return ModSpace.MOBS.get(MoonMob.Kind.CRATER_CRAWLER); }
    static EntityType<? extends Mob> GOLEM() { return ModSpace.MOBS.get(MoonMob.Kind.REGOLITH_GOLEM); }
    static String L(String id) { return "kiyamet:chests/" + id; }

    static void flatten(Builder s, int r, int h) {
        for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) {
            if (x * x + z * z > r * r) continue;
            for (int y = 1; y <= h; y++) s.set(x, y, z, AIR);
            s.set(x, 0, z, b("kiyamet:moon_regolith"));
            for (int y = -4; y < 0; y++) s.set(x, y, z, R());
        }
    }

    static void flag(Builder s, int x, int z) {
        for (int y = 1; y <= 5; y++) s.set(x, y, z, b("iron_bars"));
        for (int i = 1; i <= 3; i++) { s.set(x + i, 5, z, b(i == 1 ? "blue_wool" : "red_wool")); s.set(x + i, 4, z, b(i == 1 ? "blue_wool" : "white_wool")); }
    }

    static void landing(Builder s) {
        flatten(s, 16, 12);
        // the old descent stage, gold foil and legs
        s.fill(-3, 3, -3, 3, 5, 3, b("gold_block"));
        s.fill(-2, 6, -2, 2, 9, 2, b("white_concrete")); s.fill(-1, 10, -1, 1, 10, 1, b("light_gray_concrete"));
        s.set(0, 8, -3, b("light_blue_stained_glass")); s.set(-3, 8, 0, b("light_blue_stained_glass"));
        for (int[] c : new int[][]{{-5, -5}, {5, -5}, {-5, 5}, {5, 5}}) {
            for (int y = 1; y <= 3; y++) s.set(c[0] * (y + 2) / 5, y, c[1] * (y + 2) / 5, b("iron_bars"));
            s.set(c[0], 0, c[1], b("smooth_stone_slab"));
        }
        for (int y = 1; y <= 2; y++) s.set(0, y, -4, b("ladder[facing=north]"));
        flag(s, 7, -3);
        for (int i = 0; i < 14; i++) s.set(-12 + i, 0, 8 + (i % 2), b("kiyamet:polished_moon_rock"));     // footprints
        s.set(-6, 1, 6, b("barrel")); s.set(-7, 1, 6, b("barrel")); s.set(-6, 2, 6, b("barrel"));
        s.chest(-5, 1, 7, L("moon_landing"));
        s.set(4, 1, 7, b("daylight_detector")); s.set(5, 1, 7, b("daylight_detector")); s.set(6, 1, 7, b("iron_bars"));
        Kit.mobs(s, WALKER(), 4, -10, 1, -10, 10, 10);
    }

    static void base(Builder s) {
        flatten(s, 26, 20);
        BlockState white = b("white_concrete"), glass = b("light_blue_stained_glass"), floor = b("smooth_quartz"), lamp = b("sea_lantern");
        s.disc(0, 0, 0, 15, floor);
        Kit.dome(s, 0, 1, 0, 15, white, glass);
        // the greenhouse: soil, crops, moss under lamps
        for (int x = -10; x <= -3; x++) for (int z = -6; z <= 6; z++) {
            if (z % 3 == 0) s.set(x, 0, z, b("water"));
            else { s.set(x, 0, z, b("farmland[moisture=7]")); s.set(x, 1, z, b(((x + z) & 1) == 0 ? "wheat[age=7]" : "potatoes[age=7]")); }
        }
        for (int x = -10; x <= -3; x += 3) s.set(x, 7, 0, lamp);
        // living quarters
        for (int z = -8; z <= 8; z += 4) { s.set(8, 1, z, b("white_bed[facing=west,part=head]")); s.set(9, 1, z, b("white_bed[facing=west,part=foot]")); s.set(10, 1, z + 1, b("barrel")); }
        // the lab
        for (int x = -2; x <= 3; x++) { s.set(x, 1, -11, b("polished_blackstone")); s.set(x, 2, -11, ((x & 1) == 0) ? b("brewing_stand") : b("redstone_lamp")); }
        s.set(0, 1, -9, b("kiyamet:rocket_assembly_table"));
        s.set(0, 1, 0, b("kiyamet:oxygen_generator"));                                         // the air still works inside
        s.chest(2, 1, 10, L("moon_base")); s.chest(-2, 1, 10, L("moon_base")); s.chest(4, 1, -9, L("moon_base"));
        for (int a = 0; a < 360; a += 45) s.set((int) (Math.cos(Math.toRadians(a)) * 12), 9, (int) (Math.sin(Math.toRadians(a)) * 12), lamp);
        // the airlock tunnel to the east and a little landing pad
        for (int x = 15; x <= 22; x++) for (int y = 1; y <= 4; y++) for (int z = -2; z <= 2; z++) {
            boolean shell = y == 4 || Math.abs(z) == 2;
            s.set(x, y, z, shell ? (x % 3 == 0 ? glass : white) : AIR);
        }
        Kit.door(s, 15, 0, 0, 3, 3, false); Kit.door(s, 22, 0, 0, 3, 3, false);
        s.fill(23, 0, -3, 25, 0, 3, b("kiyamet:launch_pad"));
        Kit.mobs(s, WALKER(), 7, -12, 1, -12, 12, 12);
    }

    static void mine(Builder s) {
        flatten(s, 22, 16);
        // the pit: a stepped open-cast mine, helium showing in the walls
        for (int x = -16; x <= 16; x++) for (int z = -16; z <= 16; z++) {
            double d = Math.sqrt(x * x + z * z);
            if (d > 16) continue;
            int depth = (int) Math.round((16 - d) * 1.1);
            for (int y = 0; y > -depth; y--) s.set(x, y, z, AIR);
            s.set(x, -depth, z, (x + z) % 7 == 0 ? b("kiyamet:helium_ore") : b("kiyamet:moon_rock"));
            if (d > 15 && s.r.nextInt(3) == 0) s.set(x, -depth + 1, z, b("kiyamet:helium_ore"));
        }
        for (int i = 0; i < 40; i++) {
            int x = s.r.nextInt(30) - 15, z = s.r.nextInt(30) - 15; double d = Math.sqrt(x * x + z * z);
            if (d < 15 && d > 6) s.set(x, -(int) ((16 - d) * 1.1) - 1, z, b("kiyamet:helium_ore"));
        }
        // the drill rig over the middle
        for (int y = -17; y <= 8; y++) s.set(0, y, 0, y < -12 ? b("iron_block") : b("iron_bars"));
        s.fill(-2, 8, -2, 2, 8, 2, b("iron_block")); s.set(0, 9, 0, b("redstone_lamp"));
        for (int[] c : new int[][]{{-6, 0}, {6, 0}, {0, -6}, {0, 6}}) for (int y = 0; y <= 8; y++) s.set(c[0] * (8 - y) / 8, y, c[1] * (8 - y) / 8, b("iron_bars"));
        // rails down the ramp, carts, crates, a site hut
        for (int z = -20; z <= -8; z++) s.set(0, 0, z, b("rail"));
        s.set(1, 1, -12, b("barrel")); s.set(2, 1, -12, b("barrel")); s.set(1, 2, -12, b("tnt"));
        s.fill(14, 0, -18, 20, 5, -12, b("gray_concrete")); s.fill(15, 1, -17, 19, 4, -13, AIR); Kit.door(s, 17, 0, -12, 1, 2, true);
        s.chest(15, 1, -17, L("crater_mine")); s.chest(19, 1, -17, L("crater_mine")); s.set(17, 1, -17, b("kiyamet:oxygen_generator"));
        Kit.mobs(s, CRAWLER(), 5, -10, -8, -10, 10, 10);
        Kit.mobs(s, WALKER(), 3, -15, 1, -20, 15, -12);
    }

    static void satellite(Builder s) {
        flatten(s, 18, 14);
        // the scar it ploughed
        for (int x = -16; x <= 4; x++) for (int z = -2; z <= 2; z++) { s.set(x, 0, z + (x / 6), b("kiyamet:moon_basalt")); if (s.r.nextInt(5) == 0) s.set(x, 0, z + (x / 6), b("kiyamet:meteorite")); }
        // the body, tipped over
        s.fill(2, 1, -3, 8, 6, 3, b("gold_block"));
        s.fill(3, 2, -2, 7, 5, 2, b("iron_block"));
        s.set(5, 7, 0, b("lightning_rod")); s.set(5, 8, 0, b("end_rod"));
        // broken solar wings
        for (int x = -2; x <= 1; x++) for (int z = -10; z <= -4; z++) if (s.r.nextInt(6) != 0) s.set(x, 1 + (z + 10) / 4, z, ((x + z) & 1) == 0 ? b("blue_stained_glass") : b("daylight_detector"));
        for (int x = 9; x <= 13; x++) for (int z = 4; z <= 9; z++) if (s.r.nextInt(4) != 0) s.set(x, 1, z, ((x + z) & 1) == 0 ? b("blue_stained_glass") : b("daylight_detector"));
        s.set(4, 1, 4, b("magma_block")); s.set(6, 1, -4, b("magma_block"));
        s.chest(5, 1, 0, L("fallen_satellite"));
        s.chest(-4, 1, 5, L("fallen_satellite"));
        Kit.mobs(s, CRAWLER(), 3, -12, 1, -12, 12, 12);
    }

    static void telescope(Builder s) {
        flatten(s, 24, 34);
        BlockState white = b("white_concrete"), iron = b("iron_block"), dark = b("gray_concrete");
        // the tower
        s.cyl(0, 1, 0, 3, 14, dark, false);
        s.cyl(0, 15, 0, 5, 2, iron, false);
        // the dish: a bowl tilted toward the sky
        for (int x = -13; x <= 13; x++) for (int z = -13; z <= 13; z++) {
            double d = Math.sqrt(x * x + z * z);
            if (d > 13) continue;
            int y = 18 + (int) Math.round(d * d / 22.0) + z / 4;
            s.set(x, y, z, d > 12.2 ? iron : white);
        }
        for (int a = 0; a < 360; a += 90) { int x = (int) (Math.cos(Math.toRadians(a)) * 10), z = (int) (Math.sin(Math.toRadians(a)) * 10); for (int y = 0; y < 10; y++) s.set(x * (10 - y) / 10, 24 + y, z * (10 - y) / 10, b("iron_bars")); }
        s.set(0, 34, 0, iron); s.set(0, 35, 0, b("redstone_lamp"));
        // the control hut
        s.fill(12, 0, 8, 20, 6, 16, white); s.fill(13, 1, 9, 19, 5, 15, AIR); Kit.door(s, 12, 0, 12, 1, 2, false);
        for (int z = 9; z <= 15; z++) { s.set(19, 1, z, b("observer")); s.set(19, 2, z, z % 2 == 0 ? b("redstone_lamp") : b("daylight_detector")); }
        s.set(16, 1, 15, b("kiyamet:oxygen_generator"));
        s.chest(13, 1, 15, L("radio_telescope")); s.chest(13, 1, 9, L("radio_telescope"));
        s.fill(14, 6, 10, 18, 6, 14, glassRoof());
        Kit.mobs(s, WALKER(), 4, -14, 1, -14, 14, 14);
    }
    static BlockState glassRoof() { return b("light_gray_stained_glass"); }

    static void temple(Builder s) {
        flatten(s, 26, 26);
        BlockState brick = b("kiyamet:moon_rock_bricks"), pol = b("kiyamet:polished_moon_rock"), cry = b("amethyst_block"), lamp = b("kiyamet:helium_ore"), dark = b("kiyamet:moon_basalt");
        // a stepped pyramid of moon rock with crystal lights
        for (int lv = 0; lv < 6; lv++) {
            int r = 18 - lv * 3, y = 1 + lv * 3;
            for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) for (int yy = 0; yy < 3; yy++)
                s.set(x, y + yy, z, Math.abs(x) == r || Math.abs(z) == r ? (yy == 1 && (x + z) % 4 == 0 ? lamp : brick) : (lv < 2 ? AIR : pol));
        }
        s.fill(-15, 1, -15, 15, 5, 15, AIR);                                               // the great hall inside
        s.fill(-16, 0, -16, 16, 0, 16, pol);
        for (int x = -12; x <= 12; x += 6) for (int z = -12; z <= 12; z += 6) if (x != 0 || z != 0) { for (int y = 1; y <= 5; y++) s.set(x, y, z, y == 3 ? cry : dark); }
        Kit.door(s, 0, 0, -18, 3, 4, true);
        for (int z = -17; z <= -2; z++) s.set(0, 0, z, b("kiyamet:moon_rock_bricks"));
        // the altar with the Moon's treasure
        s.fill(-2, 1, -2, 2, 1, 2, dark); s.fill(-1, 2, -1, 1, 2, 1, cry); s.set(0, 3, 0, b("budding_amethyst"));
        s.chest(-3, 1, 3, L("moon_temple")); s.chest(3, 1, 3, L("moon_temple")); s.chest(0, 1, 4, L("moon_temple"));
        for (int a = 0; a < 360; a += 60) s.set((int) (Math.cos(Math.toRadians(a)) * 8), 1, (int) (Math.sin(Math.toRadians(a)) * 8), b("amethyst_cluster"));
        s.set(0, 20, 0, cry); s.set(0, 21, 0, b("end_rod"));
        Kit.mobs(s, GOLEM(), 2, -8, 1, -8, 8, 8);
        Kit.mobs(s, CRAWLER(), 4, -14, 1, -14, 14, 14);
    }

    static void fortress(Builder s) {
        flatten(s, 40, 44);
        BlockState wall = b("polished_blackstone_bricks"), dark = b("kiyamet:moon_basalt"), cry = b("amethyst_block"), lamp = b("kiyamet:moon_crystal_ore"), floor = b("polished_blackstone");
        // the outer wall with four crystal-tipped spires
        for (int x = -30; x <= 30; x++) for (int z = -30; z <= 30; z++) {
            boolean edge = Math.abs(x) >= 29 || Math.abs(z) >= 29;
            s.set(x, 0, z, floor);
            if (edge) for (int y = 1; y <= 12; y++) s.set(x, y, z, y == 12 && (x + z) % 2 == 0 ? AIR : (y == 6 && (x + z) % 6 == 0 ? lamp : wall));
        }
        for (int[] c : new int[][]{{-30, -30}, {30, -30}, {-30, 30}, {30, 30}}) {
            s.cyl(c[0], 1, c[1], 4, 28, dark, true);
            for (int k = 0; k < 6; k++) s.disc(c[0], 29 + k, c[1], 4 - k * 0.7, k < 4 ? dark : cry);
            s.set(c[0], 35, c[1], b("end_rod"));
        }
        Kit.door(s, 0, 0, -30, 5, 7, true);
        // the keep: a tall black hall and the arena where the Watcher waits
        s.fill(-16, 1, -12, 16, 22, 18, wall); s.fill(-15, 1, -11, 15, 21, 17, AIR);
        Kit.door(s, 0, 0, -12, 5, 8, true);
        for (int x = -12; x <= 12; x += 6) { for (int y = 1; y <= 21; y++) { s.set(x, y, -6, y % 7 == 0 ? lamp : dark); s.set(x, y, 12, y % 7 == 0 ? lamp : dark); } }
        s.disc(0, 0, 3, 11, b("kiyamet:polished_moon_rock")); s.ring(0, 0, 3, 11.5, 10.5, cry);
        for (int z = -11; z <= -1; z++) s.set(0, 0, z, b("purple_carpet"));
        // the throne and the treasure behind it
        s.fill(-2, 1, 14, 2, 1, 16, dark); s.fill(-1, 2, 16, 1, 6, 16, dark); s.set(0, 7, 16, cry);
        s.chest(-4, 1, 16, L("dark_fortress")); s.chest(4, 1, 16, L("dark_fortress")); s.chest(-4, 1, 14, L("dark_fortress")); s.chest(4, 1, 14, L("dark_fortress"));
        s.boss(0, 1, 6, BossKind.DARK_WATCHER);
        Kit.mobs(s, GOLEM(), 4, -24, 1, -24, 24, -14);
        Kit.mobs(s, CRAWLER(), 6, -26, 1, -26, 26, 26);
        Kit.mobs(s, WALKER(), 6, -26, 1, -26, 26, -14);
    }

    private MoonSites() {}
}
