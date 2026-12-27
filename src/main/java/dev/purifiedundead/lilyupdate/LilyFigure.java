package dev.purifiedundead.lilyupdate;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

/** Transient, non-living carrier of tracking coordinates and semantic action changes. */
public final class LilyFigure extends Entity implements GeoEntity {
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    private static final EntityDataAccessor<Integer> OWNER = SynchedEntityData.defineId(LilyFigure.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> SHAPE = SynchedEntityData.defineId(LilyFigure.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> MOVE = SynchedEntityData.defineId(LilyFigure.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> SINCE = SynchedEntityData.defineId(LilyFigure.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Integer> CAST = SynchedEntityData.defineId(LilyFigure.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> CAST_TIME = SynchedEntityData.defineId(LilyFigure.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Boolean> PHASING = SynchedEntityData.defineId(LilyFigure.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Long> PRAYER = SynchedEntityData.defineId(LilyFigure.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Boolean> RIDING = SynchedEntityData.defineId(LilyFigure.class, EntityDataSerializers.BOOLEAN);
    private float aimYaw;
    private long aimUntil;
    private static final LilyForm[] FORMS = LilyForm.values();
    private static final LilyMove[] MOVES = LilyMove.values();
    private java.util.UUID followOwner;

    private Vec3 destination = Vec3.ZERO;
    private int lerpSteps;
    private boolean advanced;
    private int lastClientTick = -1;

    @Override public net.minecraft.world.phys.AABB getBoundingBoxForCulling() {
        // Include the interpolated previous pose, hair, and extended limbs at the screen edge.
        return getBoundingBox().expandTowards(xo - getX(), yo - getY(), zo - getZ()).inflate(.55);
    }

    /** Called once at client tick end for the local companion, even with offscreen tick culling. */
    public void finishClientTick() {
        if (!level().isClientSide()) return;
        if (!advanced) {
            setOldPosAndRot();
            if (tickCount == lastClientTick) ++tickCount;
            advancePresentation();
        }
        lastClientTick = tickCount;
        advanced = false;
    }

    public LilyForm form() { return FORMS[entityData.get(SHAPE)]; }
    public int ownerId() { return entityData.get(OWNER); }
    public boolean rideEnabled() { return entityData.get(RIDING); }
    void rideEnabled(boolean enabled) { if (enabled != rideEnabled()) entityData.set(RIDING, enabled); }
    public LilyMove move() { return MOVES[entityData.get(MOVE)]; }
    public long moveStart() { return entityData.get(SINCE); }
    public int assist() { return entityData.get(CAST); }
    public long assistStart() { return entityData.get(CAST_TIME); }
    public boolean phasing() { return entityData.get(PHASING); }

    void bind(java.util.UUID owner, int id, LilyForm shape) {
        followOwner = owner;
        entityData.set(OWNER, id);
        shape(shape);
        entityData.set(SINCE, level().getGameTime());
    }

    void shape(LilyForm shape) { entityData.set(SHAPE, shape.ordinal()); }

    void pose(LilyMove state, boolean inside) {
        if (move() != state) {
            entityData.set(MOVE, state.ordinal());
            entityData.set(SINCE, level().getGameTime());
        }
        entityData.set(PHASING, inside);
        if ((inside || state.warp()) && assist() != 0) entityData.set(CAST, 0);
    }

    public long prayerStart() { return entityData.get(PRAYER); }

    void pray() {
        entityData.set(PRAYER, level().getGameTime());
    }

    void summonTowards(Vec3 direction) {
        if (direction.horizontalDistanceSqr() > 1.0E-6 && Double.isFinite(direction.lengthSqr())) {
            aimYaw = LilyBrain.heading(direction);
            aimUntil = level().getGameTime() + 12;
            faceRelease();
        }
        summon();
    }

    boolean faceRelease() {
        if (level().getGameTime() >= aimUntil) return false;
        float delta = net.minecraft.util.Mth.wrapDegrees(aimYaw - getYRot());
        setYRot(getYRot() + net.minecraft.util.Mth.clamp(delta, -54f, 54f));
        return true;
    }

    void summon() {
        if (move().warp() || phasing()) return;
        entityData.set(CAST_TIME, level().getGameTime());
        entityData.set(CAST, assist() == Integer.MAX_VALUE ? 1 : assist() + 1);
    }

    // Only a bound server companion is protected. The client must honour tracking
    // packets, and the level must still be able to unload a chunk or a dimension.
    @Override public void kill() {
        if (followOwner == null) super.kill();
    }

    @Override public void remove(RemovalReason reason) {
        if (followOwner != null && reason.shouldDestroy()) return;
        super.remove(reason);
    }

    void retire() {
        followOwner = null;
        if (!isRemoved()) discard();
    }

    @Override public boolean isPickable() { return false; }
    @Override public boolean isPushable() { return false; }
    @Override public boolean isAttackable() { return false; }
    @Override public boolean canCollideWith(Entity other) { return false; }
    @Override public boolean canBeHitByProjectile() { return false; }
    @Override public boolean isIgnoringBlockTriggers() { return true; }
    @Override public boolean hurt(net.minecraft.world.damagesource.DamageSource source, float damage) {
        if (damage > 0) LilyConnections.struck(this, followOwner, source);
        return false;
    }
    @Override public boolean canChangeDimensions() { return false; }

    @Override public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps, boolean teleport) {
        // The two-step presentation trails the server by one tick during continuous motion.
        // Compare large corrections with the last packet too, so a fast chase cannot
        // repeatedly cross the snap threshold just because the display is still catching up.
        if (!level().isClientSide() || (distanceToSqr(x,y,z) > 64
                && (lerpSteps == 0 || destination.distanceToSqr(x,y,z) > 64))) {
            lerpSteps = 0;
            super.lerpTo(x,y,z,yaw,pitch,steps, teleport);
            return;
        }
        setYRot(yaw);
        if (x != getX() || y != getY() || z != getZ()) {
            destination = new Vec3(x,y,z);
            lerpSteps = Math.max(1, Math.min(2, steps));
        }
    }

    /** The renderer attaches a client-local clock. No pose data is synchronized or saved. */
    public interface Presentation {
        void tick(LilyFigure figure);
    }

    private static java.util.function.Supplier<Presentation> factory;
    private Presentation presentation;

    public static void installPresentation(java.util.function.Supplier<Presentation> create) {
        factory = create;
    }

    public Presentation presentation() {
        if (presentation == null && level().isClientSide() && factory != null) presentation = factory.get();
        return presentation;
    }

    @Override public void tick() {
        // No vanilla physics, pressure plates or portal travel. Validate ownership on the server.
        if (!level().isClientSide()) {
            if (!LilyFollow.owns(followOwner, this)) retire();
            return;
        }
        advanced = true;
        advancePresentation();
    }

    private void advancePresentation() {
        if (lerpSteps > 0) setPos(position().lerp(destination, 1.0 / lerpSteps--));
        Presentation state = presentation();
        if (state != null) state.tick(this);
    }

    LilyFigure(EntityType<? extends LilyFigure> type, Level level) {
        super(type, level);
        noPhysics = true;
        setInvulnerable(true);
    }

    @Override public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        // LilyPlayer samples the baked clip and masked layer once in setCustomAnimations.
    }

    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }
    @Override protected void defineSynchedData() {
        entityData.define(OWNER, -1);
        entityData.define(SHAPE, 0);
        entityData.define(MOVE, 0);
        entityData.define(SINCE, 0L);
        entityData.define(CAST, 0);
        entityData.define(CAST_TIME, 0L);
        entityData.define(PRAYER, -1L);
        entityData.define(PHASING, false);
        entityData.define(RIDING, false);
    }
    @Override protected void readAdditionalSaveData(CompoundTag tag) {}
    @Override protected void addAdditionalSaveData(CompoundTag tag) {}
    @Override public net.minecraft.network.protocol.Packet<net.minecraft.network.protocol.game.ClientGamePacketListener>
            getAddEntityPacket() {
        return net.minecraftforge.network.NetworkHooks.getEntitySpawningPacket(this);
    }
}
