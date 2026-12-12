package dev.purifiedundead.blightedarmaments;

import static dev.purifiedundead.blightedarmaments.SpiritConfig.*;

import dev.purifiedundead.combat.FerinWispMotion;
import dev.purifiedundead.content.ModEntities;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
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
            RawAnimation.begin().thenPlay("animation.merchant_raven.attack");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    private Vec3 previous;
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

    void anchor(Player p) {
        previous = above(p);
        setPos(FerinWispMotion.idleAnchor(previous, p.getYRot(), level().getGameTime(), getId()));
        setYRot(p.getYRot());
    }

    @Override
    public void tick() {
        super.tick();
        if (isRemoved() || level().isClientSide()) return;
        Vec3 here = above(caster);
        setPos(
                FerinWispMotion.step(
                        position(),
                        here,
                        here.subtract(previous),
                        caster.getYRot(),
                        level().getGameTime(),
                        getId()));
        boolean flying = entityData.get(FLYING);
        double travel = here.distanceToSqr(previous);
        boolean shouldFly = travel > (flying ? .001 : .005);
        if (shouldFly != flying) entityData.set(FLYING, shouldFly);
        previous = here;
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
            setYRot(caster.getYRot());
            return;
        }
        Vec3 delta = aim.getEyePosition().subtract(getEyePosition());
        setYRot((float) Math.toDegrees(Math.atan2(-delta.x, delta.z)));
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
