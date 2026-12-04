package com.kiyamet.end;

import com.kiyamet.end.Kit.Pal;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.state.BlockState;

import static com.kiyamet.end.Builder.AIR;
import static com.kiyamet.end.Builder.b;
import static com.kiyamet.end.Kit.*;

/** TWD 2.4: fifteen new End structures, fifteen Nether structures and three by the sea. Each has its own rooms and its own loot. */
public final class Designs24 {
    static String L(String id) { return "kiyamet:chests/" + id; }

    static final Pal PURPUR = Pal.of("purpur_block", "end_stone_bricks", "obsidian", "purpur_pillar", "magenta_stained_glass", "pearlescent_froglight", "end_stone_bricks", "purpur_block");
    static final Pal VOID = Pal.of("obsidian", "crying_obsidian", "purpur_block", "purpur_pillar", "black_stained_glass", "end_rod", "polished_blackstone_bricks", "obsidian");
    static final Pal PEARL = Pal.of("quartz_bricks", "smooth_quartz", "purpur_block", "quartz_pillar", "light_blue_stained_glass", "sea_lantern", "smooth_quartz", "purpur_block");
    static final Pal BLACKSTONE = Pal.of("polished_blackstone_bricks", "blackstone", "gilded_blackstone", "polished_basalt", "orange_stained_glass", "shroomlight", "polished_blackstone", "nether_bricks");
    static final Pal NETHERBRICK = Pal.of("nether_bricks", "red_nether_bricks", "chiseled_nether_bricks", "nether_brick_fence", "red_stained_glass", "glowstone", "nether_bricks", "red_nether_bricks");
    static final Pal CRIMSON = Pal.of("crimson_planks", "stripped_crimson_stem", "nether_wart_block", "crimson_stem", "red_stained_glass", "shroomlight", "crimson_planks", "nether_wart_block");
    static final Pal WARPED = Pal.of("warped_planks", "stripped_warped_stem", "warped_wart_block", "warped_stem", "cyan_stained_glass", "shroomlight", "warped_planks", "warped_wart_block");
    static final Pal SOUL = Pal.of("polished_blackstone_bricks", "soul_soil", "chiseled_polished_blackstone", "basalt", "blue_stained_glass", "soul_lantern", "polished_blackstone", "blackstone");
    static final Pal BEACH = Pal.of("oak_planks", "stripped_oak_log", "white_terracotta", "oak_log", "glass_pane", "lantern", "spruce_planks", "dark_oak_planks");

    static void endIsland(Builder s, int r, int depth) { s.island(0, 0, 0, r, depth, b("end_stone"), b("end_stone")); }

    static void netherBase(Builder s, int r, Pal p) {
        // clear a cavern and stand the structure on a foundation that runs down into the lava sea
        s.sphere(0, 12, 0, r + 8, AIR, 0);
        s.disc(0, 0, 0, r, p.brick());
        for (int a = 0; a < 360; a += 45) { int x = (int) (Math.cos(Math.toRadians(a)) * (r - 2)), z = (int) (Math.sin(Math.toRadians(a)) * (r - 2)); s.fill(x, -14, z, x + 1, -1, z + 1, p.pillar()); }
        s.fill(-2, -14, -2, 2, -1, 2, p.brick());
    }

    static EntityType<? extends net.minecraft.world.entity.Mob> ZE() { return EndMobs.ZOMBIE_ENDERMAN; }

    // ================================================================= THE END (15)
    public static void silentLibrary(Builder s) {
        endIsland(s, 26, 18);
        hall(s, -16, 0, -12, 16, 12, 9, PEARL); door(s, 0, 0, 12, 3, 4, true);
        library(s, -16, 0, -12, 16, 12, L("silent_library"));
        tower(s, -16, 0, -12, 4, 18, PEARL, "cone"); tower(s, 16, 0, 12, 4, 18, PEARL, "cone");
        mobs(s, ZE(), 4, -12, 1, -8, 12, 8);
    }

    public static void starforge(Builder s) {
        endIsland(s, 24, 16);
        hall(s, -14, 0, -10, 14, 10, 8, VOID); door(s, 0, 0, -10, 3, 4, true);
        forge(s, -14, 0, -10, 14, 10, L("starforge"));
        s.cyl(0, 9, 0, 3, 10, b("obsidian"), true); s.set(0, 19, 0, b("end_rod")); s.set(0, 20, 0, b("end_rod"));                                    // chimney
        for (int i = 0; i < 6; i++) s.set(-12 + i * 5, 9, -8, b("crying_obsidian"));
        mobs(s, ZE(), 4, -10, 1, -6, 10, 6);
    }

    public static void chorusGardens(Builder s) {
        for (int k = 0; k < 5; k++) {                                                                  // terraced islands climbing up
            int x = (k - 2) * 14, y = k * 5, z = (k % 2) * 8;
            s.island(x, y, z, 9, 8, b("end_stone"), b("end_stone"));
            for (int i = 0; i < 6; i++) { int cx = x + s.r.nextInt(12) - 6, cz = z + s.r.nextInt(12) - 6; s.set(cx, y + 1, cz, b("chorus_flower")); }
            s.set(x, y + 1, z, b("amethyst_block")); s.set(x, y + 2, z, b("amethyst_cluster"));
            if (k > 0) bridge(s, x - 14 + 5, y - 3, z - (k % 2 == 0 ? -8 : 8) / 2, x - 5, y, z, PURPUR, false);
        }
        dome(s, 0, 11, 8, 7, b("purpur_block"), b("magenta_stained_glass"));
        s.chest(0, 11, 8, L("chorus_gardens")); s.chest(28, 21, 0, L("chorus_gardens"));
        s.set(0, 11, 6, b("pearlescent_froglight"));
        mobs(s, ZE(), 3, -20, 6, -4, 20, 8);
    }

