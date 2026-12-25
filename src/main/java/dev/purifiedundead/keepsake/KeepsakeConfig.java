package dev.purifiedundead.keepsake;

import dev.purifiedundead.config.PurifiedUndeadConfig;
import net.minecraftforge.common.ForgeConfigSpec;

import static dev.purifiedundead.config.PurifiedUndeadConfig.get;

/** Server controls. Durations in ticks, probabilities in [0,1], effect levels one-based. */
public final class KeepsakeConfig {
    private final ForgeConfigSpec.BooleanValue fullBlight;
    private final ForgeConfigSpec.BooleanValue assistEnabled;
    private final ForgeConfigSpec.DoubleValue assistDamage;
    private final ForgeConfigSpec.DoubleValue guardBonus;
    private final ForgeConfigSpec.DoubleValue armorPierce;
    private final ForgeConfigSpec.IntValue stunTicks;
    private final ForgeConfigSpec.IntValue bleedTicks;
    private final ForgeConfigSpec.IntValue bleedLevel;
    private final ForgeConfigSpec.DoubleValue armorBonus;
    private final ForgeConfigSpec.DoubleValue stepBonus;
    private final ForgeConfigSpec.IntValue longingTicks;
    private final ForgeConfigSpec.IntValue auraRadius;
    private final ForgeConfigSpec.IntValue growthTicks;
    private final ForgeConfigSpec.IntValue cropAttempts;
    private final ForgeConfigSpec.DoubleValue interceptChance;
    private final ForgeConfigSpec.DoubleValue executionChance;
    private final ForgeConfigSpec.IntValue waveCooldown;
    private final ForgeConfigSpec.IntValue corrosionTicks;
    private final ForgeConfigSpec.IntValue prayerInterval;
    private final ForgeConfigSpec.IntValue prayerCapacity;
    private final ForgeConfigSpec.DoubleValue prayerThreshold;
    private final ForgeConfigSpec.IntValue prayerDuration;
    private final ForgeConfigSpec.IntValue absorptionLevel;
    private final ForgeConfigSpec.IntValue regenerationLevel;
    private final ForgeConfigSpec.IntValue rescueAbsorptionLevel;
    private final ForgeConfigSpec.IntValue rescueRegenerationLevel;
    private final ForgeConfigSpec.IntValue shieldBonus;
    private final ForgeConfigSpec.BooleanValue rescueEnabled;

    public KeepsakeConfig(ForgeConfigSpec.Builder b) {
        b.comment("What Was Once Lost. Times in ticks, effect levels start at 1, chances use 0..1.",
                "Set prayerCapacity to zero to disable prayer. fullBlight switches the full relic to the half-blighted form.")
                .push("lostKeepsake");
        fullBlight = b.define("fullBlight", true);
        assistEnabled = b.define("assistEnabled", true);
        assistDamage = b.defineInRange("assistDamage", 2D, 0D, 100000D);
        guardBonus = b.defineInRange("guardBonus", 2D, 0D, 100000D);
        armorPierce = b.defineInRange("armorPierce", 0.30D, 0D, 1D);
        stunTicks = b.defineInRange("stunTicks", 60, 0, 72000);
        bleedTicks = b.defineInRange("bleedTicks", 160, 0, 72000);
        bleedLevel = b.defineInRange("bleedLevel", 3, 1, 32);
        armorBonus = b.defineInRange("armorBonus", 5D, 0D, 100D);
        stepBonus = b.defineInRange("stepBonus", 0.4D, 0D, 2D);
        longingTicks = b.defineInRange("longingTicks", 50, 0, 72000);
        auraRadius = b.defineInRange("auraRadius", 6, 1, 12);
        growthTicks = b.defineInRange("growthTicks", 400, 0, 24000);
        cropAttempts = b.defineInRange("cropAttempts", 32, 0, 256);
        interceptChance = b.defineInRange("interceptChance", 0.5D, 0D, 1D);
        executionChance = b.defineInRange("executionChance", 0.25D, 0D, 1D);
        waveCooldown = b.defineInRange("waveCooldown", 20, 1, 1200);
        corrosionTicks = b.defineInRange("corrosionTicks", 400, 0, 72000);
        prayerInterval = b.defineInRange("prayerInterval", 1800, 1, 1728000);
        prayerCapacity = b.defineInRange("prayerCapacity", 3, 0, 99);
        prayerThreshold = b.defineInRange("prayerThreshold", 0.45D, 0D, 1D);
        prayerDuration = b.defineInRange("prayerDuration", 600, 1, 72000);
        absorptionLevel = b.defineInRange("absorptionLevel", 2, 1, 32);
        regenerationLevel = b.defineInRange("regenerationLevel", 2, 1, 32);
        rescueAbsorptionLevel = b.defineInRange("rescueAbsorptionLevel", 3, 1, 32);
        rescueRegenerationLevel = b.defineInRange("rescueRegenerationLevel", 1, 1, 32);
        shieldBonus = b.defineInRange("shieldBonus", 2, 0, 32);
        rescueEnabled = b.define("rescueEnabled", true);
        b.pop();
    }

