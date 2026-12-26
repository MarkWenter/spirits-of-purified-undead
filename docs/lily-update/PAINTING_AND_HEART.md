# 雪之花联动、未赠出的画与疲惫的心

适用于 Forge 1.20.1 和 NeoForge 1.21.1 的 1.3.1-lily.9。网络协议 19，联机请同时更新服务端和客户端。白巫女手记留待统一校订，旧书中的伊莱恩材料说明会与本版玩法有差异。

## 物品和旧存档

- 首次合成雪之花时，服务端检查实际佩戴的七咒之戒。若有神秘佳肴的 `enigmaticdelicacy:astral_tea`，发一杯原茶。否则发一杯天体安神猹（Celestial Tranquilizing Tea-nuki，`purified_undead:celestial_soothing_cha`，32×32）。这项赠礼不占用合成输出格。背包满时落在身边。首次未戴戒指会记录已经合成，后戴不补发。沿用玩家制作统计识别旧存档，死亡和重登不刷新资格。
- 猹没有独立配方、战利品或创造栏入口。饮用需 32 刻，零营养，生存模式返玻璃瓶。一次安眠只暂时解除戒指对睡眠的阻止，主动起身保留机会，成功醒来后消耗。不强制跳过夜晚，也不代替雪之花和恶魂之泪的仪式。原茶由联动模组处理。
- `purified_undead:ungifted_painting`（未赠出的画，64×64，堆叠 16）由原版画与怨念污秽无序合成。副手持画累计击杀溺尸或秽鬼女巫可获得伊莱恩。沿用原计数、已获得和待补发记录，达标才消耗一幅，创造模式免消耗。
- `purified_undead:tired_heart` 沿用原 ID、图标和海洋之心加怨念污秽的配方。旧存档中的心仍是心，改为单件佩戴的白巫女遗物。若原来一叠有多件，佩戴前请先拆分。水没过眼睛或露天淋雨时生效，涵盖污秽之雨。浅水、屋檐下不触发，两个条件重合也只计算一次。与其他遗物增伤相乘，遵循遗物总开关、全局倍率、重复佩戴和死亡保留规则。

## 设置和脚本

| config 目录中的文件 | 键 | 默认值与单位 |
| --- | --- | --- |
| `purified_undead-common.toml` | `acquisition.eleineEnabled` | true，允许自然获得 |
| `purified_undead-accessories.toml` | `eleine.drownedKillsRequired` | 3 次，范围 1 至 1000 |
| `purified_undead-accessories.toml` | `individual.tired_heart.damageBonus` | 0.45，每件增伤比例，范围 0 至 10 |
| `purified_undead-accessories.toml` | `whiteWitchRelics.globalEffectScale` | 1.0，遗物全局效果倍率 |

举例，配置伤害加成为 0.32、全局倍率 1.5 时，单件湿身增伤为 48%。中英文悬浮提示从服务器下发的只读参数生成。登录时接收，支持的 TOML 重载后更新，断开连接后恢复本地值。槽位数等要求重启的设置仍须重启。显示数据不会回写游戏设置。

原有进度查询的 `eleineDrownedKills` 仍可使用。整合包若自行比较旧材料 ID，请将伊莱恩任务中的物品判断切换到新画。以下示例供 KubeJS `server_scripts` 使用，玩家查询在服务端主线程调用。

```js
const PU = Java.loadClass('dev.purifiedundead.api.PurifiedUndeadScripts')
function inspectRelics(player) {
    const hand = player.getOffhandItem()
    return {
        painting: PU.isUngiftedPainting(hand),
        enabled: PU.ungiftedPaintingEnabled(),
        kills: PU.ungiftedPaintingKills(player),
        required: PU.ungiftedPaintingKillsRequired(),
        heartInHand: PU.isTiredHeart(hand),
        equipped: PU.tiredHeartEquipped(player),
        active: PU.tiredHeartActive(player),
        baseBonus: PU.tiredHeartDamageBonus(),
        multiplier: PU.tiredHeartDamageMultiplier(player)
    }
}
```

## 复验入口

- 独立开发服使用 `runServer -I <工程根目录>/scripts/painting-server.gradle`。确认 `PAINTING_REWARD_OK`、`TIRED_HEART_OK`、`TEA_OK` 和 `PAINTING_SERVER_OK`。联动场景还要核对 `TEA_OK` 中两个可选模组的实际状态。
- 使用开发测试世界 diary-validation 运行 `runClientSmoke -I <工程根目录>/scripts/painting-client.gradle`。确认 `ACCESSORY_TOOLTIPS_OK` 和 `PAINTING_CLIENT_OK`。同一工程的客户端和服务端专项应依次运行，避免覆盖彼此的 smoke 类目录。
- 测试覆盖默认与自定义 KubeJS 查询，三种可选依赖组合，独立开发服伤害和奖励，以及开发客户端登录后用第二份参数验证描述更新与断开复原。未做多人长时压力测试。
