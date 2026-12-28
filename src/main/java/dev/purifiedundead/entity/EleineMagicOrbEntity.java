package dev.purifiedundead.entity;

import dev.purifiedundead.combat.ModDamageTypes;
import dev.purifiedundead.blightedarmaments.SpiritCombat;
import dev.purifiedundead.blightedarmaments.SpiritConfig;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractHurtingProjectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.BlockHitResult;

import java.util.UUID;

/** Visible, finite-life magic orb with mild steering and normal wall collision. */
public final class EleineMagicOrbEntity extends AbstractHurtingProjectile {
    // Cosmetic only. Both casters have a player owner and the bell stays on the server.
    private static final EntityDataAccessor<Boolean> ELEINE_EFFECT =
            SynchedEntityData.defineId(EleineMagicOrbEntity.class, EntityDataSerializers.BOOLEAN);
    private static final ParticleOptions WISP =
            new net.minecraft.core.particles.DustParticleOptions(
                    new org.joml.Vector3f(0.72F, 0.16F, 0.97F), 0.48F);
    private static final ParticleOptions EMBER =
            new net.minecraft.core.particles.DustParticleOptions(
                    new org.joml.Vector3f(0.65F, 0.025F, 0.04F), 0.65F);
    private static final ParticleOptions SOOT =
            new net.minecraft.core.particles.DustParticleOptions(
                    new org.joml.Vector3f(0.035F, 0.012F, 0.02F), 1.15F);
    private final java.util.List<Vec3> trail = new java.util.ArrayList<>();
    private final java.util.List<Vec3> trailView = java.util.Collections.unmodifiableList(trail);

    // Presentation only. Vanilla moves the projectile immediately when a tracking packet
    // arrives, sometimes halfway through drawing the current tick.
    private Vec3 visualEnd;

    public Vec3 effectPosition(float partial) {
        if (visualEnd == null || trail.isEmpty()) {
            return new Vec3(xOld, yOld, zOld).lerp(position(), partial);
        }
        return trail.get(0).lerp(visualEnd, partial);
    }

    public java.util.List<Vec3> trailPositions() {
        return trailView;
    }

    public static final double SPEED = 0.55D;
    public static final double TURN_STRENGTH = 0.12D;
    public static final int LIFE_TICKS = 60;

    private UUID targetId;
    private float damage;
    private ItemStack ravenBell = ItemStack.EMPTY;

    public void configureRaven(Player owner, LivingEntity target, Vec3 origin, ItemStack bell) {
        entityData.set(ELEINE_EFFECT, false);
        configureFlight(owner, target, SpiritConfig.RAVEN_DAMAGE);
        ravenBell = bell;
        setPos(origin);
        setDeltaMovement(target.getEyePosition().subtract(origin).normalize().scale(SpiritConfig.RAVEN_SPEED));
    }

    public EleineMagicOrbEntity(EntityType<? extends EleineMagicOrbEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(ELEINE_EFFECT, false);
    }

    public boolean usesEleineEffect() {
        return entityData.get(ELEINE_EFFECT);
    }

    public void configure(Player owner, LivingEntity target, float damage) {
        entityData.set(ELEINE_EFFECT, true);
        ravenBell = ItemStack.EMPTY;
        configureFlight(owner, target, damage);
    }

    private void configureFlight(Player owner, LivingEntity target, float damage) {
        setOwner(owner);
        targetId = target.getUUID();
        this.damage = damage;
        Vec3 start = owner.getEyePosition().add(owner.getLookAngle().scale(0.45D));
        setPos(start.x, start.y - 0.15D, start.z);
        Vec3 direction = target.getEyePosition().subtract(position()).normalize();
        setDeltaMovement(direction.scale(SPEED));
        xPower = 0.0D;
        yPower = 0.0D;
        zPower = 0.0D;
    }

