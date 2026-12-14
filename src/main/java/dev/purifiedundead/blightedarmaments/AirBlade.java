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

final class AirBlade extends SwordItem {
    enum Style {
        FIN(Tiers.IRON, FIN_DAMAGE, FIN_SPEED, FIN_DURABILITY),
        CLAW(Tiers.IRON, CLAW_DAMAGE, CLAW_SPEED, CLAW_DURABILITY),
        KING(Tiers.NETHERITE, KING_DAMAGE, KING_SPEED, KING_DURABILITY);
        final Tier material;
        final int damage, durability;
        final float speed;

        Style(Tier tier, int damage, float speed, int durability) {
            this.material = tier;
            this.damage = damage;
            this.speed = speed;
            this.durability = durability;
        }
    }

    AirBlade(Style s) {
        super(
                s.material,
                s.damage - 1 - (int) s.material.getAttackDamageBonus(),
                s.speed - 4,
                new Properties().durability(s.durability));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
        var stack = p.getItemInHand(hand);
        if (hand != InteractionHand.MAIN_HAND
                || !stack.is(SpiritWeapons.KING.get())
                || !KingDive.eligible(p)
                || p.onGround()) return InteractionResultHolder.pass(stack);
        if (p instanceof ServerPlayer sp && !SpiritSummons.dive(sp))
            return InteractionResultHolder.fail(stack);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }
}
