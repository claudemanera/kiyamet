package com.kiyamet.end;

import com.kiyamet.Kiyamet;
import com.kiyamet.registry.ModItems;
import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Blocks;

import java.util.*;

/**
 * TWD 2.4: the End Portal Shard. It drops from the Ender Dragon (and rarely from End structures).
 * Build a ring of obsidian of any shape (up to 64 x 64) on flat ground, hold the shard and right-click
 * the ring: the inside becomes an End portal. 10 portals per player, unlimited for the Sage of Creation.
 */
public final class PortalShard {
    public static final int LIMIT = 10, MAX_SPAN = 64;
    public static Item SHARD;
    public static final AttachmentType<Integer> OPENED = AttachmentRegistry.create(Kiyamet.id("portals_opened"),
            b -> b.initializer(() -> 0).persistent(Codec.INT).copyOnDeath());

    public static void init() {
        SHARD = ModItems.custom("end_portal_shard", p -> new Item(p.stacksTo(16).fireResistant().rarity(Rarity.EPIC)
                .component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true)));

        // the dragon leaves one shard for every player who fought it
        ServerLivingEntityEvents.AFTER_DEATH.register((dead, src) -> {
            if (!(dead instanceof EnderDragon) || !(dead.level() instanceof ServerLevel l)) return;
            boolean any = false;
            for (ServerPlayer p : l.players()) {
                if (p.distanceToSqr(dead) > 300 * 300) continue;
                give(p);
                any = true;
            }
            if (!any) l.addFreshEntity(new net.minecraft.world.entity.item.ItemEntity(l, dead.getX(), dead.getY(), dead.getZ(), new ItemStack(SHARD)));
        });

        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            if (hand != InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer p) || !(level instanceof ServerLevel l)) return InteractionResult.PASS;
            if (!p.getMainHandItem().is(SHARD)) return InteractionResult.PASS;
            BlockPos pos = hit.getBlockPos();
            if (!l.getBlockState(pos).is(Blocks.OBSIDIAN)) {
                p.displayClientMessage(Component.literal("Right-click a ring of obsidian with the shard.").withStyle(ChatFormatting.GRAY), true);
                return InteractionResult.FAIL;
            }
            boolean unlimited = com.kiyamet.creation.CreationSage.isSage(p) || p.isCreative();
            int used = p.getAttachedOrCreate(OPENED);
            if (!unlimited && used >= LIMIT) {
                p.displayClientMessage(Component.literal("You have opened all " + LIMIT + " of your portals. Only the Sage of Creation can open more.").withStyle(ChatFormatting.RED), false);
                return InteractionResult.FAIL;
            }
            Set<BlockPos> inside = interior(l, pos);
            if (inside == null) {
                p.displayClientMessage(Component.literal("The ring must be closed, flat, empty inside and at most " + MAX_SPAN + " blocks wide.").withStyle(ChatFormatting.RED), false);
                return InteractionResult.FAIL;
            }
            for (BlockPos b : inside) l.setBlock(b, Blocks.END_PORTAL.defaultBlockState(), 3);
            if (!p.isCreative()) p.getMainHandItem().shrink(1);
            if (!unlimited) p.setAttached(OPENED, used + 1);
            com.kiyamet.skill.SkillManager.addXp(p, com.kiyamet.skill.Skill.BUILDING, 500);
            com.kiyamet.skill.SkillManager.addXp(p, com.kiyamet.skill.Skill.ENGINEERING, 200);
            BlockPos c = center(inside);
            l.playSound(null, c, SoundEvents.END_PORTAL_SPAWN, SoundSource.BLOCKS, 1f, 1f);
            l.sendParticles(ParticleTypes.PORTAL, c.getX() + 0.5, c.getY() + 0.6, c.getZ() + 0.5, 300, Math.sqrt(inside.size()) / 2, 0.5, Math.sqrt(inside.size()) / 2, 0.4);
            l.sendParticles(ParticleTypes.END_ROD, c.getX() + 0.5, c.getY() + 1, c.getZ() + 0.5, 80, 1, 2, 1, 0.1);
            String left = unlimited ? "no limit" : (LIMIT - used - 1) + " left";
            p.displayClientMessage(Component.literal("✦ An End portal opens (" + inside.size() + " blocks, " + left + ")").withStyle(ChatFormatting.LIGHT_PURPLE), false);
            return InteractionResult.SUCCESS;
        });
    }

    static void give(ServerPlayer p) {
        ItemStack s = new ItemStack(SHARD);
        if (!p.getInventory().add(s)) p.drop(s, false);
        p.displayClientMessage(Component.literal("✦ The dragon's heart broke into an End Portal Shard.").withStyle(ChatFormatting.LIGHT_PURPLE), false);
    }

    /** the air cells enclosed by obsidian next to the clicked frame block, on the same layer; null if not closed */
    static Set<BlockPos> interior(ServerLevel l, BlockPos frame) {
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockPos start = frame.relative(d);
            if (!l.getBlockState(start).isAir()) continue;
            Set<BlockPos> seen = new HashSet<>();
            ArrayDeque<BlockPos> q = new ArrayDeque<>();
            q.add(start); seen.add(start);
            boolean ok = true;
            int minX = start.getX(), maxX = minX, minZ = start.getZ(), maxZ = minZ;
            while (!q.isEmpty() && ok) {
                BlockPos b = q.poll();
                minX = Math.min(minX, b.getX()); maxX = Math.max(maxX, b.getX());
                minZ = Math.min(minZ, b.getZ()); maxZ = Math.max(maxZ, b.getZ());
                if (maxX - minX >= MAX_SPAN || maxZ - minZ >= MAX_SPAN) { ok = false; break; }
                for (Direction e : Direction.Plane.HORIZONTAL) {
                    BlockPos n = b.relative(e);
                    if (seen.contains(n)) continue;
                    var st = l.getBlockState(n);
                    if (st.is(Blocks.OBSIDIAN)) continue;
                    if (!st.isAir()) { ok = false; break; }
                    seen.add(n); q.add(n);
                }
            }
            if (ok && !seen.isEmpty()) return seen;
        }
        return null;
    }

    static BlockPos center(Set<BlockPos> s) {
        long x = 0, y = 0, z = 0;
        for (BlockPos b : s) { x += b.getX(); y += b.getY(); z += b.getZ(); }
        return new BlockPos((int) (x / s.size()), (int) (y / s.size()), (int) (z / s.size()));
    }

    private PortalShard() {}
}
