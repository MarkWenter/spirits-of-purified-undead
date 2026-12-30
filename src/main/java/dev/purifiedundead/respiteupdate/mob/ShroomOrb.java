package dev.purifiedundead.respiteupdate.mob;

import dev.purifiedundead.blightedrain.mob.BlightedMobRules;
import dev.purifiedundead.blightedrain.mob.BlightedVariant;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/** A short-lived, gently steering hostile spell. Vanilla owns swept collision and impact events. */
public final class ShroomOrb extends ThrowableProjectile {
    static final DustParticleOptions EMBER =
            new DustParticleOptions(new org.joml.Vector3f(.82F, .025F, .035F), .72F);
    private static final double SPEED = .38, TURN = .06;
    private static final int LIFE = 72;
    private final List<Vec3> trail = new ArrayList<>(11);
    private final List<Vec3> trailView = Collections.unmodifiableList(trail);
    private UUID targetId;
    private float damage;
    private int age;

    public ShroomOrb(EntityType<? extends ShroomOrb> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    @Override
    protected void defineSynchedData() {}

    public List<Vec3> trailPositions() {
        return trailView;
    }

    void launch(BlightedShroom caster, Player player, Vec3 start) {
        setOwner(caster);
        targetId = player.getUUID();
        damage = bounded((float) caster.getAttributeValue(Attributes.ATTACK_DAMAGE));
        setPos(start);
        setDeltaMovement(aim(player).normalize().scale(SPEED));
    }

    private Vec3 aim(Player player) {
        return player.getBoundingBox().getCenter().subtract(position());
    }

    private static float bounded(float amount) {
        return Float.isFinite(amount) ? Mth.clamp(amount, 0F, 2048F) : 0;
    }

    @Override
    public void tick() {
        if (level() instanceof ServerLevel server) {
            if (++age > LIFE || !server.hasChunkAt(blockPosition())) {
                discard();
                return;
            }
            Vec3 direction = getDeltaMovement().normalize();
            if (targetId != null
                    && server.getEntity(targetId) instanceof Player player
                    && canHitEntity(player)) {
                Vec3 desired = aim(player);
                // Once dodged, do not turn back into the player's back.
                if (direction.dot(desired) > 0)
                    direction = direction.lerp(desired.normalize(), TURN).normalize();
                else targetId = null;
            }
            setDeltaMovement(direction.scale(SPEED));
        } else {
            trail.add(0, position());
            if (trail.size() > 10) trail.remove(10);
            level().addParticle(EMBER, getX(), getY(), getZ(), 0, 0, 0);
        }
        super.tick();
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        if (!(entity instanceof LivingEntity victim)
                || !super.canHitEntity(victim)
                || victim instanceof BlightedVariant
                || victim.getType().is(BlightedMobRules.BLIGHTED)
                || !victim.isAlive()
                || !victim.isAttackable()
                || victim.isSpectator()
                || victim instanceof Player player && player.isCreative()) return false;
        var owner = getOwner();
        return owner != victim && (owner == null || !owner.isAlliedTo(victim));
    }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (!(level() instanceof ServerLevel server) || isRemoved()) return;
        if (hit instanceof EntityHitResult entity
                && damage > 0
                && canHitEntity(entity.getEntity())) {
            entity.getEntity().hurt(damageSources().indirectMagic(this, getOwner()), damage);
        }
        var at = hit.getLocation();
        server.sendParticles(EMBER, at.x, at.y, at.z, 10, .12, .12, .12, .02);
        discard();
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("ShroomAge", age);
        tag.putFloat("ShroomDamage", damage);
        if (targetId != null) tag.putUUID("ShroomTarget", targetId);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        age = Mth.clamp(tag.getInt("ShroomAge"), 0, LIFE);
        damage = bounded(tag.getFloat("ShroomDamage"));
        targetId = tag.hasUUID("ShroomTarget") ? tag.getUUID("ShroomTarget") : null;
    }

    @Override
    public net.minecraft.network.protocol.Packet<
                    net.minecraft.network.protocol.game.ClientGamePacketListener>
            getAddEntityPacket() {
        return net.minecraftforge.network.NetworkHooks.getEntitySpawningPacket(this);
    }
}
