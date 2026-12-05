package com.kiyamet.space;

import com.kiyamet.npc.HumanEntity;
import com.kiyamet.registry.ModItems;
import com.kiyamet.skill.Skill;
import com.kiyamet.skill.SkillManager;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animatable.manager.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.ArrayList;
import java.util.List;

/**
 * TWD 2.5: the rocket (about 40 blocks tall) and the lunar lander (its upper stage, which waits on the Moon).
 * Fill it with fuel, bring your Rocket Engineer, climb in and right-click: a ten-second countdown, then up.
 */
public class Rocket extends PathfinderMob implements GeoEntity {
    static final EntityDataAccessor<Integer> TIER = SynchedEntityData.defineId(Rocket.class, EntityDataSerializers.INT);
    static final EntityDataAccessor<Integer> FUEL = SynchedEntityData.defineId(Rocket.class, EntityDataSerializers.INT);
    static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(Rocket.class, EntityDataSerializers.INT);
    public static final int IDLE = 0, COUNTDOWN = 1, FLYING = 2, FALLING = 3;
    static final RawAnimation STAND = RawAnimation.begin().thenLoop("idle"), FIRE = RawAnimation.begin().thenLoop("launch");

    public final boolean lander;
    int timer;
    double padY;
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public Rocket(EntityType<? extends PathfinderMob> type, Level level, boolean lander) {
        super(type, level);
        this.lander = lander;
        setNoAi(true);
        setPersistenceRequired();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(TIER, 2); b.define(FUEL, 0); b.define(STATE, IDLE);
    }

    public int tier() { return entityData.get(TIER); }
    public int fuel() { return entityData.get(FUEL); }
    public int state() { return entityData.get(STATE); }
    void setState(int s) { entityData.set(STATE, s); }
    /** fuel needed for a full tank */
    public int fuelNeeded() { return lander ? 4 : tier() >= 3 ? 6 : tier() == 2 ? 8 : 4; }
    Item fuelItem() { return ModItems.get(lander ? "helium_fuel_cell" : "rocket_fuel"); }

    // ---------------------------------------------------------------- the kit
    public static ItemStack kit(int tier) {
        ItemStack s = new ItemStack(ModItems.get("rocket_kit"));
        CompoundTag t = new CompoundTag(); t.putInt("Engine", tier);
        s.set(DataComponents.CUSTOM_DATA, CustomData.of(t));
        s.set(DataComponents.LORE, new ItemLore(List.of(Component.literal("Engine: Mk " + (tier >= 3 ? "III" : tier == 2 ? "II" : "I"))
                .withStyle(st -> st.withItalic(false).withColor(ChatFormatting.GOLD)))));
        return s;
    }

