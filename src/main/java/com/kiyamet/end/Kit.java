package com.kiyamet.end;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.state.BlockState;

import static com.kiyamet.end.Builder.AIR;
import static com.kiyamet.end.Builder.b;

/** Shared pieces for the 2.4 structures: towers, halls, domes, bridges, stairs, and furnished rooms. */
public final class Kit {
    /** a palette: walls, bricks, accent trim, pillars, glass, lights, floor, roof */
    public record Pal(BlockState wall, BlockState brick, BlockState accent, BlockState pillar, BlockState glass, BlockState light, BlockState floor, BlockState roof) {
        public static Pal of(String wall, String brick, String accent, String pillar, String glass, String light, String floor, String roof) {
            return new Pal(b(wall), b(brick), b(accent), b(pillar), b(glass), b(light), b(floor), b(roof));
        }
    }

    // ---------------------------------------------------------------- shapes
    /** a round tower: wall ring, floors every 8, windows, a spiral stair, and a roof (cone, flat with battlements, or dome) */
    public static void tower(Builder s, int cx, int y, int cz, int r, int h, Pal p, String roof) {
        s.cyl(cx, y, cz, r, h, p.wall, true);
        s.disc(cx, y, cz, r - 0.6, p.floor);
        for (int yy = y + 8; yy < y + h; yy += 8) { s.ring(cx, yy, cz, r + 0.4, r - 1.2, p.accent); s.disc(cx, yy, cz, r - 1.2, p.floor); s.set(cx + r - 2, yy, cz, AIR); s.set(cx + r - 2, yy, cz + 1, AIR); }
        for (int yy = y + 3; yy < y + h - 2; yy += 8)
            for (int k = 0; k < 4; k++) { int dx = k == 0 ? r : k == 1 ? -r : 0, dz = k == 2 ? r : k == 3 ? -r : 0; s.set(cx + dx, yy, cz + dz, p.glass); s.set(cx + dx, yy + 1, cz + dz, p.glass); }
        for (int yy = y + 1; yy < y + h; yy++) { double a = yy * 0.55; s.set(cx + (int) Math.round(Math.cos(a) * (r - 2)), yy, cz + (int) Math.round(Math.sin(a) * (r - 2)), p.pillar); }
        s.set(cx, y + 1, cz, p.light);
        int top = y + h;
        switch (roof) {
            case "cone" -> { for (int k = 0; k <= r + 1; k++) s.ring(cx, top + k, cz, r + 1.2 - k, r - k - 0.2, p.roof); s.set(cx, top + r + 2, cz, p.light); }
            case "dome" -> { for (int x = -r - 1; x <= r + 1; x++) for (int yy = 0; yy <= r + 1; yy++) for (int z = -r - 1; z <= r + 1; z++) { double d = Math.sqrt(x * x + yy * yy + z * z); if (d <= r + 0.6 && d >= r - 0.5) s.set(cx + x, top + yy, cz + z, p.roof); } s.set(cx, top + r + 1, cz, p.light); }
            default -> { s.disc(cx, top, cz, r + 0.6, p.floor); for (int a = 0; a < 360; a += 30) s.set(cx + (int) Math.round(Math.cos(Math.toRadians(a)) * (r + 0.6)), top + 1, cz + (int) Math.round(Math.sin(Math.toRadians(a)) * (r + 0.6)), p.pillar); s.set(cx, top + 1, cz, p.light); }
        }
    }

    /** a rectangular hall: floor, walls with pillars and windows, a roof slab, lights inside */
    public static void hall(Builder s, int x0, int y, int z0, int x1, int z1, int h, Pal p) {
        s.fill(x0, y, z0, x1, y, z1, p.floor);
        s.walls(x0, y + 1, z0, x1, y + h, z1, p.wall);
        s.fill(x0, y + h + 1, z0, x1, y + h + 1, z1, p.roof);
        for (int x = x0; x <= x1; x += 4) { s.fill(x, y + 1, z0, x, y + h, z0, p.pillar); s.fill(x, y + 1, z1, x, y + h, z1, p.pillar); }
        for (int z = z0; z <= z1; z += 4) { s.fill(x0, y + 1, z, x0, y + h, z, p.pillar); s.fill(x1, y + 1, z, x1, y + h, z, p.pillar); }
        for (int x = x0 + 2; x < x1; x += 4) { s.fill(x, y + 2, z0, x, y + h - 1, z0, p.glass); s.fill(x, y + 2, z1, x, y + h - 1, z1, p.glass); }
        s.walls(x0, y + h, z0, x1, y + h, z1, p.accent);
        for (int x = x0 + 3; x < x1; x += 5) for (int z = z0 + 3; z < z1; z += 5) s.set(x, y + h, z, p.light);
    }

