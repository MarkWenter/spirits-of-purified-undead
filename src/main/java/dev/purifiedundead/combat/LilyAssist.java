package dev.purifiedundead.combat;

import dev.purifiedundead.content.ModEffects;
import dev.purifiedundead.keepsake.KeepsakeConfig;
import dev.purifiedundead.slate.MemoryEffects;
import dev.purifiedundead.slate.SlateConfig;
import dev.purifiedundead.util.FailureIsolation;
import java.util.List;
import java.util.UUID;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraftforge.registries.ForgeRegistries;

/** One immutable offensive snapshot per Lily release. No references to the companion or its rig. */
record LilyAssist(int mask, float power, double healthFraction, float multiplier, ItemStack weapon,
                  UUID markedTarget) {
    private static final int GRAVEDIGGER = 1 << 5;
    private static final int GUARD = 1 << 7;
    private static final int CONVICT = 1 << 10;
    private static final int LEADER = 1 << 13;

    // Registered attributes are sampled only on release. No optional mod class references or
    // per-tick registry scans. Unrelated defense and crit attributes are deliberately excluded.
    private static final List<ResourceLocation> OFFENSE = ForgeRegistries.ATTRIBUTES.getKeys()
            .stream().filter(id -> LilyDamage.offensive(id.getPath())).toList();

    static LilyAssist capture(ServerPlayer p, int mask, LivingEntity victim) {
        double base = KeepsakeConfig.assistDamage()
                + ((mask & GUARD) == 0 ? 0 : KeepsakeConfig.guardBonus());
        double flat = 0, scale = 0, total = 1, fraction = 0;
        var attack = p.getAttribute(Attributes.ATTACK_DAMAGE);
        if (attack != null) {
            // Replace the weapon's own base, but retain Strength, equipment bonuses, etc.
            flat += LilyDamage.positive(attack.getBaseValue() - 1);
            for (var mod : attack.getModifiers()) {
                double value = LilyDamage.positive(mod.getAmount());
                switch (mod.getOperation()) {
                    case ADDITION -> {
                        if (!mod.getId().equals(WEAPON_DAMAGE)) flat += value;
                    }
                    case MULTIPLY_BASE -> scale += value;
                    case MULTIPLY_TOTAL -> total *= 1 + value;
                }
            }
        }
        for (var id : OFFENSE) {
            try {
                var attribute = ForgeRegistries.ATTRIBUTES.getValue(id);
                if (attribute == null || p.getAttribute(attribute) == null) continue;
                double neutral = attribute.getDefaultValue();
                double extra = LilyDamage.positive(p.getAttributeValue(attribute) - neutral);
                if (extra == 0) continue;
                if (id.getPath().equals("current_hp_damage")) fraction += extra;
                else if (neutral > 0) total *= 1 + extra / neutral;
                else if (id.getPath().endsWith("_multiplier")) total *= 1 + extra;
                else flat += extra;
            } catch (RuntimeException | LinkageError ex) {
                FailureIsolation.report("Lily attack attribute " + id, ex);
            }
        }
        double mult = 1;
        if (MemoryEffects.active(p, "ferin")) mult *= 1 + SlateConfig.get(SlateConfig.ferinBonus);
        if (MemoryEffects.active(p, "julius") && GuardianWaveCombat.sprinting(p))
            mult *= MemoryEffects.sprintMultiplier(p);
        boolean reversed = FerinEquipment.read(p).reversed();
        double wolf = victim == null ? 0 : UlvCombatEvents.meleeDamageBonus(p, victim);
        mult *= Math.max(1, FerinBlightModel.meleeDamage(1, reversed, reversed, wolf));
        // The player's own cut may consume the mark before the second blade reaches it.
        UUID marked = victim != null && HoenirCombatEvents.hasMark(p, victim) ? victim.getUUID() : null;
        return new LilyAssist(mask, LilyDamage.combine(base, flat, scale, total),
                fraction, (float) mult, p.getMainHandItem().copy(), marked);
    }

    private static final UUID WEAPON_DAMAGE = UUID.fromString("cb3f55d3-645c-4f38-a497-9c13a33db5cf");

    boolean riptide() { return (mask & CONVICT) != 0; }

    void hit(ServerPlayer owner, LivingEntity target, float critical) {
        var source = new LilyAssistSource(owner, riptide() ? KeepsakeConfig.armorPierce() : 0);
        float amount = LilyDamage.combine(power, target.getHealth() * healthFraction, 0, 1);
        if (!weapon.isEmpty()) {
            try {
                float enchanted = amount + EnchantmentHelper.getDamageBonus(weapon, target.getMobType());
                if (Float.isFinite(enchanted) && enchanted > amount) amount = enchanted;
            } catch (RuntimeException | LinkageError ex) {
                FailureIsolation.report("Lily enchantment bonus", ex);
            }
        }
        if (!Float.isFinite(amount * multiplier) || amount <= 0 || !(multiplier > 0)) return;
        amount = HoenirModel.ferinDamage(amount * multiplier,
                target.getUUID().equals(markedTarget) || HoenirCombatEvents.hasMark(owner, target));
        amount *= critical;
        if (!Float.isFinite(amount) || amount <= 0 || !target.isAlive()) return;
        float life = target.getHealth(), shield = target.getAbsorptionAmount();
        int immunity = target.invulnerableTime;
        try {
            target.invulnerableTime = 0;
            if (!target.hurt(source, amount)) return;
        } finally {
            target.invulnerableTime = Math.max(immunity, target.invulnerableTime);
        }
        if (!target.isAlive() || (target.getHealth() >= life && target.getAbsorptionAmount() >= shield))
            return;
        if ((mask & GRAVEDIGGER) != 0 && KeepsakeConfig.stunTicks() > 0)
            target.addEffect(new MobEffectInstance(ModEffects.STUNNED.get(),
                    KeepsakeConfig.stunTicks(), 0), owner);
        if ((mask & LEADER) != 0 && KeepsakeConfig.bleedTicks() > 0)
            target.addEffect(new MobEffectInstance(ModEffects.BLEEDING.get(),
                    KeepsakeConfig.bleedTicks(), KeepsakeConfig.bleedLevel() - 1), owner);
    }
}
