package dev.purifiedundead.blightedarmaments;

public final class ArsenalConfig {
    private ArsenalConfig() {}

    private static final ArmamentProperties V =
            new ArmamentProperties("purified_undead-spirit-arsenal.properties");
    public static final int FIN_DAMAGE = V.integer("finDamage", 6, 3, 128);
    public static final float FIN_SPEED = V.decimal("finSpeed", 2.1F, 0.1F, 16F);
    public static final int FIN_DURABILITY = V.integer("finDurability", 250, 1, 1000000);
    public static final int FIN_COOLDOWN = V.integer("finCooldown", 200, 1, 72000);
    public static final int FIN_TRAIL = V.integer("finTrail", 7, 1, 20);
    public static final int CLAW_DAMAGE = V.integer("clawDamage", 4, 3, 128);
    public static final float CLAW_SPEED = V.decimal("clawSpeed", 5.6F, 0.1F, 16F);
    public static final int CLAW_DURABILITY = V.integer("clawDurability", 250, 1, 1000000);
    public static final int CLAW_TRAIL = V.integer("clawTrail", 9, 1, 20);
    public static final int CHIEF_CHARGES = V.integer("chiefCharges", 9, 1, 4096);
    public static final int CHIEF_COOLDOWN = V.integer("chiefCooldown", 600, 1, 72000);
    public static final int CHIEF_SIDE = V.integer("chiefSide", 7, 1, 24);
    public static final float CHIEF_DAMAGE = V.decimal("chiefDamage", 20.0F, 0F, 1024F);
    public static final float CHIEF_SPEED = V.decimal("chiefSpeed", 0.92F, 0.1F, 3F);
    public static final int LEADER_CHARGES = V.integer("leaderCharges", 9, 1, 4096);
    public static final float LEADER_RADIUS = V.decimal("leaderRadius", 11.0F, 1F, 20F);
    public static final int LEADER_TICKS = V.integer("leaderTicks", 60, 1, 1200);
    public static final int LEADER_PERIOD = V.integer("leaderPeriod", 6, 4, 60);
    public static final int LEADER_HIT_INTERVAL = V.integer("leaderHitInterval", 10, 1, 200);
    public static final float LEADER_DAMAGE = V.decimal("leaderDamage", 8.0F, 0F, 1024F);
    public static final int BLEED_TICKS = V.integer("bleedTicks", 100, 1, 7200);
    public static final int BLEED_LEVEL = V.integer("bleedLevel", 2, 1, 10);
    public static final int BLEED_INTERVAL = V.integer("bleedInterval", 20, 1, 200);
    public static final float BLEED_DAMAGE = V.decimal("bleedDamage", 1.0F, 0F, 100F);
    public static final int KING_DAMAGE = V.integer("kingDamage", 14, 5, 256);
    public static final float KING_SPEED = V.decimal("kingSpeed", 1.1F, 0.1F, 16F);
    public static final int KING_DURABILITY = V.integer("kingDurability", 2031, 1, 1000000);
    public static final int KING_WINDUP = V.integer("kingWindup", 4, 0, 10);
    public static final float KING_DESCENT = V.decimal("kingDescent", 1.9F, 0.1F, 3.8F);
    public static final float KING_RADIUS = V.decimal("kingRadius", 3.0F, 3F, 16F);
    public static final float KING_MAX_RADIUS = V.decimal("kingMaxRadius", 14.0F, 3F, 32F);
    public static final float KING_FALL_BONUS = V.decimal("kingFallBonus", 1.0F, 0F, 16F);
    public static final int ORPHAN_CHARGES = V.integer("orphanCharges", 9, 1, 4096);
    public static final int FOG_SIDE = V.integer("fogSide", 13, 1, 32);
    public static final int FOG_TICKS = V.integer("fogTicks", 1200, 1, 7200);
    public static final int FOG_INTERVAL = V.integer("fogInterval", 10, 1, 600);
    public static final float FOG_DAMAGE = V.decimal("fogDamage", 1.0F, 0F, 1024F);
    public static final int CORROSION_TICKS = V.integer("corrosionTicks", 100, 1, 7200);
    public static final float CORROSION_STEP = V.decimal("corrosionStep", 0.1F, 0.01F, 1F);
}
