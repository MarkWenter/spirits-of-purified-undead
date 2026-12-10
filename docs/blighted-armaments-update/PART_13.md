# 秽鬼武装第十三步 · 王下骑士秽鬼僵尸

开发版 `1.3.0-armaments.13.3`，适用于 Forge 1.20.1 与 NeoForge 1.21.1。

## 获取与掉落

佩戴古老民族之契后，对普通秽鬼僵尸再次使用一份怨念污秽，即可将它转化为王下骑士秽鬼僵尸（`purified_undead:royal_knight_zombie`）。从原版普通僵尸开始需要两份怨念污秽，每次交互成功消耗一份。骑士没有自然生成条目。溺尸、尸壳等其他变种沿用各自的转化规则。

转化保留原实体的生命比例。骑士默认最大生命为 200，基础攻击力为 10，武器另计。右手持息金剑，左手持盾，生成时随机穿戴 2 至 4 件不同部位的息金甲胄。每件甲胄独立判定附魔，默认概率为 25%。

王下骑士沿用普通秽鬼僵尸的战利品表，包括原有的罪人镣铐掉落判定，并额外掉落一把破落骑士之剑。抢夺对这把断剑的数量没有影响。环境击杀同样适用，生物掉落受 `doMobLoot` 控制。

## 战斗与动作

| 剑招 | 默认伤害倍率 | 命中帧（20 刻／秒） | 整段动作 |
| --- | ---: | ---: | ---: |
| 横斩 `sweep` | 1.00 | 第 11 刻 | 25 刻 |
| 直刺 `thrust` | 0.85 | 第 9 刻 | 22 刻 |
| 重劈 `cleave` | 1.45 | 第 12 刻 | 24 刻 |

骑士随机选起手剑招，此后轮换三招。每次挥剑有一次命中机会，服务端在命中帧检查原目标的存活、距离、朝向和视线。招式结束后默认再休整 36 刻。持有完整盾牌时能格挡来自正面的可格挡攻击。格挡使用副手盾的实际耐久，盾破后会有独立的失衡动作，读档保留盾的实际状态。来自背后的打击、穿透箭及原版绕过盾牌的伤害可以命中骑士。

骑士与普通秽鬼僵尸共用 `purified_undead:textures/entity/blighted/zombie/zombie.png`。肘、腕、膝和踝分别驱动四肢，盔甲随实际装备显示。Blockbench 工程包含闲置、巡行、持剑待战、接敌行走、整备、横斩、直刺、重劈、举盾、收盾和碎盾十一段动作。[打开可编辑模型](royal_knight_zombie.bbmodel)

没有攻击目标时，骑士的右手自然垂在体侧，剑尖略朝前下方，巡行时随手臂前后摆动。取得目标后，骑士屈肘将剑柄抬到胸前右侧，剑尖朝前上方，约高出水平线 46°。接敌行走和收招时都采用这个架势。垂手和架防时剑身宽面朝向左右两侧。

从 `.13.3` 起，骑士站立时双脚分开约一肩宽，前后略微错开。巡行和追敌时双脚各走一侧，支撑脚踩住地面，另一只脚提起向前迈。横斩先从持剑侧引剑，翻腕压平剑身，剑尖随前臂从右向左扫过身前，在第 11 刻经过目标方向。直刺先屈肘收剑，再迈右脚、前倾送肩，在第 9 刻伸剑到位，随后撤步收回架势。

从 `.13.2` 起，王下骑士手中的息金剑以握柄为中心等比放大，较上一版长约 24%。该尺寸只用于骑士手中装备的息金剑。

重劈先迈右脚举剑，前脚落稳后压髋、俯身，将剑劈向前下方，再撤步复位。`.13.1` 将这招的命中时间从起手后 0.9 秒提前到 0.6 秒，整段从 1.7 秒缩短到 1.2 秒。

## 配置与 KubeJS

实例首次启动会创建 `config/purified_undead-royal-knight.properties`，修改后重启游戏或服务端。

| 配置项 | 默认值 | 用途 |
| --- | ---: | --- |
| `maxHealth`、`baseAttackDamage` | 200、10 | 最大生命和持剑前的攻击力 |
| `sweepMultiplier`、`thrustMultiplier`、`cleaveMultiplier` | 1、0.85、1.45 | 各招对实际近战伤害的倍率 |
| `recoveryTicks` | 36 | 完成攻击动画后的休整时间 |
| `shieldWearMultiplier` | 1 | 格挡时用于计算盾牌耐久消耗的伤害倍率 |
| `minArmorPieces` | 2 | 随机甲胄的最低件数，可选 2 至 4 |
| `armorEnchantChance` | 0.25 | 每件甲胄独立获得随机附魔的概率 |

KubeJS 的 `server_scripts` 可使用当前实体的动作查询和独立招式倍率。下面的示例把新生成骑士的重劈调整为 1.6 倍。调整写入该实体的存档，可传入 0 至 16 的有限数值。

```js
const KnightApi = Java.loadClass('dev.purifiedundead.api.PurifiedUndeadScripts')

EntityEvents.spawned('purified_undead:royal_knight_zombie', event => {
  const knight = event.entity
  KnightApi.setRoyalKnightAttackMultiplier(knight, 'cleave', 1.6)
  const multiplier = KnightApi.royalKnightAttackMultiplier(knight, 'cleave')
  const action = KnightApi.royalKnightAction(knight)
})
```

`royalKnightAction` 可返回 `ready`、`draw`、`sweep`、`thrust`、`cleave`、`guard`、`lower_shield` 或 `shield_break`。在 `ready` 状态下，客户端根据攻击目标和移动状态选用对应姿势。对其他实体，动作查询返回空字符串。无效的招式倍率查询返回 `-1`，写入失败返回 `false`。