    public static void door(Builder s, int x, int y, int z, int w, int h, boolean alongX) {
        for (int i = -w / 2; i <= w / 2; i++) for (int k = 1; k <= h; k++) s.set(alongX ? x + i : x, y + k, alongX ? z : z + i, AIR);
    }

    public static void dome(Builder s, int cx, int y, int cz, int r, BlockState shell, BlockState glass) {
        for (int x = -r; x <= r; x++) for (int yy = 0; yy <= r; yy++) for (int z = -r; z <= r; z++) {
            double d = Math.sqrt(x * x + yy * yy + z * z);
            if (d <= r && d >= r - 1) s.set(cx + x, y + yy, cz + z, (x == 0 || z == 0 || yy < 2) ? shell : glass);
        }
    }

    /** a straight bridge with side walls and a light every few blocks; cracked = with gaps */
    public static void bridge(Builder s, int x0, int y0, int z0, int x1, int y1, int z1, Pal p, boolean cracked) {
        int n = Math.max(Math.abs(x1 - x0), Math.abs(z1 - z0));
        for (int i = 0; i <= n; i++) {
            int x = x0 + (x1 - x0) * i / Math.max(1, n), z = z0 + (z1 - z0) * i / Math.max(1, n), y = y0 + (y1 - y0) * i / Math.max(1, n);
            if (cracked && s.r.nextInt(9) == 0) continue;
            boolean ax = Math.abs(x1 - x0) >= Math.abs(z1 - z0);
            for (int w = -1; w <= 1; w++) s.set(ax ? x : x + w, y, ax ? z + w : z, p.floor);
            for (int w : new int[]{-2, 2}) { s.set(ax ? x : x + w, y, ax ? z + w : z, p.brick); s.set(ax ? x : x + w, y + 1, ax ? z + w : z, i % 6 == 0 ? p.light : p.wall); }
            s.set(x, y - 1, z, p.accent);
        }
    }

    public static void pillarRing(Builder s, int cx, int y, int cz, double r, int n, int h, Pal p) {
        for (int k = 0; k < n; k++) {
            double a = Math.toRadians(k * 360.0 / n);
            int x = cx + (int) Math.round(Math.cos(a) * r), z = cz + (int) Math.round(Math.sin(a) * r);
            s.fill(x, y + 1, z, x, y + h, z, p.pillar); s.set(x, y + h + 1, z, p.light);
        }
    }

    // ---------------------------------------------------------------- furnished rooms (inside a hall from x0..x1, z0..z1 at floor y)
    public static void library(Builder s, int x0, int y, int z0, int x1, int z1, String loot) {
        BlockState shelf = b("bookshelf"), chis = b("chiseled_bookshelf"), lect = b("lectern"), ench = b("enchanting_table"), carpet = b("red_carpet"), lamp = b("lantern");
        for (int x = x0 + 1; x < x1; x += 3) for (int z = z0 + 2; z < z1 - 1; z++) if ((z - z0) % 5 != 0) { s.set(x, y + 1, z, shelf); s.set(x, y + 2, z, (x + z) % 3 == 0 ? chis : shelf); s.set(x, y + 3, z, shelf); }
        int cx = (x0 + x1) / 2, cz = (z0 + z1) / 2;
        s.fill(cx - 2, y + 1, cz - 2, cx + 2, y + 1, cz + 2, AIR); s.set(cx, y + 1, cz, ench);
        for (int i = -2; i <= 2; i++) { s.set(cx + i, y + 1, cz - 3, shelf); s.set(cx + i, y + 1, cz + 3, shelf); }
        s.set(x0 + 1, y + 1, z0 + 1, lect); s.set(x1 - 1, y + 1, z1 - 1, lect);
        s.fill(cx - 1, y + 1, z0 + 1, cx + 1, y + 1, z0 + 1, carpet);
        s.chest(x0 + 1, y + 1, z1 - 1, loot); s.chest(x1 - 1, y + 1, z0 + 1, loot);
        s.set(cx, y + 4, cz, lamp);
    }

    public static void forge(Builder s, int x0, int y, int z0, int x1, int z1, String loot) {
        BlockState anvil = b("anvil"), smith = b("smithing_table"), blast = b("blast_furnace"), grind = b("grindstone"), lava = b("lava"), cauld = b("lava_cauldron"), iron = b("iron_block"), chain = b("iron_chain");
        for (int x = x0 + 1; x < x1; x += 2) { s.set(x, y + 1, z0 + 1, blast); s.set(x, y + 2, z0 + 1, blast); }
        int cx = (x0 + x1) / 2, cz = (z0 + z1) / 2;
        s.fill(cx - 1, y, cz - 1, cx + 1, y, cz + 1, lava); s.walls(cx - 2, y + 1, cz - 2, cx + 2, y + 1, cz + 2, iron); s.fill(cx - 1, y + 1, cz - 1, cx + 1, y + 1, cz + 1, AIR);
        s.set(x0 + 2, y + 1, z1 - 2, anvil); s.set(x0 + 4, y + 1, z1 - 2, smith); s.set(x1 - 2, y + 1, z1 - 2, grind); s.set(x1 - 4, y + 1, z1 - 2, cauld);
        s.set(x0 + 2, y + 1, cz, anvil); s.set(x1 - 2, y + 1, cz, smith);
        s.chest(x0 + 1, y + 1, z1 - 1, loot); s.chest(x1 - 1, y + 1, z1 - 1, loot);
    }

