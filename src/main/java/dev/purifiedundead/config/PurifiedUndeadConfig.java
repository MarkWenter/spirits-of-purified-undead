package dev.purifiedundead.config;

import net.minecraftforge.common.ForgeConfigSpec;

/** Common gameplay, accessory balance and client-only presentation settings. */
public final class PurifiedUndeadConfig {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec ACCESSORIES_SPEC;
    public static final ForgeConfigSpec.IntValue NOCTURNE_INTERVAL;
    public static final ForgeConfigSpec.BooleanValue NOCTURNE_MAID_DAMAGE;
    public static final ForgeConfigSpec CLIENT_SPEC;
    public static final ForgeConfigSpec.BooleanValue SHOW_ECHO, ECHO_SPECIAL_ANIMATIONS;
    public static final ForgeConfigSpec.DoubleValue ECHO_SCALE;
    public static final Values VALUES;
    public static final dev.purifiedundead.keepsake.KeepsakeConfig KEEPSAKE;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
        ForgeConfigSpec.Builder accessories = new ForgeConfigSpec.Builder();
        VALUES = new Values(builder, accessories);
        KEEPSAKE = new dev.purifiedundead.keepsake.KeepsakeConfig(accessories);
        accessories.push("knightNocturne");
        NOCTURNE_INTERVAL = accessories.comment("骑士寂夜采样绑定女仆属性的间隔（刻）。",
                "Ticks between maid attribute snapshots.")
                .defineInRange("sampleTicks", 40, 10, 1200);
        NOCTURNE_MAID_DAMAGE = accessories.comment("实验选项。以女仆为直接伤害来源，可能重复触发联动回调、伤害或击杀归属。",
                "Experimental: adds the live maid as direct damage source. Maid mods may duplicate callbacks, damage or kill credit.")
                .define("maidDamage", false);
        accessories.pop();
        ForgeConfigSpec.Builder client = new ForgeConfigSpec.Builder();
        client.push("knightNocturne");
        SHOW_ECHO = client.comment("显示费林协同时的绑定女仆虚影。客户端按键可切换此项。",
                "Show bound maid apparitions during Ferin assists. The key binding changes this setting.")
                .define("showEcho", true);
        ECHO_SPECIAL_ANIMATIONS = client.comment("允许女仆虚影使用已注册的专用骨骼动作。",
                "Allow registered skeleton-specific poses for the apparition.")
                .define("specialAnimations", true);
        ECHO_SCALE = client.comment("绑定女仆虚影的显示比例。1.0 为原尺寸。")
                .defineInRange("echoScale", 0.85D, 0.25D, 2.0D);
        client.pop();
        CLIENT_SPEC = client.build();
        ACCESSORIES_SPEC = accessories.build();
        SPEC = builder.build();
    }

    private PurifiedUndeadConfig() {}

    /** Uses the declared default during registry construction and pure tests, before Forge attaches a file. */
    public static <T> T get(ForgeConfigSpec.ConfigValue<T> value) {
        try {
            return value.get();
        } catch (IllegalStateException notLoadedYet) {
            return value.getDefault();
        }
    }

    /** One-time migration of previous defaults; retain explicit non-default balance values. */
    public static void migrateBalanceDefaults() {
        int revision = VALUES.balanceRevision.get();
        if (revision >= 2) return;
        if (revision < 1) {
            if (VALUES.fragmentDropChance.get() == 0.125D) VALUES.fragmentDropChance.set(0.25D);
        }
        if (VALUES.fragmentDropChance.get() == 0.25D) VALUES.fragmentDropChance.set(0.35D);
        VALUES.balanceRevision.set(2);
        SPEC.save();
    }

    /** Keep the existing search floor for old configs and non-ring data packs. */
    public static int purificationEyeRadius() {
        return Math.max(625, get(VALUES.purificationEyeRadius));
    }

    public static final class Values {
        public final ForgeConfigSpec.DoubleValue shiningGuardianHealthBonus;
        public final ForgeConfigSpec.DoubleValue relicFingerDamage;
        public final ForgeConfigSpec.DoubleValue relicTiredHeartDamage;
        public final ForgeConfigSpec.DoubleValue relicClawDamage;
        public final ForgeConfigSpec.DoubleValue relicNecklaceHealing;
        public final ForgeConfigSpec.DoubleValue relicRibbonExperience;
        public final ForgeConfigSpec.DoubleValue relicRosaryHealth;
        public final ForgeConfigSpec.DoubleValue relicBadgeHealth;
        public final ForgeConfigSpec.DoubleValue lilyCriticalPerType;
        public final ForgeConfigSpec.DoubleValue lilyLuckPerType;
        public final ForgeConfigSpec.IntValue statueCooldown;
        public final ForgeConfigSpec.IntValue earringsCooldown;
        public final ForgeConfigSpec.DoubleValue statueRescueHealth;
        public final ForgeConfigSpec.IntValue statueRegenerationTicks;
        public final ForgeConfigSpec.IntValue statueRegenerationAmplifier;
        public final ForgeConfigSpec.IntValue statueAbsorptionTicks;
        public final ForgeConfigSpec.IntValue statueAbsorptionAmplifier;
        public final ForgeConfigSpec.IntValue statueFireResistanceTicks;
        public final ForgeConfigSpec.DoubleValue earringsRescueHealth;
        public final ForgeConfigSpec.IntValue earringsRegenerationTicks;
        public final ForgeConfigSpec.IntValue earringsRegenerationAmplifier;
        public final ForgeConfigSpec.IntValue earringsAbsorptionTicks;
        public final ForgeConfigSpec.IntValue earringsAbsorptionAmplifier;
        public final ForgeConfigSpec.IntValue earringsFireResistanceTicks;

        public final ForgeConfigSpec.BooleanValue guardianMalumSoulHarvest;
        public final ForgeConfigSpec.IntValue balanceRevision;
        public final ForgeConfigSpec.DoubleValue juliusMeleeDamagePenalty;
        public final ForgeConfigSpec.IntValue warriorSlots;
        public final ForgeConfigSpec.IntValue whiteWitchRelicSlots;
        public final ForgeConfigSpec.DoubleValue fragmentDropChance;
        public final ForgeConfigSpec.BooleanValue autoDetectModdedUndeadDrops;
        public final ForgeConfigSpec.IntValue transformationDurationTicks;
        public final ForgeConfigSpec.BooleanValue contractAcquisitionEnabled;
        public final ForgeConfigSpec.BooleanValue ferinAcquisitionEnabled;
        public final ForgeConfigSpec.BooleanValue grothAcquisitionEnabled;
        public final ForgeConfigSpec.BooleanValue juliusAcquisitionEnabled;
        public final ForgeConfigSpec.BooleanValue guardianAcquisitionEnabled;
        public final ForgeConfigSpec.BooleanValue ulvAcquisitionEnabled;
        public final ForgeConfigSpec.BooleanValue eleineAcquisitionEnabled;
        public final ForgeConfigSpec.BooleanValue hoenirAcquisitionEnabled;
        public final ForgeConfigSpec.BooleanValue fadenAcquisitionEnabled;
        public final ForgeConfigSpec.IntValue ulvMinimumSleepTicks;

        public final ForgeConfigSpec.IntValue talismanMaxLevel;
        public final ForgeConfigSpec.IntValue spiritsPerTalismanLevel;
        public final ForgeConfigSpec.DoubleValue talismanBaseIncomingMultiplier;
        public final ForgeConfigSpec.DoubleValue talismanReductionPerLevel;
        public final ForgeConfigSpec.IntValue ferinFourthStageLevel;
        public final ForgeConfigSpec.IntValue ferinFifthStageLevel;

        public final ForgeConfigSpec.DoubleValue ferinUnreversedMeleeMultiplier;
        public final ForgeConfigSpec.DoubleValue ferinReversedMeleeMultiplier;
        public final ForgeConfigSpec.DoubleValue ferinLifestealRatio;
        public final ForgeConfigSpec.ConfigValue<java.util.List<? extends Double>>
                ferinStageDamageMultipliers;
        public final ForgeConfigSpec.IntValue ferinSummonCooldownTicks;
        public final ForgeConfigSpec.DoubleValue ferinFlightMinimumSpeed;
        public final ForgeConfigSpec.DoubleValue ferinFlightTurnDegrees;
        public final ForgeConfigSpec.IntValue ferinFlightArrivalTicks;
        public final ForgeConfigSpec.IntValue ferinComboLockTicks;
        public final ForgeConfigSpec.IntValue ferinComboWindowTicks;
        public final ForgeConfigSpec.IntValue ferinFinalActionDurationTicks;
        public final ForgeConfigSpec.IntValue ferinExitDurationTicks;

        public final ForgeConfigSpec.DoubleValue grothUnreversedDamageMultiplier;
        public final ForgeConfigSpec.DoubleValue grothGroundDamageMultiplier;
        public final ForgeConfigSpec.DoubleValue grothMiningSpeedMultiplier;
        public final ForgeConfigSpec.DoubleValue grothCriticalDamageBonus;
        public final ForgeConfigSpec.IntValue grothStunDurationTicks;
        public final ForgeConfigSpec.IntValue grothStunCooldownTicks;

        public final ForgeConfigSpec.DoubleValue juliusReachPenalty;
        public final ForgeConfigSpec.DoubleValue juliusReachBonus;
        public final ForgeConfigSpec.DoubleValue juliusSprintPenaltyMultiplier;
        public final ForgeConfigSpec.DoubleValue juliusSprintBonusMultiplier;

        public final ForgeConfigSpec.DoubleValue guardianArmorFlatChange;
        public final ForgeConfigSpec.DoubleValue guardianArmorScale;
        public final ForgeConfigSpec.DoubleValue guardianDoubleJumpVelocity;
        public final ForgeConfigSpec.DoubleValue guardianAirDashSpeed;

        public final ForgeConfigSpec.DoubleValue ulvAttackSpeedPenaltyMultiplier;
        public final ForgeConfigSpec.DoubleValue ulvAttackSpeedBonusMultiplier;
        public final ForgeConfigSpec.DoubleValue ulvBacklashMaxHealthRatio;
        public final ForgeConfigSpec.DoubleValue ulvFollowUpDamageRatio;
        public final ForgeConfigSpec.IntValue ulvMaxLayers;
        public final ForgeConfigSpec.IntValue ulvComboWindowTicks;
        public final ForgeConfigSpec.DoubleValue ulvBonusPerLayer;

        public final ForgeConfigSpec.DoubleValue eleineMagicMultiplier;
        public final ForgeConfigSpec.DoubleValue eleineSwimSpeedMultiplier;
        public final ForgeConfigSpec.DoubleValue eleineOrbChance;
        public final ForgeConfigSpec.DoubleValue eleineOrbDamageRatio;
        public final ForgeConfigSpec.IntValue eleineWaterBreathingTicks;
        public final ForgeConfigSpec.IntValue eleineDrownedKillsRequired;

        public final ForgeConfigSpec.IntValue hoenirNegativeEffectsRequired;
        public final ForgeConfigSpec.IntValue hoenirMarkDurationTicks;
        public final ForgeConfigSpec.DoubleValue hoenirRegenerationRatio;
        public final ForgeConfigSpec.DoubleValue hoenirFerinMarkMultiplier;
        public final ForgeConfigSpec.DoubleValue hoenirHarmfulDurationMultiplier;
        public final ForgeConfigSpec.IntValue hoenirUnreversedAmplifierIncrease;

        public final ForgeConfigSpec.DoubleValue fadenKnockbackResistancePenalty;
        public final ForgeConfigSpec.DoubleValue fadenPoisonChance;
        public final ForgeConfigSpec.IntValue fadenPoisonDurationTicks;
        public final ForgeConfigSpec.IntValue fadenPoisonAmplifier;
        public final ForgeConfigSpec.IntValue fadenFortuneLootingBonus;

        public final ForgeConfigSpec.BooleanValue keepsakeFollow;
        public final ForgeConfigSpec.IntValue purificationEyeRadius;
        public final ForgeConfigSpec.BooleanValue purificationEyeEnabled;
        public final ForgeConfigSpec.BooleanValue purificationEyeCraftingEnabled;
        public final ForgeConfigSpec.IntValue purificationEyeCooldownTicks;
        public final ForgeConfigSpec.BooleanValue whiteWitchRelicsEnabled;
        public final ForgeConfigSpec.BooleanValue allowDuplicateWhiteWitchRelics;
        public final ForgeConfigSpec.DoubleValue whiteWitchRelicEffectScale;
        public final ForgeConfigSpec.DoubleValue whiteWitchRelicCooldownScale;

        // Validate the whole list. Filtering bad entries would renumber the following stages.
        private static boolean validStageMultipliers(Object value) {
            return value instanceof java.util.List<?> stages
                    && stages.size() == 5
                    && stages.stream().allMatch(
                            v -> v instanceof Double n && n >= 0.0D && n <= 20.0D);
        }

        private Values(ForgeConfigSpec.Builder common, ForgeConfigSpec.Builder accessories) {
            var builder = common;
            balanceRevision =
                    builder.comment("旧碎片掉率迁移标记，由程序维护。已按当前版本配置时用 2，避免把 0.125 或 0.25 当成旧默认。")
                            .defineInRange("balanceRevision", 0, 0, 100);
            builder.comment("契约、饰品槽与材料掉落；槽位数量修改后重启游戏／服务器。").push("contract");
            warriorSlots =
                    builder.comment(
                                    "契约提供的战士槽数量，修改后重启。",
                                    "Undead Warrior slots granted by an equipped contract. Restart required.")
                            .defineInRange("warriorSlots", 8, 0, 64);
            whiteWitchRelicSlots =
                    builder.comment("契约提供的白巫女遗物槽数量，修改后重启。",
                            "White Witch Relic slots. Restart required.")
                            .defineInRange("whiteWitchRelicSlots", 3, 0, 16);
            fragmentDropChance =
                    builder.comment("符合掉落条件时的污秽碎片概率。0.35 表示 35%。")
                            .defineInRange("blightFragmentDropChance", 0.35D, 0.0D, 1.0D);
            autoDetectModdedUndeadDrops =
                    builder.comment(
                                    "自动识别模组声明的亡灵敌怪掉落。显式来源和排除标签仍可用。",
                                    "Allow modded hostile mobs declared undead by their mod to drop fragments. Explicit source/exclusion entity tags remain available.")
                            .define("autoDetectModdedUndeadDrops", true);
            transformationDurationTicks =
                    builder.comment("秽鬼化持续时间，20 刻等于 1 秒。",
                            "Blighted Transformation duration. 20 ticks = one second.")
                            .defineInRange("transformationDurationTicks", 12000, 20, 720000);
            builder.pop();

            builder.comment("自然获取路线开关；任务整合包可关闭路线后使用管理员指令或API授予奖励。已获取记录和待补发奖励不受开关清除。")
                    .push("acquisition");
            builder.comment(
                    "Disable an acquisition route when a modpack supplies its own recipes or quests.");
            contractAcquisitionEnabled =
                    builder.comment("契约自然获取路线；false时仍允许指令／API明确授予，且已有待补发奖励仍可领取。")
                            .define("contractEnabled", true);
            ferinAcquisitionEnabled =
                    builder.comment("费林自然获取路线；false时仍允许指令／API明确授予，且已有待补发奖励仍可领取。")
                            .define("ferinEnabled", true);
            grothAcquisitionEnabled =
                    builder.comment("格洛特自然获取路线；false时仍允许指令／API明确授予，且已有待补发奖励仍可领取。")
                            .define("grothEnabled", true);
            juliusAcquisitionEnabled =
                    builder.comment("尤里乌斯自然获取路线；false时仍允许指令／API明确授予，且已有待补发奖励仍可领取。")
                            .define("juliusEnabled", true);
            guardianAcquisitionEnabled =
                    builder.comment("西丽亚与西丽德自然获取路线；false时仍允许指令／API明确授予，且已有待补发奖励仍可领取。")
                            .define("guardiansEnabled", true);
            ulvAcquisitionEnabled =
                    builder.comment("狼自然获取路线；false时仍允许指令／API明确授予，且已有待补发奖励仍可领取。")
                            .define("ulvEnabled", true);
            eleineAcquisitionEnabled =
                    builder.comment("伊莱恩自然获取路线；false时仍允许指令／API明确授予，且已有待补发奖励仍可领取。")
                            .define("eleineEnabled", true);
            hoenirAcquisitionEnabled =
                    builder.comment("海尼尔自然获取路线；false时仍允许指令／API明确授予，且已有待补发奖励仍可领取。")
                            .define("hoenirEnabled", true);
            fadenAcquisitionEnabled =
                    builder.comment("法腾自然获取路线；false时仍允许指令／API明确授予，且已有待补发奖励仍可领取。")
                            .define("fadenEnabled", true);
            ulvMinimumSleepTicks =
                    builder.comment("狼的仪式在正常醒来时检查睡眠计时（刻）。原版通常只累计到 100，过大会使仪式无法完成。")
                            .defineInRange("ulvMinimumSleepTicks", 100, 1, 12000);
            builder.pop();

            builder = accessories;
            builder.comment("护身符等级与成长；怨念污秽消耗数量同时决定纯净结晶产量。").push("talisman");
            talismanMaxLevel =
                    builder.comment("护身符等级上限。改变上限也会影响满级判定。")
                            .defineInRange("maxLevel", 15, 0, 100);
            spiritsPerTalismanLevel =
                    builder.comment("每次净化消耗的怨念污秽和获得的纯净结晶数量。满级仍可净化。")
                            .defineInRange("blightedSpiritsPerLevel", 4, 1, 64);
            talismanBaseIncomingMultiplier =
                    builder.comment("护身符零级时的承伤倍率，1.0 为原伤害。")
                            .defineInRange("baseIncomingDamageMultiplier", 1.20D, 0.0D, 10.0D);
            talismanReductionPerLevel =
                    builder.comment("每升一级从承伤倍率中减去的值。最终倍率最低为 0。")
                            .defineInRange("damageMultiplierReductionPerLevel", 0.04D, 0.0D, 1.0D);
            ferinFourthStageLevel =
                    builder.comment("解锁第四段所需的护身符等级。超过上限时无法达到此门槛。")
                            .defineInRange("ferinFourthStageLevel", 5, 0, 100);
            ferinFifthStageLevel =
                    builder.comment("解锁第五段所需的护身符等级。先判断第五段，再判断第四段。")
                            .defineInRange("ferinFifthStageLevel", 10, 0, 100);
            builder.pop();

            builder.comment("费林：近战、吸血与协同攻击；数组须恰好五项。").push("ferin");
            ferinUnreversedMeleeMultiplier =
                    builder.comment("未反转时的近战伤害倍率。")
                            .defineInRange("unreversedMeleeMultiplier", 0.70D, 0.0D, 10.0D);
            ferinReversedMeleeMultiplier =
                    builder.comment("反转后的近战伤害倍率。")
                            .defineInRange("reversedMeleeMultiplier", 1.30D, 0.0D, 10.0D);
            ferinLifestealRatio =
                    builder.comment("反转后的近战吸血比例。0.2 表示 20%。")
                            .defineInRange("lifestealRatio", 0.20D, 0.0D, 10.0D);
            ferinStageDamageMultipliers =
                    builder.comment(
                                    "按第一段到第五段顺序填写五个小数，每项为 0.0 至 20.0。整组无效时恢复默认值。",
                                    "Exactly five decimal multipliers, each in [0.0, 20.0].")
                            .define(
                                    java.util.List.of("stageDamageMultipliers"),
                                    () -> java.util.List.of(0.75D, 0.75D, 0.65D, 0.65D, 1.25D),
                                    Values::validStageMultipliers,
                                    java.util.List.class);
            ferinSummonCooldownTicks =
                    builder.comment("每次开始一段协同时重计召唤冷却（刻），连段内仍可接续。")
                            .defineInRange("summonCooldownTicks", 40, 0, 12000);
            ferinFlightMinimumSpeed =
                    builder.comment("协同剑气最低飞行速度（格/刻）。",
                            "Cooperative slash minimum blocks per tick.")
                            .defineInRange("flightMinimumSpeed", 1.0D, .25D, 64.0D);
            ferinFlightArrivalTicks =
                    builder.comment(
                                    "五段协同共用的预计抵达时间上限（刻）。0 表示下一刻，不保证命中移动目标。",
                                    "Maximum nominal arrival ticks (0 means next tick); same for all five stages. Moving targets are not guaranteed hits.")
                            .defineInRange("flightArrivalTicks", 60, 0, 60);
            ferinFlightTurnDegrees =
                    builder.comment("每刻最大追踪转角（度）。0 关闭追踪。",
                            "Maximum homing turn per tick; 0 disables homing.")
                            .defineInRange("flightTurnDegrees", 6.0D, 0.0D, 30.0D);
            ferinComboLockTicks =
                    builder.comment("两段协同之间的锁定时间（刻）。实际至少 9 刻。")
                            .defineInRange("comboLockTicks", 10, 0, 12000);
            ferinComboWindowTicks =
                    builder.comment("起段到允许接续的截止时间（刻）。实际取本值、40、实际锁定时间加 20 三者中的最大值。")
                            .defineInRange("comboWindowTicks", 24, 1, 12000);
            ferinFinalActionDurationTicks =
                    builder.comment("最后一段从开始到进入退场的时间（刻）。")
                            .defineInRange("finalActionDurationTicks", 16, 0, 12000);
            ferinExitDurationTicks =
                    builder.comment("退场持续时间（刻）。")
                            .defineInRange("exitDurationTicks", 4, 0, 12000);
            builder.pop();

            builder.comment("格洛特：减伤、暴击与眩晕。").push("groth");
            grothUnreversedDamageMultiplier =
                    builder.comment("未反转时的承伤倍率。")
                            .defineInRange("unreversedIncomingDamageMultiplier", 1.20D, 0.0D, 10.0D);
            grothGroundDamageMultiplier =
                    builder.comment("反转后在地面时的承伤倍率。")
                            .defineInRange(
                                    "reversedGroundIncomingDamageMultiplier", 0.80D, 0.0D, 10.0D);
            grothMiningSpeedMultiplier =
                    builder.comment("未反转时的挖掘速度倍率。")
                            .defineInRange("unreversedMiningSpeedMultiplier", 0.90D, 0.0D, 10.0D);
            grothCriticalDamageBonus =
                    builder.comment("反转后增加的暴击伤害属性值，0.5 表示增加 50 个百分点。")
                            .defineInRange("criticalDamageBonus", 0.50D, 0.0D, 20.0D);
            grothStunDurationTicks =
                    builder.comment("跳劈眩晕的持续时间（刻）。")
                            .defineInRange("stunDurationTicks", 60, 1, 12000);
            grothStunCooldownTicks =
                    builder.comment("跳劈眩晕的冷却时间（刻）。")
                            .defineInRange("stunCooldownTicks", 200, 0, 72000);
            builder.pop();

            builder.comment("尤里乌斯：近战惩罚、攻击距离与冲刺。").push("julius");
            juliusMeleeDamagePenalty =
                    builder.comment("未反转时直接近战的最终伤害扣减值，单位为生命值。")
                            .defineInRange("unreversedFinalMeleeDamagePenalty", 1.0D, 0.0D, 100.0D);
            juliusReachPenalty =
                    builder.comment("旧版兼容键，现已停用。未反转惩罚请改 unreversedFinalMeleeDamagePenalty。")
                            .defineInRange("unreversedReachPenalty", 1.0D, 0.0D, 16.0D);
            juliusReachBonus =
                    builder.comment("反转后增加的近战攻击距离（格）。")
                            .defineInRange("reversedReachBonus", 1.0D, 0.0D, 16.0D);
            juliusSprintPenaltyMultiplier =
                    builder.comment("未反转时的疾跑速度倍率。")
                            .defineInRange("unreversedSprintMultiplier", 0.80D, 0.0D, 10.0D);
            juliusSprintBonusMultiplier =
                    builder.comment("反转后的疾跑速度倍率。")
                            .defineInRange("reversedSprintMultiplier", 1.20D, 0.0D, 10.0D);
            builder.pop();

            builder.comment("西丽亚与西丽德：护甲和移动。移动参数建议客户端和服务端同步配置后重启。").push("guardians");
            guardianArmorFlatChange =
                    builder.comment("护甲固定变化量。未反转时扣减，反转后增加。")
                            .defineInRange("armorFlatChange", 5.0D, 0.0D, 1024.0D);
            guardianArmorScale =
                    builder.comment("护甲和盔甲韧性的比例变化量。0.1 表示降低或增加 10%。")
                            .defineInRange("armorAndToughnessScale", 0.10D, 0.0D, 10.0D);
            guardianDoubleJumpVelocity =
                    builder.comment("二段跳初始竖直速度（格/刻）。")
                            .defineInRange("doubleJumpVelocity", 0.52D, 0.0D, 10.0D);
            guardianAirDashSpeed =
                    builder.comment("空中冲刺速度（格/刻）。")
                            .defineInRange("airDashSpeed", 1.15D, 0.0D, 10.0D);
            builder.pop();

            builder.comment("狼：攻击速度与连击。").push("ulv");
            ulvAttackSpeedPenaltyMultiplier =
                    builder.comment("未反转时的攻击速度倍率。")
                            .defineInRange("unreversedAttackSpeedMultiplier", 0.80D, 0.0D, 10.0D);
            ulvAttackSpeedBonusMultiplier =
                    builder.comment("反转后的攻击速度倍率。")
                            .defineInRange("reversedAttackSpeedMultiplier", 1.20D, 0.0D, 10.0D);
            ulvBacklashMaxHealthRatio =
                    builder.comment("反噬伤害占最大生命值的比例。")
                            .defineInRange("backlashMaxHealthRatio", 0.05D, 0.0D, 10.0D);
            ulvFollowUpDamageRatio =
                    builder.comment("满层后的追加伤害比例。")
                            .defineInRange("followUpDamageRatio", 0.50D, 0.0D, 20.0D);
            ulvMaxLayers =
                    builder.comment("连击层数上限，满层后的下一次有效命中触发追加伤害。")
                            .defineInRange("maxComboLayers", 5, 1, 100);
            ulvComboWindowTicks =
                    builder.comment("连击层数的有效时间（刻）。")
                            .defineInRange("comboWindowTicks", 100, 1, 72000);
            ulvBonusPerLayer =
                    builder.comment("每个已有层数提供的伤害加成比例。")
                            .defineInRange("damageBonusPerLayer", 0.10D, 0.0D, 10.0D);
            builder.pop();

            builder.comment("伊莱恩：魔法、游泳与魔弹。").push("eleine");
            eleineMagicMultiplier =
                    builder.comment("反转后的魔法伤害倍率。")
                            .defineInRange("magicDamageMultiplier", 1.30D, 0.0D, 10.0D);
            eleineSwimSpeedMultiplier =
                    builder.comment("未反转时的游泳速度倍率。0.65 表示保留 65%。")
                            .defineInRange("unreversedSwimSpeedMultiplier", 0.65D, 0.0D, 10.0D);
            eleineOrbChance =
                    builder.comment("基础魔弹触发概率。追忆另读 slate.eleineOrbChance。")
                            .defineInRange("orbChance", 0.30D, 0.0D, 1.0D);
            eleineOrbDamageRatio =
                    builder.comment("基础魔弹的伤害比例。追忆另读 slate.eleineOrbDamageFraction。")
                            .defineInRange("orbDamageRatio", 0.45D, 0.0D, 20.0D);
            eleineWaterBreathingTicks =
                    builder.comment("水下呼吸效果的持续时间（刻）。")
                            .defineInRange("waterBreathingTicks", 200, 1, 72000);
            eleineDrownedKillsRequired =
                    builder.comment("获取伊莱恩时，副手持未赠出的画累计击杀溺尸（含秽鬼溺尸）或秽鬼女巫的总数。")
                            .defineInRange("drownedKillsRequired", 3, 1, 1000);
            builder.pop();

            builder.comment("海尼尔：状态、回复与标记。").push("hoenir");
            hoenirNegativeEffectsRequired =
                    builder.comment("获取海尼尔时，击杀秽鬼所需的不同有害状态种数。")
                            .defineInRange("negativeEffectsRequired", 3, 1, 255);
            hoenirMarkDurationTicks =
                    builder.comment("归属于佩戴者的攻击留下的标记时长（刻）。海尼尔追忆的额外异常另行判定。")
                            .defineInRange("markDurationTicks", 200, 1, 72000);
            hoenirRegenerationRatio =
                    builder.comment("每秒恢复的最大生命值比例。")
                            .defineInRange(
                                    "regenerationMaxHealthRatioPerSecond", 0.05D, 0.0D, 10.0D);
            hoenirFerinMarkMultiplier =
                    builder.comment("命中本人标记目标时的协同伤害倍率。")
                            .defineInRange("ferinMarkedDamageMultiplier", 1.50D, 0.0D, 20.0D);
            hoenirHarmfulDurationMultiplier =
                    builder.comment("新有害状态的时长倍率。有限时长至少 1 刻，无限时长不变。")
                            .defineInRange("reversedHarmfulDurationMultiplier", 0.50D, 0.0D, 10.0D);
            hoenirUnreversedAmplifierIncrease =
                    builder.comment("未反转时新有害状态增加的等级数。")
                            .defineInRange("unreversedAmplifierIncrease", 1, 0, 255);
            builder.pop();

            builder.comment("法腾：击退、异常状态与掉落。").push("faden");
            fadenKnockbackResistancePenalty =
                    builder.comment("未反转时扣减的击退抗性。")
                            .defineInRange("knockbackResistancePenalty", 0.15D, 0.0D, 1.0D);
            fadenPoisonChance =
                    builder.comment("反转后，归属于佩戴者的攻击对有效目标施毒的概率。未反转时受击诅咒也使用此值。")
                            .defineInRange("poisonChance", 0.20D, 0.0D, 1.0D);
            fadenPoisonDurationTicks =
                    builder.comment("中毒持续时间（刻）。")
                            .defineInRange("poisonDurationTicks", 400, 1, 72000);
            fadenPoisonAmplifier =
                    builder.comment("中毒效果放大器，从 0 开始。0 表示中毒 I。")
                            .defineInRange("poisonAmplifier", 0, 0, 255);
            fadenFortuneLootingBonus =
                    builder.comment("有效时运和抢夺增加的等级数。")
                            .defineInRange("fortuneAndLootingBonus", 1, 0, 255);
            builder.pop();

            builder = common;
            builder.comment("可选模组兼容；关闭不会卸载任何模组。").push("compatibility");
            guardianMalumSoulHarvest =
                    builder.comment(
                                    "秽鬼之守护收魂标签被清除时启用 Malum 兼容。仍受 Malum 掉落限制。",
                                    "Let Blighted Guardian qualify for native Malum soul drops even when a modpack clears the harvesting tag. Malum drop restrictions still apply.")
                            .define("guardianMalumSoulHarvest", true);
            builder.pop();

            builder = accessories;
            builder.comment("白巫女遗物：重复佩戴、效果倍率和冷却。").push("whiteWitchRelics");
            keepsakeFollow =
                    builder.comment("曾经失去的东西的总开关。关闭后停止随行、祈祷、协同与槽位效果。",
                            "Allow What Was Once Lost to summon Lily.")
                            .define("keepsakeFollow", true);
            purificationEyeEnabled =
                    builder.comment("允许投掷求净之眼。",
                            "Allow throwing the Eye of Purification.")
                            .define("purificationEyeEnabled", true);
            purificationEyeCraftingEnabled =
                    builder.comment("开启求净之眼的内置配方，仍需达到满级。",
                            "Enable the built-in recipe. Maximum purification is still required.")
                            .define("purificationEyeCraftingEnabled", true);
            purificationEyeCooldownTicks =
                    builder.comment("求净之眼投掷成功后的冷却（刻）。0 无冷却。",
                            "Ticks after a successful throw. Zero disables the cooldown.")
                            .defineInRange("purificationEyeCooldownTicks", 0, 0, 72000);
            purificationEyeRadius =
                    builder.comment("求净之眼搜索半径（区块）。实际至少 625，同心环布局遍历所有候选点。",
                            "Placement search radius, minimum effective 625 chunks. Concentric rings search all candidates.")
                            .defineInRange("purificationEyeRadius", 625, 1, 1024);
            whiteWitchRelicsEnabled =
                    builder.comment("白巫女遗物装备效果总开关，包含曾经失去的东西。",
                            "Master switch for White Witch Relic equipment effects.")
                            .define("enabled", true);
            allowDuplicateWhiteWitchRelics =
                    builder.comment("是否允许佩戴重复的白巫女遗物。曾经失去的东西始终只能佩戴一件。")
                            .define("allowDuplicates", false);
            whiteWitchRelicEffectScale =
                    builder.comment("遗物伤害、治疗、经验及最大生命加成的全局倍率，不改变保命冷却。")
                            .defineInRange("globalEffectScale", 1.0D, 0.0D, 100.0D);
            whiteWitchRelicCooldownScale =
                    builder.comment("雕像和耳环保命冷却的全局倍率。结果四舍五入，至少 1 刻。")
                            .defineInRange("globalCooldownScale", 1.0D, 0.01D, 100.0D);
            builder.pop();

            builder.comment("独立饰品数值，1.0 表示 100%，20 刻等于 1 秒。修改后重启。").push("individual");
            shiningGuardianHealthBonus =
                    builder.comment("闪耀的守护宝具的最大生命加成比例，1.0 表示增加 100%。")
                            .defineInRange(
                                    "shining_guardian_treasure.maxHealthBonus", 1.0D, 0.0D, 10.0D);
            relicFingerDamage =
                    builder.comment("秽鬼之指的伤害加成比例。")
                            .defineInRange("blighted_finger.damageBonus", 0.25D, 0.0D, 10.0D);
            relicTiredHeartDamage =
                    builder.comment("疲惫的心在水下或淋雨时的伤害加成，0.45 表示提高 45%，0 禁用。")
                            .defineInRange("tired_heart.damageBonus", 0.45D, 0.0D, 10.0D);
            relicClawDamage =
                    builder.comment("龙爪的投射物伤害加成比例。")
                            .defineInRange(
                                    "ancient_dragon_claw.projectileDamageBonus", 1.35D, 0.0D, 20.0D);
            relicNecklaceHealing =
                    builder.comment("项链在击杀敌怪时恢复的已损失生命比例，叠加后最高 100%。")
                            .defineInRange(
                                    "weathered_warrior_necklace.missingHealthHealingRatio",
                                    0.35D,
                                    0.0D,
                                    1.0D);
            relicRibbonExperience =
                    builder.comment("血染的丝带的额外经验比例。")
                            .defineInRange(
                                    "bloodstained_ribbon.experienceBonus", 0.25D, 0.0D, 20.0D);
            relicRosaryHealth =
                    builder.comment("念珠的最大生命加成比例。")
                            .defineInRange(
                                    "soiled_silver_rosary.maxHealthBonus", 0.05D, 0.0D, 10.0D);
            relicBadgeHealth =
                    builder.comment("徽章的最大生命加成比例。")
                            .defineInRange("kings_shield_badge.maxHealthBonus", 0.25D, 0.0D, 10.0D);
            lilyCriticalPerType =
                    builder.comment("莉莉手记每记录一种亡灵增加的暴击率，0.03 表示增加 3 个百分点。")
                            .defineInRange(
                                    "lily_diary.criticalChancePerUndeadType", 0.03D, 0.0D, 1.0D);
            lilyLuckPerType =
                    builder.comment("莉莉手记每记录一种亡灵增加的幸运值。")
                            .defineInRange("lily_diary.luckPerUndeadType", 0.5D, 0.0D, 100.0D);
            statueCooldown =
                    builder.comment("雕像的基础保命冷却（刻）。")
                            .defineInRange("white_priestess_statue.cooldownTicks", 2400, 1, 720000);
            earringsCooldown =
                    builder.comment("耳环的基础保命冷却（刻）。")
                            .defineInRange(
                                    "white_priestess_earrings.cooldownTicks", 12000, 1, 720000);
            statueRescueHealth =
                    builder.comment("雕像保命后的生命值，实际至少 0.1 且不超过最大生命值。")
                            .defineInRange("statue.RescueHealth", 1.0D, 0.0D, 2048.0D);
            statueRegenerationTicks =
                    builder.comment("雕像保命后生命恢复持续时间（刻）。")
                            .defineInRange("statue.RegenerationTicks", 900, 0, 720000);
            statueRegenerationAmplifier =
                    builder.comment("雕像保命后生命恢复放大器。0 表示 I 级。")
                            .defineInRange("statue.RegenerationAmplifier", 1, 0, 255);
            statueAbsorptionTicks =
                    builder.comment("雕像保命后伤害吸收持续时间（刻）。")
                            .defineInRange("statue.AbsorptionTicks", 100, 0, 720000);
            statueAbsorptionAmplifier =
                    builder.comment("雕像保命后伤害吸收放大器。0 表示 I 级。")
                            .defineInRange("statue.AbsorptionAmplifier", 1, 0, 255);
            statueFireResistanceTicks =
                    builder.comment("雕像保命后抗火持续时间（刻）。")
                            .defineInRange("statue.FireResistanceTicks", 800, 0, 720000);
            earringsRescueHealth =
                    builder.comment("耳环保命后的生命值，实际至少 0.1 且不超过最大生命值。")
                            .defineInRange("earrings.RescueHealth", 1.0D, 0.0D, 2048.0D);
            earringsRegenerationTicks =
                    builder.comment("耳环保命后生命恢复持续时间（刻）。")
                            .defineInRange("earrings.RegenerationTicks", 900, 0, 720000);
            earringsRegenerationAmplifier =
                    builder.comment("耳环保命后生命恢复放大器。0 表示 I 级。")
                            .defineInRange("earrings.RegenerationAmplifier", 1, 0, 255);
            earringsAbsorptionTicks =
                    builder.comment("耳环保命后伤害吸收持续时间（刻）。")
                            .defineInRange("earrings.AbsorptionTicks", 100, 0, 720000);
            earringsAbsorptionAmplifier =
                    builder.comment("耳环保命后伤害吸收放大器。0 表示 I 级。")
                            .defineInRange("earrings.AbsorptionAmplifier", 1, 0, 255);
            earringsFireResistanceTicks =
                    builder.comment("耳环保命后抗火持续时间（刻）。")
                            .defineInRange("earrings.FireResistanceTicks", 800, 0, 720000);
            builder.pop();
        }
    }
}
