package dev.purifiedundead.blightedarmaments;

import static dev.purifiedundead.blightedarmaments.SpiritConfig.*;

import dev.purifiedundead.combat.ModDamageTypes;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import org.joml.Vector3f;

public final class SporeCloud extends SpiritEntity {
    private static final DustParticleOptions SPORE =
            new DustParticleOptions(new Vector3f(.61F, .70F, .23F), 1.15F);
    private static final DustParticleOptions DUSK =
            new DustParticleOptions(new Vector3f(.41F, .25F, .52F), .95F);

    public SporeCloud(EntityType<? extends SporeCloud> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData() {}

    void cast(ServerPlayer p) {
        caster = p;
        Vec3 f = Vec3.directionFromRotation(0, p.getYRot());
        // Project a square's half-width onto the facing direction, including diagonal casts.
        setPos(p.position().add(f.scale((Math.abs(f.x) + Math.abs(f.z)) * CLOUD_SIDE * .5)));
    }

    @Override
    public void tick() {
        super.tick();
        if (isRemoved()) return;
        if (level().isClientSide()) {
            // Independent camera-facing vanilla particles leave no intersecting planes.
            int count = Math.min(15, CLOUD_SIDE * 2);
            for (int i = 0; i < count; i++) {
                double x = getX() + (random.nextDouble() - .5) * CLOUD_SIDE;
                double z = getZ() + (random.nextDouble() - .5) * CLOUD_SIDE;
                if (i % 3 == 0) {
                    level().addParticle(
                                    i % 6 == 0 ? ParticleTypes.SNEEZE : ParticleTypes.CLOUD,
                                    x,
                                    getY() + .1 + random.nextDouble() * .7,
                                    z,
                                    (random.nextDouble() - .5) * .018,
                                    .012,
                                    (random.nextDouble() - .5) * .018);
                } else {
                    level().addParticle(
                                    i % 5 == 0
                                            ? DUSK
                                            : i % 4 == 0 ? ParticleTypes.SPORE_BLOSSOM_AIR : SPORE,
                                    x,
                                    getY() + random.nextDouble() * 1.8,
                                    z,
                                    0,
                                    .014,
                                    0);
                }
            }
            return;
        }
        if (tickCount > CLOUD_DURATION) {
            discard();
            return;
        }
        if ((tickCount - 1) % CLOUD_INTERVAL != 0) return;
        AABB area = AABB.ofSize(position().add(0, 1, 0), CLOUD_SIDE, 2.5, CLOUD_SIDE);
        for (var v :
                level().getEntitiesOfClass(
                                LivingEntity.class, area, e -> SpiritCombat.hostile(caster, e))) {
            v.addEffect(
                    new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, SLOW_TICKS, SLOW_LEVEL - 1),
                    caster);
            // Match vanilla poison immunity and non-lethal floor, without a second unowned DoT.
            if (v.canBeAffected(new MobEffectInstance(MobEffects.POISON, 1)) && v.getHealth() > 1)
                v.hurt(
                        ModDamageTypes.eleineMagicOrb(level(), this, caster),
                        Math.min(CLOUD_DAMAGE, v.getHealth() - 1));
        }
    }
}