    public static boolean fullBlight() { return get(PurifiedUndeadConfig.KEEPSAKE.fullBlight); }
    public static boolean assistEnabled() { return get(PurifiedUndeadConfig.KEEPSAKE.assistEnabled); }
    public static double assistDamage() { return get(PurifiedUndeadConfig.KEEPSAKE.assistDamage); }
    public static double guardBonus() { return get(PurifiedUndeadConfig.KEEPSAKE.guardBonus); }
    public static double armorPierce() { return get(PurifiedUndeadConfig.KEEPSAKE.armorPierce); }
    public static int stunTicks() { return get(PurifiedUndeadConfig.KEEPSAKE.stunTicks); }
    public static int bleedTicks() { return get(PurifiedUndeadConfig.KEEPSAKE.bleedTicks); }
    public static int bleedLevel() { return get(PurifiedUndeadConfig.KEEPSAKE.bleedLevel); }
    public static double armorBonus() { return get(PurifiedUndeadConfig.KEEPSAKE.armorBonus); }
    public static double stepBonus() { return get(PurifiedUndeadConfig.KEEPSAKE.stepBonus); }
    public static int longingTicks() { return get(PurifiedUndeadConfig.KEEPSAKE.longingTicks); }
    public static int auraRadius() { return get(PurifiedUndeadConfig.KEEPSAKE.auraRadius); }
    public static int growthTicks() { return get(PurifiedUndeadConfig.KEEPSAKE.growthTicks); }
    public static int cropAttempts() { return get(PurifiedUndeadConfig.KEEPSAKE.cropAttempts); }
    public static double interceptChance() { return get(PurifiedUndeadConfig.KEEPSAKE.interceptChance); }
    public static double executionChance() { return get(PurifiedUndeadConfig.KEEPSAKE.executionChance); }
    public static int waveCooldown() { return get(PurifiedUndeadConfig.KEEPSAKE.waveCooldown); }
    public static int corrosionTicks() { return get(PurifiedUndeadConfig.KEEPSAKE.corrosionTicks); }
    public static int prayerInterval() { return get(PurifiedUndeadConfig.KEEPSAKE.prayerInterval); }
    public static int prayerCapacity() { return get(PurifiedUndeadConfig.KEEPSAKE.prayerCapacity); }
    public static double prayerThreshold() { return get(PurifiedUndeadConfig.KEEPSAKE.prayerThreshold); }
    public static int prayerDuration() { return get(PurifiedUndeadConfig.KEEPSAKE.prayerDuration); }
    public static int absorptionLevel() { return get(PurifiedUndeadConfig.KEEPSAKE.absorptionLevel); }
    public static int regenerationLevel() { return get(PurifiedUndeadConfig.KEEPSAKE.regenerationLevel); }
    public static int rescueAbsorptionLevel() { return get(PurifiedUndeadConfig.KEEPSAKE.rescueAbsorptionLevel); }
    public static int rescueRegenerationLevel() { return get(PurifiedUndeadConfig.KEEPSAKE.rescueRegenerationLevel); }
    public static int shieldBonus() { return get(PurifiedUndeadConfig.KEEPSAKE.shieldBonus); }
    public static boolean rescueEnabled() { return get(PurifiedUndeadConfig.KEEPSAKE.rescueEnabled); }
}