    public static void voidVault(Builder s) {
        endIsland(s, 18, 14);
        s.fill(-9, 1, -9, 9, 15, 9, b("obsidian")); s.fill(-8, 2, -8, 8, 14, 8, AIR);
        for (int y = 2; y < 15; y += 4) s.walls(-9, y, -9, 9, y, 9, b("crying_obsidian"));
        // three nested doors of bars before the treasure
        s.walls(-6, 2, -6, 6, 6, 6, b("iron_bars")); s.walls(-3, 2, -3, 3, 5, 3, b("iron_bars"));
        door(s, 0, 1, -9, 3, 4, true); door(s, 0, 1, -6, 1, 3, true); door(s, 0, 1, -3, 1, 3, true);
        treasury(s, -3, 1, -3, 3, 3, L("void_vault"), true);
        for (int k = 0; k < 4; k++) s.set(k < 2 ? -8 : 8, 2, k % 2 == 0 ? -8 : 8, b("end_rod"));
        mobs(s, ZE(), 5, -8, 2, -8, 8, -6);
    }

    public static void arenaOfTheLost(Builder s) {
        endIsland(s, 30, 18);
        for (int k = 0; k < 5; k++) s.ring(0, k + 1, 0, 26 - k * 0.2, 20 + k * 1.2, k % 2 == 0 ? b("end_stone_bricks") : b("purpur_block"));   // stands
        s.disc(0, 0, 0, 19, b("smooth_quartz")); s.ring(0, 0, 0, 12, 11, b("purpur_pillar"));
        pillarRing(s, 0, 5, 0, 24, 12, 6, PURPUR);
        s.fill(-2, 1, -2, 2, 2, 2, b("obsidian")); s.chest(0, 3, 0, L("arena_of_the_lost")); s.chest(1, 3, 0, L("arena_of_the_lost"));
        for (int a = 0; a < 360; a += 90) { int x = (int) (Math.cos(Math.toRadians(a)) * 22), z = (int) (Math.sin(Math.toRadians(a)) * 22); door(s, x, 0, z, 3, 4, a % 180 == 0); }
        mobs(s, ZE(), 8, -14, 1, -14, 14, 14);
    }

    public static void voidBeacon(Builder s) {
        endIsland(s, 14, 12);
        tower(s, 0, 0, 0, 5, 56, PEARL, "flat");
        s.fill(-1, 57, -1, 1, 57, 1, b("iron_block")); s.set(0, 58, 0, b("beacon"));
        for (int y = 8; y < 56; y += 8) s.chest(2, y + 1, 2, L("void_beacon"));
        mobs(s, ZE(), 4, -3, 1, -3, 3, 3);
    }

    public static void shatteredBridges(Builder s) {
        int[][] pts = {{0, 0, 0}, {26, 6, 10}, {50, 2, -8}, {30, -6, -34}, {-4, 4, -28}};
        for (int i = 0; i < pts.length; i++) {
            int[] p = pts[i];
            s.island(p[0], p[1], p[2], 8, 7, b("end_stone_bricks"), b("end_stone"));
            pillarRing(s, p[0], p[1], p[2], 6, 4, 4, PURPUR);
            s.chest(p[0], p[1] + 1, p[2], L("shattered_bridges"));
            int[] q = pts[(i + 1) % pts.length];
            bridge(s, p[0], p[1], p[2], q[0], q[1], q[2], PURPUR, true);
        }
        mobs(s, ZE(), 6, -4, 1, -30, 50, 10);
    }

    public static void crystalHollow(Builder s) {
        s.sphere(0, 16, 0, 18, b("end_stone"), 3);
        for (int i = 0; i < 160; i++) {                                                                // crystals grow from the inner wall
            double th = s.r.nextDouble() * Math.PI * 2, ph = Math.acos(2 * s.r.nextDouble() - 1);
            int x = (int) (Math.sin(ph) * Math.cos(th) * 14.5), y = 16 + (int) (Math.cos(ph) * 14.5), z = (int) (Math.sin(ph) * Math.sin(th) * 14.5);
            s.set(x, y, z, s.r.nextInt(3) == 0 ? b("budding_amethyst") : b("amethyst_block"));
        }
        for (int i = 0; i < 40; i++) s.set(s.r.nextInt(20) - 10, 3 + s.r.nextInt(2), s.r.nextInt(20) - 10, b("amethyst_cluster"));
        s.disc(0, 2, 0, 12, b("end_stone")); s.sphere(16, 16, 0, 4, AIR, 0); s.sphere(-16, 10, 0, 4, AIR, 0);
        s.fill(-1, 3, -1, 1, 3, 1, b("amethyst_block")); s.chest(0, 4, 0, L("crystal_hollow")); s.set(0, 30, 0, b("pearlescent_froglight"));
        mobs(s, ZE(), 4, -8, 3, -8, 8, 8);
    }

