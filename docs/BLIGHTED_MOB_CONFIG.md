# 秽鬼生物配置

Forge 1.20.1 与 NeoForge 1.21.1 在首次启动时生成 `config/purified_undead-blighted-mobs.properties`。用 UTF-8 编辑，保存后重启。联机时建议两端使用相同配置。服务器决定生物的实际属性和伤害。缺失或超出范围的数值按对应默认值处理，无需删除已有文件。王城骑士僵尸沿用 `purified_undead-royal-knight.properties`。

- 基础生命用于新生成的个体。手动和雨中转化保留受伤比例，原个体的基础生命与固定数值加成按比例折算，乘法加成保留。国王和傀儡使用各自的固定基础生命。马与驴使用倍率以保留个体差异。转化前已致死的村民和鸡仍以满血出现。
- 伤害倍率对伤害来源归属于该生物的攻击生效，包含其原有攻击加成。召唤物自行造成的伤害和无主的持续伤害不计入。监守者的落地冲击和单次肉鞭先按攻击力乘各自倍率，再应用总伤害倍率。
- 生命配置不会在每次读档时重置个体属性。旧版使用默认 1000 点基础生命的秽鬼监守者第一次读档时按剩余比例升级。例如原来为 375/1000，使用新默认值后为 750/2000。其他已保存的自定义基础生命保留。
- 秽鬼监守者在自身的生命读取中支持超过 1024 点的生命，保留原版属性修饰符的运算顺序，不改变其他生物的上限。联动模组请读取实体的 `getMaxHealth()` 或 `getAttributeValue(Attributes.MAX_HEALTH)`。直接读取底层 `AttributeInstance.getValue()` 的工具仍可能显示原版上限。

## 配置项

Forge 有 38 项，NeoForge 另有秽鬼沼骸的 2 项。所有倍率均为直接乘数，1 表示原值。

| 键 | 默认值 | 范围 | 用途 |
| --- | --- | --- | --- |
| `blighted_warden.maxHealth` | 2000 | 1–1,000,000 | 秽鬼监守者基础生命 |
| `blighted_warden.damageMultiplier` | 1 | 0–16 | 秽鬼监守者伤害倍率 |
| `blighted_warden.slamMultiplier` | 1 | 0–16 | 秽鬼监守者落地冲击倍率 |
| `blighted_warden.whipMultiplier` | 0.4 | 0–16 | 秽鬼监守者单次肉鞭倍率 |
| `blighted_shroom.maxHealth` | 12 | 1–1024 | 秽鬼菇基础生命 |
| `blighted_shroom.damageMultiplier` | 1 | 0–16 | 秽鬼菇法球伤害倍率 |
| `blighted_treant.maxHealth` | 40 | 1–1024 | 秽鬼树精基础生命 |
| `blighted_treant.damageMultiplier` | 1 | 0–16 | 秽鬼树精挥臂伤害倍率 |
| `blighted_golem.maxHealth` | 200 | 1–1024 | 秽鬼傀儡基础生命 |
| `blighted_golem.damageMultiplier` | 1 | 0–16 | 秽鬼傀儡伤害倍率 |
| `blighted_king.maxHealth` | 100 | 1–1024 | 秽鬼国王基础生命 |
| `blighted_king.damageMultiplier` | 1 | 0–16 | 秽鬼国王伤害倍率 |
| `blighted_zombie.maxHealth` | 30 | 1–1024 | 秽鬼僵尸基础生命 |
| `blighted_zombie.damageMultiplier` | 1 | 0–16 | 秽鬼僵尸伤害倍率 |
| `blighted_skeleton.maxHealth` | 30 | 1–1024 | 秽鬼骷髅基础生命 |
| `blighted_skeleton.damageMultiplier` | 1 | 0–16 | 秽鬼骷髅伤害倍率 |
| `blighted_drowned.maxHealth` | 30 | 1–1024 | 秽鬼溺尸基础生命 |
| `blighted_drowned.damageMultiplier` | 1 | 0–16 | 秽鬼溺尸伤害倍率 |
| `blighted_husk.maxHealth` | 30 | 1–1024 | 秽鬼尸壳基础生命 |
| `blighted_husk.damageMultiplier` | 1 | 0–16 | 秽鬼尸壳伤害倍率 |
| `blighted_stray.maxHealth` | 30 | 1–1024 | 秽鬼流浪者基础生命 |
| `blighted_stray.damageMultiplier` | 1 | 0–16 | 秽鬼流浪者伤害倍率 |
| `blighted_villager.maxHealth` | 30 | 1–1024 | 秽鬼村民基础生命 |
| `blighted_villager.damageMultiplier` | 1 | 0–16 | 秽鬼村民伤害倍率 |
| `blighted_pillager.maxHealth` | 48 | 1–1024 | 秽鬼掠夺者基础生命 |
| `blighted_pillager.damageMultiplier` | 1 | 0–16 | 秽鬼掠夺者伤害倍率 |
| `blighted_vindicator.maxHealth` | 48 | 1–1024 | 秽鬼卫道士基础生命 |
| `blighted_vindicator.damageMultiplier` | 1 | 0–16 | 秽鬼卫道士伤害倍率 |
| `blighted_witch.maxHealth` | 52 | 1–1024 | 秽鬼女巫基础生命 |
| `blighted_witch.damageMultiplier` | 1 | 0–16 | 秽鬼女巫伤害倍率 |
| `blighted_spider.maxHealth` | 24 | 1–1024 | 秽鬼蜘蛛基础生命 |
| `blighted_spider.damageMultiplier` | 1 | 0–16 | 秽鬼蜘蛛伤害倍率 |
| `blighted_bogged.maxHealth` | 24 | 1–1024 | 秽鬼沼骸（仅 1.21.1）基础生命 |
| `blighted_bogged.damageMultiplier` | 1 | 0–16 | 秽鬼沼骸（仅 1.21.1）伤害倍率 |
| `blighted_pig.maxHealth` | 20 | 1–1024 | 秽鬼猪基础生命 |
| `blighted_cow.maxHealth` | 20 | 1–1024 | 秽鬼牛基础生命 |
| `blighted_sheep.maxHealth` | 16 | 1–1024 | 秽鬼羊基础生命 |
| `blighted_chicken.maxHealth` | 8 | 1–1024 | 秽鬼鸡基础生命 |
| `blighted_horse.healthMultiplier` | 2 | 0.1–16 | 秽鬼马生命倍率 |
| `blighted_donkey.healthMultiplier` | 2 | 0.1–16 | 秽鬼驴生命倍率 |
