# 秽鬼武装更新 · 第十四步

开发版 1.3.0-armaments.14。Forge 1.20.1 和 NeoForge 1.21.1 共用物品 ID、模型、动作名称和默认数值。保留原有的悬崖村的少年、无头骑士、秽鬼之守护及其剑气。新武器沿用模组现有的创造模式物品栏入口。

## 合成与使用

下表每行按工作台从上到下的顺序列出三行材料。空位用「空」表示。全部走原版有序合成，接受原版的水平镜像匹配。

| 物品与注册名 | 上排 | 中排 | 下排 |
|---|---|---|---|
| 守护者西丽德 `guardian_siegrid` | 空、罪人的镣铐、铁块 | 罪人的镣铐、空、空 | 污秽枝条、空、空 |
| 西方商人 `western_merchant` | 空、残烛、空 | 污秽肉、可可豆、污秽肉 | 空、污秽肉、空 |
| 城下的少女 `castle_town_maiden` | 脏雪、残烛、脏雪 | 牛肉、污秽肉、羊肉 | 空、猪肉、空 |
| 菌之魔术师 `fungal_sorcerer` | 棕色蘑菇、残烛、红色蘑菇 | 空、污秽枝条、空 | 空、污秽枝条、空 |
| 古老的墓穴守卫 `elder_crypt_keeper` | 墓穴泞尘、线、墓穴泞尘 | 线、蜘蛛眼、线 | 墓穴泞尘、线、墓穴泞尘 |
| 堕落的弓手 `fallen_archer` | 空、木棍、线 | 污秽枝条、空、线 | 空、木棍、线 |

以上物品使用 `purified_undead` 命名空间。流星锤、菌杖、墓守各 9 次，弓 180 次。每次成功发动扣 1 次，耗尽保留物品。放在玩家物品栏每累计约 30 秒恢复 1 次。服务端默认按秒记录携带时间，离开物品栏后暂停。铃和哨无耐久。快速重复使用有 4 刻防抖，墓守在一轮发射期间锁定。

- 守护者西丽德在地面原地横旋，在空中沿施放方向竖旋并前进 3 格。持续 60 刻，锤头扫过目标时基础伤害 5。同一目标的命中间隔至少 10 刻。按剑附魔。施放时装备西丽亚与西丽德才进入费林协同伤害计算。渲染使用原有链锤网格，握柄领先、八节链环依次弯曲，红色残影沿锤头轨迹衰减。弧光不参与伤害判定。
- 西方商人使用一次召唤渡鸦，再次使用收回。渡鸦按随身光点的跟随算法移动，自动寻找 12 格内可见的敌对生物，每 30 刻发射两枚基础伤害 4 的魔弹，默认速度 0.72 格每刻。召唤时记录铃上的附魔。
- 城下的少女使用一次召唤魔犬，再次使用召回到身边，潜行使用解除。沿用驯服狼的跟随与护主行为，基础攻击在驯服狼上加 3。魔犬不可被选取或伤害，不参与碰撞推挤，阻止生物锁定。内部保留狼的生命属性以供 AI 使用，原版界面无血条。默认只维持所在区块的临时加载票，移动或离场释放。召唤物不写入世界存档。
- 菌之魔术师在前方形成 6×6 格孢子区，20 秒后消散。新雾成功生成后替换该玩家的旧雾。每 25 刻造成 6 点归属玩家的魔法伤害，沿用中毒的免疫判断和基础伤害保留 1 点生命的规则，同时施加 4 秒缓慢 III。
- 古老的墓穴守卫在 10 刻内抛出 8 枚魔炮弹，撞击点半径 2 格内敌对生物各受 6 点伤害，命中附加虚弱 I 60 秒。墓守和商铃接受除无限外的弓附魔，力量、冲击、火矢影响弹体。
- 堕落的弓手使用弓的拉弓和弹药规则。未满弓发射单箭，满弓沿竖直方向发射 7 支初速递减的箭。一次消耗 1 支弹药，额外箭矢不能正常回收。接受弓附魔，包括无限。物品栏为 16×16 图标，手持模型分为放松和三段拉弓。

