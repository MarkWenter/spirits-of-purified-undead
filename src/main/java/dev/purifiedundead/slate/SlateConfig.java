package dev.purifiedundead.slate;

import net.minecraftforge.common.ForgeConfigSpec;

/** Slate loot and memory settings. The guardian treasure now belongs to accessories. */
public final class SlateConfig {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.DoubleValue chestChance,
            grothDamage,
            sprintDamage,
            speedStepDamage,
            swimBonus,
            orbChance,
            orbDamage,
            statusChance,
            ferinBonus,
            healthBonus;
    public static final ForgeConfigSpec.IntValue statusTicks,
            sistersTicks,
            sistersCooldown,
            revision;

    static {
        var b = new ForgeConfigSpec.Builder();
        b.comment(
                        "石板与追忆。20 刻等于 1 秒，比例 1.0 表示 100%。修改后建议两端同步重启。闪耀的守护宝具已移至 accessories 的 individual.shining_guardian_treasure.maxHealthBonus。",
                        "Foundry recipes are in purified_undead-foundry.json. Reload that file with /purifiedundead config reload foundry. Restart for TOML changes.")
                .push("slate");
        chestChance =
                b.comment("主世界和下界符合条件的宝箱抽中解语密文残片的概率。",
                        "Cipher fragments: chance per Overworld/Nether treasure chest, 1-5 fragments.")
                        .defineInRange("cipherChestChance", .25, 0, 1);
        grothDamage =
                b.comment("格洛特跳劈溅射的伤害比例，半径 1.5 格。",
                        "Plunging splash damage fraction; radius 1.5 blocks.")
                        .defineInRange("grothSplashDamage", .5, 0, 10);
        sprintDamage =
                b.comment("尤里乌斯疾跑时的伤害加成比例。")
                        .defineInRange("juliusSprintDamage", .2, 0, 10);
        speedStepDamage =
                b.comment("排除原版疾跑加速后，移速每高于基础值 10% 增加的伤害比例。",
                        "Extra damage fraction per +10% movement speed above the player's base attribute.")
                        .defineInRange("juliusDamagePerSpeedStep", .05, 0, 10);
        swimBonus =
                b.comment("伊莱恩追忆增加的游泳速度比例。")
                        .defineInRange("eleineSwimBonus", .5, 0, 10);
        orbChance =
                b.comment("伊莱恩追忆生效时的魔弹触发概率，替代饰品的基础概率。")
                        .defineInRange("eleineOrbChance", 1.0, 0, 1);
        orbDamage =
                b.comment("伊莱恩追忆生效时的魔弹伤害比例，替代饰品的基础比例。")
                        .defineInRange("eleineOrbDamageFraction", .9, 0, 10);
        statusChance =
                b.comment("海尼尔的凋零、中毒、着火和冰冻各自独立判定的概率。",
                        "Independent roll for EACH of wither, poison, fire, freezing.")
                        .defineInRange("hoenirStatusChance", .25, 0, 1);
        statusTicks =
                b.comment("海尼尔附加异常的持续时间（刻）。",
                        "20 ticks = one second. Wither and poison use amplifier 0 (level I).")
                        .defineInRange("hoenirStatusTicks", 100, 1, 12000);
        sistersTicks =
                b.comment("西丽亚与西丽德低生命增益的持续时间（刻）。")
                        .defineInRange("sistersBuffTicks", 1000, 1, 72000);
        sistersCooldown =
                b.comment("西丽亚与西丽德低生命增益的冷却（刻）。")
                        .defineInRange("sistersCooldownTicks", 3600, 1, 72000);
        revision =
                b.comment("程序维护的迁移标记。使用新版配置并希望保留 0.5 的费林加成时填 1。",
                        "Internal default migration revision.")
                        .defineInRange("revision", 0, 0, 100);
        ferinBonus =
                b.comment("费林各段追忆伤害的额外比例。1.5 表示增加 150%，即总倍率 2.5。")
                        .defineInRange("ferinStageDamageBonus", 1.5, 0, 10);
        healthBonus =
                dev.purifiedundead.config.PurifiedUndeadConfig.VALUES.shiningGuardianHealthBonus;
        b.pop();
        SPEC = b.build();
    }

    public static <T> T get(ForgeConfigSpec.ConfigValue<T> value) {
        return dev.purifiedundead.config.PurifiedUndeadConfig.get(value);
    }

    public static void migrate() {
        if (get(revision) < 1) {
            if (get(ferinBonus) == .5D) ferinBonus.set(1.5D);
            revision.set(1);
            SPEC.save();
        }
    }

    private SlateConfig() {}
}
