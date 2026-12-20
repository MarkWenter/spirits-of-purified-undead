# Spirits of Purified Undead · 涤净亡魂

**Minecraft 1.20.1 Forge · Minecraft 1.21.1 NeoForge**

[中文](#中文) · [English](#english)

## 中文

《涤净亡魂》是以《ENDER LILIES》为灵感的非官方 Minecraft 同人模组。与古老民族缔结契约，寻找八组不死战士，净化他们的污秽。你能借西丽亚与西丽德的力量在空中再跳一步，也能让费林从身旁的光点中出剑，接上你的近战连击。

[武器用法与奥义配方](docs/blighted-armaments-update/README.md) · [1.3.0 更新说明](docs/RELEASE_V130.md) · [配置与指令](docs/COMMANDS_AND_CONFIG.md) · [扩展接口](docs/ADDON_API.md)

### 1.3.0 · 秽鬼武装

在矿道里被堵住了，先向身前放一片孢子云。等第一只僵尸走进来，再用花之魔女卷起花瓣。两团雾会合成一场花风毒雾，把挤在洞口的怪物困住。隔着石墙，你还能听到下一批怪物的脚步声。换上异变的守卫，蓄力，朝声音传来的方向松手。

1.3.0 加入 **17 件秽鬼武器、8 种秽鬼奥义**，共 **50 件新物品**。从秽鬼身上收集材料，找《白巫女手记》查配方。新武器可以直接拿来用，八招奥义也都能在本体里学会。

### 17 件秽鬼武器

**两把杖有两种配合。** 临场先后施放，能让毒雾和花瓣融合，队友也可以帮你完成。想让雾里打出的伤害反过来救你，就把菌之魔术师、纯净触碰、花之魔女从上往下摆成一列，做成「蕈与花」。

#### 从空中打到地面

| | 武器 | 用法 |
| --- | --- | --- |
| ![](src/main/resources/assets/purified_undead/textures/item/half_blighted_criminal.png) | **半秽变的罪犯** | 主手持弯刀，在空中或水里按冲刺键。沿视线突进，两道交叉刀光会斩中沿途目标。冷却 10 秒，换手或收回背包仍继续计时。佩戴西丽亚与西丽德时，空中优先用姐妹的冲刺。 |
| ![](src/main/resources/assets/purified_undead/textures/item/forbidden_warrior.png) | **禁区的战士** | 主手持爪，离地后松开再按跳跃键，向上跃起，爪痕沿途撕过身边的目标。落地前只能借力一次，切换物品也不会重置。戴着西丽亚与西丽德时先用姐妹的二段跳，再按一次才用利爪起跳。 |
| ![](src/main/resources/assets/purified_undead/textures/item/one_eyed_kings_shield.png) | **单眼的王之盾** | 这把双手重剑要在空中使用。滞空 0.2 秒后急坠，落地震开一圈冲击波。成功下砸可免去这次摔伤。 |
| ![](src/main/resources/assets/purified_undead/textures/item/cliff_village_chief.png) | **悬崖村的村长** | 召出村长，沿抛物线飞扑，双爪砸向落点。落地时两侧喷起焰浪，7×7 格内造成 20 点伤害。冷却 30 秒，不会破坏方块。 |

#### 流星锤、剑影与盾反

| | 武器 | 用法 |
| --- | --- | --- |
| ![](src/main/resources/assets/purified_undead/textures/item/guardian_siegrid.png) | **守护者西丽德** | 平地出手，流星锤留在原地横扫。跳起来用，锤头会改为竖转，沿面朝方向向前推进 3 格。 |
| ![](src/main/resources/assets/purified_undead/textures/item/guardian_chief.png) | **守护者之长** | 用守护者西丽德合成。长链从身前约 2 格处甩开，刺锤沿半径 11 格的斜弧疾扫 3 秒。挥速约为短链锤的两倍，每次命中造成 8 点基础伤害，并附加 5 秒流血 II。流血可以致死。 |
| ![](src/main/resources/assets/purified_undead/textures/item/fallen_sentinel.png) | **异变的守卫** | 按住使用键蓄力，松手送出一道旋转的剑影。剑影飞行 10 格，能穿过墙壁。蓄力 0.45 秒即可出手，可以继续按住瞄准。剑影按武器伤害结算，发射消耗 1 点耐久。 |
| ![](src/main/resources/assets/purified_undead/textures/item/dark_executioner.png) | **暗部的执行人** | 长按蓄力，松手时，斧影会在视野内最近的可见目标背后出现，向下劈落。索敌距离 16 格。蓄力 0.45 秒后可一直按住，等目标露出再松手。 |
| ![](src/main/resources/assets/purified_undead/textures/item/hidden_subject.png) | **隐藏的实验体** | 用实验缸的碎片做成的盾牌。成功挡下一击时，震荡波从盾面向外扩散，打击半径 5 格内的目标。 |

#### 渡鸦、魔犬与齐射

| | 武器 | 用法 |
| --- | --- | --- |
| ![](src/main/resources/assets/purified_undead/textures/item/western_merchant.png) | **西方商人** | 摇铃唤来渡鸦。它悬停在你前上方，转身追随你的移动，自动向敌怪连射两枚魔弹。再摇一次铃便会飞走。 |
| ![](src/main/resources/assets/purified_undead/textures/item/castle_town_maiden.png) | **城下的少女** | 吹哨唤来魔犬。它像驯服的狼一样跟随、护主，主动扑咬敌怪。再吹一次召回身旁，潜行吹哨解除召唤。 |
| ![](src/main/resources/assets/purified_undead/textures/item/elder_crypt_keeper.png) | **古老的墓穴守卫** | 半秒内先后抛出 8 枚魔炮弹。每枚在落点半径 2 格内造成 6 点基础伤害，附加 1 分钟虚弱 I。 |
| ![](src/main/resources/assets/purified_undead/textures/item/fallen_archer.png) | **堕落的弓手** | 像原版弓一样拉弦。没拉满时射出一箭，拉满后七箭沿竖直方向散开，初速各不相同。同一轮有多箭命中一个目标时，伤害分别结算。每次放箭消耗 1 点，最多储存 180 点，支持无限。 |

#### 花、孢子与腐龙的吐息

| | 武器 | 用法 |
| --- | --- | --- |
| ![](src/main/resources/assets/purified_undead/textures/item/fungal_sorcerer.png) | **菌之魔术师** | 向前铺开 6×6 格孢子云，持续 20 秒。每轮造成 6 点中毒伤害，并施加 4 秒缓慢 III。 |
| ![](src/main/resources/assets/purified_undead/textures/item/floral_witch.png) | **花之魔女** | 卷起 6×6 格的凋零花瓣旋风，持续 5 秒。每轮造成 6 点凋零伤害，受击者被困在花瓣间。与孢子云融合后，两片区域合为一片 6×6 格、持续 20 秒的花风毒雾。每轮最多各造成 12 点中毒和凋零伤害，同时定身、减速。伤害归后出手的人。 |
| ![](src/main/resources/assets/purified_undead/textures/item/fungi_and_flowers.png) | **蕈与花** | 把两把杖与纯净触碰合成，便能直接放出 9×9 格的金色花雾，持续 30 秒。雾里非友方实际损失的生命有一半返还给你，队友造成的伤害也算。每轮最多各造成 20 点中毒和凋零伤害并定身。你和雾中友方反复获得持续 5 秒的「遥远的思念」，每次消耗这层保护可抵消一次伤害或一个负面状态。 |
| ![](src/main/resources/assets/purified_undead/textures/item/rot_dragon_orphan.png) | **腐龙的孤儿** | 吹响号角，腐龙从前上方仰头吐雾。龙影很快散去，13×13 格的红灰色迷雾会留下整整一分钟。每半秒造成 1 点魔法伤害，叠加并刷新持续 5 秒的「蚀腐」。每级使减伤降低 10 个百分点。减伤降到零以下时，目标将承受额外伤害。 |

渡鸦和魔犬会自己寻找敌怪。大范围攻击和沿途斩击会波及中立与被动生物，记得离自家牧场远一些。队友和受保护的驯服伙伴可免受这些攻击。

符合费林协同条件时，近战武器的特殊攻击也能接出协同斩击。佩戴西丽亚与西丽德，两把流星锤还会享受协同攻击增伤。

两把流星锤、古老的墓穴守卫、悬崖村的村长、菌之魔术师、花之魔女、蕈与花和腐龙的孤儿各有 9 次使用机会，堕落的弓手有 180 次。耗尽后物品仍在，放在物品栏里每 30 秒恢复 1 点。剑、斧和盾使用各自的装备耐久。

### 魔女之书与八种秽鬼奥义

如果只想先试一招，在密辛残卷的上下左右各放一颗绿宝石，就能做出渎王贯枪。先用花之魔女把怪物留在原地，再顺着它们站成的一条线蓄力。光束持续四秒，站在射线上的同一个目标最多会被打中八次。

**只装本体**　用八张纸围住一份解语密文文本，做成密辛残卷，再把残卷制成想用的奥义卷轴。手持污秽侵蚀的魔女之书，轻按使用键打开八槽轮盘，放入卷轴，点选槽旁的印记。关上轮盘后长按使用键约 0.4 秒，施放选中的一招。每招独立冷却，按五级计算。

**装有铁之咒语**　新合成的魔女之书有十个法术槽，八招已作为五级猩红卷轴装在书里。可在法术台取下，换到别的书上，空出的两格留给自己的搭配。也可以走猩红卷轴的制作路线，在奥术铁砧上将卷轴升到十级。

佩戴这本书，八招实战等级提高 2 级，另有 15% 猩红法术强度、25% 法术抗性和 300 点最大法力值。举个例子，七级渎王贯枪戴书后按九级施放，能让敌人减速。想让这束光穿透护甲，仍要佩戴尤里乌斯。

下列冷却为五级默认值。每招的伤害都随契约护身符等级成长。卷轴升级或戴书获得的实战等级，每升一级都在上一级的基础上再提高 10% 伤害。战士加成需要实际佩戴对应的不死战士饰品。

| | 奥义 | 冷却 | 出招与战士加成 |
| --- | --- | --- | --- |
| ![](src/main/resources/assets/purified_undead/textures/item/thorn_cleave.png) | **掠荆刺斩** | 3 秒 | 向前纵劈 4 格，剑尖触地时荆棘绽开。只结算一击，按费林协同攻击计算，可享受对应增伤与暴击。 |
| ![](src/main/resources/assets/purified_undead/textures/item/lions_blood_roar.png) | **狮血吼** | 4 秒 | 蓄势 0.3 秒，向四周震出四道半球形血波，初始半径 8 格。佩戴格洛特，每次命中附加 3 秒眩晕。 |
| ![](src/main/resources/assets/purified_undead/textures/item/blasphemous_lance.png) | **渎王贯枪** | 7 秒 | 蓄力 1.5 秒，向前贯穿 16 格。光束截面 3×3 格，持续 4 秒，每半秒命中一次。佩戴尤里乌斯可穿透护甲。光束结束才开始冷却。 |
| ![](src/main/resources/assets/purified_undead/textures/item/cleansing_needle_rain.png) | **涤罪刺雨** | 6 秒 | 身前的刃轮向前 10 格连发九轮飞刺，每轮四枚，沿途逐枚判定。佩戴海尼尔，单刺伤害提高 25%，附加 30 秒虚弱 V。 |
| ![](src/main/resources/assets/purified_undead/textures/item/blighted_howl.png) | **秽鬼嚎叫** | 6 秒 | 脚下展开半径 4.5 格的印记，血焰沿圆周升起。让敌人站在火线上。佩戴西丽亚与西丽德时，圈内的你和友方会按各自最大生命值的 10% 乘以等级倍率恢复生命，另获 50 秒力量 IV。 |
| ![](src/main/resources/assets/purified_undead/textures/item/blighted_orbs.png) | **污秽魔珠** | 3 秒 | 十颗魔珠在身前散开，各自追踪目标，入水也不减速。佩戴伊莱恩，命中叠加「血珠易伤」，每层使目标承伤增加 10%，上限 50 层，叠加时刷新至 20 秒。 |
| ![](src/main/resources/assets/purified_undead/textures/item/wolf_slam.png) | **狂狼崩砸** | 4 秒 | 向前方约 3.5×3.5 格连砸五次。佩戴「狼」，每命中一个目标便恢复自身最大生命值的 5%，同一击打中多只也分别计算。 |
| ![](src/main/resources/assets/purified_undead/textures/item/wraith_talons.png) | **厉鬼裂壤刺** | 180 秒 | 蓄势 0.4 秒，利爪从前方第 1 格到第 5 格依次破土。每个目标只受一次伤害。佩戴法腾，命中的生物会额外结算一次战利品表，无须等它死亡。 |

其他成长效果、伤害系数与全部卷轴配方见[奥义详解](docs/blighted-armaments-update/README.md#魔女之书与八种秽鬼奥义)。

### 王下骑士与六种新掉落

**王下骑士秽鬼僵尸**不会自然生成。佩戴古老民族之契，对普通秽鬼僵尸再使用一份怨念污秽。它有 200 点生命，手持息金剑与盾，身穿两到四件可能带附魔的息金甲胄。正面出手容易被它挡住。看准横斩、直刺和重劈的收招，绕到侧面或等它碎盾再上。

击败它必得一把破落骑士之剑。把断剑放进工作台正中，上放无头的骑士，下放禁区的战士，左放异变的守卫，右放暗部的执行人，就能合成单眼的王之盾。

| 新材料 | 来源 | 未附抢夺时 |
| --- | --- | --- |
| 实验污泥 | 秽鬼溺尸 | 1–3 |
| 残烛 | 秽鬼村民、秽鬼傀儡 | 1–3 |
| 脏雪 | 秽鬼流浪者 | 1–3 |
| 罪人的镣铐 | 普通秽鬼僵尸、普通秽鬼骷髅，王下骑士也保留这次判定 | 40% 掉落 1–2 |
| 污秽枝条 | 秽鬼掠夺者、秽鬼女巫、秽鬼沼骸（仅 1.21.1） | 1–2 |
| 破落骑士之剑 | 王下骑士秽鬼僵尸 | 固定 1 把，抢夺不增加数量 |

### 息金、无垢与两处旧配方变更

把自己放下的普通金矿石留在主世界露天，经历连续 10 秒污秽降水便能转化。挖出的息金可用熔炉或高炉炼成锭，也可用八枚金锭围住怨念污秽合成八枚息金锭。用净化弧钢和锻造模板升级息金装备，能做出五种无垢工具和四件无垢甲胄。旧配方中的下界合金甲胄已换成对应的息金甲胄。

无垢剑命中会封禁目标的一项增益，默认持续三分钟，可用牛奶解除。秽鬼之守护改在工作台中列从上往下放纯净触碰、无垢剑、下界合金锭合成。

锻造路线、无垢工具和 Tetra 词条的具体效果见[装备说明](docs/blighted-armaments-update/README.md#息金无垢与两处旧配方变更)。

Tetra 将息金锭与净化弧钢识别为金属材料。息金组件沿用黄金属性，带「秽息」的装备拿在任一手中或穿在身上，露天淋到污秽降水就会逐渐修复。净化弧钢沿用钻石属性，近战命中可触发与无垢剑相同的「无垢」。

《白巫女手记》补齐武器配方、材料来源、奥义和旧装备的新获取方式。JEI 增加了秽鬼化、遥远的思念、流血、蚀腐等状态的说明。整合包可通过配置文件调整新装备、奥义和王下骑士的数值，并使用 KubeJS 查询和扩展相关玩法。天气和奥义渲染、饰品检查与矿石转化追踪减少了重复运算和临时对象分配。

### 从第一本手记开始

初次进入世界时，翻开《白巫女手记》。遗失后，用一本书和一枚污秽碎片无序合成即可补做。用碎片合成怨念污秽，再酿造秽鬼灵药。在秽鬼化状态下经历死亡与重生，就能走上缔结契约的路线。极限模式另有一次性的保命机制。生存模式下，古老民族之契一旦佩戴便不能卸下。

在手记里查战士的获取和净化条件。提升护身符等级会增强奥义。想进一步强化战士，可以把他们的追忆装进另一本书《莉莉手记》，再把它佩戴到流浪日志栏。

### 安装与旧存档

| Minecraft | 加载器 | Java | Curios API | GeckoLib | Patchouli |
| --- | --- | --- | --- | --- | --- |
| 1.20.1 | Forge 47.3.22+（47.x） | 17 | 5.12.1+（5.x） | 4.8.2+（4.x） | 84+ Forge |
| 1.21.1 | NeoForge 21.1.219+（21.1.x） | 21 | 9.4.2+（9.x），跳过 9.5.0 | 4.8.2+（4.x） | 92+ NeoForge |

升级前备份世界与配置，客户端和服务端同步替换旧版 JAR。息金已并入本体。旧附属 Spirits of Expand 的方块与物品不会自动改用本体的注册名，移除附属前请在存档副本里检查。

Curios API、GeckoLib 和 Patchouli 为必需前置。建议同时安装 Apothic Attributes 与 Placebo 以获得完整属性效果。铁之咒语为可选联动，最低版本为 Forge 2.1.0 或 NeoForge 3.4.4。Forge 上的铁之咒语 2.1.0 与 Tetra 6.9.0 有冲突。需要同时启用这两个模组时，可搭配铁之咒语 3.15.4 和 Tetra 6.9.0。

---

## English

Spirits of Purified Undead is an unofficial Minecraft fan mod inspired by ENDER LILIES. Form the Ancient Contract and cleanse the blight of eight groups of fallen warriors. Silva & Siegrid can give you another jump in midair, while Ferin sends a slash from the wisp at your shoulder to follow your melee strikes.

[Weapon and scroll guide](docs/blighted-armaments-update/README.md#english) · [1.3.0 release notes](docs/RELEASE_V130.md#english) · [Commands and settings](docs/COMMANDS_AND_CONFIG.md) · [Add-on API](docs/ADDON_API.md)

### 1.3.0 · Blighted Armaments

When the tunnel fills with zombies, lay down a cloud of spores. Wait for the first one to step inside, then stir up petals with the Floral Witch. The fields merge into a storm that pins the pack at the entrance. Still hear footsteps behind the stone? Draw the Mutated Sentinel, charge it and let the blade fly through the wall.

Version 1.3.0 adds **17 Blighted weapons and 8 ultimate spells** among **50 new items**. Hunt Blighted mobs for materials and look up the recipes in the White Witch’s Diary. All eight spells are playable with the base mod.

### 17 Blighted weapons

**Two staves, two combinations.** Cast the spells separately to merge petals and spores in the field, alone or with a friend. To turn damage inside the mist into healing, craft Fungi and Flowers by stacking Fungal Sorcerer, Pure Touch and Floral Witch in one column, in that order.

#### Fighting in the air

| | Weapon | In play |
| --- | --- | --- |
| ![](src/main/resources/assets/purified_undead/textures/item/half_blighted_criminal.png) | **Half-Blighted Criminal** | Hold the curved blade in your main hand and press Dash in the air or in water. You surge along your line of sight, cutting through targets with two crossing slashes. The 10 s cooldown runs even when you put the blade away. Silva & Siegrid’s air dash takes priority if available. |
| ![](src/main/resources/assets/purified_undead/textures/item/forbidden_warrior.png) | **Warrior of the Forbidden Land** | With the claws in your main hand, release Jump and press it again in midair to rake upward as you rise. You get one claw jump per landing. Swapping items won’t reset it. If you wear Silva & Siegrid, their double jump comes first. Press Jump once more for the claws. |
| ![](src/main/resources/assets/purified_undead/textures/item/one_eyed_kings_shield.png) | **One-Eyed King's Shield** | Use this two-handed greatsword in midair. After a 0.2 s pause you plunge, sending out a shockwave on impact. A successful slam cancels fall damage for that landing. |
| ![](src/main/resources/assets/purified_undead/textures/item/cliff_village_chief.png) | **Cliff Village Chief** | The Chief leaps in an arc and slams both claws down. Flames erupt on either side as the impact deals 20 damage across a 7×7 area. It leaves blocks intact and has a 30 s cooldown. |

#### Two flails, a shield and two spectral attacks

| | Weapon | In play |
| --- | --- | --- |
| ![](src/main/resources/assets/purified_undead/textures/item/guardian_siegrid.png) | **Guardian Siegrid** | On the ground the flail circles the spot where you cast it. In the air it spins vertically and travels 3 blocks forward. |
| ![](src/main/resources/assets/purified_undead/textures/item/guardian_chief.png) | **Chief Guardian** | Craft this from Guardian Siegrid. The spiked head swings for 3 s on an 11-block chain anchored about 2 blocks ahead of you. It circles about twice as fast as Siegrid’s flail. Each hit deals 8 base damage and inflicts Bleeding II for 5 s. Bleeding can kill. |
| ![](src/main/resources/assets/purified_undead/textures/item/fallen_sentinel.png) | **Mutated Sentinel** | Hold Use and release to launch a spinning spectral blade. It travels 10 blocks, even through walls. It is ready after 0.45 s. Keep holding to aim. Firing deals weapon damage and costs 1 durability. |
| ![](src/main/resources/assets/purified_undead/textures/item/dark_executioner.png) | **Dark Executioner** | Hold Use to charge. On release, a phantom axe drops behind the nearest visible target in your field of view. It searches up to 16 blocks ahead. After 0.45 s you can keep holding until your target comes into view. |
| ![](src/main/resources/assets/purified_undead/textures/item/hidden_subject.png) | **Hidden Test Subject** | A shield made from a shattered tank. Block a blow to send a shockwave from its face, hitting targets within 5 blocks. |

#### Companions and volleys

| | Weapon | In play |
| --- | --- | --- |
| ![](src/main/resources/assets/purified_undead/textures/item/western_merchant.png) | **Western Merchant** | Ring the bell to call a raven. It hovers just above and ahead of you, turns as you move and fires pairs of magic bolts at hostiles. Ring again to dismiss it. |
| ![](src/main/resources/assets/purified_undead/textures/item/castle_town_maiden.png) | **Castle Town Maiden** | Blow the whistle to call a hound. It follows like a tame wolf, defends you and lunges at hostiles. Use again to recall it, or sneak and use to dismiss it. |
| ![](src/main/resources/assets/purified_undead/textures/item/elder_crypt_keeper.png) | **Elder Crypt Keeper** | Lob 8 shells in half a second. Each impact deals 6 base damage in a 2-block radius and inflicts Weakness I for a minute. |
| ![](src/main/resources/assets/purified_undead/textures/item/fallen_archer.png) | **Fallen Archer** | Draw it like a normal bow. Release early for a single arrow, or draw fully to fan out seven arrows vertically at different speeds. Several arrows in a volley can damage the same target. Each shot uses one of 180 charges. Infinity is supported. |

#### Petals, spores and dragon breath

| | Weapon | In play |
| --- | --- | --- |
| ![](src/main/resources/assets/purified_undead/textures/item/fungal_sorcerer.png) | **Fungal Sorcerer** | Spread a 6×6 cloud of spores for 20 s. Each pulse deals 6 poison damage and inflicts Slowness III for 4 s. |
| ![](src/main/resources/assets/purified_undead/textures/item/floral_witch.png) | **Floral Witch** | Raise a 6×6 vortex of withering petals for 5 s. Each pulse deals 6 Wither damage and roots targets it hits. Overlap it with spores to replace both fields with a 6×6 storm lasting 20 s. It roots and slows, dealing up to 12 poison and 12 Wither damage per pulse. The second caster gets credit. |
| ![](src/main/resources/assets/purified_undead/textures/item/fungi_and_flowers.png) | **Fungi and Flowers** | Combine the two staves with Pure Touch to raise a 9×9 golden mist for 30 s. Half of all health lost by non-allies inside heals you, including damage dealt by your teammates. Each pulse roots targets and deals up to 20 poison and 20 Wither damage. The mist refreshes Distant Longing on you and allies inside. Each 5 s ward is spent to cancel one hit or harmful effect. |
| ![](src/main/resources/assets/purified_undead/textures/item/rot_dragon_orphan.png) | **Orphan of the Rot Dragon** | Sound the horn. A dragon rears overhead, exhales and fades. Its red-gray mist covers 13×13 blocks for a full minute. Every half second the mist deals 1 magic damage and adds a stack of Corrosion, refreshing its 5 s duration. Each stack cuts damage reduction by 10 percentage points. Below zero, the target takes extra damage. |

The raven and hound hunt hostiles on their own. Sweeps, blasts and attacks that hit along a path can catch neutral and passive mobs, so give your livestock some room. Allies and friendly pets are protected.

Special melee hits can trigger Ferin’s follow-up slashes under the usual combo conditions. Wear Silva & Siegrid and both flails also benefit from follow-up damage bonuses.

Both flails, Elder Crypt Keeper, Cliff Village Chief, Fungal Sorcerer, Floral Witch, Fungi and Flowers and Orphan of the Rot Dragon hold 9 charges each. Fallen Archer holds 180. These items stay in your inventory when empty and recover one charge every 30 s. Swords, axes and shields use equipment durability.

### The Grimoire and eight ultimates

For a first spell, put an emerald on each side of the manuscript, above it and below it to make Blasphemous Lance. Use Floral Witch to pin a line of enemies and charge along that line. A target caught in the beam for all four seconds can take eight hits.

**Base mod**  Surround a Cipher Manuscript with eight sheets of paper to make a Secret Manuscript, then craft the scroll you want. Hold the Blight-Eroded Witch’s Grimoire and tap Use to open its eight-slot wheel. Insert a scroll and select the seal beside it. Close the wheel and hold Use for about 0.4 s to cast. Each spell has its own cooldown and casts at level 5.

**With Iron’s Spells ’n Spellbooks**  A newly crafted Grimoire has ten slots. Eight come filled with removable level 5 Blood spells, leaving two for your own picks. Take them out at the Inscription Table and move them to another book. You can also craft Blood scrolls and upgrade them to level 10 at the Arcane Anvil.

Equipping the Grimoire adds two effective levels to these eight spells, 15% Blood spell power, 25% spell resistance and 300 maximum mana. A level 7 Blasphemous Lance now casts at level 9 and slows targets. You still need Julius for armor penetration.

Cooldowns below are the level 5 defaults. All eight spells scale with your contract talisman. Each extra effective spell level multiplies the previous level’s damage by 1.1. A warrior’s special effect requires the matching accessory to be equipped.

| | Ultimate | Cooldown | Attack and warrior bonus |
| --- | --- | --- | --- |
| ![](src/main/resources/assets/purified_undead/textures/item/thorn_cleave.png) | **Thorn Cleave** | 3 s | Cut down a 4-block lane. Thorns burst out when the blade hits the ground. The single strike uses Ferin’s follow-up damage bonuses and critical hits. |
| ![](src/main/resources/assets/purified_undead/textures/item/lions_blood_roar.png) | **Lions Blood Roar** | 4 s | After 0.3 s, four domes of blood ripple outward in an 8-block radius. With Gerrod equipped, hits stun for 3 s. |
| ![](src/main/resources/assets/purified_undead/textures/item/blasphemous_lance.png) | **Blasphemous Lance** | 7 s | Charge for 1.5 s, then hold a 3×3 beam down a 16-block line for 4 s. It hits every half second. Julius lets it bypass armor. The cooldown begins when the beam ends. |
| ![](src/main/resources/assets/purified_undead/textures/item/cleansing_needle_rain.png) | **Cleansing Needle Rain** | 6 s | A spinning blade fires nine volleys of four needles over 10 blocks. Each needle hits along its path. Hoenir adds 25% damage per needle and inflicts Weakness V for 30 s. |
| ![](src/main/resources/assets/purified_undead/textures/item/blighted_howl.png) | **Blighted Howl** | 6 s | Fire rises along the edge of a circle with a 4.5-block radius. Keep enemies on the rim. With Silva & Siegrid equipped, you and allies inside heal for 10% of your respective maximum health times the level multiplier and gain Strength IV for 50 s. |
| ![](src/main/resources/assets/purified_undead/textures/item/blighted_orbs.png) | **Blighted Orbs** | 3 s | Ten orbs fan out, track targets independently and keep their speed underwater. Eleine adds Blood Orb Exposure. Each stack increases damage taken by 10%, up to 50 stacks. New stacks refresh the 20 s timer. |
| ![](src/main/resources/assets/purified_undead/textures/item/wolf_slam.png) | **Wolf Slam** | 4 s | Strike a 3.5×3.5 area ahead of you five times. With Ulv equipped, each target hit restores 5% of your maximum health, even if a single swipe hits several mobs. |
| ![](src/main/resources/assets/purified_undead/textures/item/wraith_talons.png) | **Wraith Talons** | 180 s | After 0.4 s, talons erupt in sequence from 1 to 5 blocks ahead. Each target takes one hit. Faden rolls a struck mob’s loot table once without waiting for it to die. |

See the [spell guide](docs/blighted-armaments-update/README.md#the-grimoire-and-eight-ultimates) for upgrades, damage coefficients and all eight scroll recipes.

### The Royal Knight and six new drops

**The Royal Knight Blighted Zombie** never spawns naturally. Equip the Ancient Contract and use another Blighted Spirit on an ordinary Blighted Zombie. The Knight has 200 health, a Breathgold Sword, a shield and two to four pieces of potentially enchanted Breathgold armor. Watch for its sweep, thrust and overhead chop. Move around the shield as it recovers or wait for the shield to break.

The Knight always drops one Ruined Knight’s Sword. Center it on a crafting table, with Headless Knight above, Warrior of the Forbidden Land below, Mutated Sentinel to the left and Dark Executioner to the right. The result is the One-Eyed King’s Shield.

| New material | Source | Without Looting |
| --- | --- | --- |
| Experimental Sludge | Blighted Drowned | 1–3 |
| Candle Stub | Blighted Villager or Blighted Golem | 1–3 |
| Dirty Snow | Blighted Stray | 1–3 |
| Sinner’s Shackles | Standard Blighted Zombie or Blighted Skeleton. The Royal Knight also gets this roll. | 40% chance of 1–2 |
| Blighted Twig | Blighted Pillager, Blighted Witch or Blighted Bogged (1.21.1 only) | 1–2 |
| Ruined Knight’s Sword | Royal Knight Blighted Zombie | Always 1, unaffected by Looting |

### Breathgold, Immaculate gear and two revised recipes

In the Overworld, expose a block of Gold Ore you placed to 10 continuous seconds of Blighted precipitation. Smelt the Breathgold you mine in a furnace or blast furnace. You can also surround a Blighted Spirit with eight Gold Ingots for eight Breathgold Ingots. Upgrade Breathgold gear with Purified Arcsteel and its smithing template for five Immaculate tools and four armor pieces. Existing Immaculate armor recipes now start with Breathgold armor instead of Netherite.

The Immaculate Sword seals one active buff on hit for three minutes. Milk clears the seal. To craft Blighted Guardian, place Pure Touch, an Immaculate Sword and a Netherite Ingot down the middle column, in that order.

The [equipment guide](docs/blighted-armaments-update/README.md#breathgold-immaculate-gear-and-two-revised-recipes) covers smithing, tool abilities and Tetra traits.

Tetra recognizes both new component materials as metals. Breathgold uses gold stats. Hold gear with Blighted Breath in either hand or wear it in Blighted precipitation to repair it. Purified Arcsteel uses diamond stats and grants the Immaculate Sword’s buff seal on melee hits.

The White Witch’s Diary now covers the new weapons, materials, ultimates and revised recipes. JEI explains effects such as Blight, Distant Longing, Bleeding and Corrosion. Pack makers can tune the equipment, spells and Royal Knight in configuration files and use the KubeJS integration. Weather and spell rendering, accessory checks and ore conversion tracking now do less repeated work and allocate fewer temporary objects.

### Your first diary

Open the White Witch’s Diary when you first enter a world. If you lose it, craft a book and a Blight Fragment together in any order. Turn fragments into a Blighted Spirit, brew a Blight Elixir and go through death and rebirth while blighted to begin the contract route. Hardcore has a one-time rescue for this step. In Survival, the Ancient Contract cannot be removed once equipped.

The Diary tells you how to find and purify each warrior. Raising your talisman level strengthens your ultimates. For further warrior bonuses, put their memories into a different book, Lily’s Diary, and wear it in the journal slot.

### Installation and existing worlds

| Minecraft | Loader | Java | Curios API | GeckoLib | Patchouli |
| --- | --- | --- | --- | --- | --- |
| 1.20.1 | Forge 47.3.22+ (47.x) | 17 | 5.12.1+ (5.x) | 4.8.2+ (4.x) | 84+ Forge |
| 1.21.1 | NeoForge 21.1.219+ (21.1.x) | 21 | 9.4.2+ (9.x), skip 9.5.0 | 4.8.2+ (4.x) | 92+ NeoForge |

Back up your world and configuration. Replace the old JAR on clients and servers together. Breathgold now ships with the base mod. Blocks and items from the older Spirits of Expand add-on keep their original IDs and do not migrate automatically. Check a copy of your world before removing the add-on.

Curios API, GeckoLib and Patchouli are required. Add Apothic Attributes and Placebo for full attribute support. Iron’s Spells ’n Spellbooks is optional, starting at 2.1.0 on Forge or 3.4.4 on NeoForge. On Forge, Iron’s 2.1.0 conflicts with Tetra 6.9.0. If you use both mods, pair Iron’s 3.15.4 with Tetra 6.9.0.

---

## 历次更新 / Previous releases

[1.2.1 · 纯净触碰](docs/RELEASE_V121.md) · [1.2 · 费林 / Ferin](docs/RELEASE_V120.md) · [1.1.1 hotfix](docs/RELEASE_V111_HOTFIX.md) · [1.1 · 污秽之雨 / Blighted Rain](docs/RELEASE_V110.md) · [1.0](docs/RELEASE_V100.md) · [早期版本 / Earlier releases](docs/HISTORY.md)

## 反馈与许可 / Feedback and credits

在 [GitHub Issues](https://github.com/MarkWenter/spirits-of-purified-undead/issues) 反馈时，请提供游戏、加载器与模组版本，说明复现步骤，分享日志前移除私人信息。

Please include your game, loader and mod versions and steps to reproduce when [reporting an issue](https://github.com/MarkWenter/spirits-of-purified-undead/issues). Remove personal details from logs before posting.

非官方同人作品，与原作权利方无隶属关系。An unofficial fan project, unaffiliated with the rights holders of ENDER LILIES. [署名与许可 / Credits and licenses](NOTICE.md)
