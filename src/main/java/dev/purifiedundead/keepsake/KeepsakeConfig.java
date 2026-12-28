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
        b.comment("曾经失去的东西。时间单位为刻（20 刻等于 1 秒），概率用 0 到 1，药效等级从 1 开始。",
                "What Was Once Lost. Times in ticks, effect levels start at 1, chances use 0..1.",
                "Set prayerCapacity to zero to disable prayer. fullBlight switches the full relic to the half-blighted form.")
                .push("lostKeepsake");
        fullBlight = b.comment("十六槽全部装满后是否切换为半秽变形态。")
                .define("fullBlight", true);
        assistEnabled = b.comment("允许莉莉协同攻击。")
                .define("assistEnabled", true);
        assistDamage = b.comment("莉莉协同攻击的基础伤害值。")
                .defineInRange("assistDamage", 2D, 0D, 100000D);
        guardBonus = b.comment("异变的守卫增加的协同基础伤害值。")
                .defineInRange("guardBonus", 2D, 0D, 100000D);
        armorPierce = b.comment("半秽变的罪犯提供的协同攻击护甲穿透比例。")
                .defineInRange("armorPierce", 0.30D, 0D, 1D);
        stunTicks = b.comment("古老的墓穴守卫触发的协同眩晕时长，0 关闭。")
                .defineInRange("stunTicks", 60, 0, 72000);
        bleedTicks = b.comment("守护者之长触发的协同流血时长，0 关闭。")
                .defineInRange("bleedTicks", 160, 0, 72000);
        bleedLevel = b.comment("协同流血等级，从 1 开始。")
                .defineInRange("bleedLevel", 3, 1, 32);
        armorBonus = b.comment("无头的骑士提供的护甲值。")
                .defineInRange("armorBonus", 5D, 0D, 100D);
        stepBonus = b.comment("禁区的战士增加的跨步高度（格）。")
                .defineInRange("stepBonus", 0.4D, 0D, 2D);
        longingTicks = b.comment("蕈与花提供遥远的思念的间隔与持续时间，0 关闭。")
                .defineInRange("longingTicks", 50, 0, 72000);
        auraRadius = b.comment("莉莉周围效果的作用半径（格）。")
                .defineInRange("auraRadius", 6, 1, 12);
        growthTicks = b.comment("悬崖村的少年每次额外推进幼年生物的生长时间，0 关闭。")
                .defineInRange("growthTicks", 400, 0, 24000);
        cropAttempts = b.comment("每轮尝试促进作物生长的位置数上限，0 关闭。")
                .defineInRange("cropAttempts", 32, 0, 256);
        interceptChance = b.comment("堕落的弓手拦截来袭投射物的概率。")
                .defineInRange("interceptChance", 0.5D, 0D, 1D);
        executionChance = b.comment("暗部的执行人每轮发动攻击的概率。")
                .defineInRange("executionChance", 0.25D, 0D, 1D);
        waveCooldown = b.comment("隐藏的实验体防御震波的冷却时间。")
                .defineInRange("waveCooldown", 20, 1, 1200);
        corrosionTicks = b.comment("腐龙的孤儿施加蚀腐的持续时间，0 关闭。")
                .defineInRange("corrosionTicks", 400, 0, 72000);
        prayerInterval = b.comment("莉莉随行时恢复一次祈祷所需的时间。")
                .defineInRange("prayerInterval", 1800, 1, 1728000);
        prayerCapacity = b.comment("祈祷可储存的次数上限，0 关闭普通祈祷和致死祈祷。")
                .defineInRange("prayerCapacity", 3, 0, 99);
        prayerThreshold = b.comment("普通祈祷需要当前生命低于此比例。0.45 表示低于 45%。")
                .defineInRange("prayerThreshold", 0.45D, 0D, 1D);
        prayerDuration = b.comment("祈祷授予伤害吸收和生命恢复的持续时间。")
                .defineInRange("prayerDuration", 600, 1, 72000);
        absorptionLevel = b.comment("普通祈祷授予的伤害吸收等级。")
                .defineInRange("absorptionLevel", 2, 1, 32);
        regenerationLevel = b.comment("普通祈祷授予的生命恢复等级。")
                .defineInRange("regenerationLevel", 2, 1, 32);
        rescueAbsorptionLevel = b.comment("致死祈祷授予的伤害吸收等级。")
                .defineInRange("rescueAbsorptionLevel", 3, 1, 32);
        rescueRegenerationLevel = b.comment("致死祈祷授予的生命恢复等级。")
                .defineInRange("rescueRegenerationLevel", 1, 1, 32);
        shieldBonus = b.comment("单眼的王之盾为两种祈祷的伤害吸收和生命恢复增加的等级数。")
                .defineInRange("shieldBonus", 2, 0, 32);
        rescueEnabled = b.comment("是否允许消耗一次祈祷抵挡致死伤害。")
                .define("rescueEnabled", true);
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
