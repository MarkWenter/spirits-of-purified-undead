package dev.purifiedundead.blightedarmaments;

import static dev.purifiedundead.blightedarmaments.SpiritConfig.*;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The renderer samples a clip. Only the server tests the swept path, selected victim or blast. */
public final class PhantomStrike extends SpiritEntity {
    public static final int SWORD = 0, AXE = 1, WAVE = 2;
    public static final int FLIGHT = 8, IMPACT = 6, SWING = 12, RIPPLE = 10;
    private static final EntityDataAccessor<Integer> FORM =
            SynchedEntityData.defineId(PhantomStrike.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> SIZE =
            SynchedEntityData.defineId(PhantomStrike.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Long> START =
            SynchedEntityData.defineId(PhantomStrike.class, EntityDataSerializers.LONG);
    private ItemStack focus = ItemStack.EMPTY;
    private LivingEntity victim;
    private Set<Integer> struck;
    private Vec3 direction;
    private DamageSource source;

    public PhantomStrike(EntityType<? extends PhantomStrike> type, Level level) {
        super(type, level);
        noCulling = true;
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(FORM, 0);
        entityData.define(SIZE, 1F);
        entityData.define(START, 0L);
    }

    public int form() {
        return entityData.get(FORM);
    }

    public float size() {
        return entityData.get(SIZE);
    }

    public float elapsed(float partial) {
        return Math.max(0, level().getGameTime() - entityData.get(START) + partial);
    }

    private static LivingEntity nearest(ServerPlayer p) {
        Vec3 origin = p.getEyePosition(), look = p.getLookAngle();
        LivingEntity picked = null;
        double best = EXECUTIONER_RANGE * EXECUTIONER_RANGE;
        for (var target :
                p.level()
                        .getEntitiesOfClass(
                                LivingEntity.class,
                                p.getBoundingBox().inflate(EXECUTIONER_RANGE))) {
            var delta = target.getBoundingBox().getCenter().subtract(origin);
            double distance = delta.lengthSqr(), along = look.dot(delta);
            if (distance > best
                    || along <= 0
                    || along * along < distance * .5
                    || !SpiritCombat.canHit(p, target)
                    || !p.hasLineOfSight(target)) continue;
            best = distance;
            picked = target;
        }
        return picked;
    }

    static boolean release(ServerPlayer p, ItemStack stack, int kind) {
        var strike = SpiritWeapons.STRIKE.get().create(p.serverLevel());
        if (strike == null) return false;
        strike.caster = p;
        strike.entityData.set(FORM, kind);
        strike.entityData.set(START, p.level().getGameTime());
        strike.source = new DamageSource(p.damageSources().playerAttack(p).typeHolder(), strike, p);
        if (kind != WAVE) strike.focus = stack.copy();
        if (kind == AXE) {
            strike.victim = nearest(p);
            if (strike.victim == null) return false;
            strike.placeBehind();
        } else {
            strike.direction = p.getLookAngle();
            strike.setYRot(p.getYRot());
            strike.setXRot(p.getXRot());
            if (kind == SWORD) {
                strike.entityData.set(SIZE, SENTINEL_RANGE);
                strike.struck = new HashSet<>();
                strike.setPos(p.getEyePosition().add(0, -.15, 0));
            } else {
                strike.entityData.set(SIZE, SUBJECT_RADIUS);
                strike.setPos(p.getEyePosition().add(0, -.38, 0).add(strike.direction.scale(.62)));
            }
        }
        if (!p.serverLevel().addFreshEntity(strike)) return false;
        SpiritSounds.play(
                p,
                kind == WAVE ? SoundEvents.SHIELD_BLOCK : SoundEvents.PLAYER_ATTACK_SWEEP,
                .8F,
                kind == SWORD ? 1.5F : .68F);
        return true;
    }

    private void placeBehind() {
        float yaw = victim.getYRot();
        setYRot(yaw);
        setPos(
                victim.getBoundingBox()
                        .getCenter()
                        .subtract(
                                Vec3.directionFromRotation(0, yaw)
                                        .scale(victim.getBbWidth() * .5 + .57)));
    }

    private void hit(LivingEntity target, float base) {
        if (base <= 0) return;
        float damage = base + EnchantmentHelper.getDamageBonus(focus, target.getMobType());
        SpiritCombat.meleeHit(target, source, damage);
    }

    private void sweep() {
        Vec3 a = position().add(direction.scale((tickCount - 1) * size() / FLIGHT));
        Vec3 b = position().add(direction.scale(tickCount * size() / FLIGHT));
        for (var v : level().getEntitiesOfClass(LivingEntity.class, new AABB(a, b).inflate(.5))) {
            if (struck.contains(v.getId()) || !SpiritCombat.canHit(caster, v)) continue;
            AABB box = v.getBoundingBox().inflate(.45);
            if (!box.contains(a) && box.clip(a, b).isEmpty()) continue;
            struck.add(v.getId());
            hit(v, SENTINEL_DAMAGE);
        }
    }

    private void shock() {
        for (var v :
                level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(size()))) {
            if (v.getBoundingBox().distanceToSqr(position()) <= size() * size()
                    && SpiritCombat.canHit(caster, v)) SpiritCombat.meleeHit(v, source, SUBJECT_DAMAGE);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (isRemoved() || level().isClientSide()) return;
        switch (form()) {
            case SWORD -> {
                if (tickCount <= FLIGHT) sweep();
                if (tickCount >= FLIGHT + 2) discard();
            }
            case AXE -> {
                if (tickCount <= IMPACT) {
                    if (victim == null
                            || victim.level() != level()
                            || !victim.isAlive()
                            || victim.distanceToSqr(caster)
                                    > (EXECUTIONER_RANGE + 2) * (EXECUTIONER_RANGE + 2)) {
                        discard();
                        return;
                    }
                    placeBehind();
                    if (tickCount == IMPACT
                            && SpiritCombat.canHit(caster, victim)
                            && caster.hasLineOfSight(victim)) {
                        hit(victim, EXECUTIONER_DAMAGE);
                        SpiritSounds.play(caster, SoundEvents.PLAYER_ATTACK_STRONG, .75F, .66F);
                    }
                }
                if (tickCount >= SWING) discard();
            }
            case WAVE -> {
                if (tickCount == 1) shock();
                if (tickCount >= RIPPLE) discard();
            }
            default -> discard();
        }
    }
}
