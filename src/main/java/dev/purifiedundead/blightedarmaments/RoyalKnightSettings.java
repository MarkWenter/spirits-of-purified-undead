package dev.purifiedundead.blightedarmaments;

/** Startup settings shared by entity attributes and the server-side combat timeline. */
public final class RoyalKnightSettings {
    private static final ArmamentProperties CONFIG = new ArmamentProperties("purified_undead-royal-knight.properties");
    public static final float HEALTH = CONFIG.decimal("maxHealth", 200, 1, 1024);
    public static final float DAMAGE = CONFIG.decimal("baseAttackDamage", 10, 0, 512);
    public static final int REST = CONFIG.integer("recoveryTicks", 36, 1, 1200);
    public static final float SWEEP = CONFIG.decimal("sweepMultiplier", 1, 0, 16);
    public static final float THRUST = CONFIG.decimal("thrustMultiplier", .85F, 0, 16);
    public static final float CLEAVE = CONFIG.decimal("cleaveMultiplier", 1.45F, 0, 16);
    public static final float WEAR = CONFIG.decimal("shieldWearMultiplier", 1, .1F, 16);
    public static final float ENCHANT_CHANCE = CONFIG.decimal("armorEnchantChance", .25F, 0, 1);
    public static final int MIN_ARMOR = CONFIG.integer("minArmorPieces", 2, 2, 4);

    private RoyalKnightSettings() {}
}