    public static void voidDocks(Builder s) {
        s.island(0, 0, 0, 14, 12, b("end_stone"), b("end_stone"));
        hall(s, -8, 0, -6, 8, 6, 6, PURPUR); door(s, 8, 0, 0, 3, 4, false);
        alchemy(s, -8, 0, -6, 8, 6, L("void_docks"));
        for (int k = 0; k < 3; k++) {                                                                  // piers with moored little ships
            int z = -20 + k * 20;
            s.fill(10, 0, z - 1, 40, 0, z + 1, b("purpur_block")); for (int x = 12; x <= 40; x += 7) s.set(x, 1, z + 2, b("end_rod"));
            int sx = 26, sz = z + 6;
            for (int x = sx - 8; x <= sx + 8; x++) { int w = 3 - Math.abs(x - sx) / 4; s.fill(x, -2, sz - w, x, 0, sz + w, b("purpur_block")); s.fill(x, 1, sz - w, x, 1, sz + w, AIR); }
            s.fill(sx, 1, sz, sx, 8, sz, b("purpur_pillar")); s.fill(sx - 3, 6, sz, sx + 3, 7, sz, b("magenta_wool"));
            s.chest(sx + 4, 1, sz, L("void_docks"));
        }
        mobs(s, ZE(), 5, 12, 1, -20, 38, 20);
    }

    public static void monastery(Builder s) {
        endIsland(s, 28, 18);
        s.walls(-20, 1, -20, 20, 6, 20, b("purpur_block")); s.walls(-18, 1, -18, 18, 1, 18, b("purpur_pillar"));       // cloister
        for (int k = -18; k <= 18; k += 4) { s.fill(k, 1, -18, k, 5, -18, b("purpur_pillar")); s.fill(k, 1, 18, k, 5, 18, b("purpur_pillar")); }
        for (int x = -16; x <= 16; x++) for (int z = -16; z <= 16; z++) if ((x + z) % 3 == 0) s.set(x, 0, z, b("smooth_quartz"));
        for (int st = 0; st < 4; st++) s.fill(-8 + st * 2, 1 + st, -8 + st * 2, 8 - st * 2, 1 + st, 8 - st * 2, b("end_stone_bricks"));       // stepped temple
        hall(s, -3, 5, -3, 3, 3, 6, PEARL); door(s, 0, 5, -3, 1, 3, true);
        s.set(0, 12, 0, b("bell")); s.set(0, 6, 0, b("lectern")); s.chest(-2, 6, 2, L("monastery")); s.chest(2, 6, 2, L("monastery"));
        door(s, 0, 0, -20, 3, 4, true);
        mobs(s, ZE(), 5, -16, 1, -16, 16, 16);
    }

    public static void enderPrison(Builder s) {
        endIsland(s, 24, 16);
        hall(s, -18, 0, -10, 18, 10, 7, VOID); door(s, 0, 0, -10, 3, 4, true);
        for (int x = -16; x <= 12; x += 6) {                                                           // cells along both walls, with walkers locked in
            s.walls(x, 1, -9, x + 4, 6, -5, b("iron_bars")); s.walls(x, 1, 5, x + 4, 6, 9, b("iron_bars"));
            s.mob(x + 2, 1, -7, ZE()); if (s.r.nextBoolean()) s.mob(x + 2, 1, 7, ZE());
        }
        s.fill(14, 1, -2, 17, 1, 2, b("polished_blackstone_bricks")); s.chest(16, 2, 0, L("ender_prison")); s.set(15, 1, 3, b("lectern"));
        tower(s, 18, 0, 10, 4, 20, VOID, "flat"); tower(s, -18, 0, -10, 4, 20, VOID, "flat");
    }

    public static void hangingGardens(Builder s) {
        // an inverted island overhead, houses hanging from it on chains
        s.island(0, 30, 0, 22, 1, b("end_stone"), b("end_stone"));
        for (int x = -20; x <= 20; x++) for (int z = -20; z <= 20; z++) { double d = Math.sqrt(x * x + z * z); if (d <= 22) s.set(x, 31 + (int) ((22 - d) * 0.35), z, b("end_stone")); }
        int[][] houses = {{-12, -8}, {10, -10}, {0, 12}, {14, 8}, {-14, 10}};
        for (int[] h : houses) {
            int y = 14 + s.r.nextInt(6);
            for (int yy = y + 6; yy < 30; yy++) { s.set(h[0] - 2, yy, h[1], b("iron_chain")); s.set(h[0] + 2, yy, h[1], b("iron_chain")); }
            s.fill(h[0] - 3, y, h[1] - 3, h[0] + 3, y, h[1] + 3, b("purpur_block")); s.walls(h[0] - 3, y + 1, h[1] - 3, h[0] + 3, y + 4, h[1] + 3, b("end_stone_bricks"));
            s.fill(h[0] - 3, y + 5, h[1] - 3, h[0] + 3, y + 5, h[1] + 3, b("purpur_block")); door(s, h[0], y, h[1] - 3, 1, 2, true);
            s.set(h[0] - 3, y + 2, h[1], b("magenta_stained_glass")); s.set(h[0] + 3, y + 2, h[1], b("magenta_stained_glass"));
            s.chest(h[0], y + 1, h[1] + 2, L("hanging_gardens")); s.set(h[0], y + 4, h[1], b("pearlescent_froglight"));
            for (int i = 0; i < 4; i++) s.set(h[0] - 3 + s.r.nextInt(7), y - 1 - s.r.nextInt(3), h[1] - 3 + s.r.nextInt(7), b("chorus_plant"));
            s.mob(h[0], y + 1, h[1], ZE());
        }
        for (int i = 0; i < 4; i++) bridge(s, houses[i][0], 18, houses[i][1], houses[i + 1][0], 18, houses[i + 1][1], PURPUR, true);
    }

