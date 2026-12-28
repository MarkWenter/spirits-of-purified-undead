# 莉莉更新物品配置与 KubeJS

适用于 Forge 1.20.1 和 NeoForge 1.21.1。服务端决定合成、投掷和铸造结果。未安装 KubeJS 时仍可使用全部配置和物品。

## 求净之眼

在 `config/purified_undead-accessories.toml` 的现有 `[whiteWitchRelics]` 段内修改以下键。保留其他配置和段名，修改后重启服务器或重新启动单人游戏。下表中的设置独立于遗物佩戴效果的总开关。

| 键 | 默认 | 含义 |
| --- | --- | --- |
| `purificationEyeEnabled` | `true` | 是否允许投掷已有的眼。关闭后不定位、不扣物品。 |
| `purificationEyeCraftingEnabled` | `true` | 是否启用内置合成配方。开启时仍要求古老民族之契净化满级。 |
| `purificationEyeCooldownTicks` | `0` | 每次成功投掷后的冷却，0～72000 刻。0 表示无额外冷却，40 表示约 2 秒。 |
| `purificationEyeRadius` | `625` | 兼容旧键，接受 1～1024，有效值至少为 625。默认同心环会查询全部环，参数主要供替换了放置方式的数据包使用。 |

只有合成需要满级。主世界使用时查找 `#purified_undead:purification_eye_located`。未找到目标或投射物生成失败时不扣眼、不启动冷却。成功时按正常右键规则扣除物品，创造模式保留。求净之眼仍会在飞行结束后掉回物品。

## 禁区试验日志与白巫女素体

二者是普通材料。铸造用量、燃料、耗时和产物沿用 `config/purified_undead-foundry.json` 的 `recipes` 数组。请编辑已有记录，避免追加相同输入。以下是默认的一条记录。

```json
{
  "top": "purified_undead:forbidden_experiment_log",
  "topCount": 1,
  "bottom": "purified_undead:white_priestess_vessel",
  "bottomCount": 1,
  "output": "purified_undead:lost_keepsake",
  "outputCount": 1,
  "consumeTop": true,
  "leftFuel": 1,
  "rightFuel": 1,
  "ticks": 400
}
```

铸造设置不改变[白教会祭坛](WHITE_CHURCH.md)每座一份的领取规则。两个材料都可在脚本中按注册名用作原料。

## 服务器脚本

以下代码可放入 `kubejs/server_scripts/white_church.js`。查询与投掷分开调用。登录示例只记录当前设置和配方，不主动投掷。

```js
const ChurchItems = Java.loadClass('dev.purifiedundead.api.PurifiedUndeadScripts')

PlayerEvents.loggedIn(event => {
  const p = event.player
  const log = Item.of('purified_undead:forbidden_experiment_log')
  const vessel = Item.of('purified_undead:white_priestess_vessel')
  if (ChurchItems.isForbiddenExperimentLog(log) && ChurchItems.isWhitePriestessVessel(vessel)) {
    console.info(ChurchItems.foundryResult(p.level, log, vessel))
  }
  console.info('允许合成 ' + ChurchItems.purificationEyeCraftingEnabled())
  console.info('玩家已满足合成条件 ' + ChurchItems.canCraftPurificationEye(p))
  console.info('允许投掷 ' + ChurchItems.purificationEyeEnabled())
  console.info('冷却刻数 ' + ChurchItems.purificationEyeCooldownTicks())
  console.info('搜索参数 ' + ChurchItems.purificationEyeRadius())
})

function throwHeldPurificationEye(player, offHand) {
  if (!ChurchItems.canUsePurificationEye(player, offHand)) return false
  return ChurchItems.usePurificationEye(player, offHand)
}
```

- `isPurificationEye(stack)`、`isForbiddenExperimentLog(stack)`、`isWhitePriestessVessel(stack)` 检查真实物品。空栈、空引用和不匹配的物品返回 `false`。
- `foundryResult(serverLevel, top, bottom)` 只查当前配方，顺序为日志在上、素体在下。没有匹配时返回空栈。该查询不消耗输入或燃料。
- `canCraftPurificationEye(player)` 查询内置配方的开关和净化等级，不检查背包材料。
- `canUsePurificationEye(player, offHand)` 只检查在线玩家、主世界、指定手、使用开关、存活状态、旁观模式、物品使用状态与冷却，不执行定位，也不保证附近有目标。
- 从整合包自己的单次操作事件调用 `throwHeldPurificationEye(player, false)` 可投出主手的眼，传 `true` 使用副手。实际投掷成功才返回 `true`。别在每刻调用，也避免在同一次右键中重复触发默认使用。
- 涉及玩家或世界的调用必须在服务端主线程执行。传入空玩家时眼的三个玩家接口均返回 `false`，离线玩家不能通过投掷检查。用真实玩家进行联机验证。

曾经失去的东西的 16 个固定槽位、协同攻击、祈祷、配置和玩家接口见[遗物脚本说明](KEEPSAKE.md#kubejs)。
