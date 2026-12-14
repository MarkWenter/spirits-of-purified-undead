package dev.purifiedundead.blightedarmaments;

import dev.purifiedundead.content.ModEffects;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.ShieldBlockEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;

public final class SpiritEvents {
    private SpiritEvents() {}

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void landing(net.minecraftforge.event.entity.living.LivingFallEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && SpiritSummons.land(p)) {
            event.setDistance(0);
            event.setCanceled(true);
        }
    }

    public static boolean spendWard(LivingEntity entity) {
        return !entity.level().isClientSide()
                && entity.hasEffect(ModEffects.DISTANT_LONGING.get())
                && entity.removeEffect(ModEffects.DISTANT_LONGING.get());
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void melee(AttackEntityEvent event) {
        var p = event.getEntity();
        if (event.getTarget() instanceof LivingEntity victim
                && SpectralTools.weapon(p.getMainHandItem())
                && !SpiritCombat.canHit(p, victim)) event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void attack(LivingAttackEvent event) {
        var v = event.getEntity();
        if (v.level().isClientSide()) return;
        var src = event.getSource();
        if (src.getDirectEntity() instanceof ServerPlayer p
                && src.is(net.minecraft.world.damagesource.DamageTypes.PLAYER_ATTACK)
                && SpectralTools.weapon(p.getMainHandItem())
                && !SpiritCombat.canHit(p, v)) {
            event.setCanceled(true);
            return;
        }
        if (event.getAmount() > 0
                && !src.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                && v.hasEffect(ModEffects.DISTANT_LONGING.get())
                && !v.isInvulnerableTo(src)
                && spendWard(v)) event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void block(ShieldBlockEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p)
                || !(event.getBlockedDamage() > 0)
                || !p.isBlocking()
                || !p.getUseItem().is(SpiritWeapons.SUBJECT.get())) return;
        if (event.getDamageSource().getDirectEntity() instanceof PhantomStrike strike
                && strike.form() == PhantomStrike.WAVE) return;
        PhantomStrike.release(p, p.getUseItem(), PhantomStrike.WAVE);
    }
}
