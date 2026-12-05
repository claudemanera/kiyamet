package com.kiyamet.space;

import com.kiyamet.npc.Shop;
import com.kiyamet.skill.Skill;
import com.kiyamet.skill.SkillManager;
import com.kiyamet.ui.PanelMenu;
import com.kiyamet.ui.Ui;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** TWD 2.5: build rocket engines, rocket parts, fuel, space suits and the rocket kit itself. */
public class AssemblyMenu extends PanelMenu {
    public record Craft(String result, int count, Skill skill, int level, String note, Object[] parts) {}
    static final List<Craft> ROCKET = List.of(
            new Craft("kiyamet:rocket_engine_mk1", 1, Skill.ENGINEERING, 600, "Lifts a rocket for a test flight - not to the Moon",
                    new Object[]{"minecraft:iron_block", 6, "kiyamet:metal_plate", 12, "minecraft:blast_furnace", 2, "kiyamet:circuit", 6, "kiyamet:fuel_canister", 4}),
            new Craft("kiyamet:rocket_engine_mk2", 1, Skill.ENGINEERING, 750, "Reaches the Moon in 10 days",
                    new Object[]{"kiyamet:steel_block", 8, "kiyamet:metal_plate", 16, "kiyamet:tech_core", 4, "kiyamet:circuit", 10, "minecraft:diamond", 6, "kiyamet:energy_core", 1}),
            new Craft("kiyamet:rocket_engine_mk3", 1, Skill.ENGINEERING, 900, "Reaches the Moon in 10 days on less fuel, with fewer breakdowns",
                    new Object[]{"kiyamet:steel_block", 12, "minecraft:netherite_ingot", 2, "kiyamet:tech_core", 8, "kiyamet:energy_core", 3, "minecraft:nether_star", 1}),
            new Craft("kiyamet:fuel_tank_segment", 1, Skill.ENGINEERING, 600, "The rocket needs 3",
                    new Object[]{"minecraft:iron_block", 4, "kiyamet:metal_plate", 8, "minecraft:bucket", 4, "minecraft:copper_block", 2}),
            new Craft("kiyamet:hull_segment", 1, Skill.BUILDING, 500, "The rocket needs 4",
                    new Object[]{"minecraft:iron_ingot", 16, "kiyamet:metal_plate", 6, "minecraft:white_concrete", 8, "minecraft:quartz_block", 2}),
            new Craft("kiyamet:rocket_capsule", 1, Skill.ENGINEERING, 700, "Seats you, your Rocket Engineer and two more",
                    new Object[]{"kiyamet:steel_block", 4, "minecraft:glass", 12, "kiyamet:circuit", 8, "kiyamet:tech_core", 2, "minecraft:white_wool", 6, "kiyamet:medkit", 2}),
            new Craft("kiyamet:nose_cone", 1, Skill.BUILDING, 550, "",
                    new Object[]{"minecraft:iron_ingot", 12, "kiyamet:metal_plate", 4, "minecraft:red_concrete", 4, "minecraft:lightning_rod", 1}),
            new Craft("kiyamet:landing_legs", 1, Skill.ENGINEERING, 650, "The upper stage lands on these and flies you home",
                    new Object[]{"kiyamet:steel_block", 3, "minecraft:piston", 4, "minecraft:iron_ingot", 12, "kiyamet:circuit", 2}),
            new Craft("kiyamet:launch_pad", 9, Skill.BUILDING, 450, "Lay them 3 x 3 on flat ground",
                    new Object[]{"minecraft:iron_block", 3, "minecraft:smooth_stone", 18, "minecraft:yellow_concrete", 4, "minecraft:black_concrete", 4}),
            new Craft("kiyamet:rocket_fuel", 2, Skill.ALCHEMY, 350, "8 fill a rocket with a Mk II engine, 6 with a Mk III",
                    new Object[]{"kiyamet:fuel_canister", 4, "minecraft:blaze_powder", 4, "minecraft:gunpowder", 6, "minecraft:glowstone_dust", 4}),
            new Craft("kiyamet:moon_rover_kit", 1, Skill.ENGINEERING, 700, "Six wheels for the Moon - runs on Helium Fuel Cells",
                    new Object[]{"kiyamet:moon_iron_ingot", 16, "kiyamet:metal_plate", 10, "kiyamet:circuit", 8, "kiyamet:helium_crystal", 4, "minecraft:black_wool", 6}),
            new Craft("kiyamet:helium_fuel_cell", 1, Skill.ALCHEMY, 450, "Moon fuel: 4 fill the lander for the trip home",
                    new Object[]{"kiyamet:helium_crystal", 4, "minecraft:copper_ingot", 4, "minecraft:redstone", 6, "minecraft:glass_bottle", 1}));
    static final List<Craft> SUIT = List.of(
            new Craft("kiyamet:space_helmet", 1, Skill.ENGINEERING, 550, "A glass visor and an air seal",
                    new Object[]{"minecraft:iron_ingot", 8, "minecraft:glass", 6, "minecraft:white_wool", 4, "kiyamet:circuit", 2, "minecraft:golden_helmet", 1}),
            new Craft("kiyamet:space_suit", 1, Skill.ENGINEERING, 600, "Up to 3 oxygen tanks plug into its back",
                    new Object[]{"minecraft:iron_ingot", 12, "minecraft:white_wool", 12, "minecraft:leather", 8, "kiyamet:circuit", 4, "kiyamet:metal_plate", 4}),
            new Craft("kiyamet:space_leggings", 1, Skill.ENGINEERING, 550, "",
                    new Object[]{"minecraft:iron_ingot", 10, "minecraft:white_wool", 10, "minecraft:leather", 6, "kiyamet:metal_plate", 2}),
            new Craft("kiyamet:space_boots", 1, Skill.ENGINEERING, 500, "",
                    new Object[]{"minecraft:iron_ingot", 6, "minecraft:white_wool", 4, "minecraft:leather", 4, "minecraft:slime_ball", 2}),
            new Craft("kiyamet:oxygen_tank", 1, Skill.SURVIVAL, 300, "5 minutes of air",
                    new Object[]{"minecraft:iron_ingot", 6, "minecraft:glass_bottle", 2, "minecraft:kelp", 8}),
            new Craft("kiyamet:large_oxygen_tank", 1, Skill.SURVIVAL, 500, "20 minutes of air",
                    new Object[]{"minecraft:iron_block", 2, "kiyamet:metal_plate", 2, "minecraft:kelp", 24, "minecraft:copper_ingot", 6}),
            new Craft("kiyamet:pressurized_oxygen_tank", 1, Skill.SURVIVAL, 750, "One hour of air",
                    new Object[]{"kiyamet:steel_block", 2, "kiyamet:tech_core", 1, "minecraft:heart_of_the_sea", 1, "minecraft:kelp", 48}),
            new Craft("kiyamet:oxygen_generator", 1, Skill.ENGINEERING, 650, "Fills the air for 12 blocks and refills suits",
                    new Object[]{"kiyamet:steel_block", 2, "kiyamet:circuit", 6, "kiyamet:energy_cell", 2, "minecraft:moss_block", 8, "minecraft:conduit", 1}),
            // 2.6: gear forged from the Moon
            new Craft("kiyamet:moon_iron_sword", 1, Skill.SWORDS, 400, "Light and hard - between diamond and netherite", new Object[]{"kiyamet:moon_iron_ingot", 2, "minecraft:stick", 1}),
            new Craft("kiyamet:moon_iron_pickaxe", 1, Skill.MINING, 400, "", new Object[]{"kiyamet:moon_iron_ingot", 3, "minecraft:stick", 2}),
            new Craft("kiyamet:moon_iron_axe", 1, Skill.WOODCUTTING, 400, "", new Object[]{"kiyamet:moon_iron_ingot", 3, "minecraft:stick", 2}),
            new Craft("kiyamet:moon_iron_shovel", 1, Skill.MINING, 300, "", new Object[]{"kiyamet:moon_iron_ingot", 1, "minecraft:stick", 2}),
            new Craft("kiyamet:moon_iron_helmet", 1, Skill.DEFENSE, 450, "Full set: the Lunar Step", new Object[]{"kiyamet:moon_iron_ingot", 5}),
            new Craft("kiyamet:moon_iron_chestplate", 1, Skill.DEFENSE, 500, "Full set: jump higher, fall softer", new Object[]{"kiyamet:moon_iron_ingot", 8}),
            new Craft("kiyamet:moon_iron_leggings", 1, Skill.DEFENSE, 480, "", new Object[]{"kiyamet:moon_iron_ingot", 7}),
            new Craft("kiyamet:moon_iron_boots", 1, Skill.DEFENSE, 450, "", new Object[]{"kiyamet:moon_iron_ingot", 4}),
            new Craft("kiyamet:lunar_blade", 1, Skill.SWORDS, 750, "Throws whatever it hits up into the sky", new Object[]{"kiyamet:moon_crystal", 4, "kiyamet:moon_iron_ingot", 4, "kiyamet:helium_crystal", 8}),
            new Craft("kiyamet:crystal_pickaxe", 1, Skill.MINING, 750, "Digs as fast as thought", new Object[]{"kiyamet:moon_crystal", 3, "kiyamet:moon_iron_ingot", 4, "kiyamet:helium_crystal", 6}));
    static final String[] KIT = {"kiyamet:fuel_tank_segment", "3", "kiyamet:hull_segment", "4", "kiyamet:rocket_capsule", "1", "kiyamet:nose_cone", "1", "kiyamet:landing_legs", "1"};
    static final String[] ENGINES = {"kiyamet:rocket_engine_mk3", "kiyamet:rocket_engine_mk2", "kiyamet:rocket_engine_mk1"};
    static final int[] SLOTS = {10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 22, 23, 24, 25, 28, 29, 30, 31, 32, 33, 34};

