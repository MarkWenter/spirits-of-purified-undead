# 早期版本更新记录 / Early releases

各节记载对应版本发布时的内容。安装要求和当前配方请以所用版本为准。

These notes describe each release at the time it shipped. Check the version you play for current requirements and recipes.

## v0.46.2 · 莉莉手记 JEI 锻造显示修复

修复 JEI 中莉莉手记锻造不显示成品、点击成品无法查询来源的问题。两版加入专用锻造显示适配，明确提供白巫女手记、九种纯净灵药及莉莉手记成品；模板槽仍为空，不改变真实锻造条件或消耗。

旧版 JEI 在模板槽为空时可能无法推导输出，此调整只影响配方展示。

### 兼容性

- Minecraft 1.20.1 / Forge 47.4.12 起，Java 17。
- Minecraft 1.21.1 / NeoForge 21.1.248，Java 21。
- JEI 仍为可选联动，无需替换为新的必需前置。
- 延续 0.46.0 的可选亡灵兼容、0.46.1 的 Forge 最低版本调整。
- 配方、物品注册 ID、手记追忆数据、属性、美术与游戏内白巫女手记正文保持不变。

## v0.45.1 · 铸造余料与 JEI 配方

- 修正双消耗铸造：余料必须能收纳在上槽才启动；完成后余料移到／合并到上槽，下槽显示成品。7 铁＋7 金不会启动；16 铁＋18 金得到 4 下界合金碎片并保留 2 金；64 煤＋64 煤得到 64 钻石并在上槽保留 64 煤。保留上槽模板的配方不受此新规则影响，旧内部余料继续兼容。
- 恢复第二部分原始生成物品图标，取消额外的 16×16 降采样。
- 新增可选 JEI 支持：铸造配方、双燃料用途、模板保留提示、七种追忆合成，以及服务器自定义配方同步。
- 修复 NeoForge 1.21.1 创造栏未加入石板更新 19 件物品和纯化铸造器，导致浏览内容缺失的问题。

两版同步实现。客户端与服务端须同时更新。JEI 为可选模组，安装包仍含本体与原有五个前置。白巫女手记未更新。

## v0.45.0 · 石板更新第二部分

新增石板、解语密文、七种铸造石板、八种秽鬼追忆及闪耀的守护宝具，共 19 件物品。

纯化铸造器接入两种指定燃料、20 秒批量加工、五种原版资源配方和七种保留战士饰品的石板配方。成品超过下槽容量时只加工可容纳数量，余料内部保存。配方可通过 JSON 配置自定义，包括是否消耗上槽模板。

莉莉手记可主手使用打开八槽环形界面。佩戴时启用装入的追忆；格洛特、伊莱恩与费林的战士强化沿用原有效果前提。法腾额外 +2 抢夺，海尼尔四种异常各自独立 25%、持续 5 秒、I 级。费林追忆按玩家收集记录发放一次，满背包补发。

Forge 1.20.1 与 NeoForge 1.21.1 同步实现，新增物品贴图为 16×16。白巫女手记正文与既有资源保持不变。

客户端和服务端须同时更新。请按游戏版本选择对应的 JAR。

## v0.44.2 · 石板更新：中空剑身进度与石砖外观

纯化铸造器界面的伊莱恩右手下移 4 个界面像素。剑柄与护手换成 32×24 的透明像素装饰，与左右手臂按同一原生像素尺度显示；剑尖继续朝下。

待机剑身为空心，工作进度仅在剑身内部从上向下填充纯白，满进度到达剑尖。剑柄、护手和红色装饰保持固定，不再随进度整体变蓝。

外部三张贴图保持 16×16，石材换成较平整的规则石砖；正面加入嵌剑凹槽、贴近剑身的阴影和包边，让石中剑与砖面结合。工作状态保留剑的冰蓝亮起外观。

## v0.44.1 · 石板更新：纯化铸造器像素风优化

纯化铸造器的方块贴图降为原版同级的 16×16 像素，侧面、背面与上下表面改用完整石质贴图，消除原先局部纹理拉伸。

界面中央进度剑改为剑尖朝下，重新绘制剑首、缠柄、弯曲护手和双明暗剑脊；进度依然由上向下点亮。左右手臂重制为低分辨率装饰，并按界面原生像素显示：左侧保留法腾的灰绿褶袖与棕色腕部细节，右侧保留伊莱恩的紫黑破损衣袖，分别抓握左槽上缘、托举右槽下缘。

本次仅优化外观，没有添加加工配方、燃料定义或槽位过滤；合成与定向漏斗行为保持原样，白巫女手记未更新。

## v0.44.0 · 石板更新：纯化铸造器

两版新增纯化铸造器、石中剑方块外观、四槽界面、法腾与伊莱恩手臂装饰，以及剑形进度与工作外观接口。