    public static void obsidianPyramid(Builder s) {
        endIsland(s, 28, 14);
        for (int k = 0; k < 14; k++) s.walls(-20 + k * 1, 1 + k * 1, -20 + k, 20 - k, 1 + k, 20 - k, k % 3 == 0 ? b("purpur_block") : b("obsidian"));
        for (int k = 0; k < 14; k++) s.fill(-19 + k, 1 + k, -19 + k, 19 - k, 1 + k, 19 - k, k == 13 ? b("crying_obsidian") : AIR);
        s.fill(-19, 1, -19, 19, 1, 19, b("polished_blackstone_bricks"));
        door(s, 0, 1, -20, 3, 4, true);
        hall(s, -5, 1, -5, 5, 5, 4, VOID); door(s, 0, 1, -5, 1, 3, true);                               // the tomb
        s.fill(-1, 2, 0, 1, 2, 2, b("obsidian")); s.chest(0, 3, 1, L("obsidian_pyramid")); s.chest(-3, 2, 3, L("obsidian_pyramid")); s.chest(3, 2, 3, L("obsidian_pyramid"));
        s.set(0, 16, 0, b("end_rod")); s.set(0, 17, 0, b("end_rod"));
        mobs(s, ZE(), 6, -16, 2, -16, 16, -8);
    }

    public static void fallenCity(Builder s) {
        endIsland(s, 36, 20);
        for (int i = 0; i < 9; i++) {                                                                  // ruined houses, some roofs gone
            int x = -26 + (i % 3) * 22 + s.r.nextInt(5), z = -26 + (i / 3) * 22 + s.r.nextInt(5), w = 5 + s.r.nextInt(3), h = 4 + s.r.nextInt(5);
            s.fill(x - w, 0, z - w, x + w, 0, z + w, b("end_stone_bricks"));
            s.walls(x - w, 1, z - w, x + w, h, z + w, s.r.nextBoolean() ? b("purpur_block") : b("end_stone_bricks"));
            for (int k = 0; k < w * 3; k++) s.set(x - w + s.r.nextInt(2 * w + 1), 1 + s.r.nextInt(h), z - w + (s.r.nextBoolean() ? 0 : 2 * w), AIR);   // holes
            if (s.r.nextBoolean()) s.fill(x - w, h + 1, z - w, x + w, h + 1, z + w, b("purpur_block"));
            door(s, x, 0, z - w, 1, 3, true);
            s.chest(x, 1, z, L("fallen_city")); s.set(x + 1, 1, z + 1, b("pearlescent_froglight"));
        }
        tower(s, 0, 0, 0, 5, 28, PURPUR, "cone");
        mobs(s, ZE(), 10, -28, 1, -28, 28, 28);
    }

    public static void dragonsRoost(Builder s) {
        endIsland(s, 30, 20);
        s.disc(0, 0, 0, 10, b("obsidian")); s.ring(0, 1, 0, 9, 7, b("crying_obsidian"));
        // the bones of an old dragon curled around the nest
        for (int i = 0; i < 40; i++) { double a = i * 0.16; int x = (int) (Math.cos(a) * (16 + i * 0.2)), z = (int) (Math.sin(a) * (16 + i * 0.2)); s.set(x, 1 + (int) (Math.sin(i * 0.4) * 1.5 + 1.5), z, b("bone_block")); }
        for (int r = 0; r < 10; r++) { double a = r * 0.6 + 0.5; int x = (int) (Math.cos(a) * 18), z = (int) (Math.sin(a) * 18); s.fill(x, 2, z, x, 7 - r % 3, z, b("bone_block")); }
        s.sphere(22, 4, 14, 3, b("bone_block"), 1); s.set(22, 4, 11, b("black_concrete")); s.set(20, 4, 12, b("black_concrete"));                  // the skull
        s.fill(-1, 1, -1, 1, 2, 1, b("obsidian")); s.chest(0, 3, 0, L("dragons_roost")); s.chest(1, 3, 0, L("dragons_roost"));
        pillarRing(s, 0, 0, 0, 26, 8, 12, VOID);
        mobs(s, ZE(), 6, -20, 1, -20, 20, 20);
        s.boss(0, 2, 6, com.kiyamet.boss.BossKind.VOID_TYRANT);
    }

    // ================================================================= THE NETHER (15)
    static EntityType<? extends net.minecraft.world.entity.Mob> PB() { return EntityType.PIGLIN_BRUTE; }
    static EntityType<? extends net.minecraft.world.entity.Mob> WS() { return EntityType.WITHER_SKELETON; }

    public static void ashenCitadel(Builder s) {
        netherBase(s, 30, BLACKSTONE);
        s.walls(-24, 1, -24, 24, 12, 24, BLACKSTONE.wall()); s.walls(-24, 12, -24, 24, 12, 24, BLACKSTONE.accent());
        for (int[] c : new int[][]{{-24, -24}, {24, -24}, {-24, 24}, {24, 24}}) tower(s, c[0], 0, c[1], 5, 22, BLACKSTONE, "flat");
        hall(s, -12, 0, -10, 12, 10, 10, BLACKSTONE); door(s, 0, 0, -10, 3, 5, true); door(s, 0, 0, -24, 5, 6, true);
        throne(s, 0, 0, 6, BLACKSTONE, L("ashen_citadel")); treasury(s, -11, 0, -9, -5, -3, L("ashen_citadel"), false);
        mobs(s, PB(), 6, -20, 1, -20, 20, -12); mobs(s, PB(), 3, -10, 1, -8, 10, 8);
    }