    public static void alchemy(Builder s, int x0, int y, int z0, int x1, int z1, String loot) {
        BlockState brew = b("brewing_stand"), cauld = b("water_cauldron"), shelf = b("bookshelf"), wart = b("soul_sand"), flower = b("flower_pot");
        for (int x = x0 + 2; x < x1 - 1; x += 3) { s.set(x, y + 1, z0 + 1, brew); s.set(x + 1, y + 1, z0 + 1, cauld); }
        for (int z = z0 + 2; z < z1 - 1; z++) { s.set(x0 + 1, y + 1, z, shelf); s.set(x0 + 1, y + 2, z, shelf); }
        for (int x = x0 + 3; x < x1 - 2; x += 2) { s.set(x, y, z1 - 2, wart); s.set(x, y + 1, z1 - 2, b("nether_wart")); }
        s.chest(x1 - 1, y + 1, z0 + 1, loot); s.chest(x1 - 1, y + 1, z1 - 1, loot);
        s.set((x0 + x1) / 2, y + 1, (z0 + z1) / 2, flower);
    }

    public static void treasury(Builder s, int x0, int y, int z0, int x1, int z1, String loot, boolean rich) {
        BlockState gold = b("gold_block"), raw = b("raw_gold_block"), dia = b("diamond_block"), em = b("emerald_block"), bars = b("iron_bars");
        for (int x = x0 + 1; x < x1; x++) for (int z = z0 + 1; z < z1; z++) if (s.r.nextInt(4) == 0) s.set(x, y + 1, z, s.r.nextInt(5) == 0 && rich ? dia : s.r.nextInt(4) == 0 ? em : s.r.nextBoolean() ? gold : raw);
        int cx = (x0 + x1) / 2, cz = (z0 + z1) / 2;
        s.fill(cx - 1, y + 1, cz - 1, cx + 1, y + 2, cz + 1, AIR);
        s.chest(cx, y + 1, cz, loot); s.chest(cx + 1, y + 1, cz, loot); s.chest(cx - 1, y + 1, cz, loot);
        s.walls(cx - 2, y + 1, cz - 2, cx + 2, y + 3, cz + 2, bars); s.set(cx, y + 1, cz - 2, AIR); s.set(cx, y + 2, cz - 2, AIR);
    }

    public static void barracks(Builder s, int x0, int y, int z0, int x1, int z1, String loot, String bedColor) {
        BlockState bed = b(bedColor + "_wool"), sheet = b(bedColor + "_carpet"), barrel = b("barrel");
        for (int x = x0 + 1; x < x1; x += 2) { s.set(x, y + 1, z0 + 1, bed); s.set(x, y + 2, z0 + 1, sheet); s.set(x, y + 1, z0 + 2, bed); }
        for (int x = x0 + 1; x < x1; x += 3) s.set(x, y + 1, z1 - 1, barrel);
        s.chest(x1 - 1, y + 1, (z0 + z1) / 2, loot); s.chest(x0 + 1, y + 1, (z0 + z1) / 2, loot);
    }

    public static void throne(Builder s, int cx, int y, int cz, Pal p, String loot) {
        BlockState carpet = b("purple_carpet");
        s.fill(cx - 2, y + 1, cz - 2, cx + 2, y + 1, cz + 2, p.brick);
        s.fill(cx - 1, y + 2, cz, cx + 1, y + 2, cz, p.brick); s.fill(cx - 1, y + 2, cz + 1, cx + 1, y + 5, cz + 1, p.pillar); s.set(cx, y + 6, cz + 1, p.light);
        for (int z = cz - 10; z < cz - 2; z++) s.set(cx, y + 1, z, carpet);
        s.chest(cx - 2, y + 2, cz + 1, loot); s.chest(cx + 2, y + 2, cz + 1, loot);
    }

    public static void mobs(Builder s, EntityType<? extends Mob> t, int n, int x0, int y, int z0, int x1, int z1) {
        for (int i = 0; i < n; i++) s.mob(x0 + s.r.nextInt(Math.max(1, x1 - x0)), y, z0 + s.r.nextInt(Math.max(1, z1 - z0)), t);
    }

    private Kit() {}
}