上方漏斗输入原料，面对正面时的左右两侧分别输入对应燃料槽，下方只提取成品；朝向随摆放旋转。原石（可用深板岩原石）围绕上中铁剑、正中红石粉有序合成。

本阶段仅完成工作方块基础，不定义加工配方、燃料种类或消耗，不自动生产。已有物品、战斗玩法及白巫女手记正文不变。

客户端与服务端需同时替换对应版本的本模组 JAR，前置依赖不变。

## v0.43.2 · 重生奖励与连击修复

- 两版修复死亡界面期间提前恢复保留饰品、提前补发待领取奖励导致重生后物品丢失的问题。
- 两版修复费林活动连击在重生或换维度后沿用旧攻击位置的问题；无有效操作者时停止攻击，原召唤冷却保留。
- 1.21.1 修复高伤害击杀时将溢出伤害算入费林吸血的问题，并排除黄心吸收的伤害。
- 保留极限模式保命与即时契约获取、原有玩法数值、配方、美术资源和白巫女手记内容。

## v0.43.1 极限模式秽鬼化保护

Minecraft 1.20.1 Forge 与 1.21.1 NeoForge 同步实现。

- 极限模式玩家处于秽鬼化时，致命伤害会触发图腾式保命，消耗秽鬼化并发放古老民族之契，无需携带不死图腾。
- 保留 1 点生命，清除原有效果，获得生命恢复 II 45 秒、伤害吸收 II 5 秒、抗火 40 秒，并播放原版图腾效果。
- 手持真实图腾或本模组白巫女遗物先触发保命时，同样完成契约获取。真实图腾仍正常消耗，遗物仍进入原有冷却。
- 契约保持一次性发放；满背包时记录待领取奖励，腾出空间后补发，并正常解锁“隐秘之力”。再次饮药可再次保命，但不会重复发放契约。
- 普通模式的死亡复活流程不变；关闭契约获取配置时不启用此替代流程。

## v0.43.0 · 秽鬼化图标与进度

补齐秽鬼化状态图标，使用低分辨率像素化的秽鬼头像。

新增隐秘之力、愤怒、悲叹、决心、散花、污秽王座、别离、净化、白巫女的遗物、黎明祈祷、边陲之国的巫女、新生，共 12 项进度及各自图标。满级条件跟随配置，默认 15 级。

旧玩家更新后自动进行一次进度补发，依据旧成长记录、持有物品及原版统计判断。未留下任何证据的旧物品获取无法凭空恢复；放在普通箱子中的相关物品取回背包即可正常完成。

客户端与服务端都需替换旧版模组 JAR。Patchouli 仍是必要前置，其他依赖不变；本次不修改白巫女手记正文。

## v0.42.0 · 莉莉手记与净化指南

新增莉莉手记：佩戴在流浪日志槽时记录击杀的亡灵种类，每种提供 +3% 暴击率和 +0.5 幸运。记录随玩家保存，摘下只移除加成。使用白巫女手记和任意纯净灵药锻造，模板栏留空。

白巫女手记新增净化更新内容，现有 5 个目录、39 个条目、93 页，并在玩家首次登录时赠送一次；原有无序合成保留。

**Patchouli 现在是必要前置，客户端和服务端都必须安装。** Forge 1.20.1 使用 Patchouli 1.20.1-85-FORGE；NeoForge 1.21.1 使用 1.21.1-93-NEOFORGE。请替换旧版模组，不要同时加载两个版本。

## 0.41.0 · 秽鬼之守护握持修订

封闭剑身侧面接缝，延长剑柄并适度延长剑身；下移第一人称握持位置，让柄尾自然延伸到画面外。维持粗像素风格与原版厚度。

## 0.40.0 · 物品外观修订

四件无垢护甲的物品栏图标改为原版风格的正面平面像素图，穿戴外观保持不变。

秽鬼之守护重制为 32×32 粗像素图，连续加宽剑身、简化结晶和飘带、增强剑格及剑柄辨识度。保留原版厚度，增大第三人称持剑比例，并调整第一人称位置与角度。

## 0.39.0 · 无垢护甲与秽鬼之守护

新增洁白莲花、猩红莲花、纯净禁果、四件无垢护甲、纯净触碰和秽鬼之守护，加入对应合成与锻造配方。禁果永久解锁一个额外白巫女饰品槽和一个流浪日志槽，移除契约后依然保留。净化弧钢纹路改为更宽的连续金蓝曲线。

无垢护甲针对神秘遗物魔像之心的无甲判定提供可选兼容；不改变其他模组直接读取装备栏的结果。剑有原版侧面厚度、固有经验修补，并拒绝诅咒附魔。

## 0.38.0 — 净化配方与大型生物兼容修复

