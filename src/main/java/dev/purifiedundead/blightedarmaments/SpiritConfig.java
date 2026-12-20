package dev.purifiedundead.blightedarmaments;

/** Validated once, outside the per-tick combat path. */
public final class SpiritConfig {
    private SpiritConfig() {}

    private static final ArmamentProperties VALUES =
            new ArmamentProperties("purified_undead-spirit-weapons.properties");
    public static final int REPAIR_TICKS = VALUES.integer("repairTicks", 600, 1, 72000);

    public static final int FLAIL_CHARGES = VALUES.integer("flailCharges", 9, 1, 4096);
    public static final float FLAIL_DAMAGE = VALUES.decimal("flailDamage", 5.0F, 0F, 1024F);
    public static final int FLAIL_DURATION = VALUES.integer("flailDuration", 60, 1, 1200);
    public static final float FLAIL_REACH = VALUES.decimal("flailReach", 2.1F, 0.5F, 6F);
    public static final float FLAIL_TRAVEL = VALUES.decimal("flailTravel", 3.0F, 0F, 16F);
    public static final int FLAIL_PERIOD = VALUES.integer("flailPeriod", 12, 6, 60);
    public static final int FLAIL_HIT_INTERVAL = VALUES.integer("flailHitInterval", 10, 1, 200);

    public static final float RAVEN_DAMAGE = VALUES.decimal("ravenDamage", 4.0F, 0F, 1024F);
    public static final int RAVEN_RANGE = VALUES.integer("ravenRange", 12, 1, 32);
    public static final int RAVEN_INTERVAL = VALUES.integer("ravenInterval", 30, 5, 1200);
    public static final float RAVEN_SPEED = VALUES.decimal("ravenSpeed", 0.72F, 0.1F, 2F);

    public static final float HOUND_BONUS = VALUES.decimal("houndBonus", 3.0F, 0F, 1024F);
    public static final int HOUND_TICKET = VALUES.integer("houndTicket", 1, 0, 1);

    public static final int CLOUD_CHARGES = VALUES.integer("cloudCharges", 9, 1, 4096);
    public static final int CLOUD_SIDE = VALUES.integer("cloudSide", 6, 1, 20);
    public static final int CLOUD_DURATION = VALUES.integer("cloudDuration", 400, 1, 7200);
    public static final int CLOUD_INTERVAL = VALUES.integer("cloudInterval", 25, 1, 600);
    public static final float CLOUD_DAMAGE = VALUES.decimal("cloudDamage", 6.0F, 0F, 1024F);
    public static final int SLOW_TICKS = VALUES.integer("slowTicks", 80, 1, 7200);
    public static final int SLOW_LEVEL = VALUES.integer("slowLevel", 3, 1, 10);

    public static final int SHELL_CHARGES = VALUES.integer("shellCharges", 9, 1, 4096);
    public static final int SHELL_COUNT = VALUES.integer("shellCount", 8, 1, 24);
    public static final int VOLLEY_TICKS = VALUES.integer("volleyTicks", 10, 1, 40);
    public static final float SHELL_DAMAGE = VALUES.decimal("shellDamage", 6.0F, 0F, 1024F);
    public static final float SHELL_RADIUS = VALUES.decimal("shellRadius", 2.0F, 0.25F, 8F);
    public static final int WEAK_TICKS = VALUES.integer("weakTicks", 1200, 1, 7200);
    public static final int WEAK_LEVEL = VALUES.integer("weakLevel", 1, 1, 10);

    public static final int BOW_CHARGES = VALUES.integer("bowCharges", 180, 1, 4096);
    public static final int BOW_ARROWS = VALUES.integer("bowArrows", 7, 1, 16);
    public static final float BOW_SPREAD = VALUES.decimal("bowSpread", 18.0F, 0F, 90F);

    // Separate defaults also reach users who already have the first six weapons configured.
    private static final ArmamentProperties ARMORY =
            new ArmamentProperties("purified_undead-spirit-armory.properties");
    public static final int FLOWER_CHARGES = ARMORY.integer("flowerCharges", 9, 1, 4096);
    public static final int FLOWER_SIDE = ARMORY.integer("flowerSide", 6, 1, 20);
    public static final int FLOWER_TICKS = ARMORY.integer("flowerTicks", 100, 1, 7200);
    public static final float FLOWER_WITHER = ARMORY.decimal("flowerWither", 6.0F, 0F, 1024F);
    public static final int FUSION_SIDE = ARMORY.integer("fusionSide", 6, 1, 20);
    public static final int FUSION_TICKS = ARMORY.integer("fusionTicks", 400, 1, 7200);
    public static final float FUSION_POISON = ARMORY.decimal("fusionPoison", 12.0F, 0F, 1024F);
    public static final float FUSION_WITHER = ARMORY.decimal("fusionWither", 12.0F, 0F, 1024F);
    public static final int GARDEN_CHARGES = ARMORY.integer("gardenCharges", 9, 1, 4096);
    public static final int GARDEN_SIDE = ARMORY.integer("gardenSide", 9, 1, 20);
    public static final int GARDEN_TICKS = ARMORY.integer("gardenTicks", 600, 1, 7200);
    public static final float GARDEN_POISON = ARMORY.decimal("gardenPoison", 20.0F, 0F, 1024F);
    public static final float GARDEN_WITHER = ARMORY.decimal("gardenWither", 20.0F, 0F, 1024F);
    public static final float GARDEN_DRAIN = ARMORY.decimal("gardenDrain", 0.5F, 0F, 1F);
    public static final int LONGING_TICKS = ARMORY.integer("longingTicks", 100, 1, 7200);
    public static final int PETAL_INTERVAL = ARMORY.integer("petalInterval", 20, 1, 600);
    public static final int SENTINEL_DURABILITY =
            ARMORY.integer("sentinelDurability", 250, 1, 1000000);
    public static final int SENTINEL_CHARGE = readyTicks("sentinelCharge");
    public static final float SENTINEL_RANGE = ARMORY.decimal("sentinelRange", 10.0F, 1F, 48F);
    public static final float SENTINEL_DAMAGE = ARMORY.decimal("sentinelDamage", 6.0F, 0F, 1024F);
    public static final int SUBJECT_DURABILITY =
            ARMORY.integer("subjectDurability", 336, 1, 1000000);
    public static final float SUBJECT_RADIUS = ARMORY.decimal("subjectRadius", 5.0F, 0.5F, 16F);
    public static final float SUBJECT_DAMAGE = ARMORY.decimal("subjectDamage", 5.0F, 0F, 1024F);
    public static final int EXECUTIONER_DURABILITY =
            ARMORY.integer("executionerDurability", 250, 1, 1000000);
    public static final int EXECUTIONER_CHARGE = readyTicks("executionerCharge");
    public static final float EXECUTIONER_RANGE =
            ARMORY.decimal("executionerRange", 16.0F, 1F, 48F);
    public static final float EXECUTIONER_DAMAGE =
            ARMORY.decimal("executionerDamage", 9.0F, 0F, 1024F);

    // SPEAR reaches full extension in ten ticks. Migrate the old generated
    // sixteen-tick defaults, preserving custom timings and explicit new values.
    private static int readyTicks(String key) {
        int ticks = ARMORY.integer(key, 9, 1, 1200);
        return ticks == 16 && ARMORY.integer("chargeTimingVersion", 1, 1, 2) == 1 ? 9 : ticks;
    }
}
