package com.kiyamet.skill;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.level.ServerPlayer;

/**
 * TWD 2.6: everything added since 2.3 feeds the skills. Hunting the new animals, riding the mammoth, flying and
 * sailing, surviving disasters, walking (and jumping) on the Moon.
 */
public final class Skills24 {
    public static void init() {
        ServerLivingEntityEvents.AFTER_DEATH.register((e, src) -> {
            if (!(src.getEntity() instanceof ServerPlayer p)) return;
            if (e instanceof com.kiyamet.sea.SeaAnimal sa && sa.kind != null) {
                switch (sa.kind) {
                    case SHARK -> { SkillManager.addXp(p, Skill.HUNTING, 140); SkillManager.addXp(p, Skill.SWIMMING, 60); }
                    case ZOMBIE_SHARK -> { SkillManager.addXp(p, Skill.HUNTING, 200); SkillManager.addXp(p, Skill.SWIMMING, 80); }
                    case WHALE -> SkillManager.addXp(p, Skill.HUNTING, 300);
                }
            }
            if (e instanceof com.kiyamet.sea.Mammoth) SkillManager.addXp(p, Skill.HUNTING, 250);
            if (e instanceof com.kiyamet.wild.WildAnimal w && w.kind == com.kiyamet.wild.WildKind.ELEPHANT) SkillManager.addXp(p, Skill.HUNTING, 250);
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            int t = server.getTickCount();
            if (t % 200 != 17) return;
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                if (!p.isAlive() || p.isSpectator()) continue;
                var v = p.getVehicle();
                if (v instanceof com.kiyamet.sea.Mammoth m) { SkillManager.addXp(p, Skill.ATHLETICS, 6); if (m.getControllingPassenger() == p) SkillManager.addXp(p, Skill.HUNTING, 3); }
                if (v instanceof com.kiyamet.vehicle.VehicleEntity ve && ve.getControllingPassenger() == p) {
                    if (ve.kind.flies()) SkillManager.addXp(p, Skill.ENGINEERING, 12);
                    else if (ve.kind.floats()) { SkillManager.addXp(p, Skill.SWIMMING, 6); SkillManager.addXp(p, Skill.ENGINEERING, 5); }
                    else SkillManager.addXp(p, Skill.ENGINEERING, 4);
                }
                if (com.kiyamet.space.Space.onMoon(p)) {
                    SkillManager.addXp(p, Skill.EXPLORATION, 10);
                    if (!p.onGround()) SkillManager.addXp(p, Skill.ACROBATICS, 6);           // low-gravity leaps
                    if (com.kiyamet.space.SpaceSuit.fullSuit(p)) SkillManager.addXp(p, Skill.SURVIVAL, 4);
                }
                if (p.level() == server.overworld() && com.kiyamet.season.Disasters.active(server.overworld()) != com.kiyamet.season.Disasters.Kind.NONE && p.level().canSeeSky(p.blockPosition()))
                    SkillManager.addXp(p, Skill.SURVIVAL, 15);                          // out in the storm and still standing
            }
        });
    }

    /** a disaster ended: everyone who lived through it learns from it */
    public static void survived(net.minecraft.server.MinecraftServer server) {
        for (ServerPlayer p : server.getPlayerList().getPlayers()) if (p.isAlive() && p.level() == server.overworld()) SkillManager.addXp(p, Skill.SURVIVAL, 400);
    }

    private Skills24() {}
}