    public static void magmaFoundry(Builder s) {
        netherBase(s, 24, NETHERBRICK);
        hall(s, -18, 0, -12, 18, 12, 9, NETHERBRICK); door(s, 0, 0, -12, 3, 5, true);
        forge(s, -18, 0, -12, 18, 12, L("magma_foundry"));
        for (int x = -16; x <= 16; x++) { s.set(x, 0, 0, b("lava")); s.set(x, 0, 1, b("magma_block")); }                         // lava channel
        for (int x = -12; x <= 12; x += 8) s.cyl(x, 10, -9, 1.5, 9, b("nether_bricks"), true);                                       // chimneys
        mobs(s, EntityType.BLAZE, 4, -14, 1, -9, 14, 9);
    }

    public static void templeOfEmbers(Builder s) {
        netherBase(s, 24, CRIMSON);
        for (int st = 0; st < 5; st++) s.fill(-14 + st * 2, 1 + st, -14 + st * 2, 14 - st * 2, 1 + st, 14 - st * 2, b("red_nether_bricks"));
        hall(s, -5, 5, -5, 5, 5, 7, CRIMSON); door(s, 0, 5, -5, 1, 3, true);
        pillarRing(s, 0, 5, 0, 9, 8, 6, CRIMSON);
        for (int a = 0; a < 360; a += 90) { int x = (int) (Math.cos(Math.toRadians(a)) * 3), z = (int) (Math.sin(Math.toRadians(a)) * 3); s.set(x, 6, z, b("soul_soil")); s.set(x, 7, z, b("soul_fire")); }
        s.chest(0, 6, 3, L("temple_of_embers")); s.chest(0, 6, -3, L("temple_of_embers")); s.set(0, 12, 0, b("shroomlight"));
        mobs(s, WS(), 4, -12, 1, -12, 12, 12);
    }

    public static void burntLibrary(Builder s) {
        netherBase(s, 22, NETHERBRICK);
        hall(s, -16, 0, -12, 16, 12, 9, NETHERBRICK); door(s, 0, 0, 12, 3, 4, true);
        library(s, -16, 0, -12, 16, 12, L("burnt_library"));
        for (int i = 0; i < 30; i++) { int x = -15 + s.r.nextInt(31), z = -11 + s.r.nextInt(23); s.set(x, 4, z, b("coal_block")); }      // burnt shelves
        for (int i = 0; i < 12; i++) s.set(-15 + s.r.nextInt(31), 10, -11 + s.r.nextInt(23), AIR);                                       // holes in the roof
        mobs(s, WS(), 3, -12, 1, -8, 12, 8);
    }

    public static void bloodPit(Builder s) {
        netherBase(s, 26, BLACKSTONE);
        s.ring(0, 0, 0, 22, 14, b("lava")); s.disc(0, 0, 0, 14, b("polished_blackstone")); s.ring(0, 1, 0, 14.6, 13.6, b("nether_brick_fence"));
        for (int k = 0; k < 4; k++) s.ring(0, k + 1, 0, 26, 22 + k, b("blackstone"));
        bridge(s, 0, 0, -26, 0, 0, -14, BLACKSTONE, false);
        s.fill(-2, 1, -2, 2, 2, 2, b("gilded_blackstone")); s.chest(0, 3, 0, L("blood_pit")); s.chest(1, 3, 0, L("blood_pit"));
        mobs(s, EntityType.BLAZE, 3, -10, 1, -10, 10, 10); mobs(s, WS(), 4, -10, 1, -10, 10, 10);
    }

    public static void basaltViaduct(Builder s) {
        s.sphere(0, 10, 0, 40, AIR, 0);
        s.fill(-44, -3, -10, 44, -3, 10, b("lava"));                                                    // the lava lake beneath
        Pal p = Pal.of("polished_basalt", "basalt", "blackstone", "basalt", "orange_stained_glass", "shroomlight", "smooth_basalt", "blackstone");
        bridge(s, -40, 4, 0, 40, 4, 0, p, false);
        for (int x = -36; x <= 36; x += 12) s.fill(x - 1, -3, -1, x + 1, 3, 1, b("basalt"));
        for (int x : new int[]{-40, 40}) { hall(s, x - 5, 4, -5, x + 5, 5, 7, p); door(s, x, 4, 0, 3, 4, false); s.chest(x, 5, 3, L("basalt_viaduct")); tower(s, x, 12, 0, 3, 8, p, "flat"); }
        s.chest(0, 5, 0, L("basalt_viaduct"));
        mobs(s, WS(), 4, -30, 5, -1, 30, 1);
    }