    private int page = 0;
    List<Craft> list() { return page == 0 ? ROCKET : SUIT; }

    public static void open(ServerPlayer p) {
        p.openMenu(new SimpleMenuProvider((id, inv, pl) -> new AssemblyMenu(id, inv, p), Component.literal("Rocket Assembly Table")));
    }

    private AssemblyMenu(int id, Inventory inv, ServerPlayer p) { super(id, inv, p); redraw(); }

    boolean has(Object[] parts) {
        for (int i = 0; i < parts.length; i += 2) if (Shop.count(player, (String) parts[i]) < (Integer) parts[i + 1]) return false;
        return true;
    }

    String engine() { for (String e : ENGINES) if (Shop.count(player, e) > 0) return e; return null; }

    boolean kitReady() {
        if (engine() == null) return false;
        for (int i = 0; i < KIT.length; i += 2) if (Shop.count(player, KIT[i]) < Integer.parseInt(KIT[i + 1])) return false;
        return true;
    }

    @Override
    protected void draw() {
        c.setItem(4, Ui.icon(Items.FIREWORK_ROCKET, Ui.text("Rocket Assembly Table", ChatFormatting.GOLD, ChatFormatting.BOLD),
                Ui.text("Engineering " + SkillManager.get(player).level(Skill.ENGINEERING) + " · Building " + SkillManager.get(player).level(Skill.BUILDING)
                        + " · Alchemy " + SkillManager.get(player).level(Skill.ALCHEMY) + " · Survival " + SkillManager.get(player).level(Skill.SURVIVAL), ChatFormatting.GRAY),
                Ui.text("Build the parts, then put the rocket kit together", ChatFormatting.DARK_GRAY)));
        for (int s : SLOTS) c.setItem(s, ItemStack.EMPTY);
        for (int i = 0; i < list().size(); i++) {
            Craft b = list().get(i);
            int lv = SkillManager.get(player).level(b.skill);
            boolean lvOk = lv >= b.level, parts = has(b.parts);
            List<Component> lore = new ArrayList<>();
            if (!b.note.isEmpty()) lore.add(Ui.text(b.note, ChatFormatting.AQUA));
            lore.add(Ui.text("Needs " + title(b.skill) + " " + b.level + " (you: " + lv + ")", lvOk ? ChatFormatting.GREEN : ChatFormatting.RED));
            for (int j = 0; j < b.parts.length; j += 2) {
                String id = (String) b.parts[j]; int n = (Integer) b.parts[j + 1], have = Shop.count(player, id);
                lore.add(Component.literal((have >= n ? "✔ " : "✘ ") + n + "× ").append(new ItemStack(Ui.item(id)).getHoverName()).append(" (" + have + ")")
                        .withStyle(have >= n ? ChatFormatting.GREEN : ChatFormatting.GRAY));
            }
            lore.add(Ui.text(lvOk && parts ? "Click to build!" : "Not ready yet", lvOk && parts ? ChatFormatting.YELLOW : ChatFormatting.DARK_GRAY));
            ItemStack icon = new ItemStack(Ui.item(b.result), b.count);
            c.setItem(SLOTS[i], Ui.glint(Ui.lore(icon, lore), lvOk && parts));
        }
        if (page == 0) {
            List<Component> lore = new ArrayList<>();
            String e = engine();
            lore.add(Ui.text("A rocket of about 40 blocks. Place the kit on the middle of a 3 x 3 launch pad.", ChatFormatting.AQUA));
            lore.add(Ui.text((e != null ? "✔ " : "✘ ") + "1 rocket engine (the best one you carry is used)", e != null ? ChatFormatting.GREEN : ChatFormatting.GRAY));
            for (int i = 0; i < KIT.length; i += 2) {
                int n = Integer.parseInt(KIT[i + 1]), have = Shop.count(player, KIT[i]);
                lore.add(Component.literal((have >= n ? "✔ " : "✘ ") + n + "× ").append(new ItemStack(Ui.item(KIT[i])).getHoverName()).append(" (" + have + ")")
                        .withStyle(have >= n ? ChatFormatting.GREEN : ChatFormatting.GRAY));
            }
            lore.add(Ui.text("Your Rocket Engineer must fly with you.", ChatFormatting.LIGHT_PURPLE));
            lore.add(Ui.text(kitReady() ? "Click to assemble!" : "Not ready yet", kitReady() ? ChatFormatting.YELLOW : ChatFormatting.DARK_GRAY));
            ItemStack k = new ItemStack(Ui.item("kiyamet:rocket_kit"));
            k.set(DataComponents.CUSTOM_NAME, Ui.text("Assemble the Rocket", ChatFormatting.GOLD, ChatFormatting.BOLD));
            c.setItem(40, Ui.glint(Ui.lore(k, lore), kitReady()));
        } else c.setItem(40, ItemStack.EMPTY);
        c.setItem(49, Ui.icon(Items.BARRIER, Ui.text("Close", ChatFormatting.RED)));
        c.setItem(51, page == 0 ? Ui.glint(Ui.icon(Ui.item("kiyamet:space_helmet"), Ui.text("Space suit, oxygen and Moon gear >", ChatFormatting.AQUA, ChatFormatting.BOLD)), true)
                : Ui.icon(Ui.item("kiyamet:rocket_engine_mk2"), Ui.text("< Rocket parts", ChatFormatting.YELLOW)));
    }