    public static class KitItem extends Item {
        public KitItem(Properties p) { super(p); }
        @Override
        public InteractionResult useOn(UseOnContext ctx) {
            if (!(ctx.getLevel() instanceof ServerLevel l) || !(ctx.getPlayer() instanceof ServerPlayer p)) return InteractionResult.SUCCESS;
            BlockPos c = ctx.getClickedPos();
            if (!pad(l, c)) {
                p.displayClientMessage(Component.literal("Place the kit on the middle block of a 3 x 3 launch pad.").withStyle(ChatFormatting.RED), true);
                return InteractionResult.FAIL;
            }
            for (int y = 1; y <= 42; y++) for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++)
                if (!l.getBlockState(c.offset(dx, y, dz)).getCollisionShape(l, c.offset(dx, y, dz)).isEmpty()) {
                    p.displayClientMessage(Component.literal("The rocket needs open sky: 40 blocks free above the pad.").withStyle(ChatFormatting.RED), true);
                    return InteractionResult.FAIL;
                }
            Rocket r = ModSpace.ROCKET.create(l, EntitySpawnReason.SPAWN_ITEM_USE);
            int tier = ctx.getItemInHand().getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getIntOr("Engine", 2);
            r.entityData.set(TIER, tier);
            r.snapTo(c.getX() + 0.5, c.getY() + 1, c.getZ() + 0.5, p.getYRot() + 180, 0);
            l.addFreshEntity(r);
            if (!p.isCreative()) ctx.getItemInHand().shrink(1);
            l.playSound(null, c, SoundEvents.ANVIL_PLACE, SoundSource.BLOCKS, 1f, 0.6f);
            l.sendParticles(ParticleTypes.CLOUD, c.getX() + 0.5, c.getY() + 3, c.getZ() + 0.5, 120, 2, 3, 2, 0.05);
            p.sendSystemMessage(Component.literal("✦ The rocket stands on the pad. Fill it with " + r.fuelNeeded() + " Rocket Fuel, bring your Rocket Engineer and climb in.").withStyle(ChatFormatting.GOLD));
            SkillManager.addXp(p, Skill.BUILDING, 400);
            return InteractionResult.SUCCESS;
        }
    }

    static boolean pad(ServerLevel l, BlockPos c) {
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) if (!l.getBlockState(c.offset(dx, 0, dz)).is(com.kiyamet.registry.ModBlocks.LAUNCH_PAD)) return false;
        return true;
    }

    // ---------------------------------------------------------------- talking to it
    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!(player instanceof ServerPlayer p) || hand != InteractionHand.MAIN_HAND) return InteractionResult.SUCCESS;
        ItemStack held = p.getMainHandItem();
        if (state() != IDLE) return InteractionResult.FAIL;
        if (held.is(fuelItem())) {
            if (fuel() >= fuelNeeded()) { p.displayClientMessage(Component.literal("The tanks are full.").withStyle(ChatFormatting.GRAY), true); return InteractionResult.FAIL; }
            entityData.set(FUEL, fuel() + 1);
            if (!p.isCreative()) held.shrink(1);
            level().playSound(null, blockPosition(), SoundEvents.BUCKET_EMPTY_LAVA, SoundSource.BLOCKS, 1f, 0.8f);
            p.displayClientMessage(Component.literal("Fuel " + fuel() + " / " + fuelNeeded()).withStyle(fuel() >= fuelNeeded() ? ChatFormatting.GREEN : ChatFormatting.YELLOW), true);
            return InteractionResult.CONSUME;
        }
        if (p.isShiftKeyDown() && held.isEmpty() && !lander) {
            // take it apart again
            ItemStack k = kit(tier());
            if (!p.getInventory().add(k)) p.drop(k, false);
            for (int i = 0; i < fuel(); i++) { ItemStack f = new ItemStack(fuelItem()); if (!p.getInventory().add(f)) p.drop(f, false); }
            discard();
            p.displayClientMessage(Component.literal("You took the rocket apart.").withStyle(ChatFormatting.GRAY), true);
            return InteractionResult.SUCCESS;
        }
        if (fuel() < fuelNeeded()) {
            p.displayClientMessage(Component.literal("Needs fuel: " + fuel() + " / " + fuelNeeded() + " " + (lander ? "Helium Fuel Cells (made from Moon helium)" : "Rocket Fuel")).withStyle(ChatFormatting.RED), false);
            return InteractionResult.FAIL;
        }
        boolean test = !lander && tier() < 2;
        HumanEntity eng = RocketEngineer.engineerOf(p, 32);
        if (!test && eng == null) {
            p.displayClientMessage(Component.literal("You can't fly to the " + (lander ? "Earth" : "Moon") + " without your Rocket Engineer. Bring her here.").withStyle(ChatFormatting.RED), false);
            return InteractionResult.FAIL;
        }
        if (!lander && !test && p.level().dimension() != Level.OVERWORLD) { p.displayClientMessage(Component.literal("Rockets launch from the Earth.").withStyle(ChatFormatting.RED), true); return InteractionResult.FAIL; }
        // everyone in: you, the engineer and up to two more of your companions
        p.startRiding(this, true, true);
        if (eng != null) eng.startRiding(this, true, true);
        for (HumanEntity h : level().getEntitiesOfClass(HumanEntity.class, getBoundingBox().inflate(16), h -> h.isOwnedBy(p) && h != eng && !h.isPassenger()))
            if (getPassengers().size() < 4) h.startRiding(this, true, true);
        setState(COUNTDOWN); timer = 200; padY = getY();
        return InteractionResult.SUCCESS;
    }

    @Override protected boolean canAddPassenger(Entity e) { return getPassengers().size() < 4; }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity e, EntityDimensions dims, float scale) {
        int i = Math.max(0, getPassengers().indexOf(e));
        double side = (i % 2 == 0 ? -0.45 : 0.45), back = i < 2 ? 0 : 0.7;
        return new Vec3(side, lander ? 3.2 : 30.5, back).yRot(-getYRot() * ((float) Math.PI / 180f));
    }

    @Override public boolean isPushable() { return false; }
    @Override public boolean canBeLeashed() { return false; }
    @Override public boolean removeWhenFarAway(double d) { return false; }
    @Override public boolean hurtServer(ServerLevel l, DamageSource s, float a) { return false; }
    @Override public boolean isInvulnerable() { return true; }
    @Override public void knockback(double s, double x, double z) {}

    // ---------------------------------------------------------------- flight
    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel l)) return;
        int s = state();
        if (s == IDLE) { setDeltaMovement(0, Math.min(0, getDeltaMovement().y), 0); return; }
        setNoGravity(true);
        List<ServerPlayer> crew = new ArrayList<>();
        for (Entity e : getPassengers()) if (e instanceof ServerPlayer sp) crew.add(sp);
        if (s == COUNTDOWN) {
            if (crew.isEmpty()) { setState(IDLE); setNoGravity(false); for (Entity e : getPassengers()) e.stopRiding(); return; }
            if (timer % 20 == 0) {
                int n = timer / 20;
                for (ServerPlayer p : crew) {
                    p.connection.send(new ClientboundSetTitlesAnimationPacket(0, 22, 2));
                    p.connection.send(new ClientboundSetTitleTextPacket(Component.literal(n == 0 ? "LIFT OFF!" : String.valueOf(n)).withStyle(n <= 3 ? ChatFormatting.RED : ChatFormatting.GOLD, ChatFormatting.BOLD)));
                    p.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal(n == 10 ? "All systems go" : n == 5 ? "Main engine start" : n == 0 ? "" : "T-minus").withStyle(ChatFormatting.GRAY)));
                }
                l.playSound(null, blockPosition(), n == 0 ? SoundEvents.GENERIC_EXPLODE.value() : SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.NEUTRAL, n == 0 ? 6f : 2f, n == 0 ? 0.5f : 1.5f);
            }
            if (timer < 100) {
                l.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, getX(), getY() + 0.5, getZ(), 12, 2.5, 0.3, 2.5, 0.04);
                if (timer < 40) l.sendParticles(ParticleTypes.FLAME, getX(), getY() + 0.3, getZ(), 30, 1, 0.2, 1, 0.08);
            }
            if (--timer <= 0) {
                setState(FLYING); timer = 0;
                for (ServerPlayer p : crew) { SkillManager.addXp(p, Skill.ENGINEERING, 300); }
            }
            return;
        }
        timer++;
        if (s == FLYING) {
            double v = Math.min(lander ? 1.6 : 2.4, 0.04 + timer * 0.004);
            setDeltaMovement(0, v, 0);
            {
                l.sendParticles(ParticleTypes.FLAME, getX(), getY() - 0.5, getZ(), 40, 0.8, 1.2, 0.8, 0.12);
                l.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() - 2, getZ(), 20, 1.5, 2, 1.5, 0.06);
                if (timer < 120) l.sendParticles(ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, getX(), padY + 0.5, getZ(), 15, 4, 0.5, 4, 0.08);
            }
            if (timer % 10 == 0) l.playSound(null, blockPosition(), SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundSource.NEUTRAL, 8f, 0.4f);
            if (timer == 90 && !lander) for (ServerPlayer p : crew) p.sendSystemMessage(Component.literal("▸ Booster separation.").withStyle(ChatFormatting.GRAY));
            boolean test = !lander && tier() < 2;
            if (test && getY() > padY + 300) { setState(FALLING); timer = 0; for (ServerPlayer p : crew) p.sendSystemMessage(Component.literal("▸ Mk I engine burn-out. Parachutes out - coming home.").withStyle(ChatFormatting.YELLOW)); }
            if (!test && getY() > l.getMaxY() + 60) {
                List<Entity> all = new ArrayList<>(getPassengers());
                for (Entity e : all) e.stopRiding();
                Voyage.start(l, all, !lander || l.dimension() != Space.MOON, tier(), new BlockPos((int) Math.floor(getX()), (int) padY, (int) Math.floor(getZ())));
                discard();
            }
            return;
        }
        if (s == FALLING) {
            setDeltaMovement(0, Math.max(-0.6, getDeltaMovement().y - 0.02), 0);
            if (timer % 4 == 0) l.sendParticles(ParticleTypes.WHITE_ASH, getX(), getY() + 32, getZ(), 30, 3, 1, 3, 0.02);
            if (onGround() || getY() <= padY) {
                setState(IDLE); setNoGravity(false); entityData.set(FUEL, 0);
                l.sendParticles(ParticleTypes.CLOUD, getX(), getY() + 0.5, getZ(), 80, 3, 0.4, 3, 0.1);
                for (Entity e : new ArrayList<>(getPassengers())) e.stopRiding();
                for (ServerPlayer p : crew) { p.sendSystemMessage(Component.literal("✦ Test flight complete. A Mk II engine will take you to the Moon.").withStyle(ChatFormatting.GOLD)); SkillManager.addXp(p, Skill.ENGINEERING, 500); }
            }
        }
    }

    @Override protected void addAdditionalSaveData(ValueOutput out) { super.addAdditionalSaveData(out); out.putInt("Tier", tier()); out.putInt("Fuel", fuel()); }
    @Override protected void readAdditionalSaveData(ValueInput in) { super.readAdditionalSaveData(in); entityData.set(TIER, in.getIntOr("Tier", 2)); entityData.set(FUEL, in.getIntOr("Fuel", 0)); }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar c) {
        c.add(new AnimationController<Rocket>("main", 5, t -> t.setAndContinue(state() == FLYING ? FIRE : STAND)));
    }

    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }
}
