package dev.purifiedundead.blightedarmaments;

import static dev.purifiedundead.blightedrain.content.CliffYouthItem.enchantment;

import dev.purifiedundead.combat.HoenirCombatEvents;
import dev.purifiedundead.combat.HoenirModel;
import dev.purifiedundead.combat.ModDamageTypes;
import dev.purifiedundead.content.ModItems;
import dev.purifiedundead.nocturne.NocturneEffect;
import dev.purifiedundead.slate.MemoryEffects;
import dev.purifiedundead.slate.SlateConfig;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;

import top.theillusivec4.curios.api.CuriosApi;

public final class SpiritCombat {
    private SpiritCombat() {}

    public static boolean hostile(Player p, LivingEntity e) {
        return e instanceof Enemy
                && e.isAlive()
                && e.isAttackable()
                && !e.isSpectator()
                && !p.isAlliedTo(e)
                && !(e instanceof OwnableEntity owned && p.getUUID().equals(owned.getOwnerUUID()));
    }

    public static boolean bowHit(
            Player p, Entity direct, LivingEntity target, ItemStack focus, float damage) {
        Level level = p.level();
        int power = enchantment(focus, level, Enchantments.POWER_ARROWS);
        if (power > 0) damage += .5F * (power + 1);
        if (!hit(target, ModDamageTypes.eleineMagicOrb(level, direct, p), damage)) return false;
        if (enchantment(focus, level, Enchantments.FLAMING_ARROWS) > 0) target.setSecondsOnFire(5);
        knock(target, p, enchantment(focus, level, Enchantments.PUNCH_ARROWS));
        return true;
    }

    private static void knock(LivingEntity target, Player p, int amount) {
        if (amount > 0)
            target.knockback(.5 * amount, p.getX() - target.getX(), p.getZ() - target.getZ());
    }

    static boolean paired(Player p) {
        return CuriosApi.getCuriosInventory(p)
                .map(h -> h.isEquipped(ModItems.GUARDIAN_WARRIORS.get()))
                .orElse(false);
    }

    static void flail(
            ServerPlayer p,
            SiegridFlail flail,
            LivingEntity v,
            ItemStack stack,
            boolean paired,
            float critical) {
        DamageSource source =
                paired
                        ? ModDamageTypes.ferinAssist(p.level(), p)
                        : new DamageSource(
                                p.damageSources().playerAttack(p).typeHolder(), flail, p);
        float damage = SpiritConfig.FLAIL_DAMAGE;
        damage += EnchantmentHelper.getDamageBonus(stack, v.getMobType());
        if (paired) {
            if (MemoryEffects.active(p, "ferin"))
                damage *= 1 + SlateConfig.get(SlateConfig.ferinBonus);
            damage = HoenirModel.ferinDamage(damage, HoenirCombatEvents.hasMark(p, v));
            damage = NocturneEffect.damage(p, damage) * critical;
            source = NocturneEffect.source(p, source);
        }
        if (hit(v, source, damage)) {
            if (paired && HoenirCombatEvents.hasMark(p, v)) HoenirCombatEvents.consumeMark(p, v);
            knock(v, p, enchantment(stack, p.level(), Enchantments.KNOCKBACK));
            int fire = enchantment(stack, p.level(), Enchantments.FIRE_ASPECT);
            if (fire > 0) v.setSecondsOnFire(fire * 4);
            if (enchantment(stack, p.level(), Enchantments.BANE_OF_ARTHROPODS) > 0
                    && v.getMobType() == MobType.ARTHROPOD)
                v.addEffect(
                        new net.minecraft.world.effect.MobEffectInstance(
                                net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, 25, 3));
        }
    }

    // The shell volley, paired orbs and swept head own their hit cadence.
    // Restore any longer hurt immunity from unrelated combat, even on a cancelled hit.

    static boolean hit(LivingEntity victim, DamageSource source, float damage) {
        if (!Float.isFinite(damage) || damage <= 0 || !victim.isAlive()) return false;
        int before = victim.invulnerableTime;
        try {
            victim.invulnerableTime = 0;
            return victim.hurt(source, damage);
        } finally {
            victim.invulnerableTime = Math.max(before, victim.invulnerableTime);
        }
    }
}
