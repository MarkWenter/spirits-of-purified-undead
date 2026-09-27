# 早期版本更新记录 / Early releases

各节记载对应版本发布时的内容。安装要求和当前配方请以所用版本为准。

These notes describe each release at the time it shipped. Check the version you play for current requirements and recipes.

## v0.33.0 — movement response and combat balance

Minecraft 1.20.1 / Forge. Install the new mod JAR on both client and server; the network protocol changed. Existing dependency versions are unchanged. This release also includes the previously local brewing-recipe viewer fix.

### Changes

- Guardian double jump and air dash now apply locally on input, using movement settings sent by the server. The server still validates equipment and airborne usage and corrects rejected actions. Successful actions no longer send a second impulse back to the owner after a network round trip. Other players still receive movement updates. This removes the initial round-trip wait, but does not eliminate server corrections or all effects of poor connectivity.
- Blight fragments default to a 25% drop chance, up from 12.5%. Successful eligible player kills drop a random 1–8 fragments, plus a random 0–Looting-level bonus. Looting III therefore gives 1–11. Existing player-kill attribution and entity whitelist remain in force. Excess stacks from unusually high enchantment levels are split.
- Mad Knight curse damage is added to the original health-damage calculation. It no longer schedules another hurt call, so it does not create a second hit/knockback. Fully absorbed or blocked hits do not trigger the extra health loss. Ulv's purified follow-up attack remains separate.
- Knight Captain's unpurified curse no longer reduces reach. It instead subtracts 1 from final direct player melee health damage, clamped at zero. Purified reach bonuses and sprint effects remain unchanged.
- Hoenir acquisition now defaults to three distinct harmful effects when killing a zombie.
- The contract still displays its original descriptions. The gameplay changes above apply even on existing saves.
- Blight elixir brewing uses standard discoverable recipe descriptors while retaining the ordinary awkward-potion restriction.

### Existing configurations

On first load, a configuration without `balanceRevision = 1` migrates the previous exact defaults: fragment probability `0.125` becomes `0.25`, and Hoenir threshold `5` becomes `3`. Other values remain unchanged. Values exactly equal to old defaults cannot be distinguished from deliberate custom choices; after migration they can be edited again. The migration runs once.

New key: `[julius] unreversedFinalMeleeDamagePenalty = 1.0`. The old `unreversedReachPenalty` key remains readable for compatibility but no longer controls the curse.

## v0.32.0 · 秽鬼外观与战斗更新

适用于 Minecraft 1.20.1 / Forge 47.4.23，依赖与初版一致。

- 秽鬼傀儡、秽鬼国王新增黑红腐化纹路和红眼，沿用原版模型及 UV。
- 秽鬼傀儡最大生命值提高至 200，保留此前加快的近战攻击。
- 秽鬼国王最大生命值提高至 100，尖刺施法间隔由 100 刻缩短至 50 刻；恼鬼召唤不变。
- 普通铁傀儡与唤魔者不受影响。
- 旧版生物按剩余生命比例迁移；旧 NBT 国王转换为独立实体并获得新 UUID。

更新前建议备份世界。

安装：将旧版本模组 JAR 替换为 purified_undead-0.32.0-dev.jar；不要同时安装两个版本。客户端与服务器均需更新。

## v0.31.0 · 初版

首个公开版本，游戏内版本号为 `0.31.0-dev`。

- 古老民族之契、八组不死战士饰品、护身符升级及正式奖励获取流程。
- 费林五段刀光协同攻击，实际攻击区域与轨迹匹配，支持宽松连段输入。
- 饰品加护、姐妹移动能力与摔落伤害减半、伊莱恩黑红魔弹。
- 获得饰品和升级音效，满级独立提示；佩戴战士后契约污秽说明变化。
- 减少空闲扫描、重复计算和临时对象分配，修正特效实体追踪范围并补充状态清理。

费林初版使用刀光表现，不显示角色与剑模型。

下载文件：`purified_undead-0.31.0-dev.jar`

SHA-256：`A8474073D9A14F8FA12F64350510E207A45A883CBD10A8B41C46FC32E1131BF5`

安装要求和入门玩法见仓库首页。
