# 涤净亡魂配置索引 · 1.3.2-respite.6

适用于 Forge 1.20.1 和 NeoForge 1.21.1。所有路径均相对游戏或服务端的 `config/`。先看[修改步骤与指令](COMMANDS_AND_CONFIG.md)。

五份 TOML 共 162 键，七份武装属性文件共 170 键，另有一份[秽鬼生物属性文件](BLIGHTED_MOB_CONFIG.md)（Forge 38 键、NeoForge 40 键）和两份独立 JSON。表中使用新实例启动完成后的默认值，已迁移的旧存档可以不同。20 游戏刻通常为 1 秒，概率 0.2 表示 20%。`倍率` 1.2 表示乘以 1.2，`加成` 0.2 表示增加 20%。

## 常用位置

| 想改的内容 | 文件与设置 |
| --- | --- |
| 秽鬼生物生命与伤害 | [秽鬼生物配置表](BLIGHTED_MOB_CONFIG.md)中的 `blighted_warden.maxHealth` 默认 2000，王城骑士沿用独立配置 |
| 莉莉随行和满槽外观 | `accessories.toml` 的 `whiteWitchRelics.keepsakeFollow` 和 `lostKeepsake.fullBlight` |
| 祈祷次数和恢复间隔 | `accessories.toml` 的 `lostKeepsake.prayerCapacity` 和 `lostKeepsake.prayerInterval` |
| 骑士寂夜的虚影和伤害来源 | 显示读 `client.toml`，采样和伤害归属读 `accessories.toml` 的 `knightNocturne` |
| 追忆和基础饰品 | 追忆读 `slate.toml`，基础饰品读 `accessories.toml`。伊莱恩追忆的魔弹概率和伤害比例替代基础值 |
| 污秽森林分布、浅水、树木、自然刷新、局部雨与光影 | [森林设置和 KubeJS 示例](#purified_undead-foresttoml) |
| 防止雨中转化和修改铸造配方 | 见文末两份 JSON。雨免疫重启生效，铸造可单独重载 |

上表省略文件名前缀 `purified_undead-`。查询时用表中完整键名，区分大小写。`balanceRevision` 和 `slate.revision` 的声明初值为 0，首次启动迁移后分别为 2 和 1。

## purified_undead-forest.toml

休憩更新开发版新增。首次启动后生成，建议停服再编辑。服务端负责地形、刷新与局部雨，客户端决定光影适配。改动覆盖率或地形参数只影响新生成的区块，已加载过的地形会保留，边界可能出现接缝。

| 键 | 默认值 | 允许范围 | 用途 |
| --- | --- | --- | --- |
| `worldgen.enabled` | `true` | 布尔 | 重启后决定是否在主世界自动加入污秽森林。不会移除已生成群系 |
| `worldgen.coverage` | `800` | 0–10000 | 可选气候区域的目标万分比。默认约 8%，整张地图的实际占比取决于种子和其他群系。0 关闭自动分布，重启生效 |
| `worldgen.shallowWaterPercent` | `27` | 0–65 | 控制浅水斑块的目标比例。地表无法蓄水时保留干地，0 停止主动造水 |
| `worldgen.treeAttempts` | `6` | 0–20 | 每区块最多尝试的树木数量。林窗、地面和树冠碰撞都会减少成树数 |
| `worldgen.plantAttempts` | `45` | 0–128 | 每区块尝试种植污秽草、高草和蘑菇的次数 |
| `worldgen.lanternOneIn` | `64` | 0–4096 | 自然树与树苗按 1/N 尝试悬挂灯笼，0 禁用 |
| `variantSpawns` | `true` | 布尔 | 控制森林变体、秽鬼菇和秽鬼树精的自然刷新，重启生效。关闭后仍阻止原版自然刷新，保留第三方生物 |
| `rainDefault` | `true` | 布尔 | 未被存档指令覆盖时，森林是否持续降下污秽之雨 |
| `shaderRain` | `true` | 布尔 | 客户端在检测到光影包时使用顶点染色兼容路径。光影包仍可改变降水、雾和水色 |

### KubeJS 服务端脚本

下面的只读示例可放在 `kubejs/server_scripts/blighted_forest.js`。需要 KubeJS 的仅是脚本示例，模组本身可以独立生成群系。

```js
ServerEvents.loaded(event => {
  const api = Java.loadClass('dev.purifiedundead.api.PurifiedUndeadScripts')
  const level = event.server.overworld()
  console.info('森林覆盖率（万分比） ' + api.forestSettings().get('coverage'))
  console.info('林内常雨 ' + api.forestRainEnabled(level))
  console.info('牛的变体 ' + api.forestVariant('minecraft:cow'))
  console.info('可尝试刷新 ' + api.forestCanSpawn('minecraft:cow'))
})
```

- `forestSettings()` 返回只读设置，使用表中的短键名，省略 `worldgen.` 前缀及客户端的 `shaderRain`。`forestVariant(id)` 返回映射后的注册名，无映射则为空字符串。`forestCanSpawn(id)` 检查映射和总开关。实际刷新仍取决于刷怪表、地面、亮度等条件。
- 在服务端线程使用主世界 `level` 和已加载方块坐标 `pos`。`isBlightedForest(level, pos)` 查指定方块的群系，`forestRainAt(level, pos)` 查该列地表的局部雨源，`blightedRainAt(level, pos)` 合并局部雨与全局污秽之雨，`exposedToBlightedRain(level, pos)` 再检查遮挡。`rainActive(level)` 只查全局事件。
- `setForestRainEnabled(level, false)` 关闭该存档的常雨，传 `true` 开启。`resetForestRain(level)` 清除覆盖，重新跟随 `rainDefault`。这两个写操作会同步给主世界玩家。需要保留管理员设置时，避免在每次开服时强制写入。

## purified_undead-common.toml

| 键 | 默认值 | 允许范围 | 用途 |
| --- | --- | --- | --- |
| `balanceRevision` | `2` | 0–100 | 旧碎片掉率迁移标记，由程序维护。已按当前版本配置时用 2，避免把 0.125 或 0.25 当成旧默认。 |
| `contract.warriorSlots` | `8` | 0–64 | 契约提供的战士槽数量，修改后重启。 |
| `contract.whiteWitchRelicSlots` | `3` | 0–16 | 契约提供的白巫女遗物槽数量，修改后重启。 |
| `contract.blightFragmentDropChance` | `0.35` | 0.0–1.0 | 符合掉落条件时的污秽碎片概率。0.35 表示 35%。 |
| `contract.autoDetectModdedUndeadDrops` | `true` | 布尔 | 自动识别模组声明的亡灵敌怪掉落。显式来源和排除标签仍可用。 |
| `contract.transformationDurationTicks` | `12000` | 20–720000 | 秽鬼化持续时间，20 刻等于 1 秒。 |
| `acquisition.contractEnabled` | `true` | 布尔 | 契约自然获取路线。false时仍允许指令／API明确授予，且已有待补发奖励仍可领取。 |
| `acquisition.ferinEnabled` | `true` | 布尔 | 费林自然获取路线。false时仍允许指令／API明确授予，且已有待补发奖励仍可领取。 |
| `acquisition.grothEnabled` | `true` | 布尔 | 格洛特自然获取路线。false时仍允许指令／API明确授予，且已有待补发奖励仍可领取。 |
| `acquisition.juliusEnabled` | `true` | 布尔 | 尤里乌斯自然获取路线。false时仍允许指令／API明确授予，且已有待补发奖励仍可领取。 |
| `acquisition.guardiansEnabled` | `true` | 布尔 | 西丽亚与西丽德自然获取路线。false时仍允许指令／API明确授予，且已有待补发奖励仍可领取。 |
| `acquisition.ulvEnabled` | `true` | 布尔 | 狼自然获取路线。false时仍允许指令／API明确授予，且已有待补发奖励仍可领取。 |
| `acquisition.eleineEnabled` | `true` | 布尔 | 伊莱恩自然获取路线。false时仍允许指令／API明确授予，且已有待补发奖励仍可领取。 |
| `acquisition.hoenirEnabled` | `true` | 布尔 | 海尼尔自然获取路线。false时仍允许指令／API明确授予，且已有待补发奖励仍可领取。 |
| `acquisition.fadenEnabled` | `true` | 布尔 | 法腾自然获取路线。false时仍允许指令／API明确授予，且已有待补发奖励仍可领取。 |
| `acquisition.ulvMinimumSleepTicks` | `100` | 1–12000 | 狼的仪式在正常醒来时检查睡眠计时（刻）。原版通常只累计到 100，过大会使仪式无法完成。 |
| `compatibility.guardianMalumSoulHarvest` | `true` | 布尔 | 秽鬼之守护收魂标签被清除时启用 Malum 兼容。仍受 Malum 掉落限制。 |

## purified_undead-accessories.toml

费林的 `comboLockTicks` 实际至少 9 刻，`comboWindowTicks` 取配置值、40 和实际锁定时间加 20 中的最大值。`julius.unreversedReachPenalty` 仅兼容旧文件，实际惩罚读 `unreversedFinalMeleeDamagePenalty`。

### talisman

| 键 | 默认值 | 允许范围 | 用途 |
| --- | --- | --- | --- |
| `talisman.maxLevel` | `15` | 0–100 | 护身符等级上限。改变上限也会影响满级判定。 |
| `talisman.blightedSpiritsPerLevel` | `4` | 1–64 | 每次净化消耗的怨念污秽和获得的纯净结晶数量。满级仍可净化。 |
| `talisman.baseIncomingDamageMultiplier` | `1.2` | 0.0–10.0 | 护身符零级时的承伤倍率，1.0 为原伤害。 |
| `talisman.damageMultiplierReductionPerLevel` | `0.04` | 0.0–1.0 | 每升一级从承伤倍率中减去的值。最终倍率最低为 0。 |
| `talisman.ferinFourthStageLevel` | `5` | 0–100 | 解锁第四段所需的护身符等级。超过上限时无法达到此门槛。 |
| `talisman.ferinFifthStageLevel` | `10` | 0–100 | 解锁第五段所需的护身符等级。先判断第五段，再判断第四段。 |

### ferin

| 键 | 默认值 | 允许范围 | 用途 |
| --- | --- | --- | --- |
| `ferin.unreversedMeleeMultiplier` | `0.7` | 0.0–10.0 | 未反转时的近战伤害倍率。 |
| `ferin.reversedMeleeMultiplier` | `1.3` | 0.0–10.0 | 反转后的近战伤害倍率。 |
| `ferin.lifestealRatio` | `0.2` | 0.0–10.0 | 反转后的近战吸血比例。0.2 表示 20%。 |
| `ferin.stageDamageMultipliers` | `[0.75, 0.75, 0.65, 0.65, 1.25]` | 5 个小数，各 0.0–20.0 | 按第一段到第五段顺序填写五个小数，每项为 0.0 至 20.0。整组无效时恢复默认值。 |
| `ferin.summonCooldownTicks` | `40` | 0–12000 | 每次开始一段协同时重计召唤冷却（刻），连段内仍可接续。 |
| `ferin.flightMinimumSpeed` | `1.0` | 0.25–64.0 | 协同剑气最低飞行速度（格/刻）。 |
| `ferin.flightArrivalTicks` | `60` | 0–60 | 五段协同共用的预计抵达时间上限（刻）。0 表示下一刻，不保证命中移动目标。 |
| `ferin.flightTurnDegrees` | `6.0` | 0.0–30.0 | 每刻最大追踪转角（度）。0 关闭追踪。 |
| `ferin.comboLockTicks` | `10` | 0–12000 | 两段协同之间的锁定时间（刻）。实际至少 9 刻。 |
| `ferin.comboWindowTicks` | `24` | 1–12000 | 起段到允许接续的截止时间（刻）。实际取本值、40、实际锁定时间加 20 三者中的最大值。 |
| `ferin.finalActionDurationTicks` | `16` | 0–12000 | 最后一段从开始到进入退场的时间（刻）。 |
| `ferin.exitDurationTicks` | `4` | 0–12000 | 退场持续时间（刻）。 |

### groth

| 键 | 默认值 | 允许范围 | 用途 |
| --- | --- | --- | --- |
| `groth.unreversedIncomingDamageMultiplier` | `1.2` | 0.0–10.0 | 未反转时的承伤倍率。 |
| `groth.reversedGroundIncomingDamageMultiplier` | `0.8` | 0.0–10.0 | 反转后在地面时的承伤倍率。 |
| `groth.unreversedMiningSpeedMultiplier` | `0.9` | 0.0–10.0 | 未反转时的挖掘速度倍率。 |
| `groth.criticalDamageBonus` | `0.5` | 0.0–20.0 | 反转后增加的暴击伤害属性值，0.5 表示增加 50 个百分点。 |
| `groth.stunDurationTicks` | `60` | 1–12000 | 跳劈眩晕的持续时间（刻）。 |
| `groth.stunCooldownTicks` | `200` | 0–72000 | 跳劈眩晕的冷却时间（刻）。 |

### julius

| 键 | 默认值 | 允许范围 | 用途 |
| --- | --- | --- | --- |
| `julius.unreversedFinalMeleeDamagePenalty` | `1.0` | 0.0–100.0 | 未反转时直接近战的最终伤害扣减值，单位为生命值。 |
| `julius.unreversedReachPenalty` | `1.0` | 0.0–16.0 | 旧版兼容键，现已停用。未反转惩罚请改 unreversedFinalMeleeDamagePenalty。 |
| `julius.reversedReachBonus` | `1.0` | 0.0–16.0 | 反转后增加的近战攻击距离（格）。 |
| `julius.unreversedSprintMultiplier` | `0.8` | 0.0–10.0 | 未反转时的疾跑速度倍率。 |
| `julius.reversedSprintMultiplier` | `1.2` | 0.0–10.0 | 反转后的疾跑速度倍率。 |

### guardians

| 键 | 默认值 | 允许范围 | 用途 |
| --- | --- | --- | --- |
| `guardians.armorFlatChange` | `5.0` | 0.0–1024.0 | 护甲固定变化量。未反转时扣减，反转后增加。 |
| `guardians.armorAndToughnessScale` | `0.1` | 0.0–10.0 | 护甲和盔甲韧性的比例变化量。0.1 表示降低或增加 10%。 |
| `guardians.doubleJumpVelocity` | `0.52` | 0.0–10.0 | 二段跳初始竖直速度（格/刻）。 |
| `guardians.airDashSpeed` | `1.15` | 0.0–10.0 | 空中冲刺速度（格/刻）。 |

### ulv

| 键 | 默认值 | 允许范围 | 用途 |
| --- | --- | --- | --- |
| `ulv.unreversedAttackSpeedMultiplier` | `0.8` | 0.0–10.0 | 未反转时的攻击速度倍率。 |
| `ulv.reversedAttackSpeedMultiplier` | `1.2` | 0.0–10.0 | 反转后的攻击速度倍率。 |
| `ulv.backlashMaxHealthRatio` | `0.05` | 0.0–10.0 | 反噬伤害占最大生命值的比例。 |
| `ulv.followUpDamageRatio` | `0.5` | 0.0–20.0 | 满层后的追加伤害比例。 |
| `ulv.maxComboLayers` | `5` | 1–100 | 连击层数上限，满层后的下一次有效命中触发追加伤害。 |
| `ulv.comboWindowTicks` | `100` | 1–72000 | 连击层数的有效时间（刻）。 |
| `ulv.damageBonusPerLayer` | `0.1` | 0.0–10.0 | 每个已有层数提供的伤害加成比例。 |

### eleine

| 键 | 默认值 | 允许范围 | 用途 |
| --- | --- | --- | --- |
| `eleine.magicDamageMultiplier` | `1.3` | 0.0–10.0 | 反转后的魔法伤害倍率。 |
| `eleine.unreversedSwimSpeedMultiplier` | `0.65` | 0.0–10.0 | 未反转时的游泳速度倍率。0.65 表示保留 65%。 |
| `eleine.orbChance` | `0.3` | 0.0–1.0 | 基础魔弹触发概率。追忆另读 slate.eleineOrbChance。 |
| `eleine.orbDamageRatio` | `0.45` | 0.0–20.0 | 基础魔弹的伤害比例。追忆另读 slate.eleineOrbDamageFraction。 |
| `eleine.waterBreathingTicks` | `200` | 1–72000 | 水下呼吸效果的持续时间（刻）。 |
| `eleine.drownedKillsRequired` | `3` | 1–1000 | 获取伊莱恩时，副手持未赠出的画累计击杀溺尸（含秽鬼溺尸）或秽鬼女巫的总数。 |

### hoenir

| 键 | 默认值 | 允许范围 | 用途 |
| --- | --- | --- | --- |
| `hoenir.negativeEffectsRequired` | `3` | 1–255 | 获取海尼尔时，击杀秽鬼所需的不同有害状态种数。 |
| `hoenir.markDurationTicks` | `200` | 1–72000 | 归属于佩戴者的攻击留下的标记时长（刻）。海尼尔追忆的额外异常另行判定。 |
| `hoenir.regenerationMaxHealthRatioPerSecond` | `0.05` | 0.0–10.0 | 每秒恢复的最大生命值比例。 |
| `hoenir.ferinMarkedDamageMultiplier` | `1.5` | 0.0–20.0 | 命中本人标记目标时的协同伤害倍率。 |
| `hoenir.reversedHarmfulDurationMultiplier` | `0.5` | 0.0–10.0 | 新有害状态的时长倍率。有限时长至少 1 刻，无限时长不变。 |
| `hoenir.unreversedAmplifierIncrease` | `1` | 0–255 | 未反转时新有害状态增加的等级数。 |

### faden

| 键 | 默认值 | 允许范围 | 用途 |
| --- | --- | --- | --- |
| `faden.knockbackResistancePenalty` | `0.15` | 0.0–1.0 | 未反转时扣减的击退抗性。 |
| `faden.poisonChance` | `0.2` | 0.0–1.0 | 反转后，归属于佩戴者的攻击对有效目标施毒的概率。未反转时受击诅咒也使用此值。 |
| `faden.poisonDurationTicks` | `400` | 1–72000 | 中毒持续时间（刻）。 |
| `faden.poisonAmplifier` | `0` | 0–255 | 中毒效果放大器，从 0 开始。0 表示中毒 I。 |
| `faden.fortuneAndLootingBonus` | `1` | 0–255 | 有效时运和抢夺增加的等级数。 |

### whiteWitchRelics

| 键 | 默认值 | 允许范围 | 用途 |
| --- | --- | --- | --- |
| `whiteWitchRelics.keepsakeFollow` | `true` | 布尔 | 曾经失去的东西的总开关。关闭后停止随行、祈祷、协同与槽位效果。 |
| `whiteWitchRelics.purificationEyeEnabled` | `true` | 布尔 | 允许投掷求净之眼。 |
| `whiteWitchRelics.purificationEyeCraftingEnabled` | `true` | 布尔 | 开启求净之眼的内置配方，仍需达到满级。 |
| `whiteWitchRelics.purificationEyeCooldownTicks` | `0` | 0–72000 | 求净之眼投掷成功后的冷却（刻）。0 无冷却。 |
| `whiteWitchRelics.purificationEyeRadius` | `625` | 1–1024 | 求净之眼搜索半径（区块）。实际至少 625，同心环布局遍历所有候选点。 |
| `whiteWitchRelics.enabled` | `true` | 布尔 | 白巫女遗物装备效果总开关，包含曾经失去的东西。 |
| `whiteWitchRelics.allowDuplicates` | `false` | 布尔 | 是否允许佩戴重复的白巫女遗物。曾经失去的东西始终只能佩戴一件。 |
| `whiteWitchRelics.globalEffectScale` | `1.0` | 0.0–100.0 | 遗物伤害、治疗、经验及最大生命加成的全局倍率，不改变保命冷却。 |
| `whiteWitchRelics.globalCooldownScale` | `1.0` | 0.01–100.0 | 雕像和耳环保命冷却的全局倍率。结果四舍五入，至少 1 刻。 |

### individual

| 键 | 默认值 | 允许范围 | 用途 |
| --- | --- | --- | --- |
| `individual.shining_guardian_treasure.maxHealthBonus` | `1.0` | 0.0–10.0 | 闪耀的守护宝具的最大生命加成比例，1.0 表示增加 100%。 |
| `individual.blighted_finger.damageBonus` | `0.25` | 0.0–10.0 | 秽鬼之指的伤害加成比例。 |
| `individual.tired_heart.damageBonus` | `0.45` | 0.0–10.0 | 疲惫的心在水下或淋雨时的伤害加成，0.45 表示提高 45%，0 禁用。 |
| `individual.ancient_dragon_claw.projectileDamageBonus` | `1.35` | 0.0–20.0 | 龙爪的投射物伤害加成比例。 |
| `individual.weathered_warrior_necklace.missingHealthHealingRatio` | `0.35` | 0.0–1.0 | 项链在击杀敌怪时恢复的已损失生命比例，叠加后最高 100%。 |
| `individual.bloodstained_ribbon.experienceBonus` | `0.25` | 0.0–20.0 | 血染的丝带的额外经验比例。 |
| `individual.soiled_silver_rosary.maxHealthBonus` | `0.05` | 0.0–10.0 | 念珠的最大生命加成比例。 |
| `individual.kings_shield_badge.maxHealthBonus` | `0.25` | 0.0–10.0 | 徽章的最大生命加成比例。 |
| `individual.lily_diary.criticalChancePerUndeadType` | `0.03` | 0.0–1.0 | 莉莉手记每记录一种亡灵增加的暴击率，0.03 表示增加 3 个百分点。 |
| `individual.lily_diary.luckPerUndeadType` | `0.5` | 0.0–100.0 | 莉莉手记每记录一种亡灵增加的幸运值。 |
| `individual.white_priestess_statue.cooldownTicks` | `2400` | 1–720000 | 雕像的基础保命冷却（刻）。 |
| `individual.white_priestess_earrings.cooldownTicks` | `12000` | 1–720000 | 耳环的基础保命冷却（刻）。 |
| `individual.statue.RescueHealth` | `1.0` | 0.0–2048.0 | 雕像保命后的生命值，实际至少 0.1 且不超过最大生命值。 |
| `individual.statue.RegenerationTicks` | `900` | 0–720000 | 雕像保命后生命恢复持续时间（刻）。 |
| `individual.statue.RegenerationAmplifier` | `1` | 0–255 | 雕像保命后生命恢复放大器。0 表示 I 级。 |
| `individual.statue.AbsorptionTicks` | `100` | 0–720000 | 雕像保命后伤害吸收持续时间（刻）。 |
| `individual.statue.AbsorptionAmplifier` | `1` | 0–255 | 雕像保命后伤害吸收放大器。0 表示 I 级。 |
| `individual.statue.FireResistanceTicks` | `800` | 0–720000 | 雕像保命后抗火持续时间（刻）。 |
| `individual.earrings.RescueHealth` | `1.0` | 0.0–2048.0 | 耳环保命后的生命值，实际至少 0.1 且不超过最大生命值。 |
| `individual.earrings.RegenerationTicks` | `900` | 0–720000 | 耳环保命后生命恢复持续时间（刻）。 |
| `individual.earrings.RegenerationAmplifier` | `1` | 0–255 | 耳环保命后生命恢复放大器。0 表示 I 级。 |
| `individual.earrings.AbsorptionTicks` | `100` | 0–720000 | 耳环保命后伤害吸收持续时间（刻）。 |
| `individual.earrings.AbsorptionAmplifier` | `1` | 0–255 | 耳环保命后伤害吸收放大器。0 表示 I 级。 |
| `individual.earrings.FireResistanceTicks` | `800` | 0–720000 | 耳环保命后抗火持续时间（刻）。 |

### lostKeepsake

| 键 | 默认值 | 允许范围 | 用途 |
| --- | --- | --- | --- |
| `lostKeepsake.fullBlight` | `true` | 布尔 | 十六槽全部装满后是否切换为半秽变形态。 |
| `lostKeepsake.assistEnabled` | `true` | 布尔 | 允许莉莉协同攻击。 |
| `lostKeepsake.assistDamage` | `2.0` | 0.0–100000.0 | 莉莉协同攻击的基础伤害值。 |
| `lostKeepsake.guardBonus` | `2.0` | 0.0–100000.0 | 异变的守卫增加的协同基础伤害值。 |
| `lostKeepsake.armorPierce` | `0.3` | 0.0–1.0 | 半秽变的罪犯提供的协同攻击护甲穿透比例。 |
| `lostKeepsake.stunTicks` | `60` | 0–72000 | 古老的墓穴守卫触发的协同眩晕时长，0 关闭。 |
| `lostKeepsake.bleedTicks` | `160` | 0–72000 | 守护者之长触发的协同流血时长，0 关闭。 |
| `lostKeepsake.bleedLevel` | `3` | 1–32 | 协同流血等级，从 1 开始。 |
| `lostKeepsake.armorBonus` | `5.0` | 0.0–100.0 | 无头的骑士提供的护甲值。 |
| `lostKeepsake.stepBonus` | `0.4` | 0.0–2.0 | 禁区的战士增加的跨步高度（格）。 |
| `lostKeepsake.longingTicks` | `50` | 0–72000 | 蕈与花提供遥远的思念的间隔与持续时间，0 关闭。 |
| `lostKeepsake.auraRadius` | `6` | 1–12 | 莉莉周围效果的作用半径（格）。 |
| `lostKeepsake.growthTicks` | `400` | 0–24000 | 悬崖村的少年每次额外推进幼年生物的生长时间，0 关闭。 |
| `lostKeepsake.cropAttempts` | `32` | 0–256 | 每轮尝试促进作物生长的位置数上限，0 关闭。 |
| `lostKeepsake.interceptChance` | `0.5` | 0.0–1.0 | 堕落的弓手拦截来袭投射物的概率。 |
| `lostKeepsake.executionChance` | `0.25` | 0.0–1.0 | 暗部的执行人每轮发动攻击的概率。 |
| `lostKeepsake.waveCooldown` | `20` | 1–1200 | 隐藏的实验体防御震波的冷却时间。 |
| `lostKeepsake.corrosionTicks` | `400` | 0–72000 | 腐龙的孤儿施加蚀腐的持续时间，0 关闭。 |
| `lostKeepsake.prayerInterval` | `1800` | 1–1728000 | 莉莉随行时恢复一次祈祷所需的时间。 |
| `lostKeepsake.prayerCapacity` | `3` | 0–99 | 祈祷可储存的次数上限，0 关闭普通祈祷和致死祈祷。 |
| `lostKeepsake.prayerThreshold` | `0.45` | 0.0–1.0 | 普通祈祷需要当前生命低于此比例。0.45 表示低于 45%。 |
| `lostKeepsake.prayerDuration` | `600` | 1–72000 | 祈祷授予伤害吸收和生命恢复的持续时间。 |
| `lostKeepsake.absorptionLevel` | `2` | 1–32 | 普通祈祷授予的伤害吸收等级。 |
| `lostKeepsake.regenerationLevel` | `2` | 1–32 | 普通祈祷授予的生命恢复等级。 |
| `lostKeepsake.rescueAbsorptionLevel` | `3` | 1–32 | 致死祈祷授予的伤害吸收等级。 |
| `lostKeepsake.rescueRegenerationLevel` | `1` | 1–32 | 致死祈祷授予的生命恢复等级。 |
| `lostKeepsake.shieldBonus` | `2` | 0–32 | 单眼的王之盾为两种祈祷的伤害吸收和生命恢复增加的等级数。 |
| `lostKeepsake.rescueEnabled` | `true` | 布尔 | 是否允许消耗一次祈祷抵挡致死伤害。 |

### knightNocturne

| 键 | 默认值 | 允许范围 | 用途 |
| --- | --- | --- | --- |
| `knightNocturne.sampleTicks` | `40` | 10–1200 | 骑士寂夜采样绑定女仆属性的间隔（刻）。 |
| `knightNocturne.maidDamage` | `false` | 布尔 | 实验选项。以女仆为直接伤害来源，可能重复触发联动回调、伤害或击杀归属。 |

## purified_undead-slate.toml

| 键 | 默认值 | 允许范围 | 用途 |
| --- | --- | --- | --- |
| `slate.cipherChestChance` | `0.25` | 0.0–1.0 | 主世界和下界符合条件的宝箱抽中密文碎片的概率。 |
| `slate.grothSplashDamage` | `0.5` | 0.0–10.0 | 格洛特跳劈溅射的伤害比例，半径 1.5 格。 |
| `slate.juliusSprintDamage` | `0.2` | 0.0–10.0 | 尤里乌斯疾跑时的伤害加成比例。 |
| `slate.juliusDamagePerSpeedStep` | `0.05` | 0.0–10.0 | 排除原版疾跑加速后，移速每高于基础值 10% 增加的伤害比例。 |
| `slate.eleineSwimBonus` | `0.5` | 0.0–10.0 | 伊莱恩追忆增加的游泳速度比例。 |
| `slate.eleineOrbChance` | `1.0` | 0.0–1.0 | 伊莱恩追忆生效时的魔弹触发概率，替代饰品的基础概率。 |
| `slate.eleineOrbDamageFraction` | `0.9` | 0.0–10.0 | 伊莱恩追忆生效时的魔弹伤害比例，替代饰品的基础比例。 |
| `slate.hoenirStatusChance` | `0.25` | 0.0–1.0 | 海尼尔的凋零、中毒、着火和冰冻各自独立判定的概率。 |
| `slate.hoenirStatusTicks` | `100` | 1–12000 | 海尼尔附加异常的持续时间（刻）。 |
| `slate.sistersBuffTicks` | `1000` | 1–72000 | 西丽亚与西丽德低生命增益的持续时间（刻）。 |
| `slate.sistersCooldownTicks` | `3600` | 1–72000 | 西丽亚与西丽德低生命增益的冷却（刻）。 |
| `slate.revision` | `1` | 0–100 | 程序维护的迁移标记。使用新版配置并希望保留 0.5 的费林加成时填 1。 |
| `slate.ferinStageDamageBonus` | `1.5` | 0.0–10.0 | 费林各段追忆伤害的额外比例。1.5 表示增加 150%，即总倍率 2.5。 |

## purified_undead-client.toml

| 键 | 默认值 | 允许范围 | 用途 |
| --- | --- | --- | --- |
| `knightNocturne.showEcho` | `true` | 布尔 | 显示绑定女仆虚影，可在客户端按键切换。 |
| `knightNocturne.specialAnimations` | `true` | 布尔 | 使用已注册的骨骼专用动作。 |
| `knightNocturne.echoScale` | `0.85` | 0.25–2.0 | 女仆虚影的显示比例。 |

## 武装与奥义属性

七份文件使用 UTF-8，每行一个 `键=值`。点号是键名的一部分。下方列出完整模板，`#` 行注明用途、单位和区间。旧文件未包含的新键通常回退到代码默认值，两个版本标记的例外见对应模板。

### purified_undead-breathgold.properties

息金矿、材料与装备 / Breathgold，共 27 项。

```properties
# 金矿转化所需的连续有效暴露时间，1..1200000 刻。只累计已加载期间的有效降水。
conversionTicks=200

# 材料和矿石的堆叠上限各为 1..64，工具耐久为 1..1000000。
materialStackSize=64
oreStackSize=64
toolDurability=375

# 采掘速度 0..1024，工具附魔能力 0..255，材料伤害加值 0..1024。
# 优先读取 toolEnchantability。缺少时沿用旧 enchantability，旧默认 14 按 22 处理。
miningSpeed=6
toolEnchantability=22
tierDamageBonus=2

# 下列依次为剑、斧、锄、镐、锹。damage 加到材料伤害上，范围 -2..1024，仅锹允许小数。
# attackSpeed 是相对玩家基础攻速 4 的修正值，范围 -3.99..16。
sword.damage=4
sword.attackSpeed=-2.4
axe.damage=6
axe.attackSpeed=-3.1
hoe.damage=-2
hoe.attackSpeed=-1.0
pickaxe.damage=1
pickaxe.attackSpeed=-2.8
shovel.damage=1.5
shovel.attackSpeed=-3.0

# 甲胄附魔能力 0..255，息金锭堆叠上限 1..64。
armorEnchantability=25
ingotStackSize=64

# 头盔、胸甲、护腿、靴子。每件耐久 1..1000000，防御 0..30。
helmet.durability=248
helmet.defense=2
chestplate.durability=360
chestplate.defense=6
leggings.durability=338
leggings.defense=5
boots.durability=293
boots.defense=2
```

### purified_undead-immaculate-tools.properties

无垢工具 / Immaculate tools，共 8 项。

```properties
# 工具耐久 1..1000000。相对钻石工具的额外伤害为整数 0..1024。
durability=2031
extraDamage=1

# 无垢剑封禁开关。1 启用，0 停止新增封禁，保留已生效的封禁。
# 封禁共用的持续时间 1..72000 刻。
swordSeal=1
swordSealDurationTicks=3600

# 斧每砍一块原木恢复的耐久，0..1000000，0 恢复正常损耗。
logRepair=1

# 锹挖土掉碎片、锄收获成熟作物和镐采矿产生额外掉落的概率，各为 0..1。
soilChance=0.30
cropChance=0.30
oreChance=0.30
```

### purified_undead-royal-knight.properties

王下骑士秽鬼僵尸 / Royal Knight Blighted Zombie，共 9 项。

```properties
# 最大生命 1..1024。基础攻击伤害 0..512，另算手持武器和招式倍率。
maxHealth=200
baseAttackDamage=10

# 完整攻击动作结束后的额外等待时间，1..1200 刻。
recoveryTicks=36

# 横斩、直刺、重劈的伤害倍率，各为 0..16。
sweepMultiplier=1.0
thrustMultiplier=0.85
cleaveMultiplier=1.45

# 格挡成功时副手盾牌的耐久损耗倍率，0.1..16。
shieldWearMultiplier=1.0

# 每件甲胄独立附魔概率 0..1。最少穿戴甲胄件数 2..4。
armorEnchantChance=0.25
minArmorPieces=2
```

### purified_undead-spirit-armory.properties

第二组秽鬼武器 / Petals, fusion, garden and spectral tools，共 28 项。

```properties
# 花之魔女。下列花雾的充能上限各 1..4096，边长各 1..20 格，持续各 1..7200 刻。
# 每轮凋零和中毒伤害各 0..1024。充能恢复间隔见 spirit-weapons 的 repairTicks。
flowerCharges=9
flowerSide=6
flowerTicks=100
flowerWither=6.0

# 花风毒雾。普通融合后的边长、时长、中毒和凋零伤害。
fusionSide=6
fusionTicks=400
fusionPoison=12.0
fusionWither=12.0

# 蕈与花。独立的充能上限、边长、时长、中毒和凋零伤害。
gardenCharges=9
gardenSide=9
gardenTicks=600
gardenPoison=20.0
gardenWither=20.0

# 吸取生命比例 0..1，遥远的思念持续 1..7200 刻，花雾结算间隔 1..600 刻。
gardenDrain=0.5
longingTicks=100
petalInterval=20

# 异变的守卫与暗部的执行人。耐久 1..1000000，蓄力 1..1200 刻，射程 1..48 格。
# 附魔前技能基础伤害 0..1024。chargeTimingVersion 可填 1..2，缺失或为 1 时旧默认 16 刻按 9 刻处理。
# 显式填 2 则保留自定义的 16 刻，不自动改写旧文件。
sentinelDurability=250
chargeTimingVersion=2
sentinelCharge=9
sentinelRange=10.0
sentinelDamage=6.0

# 隐藏的实验体。耐久 1..1000000，震波半径 0.5..16 格，伤害 0..1024。
subjectDurability=336
subjectRadius=5.0
subjectDamage=5.0

# 暗部的执行人。使用与异变的守卫相同的取值范围。
executionerDurability=250
executionerCharge=9
executionerRange=16.0
executionerDamage=9.0
```

### purified_undead-spirit-arsenal.properties

第三组秽鬼武器、流血与蚀腐 / Arsenal, bleeding and corrosion，共 39 项。

```properties
# 半秽变的罪犯。近战伤害 3..128（含玩家基础 1 点），攻速 0.1..16 次/秒。
# 耐久 1..1000000，冲刺冷却 1..72000 刻，刀光轨迹 1..20 刻。
finDamage=6
finSpeed=2.1
finDurability=250
finCooldown=200
finTrail=7

# 禁区的战士。伤害、攻速、耐久和攻击轨迹的范围同上。
clawDamage=4
clawSpeed=5.6
clawDurability=250
clawTrail=9

# 悬崖村的村长。本文件各武器充能上限 1..4096，恢复间隔见 spirit-weapons 的 repairTicks。
# 冷却 1..72000 刻，震地边长 1..24 格，伤害 0..1024，飞扑速度 0.1..3 格/刻。
chiefCharges=9
chiefCooldown=600
chiefSide=7
chiefDamage=20.0
chiefSpeed=0.92

# 守护者之长。旋转半径 1..20 格，持续 1..1200 刻，每圈 4..60 刻。
# 同目标命中间隔 1..200 刻，伤害 0..1024。
leaderCharges=9
leaderRadius=11.0
leaderTicks=60
leaderPeriod=6
leaderHitInterval=10
leaderDamage=8.0

# 流血持续 1..7200 刻，等级 1..10，结算间隔 1..200 刻，基础伤害 0..100。
bleedTicks=100
bleedLevel=2
bleedInterval=20
bleedDamage=1.0

# 单眼的王之盾。伤害 5..256（含玩家基础 1 点），攻速 0.1..16 次/秒，耐久 1..1000000。
kingDamage=14
kingSpeed=1.1
kingDurability=2031

# 滞空 0..10 刻，0 立即下砸。最低下落速度 0.1..3.8 格/刻。
# 基础半径 3..16 格，上限 3..32 格，实际半径不会低于基础值。落差伤害系数 0..16。
kingWindup=4
kingDescent=1.9
kingRadius=3.0
kingMaxRadius=14.0
kingFallBonus=1.0

# 腐龙的孤儿。迷雾边长 1..32 格，持续 1..7200 刻，结算间隔 1..600 刻，伤害 0..1024。
orphanCharges=9
fogSide=13
fogTicks=1200
fogInterval=10
fogDamage=1.0

# 蚀腐持续 1..7200 刻，每层削减比例 0.01..1。
corrosionTicks=100
corrosionStep=0.1
```

### purified_undead-spirit-weapons.properties

第一组秽鬼武器与充能恢复 / Blighted spirit weapons and charge recovery，共 31 项。

```properties
# 各组充能型秽鬼武器在物品栏恢复一点充能的间隔，1..72000 刻。
# 本文件中 Charges 表示充能上限 1..4096，Damage 表示伤害值 0..1024。
repairTicks=600

# 守护者西丽德。持续 1..1200 刻，旋转半径 0.5..6 格，空中前移 0..16 格。
# 每圈 6..60 刻，同目标命中间隔 1..200 刻。
flailCharges=9
flailDamage=5.0
flailDuration=60
flailReach=2.1
flailTravel=3.0
flailPeriod=12
flailHitInterval=10

# 西方商人。索敌范围 1..32 格，攻击间隔 5..1200 刻，魔弹速度 0.1..2 格/刻。
ravenDamage=4.0
ravenRange=12
ravenInterval=30
ravenSpeed=0.72

# 城下的少女。魔犬伤害加值 0..1024。houndTicket 为 1 时维持魔犬当前区块加载，0 关闭。
houndBonus=3.0
houndTicket=1

# 菌之魔术师。孢子云边长 1..20 格，持续 1..7200 刻，结算间隔 1..600 刻。
# 缓慢持续 1..7200 刻，等级 1..10。
cloudCharges=9
cloudSide=6
cloudDuration=400
cloudInterval=25
cloudDamage=6.0
slowTicks=80
slowLevel=3

# 古老的墓穴守卫。炮弹 1..24 枚，齐射 1..40 刻，作用半径 0.25..8 格。
# 虚弱持续 1..7200 刻，等级 1..10。
shellCharges=9
shellCount=8
volleyTicks=10
shellDamage=6.0
shellRadius=2.0
weakTicks=1200
weakLevel=1

# 堕落的弓手。满弓箭数 1..16，竖直方向总散射角 0..90 度。
bowCharges=180
bowArrows=7
bowSpread=18.0
```

### purified_undead-ultimates.properties

魔女之书与秽鬼奥义 / Witch’s Grimoire and ultimates，共 28 项。

```properties
# 冷却版本 1..2。缺失或为 1 时，恰好等于旧默认值的冷却按新默认处理。
# 显式填写 2 即可保留与旧默认相同的自定义冷却，不自动改写旧文件。
cooldownVersion=2

# 密辛残卷堆叠上限 1..64。本体魔女之书按住使用键的判定时间 1..60 刻。
fragment.stackSize=64
book.holdTicks=8

# 铁之咒语联动。猩红法术强度和法术抗性加成各 0..10，法力值加成 0..100000，法术等级加成 0..100。
book.bloodPower=0.15
book.resist=0.25
book.mana=300
book.spellLevels=2

# 八种奥义的 damage 为伤害系数 0..1024，实际伤害另算等级等加成。
# cooldownTicks 为基础冷却 1..72000 刻。掠荆刺斩实际最低 10 刻，其余最低 1 刻。
# 掠荆刺斩与厉鬼裂壤刺的冷却还会随等级提高而缩短。
# 掠荆刺斩 / Thorn Cleave
thorn_cleave.damage=1.5
thorn_cleave.cooldownTicks=60

# 狮血吼 / Lion’s Blood Roar
lions_blood_roar.damage=0.45
lions_blood_roar.cooldownTicks=80

# 渎王贯枪 / Blasphemous Lance
blasphemous_lance.damage=0.6
blasphemous_lance.cooldownTicks=140

# 涤罪刺雨 / Cleansing Needle Rain
cleansing_needle_rain.damage=0.2
cleansing_needle_rain.cooldownTicks=120

# 秽鬼嚎叫 / Blighted Howl
blighted_howl.damage=1.2
blighted_howl.cooldownTicks=120

# 污秽魔珠 / Blighted Orbs
blighted_orbs.damage=0.4
blighted_orbs.cooldownTicks=60

# 狂狼崩砸 / Wolf Slam
wolf_slam.damage=0.3
wolf_slam.cooldownTicks=80

# 厉鬼裂壤刺 / Wraith Talons
wraith_talons.damage=8
wraith_talons.cooldownTicks=3600

# 战士强化效果。狂狼崩砸与秽鬼嚎叫的治疗比例各 0..1。
wolf_slam.healFraction=0.05
blighted_howl.healFraction=0.10

# 涤罪刺雨强化伤害倍率 0..100，魔珠每层易伤比例 0..10，狮血吼眩晕 1..12000 刻。
cleansing_needle_rain.enhancedMultiplier=1.25
blighted_orbs.exposurePerStack=0.10
lions_blood_roar.stunTicks=60
```

## purified_undead-blighted-rain-immunity.json

```json
{
  "formatVersion": 2,
  "immuneEntityTypes": [
    "purified_undead:blighted_king",
    "purified_undead:blighted_golem"
  ]
}
```

- 上限 64 KiB，列表最多 1024 个已注册实体 ID，每项最多 256 字符。无效文件会记录警告并保留此前内存值，首次加载失败时没有额外免疫项。
- 这两个结果 ID 同时保护转化前的原版唤魔者和铁傀儡。手动使用怨念污秽仍可转化。不会移除存量实体，也不会自动覆盖其他模组的同类生物。
- 只有与旧模板逐字节一致的空列表文件才自动升级。自定义列表请自行合并所需条目。保留 `"formatVersion": 2` 并将列表改成 `[]`，即可关闭这两项默认免疫。

## purified_undead-foundry.json

`recipes` 是有序配方数组，支持显式空数组。上限 8 MiB、4096 条，网络同步估算上限 900000 字节。物品应使用完整注册名，省略命名空间时按 `minecraft` 解析。

| 字段 | 用途和范围 |
| --- | --- |
| `top`、`bottom`、`output` | 上槽、下槽和成品的有效物品 ID |
| `topCount`、`bottomCount` | 单份配方所需的各槽数量，1–64 |
| `outputCount` | 1 至成品的堆叠上限 |
| `consumeTop` | `false` 保留上槽原料，`true` 消耗上槽原料 |
| `leftFuel`、`rightFuel` | 每份分别消耗的燃料，1–64 |
| `ticks` | 加工时间，1–32767 游戏刻 |

保留已有的迁移标记。启动迁移仅在缺少对应标记时尝试补充旧配方表，已有相同上下槽组合或相同成品的自定义配方优先，表满则延后。启动时跳过坏条目且不回写含坏条目的表。手动重载拒绝含错误的整份文件，原内存配方继续使用。详见[管理说明](COMMANDS_AND_CONFIG.md)。
