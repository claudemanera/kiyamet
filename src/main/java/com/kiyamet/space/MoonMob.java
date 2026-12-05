package com.kiyamet.space;

import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animatable.manager.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * TWD 2.6: what lives on the Moon. The Crater Crawler leaps across the low gravity at you from far away;
 * the Regolith Golem, a walking heap of Moon rock with helium glowing in its cracks, slams the ground.
 */
public class MoonMob extends Monster implements GeoEntity {
    public enum Kind {
        CRATER_CRAWLER("crater_crawler", "Crater Crawler", 34, 7, 0.3, 1.4f, 0.8f),
        REGOLITH_GOLEM("regolith_golem", "Regolith Golem", 140, 16, 0.2, 1.6f, 3.2f);
        public final String id, title; public final double hp, dmg, speed; public final float w, h;
        Kind(String id, String title, double hp, double dmg, double speed, float w, float h) { this.id = id; this.title = title; this.hp = hp; this.dmg = dmg; this.speed = speed; this.w = w; this.h = h; }
    }
    static final RawAnimation IDLE = RawAnimation.begin().thenLoop("misc.idle"), WALK = RawAnimation.begin().thenLoop("move.walk"), ATTACK = RawAnimation.begin().thenPlay("attack.swing");
    public final Kind kind;
    int special;
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public MoonMob(EntityType<? extends Monster> t, Level l, Kind k) { super(t, l); this.kind = k; xpReward = k == Kind.REGOLITH_GOLEM ? 30 : 12; }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.15, false));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 16));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, com.kiyamet.npc.HumanEntity.class, true));
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel l)) return;
        LivingEntity t = getTarget();
        if (special > 0) special--;
        if (t == null || !t.isAlive()) return;
        double d = distanceTo(t);
        if (kind == Kind.CRATER_CRAWLER && special == 0 && onGround() && d > 4 && d < 22) {
            // the leap: in the Moon's low gravity it flies a long way
            Vec3 v = t.position().subtract(position());
            Vec3 h = new Vec3(v.x, 0, v.z).normalize();
            setDeltaMovement(h.x * Math.min(1.4, d * 0.09), 0.55, h.z * Math.min(1.4, d * 0.09));
            hurtMarked = true;
            special = 70 + random.nextInt(40);
            playSound(SoundEvents.SPIDER_AMBIENT, 1f, 0.6f);
        }
        if (kind == Kind.REGOLITH_GOLEM && special == 0 && d < 5) {
            // the slam: everything close is thrown up
            special = 110;
            triggerAnim("main", "attack");
            l.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, com.kiyamet.registry.ModBlocks.MOON_REGOLITH.defaultBlockState()), getX(), getY() + 0.2, getZ(), 80, 2.5, 0.2, 2.5, 0.1);
            playSound(SoundEvents.GENERIC_EXPLODE.value(), 1.2f, 0.6f);
            for (LivingEntity e : l.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(5), e -> e != this && !(e instanceof MoonMob))) {
                e.hurtServer(l, damageSources().mobAttack(this), (float) kind.dmg * 0.7f);
                e.setDeltaMovement(e.getDeltaMovement().add(0, 0.9, 0));
                e.hurtMarked = true;
            }
        }
    }

    @Override
    public boolean doHurtTarget(ServerLevel l, net.minecraft.world.entity.Entity target) {
        triggerAnim("main", "attack");
        return super.doHurtTarget(l, target);
    }

    @Override protected SoundEvent getAmbientSound() { return kind == Kind.CRATER_CRAWLER ? SoundEvents.SILVERFISH_AMBIENT : SoundEvents.IRON_GOLEM_STEP; }
    @Override protected SoundEvent getHurtSound(net.minecraft.world.damagesource.DamageSource s) { return kind == Kind.CRATER_CRAWLER ? SoundEvents.SPIDER_HURT : SoundEvents.IRON_GOLEM_HURT; }
    @Override protected SoundEvent getDeathSound() { return kind == Kind.CRATER_CRAWLER ? SoundEvents.SPIDER_DEATH : SoundEvents.IRON_GOLEM_DEATH; }
    @Override public boolean causeFallDamage(double d, float m, net.minecraft.world.damagesource.DamageSource s) { return false; }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar c) {
        c.add(new AnimationController<MoonMob>("main", 4, s -> s.setAndContinue(s.isMoving() ? WALK : IDLE)).triggerableAnim("attack", ATTACK));
    }

    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }
}
