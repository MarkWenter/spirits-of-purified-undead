package dev.purifiedundead.blightedarmaments;

import static dev.purifiedundead.blightedarmaments.SpiritConfig.*;

import dev.purifiedundead.content.ModEntities;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.Animation;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.Comparator;

public final class MerchantRaven extends SpiritEntity implements GeoEntity {
    private static final RawAnimation IDLE =
            RawAnimation.begin().thenLoop("animation.merchant_raven.idle");
    private static final RawAnimation FLY =
            RawAnimation.begin().thenLoop("animation.merchant_raven.flight");
    private static final RawAnimation FIRE =
            RawAnimation.begin()
                    .then("animation.merchant_raven.attack", Animation.LoopType.PLAY_ONCE);

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    private Vec3 previous;
    private Vec3 velocity = Vec3.ZERO;
    private int lookTicks;
    private float attackYaw;
    private int lerpSteps;
    private Vec3 packetPosition = Vec3.ZERO;
    private float previousHeading;
    private float heading;
    private boolean headingReady;
    ItemStack bell = ItemStack.EMPTY;
    private int cooldown;
    private LivingEntity aim;
    private int windup;
    private static final EntityDataAccessor<Boolean> FLYING =
            SynchedEntityData.defineId(MerchantRaven.class, EntityDataSerializers.BOOLEAN);

    public MerchantRaven(EntityType<? extends MerchantRaven> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(FLYING, false);
    }

    private Vec3 above(Player p) {
        return p.position().add(0, p.getBbHeight() + .55, 0);
    }

    void bind(ServerPlayer p, ItemStack stack) {
        caster = p;
        bell = stack.copy();
        anchor(p);
    }

    private Vec3 perch(Vec3 owner, float yaw) {
        double phase = level().getGameTime() * .085 + getId();
        return owner.add(Vec3.directionFromRotation(0, yaw).scale(1.06))
                .add(
                        Vec3.directionFromRotation(0, yaw - 90)
                                .scale(.8 + .10 * Math.sin(phase * .65)))
                .add(0, .12 * Math.sin(phase), 0);
    }

    void anchor(Player p) {
        previous = above(p);
        velocity = Vec3.ZERO;
        lookTicks = 0;
        setPos(perch(previous, p.getYRot()));
        setYRot(p.getYRot());
    }

    // Raven-only damped pursuit. Retain momentum through short stops and changes of heading.
    private void follow() {
        Vec3 here = above(caster);
        Vec3 travel = here.subtract(previous);
        if (travel.lengthSqr() > 64 || distanceToSqr(here) > 144) {
            anchor(caster);
            return;
        }
        Vec3 offset = perch(here, caster.getYRot()).subtract(position());
        Vec3 wanted = offset.scale(.31).add(travel.scale(.72));
        velocity = velocity.lerp(wanted, .38);
        double limit = Math.max(.68, travel.length() + .2);
        if (velocity.lengthSqr() > limit * limit) velocity = velocity.normalize().scale(limit);
        setPos(position().add(velocity));
        boolean flying = entityData.get(FLYING);
        boolean moving = velocity.lengthSqr() > (flying ? .0016 : .0064);
        if (moving != flying) entityData.set(FLYING, moving);
        previous = here;
    }

    // Base Entity applies remote updates immediately. Interpolate the latest packet instead.
    @Override
    public void lerpTo(
            double x, double y, double z, float yaw, float pitch, int steps, boolean teleport) {
        if (!level().isClientSide() || distanceToSqr(x, y, z) > 64 || teleport) {
            lerpSteps = 0;
            headingReady = false;
            super.lerpTo(x, y, z, yaw, pitch, steps, teleport);
            return;
        }
        // Position-only packets reuse the entity yaw. Keep that value authoritative
        // and ease only the rendered heading, or the next packet cuts a turn short.
        setYRot(yaw);
        if (x != getX() || y != getY() || z != getZ()) {
            packetPosition = new Vec3(x, y, z);
            lerpSteps = Mth.clamp(steps, 1, 3);
        }
    }

    private void interpolate() {
        if (lerpSteps > 0) setPos(position().lerp(packetPosition, 1D / lerpSteps--));
        previousHeading = headingReady ? heading : getYRot();
        heading = Mth.rotLerp(.55F, previousHeading, getYRot());
        headingReady = true;
    }

    public float renderHeading(float partial) {
        return headingReady ? Mth.rotLerp(partial, previousHeading, heading) : getYRot();
    }

    private void face(float heading) {
        setYRot(getYRot() + Mth.clamp(Mth.wrapDegrees(heading - getYRot()), -45F, 45F));
    }

    @Override
    public void tick() {
        super.tick();
        if (isRemoved()) return;
        if (level().isClientSide()) {
            interpolate();
            return;
        }
        follow();
        if (--cooldown <= 0 && aim == null) {
            aim =
                    level()
                            .getEntitiesOfClass(
                                    LivingEntity.class,
                                    getBoundingBox().inflate(RAVEN_RANGE),
                                    v ->
                                            SpiritCombat.hostile(caster, v)
                                                    && distanceToSqr(v) <= RAVEN_RANGE * RAVEN_RANGE
                                                    && visible(v))
                            .stream()
                            .min(Comparator.comparingDouble(v -> distanceToSqr(v)))
                            .orElse(null);
            cooldown = aim == null ? 6 : RAVEN_INTERVAL;
            if (aim != null) {
                triggerAnim("raven", "attack");
                windup = 4;
            }
        }
        if (aim == null) {
            if (lookTicks > 0) {
                lookTicks--;
                face(attackYaw);
            } else face(caster.getYRot());
            return;
        }
        Vec3 delta = aim.getEyePosition().subtract(getEyePosition());
        attackYaw = (float) Math.toDegrees(Math.atan2(-delta.x, delta.z));
        lookTicks = 8;
        face(attackYaw);
        if (--windup == 0) {
            if (SpiritCombat.hostile(caster, aim)
                    && aim.level() == level()
                    && visible(aim)
                    && distanceToSqr(aim) <= RAVEN_RANGE * RAVEN_RANGE) {
                Vec3 wing = Vec3.directionFromRotation(0, getYRot() + 90);
                for (int sign : new int[] {-1, 1}) {
                    var orb = ModEntities.ELEINE_MAGIC_ORB.get().create(level());
                    if (orb != null) {
                        orb.configureRaven(
                                caster,
                                aim,
                                position().add(0, .42, 0).add(wing.scale(sign * .38)),
                                bell);
                        level().addFreshEntity(orb);
                    }
                }
            }
            aim = null;
        }
    }

    private boolean visible(LivingEntity v) {
        return level().clip(
                                new net.minecraft.world.level.ClipContext(
                                        getEyePosition(),
                                        v.getEyePosition(),
                                        net.minecraft.world.level.ClipContext.Block.COLLIDER,
                                        net.minecraft.world.level.ClipContext.Fluid.NONE,
                                        this))
                        .getType()
                == net.minecraft.world.phys.HitResult.Type.MISS;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(
                new AnimationController<MerchantRaven>(
                                this,
                                "raven",
                                2,
                                state -> state.setAndContinue(entityData.get(FLYING) ? FLY : IDLE))
                        .triggerableAnim("attack", FIRE));
    }
}
