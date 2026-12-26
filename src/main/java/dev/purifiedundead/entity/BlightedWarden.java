package dev.purifiedundead.entity;

import static dev.purifiedundead.entity.BlightedWardenCombat.*;

import dev.purifiedundead.blightedrain.mob.BlightedVariant;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.behavior.warden.SonicBoom;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.monster.warden.AngerLevel;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gameevent.PositionSource;
import net.minecraft.world.level.gameevent.vibrations.VibrationSystem;
import net.minecraft.world.phys.Vec3;

/** A persistent Warden. Its normal brain still owns sniffing, roaring, pursuit, melee and sonic boom. */
public final class BlightedWarden extends Warden implements BlightedVariant {
    public static final double FOLLOW_RANGE = 40;
    public static final int IDLE = 0, LEAP = 1, WHIP = 2;
    private static final int IMPACT = 3;
    private static final String QUARRY = "PurifiedUndeadQuarry";
    private static final EntityDataAccessor<Long> MOTION =
            SynchedEntityData.defineId(BlightedWarden.class, EntityDataSerializers.LONG);

    private final VibrationSystem.User hearing = new Hearing(super.getVibrationUser());
    private UUID restoring;
    private int restoreTicks;
    private int specialCooldown;
    private int nearDelay = 30;
    private Jump jump;
    private float strikeYaw;

