# 配置与管理指令

适用于 1.3.2-respite.4，Forge 1.20.1 与 NeoForge 1.21.1。主指令 `/purifiedundead` 支持 Tab 补全。玩家可查询自己的进度并解除自己的女仆绑定。管理操作及查看其他玩家进度要求权限等级 2。以玩家为执行者的指令不能直接从控制台使用。目标只接受当前在线玩家，支持 `@s`、`@a` 等玩家选择器，不修改离线存档。

## 指令表

| 指令 | 用途 |
| --- | --- |
| `/purifiedundead` | 简要帮助 |
| `/purifiedundead status` | 查询自身护身符等级、战士／契约获取与待补发状态、伊莱恩击杀计数 |
| `/purifiedundead status <玩家>` | 管理员查询一名在线玩家 |
| `/purifiedundead warrior grant <玩家或选择器> <战士>` | 标记获取并发放对应饰品；已获取不重复发放，满背包进入待补发 |
| `/purifiedundead warrior reset <玩家或选择器> <战士>` | 清除该战士的获取及待补发记录；伊莱恩同时清除击杀计数。保留已有物品与进度成就 |
| `/purifiedundead warrior collect <玩家或选择器> <战士>` | 回收背包、主副手、光标及 Curios 实际／外观槽中的对应饰品，并标记已获取、取消待补发 |
| `/purifiedundead contract grant <玩家或选择器>` | 一次性发放古老民族之契，沿用满背包补发 |
| `/purifiedundead talisman set <玩家或选择器> <等级>` | 设置护身符等级，范围为 0 至配置的最大等级；0 即重置等级 |
| `/purifiedundead rewards retry <玩家或选择器>` | 立即尝试发放所有已有待补发奖励，不生成新的奖励资格 |
| `/purifiedundead knight_nocturne unbind` | 解除自己的骑士寂夜绑定，需启用对应联动 |
| `/locate biome purified_undead:blighted_forest` | 在主世界定位污秽森林。已有存档建议去新生成区域 |
| `/purifiedundead rain forest status` | 查看主世界森林常雨开关。省略 `status` 也可查询 |
| `/purifiedundead rain forest on`、`/purifiedundead rain forest off` | 开启或关闭此存档所有污秽森林的常雨，重启保留。关闭后全局污秽之雨仍可影响森林 |
| `/purifiedundead rain forest reset` | 清除存档对常雨的覆盖，恢复配置中的 `rainDefault` |
| `/purifiedundead rain status` | 查看主世界全局污秽之雨状态。全局事件与森林常雨分别控制 |
| `/purifiedundead rain start [秒数]` | 在满足条件的降雨天气中启动，指定时长为 1–600 秒 |
| `/purifiedundead rain stop`、`/purifiedundead rain reset` | 停止事件或重置其状态和冷却 |
| `/purifiedundead rain weather locked`、`/purifiedundead rain weather vanilla` | 切换天气锁定与原版天气控制 |
| `/lily normal`、`/lily blight`、`/lily corrupt` | 管理员以玩家身份调用对应的随行形态 |
| `/lily status`、`/lily assist`、`/lily off` | 检查随行、触发协同动作或遣返莉莉 |
| `/purifiedundead config accessories` | 列出 120 个饰品设置，含莉莉与骑士寂夜 |
| `/purifiedundead config accessories <键>` | 查询饰品当前值，例如 `lostKeepsake.prayerInterval` |
| `/purifiedundead config common` | 列出普通配置键 |
| `/purifiedundead config slate` | 列出石板配置键 |
| `/purifiedundead config common <键>` | 查询该普通配置的服务端当前值，例如 `acquisition.ferinEnabled` |
| `/purifiedundead config slate <键>` | 查询石板当前值，例如 `slate.ferinStageDamageBonus` |
| `/purifiedundead config reload foundry` | 严格验证并重载铸造 JSON 配方，同步在线客户端与 JEI |

战士标识：`ferin` 费林、`groth` 格洛特、`julius` 尤里乌斯、`guardians` 西丽亚与西丽德、`ulv` 狼、`eleine` 伊莱恩、`hoenir` 海尼尔、`faden` 法腾。姐妹是一组奖励。

例如：`/purifiedundead warrior grant @s groth`；`/purifiedundead talisman set @s 10`。

战士能力仍取决于实际佩戴饰品，获取记录只管理一次性奖励。`reset` 不回收物品，满足自然条件时可重新获得；尤其佩戴契约时，费林可能很快重新发放。`collect` 保留“已获取”以防下一刻自动发回来，且不会扫描末影箱、嵌套背包或世界容器。需要重新授予已经回收的战士时，先 `reset` 再 `grant`。若希望长期关闭自然获取，应同时关闭对应 `acquisition` 开关。以上操作不回滚原版进度成就；需要时可单独使用原版 `/advancement revoke`。

