package com.kiyamet.sea;

import com.kiyamet.npc.HumanEntity;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.equine.AbstractChestedHorse;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animatable.manager.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * 2.4: the woolly mammoth of the snowy lands. Tame it like a horse (ride it until it calms, feed it wheat and hay),
 * put an ordinary saddle on it, give it a chest for 15 slots of cargo. Four can ride: you in front, and up to three
 * companions who climb on by themselves when you mount and come down when you do.
 */
public class Mammoth extends AbstractChestedHorse implements GeoEntity {
    static final RawAnimation IDLE = RawAnimation.begin().thenLoop("misc.idle"), WALK = RawAnimation.begin().thenLoop("move.walk"), RUN = RawAnimation.begin().thenLoop("move.run");
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    /** seats: x (right), y (up), z (forward) in blocks */
    static final float[][] SEATS = {{0f, 3.8f, 0.75f}, {0.45f, 3.25f, -0.12f}, {-0.45f, 3.25f, -0.12f}, {0f, 3.25f, -0.74f}};

    public Mammoth(EntityType<? extends AbstractChestedHorse> type, Level level) { super(type, level); }

    public static AttributeSupplier.Builder attributes() {
        return createBaseChestedHorseAttributes().add(Attributes.MAX_HEALTH, 160).add(Attributes.MOVEMENT_SPEED, 0.2).add(Attributes.JUMP_STRENGTH, 0.45)
                .add(Attributes.ARMOR, 10).add(Attributes.KNOCKBACK_RESISTANCE, 1.0).add(Attributes.STEP_HEIGHT, 1.6).add(Attributes.ATTACK_DAMAGE, 14).add(Attributes.FOLLOW_RANGE, 24);
    }

    @Override protected void randomizeAttributes(RandomSource r) { }                                   // every mammoth is the same mighty beast
    @Override public int getInventoryColumns() { return 5; }
    @Override public boolean isFood(ItemStack s) { return s.is(Items.WHEAT) || s.is(Items.HAY_BLOCK) || s.is(Items.APPLE) || s.is(Items.SUGAR) || s.is(Items.GOLDEN_CARROT) || s.is(Items.SWEET_BERRIES); }
    @Override public boolean canMate(Animal other) { return false; }
    @Override public AgeableMob getBreedOffspring(ServerLevel l, AgeableMob other) { return null; }
    @Override protected boolean canAddPassenger(Entity e) { return getPassengers().size() < SEATS.length; }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity e, EntityDimensions dims, float scale) {
        int i = Math.max(0, getPassengers().indexOf(e));
        float[] s = SEATS[Math.min(i, SEATS.length - 1)];
        return new Vec3(s[0], s[1], s[2]).yRot(-getYRot() * Mth.DEG_TO_RAD);
    }

    @Override protected SoundEvent getAmbientSound() { return SoundEvents.RAVAGER_AMBIENT; }
    @Override protected SoundEvent getHurtSound(net.minecraft.world.damagesource.DamageSource src) { return SoundEvents.RAVAGER_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.RAVAGER_DEATH; }
    @Override public float getVoicePitch() { return 0.55f; }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel sl) || tickCount % 20 != 0) return;
        LivingEntity driver = getControllingPassenger();
        if (driver instanceof ServerPlayer p) {
            // companions who follow you climb on behind
            if (getPassengers().size() < SEATS.length) {
                List<HumanEntity> near = sl.getEntitiesOfClass(HumanEntity.class, getBoundingBox().inflate(10), h -> h.isOwnedBy(p) && h.isAlive() && !h.isPassenger()
                        && h.order() == HumanEntity.Order.FOLLOW && !h.isBaby());
                for (HumanEntity h : near) {
                    if (getPassengers().size() >= SEATS.length) break;
                    if (h.startRiding(this, true, true)) p.displayClientMessage(Component.literal(h.getName().getString() + " climbs onto the mammoth.").withStyle(ChatFormatting.GRAY), true);
                }
            }
        } else {
            for (Entity e : List.copyOf(getPassengers())) if (e instanceof HumanEntity) e.stopRiding();             // nobody to steer: everyone climbs down
        }
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar c) {
        c.add(new AnimationController<Mammoth>("main", 6, s -> {
            if (!s.isMoving()) return s.setAndContinue(IDLE);
            return s.setAndContinue(getDeltaMovement().horizontalDistanceSqr() > 0.02 ? RUN : WALK);
        }));
    }

    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }
}
