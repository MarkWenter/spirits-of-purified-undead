package dev.purifiedundead.blightedarmaments;

import static dev.purifiedundead.blightedarmaments.SpiritConfig.*;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.Animation;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.UUID;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;

/** Only this non-living spirit is tracked, rendered or given a chunk ticket. */
public final class CastleHound extends SpiritCompanion implements GeoEntity {
    private Wolf pathfinder;
    private Path path;
    private LivingEntity target;
    private int nextSearch, nextPath, nextBite, lostTicks;
    private double rise;

    @Override
    protected void defineSynchedData() {}

    private static final TicketType<UUID> TICKET =
            TicketType.create("purified_undead:castle_hound", UUID::compareTo, 60);
    private ChunkPos ticket;
    private static final RawAnimation IDLE =
            RawAnimation.begin().thenLoop("animation.castle_hound.idle");
    private static final RawAnimation WALK =
            RawAnimation.begin().thenLoop("animation.castle_hound.walk");
    private static final RawAnimation RUN =
            RawAnimation.begin().thenLoop("animation.castle_hound.run");
    private static final RawAnimation BITE =
            RawAnimation.begin().then("animation.castle_hound.bite", Animation.LoopType.PLAY_ONCE);

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    public CastleHound(EntityType<? extends CastleHound> type, Level level) {
        super(type, level);
        noPhysics = false;
    }

    void bind(ServerPlayer p) {
        caster = p;
        // Use vanilla ground navigation without spawning, saving or ticking a mob.
        pathfinder = new Wolf(EntityType.WOLF, level());
        pathfinder.getNavigation().setCanFloat(true);
        recall(p);
    }

    void recall(ServerPlayer p) {
        target = null;
        path = null;
        nextPath = 0;
        rise = 0;
        lostTicks = 0;
        Vec3 v = Vec3.directionFromRotation(0, p.getYRot() + 90);
        for (int sign : new int[] {1, -1, 0}) {
            Vec3 pos = center(p).add(v.scale(1.25 * sign));
            if (sign != 0
                    && (!level().noCollision(this, getBoundingBox().move(pos.subtract(position())))
                            || level().noCollision(
                                            this,
                                            getBoundingBox()
                                                    .move(pos.subtract(position()))
                                                    .move(0, -.45, 0)))) continue;
            moveTo(pos.x, pos.y, pos.z, p.getYRot(), 0);
            setDeltaMovement(Vec3.ZERO);
            break;
        }
        if (isAddedToWorld()) maintainTicket();
    }

    void maintainTicket() {
        if (hasFormation() || HOUND_TICKET == 0 || !(level() instanceof ServerLevel l) || isRemoved()) return;
        ChunkPos here = chunkPosition();
        if (!here.equals(ticket)) {
            release();
            ticket = here;
        }
        l.getChunkSource().addRegionTicket(TICKET, here, 2, getUUID());
    }

    private void release() {
        if (ticket != null && level() instanceof ServerLevel l)
            l.getChunkSource().removeRegionTicket(TICKET, ticket, 2, getUUID());
        ticket = null;
    }

    @Override
    public void remove(RemovalReason reason) {
        release();
        super.remove(reason);
    }

    @Override
    public void onRemovedFromWorld() {
        release();
        super.onRemovedFromWorld();
    }

    private boolean allowed(LivingEntity v) {
        return v != null
                && v.level() == level()
                && v.distanceToSqr(center(caster)) <= 16 * 16
                && SpiritCombat.canHit(caster, v);
    }

    private void chooseTarget() {
        if (target != null && !allowed(target)) {
            target = null;
            path = null;
        }
        if (tickCount < nextSearch) return;
        nextSearch = tickCount + 8;
        var oldTarget = target;
        var attacker = caster.getLastHurtByMob();
        var prey = caster.getLastHurtMob();
        if (caster.tickCount - caster.getLastHurtByMobTimestamp() < 100 && allowed(attacker))
            target = attacker;
        else if (caster.tickCount - caster.getLastHurtMobTimestamp() < 100 && allowed(prey))
            target = prey;
        else if (target == null) {
            double best = 12 * 12;
            for (var v :
                    level().getEntitiesOfClass(
                                    LivingEntity.class,
                                    getBoundingBox().inflate(12),
                                    e -> SpiritCombat.hostile(caster, e))) {
                double gap = distanceToSqr(v);
                if (gap < best && v.distanceToSqr(center(caster)) <= 16 * 16 && visible(v)) {
                    target = v;
                    best = gap;
                }
            }
        }
        if (target != oldTarget) {
            path = null;
            nextPath = 0;
            lostTicks = 0;
        }
    }

