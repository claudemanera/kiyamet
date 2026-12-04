package com.kiyamet.sea;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.control.SmoothSwimmingLookControl;
import net.minecraft.world.entity.ai.control.SmoothSwimmingMoveControl;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomSwimmingGoal;
import net.minecraft.world.entity.ai.goal.TryFindWaterGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.navigation.WaterBoundPathNavigation;
import net.minecraft.world.entity.animal.fish.WaterAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animatable.manager.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/** Sharks hunt anything in the water; walker sharks also infect; whales drift, sing and blow water. */
public class SeaAnimal extends WaterAnimal implements GeoEntity {
    static final RawAnimation SWIM = RawAnimation.begin().thenLoop("move.swim"), IDLE = RawAnimation.begin().thenLoop("misc.idle"), BITE = RawAnimation.begin().thenPlay("attack.bite");
    public final SeaKind kind;
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public SeaAnimal(EntityType<? extends WaterAnimal> type, Level level, SeaKind kind) {
        super(type, level);
        this.kind = kind;
        moveControl = new SmoothSwimmingMoveControl(this, 85, 10, 0.02f, 0.1f, true);
        lookControl = new SmoothSwimmingLookControl(this, 10);
        xpReward = kind == null || kind.hostile ? 10 : 25;
    }

    SeaKind kindSafe() {
        if (kind != null) return kind;
        for (SeaKind k : SeaKind.values()) if (ModSea.TYPES.get(k) == getType()) return k;
        return SeaKind.SHARK;
    }

    @Override
    protected void registerGoals() {
        SeaKind k = kindSafe();
        goalSelector.addGoal(0, new TryFindWaterGoal(this));
        if (k.hostile) {
            goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.3, true));
            targetSelector.addGoal(1, new HurtByTargetGoal(this));
            targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, (e, l) -> e.isInWater()));
            targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, LivingEntity.class, 20, true, false,
                    (e, l) -> e.isInWater() && !(e instanceof SeaAnimal) && (e instanceof com.kiyamet.npc.HumanEntity || e instanceof net.minecraft.world.entity.animal.Animal)));
        }
        goalSelector.addGoal(4, new RandomSwimmingGoal(this, 1.0, 10));
        goalSelector.addGoal(5, new RandomLookAroundGoal(this));
    }

    @Override protected PathNavigation createNavigation(Level l) { return new WaterBoundPathNavigation(this, l); }

    @Override
    protected void travelInWater(Vec3 in, double gravity, boolean falling, double y) {
        moveRelative(getSpeed(), in);
        move(MoverType.SELF, getDeltaMovement());
        setDeltaMovement(getDeltaMovement().scale(0.9));
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel sl) || kind == null) return;
        if (kind == SeaKind.WHALE && tickCount % 200 == 0 && random.nextBoolean()) {                 // blowing water at the surface, and singing
            if (!level().getFluidState(blockPosition().above(2)).isEmpty()) setDeltaMovement(getDeltaMovement().add(0, 0.25, 0));
            else sl.sendParticles(ParticleTypes.SPLASH, getX(), getY() + kind.height + 0.4, getZ(), 60, 0.3, 1.5, 0.3, 0.3);
            playSound(net.minecraft.sounds.SoundEvents.CONDUIT_AMBIENT, 2.5f, 0.35f);
        }
        if (kind.zombie && tickCount % 15 == 0) sl.sendParticles(ParticleTypes.SQUID_INK, getX(), getY() + 0.5, getZ(), 1, 0.4, 0.2, 0.4, 0.0);
        if (kind == SeaKind.SHARK && getTarget() != null && tickCount % 40 == 0) playSound(net.minecraft.sounds.SoundEvents.DOLPHIN_ATTACK, 1f, 0.5f);
    }

    @Override
    public boolean doHurtTarget(ServerLevel level, Entity target) {
        boolean hit = super.doHurtTarget(level, target);
        if (hit) {
            triggerAnim("main", "bite");
            if (target instanceof LivingEntity le) le.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 1));          // the bite holds you under
            if (kind.zombie && target instanceof ServerPlayer p) com.kiyamet.world.Infection.onZombieHit(p, com.kiyamet.entity.ZombieKind.TOXIC);
        }
        return hit;
    }

    @Override public int getMaxAirSupply() { return kind == SeaKind.WHALE ? 9600 : 4800; }
    @Override public boolean removeWhenFarAway(double d) { return kind != SeaKind.WHALE && super.removeWhenFarAway(d); }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar c) {
        c.add(new AnimationController<SeaAnimal>("main", 6, s -> s.setAndContinue(s.isMoving() ? SWIM : IDLE)).triggerableAnim("bite", BITE));
    }

    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }
}
