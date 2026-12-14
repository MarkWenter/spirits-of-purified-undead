package dev.purifiedundead.blightedarmaments;

import static dev.purifiedundead.blightedarmaments.SpiritConfig.*;

import dev.purifiedundead.combat.FerinCombatEvents;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

public final class SiegridFlail extends SpiritEntity {
    public static final float LEADER_TILT = 15F;
    private static final double SLOPE = Math.tan(Math.toRadians(LEADER_TILT));
    private static final EntityDataAccessor<Boolean> LEADER =
            SynchedEntityData.defineId(SiegridFlail.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> RADIUS =
            SynchedEntityData.defineId(SiegridFlail.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> PERIOD =
            SynchedEntityData.defineId(SiegridFlail.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> AIR =
            SynchedEntityData.defineId(SiegridFlail.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Long> START =
            SynchedEntityData.defineId(SiegridFlail.class, EntityDataSerializers.LONG);
    private final Map<Integer, Integer> nextHit = new HashMap<>();
    private ItemStack focus = ItemStack.EMPTY;

    private boolean paired;
    private float critical = 1;

    private Vec3 origin, forward;

    public SiegridFlail(EntityType<? extends SiegridFlail> type, Level level) {
        super(type, level);
        noCulling = true;
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(LEADER, false);
        entityData.define(RADIUS, 11F);
        entityData.define(PERIOD, 6);
        entityData.define(AIR, false);
        entityData.define(START, 0L);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return leader() ? distance < 64 * 64 : super.shouldRenderAtSqrDistance(distance);
    }

    public boolean leader() {
        return entityData.get(LEADER);
    }

    public float radius() {
        return entityData.get(RADIUS);
    }

    public boolean vertical() {
        return entityData.get(AIR);
    }

    public float angle(float partial) {
        return (level().getGameTime() - entityData.get(START) + partial)
                * 360F
                / (leader() ? entityData.get(PERIOD) : FLAIL_PERIOD);
    }

    static boolean cast(ServerPlayer p, ItemStack stack) {
        var f = SpiritWeapons.FLAIL.get().create(p.serverLevel());
        if (f == null) return false;
        f.caster = p;
        f.focus = stack.copy();
        f.paired = SpiritCombat.paired(p);
        if (f.paired) f.critical = FerinCombatEvents.rollStageCritical(p).multiplier();
        boolean leader = stack.is(SpiritWeapons.LEADER.get());
        f.entityData.set(LEADER, leader);
        if (leader) {
            f.entityData.set(RADIUS, ArsenalConfig.LEADER_RADIUS);
            f.entityData.set(PERIOD, ArsenalConfig.LEADER_PERIOD);
        }
        f.entityData.set(AIR, !leader && !p.onGround());
        f.entityData.set(START, p.level().getGameTime());
        f.setYRot(p.getYRot());
        f.forward = Vec3.directionFromRotation(0, p.getYRot());
        f.origin = p.position().add(0, 1.04, 0);
        if (leader) f.origin = f.origin.add(f.forward.scale(2));
        f.setPos(f.origin);
        return p.serverLevel().addFreshEntity(f);
    }

    private Vec3 head(double t) {
        double a = Math.PI * 2 * t / FLAIL_PERIOD;
        Vec3 side = vertical() ? new Vec3(0, 1, 0) : new Vec3(forward.z, 0, -forward.x);
        return origin.add(
                        forward.scale(
                                (vertical() ? FLAIL_TRAVEL * t / FLAIL_DURATION : 0)
                                        + FLAIL_REACH * Math.cos(a)))
                .add(side.scale(FLAIL_REACH * Math.sin(a)));
    }

    @Override
    public void tick() {
        super.tick();
        if (isRemoved() || level().isClientSide()) return;
        if (leader()) {
            if (tickCount > ArsenalConfig.LEADER_TICKS) {
                discard();
                return;
            }
            sweep();
            return;
        }
        if (tickCount > FLAIL_DURATION) {
            discard();
            return;
        }
        if (vertical())
            setPos(origin.add(forward.scale(FLAIL_TRAVEL * tickCount / FLAIL_DURATION)));
        Vec3 a = head(tickCount - 1), b = head(tickCount);
        // Sweep the head between adjacent samples to avoid gaps at low tick rates.
        for (LivingEntity v :
                level().getEntitiesOfClass(
                                LivingEntity.class, new AABB(a, b).inflate(.68), this::eligible)) {
            AABB box = v.getBoundingBox().inflate(.68);
            if (!(box.contains(a) || box.contains(b) || box.clip(a, b).isPresent())) continue;
            nextHit.put(v.getId(), tickCount + FLAIL_HIT_INTERVAL);
            SpiritCombat.flail(caster, this, v, focus, paired, critical);
        }
        if (tickCount % 40 == 0) nextHit.values().removeIf(t -> t <= tickCount);
    }

    // One radial arm. Test its swept sector, including ground targets below the inclined stroke.
    private void sweep() {
        double r = radius(), step = 2 * Math.PI / ArsenalConfig.LEADER_PERIOD;
        AABB area = getBoundingBox().inflate(r + 1, r * SLOPE + 1, r + 1);
        for (var v :
                level().getEntitiesOfClass(
                                LivingEntity.class,
                                area,
                                e -> nextHit.getOrDefault(e.getId(), 0) <= tickCount)) {
            double dx = v.getX() - getX(), dz = v.getZ() - getZ();
            double x = dx * forward.z - dz * forward.x, z = dz * forward.z + dx * forward.x;
            if (!ArsenalMath.sweep(x, z, r, step * tickCount, step, .55 + v.getBbWidth() * .5))
                continue;
            double y = getY() - z * SLOPE;
            var box = v.getBoundingBox();
            if (box.maxY < Math.min(getY(), y) - 1
                    || box.minY > Math.max(getY(), y) + 1
                    || !SpiritCombat.canHit(caster, v)) continue;
            nextHit.put(v.getId(), tickCount + ArsenalConfig.LEADER_HIT_INTERVAL);
            SpiritCombat.flail(caster, this, v, focus, paired, critical);
        }
        if (tickCount % 40 == 0) nextHit.values().removeIf(t -> t <= tickCount);
    }

    private boolean eligible(LivingEntity v) {
        return nextHit.getOrDefault(v.getId(), 0) <= tickCount && SpiritCombat.canHit(caster, v);
    }
}