    public static void warpedSanctuary(Builder s) {
        netherBase(s, 20, WARPED);
        s.fill(-18, 0, -18, 18, 0, 18, b("warped_nylium"));
        for (int i = 0; i < 16; i++) {                                                                  // a warped forest
            int x = -15 + s.r.nextInt(31), z = -15 + s.r.nextInt(31), h = 5 + s.r.nextInt(5);
            s.fill(x, 1, z, x, h, z, b("warped_stem")); s.sphere(x, h + 1, z, 2.5, b("warped_wart_block"), 0); s.set(x, h + 1, z, b("shroomlight"));
        }
        dome(s, 0, 0, 0, 19, b("warped_planks"), b("cyan_stained_glass"));
        hall(s, -4, 0, -4, 4, 4, 5, WARPED); door(s, 0, 0, -4, 1, 3, true); alchemy(s, -4, 0, -4, 4, 4, L("warped_sanctuary"));
        mobs(s, EntityType.HOGLIN, 3, -12, 1, -12, 12, 12);
    }

    public static void spireOfSouls(Builder s) {
        netherBase(s, 16, SOUL);
        tower(s, 0, 0, 0, 7, 48, SOUL, "cone");
        for (int y = 8; y < 48; y += 8) { s.chest(3, y + 1, 3, L("spire_of_souls")); s.set(-3, y + 1, -3, b("soul_lantern")); s.mob(-3, y + 1, 3, WS()); }
        pillarRing(s, 0, 0, 0, 12, 6, 8, SOUL);
        s.fill(-12, 0, -12, 12, 0, 12, b("soul_soil")); for (int i = 0; i < 20; i++) s.set(-11 + s.r.nextInt(23), 1, -11 + s.r.nextInt(23), b("soul_fire"));
    }

    public static void debrisMine(Builder s) {
        s.sphere(0, 6, 0, 22, AIR, 0);
        s.fill(-20, 0, -20, 20, 0, 20, b("blackstone"));
        for (int k = 0; k < 4; k++) {                                                                  // tunnels with timber frames and rails
            int dx = k % 2 == 0 ? 1 : 0, dz = 1 - dx, sg = k < 2 ? 1 : -1;
            for (int t = 0; t < 30; t++) {
                int x = dx * t * sg, z = dz * t * sg;
                s.fill(x - dz, 1, z - dx, x + dz, 3, z + dx, AIR); s.set(x, 1, z, b("rail"));
                if (t % 5 == 0) { s.fill(x - dz * 2, 1, z - dx * 2, x - dz * 2, 3, z - dx * 2, b("crimson_stem")); s.fill(x + dz * 2, 1, z + dx * 2, x + dz * 2, 3, z + dx * 2, b("crimson_stem")); s.fill(x - dz * 2, 4, z - dx * 2, x + dz * 2, 4, z + dx * 2, b("crimson_planks")); s.set(x, 3, z, b("lantern")); }
                if (s.r.nextInt(7) == 0) s.set(x + dz * 2, 2, z + dx * 2, b("ancient_debris"));
                if (s.r.nextInt(5) == 0) s.set(x - dz * 2, 2, z - dx * 2, b("nether_gold_ore"));
            }
            s.chest(dx * 28 * sg, 1, dz * 28 * sg + (dx == 1 ? 1 : 0), L("debris_mine"));
        }
        s.chest(2, 1, 2, L("debris_mine")); s.set(0, 1, 0, b("crafting_table"));
        mobs(s, EntityType.MAGMA_CUBE, 3, -10, 1, -10, 10, 10);
    }

    public static void pitOfTheDamned(Builder s) {
        s.sphere(0, 0, 0, 22, AIR, 0);
        s.disc(0, -16, 0, 16, b("lava")); s.ring(0, 0, 0, 20, 14, b("polished_blackstone_bricks"));
        for (int k = 0; k < 6; k++) {                                                                  // cages hanging on chains over the lava
            double a = Math.toRadians(k * 60); int x = (int) (Math.cos(a) * 8), z = (int) (Math.sin(a) * 8), y = -6 - s.r.nextInt(4);
            for (int yy = y + 4; yy < 12; yy++) s.set(x, yy, z, b("iron_chain"));
            s.walls(x - 1, y, z - 1, x + 1, y + 3, z + 1, b("iron_bars")); s.fill(x - 1, y - 1, z - 1, x + 1, y - 1, z + 1, b("blackstone"));
            if (k % 2 == 0) s.chest(x, y, z, L("pit_of_the_damned")); else s.mob(x, y, z, WS());
        }
        s.fill(-22, 12, -22, 22, 12, 22, b("blackstone")); s.disc(0, 12, 0, 20, AIR);
        for (int k = 0; k < 4; k++) s.set(k < 2 ? -18 : 18, 1, k % 2 == 0 ? -4 : 4, b("soul_lantern"));
        mobs(s, WS(), 4, -18, 1, -18, 18, 18);
    }

    public static void piglinBazaar(Builder s) {
        netherBase(s, 24, CRIMSON);
        s.fill(-20, 0, -20, 20, 0, 20, b("crimson_nylium"));
        for (int i = 0; i < 8; i++) {                                                                  // market stalls with awnings
            int x = -16 + (i % 4) * 10, z = i < 4 ? -10 : 10;
            s.fill(x - 3, 1, z - 2, x + 3, 1, z + 2, b("crimson_planks")); for (int[] c : new int[][]{{-3, -2}, {3, -2}, {-3, 2}, {3, 2}}) s.fill(x + c[0], 2, z + c[1], x + c[0], 4, z + c[1], b("crimson_fence"));
            s.fill(x - 3, 5, z - 2, x + 3, 5, z + 2, i % 2 == 0 ? b("red_wool") : b("yellow_wool"));
            s.set(x - 1, 2, z, b("barrel")); s.set(x + 1, 2, z, i % 3 == 0 ? b("gold_block") : b("barrel")); s.chest(x, 2, z, L("piglin_bazaar"));
        }
        s.fill(-2, 1, -2, 2, 1, 2, b("gold_block")); s.set(0, 2, 0, b("lodestone"));
        mobs(s, EntityType.PIGLIN, 8, -16, 1, -6, 16, 6);
    }

