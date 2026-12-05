package com.kiyamet.element;

import com.kiyamet.Kiyamet;
import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/**
 * TWD 2.6: the fourteen elements live in four worlds, and are won one after another.
 * Nether: Flame, Fire, Smoke, Shadow. Earth: Electric, Lightning, Thunder. End islands: Water, Earth, Ice, Metal.
 * Moon: Air, Wind, Spirit. The first is Flame; each sage and temple opens only once the element before it is yours.
 */
public final class ElementWorlds {
    public static final List<Element> ORDER = List.of(Element.FLAME, Element.FIRE, Element.SMOKE, Element.SHADOW,
            Element.ELECTRIC, Element.LIGHTNING, Element.THUNDER,
            Element.WATER, Element.EARTH, Element.ICE, Element.METAL,
            Element.AIR, Element.WIND, Element.SPIRIT);
    /** elements whose lord this player has beaten */
    public static final AttachmentType<List<String>> CLEARED = AttachmentRegistry.create(Kiyamet.id("elements_cleared"),
            b -> b.initializer(List::of).persistent(Codec.STRING.listOf()).copyOnDeath());

    public static ResourceKey<Level> home(Element e) {
        return switch (e) {
            case FLAME, FIRE, SMOKE, SHADOW -> Level.NETHER;
            case WATER, EARTH, ICE, METAL -> Level.END;
            case AIR, WIND, SPIRIT -> com.kiyamet.space.Space.MOON;
            default -> Level.OVERWORLD;
        };
    }

    public static String world(Element e) {
        ResourceKey<Level> h = home(e);
        return h == Level.NETHER ? "the Nether" : h == Level.END ? "the End islands" : h == Level.OVERWORLD ? "the Overworld" : "the Moon";
    }

    public static ServerLevel level(MinecraftServer s, Element e) { ServerLevel l = s.getLevel(home(e)); return l != null ? l : s.overworld(); }

    public static List<String> cleared(ServerPlayer p) { return p.getAttachedOrElse(CLEARED, List.of()); }
    public static boolean isCleared(ServerPlayer p, Element e) { return cleared(p).contains(e.id); }

    /** open to this player? the first always; the rest once the one before is cleared */
    public static boolean unlocked(ServerPlayer p, Element e) {
        if (p.isCreative()) return true;
        int i = ORDER.indexOf(e);
        return i <= 0 || isCleared(p, ORDER.get(i - 1));
    }

    public static Element previous(Element e) { int i = ORDER.indexOf(e); return i <= 0 ? null : ORDER.get(i - 1); }

    /** the next element this player should go for */
    public static Element next(ServerPlayer p) {
        for (Element e : ORDER) if (!isCleared(p, e)) return e;
        return null;
    }

