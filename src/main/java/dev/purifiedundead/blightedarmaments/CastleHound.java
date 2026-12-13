package dev.purifiedundead.blightedarmaments;

import static dev.purifiedundead.blightedarmaments.SpiritConfig.*;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.player.Player;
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

/**
 * Retains the tamed wolf's navigation and owner defence. Only the summoned animal holds a ticket.
 */
public final class CastleHound extends Wolf implements GeoEntity {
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
        setInvulnerable(true);
    }

    void bind(ServerPlayer p) {
        setOwnerUUID(p.getUUID());
        setTame(true);
        var attack = getAttribute(Attributes.ATTACK_DAMAGE);
        attack.setBaseValue(attack.getBaseValue() + HOUND_BONUS);
        setHealth(getMaxHealth());
        setOrderedToSit(false);
        recall(p);
    }

    void recall(ServerPlayer p) {
        getNavigation().stop();
        setTarget(null);
        setOrderedToSit(false);
        Vec3 v = Vec3.directionFromRotation(0, p.getYRot() + 90);
        for (int sign : new int[] {1, -1, 0}) {
            Vec3 pos = p.position().add(v.scale(1.25 * sign));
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
        if (HOUND_TICKET == 0 || !(level() instanceof ServerLevel l) || isRemoved()) return;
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

    @Override
    public void tick() {
        super.tick();
        if (HOUND_TICKET != 0
                && !level().isClientSide()
                && (!chunkPosition().equals(ticket) || tickCount % 20 == 0)) maintainTicket();
    }

    @Override
    public boolean canBeSeenAsEnemy() {
        return false;
    }

    @Override
    public boolean isAttackable() {
        return false;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    protected void pushEntities() {}

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean canBeLeashed(Player p) {
        return false;
    }

    @Override
    public boolean canChangeDimensions() {
        return false;
    }

    @Override
    public boolean canCollideWith(Entity other) {
        return false;
    }

    @Override
    public boolean shouldShowName() {
        return false;
    }

    @Override
    public InteractionResult mobInteract(Player p, InteractionHand hand) {
        return InteractionResult.PASS;
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        if (!(getOwner() instanceof net.minecraft.world.entity.player.Player owner)
                || !(target instanceof net.minecraft.world.entity.LivingEntity living)
                || !SpiritCombat.canHit(owner, living)) return false;
        triggerAnim("hound", "bite");
        return super.doHurtTarget(target);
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