    public static void obsidianObelisks(Builder s) {
        netherBase(s, 22, BLACKSTONE);
        for (int k = 0; k < 8; k++) {
            double a = Math.toRadians(k * 45); int x = (int) (Math.cos(a) * 15), z = (int) (Math.sin(a) * 15);
            s.fill(x - 1, 1, z - 1, x + 1, 14, z + 1, b("obsidian")); s.fill(x, 15, z, x, 17, z, b("crying_obsidian")); s.set(x, 7, z, b("respawn_anchor"));
        }
        s.disc(0, 1, 0, 5, b("crying_obsidian")); s.disc(0, 2, 0, 3, b("gilded_blackstone"));
        s.chest(0, 3, 0, L("obsidian_obelisks")); s.chest(1, 3, 1, L("obsidian_obelisks"));
        mobs(s, WS(), 4, -10, 1, -10, 10, 10);
    }

    public static void ghastGalleon(Builder s) {
        s.sphere(0, 10, 0, 34, AIR, 0);
        s.fill(-34, -6, -14, 34, -6, 14, b("lava"));
        for (int x = -26; x <= 26; x++) {                                                              // a crimson ship over the lava
            int w = Math.max(2, 7 - Math.max(0, x - 14) / 2 - Math.max(0, -x - 20));
            for (int y = 0; y <= 6; y++) { int ww = (int) Math.round(w * (0.5 + y / 12.0)); s.set(x, y, -ww, b("crimson_planks")); s.set(x, y, ww, b("crimson_planks")); if (y == 0) s.fill(x, 0, -ww, x, 0, ww, b("crimson_planks")); }
            s.fill(x, 6, -w + 1, x, 6, w - 1, b("stripped_crimson_stem"));
        }
        s.fill(-4, -6, -4, 4, -1, 4, b("basalt"));
        for (int mx : new int[]{-8, 8}) { s.fill(mx, 7, 0, mx, 24, 0, b("crimson_stem")); s.fill(mx, 14, -6, mx, 22, 6, b("white_wool")); }
        s.fill(-26, 7, -4, -18, 12, 4, b("nether_bricks")); s.fill(-25, 7, -3, -19, 11, 3, AIR); door(s, -18, 6, 0, 1, 3, false);
        s.chest(-24, 7, 0, L("ghast_galleon")); s.chest(0, 1, 2, L("ghast_galleon")); s.chest(10, 1, -2, L("ghast_galleon"));
        for (int x = -6; x <= 6; x += 3) s.set(x, 3, 0, AIR);
        s.fill(-1, 6, -1, 1, 6, 1, AIR);
        mobs(s, WS(), 3, -14, 7, -3, 14, 3); mobs(s, PB(), 2, -24, 7, -2, -20, 2);
    }

    public static void ruinedOutpost(Builder s) {
        netherBase(s, 26, BLACKSTONE);
        for (int i = 0; i < 6; i++) {
            int x = -18 + (i % 3) * 18, z = i < 3 ? -10 : 10, h = 6 + s.r.nextInt(8);
            s.walls(x - 6, 1, z - 5, x + 6, h, z + 5, s.r.nextBoolean() ? b("polished_blackstone_bricks") : b("cracked_polished_blackstone_bricks"));
            for (int k = 0; k < 20; k++) s.set(x - 6 + s.r.nextInt(13), 1 + s.r.nextInt(h), z + (s.r.nextBoolean() ? -5 : 5), AIR);
            door(s, x, 0, z - 5, 1, 3, true); s.chest(x, 1, z, L("ruined_outpost")); s.set(x + 3, 1, z + 2, b("gold_block"));
        }
        tower(s, 0, 0, 0, 5, 26, BLACKSTONE, "flat");
        mobs(s, PB(), 5, -20, 1, -14, 20, 14); mobs(s, EntityType.PIGLIN, 4, -20, 1, -14, 20, 14);
    }

    public static void skullThrone(Builder s) {
        netherBase(s, 26, SOUL);
        s.sphere(0, 14, 0, 14, b("bone_block"), 2);                                                     // a giant skull
        s.sphere(-6, 17, -11, 3.5, b("black_concrete"), 0); s.sphere(6, 17, -11, 3.5, b("black_concrete"), 0);   // eye sockets
        s.fill(-6, 2, -14, 6, 8, -10, b("bone_block")); for (int x = -5; x <= 5; x += 2) s.fill(x, 2, -15, x, 5, -14, b("bone_block"));   // jaw and teeth
        s.fill(-3, 1, -14, 3, 6, -6, AIR); s.disc(0, 1, 0, 11, b("polished_blackstone"));
        throne(s, 0, 0, 6, SOUL, L("skull_throne")); s.set(0, 7, 7, b("wither_skeleton_skull"));
        for (int a = 0; a < 360; a += 60) s.set((int) (Math.cos(Math.toRadians(a)) * 9), 2, (int) (Math.sin(Math.toRadians(a)) * 9), b("soul_lantern"));
        mobs(s, WS(), 6, -8, 2, -8, 8, 4);
    }