    public static void clear(ServerPlayer p, Element e) {
        if (isCleared(p, e)) return;
        List<String> c = new ArrayList<>(cleared(p)); c.add(e.id); p.setAttached(CLEARED, List.copyOf(c));
        p.connection.send(new ClientboundSetTitleTextPacket(Component.literal(e.title.toUpperCase() + " ELEMENT").withStyle(e.fmt, ChatFormatting.BOLD)));
        Element n = next(p);
        p.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal(n == null ? "All fourteen are yours" : "Next: " + n.title + " - in " + world(n)).withStyle(ChatFormatting.GRAY)));
        p.level().playSound(null, p.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1f, 1f);
        if (n != null) p.sendSystemMessage(Component.literal("✦ The " + n.title + " Sage now waits for you in " + world(n) + ". Use a Torn Sage Map to find them.").withStyle(n.fmt));
        com.kiyamet.skill.SkillManager.addXp(p, com.kiyamet.skill.Skill.EXPLORATION, 3000);
    }

    /** where the temple stands in its own world */
    public static BlockPos templePos(long seed, Element e) {
        Random r = new Random(seed * 31 + e.ordinal() * 7919L);
        double a = Math.toRadians(e.ordinal() * (360.0 / 14) + r.nextDouble() * 18);
        int k = (e.ordinal() * 5 + 3) % 14;
        int d = switch (home(e).identifier().getPath()) {
            case "the_nether" -> 600 + k * 300 + r.nextInt(200);              // 0.6k .. 4.7k
            case "the_end" -> 1600 + k * 350 + r.nextInt(300);                // the outer islands
            case "moon" -> 700 + k * 220 + r.nextInt(200);
            default -> 4000 + k * 2900 + r.nextInt(1200);
        };
        return new BlockPos((int) (Math.cos(a) * d), 0, (int) (Math.sin(a) * d));
    }

    public static BlockPos sagePos(long seed, Element e) {
        Random r = new Random(seed * 17 + e.ordinal() * 104729L);
        double a = Math.toRadians(e.ordinal() * (360.0 / 14) + 40 + r.nextDouble() * 30);
        int k = (e.ordinal() * 3) % 14;
        int d = switch (home(e).identifier().getPath()) {
            case "the_nether" -> 160 + k * 60 + r.nextInt(80);
            case "the_end" -> 1150 + k * 60 + r.nextInt(100);
            case "moon" -> 250 + k * 70 + r.nextInt(80);
            default -> 900 + k * 450 + r.nextInt(400);
        };
        return new BlockPos((int) (Math.cos(a) * d), 0, (int) (Math.sin(a) * d));
    }

    /** the force that keeps a locked temple shut */
    static void ward(ServerPlayer p, Element e, BlockPos temple) {
        Vec3 away = p.position().subtract(temple.getX() + 0.5, p.getY(), temple.getZ() + 0.5);
        if (away.lengthSqr() < 0.01) away = new Vec3(1, 0, 0);
        away = away.normalize();
        p.setDeltaMovement(away.x * 1.6, 0.5, away.z * 1.6);
        p.hurtMarked = true;
        Element prev = previous(e);
        p.displayClientMessage(Component.literal("✦ The Temple of " + e.title + " is sealed. Master the " + (prev == null ? "" : prev.title + " ") + "element first.").withStyle(e.fmt), true);
        ((ServerLevel) p.level()).sendParticles(net.minecraft.core.particles.ParticleTypes.END_ROD, p.getX(), p.getY() + 1, p.getZ(), 20, 0.6, 0.8, 0.6, 0.05);
    }

    public static void init() {
        // beating an element's lord makes that element yours
        ServerLivingEntityEvents.AFTER_DEATH.register((dead, src) -> {
            if (!(dead instanceof com.kiyamet.boss.BossEntity b) || !(dead.level() instanceof ServerLevel l)) return;
            String k = b.kind.name();
            if (!k.endsWith("_LORD")) return;
            Element e;
            try { e = Element.valueOf(k.substring(0, k.length() - 5)); } catch (IllegalArgumentException x) { return; }
            for (ServerPlayer p : l.players()) if (p.distanceToSqr(dead) < 96 * 96) clear(p, e);
        });
        CommandRegistrationCallback.EVENT.register((d, ctx, env) -> d.register(Commands.literal("twd")
                .then(Commands.literal("elements").executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    p.sendSystemMessage(Component.literal("— The fourteen elements —").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
                    for (Element e : ORDER) {
                        boolean done = isCleared(p, e), open = unlocked(p, e);
                        MutableComponent line = Component.literal((done ? "✔ " : open ? "► " : "✘ ") + e.title).withStyle(done ? ChatFormatting.GREEN : open ? e.fmt : ChatFormatting.DARK_GRAY);
                        line.append(Component.literal("  · " + world(e) + (done ? "" : open ? "  (open now)" : "  (sealed)")).withStyle(ChatFormatting.GRAY));
                        p.sendSystemMessage(line);
                    }
                    return 1;
                }))
                .then(Commands.literal("unlockelements").executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    if (!p.isCreative()) return 0;
                    List<String> all = new ArrayList<>(); for (Element e : ORDER) all.add(e.id);
                    p.setAttached(CLEARED, List.copyOf(all));
                    c.getSource().sendSuccess(() -> Component.literal("All fourteen elements marked as cleared."), false);
                    return 1;
                }))));
    }

    private ElementWorlds() {}
}
