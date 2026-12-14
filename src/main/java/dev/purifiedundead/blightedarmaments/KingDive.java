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

final class KingDive {
    private final Level level;
    private final ItemStack blade;
    private final double start;
    private double previous, velocity;
    private final int deadline;
    private boolean finished;

    KingDive(ServerPlayer p) {
        level = p.level();
        blade = p.getMainHandItem();
        previous = start = p.getY();
        deadline = p.tickCount + 200;
        velocity = Math.min(3.85, Math.max(KING_DESCENT, -p.getDeltaMovement().y));
        var v = p.getDeltaMovement();
        p.setDeltaMovement(v.x, -velocity, v.z);
        p.hurtMarked = true;
        SpiritSounds.play(p, SoundEvents.PHANTOM_FLAP, .85F, .6F);
    }

    static boolean eligible(Player p) {
        return p.isAlive()
                && !p.isRemoved()
                && !p.isSpectator()
                && !p.isPassenger()
                && !p.isInWater()
                && !p.isInLava()
                && !p.isFallFlying()
                && !p.getAbilities().flying
                && !p.onClimbable();
    }

    private boolean valid(ServerPlayer p) {
        return !finished
                && eligible(p)
                && p.level() == level
                && p.tickCount <= deadline
                && p.getMainHandItem() == blade
                && !blade.isEmpty()
                && Math.abs(previous - p.getY()) <= 8;
    }

    boolean update(ServerPlayer p) {
        if (!valid(p)) return false;
        // The landing flag may reach the server before the last position packet.
        if (p.onGround() && !level.noCollision(p, p.getBoundingBox().move(0, -.08, 0))) {
            SpiritSummons.land(p);
            return false;
        }
        velocity = Math.max(velocity, Math.min(3.9, previous - p.getY()));
        previous = p.getY();
        return true;
    }

    boolean land(ServerPlayer p) {
        if (!valid(p)) return false;
        finished = true;
        float height = (float) Math.min(128, Math.max(0, start - p.getY()));
        velocity = Math.max(velocity, Math.min(3.9, previous - p.getY()));
        float radius = ArsenalMath.radius(KING_RADIUS, KING_MAX_RADIUS, height);
        float damage = ArsenalMath.impact(KING_DAMAGE, KING_FALL_BONUS, height, (float) velocity);
        p.fallDistance = 0;
        var wave = ArsenalCast.impact(p, radius);
        var source =
                new DamageSource(
                        p.damageSources().playerAttack(p).typeHolder(), wave == null ? p : wave, p);
        boolean first = true;
        for (var v :
                level.getEntitiesOfClass(
                        LivingEntity.class,
                        p.getBoundingBox().inflate(radius),
                        e -> e.distanceToSqr(p) <= radius * radius && SpiritCombat.canHit(p, e))) {
            if (!p.isAlive() || p.level() != level) break;
            if (ArsenalCast.strike(p, v, blade, damage, height, first, source)) first = false;
        }
        SpiritSounds.play(p, SoundEvents.ANVIL_LAND, .56F, .58F);
        SpiritSounds.play(p, SoundEvents.GENERIC_EXPLODE, .82F, .72F);
        p.awardStat(Stats.ITEM_USED.get(SpiritWeapons.KING.get()));
        blade.hurtAndBreak(1, p, sp -> sp.broadcastBreakEvent(InteractionHand.MAIN_HAND));
        return true;
    }
}
