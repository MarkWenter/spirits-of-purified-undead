package dev.purifiedundead.config;

import net.minecraftforge.common.ForgeConfigSpec;

/** Server-authoritative common configuration. Defaults preserve the confirmed first-release rules. */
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
        NOCTURNE_INTERVAL = accessories.comment("Ticks between maid attribute snapshots.")
                .defineInRange("sampleTicks", 40, 10, 1200);
        NOCTURNE_MAID_DAMAGE = accessories.comment("Experimental: adds the live maid as direct damage source. Maid mods may duplicate callbacks, damage or kill credit.")
                .define("maidDamage", false);
        accessories.pop();
        ForgeConfigSpec.Builder client = new ForgeConfigSpec.Builder();
        client.push("knightNocturne");
        SHOW_ECHO = client.comment("Show bound maid apparitions during Ferin assists. The key binding changes this setting.")
                .define("showEcho", true);
        ECHO_SPECIAL_ANIMATIONS = client.comment("Allow registered skeleton-specific poses for the apparition.")
                .define("specialAnimations", true);
        ECHO_SCALE = client.defineInRange("echoScale", 0.85D, 0.25D, 2.0D);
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

        private Values(ForgeConfigSpec.Builder common, ForgeConfigSpec.Builder accessories) {
            var builder = common;
            balanceRevision = builder.defineInRange("balanceRevision", 0, 0, 100);
            builder.comment("契约、饰品槽与材料掉落；槽位数量修改后重启游戏／服务器。").push("contract");
            warriorSlots =
                    builder.comment(
                                    "Undead Warrior slots granted by an equipped contract. Restart required.")
                            .defineInRange("warriorSlots", 8, 0, 64);
            whiteWitchRelicSlots =
                    builder.comment("White Witch Relic slots. Restart required.")
                            .defineInRange("whiteWitchRelicSlots", 3, 0, 16);
            fragmentDropChance =
                    builder.defineInRange("blightFragmentDropChance", 0.35D, 0.0D, 1.0D);
            autoDetectModdedUndeadDrops =
                    builder.comment(
                                    "Allow modded hostile mobs declared undead by their mod to drop fragments. Explicit source/exclusion entity tags remain available.")
                            .define("autoDetectModdedUndeadDrops", true);
            transformationDurationTicks =
                    builder.comment("Blighted Transformation duration. 20 ticks = one second.")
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
            ulvMinimumSleepTicks = builder.defineInRange("ulvMinimumSleepTicks", 100, 1, 12000);
            builder.pop();

            builder = accessories;
            builder.comment("护身符等级与成长；怨念污秽消耗数量同时决定纯净结晶产量。").push("talisman");
            talismanMaxLevel = builder.defineInRange("maxLevel", 15, 0, 100);
            spiritsPerTalismanLevel = builder.defineInRange("blightedSpiritsPerLevel", 4, 1, 64);
            talismanBaseIncomingMultiplier =
                    builder.defineInRange("baseIncomingDamageMultiplier", 1.20D, 0.0D, 10.0D);
            talismanReductionPerLevel =
                    builder.defineInRange("damageMultiplierReductionPerLevel", 0.04D, 0.0D, 1.0D);
            ferinFourthStageLevel = builder.defineInRange("ferinFourthStageLevel", 5, 0, 100);
            ferinFifthStageLevel = builder.defineInRange("ferinFifthStageLevel", 10, 0, 100);
            builder.pop();

            builder.comment("费林：近战、吸血与协同攻击；数组须恰好五项。").push("ferin");
            ferinUnreversedMeleeMultiplier =
                    builder.defineInRange("unreversedMeleeMultiplier", 0.70D, 0.0D, 10.0D);
            ferinReversedMeleeMultiplier =
                    builder.defineInRange("reversedMeleeMultiplier", 1.30D, 0.0D, 10.0D);
            ferinLifestealRatio = builder.defineInRange("lifestealRatio", 0.20D, 0.0D, 10.0D);
            ferinStageDamageMultipliers =
                    builder.comment("Exactly five stage multipliers.")
                            .defineList(
                                    "stageDamageMultipliers",
                                    java.util.List.of(0.75D, 0.75D, 0.65D, 0.65D, 1.25D),
                                    value ->
                                            value instanceof Double number
                                                    && number >= 0.0D
                                                    && number <= 20.0D);
            ferinSummonCooldownTicks = builder.defineInRange("summonCooldownTicks", 40, 0, 12000);
            ferinFlightMinimumSpeed =
                    builder.comment("Cooperative slash minimum blocks per tick.")
                            .defineInRange("flightMinimumSpeed", 1.0D, .25D, 64.0D);
            ferinFlightArrivalTicks =
                    builder.comment(
                                    "Maximum nominal arrival ticks (0 means next tick); same for all five stages. Moving targets are not guaranteed hits.")
                            .defineInRange("flightArrivalTicks", 60, 0, 60);
            ferinFlightTurnDegrees =
                    builder.comment("Maximum homing turn per tick; 0 disables homing.")
                            .defineInRange("flightTurnDegrees", 6.0D, 0.0D, 30.0D);
            ferinComboLockTicks = builder.defineInRange("comboLockTicks", 10, 0, 12000);
            ferinComboWindowTicks = builder.defineInRange("comboWindowTicks", 24, 1, 12000);
            ferinFinalActionDurationTicks =
                    builder.defineInRange("finalActionDurationTicks", 16, 0, 12000);
            ferinExitDurationTicks = builder.defineInRange("exitDurationTicks", 4, 0, 12000);
            builder.pop();

            builder.comment("格洛特：减伤、暴击与眩晕。").push("groth");
            grothUnreversedDamageMultiplier =
                    builder.defineInRange("unreversedIncomingDamageMultiplier", 1.20D, 0.0D, 10.0D);
            grothGroundDamageMultiplier =
                    builder.defineInRange(
                            "reversedGroundIncomingDamageMultiplier", 0.80D, 0.0D, 10.0D);
            grothMiningSpeedMultiplier =
                    builder.defineInRange("unreversedMiningSpeedMultiplier", 0.90D, 0.0D, 10.0D);
            grothCriticalDamageBonus =
                    builder.defineInRange("criticalDamageBonus", 0.50D, 0.0D, 20.0D);
            grothStunDurationTicks = builder.defineInRange("stunDurationTicks", 60, 1, 12000);
            grothStunCooldownTicks = builder.defineInRange("stunCooldownTicks", 200, 0, 72000);
            builder.pop();

            builder.comment("尤里乌斯：近战惩罚、攻击距离与冲刺。").push("julius");
            juliusMeleeDamagePenalty =
                    builder.defineInRange("unreversedFinalMeleeDamagePenalty", 1.0D, 0.0D, 100.0D);
            juliusReachPenalty = builder.defineInRange("unreversedReachPenalty", 1.0D, 0.0D, 16.0D);
            juliusReachBonus = builder.defineInRange("reversedReachBonus", 1.0D, 0.0D, 16.0D);
            juliusSprintPenaltyMultiplier =
                    builder.defineInRange("unreversedSprintMultiplier", 0.80D, 0.0D, 10.0D);
            juliusSprintBonusMultiplier =
                    builder.defineInRange("reversedSprintMultiplier", 1.20D, 0.0D, 10.0D);
            builder.pop();

            builder.comment("西丽亚与西丽德：护甲和移动。移动参数建议客户端和服务端同步配置后重启。").push("guardians");
            guardianArmorFlatChange = builder.defineInRange("armorFlatChange", 5.0D, 0.0D, 1024.0D);
            guardianArmorScale =
                    builder.defineInRange("armorAndToughnessScale", 0.10D, 0.0D, 10.0D);
            guardianDoubleJumpVelocity =
                    builder.defineInRange("doubleJumpVelocity", 0.52D, 0.0D, 10.0D);
            guardianAirDashSpeed = builder.defineInRange("airDashSpeed", 1.15D, 0.0D, 10.0D);
            builder.pop();

            builder.comment("狼：攻击速度与连击。").push("ulv");
            ulvAttackSpeedPenaltyMultiplier =
                    builder.defineInRange("unreversedAttackSpeedMultiplier", 0.80D, 0.0D, 10.0D);
            ulvAttackSpeedBonusMultiplier =
                    builder.defineInRange("reversedAttackSpeedMultiplier", 1.20D, 0.0D, 10.0D);
            ulvBacklashMaxHealthRatio =
                    builder.defineInRange("backlashMaxHealthRatio", 0.05D, 0.0D, 10.0D);
            ulvFollowUpDamageRatio =
                    builder.defineInRange("followUpDamageRatio", 0.50D, 0.0D, 20.0D);
            ulvMaxLayers = builder.defineInRange("maxComboLayers", 5, 1, 100);
            ulvComboWindowTicks = builder.defineInRange("comboWindowTicks", 100, 1, 72000);
            ulvBonusPerLayer = builder.defineInRange("damageBonusPerLayer", 0.10D, 0.0D, 10.0D);
            builder.pop();

            builder.comment("伊莱恩：魔法、游泳与魔弹。").push("eleine");
            eleineMagicMultiplier =
                    builder.defineInRange("magicDamageMultiplier", 1.30D, 0.0D, 10.0D);
            eleineSwimSpeedMultiplier =
                    builder.defineInRange("unreversedSwimSpeedMultiplier", 0.65D, 0.0D, 10.0D);
            eleineOrbChance = builder.defineInRange("orbChance", 0.30D, 0.0D, 1.0D);
            eleineOrbDamageRatio = builder.defineInRange("orbDamageRatio", 0.45D, 0.0D, 20.0D);
            eleineWaterBreathingTicks = builder.defineInRange("waterBreathingTicks", 200, 1, 72000);
            eleineDrownedKillsRequired = builder.defineInRange("drownedKillsRequired", 3, 1, 1000);
            builder.pop();

            builder.comment("海尼尔：状态、回复与标记。").push("hoenir");
            hoenirNegativeEffectsRequired =
                    builder.defineInRange("negativeEffectsRequired", 3, 1, 255);
            hoenirMarkDurationTicks = builder.defineInRange("markDurationTicks", 200, 1, 72000);
            hoenirRegenerationRatio =
                    builder.defineInRange(
                            "regenerationMaxHealthRatioPerSecond", 0.05D, 0.0D, 10.0D);
            hoenirFerinMarkMultiplier =
                    builder.defineInRange("ferinMarkedDamageMultiplier", 1.50D, 0.0D, 20.0D);
            hoenirHarmfulDurationMultiplier =
                    builder.defineInRange("reversedHarmfulDurationMultiplier", 0.50D, 0.0D, 10.0D);
            hoenirUnreversedAmplifierIncrease =
                    builder.defineInRange("unreversedAmplifierIncrease", 1, 0, 255);
            builder.pop();

            builder.comment("法腾：击退、异常状态与掉落。").push("faden");
            fadenKnockbackResistancePenalty =
                    builder.defineInRange("knockbackResistancePenalty", 0.15D, 0.0D, 1.0D);
            fadenPoisonChance = builder.defineInRange("poisonChance", 0.20D, 0.0D, 1.0D);
            fadenPoisonDurationTicks = builder.defineInRange("poisonDurationTicks", 400, 1, 72000);
            fadenPoisonAmplifier = builder.defineInRange("poisonAmplifier", 0, 0, 255);
            fadenFortuneLootingBonus = builder.defineInRange("fortuneAndLootingBonus", 1, 0, 255);
            builder.pop();

            builder = common;
            builder.comment("可选模组兼容；关闭不会卸载任何模组。").push("compatibility");
            guardianMalumSoulHarvest =
                    builder.comment(
                                    "Let Blighted Guardian qualify for native Malum soul drops even when a modpack clears the harvesting tag. Malum drop restrictions still apply.")
                            .define("guardianMalumSoulHarvest", true);
            builder.pop();

            builder = accessories;
            builder.comment("白巫女遗物：重复佩戴、效果倍率和冷却。").push("whiteWitchRelics");
            keepsakeFollow = builder.comment("Allow What Was Once Lost to summon Lily.").define("keepsakeFollow", true);
            purificationEyeEnabled = builder.comment("Allow throwing the Eye of Purification.")
                    .define("purificationEyeEnabled", true);
            purificationEyeCraftingEnabled = builder.comment("Enable the built-in recipe. Maximum purification is still required.")
                    .define("purificationEyeCraftingEnabled", true);
            purificationEyeCooldownTicks = builder.comment("Ticks after a successful throw. Zero disables the cooldown.")
                    .defineInRange("purificationEyeCooldownTicks", 0, 0, 72000);
            purificationEyeRadius = builder.comment("Placement search radius, minimum effective 625 chunks. Concentric rings search all candidates.").defineInRange("purificationEyeRadius", 625, 1, 1024);
            whiteWitchRelicsEnabled =
                    builder.comment("Master switch for White Witch Relic equipment effects.")
                            .define("enabled", true);
            allowDuplicateWhiteWitchRelics = builder.define("allowDuplicates", false);
            whiteWitchRelicEffectScale =
                    builder.defineInRange("globalEffectScale", 1.0D, 0.0D, 100.0D);
            whiteWitchRelicCooldownScale =
                    builder.defineInRange("globalCooldownScale", 1.0D, 0.01D, 100.0D);
            builder.pop();

            builder.comment("独立饰品数值；比例以 1.0 表示 100%，时间单位为游戏刻。修改后重启。 ").push("individual");
            shiningGuardianHealthBonus =
                    builder.defineInRange(
                            "shining_guardian_treasure.maxHealthBonus", 1.0D, 0.0D, 10.0D);
            relicFingerDamage =
                    builder.defineInRange("blighted_finger.damageBonus", 0.25D, 0.0D, 10.0D);
            relicTiredHeartDamage =
                    builder.comment("疲惫的心：水下或淋雨时的伤害加成，0.45 表示提高 45%，0 禁用。")
                            .defineInRange("tired_heart.damageBonus", 0.45D, 0.0D, 10.0D);
            relicClawDamage =
                    builder.defineInRange(
                            "ancient_dragon_claw.projectileDamageBonus", 1.35D, 0.0D, 20.0D);
            relicNecklaceHealing =
                    builder.defineInRange(
                            "weathered_warrior_necklace.missingHealthHealingRatio",
                            0.35D,
                            0.0D,
                            1.0D);
            relicRibbonExperience =
                    builder.defineInRange(
                            "bloodstained_ribbon.experienceBonus", 0.25D, 0.0D, 20.0D);
            relicRosaryHealth =
                    builder.defineInRange(
                            "soiled_silver_rosary.maxHealthBonus", 0.05D, 0.0D, 10.0D);
            relicBadgeHealth =
                    builder.defineInRange("kings_shield_badge.maxHealthBonus", 0.25D, 0.0D, 10.0D);
            lilyCriticalPerType =
                    builder.defineInRange(
                            "lily_diary.criticalChancePerUndeadType", 0.03D, 0.0D, 1.0D);
            lilyLuckPerType =
                    builder.defineInRange("lily_diary.luckPerUndeadType", 0.5D, 0.0D, 100.0D);
            statueCooldown =
                    builder.defineInRange("white_priestess_statue.cooldownTicks", 2400, 1, 720000);
            earringsCooldown =
                    builder.defineInRange(
                            "white_priestess_earrings.cooldownTicks", 12000, 1, 720000);
            statueRescueHealth = builder.defineInRange("statue.RescueHealth", 1.0D, 0.0D, 2048.0D);
            statueRegenerationTicks =
                    builder.defineInRange("statue.RegenerationTicks", 900, 0, 720000);
            statueRegenerationAmplifier =
                    builder.defineInRange("statue.RegenerationAmplifier", 1, 0, 255);
            statueAbsorptionTicks = builder.defineInRange("statue.AbsorptionTicks", 100, 0, 720000);
            statueAbsorptionAmplifier =
                    builder.defineInRange("statue.AbsorptionAmplifier", 1, 0, 255);
            statueFireResistanceTicks =
                    builder.defineInRange("statue.FireResistanceTicks", 800, 0, 720000);
            earringsRescueHealth =
                    builder.defineInRange("earrings.RescueHealth", 1.0D, 0.0D, 2048.0D);
            earringsRegenerationTicks =
                    builder.defineInRange("earrings.RegenerationTicks", 900, 0, 720000);
            earringsRegenerationAmplifier =
                    builder.defineInRange("earrings.RegenerationAmplifier", 1, 0, 255);
            earringsAbsorptionTicks =
                    builder.defineInRange("earrings.AbsorptionTicks", 100, 0, 720000);
            earringsAbsorptionAmplifier =
                    builder.defineInRange("earrings.AbsorptionAmplifier", 1, 0, 255);
            earringsFireResistanceTicks =
                    builder.defineInRange("earrings.FireResistanceTicks", 800, 0, 720000);
            builder.pop();
        }
    }
}
