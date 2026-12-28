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

    // Keep autonomous targeting narrow. A projectile passing a bystander is a separate rule.
    public static boolean hostile(Player p, LivingEntity e) {
        return e instanceof Enemy && canHit(p, e);
    }

    enum Relation {
        FRIEND,
        OTHER,
        UNKNOWN
    }

    static Relation relation(Player p, LivingEntity e) {
        if (e == p) return Relation.FRIEND;
        try {
            if (p.isAlliedTo(e)
                    || e.isAlliedTo(p)
                    || (e instanceof OwnableEntity pet
                            && (p.getUUID().equals(pet.getOwnerUUID())
                                    || (pet.getOwner() instanceof Player other
                                            && p.isAlliedTo(other))))
                    || (p instanceof ServerPlayer sp
                            && UltimateContent.IRON
                            && IronUltimates.summonedBy(sp, e))) return Relation.FRIEND;
        } catch (RuntimeException | LinkageError failure) {
            dev.purifiedundead.util.FailureIsolation.report("Spirit target ownership", failure);
            return Relation.UNKNOWN;
        }
        return Relation.OTHER;
    }

    static boolean attackable(Player p, LivingEntity e) {
        return e.isAlive()
                && e.isAttackable()
                && !e.isSpectator()
                && (!(e instanceof Player other)
                        || (!other.isCreative() && p.canHarmPlayer(other)));
    }

    public static boolean canHit(Player p, LivingEntity e) {
        return attackable(p, e) && relation(p, e) == Relation.OTHER;
    }

    public static boolean bowHit(
            Player p, Entity direct, LivingEntity target, ItemStack focus, float damage) {
        Level level = p.level();
        int power = enchantment(focus, level, Enchantments.POWER_ARROWS);
        if (power > 0) damage += .5F * (power + 1);
        if (!hit(
                target,
                direct instanceof ArsenalCast
                        ? p.damageSources().thrown(direct, p)
                        : ModDamageTypes.eleineMagicOrb(level, direct, p),
                damage)) return false;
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
        float damage = flail.leader() ? ArsenalConfig.LEADER_DAMAGE : SpiritConfig.FLAIL_DAMAGE;
        damage += EnchantmentHelper.getDamageBonus(stack, v.getMobType());
        var mark = paired ? HoenirCombatEvents.currentMark(p, v) : null;
        if (paired) {
            if (MemoryEffects.active(p, "ferin"))
                damage *= 1 + SlateConfig.get(SlateConfig.ferinBonus);
            damage = HoenirModel.ferinDamage(damage, mark != null);
            damage = NocturneEffect.damage(p, damage) * critical;
            source = NocturneEffect.source(p, source);
        }
        if (meleeHit(v, source, damage)) {
            if (flail.leader())
                v.addEffect(
                        new net.minecraft.world.effect.MobEffectInstance(
                                dev.purifiedundead.content.ModEffects.BLEEDING.get(),
                                ArsenalConfig.BLEED_TICKS,
                                ArsenalConfig.BLEED_LEVEL - 1),
                        p);
            HoenirCombatEvents.consumeMark(p, v, mark);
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

    // Scope the opt-in to this exact server hit. In particular the paired flail can
    // share a damage type with Ferin's own slashes, which must not start a combo.
    private record Strike(LivingEntity victim, DamageSource source) {}

    private static final ThreadLocal<Strike> STRIKE = new ThreadLocal<>();

    public static boolean isWeaponStrike(LivingEntity victim, DamageSource source) {
        Strike current = STRIKE.get();
        return current != null && current.victim == victim && current.source == source;
    }

    static boolean meleeHit(LivingEntity victim, DamageSource source, float amount) {
        Strike previous = STRIKE.get();
        STRIKE.set(new Strike(victim, source));
        try {
            return hit(victim, source, amount);
        } finally {
            if (previous == null) STRIKE.remove();
            else STRIKE.set(previous);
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