    private void follow(Vec3 dest, boolean stand) {
        if (stand) {
            path = null;
            lostTicks = 0;
        } else if (tickCount >= nextPath) {
            nextPath = tickCount + 8;
            pathfinder.setPos(position());
            pathfinder.setOnGround(onGround());
            path = pathfinder.getNavigation().createPath(BlockPos.containing(dest), 0);
        }
        if (!stand && path != null) {
            while (!path.isDone()) {
                Vec3 next = path.getNextEntityPos(pathfinder);
                if (next.subtract(position()).horizontalDistanceSqr() > .13
                        || next.y - getY() > .55) {
                    dest = next;
                    break;
                }
                path.advance();
            }
        }
        Vec3 delta = dest.subtract(position());
        double d = delta.horizontalDistance();
        if (d > .02) face((float) Math.toDegrees(Math.atan2(-delta.x, delta.z)));
        double speed = stand || d < .02 ? 0 : Math.min(d, target != null ? .31 : .28) / d;
        if (isInWater()) rise = Mth.clamp(delta.y * .3 + .05, -.14, .24);
        else if (onGround() && !stand && (horizontalCollision || delta.y > .56)) rise = .42;
        else rise = onGround() ? -.08 : Math.max(-1.4, (rise - .08) * .98);
        double x = getX(), z = getZ();
        move(MoverType.SELF, new Vec3(delta.x * speed, rise, delta.z * speed));
        if (verticalCollision) rise = 0;
        if (!stand && Math.abs(getX() - x) + Math.abs(getZ() - z) < .02) lostTicks++;
        else lostTicks = 0;
        if (lostTicks > 40) {
            if (target == null) recall(caster);
            else {
                target = null;
                nextSearch = tickCount + 40;
                lostTicks = 0;
                path = null;
            }
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (isRemoved()) return;
        if (level().isClientSide()) {
            interpolate();
            return;
        }
        Vec3 home = center(caster);
        if (distanceToSqr(home) > 16 * 16) recall(caster);
        chooseTarget();
        if (target != null) {
            double reach = 1.25 + target.getBbWidth() * .5;
            boolean near = distanceToSqr(target) <= reach * reach && visible(target);
            if (near && tickCount >= nextBite) {
                nextBite = tickCount + 20;
                triggerAnim("hound", "bite");
                level().playSound(
                                null,
                                blockPosition(),
                                net.minecraft.sounds.SoundEvents.WOLF_GROWL,
                                net.minecraft.sounds.SoundSource.PLAYERS,
                                .36F,
                                1.18F);
                target.hurt(
                        new DamageSource(
                                caster.damageSources().mobAttack(caster).typeHolder(),
                                this,
                                caster),
                        4F + HOUND_BONUS);
            }
            if (isRemoved()) return;
            follow(target.position(), near);
        } else follow(home, distanceToSqr(home) < 4);
        if (!hasFormation() && HOUND_TICKET != 0 && (!chunkPosition().equals(ticket) || tickCount % 20 == 0))
            maintainTicket();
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
                new AnimationController<CastleHound>(
                                this,
                                "hound",
                                2,
                                state -> {
                                    double speed =
                                            (getX() - xo) * (getX() - xo)
                                                    + (getZ() - zo) * (getZ() - zo);
                                    return state.setAndContinue(
                                            speed > .035
                                                    ? RUN
                                                    : state.isMoving() || speed > .0004
                                                            ? WALK
                                                            : IDLE);
                                })
                        .triggerableAnim("bite", BITE));
    }
}