## 配置和脚本

首次加载会创建 `config/purified_undead-spirit-weapons.properties`。重启后加载。建议服务器和客户端使用相同配置，尤其是耐久上限、旋转周期、半径和雾区尺寸。时间以游戏刻为单位，20 刻等于 1 秒。各项合法范围见 `SpiritConfig`，非法值会回退至默认值。

| 配置键 | 用途 |
|---|---|
| `repairTicks` | 携带恢复间隔 |
| `flailCharges / flailDamage / flailDuration / flailReach / flailTravel / flailPeriod / flailHitInterval` | 流星锤可用次数、伤害、持续时间、半径、空中位移、旋转周期、命中间隔 |
| `ravenDamage / ravenRange / ravenInterval / ravenSpeed` | 渡鸦伤害、搜索半径、双弹间隔、弹速 |
| `houndBonus / houndTicket` | 魔犬追加伤害、当前区块加载开关，0 关、1 开 |
| `cloudCharges / cloudSide / cloudDuration / cloudInterval / cloudDamage / slowTicks / slowLevel` | 菌杖次数、边长、持续时间、结算间隔、伤害、缓慢时间与等级 |
| `shellCharges / shellCount / volleyTicks / shellDamage / shellRadius / weakTicks / weakLevel` | 墓守次数、弹数、一轮发射时长、伤害、半径、虚弱时间与等级 |
| `bowCharges / bowArrows / bowSpread` | 弓耐久、满弓箭数、纵向总夹角（度） |

KubeJS 的 `server_scripts` 可通过下列入口调用。需要玩家的操作只在服务端主线程调用。脚本不参与普通玩家的使用流程，未安装 KubeJS 也能游玩。

```js
const Spirits = Java.loadClass('dev.purifiedundead.api.PurifiedUndeadScripts')

function restoreSpiritCharge(player) {
    const stack = player.getMainHandItem()
    const left = Spirits.spiritCharges(stack)
    if (left >= 0 && left < stack.getMaxDamage()) {
        return Spirits.setSpiritCharges(player, stack, left + 1)
    }
    return false
}

function recallRaven(player) {
    return Spirits.spiritActive(player, 'raven') && Spirits.dismissSpirit(player, 'raven')
}
```

- `spiritCharges(stack)` 对无耐久或非本组物品返回 -1。写入超过上限或低于 0 的次数会被拒绝。
- `spiritActive(player, name)` 与 `dismissSpirit(player, name)` 接受 `raven`、`hound`、`cloud` 或对应物品的短 ID。
- `useSpirit(player, offHand)` 触发指定手中的五种即时使用物品，沿用原本的冷却和次数检查。弓保持原版开始和结束拉弓的流程。

## 美术与回归

`castle_hound.bbmodel` 有 28 根骨骼，包含 idle、walk、run、bite。胸前少女的脸、发束位于独立骨骼下。魔犬走跑时肩、腰、骨盆、足部联动。扑咬先张口再前送闭合。

`merchant_raven.bbmodel` 有 23 根骨骼，包含 idle、flight、attack。翼根、肘、腕、内外飞羽和尾羽独立运动。两只召唤物各自使用独立图集。各面 UV 按模型面尺寸分配，牙齿和爪尖采用色块。弓的四份 Blockbench 工程为 `fallen_archer_0.bbmodel` 至 `fallen_archer_3.bbmodel`。

客户端验证覆盖 6 张配方、附魔限制、物品耗尽和恢复、双旋转模式、旧雾替换、8 发抛射、双弹命中、魔犬召回与解除、满弓七箭及弹药回收限制。运行实测使用临时客户端世界，交付包不包含自动化测试模组。