- 纯净灵药统一使用不带额外颜色标签的标准药水数据，物品显示按药水身份着为天蓝色。旧瓶子继续可以酿造；完成酿造后清理旧颜色字段。普通药水颜色仍按原版数据计算。
- NeoForge 改用原生药水混合配方，避免自定义配方描述与药水枚举形成两套入口。Forge 保留准确匹配药水身份的酿造描述。两版 JEI 均验证 15 条唯一有效配方，展示输入均可产生展示输出。
- 协同攻击新增服务端近战观察：针对自行实现受伤、不发出完整 LivingHurt/LivingDamage 回调的生物，在同刻末确认实际生命减少后补触发。多部件攻击识别本体，并朝命中的部件/碰撞箱表面出刀，而非远处的本体中心。
- 免疫、格挡未扣血、取消的攻击不会走补触发；原有同刻去重、冷却与连段规则不变。观察仅保存到本刻末，不扫描全世界生物，不新增网络包。
- 纯净结晶、净化弧钢及锻造模板改为浅灰、柔和蓝与暖金配色；模板增加不对称破损石质感。

## 0.37.0：净化更新第一阶段与光点修复

古老民族之契净化怨念污秽时，现在获得 4 个纯净结晶。满级后仍可消耗材料，不再提高护身符等级。加入净化弧钢、净化弧钢锻造模板以及纯净灵药的普通、延长、强化和瓶型变种。规则见 [净化更新记录](https://github.com/MarkWenter/spirits-of-purified-undead/blob/v0.37.0/docs/purification-update/README.md)。模板与弧钢暂为材料，后续锻造用途尚未定义。白巫女手记保持不变。

光点改为客户端管理器独立推进，不再依赖所在区块是否更新实体；采用零尺寸碰撞箱，禁用拾取、碰撞、推动和流体/传送门/虚空实体逻辑。修正小包围盒导致的距离裁剪，移除因玩家隐身而删除光点的逻辑；意外被清理时在下一个客户端刻恢复并尽量保留位置，传送时重置插值，避免横跨画面的光点轨迹。光点仍受正常墙面遮挡，进入墙体期间可能看不到，但不会被墙阻挡或留在墙内。

保留最多 16 个附近光点、4 个动态光源和少量粒子的限制。可选 RyoamicLights 与 Oculus/Iris 联动保持可用，无新增必需前置。

Forge 1.20.1 成品：`purified_undead-0.37.0-dev.jar`。
NeoForge 1.21.1 成品：`purified_undead-1.21.1-0.37.0-neoforge-dev.jar`，最低 NeoForge 21.1.248 不变。

用对应成品替换旧版主模组 JAR，客户端与服务端同时更新，原有前置不变。

## v0.36.0 — 跟随光点与可选动态照明

包含 v0.35.0 的可选 Patchouli 白巫女手记：污秽碎片与书无序合成，四章、25 条目、47 页；未安装 Patchouli 时不添加该配方。

新增古老民族之契的灰红色跟随光点彩蛋，亮度随佩戴的不死战士数量增加，最高 15。静止时在左前方漂浮，移动时追赶，最大跟随距离 4 格。饰品提示与手册正文不介绍此彩蛋。

可选安装 RyoamicLights 让光点照亮地形。光影效果取决于所用光影包。

[可选动态照明](https://github.com/MarkWenter/spirits-of-purified-undead/blob/v0.36.0/docs/WISP_COMPATIBILITY.md)

Forge 1.20.1 安装 `purified_undead-0.36.0-dev.jar`；NeoForge 1.21.1 安装 `purified_undead-1.21.1-0.36.0-neoforge-dev.jar`。替换对应旧版主模组 JAR。原有必需前置保持不变。第三方动态光源及光影包另行安装，不包含在本 JAR 中。

## v0.34.1 — 污秽碎片与安全落差调整

- 污秽碎片默认掉落概率由 25% 提高到 35%（增加 10 个百分点）。掉落数量仍为 1–8 个，并保留掠夺附加数量及原有击杀、怪物筛选条件。
- 佩戴西丽亚与西丽德时，安全落差额外增加 2 格。以默认原版规则为例，整格下落首次受到摔伤由 4 格变为 6 格；仍保留摔伤减半。默认条件下下落 4、5 格不受伤，6 格扣 0.5 点生命，8 格扣 1.5 点生命。
- 新效果在摔伤计算前抵扣两格下落距离，可与原版、Apothic Attributes 及其他来源的安全落差效果共同生效，不替换其属性基础值。卸下饰品即失效，不新增前置依赖。
- 两个版本的中英文饰品说明已同步更新。

### 旧配置

`balanceRevision` 升级为 2。旧默认概率 `0.25` 自动更新为 `0.35`；更早版本的默认 `0.125` 通过前一次迁移一并更新。其他自定义数值保留。人为设置为旧默认值的配置无法与默认设置区分，可在迁移后重新修改。

### 安装

客户端和服务端都需要替换为新 JAR；原有前置版本不变，NeoForge 版最低版本仍为 21.1.248。

## v0.34.0 — 八件白巫女饰品

Minecraft 1.20.1 / Forge。客户端与服务器同时替换为 `purified_undead-0.34.0-dev.jar`，前置版本不变。Minecraft 1.21.1 / NeoForge 版本同步实现，最低 NeoForge 仍为 21.1.248。

### 饰品

装备古老民族之契后，放入白巫女饰品栏生效，默认提供三个栏位。每件占一栏，默认禁止重复佩戴同种饰品；背包内和装饰栏内不生效。八件均采用 64×64 透明像素贴图与 Minecraft 生成式物品模型。

| 饰品 | 效果 | 获取 |
| --- | --- | --- |
| 血染的丝带 | 经验点获取量 +25%，保留零碎经验的小数余量 | 四个红色羊毛围绕中心怨念污秽，十字形合成 |
| 古龙爪吊坠 | 远程伤害 +135%，即原来的 2.35 倍 | 远古残骸和四个怨念污秽，无序合成 |
| 风化的战士项链 | 击杀怪物恢复 35% 已损失生命值 | 铁剑、铁镐、铁斧、普通饮用型治疗 II 药水、怨念污秽，无序合成 |
| 脏污的银念珠 | 最大生命值 +5% | 三个铁粒、两个污秽碎片，固定形状合成 |
| 白巫女的雕像 | 致命伤害触发不死图腾效果，120 秒冷却，不消耗饰品 | 指定战利品箱 |
| 秽鬼之指 | 造成伤害 +25% | 八个怨念污秽围绕中心腐肉合成 |
| 王之盾的徽章 | 最大生命值 +25% | 五个铁块、一个怨念污秽，固定形状合成 |
| 白巫女的耳环 | 致命伤害触发不死图腾效果，600 秒冷却，不消耗饰品 | 指定战利品箱，概率为雕像的两倍 |

固定配方（空格位置为空）：

```text
血染的丝带       脏污的银念珠      秽鬼之指        王之盾的徽章
  羊毛          铁粒 空 铁粒      怨 怨 怨        铁块 空 铁块
羊毛 怨 羊毛    碎片 铁粒 碎片    怨 腐肉 怨      铁块 怨 铁块
  羊毛                           怨 怨 怨          铁块

怨 = 怨念污秽；碎片 = 污秽碎片；羊毛 = 红色羊毛。
```

配方同步进入原版配方书，获得相应污秽材料后解锁。治疗 I、水瓶、其他药水和喷溅药水不能替代治疗 II。

### 宝箱概率

| 主世界战利品来源 | 雕像 | 耳环 |
| --- | ---: | ---: |
| 废弃矿道箱子矿车 | 2% | 4% |
| 要塞走廊、交叉口、图书馆箱子 | 3% | 6% |
| 远古城市箱子，包括冰箱战利品箱 | 5% | 10% |

每次战利品生成分别独立抽取，可能同时出现；不替换原版或其他模组的战利品。已经打开、已经生成物品的旧箱子不会补发。数据包可覆盖 `purified_undead: white_witch_*` 对应全局战利品修改器中的 `statue_chance`，耳环始终按该值的两倍抽取。

### 交互规则

- 两件生命饰品的百分比相加，同时装备为 +30%；卸下后及时移除属性，不凭空回血。
- 古龙爪识别投射物实体或 `minecraft:is_projectile` 伤害标签；秽鬼之指与古龙爪同时生效时，远程倍率为 1.25 × 2.35。协同攻击从未加饰品倍率的基础伤害派生，再各自加成一次，避免重复放大。
- 项链识别实现原版 `Enemy` 接口的怪物，包含采用该接口的模组怪物；不会通过击杀普通动物或玩家触发回血。
- 复活冷却保存在玩家数据中，跨摘戴、换物品、死亡重生、重新登录保留，按世界游戏刻计时。两件独立冷却，同时可用时优先雕像；雕像冷却期间可由耳环救命。同种多个饰品不会绕过冷却。
- 复活效果为 1 点生命、生命恢复 II 45 秒、伤害吸收 II 5 秒、防火 I 40 秒，并移除原有药水效果、播放原版图腾表现。手持原版图腾优先消耗；虚空及绕过无敌的致死伤害保持原版无法救活规则。
- 现有 `[whiteWitchRelics]` 配置可禁用效果、允许重复饰品、统一调整效果强度及冷却倍率。重复饰品的数值效果仅在开启重复装备时叠加。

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
