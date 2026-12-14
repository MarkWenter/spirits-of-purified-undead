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

public final class DragonMist extends SpiritEntity {
    private static final EntityDataAccessor<Long> START =
            SynchedEntityData.defineId(DragonMist.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Integer> SIDE =
            SynchedEntityData.defineId(DragonMist.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DURATION =
            SynchedEntityData.defineId(DragonMist.class, EntityDataSerializers.INT);
    private RotDragon apparition;

    public DragonMist(EntityType<? extends DragonMist> type, Level level) {
        super(type, level);
        noCulling = true;
    }

    @Override
    protected void defineSynchedData() {
        var d = entityData;
        d.define(START, 0L);
        d.define(SIDE, 13);
        d.define(DURATION, 1200);
    }

    // Entity's tiny logical box is unrelated to the 13-block volume.
    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 64 * 64;
    }

    public int age() {
        return (int) (level().getGameTime() - entityData.get(START)) - RotDragon.RISE;
    }

    public int duration() {
        return entityData.get(DURATION);
    }

    public double radius() {
        return entityData.get(SIDE) * .5;
    }

    boolean expired() {
        return age() >= duration();
    }

    static DragonMist create(ServerPlayer p) {
        var w = p.serverLevel();
        var fog = SpiritWeapons.MIST.get().create(w);
        var dragon = SpiritWeapons.DRAGON.get().create(w);
        if (fog == null || dragon == null) return null;
        var f = Vec3.directionFromRotation(0, p.getYRot());
        var center = p.position().add(f.scale(3.6));
        fog.setPos(center);
        fog.caster = p;
        fog.setYRot(p.getYRot());
        fog.entityData.set(START, w.getGameTime());
        fog.entityData.set(SIDE, FOG_SIDE);
        fog.entityData.set(DURATION, FOG_TICKS);
        dragon.setPos(center.add(0, 2.2, 0));
        dragon.setYRot(p.getYRot());
        dragon.caster = p;
        if (!w.addFreshEntity(fog)) return null;
        if (!w.addFreshEntity(dragon)) {
            fog.discard();
            return null;
        }
        fog.apparition = dragon;
        return fog;
    }

    @Override
    public void remove(RemovalReason why) {
        if (apparition != null && !apparition.isRemoved()) apparition.discard();
        apparition = null;
        super.remove(why);
    }

    @Override
    public void tick() {
        super.tick();
        if (isRemoved()) return;
        int t = age();
        if (t < 0) return;
        double r = radius();
        if (level().isClientSide()) {
            if (t < 20) {
                double yaw = Math.toRadians(getYRot());
                for (int i = 0; i < 6; i++)
                    level().addParticle(
                                    i % 3 == 0 ? ParticleTypes.CRIMSON_SPORE : ParticleTypes.SMOKE,
                                    getX() - Math.sin(yaw) * 1.06,
                                    getY() + 4.95,
                                    getZ() + Math.cos(yaw) * 1.06,
                                    random.nextGaussian() * .19,
                                    .17,
                                    random.nextGaussian() * .19);
            }
            if (t < duration())
                for (int i = 0; i < 3; i++)
                    level().addParticle(
                                    ParticleTypes.CRIMSON_SPORE,
                                    getX() + (random.nextDouble() * 2 - 1) * r,
                                    getY() + random.nextDouble() * 2,
                                    getZ() + (random.nextDouble() * 2 - 1) * r,
                                    0,
                                    .03,
                                    0);
            return;
        }
        if (expired()) {
            discard();
            return;
        }
        if (t == 0)
            level().playSound(
                            null,
                            blockPosition(),
                            SoundEvents.ENDER_DRAGON_SHOOT,
                            net.minecraft.sounds.SoundSource.PLAYERS,
                            .85F,
                            .62F);
        if (t % FOG_INTERVAL != 0) return;
        var box =
                new AABB(
                        getX() - r,
                        getY() - .75,
                        getZ() - r,
                        getX() + r,
                        getY() + 3.25,
                        getZ() + r);
        DamageSource src = caster.damageSources().indirectMagic(this, caster);
        for (var target :
                level().getEntitiesOfClass(
                                LivingEntity.class, box, e -> SpiritCombat.canHit(caster, e))) {
            SpiritCombat.hit(target, src, FOG_DAMAGE);
            if (target.isAlive())
                target.addEffect(
                        new MobEffectInstance(
                                ModEffects.CORROSION.get(), CORROSION_TICKS, 0, false, false, true),
                        caster);
        }
    }
}
