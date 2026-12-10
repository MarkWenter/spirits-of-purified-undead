package dev.purifiedundead.blightedrain;

import dev.purifiedundead.api.PurifiedUndeadScripts;
import dev.purifiedundead.blightedarmaments.BreathgoldContent;
import dev.purifiedundead.blightedarmaments.RoyalKnightSettings;
import dev.purifiedundead.blightedrain.mob.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Items;

public final class RoyalKnightSmoke {
    private static void check(boolean ok, String detail) {
        if (!ok) throw new IllegalStateException("ROYAL_KNIGHT_FAILED " + detail);
    }

    public static void run(ServerLevel level) {
        var type = BlightedMobContent.ROYAL_KNIGHT.get();
        var attacker = EntityType.HUSK.create(level);
        var knight = type.create(level);
        var pos = level.getSharedSpawnPos().above(12);
        knight.moveTo(pos.getX(), pos.getY(), pos.getZ(), 0, 0);
        knight.setYBodyRot(0);
        knight.setItemSlot(EquipmentSlot.OFFHAND, Items.SHIELD.getDefaultInstance());
        attacker.setPos(knight.getX(), knight.getY(), knight.getZ() + 2);
        var hit = level.damageSources().mobAttack(attacker);
        var arrow = EntityType.ARROW.create(level);
        arrow.setPos(attacker.position());
        var projectile = level.damageSources().arrow(arrow, attacker);
        check(knight.isDamageSourceBlocked(projectile), "ordinary frontal arrow");
        arrow.setPierceLevel((byte)1);
        check(!knight.isDamageSourceBlocked(projectile) && !knight.isDamageSourceBlocked(level.damageSources().fellOutOfWorld()),
                "piercing and bypass damage");
        float hp = knight.getHealth();
        knight.hurt(hit, 6);
        check(knight.getHealth() == hp && knight.action() == KnightAction.GUARD
                && knight.getOffhandItem().getDamageValue() > 0, "front guard and wear");
        attacker.setPos(knight.getX(), knight.getY(), knight.getZ() - 2);
        knight.invulnerableTime = 0;
        knight.hurt(hit, 6);
        check(knight.getHealth() < hp, "rear hit");
        attacker.setPos(knight.getX(), knight.getY(), knight.getZ() + 2);
        knight.setYBodyRot(0);
        hp = knight.getHealth();
        knight.invulnerableTime = 0;
        knight.getOffhandItem().setDamageValue(knight.getOffhandItem().getMaxDamage() - 1);
        knight.hurt(hit, 6);
        check(knight.getOffhandItem().isEmpty() && knight.getHealth() == hp
                && knight.action() == KnightAction.SHIELD_BREAK, "last block breaks shield");
        knight.invulnerableTime = 0;
        knight.hurt(hit, 6);
        check(knight.getHealth() < hp, "broken shield cannot block");
        check(PurifiedUndeadScripts.setRoyalKnightAttackMultiplier(knight, "thrust", 2.75)
                && !PurifiedUndeadScripts.setRoyalKnightAttackMultiplier(knight, "thrust", Double.NaN)
                && !PurifiedUndeadScripts.setRoyalKnightAttackMultiplier(knight, "unexpected", 3), "script overrides");
        var saved = new CompoundTag();
        knight.saveWithoutId(saved);
        var restored = type.create(level);
        restored.load(saved);
        check(restored.getOffhandItem().isEmpty() && restored.damageMultiplier(KnightAction.THRUST) == 2.75
                && restored.damageMultiplier(KnightAction.CLEAVE) == RoyalKnightSettings.CLEAVE, "reload");
        var ordinary = BlightedMobContent.ZOMBIE.get().create(level);
        check(BlightedMobConversions.convert(ordinary, level, false) == null
                && BlightedMobConversions.upgradeKnight(attacker, level) == null, "only exact second conversion");
        boolean enchanted = false;
        for (int i = 0; i < 64; i++) {
            var mob = type.create(level);
            mob.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.COMMAND, null, null);
            int pieces = 0;
            for (var armor : mob.getArmorSlots()) {
                if (!armor.isEmpty()) {
                    check(armor.getItem() instanceof dev.purifiedundead.blightedarmaments.BreathgoldArmor, "wrong armor");
                    pieces++;
                    enchanted |= armor.isEnchanted();
                }
            }
            check(pieces >= RoyalKnightSettings.MIN_ARMOR && pieces <= 4
                    && mob.getMainHandItem().is(BreathgoldContent.SWORD.get()) && mob.getOffhandItem().is(Items.SHIELD)
                    && mob.getAttribute(Attributes.ATTACK_DAMAGE).getBaseValue() == RoyalKnightSettings.DAMAGE
                    && mob.getAttribute(Attributes.MAX_HEALTH).getBaseValue() == RoyalKnightSettings.HEALTH, "kit and attributes");
        }
        if (RoyalKnightSettings.ENCHANT_CHANCE >= .20) check(enchanted, "no enchantments in 64 kits");
        System.out.printf(java.util.Locale.ROOT, "ROYAL_KNIGHT_SETTINGS_OK health=%.0f base=%.0f armorMin=%d enchant=%.2f sweep=%.2f thrust=%.2f cleave=%.2f recovery=%d wear=%.2f%n",
                RoyalKnightSettings.HEALTH, RoyalKnightSettings.DAMAGE, RoyalKnightSettings.MIN_ARMOR, RoyalKnightSettings.ENCHANT_CHANCE,
                RoyalKnightSettings.SWEEP, RoyalKnightSettings.THRUST, RoyalKnightSettings.CLEAVE, RoyalKnightSettings.REST, RoyalKnightSettings.WEAR);
        System.out.println("ROYAL_KNIGHT_SERVER_OK front rear piercing bypass wear break reload 64 kits and scripting");
    }

    private RoyalKnightSmoke() {}
}