    // ================================================================= BY THE SEA (3)
    public static void coastalTown(Builder s) {
        for (int i = 0; i < 6; i++) {                                                                  // beach houses on stilts
            int x = -30 + i * 12, z = (i % 2) * 10 - 5;
            for (int[] c : new int[][]{{-3, -3}, {3, -3}, {-3, 3}, {3, 3}}) s.fill(x + c[0], -4, z + c[1], x + c[0], 0, z + c[1], b("stripped_oak_log"));
            s.fill(x - 4, 1, z - 4, x + 4, 1, z + 4, b("spruce_planks"));
            s.walls(x - 4, 2, z - 4, x + 4, 5, z + 4, i % 3 == 0 ? b("white_terracotta") : i % 3 == 1 ? b("light_blue_terracotta") : b("oak_planks"));
            for (int k = 0; k < 5; k++) s.fill(x - 5 + k, 6 + k, z - 5, x + 5 - k, 6 + k, z + 5, b("dark_oak_planks"));
            door(s, x, 1, z - 4, 1, 3, true); s.set(x - 4, 3, z, b("glass_pane")); s.set(x + 4, 3, z, b("glass_pane"));
            s.chest(x + 2, 2, z + 2, L("coastal_town")); s.set(x - 2, 2, z + 2, b("barrel")); s.set(x, 5, z, b("lantern"));
            Kit.mobs(s, com.kiyamet.entity.ModEntities.ZOMBIES.get(com.kiyamet.entity.ZombieKind.RUNNER), 2, x - 3, 2, z - 3, x + 3, z + 3);
        }
        for (int z = 10; z <= 40; z++) { s.fill(-2, 0, z, 2, 0, z, b("spruce_planks")); if (z % 5 == 0) { s.fill(-3, -6, z, -3, 1, z, b("oak_log")); s.fill(3, -6, z, 3, 1, z, b("oak_log")); } }   // the pier
        tower(s, 30, -3, 20, 4, 22, Pal.of("white_concrete", "red_concrete", "red_concrete", "white_concrete", "glass", "sea_lantern", "spruce_planks", "red_concrete"), "flat");
        s.set(30, 20, 20, b("glowstone"));
    }

    public static void shipwreck(Builder s) {
        for (int x = -28; x <= 28; x++) {                                                              // a big ship lying on the sea floor, tilted and broken
            int tilt = x / 7, w = Math.max(2, 7 - Math.max(0, x - 18) / 2);
            if (x > 2 && x < 6) continue;
            for (int y = 0; y <= 7; y++) { int ww = (int) Math.round(w * (0.5 + y / 14.0)); if (s.r.nextInt(8) == 0) continue; s.set(x, y + tilt, -ww, b("dark_oak_planks")); s.set(x, y + tilt, ww, b("dark_oak_planks")); if (y == 0) s.fill(x, tilt, -ww, x, tilt, ww, b("dark_oak_planks")); }
            if (x % 3 != 0) s.fill(x, 7 + tilt, -w + 1, x, 7 + tilt, w - 1, b("spruce_planks"));
        }
        s.fill(-8, 8, 0, -8, 22, 0, b("dark_oak_log")); s.fill(-8, 14, -6, -8, 20, 6, b("white_wool"));
        for (int i = 0; i < 30; i++) s.set(-26 + s.r.nextInt(53), 1 + s.r.nextInt(3), -6 + s.r.nextInt(13), s.r.nextBoolean() ? b("seagrass") : b("kelp_plant"));
        s.chest(-20, 1 - 3, 0, L("shipwreck")); s.chest(0, 1, 2, L("shipwreck")); s.chest(16, 3, -2, L("shipwreck"));
        for (int i = 0; i < 3; i++) s.mob(-10 + i * 10, 10, 8, com.kiyamet.sea.ModSea.TYPES.get(com.kiyamet.sea.SeaKind.ZOMBIE_SHARK));
    }

    public static void survivorIsland(Builder s) {
        s.island(0, 0, 0, 20, 16, b("sand"), b("sandstone"));
        s.disc(0, 1, 0, 12, b("grass_block"));
        for (int i = 0; i < 6; i++) { int x = s.r.nextInt(20) - 10, z = s.r.nextInt(20) - 10; s.fill(x, 2, z, x, 7, z, b("jungle_log")); s.sphere(x, 8, z, 2.5, b("jungle_leaves"), 0); }
        s.fill(-4, 2, -4, 4, 2, 4, b("spruce_planks")); s.walls(-4, 3, -4, 4, 5, 4, b("oak_planks")); s.fill(-5, 6, -5, 5, 6, 5, b("dark_oak_planks")); door(s, 0, 2, -4, 1, 3, true);
        s.set(0, 3, 0, b("campfire")); s.chest(2, 3, 2, L("survivor_island")); s.chest(-2, 3, 2, L("survivor_island")); s.set(-2, 3, -2, b("crafting_table"));
        tower(s, 14, 1, 0, 3, 16, Pal.of("white_concrete", "red_concrete", "red_concrete", "white_concrete", "glass", "sea_lantern", "spruce_planks", "red_concrete"), "flat");
        s.chest(14, 10, 1, L("survivor_island"));
        for (int z = 20; z <= 30; z++) s.fill(-1, 0, z, 1, 0, z, b("spruce_planks"));
        s.mob(4, 3, 4, com.kiyamet.entity.ModEntities.ZOMBIES.get(com.kiyamet.entity.ZombieKind.RUNNER));
    }

    private Designs24() {}
}
