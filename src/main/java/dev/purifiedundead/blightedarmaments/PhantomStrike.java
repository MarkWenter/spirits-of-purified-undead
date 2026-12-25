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
    public static final int SWORD = 0, AXE = 1, WAVE = 2, ARROW = 3;
    public static final int FLIGHT = 8, IMPACT = 6, SWING = 12, RIPPLE = 10;
    private static final EntityDataAccessor<Integer> FORM =
            SynchedEntityData.defineId(PhantomStrike.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> SIZE =
            SynchedEntityData.defineId(PhantomStrike.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Long> START =
            SynchedEntityData.defineId(PhantomStrike.class, EntityDataSerializers.LONG);
    private ItemStack focus = ItemStack.EMPTY;
    private LivingEntity victim;
    private Vec3 origin;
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
        return release(p, stack, kind, null, null);
    }

    /** Same strike, timing and damage as the weapon, but at a secondary point of origin. */
    public static boolean repel(ServerPlayer p, Vec3 point) {
        return release(p, ItemStack.EMPTY, WAVE, point, null);
    }

    public static boolean ambush(ServerPlayer p, Vec3 point, LivingEntity target, ItemStack axe) {
        return SpiritCombat.hostile(p, target) && release(p, axe, AXE, point, target);
    }

    /** A cosmetic high-speed shot. Only the server's validated projectile is removed,
     *  so this cannot leave a collectible arrow or hit a bystander. */
    public static boolean countershot(ServerPlayer p, Vec3 from, Vec3 to) {
        Vec3 delta = to.subtract(from);
        var strike = SpiritWeapons.STRIKE.get().create(p.serverLevel());
        if (strike == null) return false;
        strike.caster = p;
        strike.entityData.set(FORM, ARROW);
        strike.entityData.set(START, p.level().getGameTime());
        strike.entityData.set(SIZE, (float) delta.length());
        strike.setPos(from);
        strike.setYRot((float) Math.toDegrees(Math.atan2(-delta.x, delta.z)));
        strike.setXRot((float) Math.toDegrees(Math.atan2(-delta.y, delta.horizontalDistance())));
        return p.serverLevel().addFreshEntity(strike);
    }

    private static boolean release(ServerPlayer p, ItemStack stack, int kind, Vec3 origin, LivingEntity target) {
        var strike = SpiritWeapons.STRIKE.get().create(p.serverLevel());
        if (strike == null) return false;
        strike.caster = p;
        strike.origin = origin;
        strike.entityData.set(FORM, kind);
        strike.entityData.set(START, p.level().getGameTime());
        strike.source = new DamageSource(p.damageSources().playerAttack(p).typeHolder(), strike, p);
        if (kind != WAVE) strike.focus = stack.copy();
        if (kind == AXE) {
            strike.victim = origin == null ? nearest(p) : target;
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
                strike.setPos(origin != null ? origin : p.getEyePosition().add(0, -.38, 0).add(strike.direction.scale(.62)));
            }
        }
        if (!p.serverLevel().addFreshEntity(strike)) return false;
        if (origin != null) {
            p.level().playSound(null, origin.x, origin.y, origin.z,
                    kind == WAVE ? SoundEvents.SHIELD_BLOCK : SoundEvents.PLAYER_ATTACK_SWEEP,
                    net.minecraft.sounds.SoundSource.PLAYERS, .8F, .68F);
            return true;
        }
        SpiritSounds.play(
                p,
                kind == WAVE ? SoundEvents.SHIELD_BLOCK : SoundEvents.PLAYER_ATTACK_SWEEP,
                .8F,
                kind == SWORD ? 1.5F : .68F);
        return true;
    }

    private boolean clearSight() {
        if (origin == null) return caster.hasLineOfSight(victim);
        return SpiritCombat.hostile(caster, victim)
                && level().clip(new net.minecraft.world.level.ClipContext(origin, victim.getEyePosition(),
                        net.minecraft.world.level.ClipContext.Block.COLLIDER,
                        net.minecraft.world.level.ClipContext.Fluid.NONE, caster))
                        .getType() == net.minecraft.world.phys.HitResult.Type.MISS;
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
                            || victim.distanceToSqr(origin == null ? caster.position() : origin)
                                    > (EXECUTIONER_RANGE + 2) * (EXECUTIONER_RANGE + 2)) {
                        discard();
                        return;
                    }
                    placeBehind();
                    if (tickCount == IMPACT
                            && SpiritCombat.canHit(caster, victim)
                            && clearSight()) {
                        hit(victim, EXECUTIONER_DAMAGE);
                        SpiritSounds.play(caster, SoundEvents.PLAYER_ATTACK_STRONG, .75F, .66F);
                    }
                }
                if (tickCount >= SWING) discard();
            }
            case ARROW -> {
                if (tickCount >= 4) discard();
            }
            case WAVE -> {
                if (tickCount == 1) shock();
                if (tickCount >= RIPPLE) discard();
            }
            default -> discard();
        }
    }
}