    @Override
    public void tick() {
        Vec3 start = null;
        if (level().isClientSide()) {
            boolean eleine = usesEleineEffect();
            if (eleine) start = position();
            if (!eleine || (visualEnd != null && visualEnd.distanceToSqr(position()) > 1.5 * 1.5)) {
                if (visualEnd != null) trail.clear();
                visualEnd = null;
            }
            trail.add(0, visualEnd == null ? position() : visualEnd);
            if (trail.size() > 10) trail.remove(trail.size() - 1);
            if (!eleine) {
                level().addParticle(EMBER, getX(), getY(), getZ(), 0, 0, 0);
            }
        }
        if (!level().isClientSide()) {
            if (tickCount >= LIFE_TICKS) {
                discard();
                return;
            }
            if (targetId != null
                    && level() instanceof ServerLevel serverLevel
                    && serverLevel.getEntity(targetId) instanceof LivingEntity target
                    && target.isAlive()) {
                Vec3 desired = target.getEyePosition().subtract(position());
                Vec3 current = getDeltaMovement();
                if (desired.lengthSqr() > 1.0E-6D && current.lengthSqr() > 1.0E-6D) {
                    Vec3 steered = current.normalize().lerp(desired.normalize(), TURN_STRENGTH);
                    if (steered.lengthSqr() > 1.0E-6D) {
                        setDeltaMovement(steered.normalize().scale(ravenBell.isEmpty() ? SPEED : SpiritConfig.RAVEN_SPEED));
                    }
                }
            }
        }
        super.tick();
        if (start != null) {
            // Keep the actual flight step. Spread only a tracking correction across frames,
            // with at most half a tick of visual separation. Never change hit detection.
            double error = visualEnd == null ? 0 : visualEnd.distanceToSqr(start);
            if (error < 1.0E-7) {
                visualEnd = position();
            } else {
                double keep = Math.min(.65, (SPEED * .5) / Math.sqrt(error));
                visualEnd = position().add((visualEnd.x - start.x) * keep,
                        (visualEnd.y - start.y) * keep, (visualEnd.z - start.z) * keep);
            }
        }
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        if (!ravenBell.isEmpty()) {
            return super.canHitEntity(entity) && getOwner() instanceof Player owner
                    && entity instanceof LivingEntity target && SpiritCombat.canHit(owner, target);
        }
        if (!super.canHitEntity(entity)
                || !(getOwner() instanceof Player owner)
                || !(entity instanceof LivingEntity target)
                || target == owner
                || !target.isAlive()
                || !target.isAttackable()
                || owner.isAlliedTo(target)) {
            return false;
        }
        if (target instanceof Player otherPlayer && !owner.canHarmPlayer(otherPlayer)) {
            return false;
        }
        return !(target instanceof OwnableEntity ownable
                && owner.getUUID().equals(ownable.getOwnerUUID()));
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        super.onHitEntity(hit);
        if (!level().isClientSide()
                && getOwner() instanceof Player owner
                && hit.getEntity() instanceof LivingEntity target
                && damage > 0.0F) {
            if (ravenBell.isEmpty()) {
                target.hurt(ModDamageTypes.eleineMagicOrb(level(), this, owner), damage);
            } else {
                SpiritCombat.bowHit(owner, this, target, ravenBell, damage);
            }
        }
        discard();
    }

    @Override
    protected void onHitBlock(BlockHitResult hit) {
        super.onHitBlock(hit);
        if (!level().isClientSide()) {
            discard();
        }
    }

    @Override
    protected boolean shouldBurn() {
        return false;
    }

    @Override
    protected ParticleOptions getTrailParticle() {
        return usesEleineEffect() ? WISP : SOOT;
    }

    @Override
    protected float getInertia() {
        return 1.0F;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (targetId != null) {
            tag.putUUID("target", targetId);
        }
        tag.putFloat("damage", damage);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        targetId = tag.hasUUID("target") ? tag.getUUID("target") : null;
        damage = Math.max(0.0F, tag.getFloat("damage"));
    }
}