    static String title(Skill s) { String n = s.name().toLowerCase().replace('_', ' '); return Character.toUpperCase(n.charAt(0)) + n.substring(1); }

    @Override
    protected boolean click(int slot, ClickType type) {
        if (slot == 49) { player.closeContainer(); return false; }
        if (slot == 51) { page = 1 - page; return true; }
        if (slot == 40 && page == 0) {
            if (!kitReady()) return false;
            String e = engine();
            Shop.take(player, e, 1);
            for (int i = 0; i < KIT.length; i += 2) Shop.take(player, KIT[i], Integer.parseInt(KIT[i + 1]));
            Shop.give(player, Rocket.kit(e.endsWith("mk3") ? 3 : e.endsWith("mk2") ? 2 : 1));
            SkillManager.addXp(player, Skill.ENGINEERING, 600);
            SkillManager.addXp(player, Skill.BUILDING, 300);
            player.level().playSound(null, player.blockPosition(), SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.8f, 0.7f);
            player.level().playSound(null, player.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.8f, 1f);
            player.sendSystemMessage(Ui.text("✦ Rocket kit assembled! Lay a 3 x 3 launch pad and place the kit on its middle block.", ChatFormatting.GOLD));
            return true;
        }
        for (int i = 0; i < SLOTS.length; i++) {
            if (slot != SLOTS[i] || i >= list().size()) continue;
            Craft b = list().get(i);
            if (SkillManager.get(player).level(b.skill) < b.level || !has(b.parts)) return false;
            for (int j = 0; j < b.parts.length; j += 2) Shop.take(player, (String) b.parts[j], (Integer) b.parts[j + 1]);
            Shop.give(player, new ItemStack(Ui.item(b.result), b.count));
            SkillManager.addXp(player, b.skill, 40 + b.level / 3);
            player.level().playSound(null, player.blockPosition(), SoundEvents.SMITHING_TABLE_USE, SoundSource.BLOCKS, 0.8f, 1f);
            return true;
        }
        return false;
    }
}
