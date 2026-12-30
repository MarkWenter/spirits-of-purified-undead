package dev.purifiedundead.respiteupdate.mob;

import dev.purifiedundead.blightedarmaments.BlightedMobSettings;
import dev.purifiedundead.blightedrain.mob.BlightedVariant;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.EnumSet;

/** A wooden ambusher. Only a new encounter can return an awake treant to its decoy pose. */
public final class BlightedTreant extends Monster implements BlightedVariant, GeoEntity {
    private static final int ROAM = 0, DECOY = 1, HUNT = 2, LEFT = 3, RIGHT = 4;
    private static final int CONTACT = 8, SWING = 18, INTERVAL = 20;
    private static final double WAKE_RADIUS = 4.5;
    // Low three bits select the clip, other bits hold its world tick for late observers.
    private static final EntityDataAccessor<Long> MOTION =
            SynchedEntityData.defineId(BlightedTreant.class, EntityDataSerializers.LONG);
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("walk");
    private static final RawAnimation HIDE = RawAnimation.begin().thenPlayAndHold("disguise");
    private static final RawAnimation SWING_LEFT =
            RawAnimation.begin().thenPlayAndHold("attack_left");
    private static final RawAnimation SWING_RIGHT =
            RawAnimation.begin().thenPlayAndHold("attack_right");
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private long lastMotion = Long.MIN_VALUE;
    private int swingStart, nextSwing;
    private boolean nextLeft = true;

    public BlightedTreant(EntityType<? extends BlightedTreant> type, Level level) {
        super(type, level);
        xpReward = 8;
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes()
                .add(
                        Attributes.MAX_HEALTH,
                        BlightedMobSettings.of(ForestMobs.TREANT.get()).maxHealth())
                .add(Attributes.ATTACK_DAMAGE, 8)
                .add(Attributes.MOVEMENT_SPEED, .255)
                .add(Attributes.KNOCKBACK_RESISTANCE, .55)
                .add(Attributes.FOLLOW_RANGE, 24);
    }

    @Override
    public MobType getMobType() {
        return MobType.UNDEAD;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.WOOD_HIT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.WOOD_BREAK;
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(MOTION, 0L);
    }

    private int motion() {
        return (int) (entityData.get(MOTION) & 7);
    }

    private void pose(int state) {
        if (motion() != state) entityData.set(MOTION, (level().getGameTime() << 3) | state);
    }

    public boolean isDisguised() {
        return motion() == DECOY;
    }

    public boolean isAwake() {
        return motion() >= HUNT;
    }

    public boolean attackingLeft() {
        return motion() == LEFT;
    }

