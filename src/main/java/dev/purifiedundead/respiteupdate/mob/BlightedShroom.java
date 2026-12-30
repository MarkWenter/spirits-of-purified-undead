package dev.purifiedundead.respiteupdate.mob;

import dev.purifiedundead.blightedarmaments.BlightedMobSettings;
import dev.purifiedundead.blightedrain.mob.BlightedVariant;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/** A low-flying caster. The world controls altitude and movement, the model controls the staff. */
public final class BlightedShroom extends Monster implements BlightedVariant, GeoEntity {
    private static final EntityDataAccessor<Long> CAST_START =
            SynchedEntityData.defineId(BlightedShroom.class, EntityDataSerializers.LONG);
    private static final int RELEASE = 20, DURATION = 32, INTERVAL = 80;
    private static final double RANGE = 16;
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation CAST = RawAnimation.begin().thenPlayAndHold("cast");
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private long renderedStart = Long.MIN_VALUE;
    private int cooldown, castAge, driftTime;
    private double driftX, driftZ;
    private Player marked;

    public BlightedShroom(EntityType<? extends BlightedShroom> type, Level level) {
        super(type, level);
        setNoGravity(true);
        xpReward = 5;
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes()
                .add(
                        Attributes.MAX_HEALTH,
                        BlightedMobSettings.of(ForestMobs.SHROOM.get()).maxHealth())
                .add(Attributes.ATTACK_DAMAGE, 5)
                .add(Attributes.MOVEMENT_SPEED, .12)
                .add(Attributes.FOLLOW_RANGE, 20);
    }

    @Override
    protected void registerGoals() {
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public MobType getMobType() {
        return MobType.UNDEAD;
    }

    @Override
    protected boolean isSunBurnTick() {
        return false;
    }

    @Override
    protected void checkFallDamage(
            double velocity, boolean grounded, BlockState state, BlockPos pos) {
        fallDistance = 0;
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(CAST_START, -1L);
    }

    public boolean isCasting() {
        return entityData.get(CAST_START) >= 0;
    }

    private boolean available(Player player) {
        return player.level() == level()
                && player.isAlive()
                && !player.isCreative()
                && !player.isSpectator()
                && !isAlliedTo(player)
                && canAttack(player);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (cooldown > 0) cooldown--;
        Player player = getTarget() instanceof Player p && available(p) ? p : null;
        boolean visible = player != null && getSensing().hasLineOfSight(player);
        boolean inRange = visible && distanceToSqr(player) <= RANGE * RANGE;
        if (isCasting()) {
            castAge++;
            if (castAge >= DURATION
                    || (castAge <= RELEASE && (player == null || player != marked))) {
                endCast();
            } else if (castAge == RELEASE) {
                marked = null;
                if (inRange) release(player);
            } else if (castAge < RELEASE
                    && (castAge & 1) == 0
                    && level() instanceof ServerLevel server) {
                Vec3 tip = staffTip();
                server.sendParticles(ShroomOrb.EMBER, tip.x, tip.y, tip.z, 1, .07, .08, .07, 0);
            }
        } else if (inRange && cooldown == 0) {
            castAge = 0;
            cooldown = INTERVAL;
            marked = player;
            entityData.set(CAST_START, level().getGameTime());
            playSound(SoundEvents.EVOKER_PREPARE_ATTACK, .55F, 1.4F);
        }

        double vx = 0, vz = 0;
        double speed = getAttributeValue(Attributes.MOVEMENT_SPEED);
        if (visible) {
            double dx = player.getX() - getX(), dz = player.getZ() - getZ();
            double length = Math.sqrt(dx * dx + dz * dz);
            if (length > .001) {
                face(dx, dz);
                if (!isCasting() && length > 10) {
                    vx = dx / length * speed;
                    vz = dz / length * speed;
                }
            }
            getLookControl().setLookAt(player, 60, 45);
        } else if (!isCasting()) {
            if (--driftTime <= 0 || horizontalCollision) {
                double yaw = random.nextDouble() * Math.PI * 2;
                driftX = Math.cos(yaw);
                driftZ = Math.sin(yaw);
                driftTime = 28 + random.nextInt(52);
            }
            vx = driftX * speed * .68;
            vz = driftZ * speed * .68;
            face(vx, vz);
        }
        var old = getDeltaMovement();
        double height = 1.47 + .18 * Math.sin((tickCount + getId()) * .085);
        double vy = Mth.clamp((floorHeight() + height - getY()) * .26, -.22, .20);
        setDeltaMovement(
                Mth.lerp(.22, old.x, vx), Mth.lerp(.32, old.y, vy), Mth.lerp(.22, old.z, vz));
    }

    private void face(double dx, double dz) {
        float yaw = Mth.approachDegrees(getYRot(), (float) Math.toDegrees(Math.atan2(-dx, dz)), 22);
        setYRot(yaw);
        setYHeadRot(yaw);
        setYBodyRot(yaw);
    }

    // Stay beneath canopies. Search at most four blocks down, never the top of the column.
    private double floorHeight() {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos().set(getX(), getY(), getZ());
        for (int i = 0;
                i < 4 && pos.getY() >= level().getMinBuildHeight();
                i++, pos.move(Direction.DOWN)) {
            BlockState state = level().getBlockState(pos);
            if (state.isAir()) continue;
            var shape = state.getCollisionShape(level(), pos);
            if (!shape.isEmpty()) return pos.getY() + shape.max(Direction.Axis.Y);
            if (!state.getFluidState().isEmpty()) return pos.getY() + 1;
        }
        return Math.max(level().getMinBuildHeight(), getY() - 4);
    }

    private void endCast() {
        marked = null;
        entityData.set(CAST_START, -1L);
    }

    private Vec3 staffTip() {
        double angle = Math.toRadians(yBodyRot);
        double sin = Math.sin(angle), cos = Math.cos(angle);
        // Center of the staff crystal on the cast release frame (16 model units per block).
        return position().add(-.713 * cos - .435 * sin, 1.372, .435 * cos - .713 * sin);
    }

    private void release(Player player) {
        Vec3 start = staffTip();
        // A side-mounted staff must not spawn its shot through a corner.
        if (level().clip(
                                new ClipContext(
                                        getEyePosition(),
                                        start,
                                        ClipContext.Block.COLLIDER,
                                        ClipContext.Fluid.NONE,
                                        this))
                        .getType()
                != HitResult.Type.MISS) return;
        var orb = ForestMobs.ORB.get().create(level());
        if (orb == null) return;
        orb.launch(this, player, start);
        if (level().noCollision(orb) && level().addFreshEntity(orb))
            playSound(SoundEvents.ILLUSIONER_CAST_SPELL, .7F, 1.25F);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("ShroomRecovery", cooldown);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        cooldown = Mth.clamp(tag.getInt("ShroomRecovery"), 0, INTERVAL);
        endCast();
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(
                new AnimationController<BlightedShroom>(
                        this,
                        "shroom",
                        0,
                        state -> {
                            long start = entityData.get(CAST_START);
                            if (start != renderedStart) {
                                state.getController().forceAnimationReset();
                                renderedStart = start;
                            }
                            return state.setAndContinue(start < 0 ? IDLE : CAST);
                        }) {
                    @Override
                    protected double adjustTick(double tick) {
                        double local = super.adjustTick(tick);
                        long start = entityData.get(CAST_START);
                        if (start < 0 || getAnimationState() != State.RUNNING) return local;
                        return Mth.clamp(
                                level().getGameTime() - start + tick - Math.floor(tick),
                                0,
                                DURATION - .001);
                    }
                });
    }
}