管理员授予与 API 授予不受自然获取开关限制，适合整合包任务奖励。授予契约不会强行装备；新获得的物品仍须正常佩戴。游戏已有五刻一次的契约提示更新和饰品属性刷新继续使用原流程。

## 配置文件

所有文件位于实例的 `config/`。**先停止游戏或服务器并备份配置，编辑后重启。** 铸造配方支持单独重载。文件名、键名、默认值、范围和迁移例外见[完整配置索引](CONFIG_REFERENCE.md)。

| 文件 | 内容 | 应用方式 |
| --- | --- | --- |
| `purified_undead-common.toml` | 契约、槽数、材料掉落、自然获取、Malum 兼容 | 双端同步，重启 |
| `purified_undead-accessories.toml` | 护身符、八组战士、遗物、求净之眼、莉莉、骑士寂夜 | 双端同步，重启 |
| `purified_undead-slate.toml` | 追忆和石板 | 双端同步，重启 |
| `purified_undead-client.toml` | 骑士寂夜的虚影、动作和显示比例 | 仅客户端。虚影开关也可用按键切换 |
| `purified_undead-*.properties` | 息金、无秽工具、王城骑士、奥义、三组武装及[秽鬼生物](BLIGHTED_MOB_CONFIG.md)，共八份 | 双端同步，重启 |
| `purified_undead-forest.toml` | [自然分布、植被、秽鬼刷新、常雨、光影和 KubeJS](CONFIG_REFERENCE.md#purified_undead-foresttoml) | 世界生成和刷新设置改动后重启，地形仅影响新生成区块 |
| `purified_undead-blighted-rain-immunity.json` | 污秽之雨免疫列表，默认阻止原版唤魔者与铁傀儡在雨中转化 | 服务端或单机实例重启 |
| `purified_undead-foundry.json` | 铸造和灌注配方 | 管理员重载或重启，同步在线客户端 |

### 排查数值与描述不一致

先在服务器使用 `/purifiedundead config accessories individual.tired_heart.damageBonus` 查询疲惫的心，或用 `/purifiedundead config accessories knightNocturne.sampleTicks` 查询采样间隔。查询的是加载后的值。客户端提示与移动预测还会读取本地配置，应同步相关文件。服务端查询不包含客户端显示偏好、武装和生物属性或 JSON 文件。

### 升级旧整合包

- 缺少饰品文件时，首次启动尝试从旧 common 和 slate 迁移，即使只剩 slate 也能恢复闪耀的守护宝具。已有 `individual.shining_guardian_treasure.maxHealthBonus` 时优先使用它。备份文件名带 `.before-accessories.toml`。已有独立饰品文件时不覆盖。
- 保留 `balanceRevision`、`slate.revision` 和属性文件的迁移标记。旧武装文件保留原内容，新模板的注释可在[配置索引](CONFIG_REFERENCE.md)查阅。`ferin.stageDamageMultipliers` 需要五个 0.0 至 20.0 的小数，整组无效时会回退。
- 只有与旧空白模板完全相同的雨免疫文件才自动迁移。自定义整合包若也要禁止两种雨中转化，请在 `immuneEntityTypes` 中追加 `purified_undead:blighted_king` 和 `purified_undead:blighted_golem`。手动使用怨念污秽不受此项限制。
- 关闭自然获取路线不会删除已经取得的物品、获取记录或待补发奖励。

## 铸造配方重载

上槽 `top`，下槽 `bottom`，成品 `output`；`consumeTop=false` 为不消耗上槽的灌注。数量与左右燃料字段均为每个配方单位的消耗；`ticks=400` 为 20 秒。下方示例演示一份测试配方。要保留原配方，请只把条目追加到现有数组中。

```json
{"recipes":[{"top":"minecraft:coal","topCount":1,"bottom":"minecraft:coal","bottomCount":1,"output":"minecraft:diamond","outputCount":2,"consumeTop":true,"leftFuel":1,"rightFuel":1,"ticks":400}]}
```

文件最多 8 MiB、4096 条配方，并须满足同步数据大小上限；物品必须已经注册，数量及时间须合法。手动重载采用整份验证：任意一条有误时整份拒绝，当前配方不变，原文件保留供修正。如需跨重启停用全部铸造配方，请保留 `"blightedRainPart3": true` 和 `"lostKeepsake": true` 两个迁移标记，并清空 `recipes` 数组，避免启动时补入缺失配方。启动时仍沿用旧有加载规则，坏条目会报告并跳过。

成功后向在线玩家同步配方；后续登录仍通过原登录同步接收。进行中的机器每刻核对配方，配方发生改变则重新计时，不会提前消耗原料；已经完成的成品保留。离线／未加载机器无需扫描。JEI 的现有配方刷新继续使用原有客户端同步入口。
