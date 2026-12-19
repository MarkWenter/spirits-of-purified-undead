package dev.purifiedundead.blightedarmaments;

import static dev.purifiedundead.blightedarmaments.ArsenalConfig.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.*;
import net.minecraft.stats.Stats;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.AABB;
import net.minecraft.network.syncher.*;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import dev.purifiedundead.content.ModEffects;

import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import java.util.HashSet;

import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.Animation;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/** Owner-following cut or ballistic projectile. Client poses never decide hits. */
public final class ArsenalCast extends SpiritEntity implements GeoEntity {
    private static final RawAnimation LEAP =
            RawAnimation.begin().thenPlayAndHold("animation.cliff_chief.leap");
    private static final RawAnimation SLAM =
            RawAnimation.begin().thenPlayAndHold("animation.cliff_chief.slam");
    private AnimatableInstanceCache cache;
    private int landedTicks;

    public int landedTicks() {
        return landedTicks;
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        if (cache == null) cache = GeckoLibUtil.createInstanceCache(this);
        return cache;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(
                new AnimationController<ArsenalCast>(
                        this,
                        "pounce",
                        0,
                        state -> state.setAndContinue(form() == LANDED ? SLAM : LEAP)));
    }

    public static final int FIN = 1, CLAW = 2, FIRE = 3, IMPACT = 4, LANDED = 5;
    private static final EntityDataAccessor<Float> RADIUS =
            SynchedEntityData.defineId(ArsenalCast.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> FORM =
            SynchedEntityData.defineId(ArsenalCast.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> OWNER =
            SynchedEntityData.defineId(ArsenalCast.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> LIFE =
            SynchedEntityData.defineId(ArsenalCast.class, EntityDataSerializers.INT);
    private final HashSet<Integer> victims = new HashSet<>();
    private ItemStack focus = ItemStack.EMPTY;
    private Vec3 velocity = Vec3.ZERO;

    public ArsenalCast(EntityType<? extends ArsenalCast> type, Level level) {
        super(type, level);
        noCulling = true;
    }

    @Override
    protected void defineSynchedData() {
        var d = entityData;
        d.define(RADIUS, 3F);
        d.define(FORM, 0);
        d.define(OWNER, -1);
        d.define(LIFE, 1);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 48 * 48;
    }

    public int form() {
        return entityData.get(FORM);
    }

    public int life() {
        return entityData.get(LIFE);
    }

    private static final java.util.Map<Entity, java.lang.ref.WeakReference<ArsenalCast>>
            CLIENT_SPINS = new java.util.WeakHashMap<>();

    public static ArsenalCast clientSpin(Entity player) {
        if (!player.level().isClientSide() || CLIENT_SPINS.isEmpty()) return null;
        var ref = CLIENT_SPINS.get(player);
        if (ref == null) return null;
        var spin = ref.get();
        if (spin != null
                && !spin.isRemoved()
                && spin.level() == player.level()
                && spin.tickCount < spin.life()) return spin;
        CLIENT_SPINS.remove(player);
        return null;
    }

    public Entity owner() {
        return level().getEntity(entityData.get(OWNER));
    }

    private static ArsenalCast create(ServerPlayer p, int form, int life, ItemStack stack) {
        var e = SpiritWeapons.CAST.get().create(p.serverLevel());
        if (e == null) return null;
        e.caster = p;
        e.focus = stack.copy();
        e.setYRot(p.getYRot());
        if (form == FIN) e.setXRot(p.getXRot());
        e.entityData.set(FORM, form);
        e.entityData.set(LIFE, life);
        e.entityData.set(OWNER, p.getId());
        e.setPos(p.position().add(0, p.getBbHeight() * .55, 0));
        return e;
    }

    public static boolean trail(ServerPlayer p, boolean fin) {
        var stack = p.getMainHandItem();
        var e = create(p, fin ? FIN : CLAW, fin ? FIN_TRAIL : CLAW_TRAIL, stack);
        if (e == null || !p.serverLevel().addFreshEntity(e)) return false;
        if (fin) p.getCooldowns().addCooldown(stack.getItem(), FIN_COOLDOWN);
        if (fin) SpiritSounds.play(p, SoundEvents.TRIDENT_RIPTIDE_3, 1, .98F);
        else SpiritSounds.play(p, SoundEvents.PLAYER_ATTACK_SWEEP, .86F, .87F);
        p.awardStat(Stats.ITEM_USED.get(stack.getItem()));
        return true;
    }

    public float radius() {
        return entityData.get(RADIUS);
    }

    static ArsenalCast impact(ServerPlayer p, float radius) {
        var e = create(p, IMPACT, 13, p.getMainHandItem());
        if (e == null) return null;
        e.setPos(p.position().add(0, .075, 0));
        e.entityData.set(RADIUS, radius);
        return p.serverLevel().addFreshEntity(e) ? e : null;
    }

    private static final net.minecraft.core.particles.DustParticleOptions FOAM =
            new net.minecraft.core.particles.DustParticleOptions(
                    new org.joml.Vector3f(.63F, .73F, 1F), .86F);
    private static final net.minecraft.core.particles.DustParticleOptions CINDER =
            new net.minecraft.core.particles.DustParticleOptions(
                    new org.joml.Vector3f(.92F, .095F, .15F), .81F);

    // One short pair per client tick, independent of display frame rate.
    private void flecks() {
        if (tickCount > 9 || tickCount > life()) return;
        var p = owner();
        if (p == null || p.distanceToSqr(this) > 144) return;
        boolean fin = form() == FIN;
        if (fin && clientSpin(p) != this)
            CLIENT_SPINS.put(p, new java.lang.ref.WeakReference<>(this));
        double yaw = Math.toRadians(getYRot()), c = Math.cos(yaw), s = Math.sin(yaw);
        for (int sign = -1; sign <= 1; sign += 2) {
            if (fin) {
                double angle = tickCount * 1.13;
                double y = sign * Math.sin(angle);
                double x = sign * Math.cos(angle);
                Vec3 offset =
                        new Vec3(x, y, .54)
                                .xRot(-getXRot() * ((float) Math.PI / 180))
                                .yRot((float) -yaw);
                var location = p.position().add(0, p.getBbHeight() * .55, 0).add(offset);
                level().addParticle(
                                p.isInWater() ? ParticleTypes.BUBBLE : FOAM,
                                location.x,
                                location.y,
                                location.z,
                                offset.x * .11,
                                offset.y * .11,
                                offset.z * .11);
                continue;
            }
            double side = sign * (.65 + random.nextDouble() * .43);
            double front = random.nextDouble() - .5;
            double dy = .23 + 1.37 * tickCount / life();
            level().addParticle(
                            CINDER,
                            p.getX() + c * side - s * front,
                            p.getY() + dy,
                            p.getZ() + s * side + c * front,
                            c * side * .038 + s * .056,
                            .14,
                            s * side * .038 - c * .056);
        }
    }

    private void debris() {
        if (tickCount > 8) return;
        double t = tickCount / 8.0;
        double r = radius() * (1 - (1 - t) * (1 - t));
        for (int j = 0; j < 9; j++) {
            double a = 2 * Math.PI * (j + random.nextDouble()) / 9;
            double u = Math.cos(a), v = Math.sin(a), x = getX() + u * r, z = getZ() + v * r;
            var floor = net.minecraft.core.BlockPos.containing(x, getY() - .28, z);
            if (!level().hasChunkAt(floor)) continue;
            var surface = level().getBlockState(floor);
            if (surface.isAir()) continue;
            if ((j + tickCount) % 2 == 0)
                level().addParticle(
                                new net.minecraft.core.particles.BlockParticleOption(
                                        ParticleTypes.BLOCK, surface),
                                x,
                                getY() + .07,
                                z,
                                u * .16,
                                .16 + random.nextDouble() * .23,
                                v * .16);
            else
                level().addParticle(
                                ParticleTypes.POOF,
                                x,
                                getY() + .07,
                                z,
                                u * .07,
                                .05 + random.nextDouble() * .085,
                                v * .07);
        }
    }

    static boolean fireball(ServerPlayer p, ItemStack stack) {
        var e = create(p, FIRE, 80, stack);
        if (e == null) return false;
        e.setPos(p.getEyePosition());
        var dir = Vec3.directionFromRotation(0, p.getYRot());
        e.velocity = dir.scale(CHIEF_SPEED).add(0, .48 + .38 * p.getLookAngle().y, 0);
        return p.serverLevel().addFreshEntity(e);
    }

    @Override
    public void tick() {
        super.tick();
        if (isRemoved()) return;
        if (form() == LANDED) {
            ++landedTicks;
            if (!level().isClientSide() && landedTicks >= 10) discard();
            else if (level().isClientSide() && landedTicks <= 4) {
                for (int i = 0; i < 10; i++) {
                    double a = i * Math.PI / 5 + landedTicks * .41;
                    double dx = Math.cos(a), dz = Math.sin(a);
                    level().addParticle(
                                    i % 3 == 0 ? ParticleTypes.FLAME : CINDER,
                                    getX() + dx * 1.25,
                                    getY() + .12,
                                    getZ() + dz * 1.25,
                                    dx * .19,
                                    .18 + random.nextDouble() * .4,
                                    dz * .19);
                }
            }
            return;
        }
        if (level().isClientSide()) {
            if (form() == FIN || form() == CLAW) {
                flecks();
                return;
            }
            if (form() == IMPACT) {
                debris();
                return;
            }
            if (form() == FIRE) {
                level().addParticle(
                                ParticleTypes.FLAME,
                                getX() + random.nextGaussian() * .24,
                                getY() + random.nextGaussian() * .24,
                                getZ() + random.nextGaussian() * .24,
                                0,
                                .02,
                                0);
                if ((tickCount & 1) == 0)
                    level().addParticle(
                                    ParticleTypes.LARGE_SMOKE, getX(), getY(), getZ(), 0, .03, 0);
            }
            return;
        }
        if (tickCount > life()) {
            discard();
            return;
        }
        if (form() == IMPACT) return;
        if (form() == FIRE) {
            fly();
            return;
        }
        var start = position();
        var end = caster.position().add(0, caster.getBbHeight() * .55, 0);
        if (start.distanceToSqr(end) > 144) {
            discard();
            return;
        }
        setPos(end);
        boolean fin = form() == FIN;
        double width = fin ? 1.03 : 1.46;
        if (fin) end = end.add(Vec3.directionFromRotation(getXRot(), getYRot()).scale(.82));
        for (var target :
                level().getEntitiesOfClass(
                                LivingEntity.class,
                                new AABB(start, end).inflate(width),
                                e ->
                                        !victims.contains(e.getId())
                                                && SpiritCombat.canHit(caster, e))) {
            var box = target.getBoundingBox().inflate(width);
            if (!box.contains(start) && !box.contains(end) && box.clip(start, end).isEmpty())
                continue;
            victims.add(target.getId());
            strike(
                    caster,
                    target,
                    focus,
                    fin ? FIN_DAMAGE : CLAW_DAMAGE,
                    0,
                    false,
                    new DamageSource(
                            caster.damageSources().playerAttack(caster).typeHolder(),
                            this,
                            caster));
        }
        if (tickCount == life()
                || caster.onGround() && tickCount > 1 && !(fin && caster.isInWater())) discard();
    }

    private void fly() {
        Vec3 start = position(), end = start.add(velocity);
        if (!level().hasChunkAt(net.minecraft.core.BlockPos.containing(end))) {
            discard();
            return;
        }
        var hit =
                level().clip(
                                new ClipContext(
                                        start,
                                        end,
                                        ClipContext.Block.COLLIDER,
                                        ClipContext.Fluid.NONE,
                                        this));
        Vec3 at = hit.getLocation();
        boolean impact = hit.getType() != HitResult.Type.MISS;
        double distance = start.distanceToSqr(at);
        double floor = at.y;
        for (var v :
                level().getEntitiesOfClass(
                                LivingEntity.class,
                                new AABB(start, at).inflate(.72),
                                e -> SpiritCombat.canHit(caster, e))) {
            var box = v.getBoundingBox().inflate(.68);
            var point = box.contains(start) ? start : box.clip(start, at).orElse(null);
            if (point != null && point.distanceToSqr(start) <= distance) {
                at = point;
                floor = Math.max(v.getY(), at.y - 1.5);
                distance = start.distanceToSqr(at);
                impact = true;
            }
        }
        setPos(at);
        if (!impact) {
            velocity = velocity.add(0, -.078, 0);
            return;
        }
        double r = CHIEF_SIDE * .5;
        for (var v :
                level().getEntitiesOfClass(
                                LivingEntity.class,
                                new AABB(at, at).inflate(r),
                                e -> SpiritCombat.canHit(caster, e)))
            SpiritCombat.bowHit(caster, this, v, focus, CHIEF_DAMAGE);
        var w = caster.serverLevel();
        w.sendParticles(
                ParticleTypes.FLAME, getX(), floor + .25, getZ(), 22, r * .4, .33, r * .4, .1);
        w.sendParticles(
                ParticleTypes.EXPLOSION,
                getX(),
                floor + .25,
                getZ(),
                3,
                r * .33,
                .28,
                r * .33,
                .01);
        w.playSound(
                null,
                blockPosition(),
                SoundEvents.GENERIC_EXPLODE,
                net.minecraft.sounds.SoundSource.PLAYERS,
                1,
                .78F);
        // Contact has already dealt its one hit. The pose and spray can now finish.
        setPos(at.x, floor, at.z);
        entityData.set(FORM, LANDED);
    }

    static boolean strike(
            ServerPlayer p,
            LivingEntity v,
            ItemStack weapon,
            float amount,
            float height,
            boolean first,
            DamageSource src) {

        amount += EnchantmentHelper.getDamageBonus(weapon, v.getMobType());
        if (!SpiritCombat.meleeHit(v, src, amount)) return false;
        int fire =
                weapon.getEnchantmentLevel(
                        net.minecraft.world.item.enchantment.Enchantments.FIRE_ASPECT);
        int knock =
                weapon.getEnchantmentLevel(
                        net.minecraft.world.item.enchantment.Enchantments.KNOCKBACK);
        if (fire > 0) v.setSecondsOnFire(fire * 4);
        if (knock > 0) v.knockback(.5 * knock, p.getX() - v.getX(), p.getZ() - v.getZ());

        return true;
    }
}