    /** Zero-based elapsed ticks, or -1 outside a swing. */
    public int attackTicks() {
        if (motion() < LEFT) return -1;
        return level().isClientSide
                ? (int)
                        Math.min(
                                SWING,
                                Math.max(0, level().getGameTime() - (entityData.get(MOTION) >>> 3)))
                : tickCount - swingStart;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new AmbushGoal());
        goalSelector.addGoal(3, new WaterAvoidingRandomStrollGoal(this, .8));
    }

    private boolean valid(LivingEntity target) {
        return target instanceof Player player
                && player.level() == level()
                && player.isAlive()
                && !player.isCreative()
                && !player.isSpectator()
                && !isAlliedTo(player)
                && canAttack(player);
    }

    @Override
    public void setTarget(LivingEntity target) {
        var previous = getTarget();
        super.setTarget(target);
        // Respect cancellations and target changes from other mods.
        LivingEntity accepted = getTarget();
        if (level().isClientSide || previous == accepted) return;
        getNavigation().stop();
        if (accepted == null) {
            pose(ROAM);
        } else if (isAwake()) {
            // Cancel any swing aimed at the previous target without resetting its cooldown.
            pose(HUNT);
        } else {
            pose(DECOY);
            setDeltaMovement(0, getDeltaMovement().y, 0);
            getMoveControl().setWantedPosition(getX(), getY(), getZ(), 0);
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean damaged = super.hurt(source, amount);
        // An arrow's responsible entity is its shooter. Never chase the projectile itself.
        if (damaged
                && isAlive()
                && !level().isClientSide
                && !isNoAi()
                && source.getEntity() instanceof Player player
                && valid(player)) {
            if (getTarget() != player) setTarget(player);
            if (getTarget() == player && isDisguised()) wake();
        }
        return damaged;
    }

    private void wake() {
        pose(HUNT);
        playSound(SoundEvents.CHAIN_HIT, .85F, .72F);
    }

    private void face(LivingEntity target) {
        float yaw =
                (float) Math.toDegrees(Math.atan2(getX() - target.getX(), target.getZ() - getZ()));
        setYRot(yaw);
        setYHeadRot(yaw);
        setYBodyRot(yaw);
    }

    /** Custom timing keeps the standard blighted melee-goal speedup out of this attack. */
    private final class AmbushGoal extends Goal {
        private final TargetingConditions search = TargetingConditions.forCombat();
        private final TargetingConditions nearby =
                TargetingConditions.forCombat().range(WAKE_RADIUS);
        private int unseen, nextPath;

        private AmbushGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (getTarget() != null) return true;
            if (random.nextInt(reducedTickDelay(10)) != 0) return false;
            Player seen =
                    level().getNearestPlayer(
                                    search.range(getAttributeValue(Attributes.FOLLOW_RANGE)),
                                    BlightedTreant.this);
            if (seen != null) setTarget(seen);
            return getTarget() != null;
        }

        @Override
        public boolean canContinueToUse() {
            return getTarget() != null;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            unseen = nextPath = 0;
        }

        @Override
        public void stop() {
            getNavigation().stop();
            if (getTarget() != null) setTarget(null);
        }

        @Override
        public void tick() {
            LivingEntity enemy = getTarget();
            if (!valid(enemy)) {
                setTarget(null);
                return;
            }
            boolean visible = getSensing().hasLineOfSight(enemy);
            if (visible) unseen = 0;
            double distance = distanceToSqr(enemy);
            double follow = getAttributeValue(Attributes.FOLLOW_RANGE);
            // Keep a distant shooter long enough to retaliate. Give up after losing sight.
            if ((!visible && ++unseen > 60)
                    || distance > (isAwake() ? Math.max(4096, follow * follow) : follow * follow)) {
                setTarget(null);
                return;
            }
            if (isDisguised()) {
                if (visible && distance <= WAKE_RADIUS * WAKE_RADIUS) {
                    wake();
                } else {
                    // A second player can spring the trap while the first remains far away.
                    if (tickCount % 5 == 0) {
                        var entrant = level().getNearestPlayer(nearby, BlightedTreant.this);
                        if (entrant != null && entrant != enemy) {
                            setTarget(entrant);
                            if (getTarget() == entrant) wake();
                        }
                    }
                    return;
                }
            }

            double reach = 1.55 + .5 * (getBbWidth() + enemy.getBbWidth());
            boolean close = visible && distance <= reach * reach;
            int age = attackTicks();
            if (age >= 0) {
                if (age == CONTACT) {
                    playSound(SoundEvents.IRON_GOLEM_ATTACK, .7F, .85F);
                    // Lock the windup direction. Backing out, dodging behind or breaking sight
                    // works.
                    if (close && getViewVector(1).dot(enemy.position().subtract(position())) > 0)
                        doHurtTarget(enemy);
                }
                if (age >= SWING) pose(HUNT);
                return;
            }
            getLookControl().setLookAt(enemy, 45, 30);
            if (!close) {
                if (tickCount >= nextPath) {
                    nextPath = tickCount + 8;
                    getNavigation().moveTo(enemy, 1.1);
                }
                return;
            }
            getNavigation().stop();
            if (tickCount < nextSwing) return;
            face(enemy);
            swingStart = tickCount;
            nextSwing = tickCount + INTERVAL;
            pose(nextLeft ? LEFT : RIGHT);
            nextLeft = !nextLeft;
        }
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(
                new AnimationController<BlightedTreant>(
                        this,
                        "treant",
                        0,
                        state -> {
                            long motion = entityData.get(MOTION);
                            int action = (int) (motion & 7);
                            if (motion != lastMotion) {
                                state.getController().forceAnimationReset();
                                lastMotion = motion;
                            }
                            state.getController().transitionLength(action >= LEFT ? 0 : 2);
                            return state.setAndContinue(
                                    switch (action) {
                                        case DECOY -> HIDE;
                                        case LEFT -> SWING_LEFT;
                                        case RIGHT -> SWING_RIGHT;
                                        default -> state.isMoving() ? WALK : IDLE;
                                    });
                        }) {
                    @Override
                    protected double adjustTick(double tick) {
                        double local = super.adjustTick(tick);
                        if (attackTicks() < 0 || getAnimationState() != State.RUNNING) return local;
                        return Math.min(SWING - .001, attackTicks() + tick - Math.floor(tick));
                    }
                });
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