    public BlightedWarden(EntityType<? extends Warden> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    @Override
    public MobType getMobType() {
        return MobType.UNDEAD;
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(MOTION, 0L);
    }

    private void begin(int state) {
        entityData.set(MOTION, state == IDLE ? 0L : (level().getGameTime() << 2) | state);
    }

    private int state() {
        return (int) (entityData.get(MOTION) & 3);
    }

    public int attackAction() {
        int action = state();
        return action == IMPACT ? LEAP : action;
    }

    /** A delayed landing holds the airborne pose. A ledge can also force an early impact. */
    public float actionAge(float partialTick) {
        float t = Math.max(0, level().getGameTime() - (entityData.get(MOTION) >>> 2) + partialTick);
        return switch (state()) {
            case LEAP -> Math.min(LANDING - .01F, t);
            case IMPACT -> Math.min(LEAP_END, LANDING + t);
            case WHIP -> Math.min(WHIP_END, t);
            default -> 0;
        };
    }

    // The vanilla listener asks the entity for its radius. Delegate all vibration filtering,
    // including wool, careful movement, projectile attribution and cooldowns, to the original.
    private record Hearing(VibrationSystem.User vanilla) implements VibrationSystem.User {
        @Override public int getListenerRadius() { return 28; }
        @Override public PositionSource getPositionSource() { return vanilla.getPositionSource(); }
        @Override public TagKey<GameEvent> getListenableEvents() { return vanilla.getListenableEvents(); }
        @Override public boolean canTriggerAvoidVibration() { return vanilla.canTriggerAvoidVibration(); }

        @Override
        public boolean canReceiveVibration(ServerLevel level, BlockPos pos, GameEvent event,
                GameEvent.Context context) {
            return vanilla.canReceiveVibration(level, pos, event, context);
        }

        @Override
        public void onReceiveVibration(ServerLevel level, BlockPos pos, GameEvent event,
                Entity source, Entity owner, float distance) {
            vanilla.onReceiveVibration(level, pos, event, source, owner, distance);
        }
    }

    @Override
    public VibrationSystem.User getVibrationUser() {
        return hearing;
    }

    @Override
    public boolean canTargetEntity(Entity entity) {
        return entity != null && !(entity instanceof Warden) && !entity.isRemoved()
                && super.canTargetEntity(entity);
    }

    @Override
    public void increaseAngerAt(Entity source) {
        increaseAngerAt(source, 70, true);
    }

    @Override
    public void increaseAngerAt(Entity source, int amount, boolean listen) {
        // Vanilla can erase a mob target as soon as an unrelated player makes noise.
        LivingEntity target = getTarget();
        if (target != null && source != target && canTargetEntity(target)) return;
        super.increaseAngerAt(source, amount, listen);
    }

    @Override
    public void setAttackTarget(LivingEntity target) {
        if (canTargetEntity(target) && canAttack(target)) {
            restoring = null;
            super.setAttackTarget(target);
            maintainAnger(target);
        }
    }

    private void maintainAnger(LivingEntity target) {
        // Only top up an already acquired quarry. Other suspects decay as usual.
        int anger = getAngerManagement().getActiveAnger(target);
        // First resolve any UUID-only entry from disk. Vanilla adds that entry after
        // applying the anger cap, so adding a second full charge here would stack on reload.
        if (anger == 0) anger = getAngerManagement().increaseAnger(target, 0);
        int threshold = AngerLevel.ANGRY.getMinimumAnger();
        if (anger <= threshold + 2)
            getAngerManagement().increaseAnger(target, threshold + 20 - anger);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        LivingEntity target = getTarget();
        if (target != null && target.isAlive()) tag.putUUID(QUARRY, target.getUUID());
        else if (restoring != null) tag.putUUID(QUARRY, restoring);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setPersistenceRequired();
        restoring = tag.hasUUID(QUARRY) ? tag.getUUID(QUARRY) : null;
        restoreTicks = 200;
        // Never replay a partially committed impact from disk.
        begin(IDLE);
        jump = null;
    }

    @Override
    public void tick() {
        if (!level().isClientSide()) {
            // Warden.tick only refreshes this memory if it already exists.
            if (!getBrain().hasMemoryValue(MemoryModuleType.DIG_COOLDOWN))
                getBrain().setMemory(MemoryModuleType.DIG_COOLDOWN, Unit.INSTANCE);
            if ((isNoAi() || !isAlive()) && state() != IDLE) finishAttack();
        }
        super.tick();
    }

    @Override
    protected void customServerAiStep() {
        ServerLevel server = (ServerLevel) level();
        if (restoring != null) {
            Entity candidate = server.getEntity(restoring);
            if (candidate instanceof LivingEntity living && getTarget() == null)
                setAttackTarget(living);
            if (candidate != null || --restoreTicks <= 0) restoring = null;
        }
        LivingEntity target = getTarget();
        if (target != null) {
            if (canTargetEntity(target) && canAttack(target)) maintainAnger(target);
            else {
                clearAnger(target);
                getBrain().eraseMemory(MemoryModuleType.ATTACK_TARGET);
                stopWalking();
            }
        }
        super.customServerAiStep();
        if (specialCooldown > 0) --specialCooldown;
        target = getTarget();
        if (!canTargetEntity(target) || !canAttack(target)) {
            nearDelay = 30;
            if (state() != IDLE) finishAttack();
            return;
        }
        if (state() == IDLE) chooseAttack(target);
        if (state() != IDLE) advanceAttack(server, target);
    }

    private void chooseAttack(LivingEntity target) {
        if (specialCooldown > 0 || !onGround() || !hasPose(Pose.STANDING)
                || isInWaterOrBubble() || isInLava()
                || getBrain().getTimeUntilExpiry(MemoryModuleType.ATTACK_COOLING_DOWN) > 9
                || getBrain().hasMemoryValue(MemoryModuleType.SONIC_BOOM_SOUND_DELAY)
                || getBrain().hasMemoryValue(MemoryModuleType.SONIC_BOOM_SOUND_COOLDOWN)) return;
        Vec3 delta = target.position().subtract(position());
        double distance = delta.horizontalDistance();
        if (distance > JUMP_RANGE || Math.abs(delta.y) > 2) return;
        boolean leap = distance > WHIP_RANGE;
        if (distance < 3) {
            if (--nearDelay > 0) return;
            nearDelay = 25;
            leap = random.nextInt(4) == 0;
        }
        if (!hasLineOfSight(target)) return;
        if (leap && !level().noCollision(this, getBoundingBox().move(0, 1.25, 0))) {
            if (distance > WHIP_RANGE) return;
            leap = false;
        }
        strikeYaw = bearing(delta);
        int duration = leap ? LEAP_END : WHIP_END;
        specialCooldown = duration + 75;
        getBrain().setMemoryWithExpiry(MemoryModuleType.ATTACK_COOLING_DOWN, true, duration + 2);
        if (getBrain().getTimeUntilExpiry(MemoryModuleType.SONIC_BOOM_COOLDOWN) < duration + 2)
            SonicBoom.setCooldown(this, duration + 2);
        begin(leap ? LEAP : WHIP);
        playSound(leap ? SoundEvents.PHANTOM_FLAP : SoundEvents.SLIME_SQUISH, 2, .65F);
    }

    private float bearing(Vec3 offset) {
        return offset.horizontalDistanceSqr() < 1.e-6 ? getYRot()
                : (float) Math.toDegrees(Math.atan2(-offset.x, offset.z));
    }

    private void stopWalking() {
        getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
        getNavigation().stop();
        getMoveControl().setWantedPosition(getX(), getY(), getZ(), 0);
    }

    private void finishAttack() {
        jump = null;
        begin(IDLE);
    }

    private void advanceAttack(ServerLevel server, LivingEntity target) {
        int state = state();
        int age = (int) (server.getGameTime() - (entityData.get(MOTION) >>> 2));
        stopWalking();
        if ((state == LEAP && age <= TAKEOFF) || (state == WHIP && age <= 6))
            strikeYaw = bearing(target.position().subtract(position()));
        setYRot(strikeYaw);
        setYHeadRot(strikeYaw);
        setYBodyRot(strikeYaw);
        if (state == LEAP && age >= TAKEOFF) {
            leap(server, target, age);
            return;
        }
        if (onGround()) setDeltaMovement(0, getDeltaMovement().y, 0);
        if (state == WHIP) {
            if (whipContact(age)) strike(server, false);
            if (age >= WHIP_END) finishAttack();
        } else if (state == IMPACT && age >= LEAP_END - LANDING) finishAttack();
    }

    private void leap(ServerLevel server, LivingEntity target, int age) {
        if (age == TAKEOFF) {
            if (!onGround() || !hasLineOfSight(target)) {
                finishAttack();
                return;
            }
            Vec3 delta = target.position().subtract(position());
            jump = Jump.towards(delta.x, delta.y, delta.z);
            playSound(SoundEvents.PHANTOM_FLAP, 3, .9F);
            server.sendParticles(ParticleTypes.SCULK_SOUL, getX(), getY() + .3, getZ(),
                    9, 1, .15, 1, .05);
        } else if (jump == null || age > LANDING + 12 || isInWaterOrBubble() || isInLava()) {
            finishAttack();
            return;
        } else if (onGround()) {
            begin(IMPACT);
            jump = null;
            setDeltaMovement(Vec3.ZERO);
            strike(server, true);
            return;
        }
        fallDistance = 0;
        if (age < LANDING && !horizontalCollision) {
            setDeltaMovement(jump.x(), jump.verticalStep(age - TAKEOFF), jump.z());
        } else {
            // Over a drop, descend under gravity without drifting past the mark.
            setDeltaMovement(0, Math.min(-.25, getDeltaMovement().y), 0);
        }
    }

    private void strike(ServerLevel server, boolean slam) {
        double yaw = Math.toRadians(strikeYaw);
        double x = -Math.sin(yaw), z = Math.cos(yaw);
        double range = slam ? SLAM_RADIUS : WHIP_RANGE;
        if (slam) {
            playSound(SoundEvents.WARDEN_ATTACK_IMPACT, 5, .7F);
            server.sendParticles(ParticleTypes.POOF, getX(), getY() + .18, getZ(), 24, 1.5, .12, 1.5, .12);
            server.sendParticles(ParticleTypes.SCULK_SOUL, getX(), getY() + .2, getZ(), 12, 1.4, .2, 1.4, .08);
        } else {
            playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 2, .65F + random.nextFloat() * .25F);
            server.sendParticles(ParticleTypes.CRIMSON_SPORE, getX() + 5*x, getY() + 1.25,
                    getZ() + 5*z, 10, .75, .5, .75, 0);
        }
        float damage = (float) (getAttributeValue(Attributes.ATTACK_DAMAGE) * (slam ? 1 : .4));
        for (var victim : server.getEntitiesOfClass(LivingEntity.class,
                getBoundingBox().inflate(range, 2, range), this::canTargetEntity)) {
            double dx = victim.getX() - getX(), dz = victim.getZ() - getZ();
            double dy = victim.getY() - getY();
            if (slam ? dx*dx + dz*dz > range*range || Math.abs(dy) > 2
                    : !inWhip(dx*x + dz*z, dx*z - dz*x, dy)) continue;
            if (canAttack(victim) && hasLineOfSight(victim)
                    && victim.hurt(damageSources().mobAttack(this), damage) && slam)
                victim.knockback(1.1, -dx, -dz);
        }
    }
}
