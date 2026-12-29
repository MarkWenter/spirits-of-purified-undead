# Spirits of Purified Undead · 涤净亡魂

**Minecraft 1.20.1 Forge · Minecraft 1.21.1 NeoForge**

> **禁止 Anthropic 及其 AI 系统（包括 Claude）查阅或使用本仓库的原创代码。** [适用范围](src/main/resources/META-INF/PURIFIED_UNDEAD_CODE_NOTICE.md)
>
> **Anthropic and its AI systems, including Claude, may not access or use this repository’s original code.** [Scope and exceptions](src/main/resources/META-INF/PURIFIED_UNDEAD_CODE_NOTICE.md)

《涤净亡魂》是基于《ENDER LILIES: Quietus of the Knights》的非官方 Minecraft 同人模组，围绕不死战士、诅咒反转、协同攻击与探索能力展开。

Spirits of Purified Undead is an unofficial Minecraft fan mod inspired by **ENDER LILIES: Quietus of the Knights**. It adapts the game’s warriors and abilities into a system of reversible curses, coordinated attacks and movement skills.

[1.3.1hotfix · Forge 1.20.1](docs/RELEASE_V131_HOTFIX.md) · [1.3.1 莉莉更新 / Lily Update](docs/lily-update/README.md) · [中文](#中文) · [English](#english) · [版权声明](#同人声明素材与使用权限) · [Credits and permissions](#fan-project-credits-and-permissions)

| Minecraft | 加载器 / Loader | Java | Curios API | GeckoLib | Patchouli |
| --- | --- | --- | --- | --- | --- |
| 1.20.1 | Forge 47.3.22+ | 17 | 5.12.1+ | 4.8.2+ | 84+ Forge |
| 1.21.1 | NeoForge 21.1.219+ | 21 | 9.4.2+（不含 / except 9.5.0） | 4.8.2+ | 92+ NeoForge |

## 中文

### 1.3.1 · 莉莉更新

**莉莉可以成为你的旅伴。** 佩戴「曾经失去的东西」，她会跟随探索，与费林一同出剑，并在你命悬一线时祈祷。

| 步骤 | 默认玩法 |
| --- | --- |
| 寻找白教会 | 古老民族之契净化满级后，将末影珍珠与污秽碎片无序合成求净之眼。飞行结束后可以拾回。直接探索遗址没有等级要求。 |
| 取回素体 | 白教会遗址位于主世界新生成的区域。绕至后门，前往地下初始祭坛。右键置台取走白巫女素体，同一座遗址的素体由所有玩家共享。 |
| 取得日志 | 佩戴契约后对监守者使用怨念污秽，或让它在露天经历污秽之雨。击败秽鬼监守者，正常掉落中有一份禁区试验日志。 |
| 铸造遗物 | 在纯化铸造器中，上放日志、下放素体、左放怨念污秽、右放纯净结晶，各一件。铸造耗时 20 秒。 |
| 与莉莉同行 | 遗物只能佩戴一个，空槽即可生效。手持右键打开 16 格白羽螺旋，按剪影装入物品。装满后默认呈现半秽变形态。 |
| 并肩战斗 | 每段费林协同都会得到莉莉的剑气呼应。莉莉的伤害与击杀归属于玩家。随行每 90 秒积攒一次祈祷，最多三次，可在生命低于 45% 或遭受致命伤害时使用。 |

**旧存档提示**　伊莱恩改用未赠出的画，原击杀进度保留。疲惫的心成为白巫女遗物，佩戴时在水下或露天淋雨可提高 45% 伤害。更新前请备份存档并移除独立的 `lily_preview` 演示包。

[六类更新详情](docs/lily-update/README.md) · [安装与迁移](docs/RELEASE_V131.md) · [十六格效果与祈祷](docs/lily-update/KEEPSAKE.md) · [参考模型与致谢](docs/licenses/LILY_MODEL.md)

### 1.0 · 本体内容

| 项目 | 主要内容 |
| --- | --- |
| **古老民族之契** | 在秽鬼化状态下死亡并重生可获得契约。净化怨念污秽可提升白巫女护身符等级。 |
| **不死战士** | 八组战士饰品分别提供协同攻击、二段跳、空中冲刺、魔弹等能力。 |
| **白巫女遗物** | 佩戴后提供属性加成、生命恢复或致命伤害保护。 |
| **净化与铸造** | 新增纯净灵药、纯净禁果、无垢甲胄和秽鬼之守护。纯化铸造器可加工材料与石板残片。 |
| **白巫女手记** | 记录战士获取条件、净化流程、物品配方和成长机制。 |
| **莉莉手记** | 佩戴时记录击杀的亡灵种类，提升暴击率与幸运。八个追忆槽可强化对应战士的能力。 |

<details>
<summary><strong>1.0 详细内容 · 契约、战士、遗物、铸造、追忆与配置</strong></summary>

#### 契约与护身符

| 阶段 | 获取与效果 |
| --- | --- |
| **污秽碎片** | 击杀僵尸、僵尸村民、尸壳、溺尸、骷髅、流浪者或凋灵骷髅等符合条件的亡灵，默认有 35% 概率掉落 1–8 枚。抢夺可增加数量。 |
| **秽鬼灵药** | 4 枚污秽碎片合成 1 份怨念污秽。以怨念污秽酿造粗制药水，得到秽鬼灵药。饮用后进入秽鬼化状态。 |
| **古老民族之契** | 普通模式下，在秽鬼化期间死亡，重生后获得契约。极限模式下，尚未取得契约的玩家可在秽鬼化时免于一次致命伤害并获得契约。 |
| **佩戴与诅咒** | 装备契约后开放 8 个不死战士槽和 3 个白巫女遗物槽。生存模式下无法主动卸下契约。佩戴对应战士可反转该战士的诅咒。 |
| **白巫女护身符** | 佩戴契约后长按使用怨念污秽 2 秒，每次消耗 4 份，提升 1 级并获得 4 枚纯净结晶。满 15 级后仍可净化。配置更改消耗量时，结晶产量同步变化。 |
| **承伤与连段** | 护身符初始承伤为 120%，每级降低 4 个百分点，满级为 60%。费林初始可连斩三段，5 级解锁第四段，10 级解锁第五段。 |

#### 八组不死战士

|  | 战士 | 当前获取条件 | 诅咒未反转 | 佩戴契约与对应战士后 |
| --- | --- | --- | --- | --- |
| ![](src/main/resources/assets/purified_undead/textures/item/ferin_warrior.png) | **费林** | 首次装备古老民族之契。 | 近战伤害降低 30%。 | 近战伤害提高 30%，可触发协同连斩。直接近战与费林协同按实际生命伤害吸血 20%。 |
| ![](src/main/resources/assets/purified_undead/textures/item/groth_warrior.png) | **格洛特** | 佩戴契约击杀秽鬼傀儡。 | 承伤提高 20%，挖掘速度降低 10%。 | 在地面时承伤降低 20%，暴击伤害倍率增加 0.5。跳劈使目标眩晕 3 秒，冷却 10 秒。 |
| ![](src/main/resources/assets/purified_undead/textures/item/guardian_warriors.png) | **西丽亚与西丽德** | 佩戴契约，在缓降状态下任一手持曾经的羽饰。羽毛与怨念污秽可合成羽饰。 | 护甲先扣 5 点，再降低 10%。护甲韧性降低 10%。 | 护甲先加 5 点，再提高 10%。韧性提高 10%。获得二段跳和空中冲刺，安全落差增加 2 格，摔伤减半。 |
| ![](src/main/resources/assets/purified_undead/textures/item/julius_warrior.png) | **尤里乌斯** | 佩戴契约击杀秽鬼国王。 | 直接近战最终伤害减少 1 点，疾跑速度降低 20%。 | 攻击距离增加 1 格，疾跑速度提高 20%，获得村庄英雄 III。 |
| ![](src/main/resources/assets/purified_undead/textures/item/ulv_warrior.png) | **狼** | 夜间主手持雪之花、副手持恶魂之泪，保持到睡满 5 秒并正常醒来。雪之花由兰花和怨念污秽合成。 | 攻速降低 20%，受到实体攻击时额外损失最大生命值的 5%。 | 攻速提高 20%。5 秒内续击，每层提高 10% 近战伤害。叠满 5 层后再命中，追加 50% 伤害并清层。 |
| ![](src/main/resources/assets/purified_undead/textures/item/eleine_warrior.png) | **伊莱恩** | 副手持未赠出的画，累计击杀 3 只溺尸、秽鬼溺尸或秽鬼女巫。未赠出的画由画和怨念污秽无序合成。 | 游泳速度降低 35%。 | 魔法伤害提高 30%，水中获得水肺。近战命中有 30% 概率发射魔弹，基础伤害为该次攻击的 45%。 |
| ![](src/main/resources/assets/purified_undead/textures/item/hoenir_warrior.png) | **海尼尔** | 自身同时带有至少 3 种负面状态时击杀秽鬼生物。 | 新受到的负面状态等级提高 1 级。 | 新受到的负面状态时长减半，每秒恢复最大生命值的 5%。归属于佩戴者的攻击对有效目标留下 10 秒标记，自身费林对标记目标增伤 50%。 |
| ![](src/main/resources/assets/purified_undead/textures/item/faden_warrior.png) | **法腾** | 将僵尸村民或秽鬼村民治愈为普通村民。 | 击退抗性降低 0.15。 | 时运与抢夺的有效等级各增加 1 级。归属于佩戴者的攻击对有效目标有 20% 概率施加 20 秒中毒 I。 |

#### 白巫女遗物

|  | 遗物 | 来源 | 佩戴效果 |
| --- | --- | --- | --- |
| ![](src/main/resources/assets/purified_undead/textures/item/bloodstained_ribbon.png) | **血染的丝带** | 工作台合成 | 获得的经验提高 25%。 |
| ![](src/main/resources/assets/purified_undead/textures/item/ancient_dragon_claw.png) | **古龙爪吊坠** | 工作台合成 | 弹射物伤害提高 135%。 |
| ![](src/main/resources/assets/purified_undead/textures/item/weathered_warrior_necklace.png) | **风化的战士项链** | 工作台合成 | 击杀时恢复已损失生命值的 35%。 |
| ![](src/main/resources/assets/purified_undead/textures/item/soiled_silver_rosary.png) | **脏污的银念珠** | 工作台合成 | 最大生命值提高 5%。 |
| ![](src/main/resources/assets/purified_undead/textures/item/blighted_finger.png) | **秽鬼之指** | 工作台合成 | 造成的伤害提高 25%。 |
| ![](src/main/resources/assets/purified_undead/textures/item/kings_shield_badge.png) | **王之盾的徽章** | 工作台合成 | 最大生命值提高 25%。 |
| ![](src/main/resources/assets/purified_undead/textures/item/white_priestess_statue.png) | **白巫女的雕像** | 废弃矿井、要塞、远古城市宝箱 | 抵挡一次致命伤害，保留 1 点生命并获得生命恢复、伤害吸收和抗火。冷却 2 分钟。 |
| ![](src/main/resources/assets/purified_undead/textures/item/white_priestess_earrings.png) | **白巫女的耳环** | 同类宝箱，出现概率为雕像的两倍 | 保命与恢复效果同雕像，冷却 10 分钟。 |
| ![](src/main/resources/assets/purified_undead/textures/item/shining_guardian_treasure.png) | **闪耀的守护宝具** | 集齐 7 种铸造的石板残片后合成 | 最大生命值提高 100%。 |

#### 净化与装备

| 物品 | 制作与用途 |
| --- | --- |
| **纯净灵药** | 粗制药水加入纯净结晶，获得抗性提升、力量和伤害吸收。红石延长时间，荧石粉提高等级。三种配方均有普通、喷溅和滞留瓶型。 |
| **洁白莲花、猩红莲花** | 睡莲配合纯净结晶和骨粉制成洁白莲花，食用后恢复最大生命值的 50%。睡莲配合怨念污秽和红石制成猩红莲花，食用后获得 50 秒力量 IV。 |
| **纯净禁果** | 佩戴契约时食用，永久增加 1 个白巫女遗物槽和 1 个流浪日志槽。每位玩家仅可食用一次。 |
| **净化弧钢与锻造模板** | 钻石、铁锭和纯净结晶可合成净化弧钢。配合净化弧钢锻造模板升级无垢装备。1.3.0 将甲胄底材改为息金甲胄。 |
| **无垢甲胄** | 无垢头甲减免 35% 弹射物伤害，胸甲减免 70% 魔法伤害，腿甲减免 35% 火焰伤害，足甲减免 35% 冰冻伤害。 |
| **纯净触碰与秽鬼之守护** | 净化弧钢、纯净结晶、怨念污秽和下界之星可合成纯净触碰，用于制作秽鬼之守护。主手持剑增加 10 点护甲，满蓄力挥剑发出射程 15 格的剑气，长按攻击键自动挥击。 |

#### 纯化铸造器

纯化铸造器左侧放怨念污秽，右侧放纯净结晶。以下配方每批默认各消耗 1 份燃料，耗时 20 秒。

| 上方原料 | 下方原料 | 产物 | 上方原料处理 |
| --- | --- | --- | --- |
| **煤炭 ×1** | 煤炭 ×1 | 钻石 ×2 | 消耗 |
| **铁锭 ×4** | 金锭 ×4 | 下界合金碎片 ×1 | 消耗 |
| **紫水晶碎片 ×1** | 墨囊 ×1 | 回响碎片 ×1 | 消耗 |
| **金锭 ×2** | 木棍 ×1 | 时钟 ×1 | 消耗 |
| **钻石 ×16** | 凋灵骷髅头颅 ×1 | 下界之星 ×1 | 消耗 |
| **费林以外的七组战士饰品之一** | 石板残片 ×1 | 对应战士的铸造石板残片 ×1 | 保留饰品 |

#### 两本手记与追忆制作

| 项目 | 功能 |
| --- | --- |
| **白巫女手记** | 游戏内教程书，收录契约、战士、遗物、净化流程、装备与配方。 |
| **莉莉手记** | 在锻造台将白巫女手记与纯净灵药结合。佩戴于流浪日志槽时，每击杀一种此前未记录的亡灵，暴击率增加 3 个百分点，幸运增加 0.5。 |
| **石板残片** | 用 8 块石头围住 1 枚污秽碎片合成。 |
| **解语密文文本** | 从宝箱收集解语密文残片，9 枚合成 1 份文本。文本与对应的铸造石板残片合成秽鬼追忆，石板残片返还。 |
| **追忆收集** | 集齐其余七种追忆后获得费林的追忆。主手使用莉莉手记打开八个追忆槽，装入追忆并佩戴手记后生效。强化原有战士技能时仍需满足原技能条件。 |

#### 八种秽鬼追忆

|  | 追忆 | 强化效果 |
| --- | --- | --- |
| ![](src/main/resources/assets/purified_undead/textures/item/blighted_memory_ferin.png) | **费林** | 每段协同斩击伤害提高 150%，同时强化秽鬼之守护的剑气。 |
| ![](src/main/resources/assets/purified_undead/textures/item/blighted_memory_groth.png) | **格洛特** | 下落时近战命中，对目标周围 1.5 格内的其他生物造成 50% 溅射伤害。触发跳劈眩晕时，周围目标也会眩晕。 |
| ![](src/main/resources/assets/purified_undead/textures/item/blighted_memory_guardians.png) | **西丽亚与西丽德** | 跳高增加约半格，免疫摔伤。生命值降至 30% 以下时获得 50 秒抗性提升 III、力量 III 和生命恢复 III，冷却 3 分钟。 |
| ![](src/main/resources/assets/purified_undead/textures/item/blighted_memory_julius.png) | **尤里乌斯** | 疾跑时近战与弹射物伤害提高 20%，除疾跑外的移速加成每满 10%，再增伤 5%。 |
| ![](src/main/resources/assets/purified_undead/textures/item/blighted_memory_ulv.png) | **狼** | 获得贴墙和攀跳能力，每 5 秒恢复 4 点饥饿值和 4 点饱和度。 |
| ![](src/main/resources/assets/purified_undead/textures/item/blighted_memory_eleine.png) | **伊莱恩** | 游泳速度提高 50%。伊莱恩魔弹触发率提高至 100%，基础伤害提高至该次攻击的 90%。 |
| ![](src/main/resources/assets/purified_undead/textures/item/blighted_memory_hoenir.png) | **海尼尔** | 免疫火焰伤害。近战命中时分别有 25% 概率对目标施加 5 秒凋零、中毒、燃烧和冻结。 |
| ![](src/main/resources/assets/purified_undead/textures/item/blighted_memory_faden.png) | **法腾** | 获得夜视。适用的怪物战利品掉落概率翻倍，最高 100%，每次掉落的数量不变。 |

#### 配置、管理与兼容

| 类别 | 可调整内容 |
| --- | --- |
| **完整配置** | [文件、键名、默认值与范围](docs/CONFIG_REFERENCE.md) · [指令和升级说明](docs/COMMANDS_AND_CONFIG.md) |
| **获取和装备** | 污秽碎片掉率、战士槽和遗物槽数量、契约与各战士的自然获取开关。 |
| **战斗和机动** | 诅咒惩罚、伤害、暴击、吸血、攻速、攻击距离、状态触发率与时长、技能冷却、二段跳和冲刺速度。 |
| **成长和协同** | 护身符等级上限、每次净化的消耗、费林各段伤害与时间、第四段和第五段解锁等级。 |
| **遗物和追忆** | 遗物强度、冷却倍率、重复佩戴规则、追忆效果和解语密文残片的宝箱出现概率。 |
| **铸造配方** | 独立 JSON 文件定义上下原料、成品数量、两种燃料用量、加工时间和上方原料是否保留。管理员可检查并重载配方，部分常规设置需重启。 |
| **进度管理与扩展** | 玩家可查询个人进度。管理员可管理战士解锁和指定进度。附属模组可通过进度接口读取或更新数据。 |
| **多人安装** | 客户端与服务器均需安装对应游戏版本及加载器的模组本体、Curios API、GeckoLib 和 Patchouli。 |
| **可选联动** | Apothic Attributes 与 Placebo 提供扩展属性支持，JEI 展示加工配方。可配置额外亡灵识别和秽鬼之守护的灵灾精魂收割。 |

</details>

### 1.1 · 污秽之雨

| 项目 | 主要内容 |
| --- | --- |
| **污秽之雨与污秽之雪** | 主世界新增带预警的污秽降水。露天玩家获得力量、急迫和秽鬼化，部分生物会受伤或转化。 |
| **秽鬼生物** | 新增僵尸、骷髅、村民、灾厄村民、家畜、蜘蛛等秽鬼变种。普通瓶装纯净灵药可治愈秽鬼村民。 |
| **天气控制** | 新增永雨游戏规则。静雨信标可抑制自然污秽之雨，秽雨纹章可主动引发污秽之雨。 |
| **材料与食物** | 新增墓穴泞尘、污秽红宝石、污秽肉和熟污秽肉。洁白莲花与猩红莲花可作为植物放置。 |
| **悬崖村的少年** | 投掷后在落点造成范围伤害和眩晕，耐久可自动恢复。 |
| **无头的骑士** | 盾牌，主手或副手持有时增加 5 点护甲。 |

<details>
<summary><strong>1.1 详细内容 · 污秽之雨、秽鬼生物、掉落物与武器</strong></summary>

#### 污秽降水与天气控制

| 项目 | 默认机制 |
| --- | --- |
| **自然触发** | 主世界有玩家、正在降雨且事件未处于冷却时，每秒有 0.1% 概率触发。全世界共用一次判定。 |
| **预警与持续时间** | 文字与音效预警 15 秒后开始降水，持续 5–10 分钟，结束后冷却 15 分钟。寒冷地区降下污秽之雪。 |
| **露天效果** | 暴露的玩家持续获得力量 I、急迫 I 和秽鬼化。屋顶可遮蔽降水，村民会寻找避雨点。受雨伤影响的生物每 25 刻受到 1 点伤害。 |
| **免疫与归属** | 除幻翼外的亡灵免受雨伤。驯服或有归属的生物受保护。秽鬼生物不会在日光下燃烧。 |
| **永雨规则** | 关闭永雨后恢复正常天气循环，普通雨天仍可触发污秽之雨。以关闭永雨的设置创建世界时，每名玩家首次进入可获得 1 枚秽雨纹章。 |
| **静雨信标** | 在纯化铸造器上槽放闪耀的守护宝具、下槽放信标，宝具保留。将成品放在紫水晶块上并接通红石，可压制自然污秽之雨并暂停冷却。区块卸载后仍保留激活状态。 |
| **秽雨纹章** | 长按 2 秒可越过信标与冷却限制引发污秽之雨。共 20 点耐久，每次消耗 1 点。强制降雨结束后，已激活的信标恢复抑雨。 |

#### 秽鬼生物与转化

| 生物 | 转化条件与特征 |
| --- | --- |
| **雨中转化** | 多数可转化生物露天累计接触污秽降水 10 秒后转化，离开降水后进度逐渐回退。村民与鸡在雨伤致死时转化。 |
| **秽鬼傀儡、秽鬼国王** | 佩戴契约后使用怨念污秽可转化铁傀儡和唤魔者。1.3.1 起默认免疫雨中转化，整合包可调整。两者生命值分别为 200 和 100。 |
| **秽鬼僵尸、溺尸、尸壳** | 生命与攻击提高，移动变慢。溺尸攻击附加缓慢，尸壳近战伤害更高。 |
| **秽鬼骷髅、流浪者、沼骸** | 生命与攻击提高，移动与射击变慢。流浪者保留缓慢箭，沼骸保留中毒箭。沼骸仅限 1.21.1。 |
| **秽鬼村民** | 转化后敌对。对其使用普通瓶装纯净灵药可启动治愈，基础、延长和强化型均可。喷溅型和滞留型无效。 |
| **秽鬼掠夺者、卫道士、女巫** | 新增三种敌对变种。掠夺者失去弩后仍可攻击，女巫有概率掉落秽鬼灵药。 |
| **秽鬼猪、牛、羊、鸡、马、驴** | 猪和牛额外掉落腐肉。秽鬼羊剪毛只获得红色羊毛。马和驴保留各自的外观变种。 |
| **秽鬼蜘蛛** | 生命提高、移动变慢，攻击有 10% 概率附加 10 秒虚弱。 |

#### 掉落物、食物与武器

|  | 物品 | 来源与用途 |
| --- | --- | --- |
|  | **墓穴泞尘** | 秽鬼蜘蛛有 45% 概率掉落 1–4 份，抢夺可增加数量。用于合成悬崖村的少年和无头的骑士。 |
|  | **污秽红宝石** | 秽鬼掠夺者、秽鬼卫道士和秽鬼国王有 20% 概率掉落，用于合成无头的骑士。 |
|  | **秽鬼灵药与秽雨纹章** | 秽鬼女巫有 25% 概率掉落灵药。秽鬼僵尸类和骷髅类掉落纹章的基础概率为 2.5%，每级抢夺增加 1 个百分点。 |
|  | **污秽肉与熟污秽肉** | 部分秽鬼家畜额外掉落污秽肉。生食附加短暂中毒和虚弱。经熔炉、烟熏炉或营火烹饪后，饥饿值恢复量提高，负面效果消失。 |
|  | **莲花** | 洁白莲花与猩红莲花新增植物放置功能，保留原有食用效果。 |
| ![](src/main/resources/assets/purified_undead/textures/item/cliff_village_youth.png) | **悬崖村的少年** | 由污秽肉、污秽碎片和墓穴泞尘合成。投掷后在落点半径 2 格内造成 7 点基础伤害和 3 秒眩晕。耐久 10，耗尽后保留，每 30 秒恢复 1 点。支持力量、冲击、火矢，不支持无限。 |
| ![](src/main/resources/assets/purified_undead/textures/item/headless_knight.png) | **无头的骑士** | 木板、墓穴泞尘与污秽红宝石合成的盾牌。主手或副手持有时增加 5 点护甲，可使用盾牌附魔。 |

#### 战士获取与操作调整

| 项目 | 变化 |
| --- | --- |
| **伊莱恩** | 副手持未赠出的画时，秽鬼溺尸和秽鬼女巫也计入 3 次击杀，可与普通溺尸混合累计。 |
| **海尼尔** | 身负至少 3 种负面状态时，击杀目标改为任意秽鬼生物，普通僵尸不再计入。 |
| **法腾** | 在原有治愈僵尸村民的条件外，新增治愈秽鬼村民的获取方式。 |
| **技能与配置** | 费林协同攻击、二段跳与空中冲刺分别提供开关键，技能默认开启，按键默认未绑定。战士与遗物参数迁入独立的饰品配置。 |
| **手记与创造模式** | 白巫女手记新增天气、材料与装备条目。秽鬼生物刷怪蛋集中在独立创造模式物品栏。 |
| **1.1.1 热修复** | 改善污秽降水与着色器的兼容性，修复死亡后饰品恢复、满背包奖励补发及生物转化时装备和乘骑关系的异常。 |

</details>

### 1.2 · 费林更新

| 项目 | 主要内容 |
| --- | --- |
| **费林协同攻击** | 五段斩击由随身光点发出，剑气短暂追踪目标，每一段都有独立的动作和轨迹。 |
| **骑士寂夜** | 联动车万女仆。绑定并由女仆佩戴后，女仆虚影参与费林连斩，攻击属性加成协同伤害。 |
| **秽鬼之守护** | 重制手持模型与剑气。满蓄力挥剑时随机发射费林、西丽德、西丽亚、格洛特或尤里乌斯的武器虚影。 |
| **秽鬼转化** | 佩戴古老民族之契时，可用怨念污秽将符合条件的生物转化为秽鬼。 |
| **物品与界面** | 重绘材料、饰品、追忆、无垢甲胄和刷怪蛋，更新纯化铸造器模型、Curios 槽位图标及手记配方。 |
| **Tetra 与 Better Combat** | 纯净触碰可镶嵌至 Tetra 装备并赋予剑气，支持 Better Combat 连续挥击。1.2.1 修复部分改造工具无法触发剑气的问题。 |

<details>
<summary><strong>1.2 详细内容 · 费林连斩、骑士寂夜、守护剑气与联动</strong></summary>

#### 费林协同连斩

| 段数 | 动作 | 护身符等级 | 基础伤害倍率 |
| --- | --- | --- | --- |
| **第一段** | 斜斩 | 初始 | 75% |
| **第二段** | 回挑 | 初始 | 75% |
| **第三段** | 下劈 | 初始 | 65% |
| **第四段** | 回旋斩 | 5 级 | 65% |
| **第五段** | 翻身终斩 | 10 级 | 125% |

#### 剑气与武器虚影

| 项目 | 效果 |
| --- | --- |
| **出剑与追踪** | 佩戴契约与费林后，近战命中可触发协同。剑气从随身光点飞出，逐段追踪目标。目标消失后，已发出的剑气沿当前方向继续飞行。 |
| **连段判定** | 每段按触发该段时的伤害单独计算，独立判定暴击。后续斩击可以更换目标，飞行中的各段互不覆盖。 |
| **追忆与标记** | 费林追忆将各段伤害提高至原来的 2.5 倍。海尼尔标记使自身费林对该目标的伤害再提高 50%。 |
| **秽鬼之守护** | 主手满蓄力挥击时，从持剑侧随机发出费林的剑、西丽德的链锤、西丽亚的巨锤、格洛特的战锤或尤里乌斯的战枪。五种虚影各占 20%。 |
| **守护剑气** | 每刻飞行 1 格，射程 15 格。基础伤害为本次攻击基准的 120%，仅满蓄力时释放，保留暴击判定，命中可触发费林协同。 |

#### 骑士寂夜与车万女仆

|  | 项目 | 机制 |
| --- | --- | --- |
| ![](src/main/resources/assets/purified_undead/textures/item/knight_nocturne.png) | **祭坛制作** | 在女仆祭坛使用纯净触碰、神社、下界合金锭、钻石、金锭和铁锭各 1 个，消耗 0.1 P 制作骑士寂夜。 |
|  | **绑定与佩戴** | 手持骑士寂夜，潜行使用绑定玩家，再放入该玩家所属女仆的饰品栏。每名玩家同时只能绑定一件，再次潜行使用同一件可解除绑定。 |
|  | **女仆虚影** | 费林发动协同时，女仆虚影在光点处出剑。女仆的基础攻击力和攻击属性修饰参与协同伤害计算。适配的酒狐模型可演出完整五段动作。 |
|  | **好感度与阵亡** | 协同攻击每累计击杀 20 只敌对生物，女仆好感度增加 1 点。绑定的女仆阵亡后，费林协同暂停，原女仆复活并重新佩戴或玩家解除绑定后恢复。 |

#### 转化、装备联动与界面

| 项目 | 更新内容 |
| --- | --- |
| **怨念污秽** | 佩戴契约后，可对符合转化条件的普通生物直接使用怨念污秽，无需等待降雨。生存模式下转化成功消耗 1 份，受归属保护的目标除外。 |
| **Tetra 纯净触碰** | 在加工台镶嵌纯净触碰消耗 1 点完整度，增加 512 点耐久和 2 点攻击伤害，并赋予「秽鬼守护」剑气。 |
| **Better Combat** | 秽鬼之守护和已镶嵌纯净触碰的装备均在主手满蓄力实际挥出时释放剑气，取消前摇不释放。 |
| **史诗战斗** | 秽鬼之守护按普通攻击实际出招释放剑气。攻击与固有技能共键时长按优先连挥，固有技能可单独绑键。 |
| **1.2.1 镶嵌修复** | 已镶嵌的扩展剑、镐、铲和切石刃等可直接生效，无需重新镶嵌。满蓄力空挥也能释放剑气，伤害随持物攻击力变化。取下宝石或物品损坏后失效。 |
| **装备与模型** | 重绘材料、饰品、莉莉手记、八枚追忆、纯净触碰、纯净禁果及秽鬼刷怪蛋。更新无垢甲胄的图标与穿戴外观、秽鬼之守护的持剑模型与气旋、纯化铸造器的炉腔与悬剑。 |
| **Curios 与白巫女手记** | 为契约、不死战士、白巫女遗物和流浪日志增加独立空槽图标。手记补全纯化铸造器等配方，新增骑士寂夜条目。 |

</details>

### 1.3.0 · 秽鬼武装

#### 息金及其装备

| 项目 | 更新内容 |
| --- | --- |
| **息金矿** | 主世界中由玩家放置的普通金矿石，在露天连续经历 10 秒污秽降水后转化为息金矿。 |
| **息金、息金锭** | 挖掘息金矿获得息金，可用熔炉或高炉炼成锭。8 个金锭围绕 1 份怨念污秽可合成 8 个息金锭。 |
| **息金工具** | 息金剑、息金镐、息金斧、息金锹、息金锄均用息金锭合成。耐久 375，附魔能力与金制工具相同。 |
| **息金甲胄** | 新增息金头盔、息金胸甲、息金腿甲和息金靴子。防御与铁甲相同，耐久约高 50%，附魔能力与金甲相同。 |
| **Tetra 联动** | 息金锭可制作黄金属性的金属组件。带「秽息」的装备在手持或穿戴时接触污秽降水可恢复耐久。 |

#### 无垢系列调整

| 项目 | 更新内容 |
| --- | --- |
| **锻造与甲胄** | 无垢甲胄的锻造底材由下界合金甲胄改为息金甲胄。无垢工具和甲胄均由对应息金装备、净化弧钢及其锻造模板升级。 |
| **无垢工具** | 新增五种工具，采掘等级与钻石工具相同，耐久与下界合金工具相同。 |
| **无垢剑** | 近战命中移除目标一项增益，阻止其再次获得该增益。继续移除增益会刷新 3 分钟封禁时间，牛奶可解除。 |
| **无垢镐** | 采矿时有 30% 概率额外结算一次矿产掉落，两次均受时运影响。矿石方块本身不翻倍。 |
| **无垢斧** | 砍伐原木时恢复 1 点耐久。 |
| **无垢锹** | 挖掘泥土或草方块时有 30% 概率掉落 1–4 枚污秽碎片。 |
| **无垢锄** | 收获成熟作物时有 30% 概率额外结算一次收获，两次均受时运影响。 |
| **秽鬼之守护** | 配方改为在工作台中列从上到下放置纯净触碰、无垢剑和下界合金锭。 |
| **Tetra 联动** | 净化弧钢可制作钻石属性的金属组件，附带与无垢剑相同的「无垢」效果。 |

#### 秽鬼奥义法术

| 项目 | 更新内容 |
| --- | --- |
| **密辛残卷** | 由 8 张纸围绕解语密文文本合成，用于制作八种奥义卷轴。 |
| **污秽侵蚀的魔女之书** | 本体提供 8 个卷轴槽。轻按使用键打开轮盘，选定一招后长按施放。八招分别计算冷却，基础等级为 5 级。 |
| **铁之咒语联动** | 联动版魔女之书有 10 个法术槽，自带 8 张可拆卸的五级猩红卷轴。佩戴后八招等级 +2、猩红法术强度 +15%、法术抗性 +25%、最大法力值 +300。 |
| **等级与伤害** | 奥义伤害随契约护身符等级提高。卷轴可在奥术铁砧升至 10 级。每升一级，伤害在上一级基础上提高 10%。品质效果按实战等级生效。 |

|  | 奥义 | 基础冷却 | 效果与战士加成 |
| --- | --- | --- | --- |
| ![](src/main/resources/assets/purified_undead/textures/item/thorn_cleave.png) | **掠荆刺斩** | 3 秒 | 向前纵劈 4 格，落点绽开荆棘。伤害按费林协同攻击计算。 |
| ![](src/main/resources/assets/purified_undead/textures/item/lions_blood_roar.png) | **狮血吼** | 4 秒 | 以自身为中心释放四道冲击波，初始半径 8 格。佩戴格洛特时附加 3 秒眩晕。 |
| ![](src/main/resources/assets/purified_undead/textures/item/blasphemous_lance.png) | **渎王贯枪** | 7 秒 | 蓄力 1.5 秒后发射长 16 格、截面 3×3 格的光束，持续 4 秒，每半秒造成一次伤害。佩戴尤里乌斯时无视护甲。光束结束后开始冷却。 |
| ![](src/main/resources/assets/purified_undead/textures/item/cleansing_needle_rain.png) | **涤罪刺雨** | 6 秒 | 旋刃向前方 10 格连射 36 枚飞刺。佩戴海尼尔时伤害提高 25%，附加 30 秒虚弱 V。 |
| ![](src/main/resources/assets/purified_undead/textures/item/blighted_howl.png) | **秽鬼嚎叫** | 6 秒 | 半径 4.5 格的血焰环灼烧边缘目标。佩戴西丽亚与西丽德时，圈内友方获得治疗和 50 秒力量 IV。 |
| ![](src/main/resources/assets/purified_undead/textures/item/blighted_orbs.png) | **污秽魔珠** | 3 秒 | 发射 10 颗追踪魔珠。佩戴伊莱恩时命中叠加「血珠易伤」，每层增加 10% 承伤，最多 50 层，持续 20 秒。 |
| ![](src/main/resources/assets/purified_undead/textures/item/wolf_slam.png) | **狂狼崩砸** | 4 秒 | 向前方 3.5×3.5 格范围连击五次。佩戴「狼」时，每命中一个目标恢复自身最大生命值的 5%。 |
| ![](src/main/resources/assets/purified_undead/textures/item/wraith_talons.png) | **厉鬼裂壤刺** | 180 秒 | 蓄势 0.4 秒后，利爪从前方 1 至 5 格依次破土。每个目标仅受击一次。佩戴法腾时额外结算一次生物战利品。 |

#### 秽鬼生物新掉落物

| 新增变种 | 生成与战斗特征 |
| --- | --- |
| **王下骑士秽鬼僵尸** | 佩戴古老民族之契后，对普通秽鬼僵尸再次使用怨念污秽即可转化，无自然生成。生命值 200，持息金剑与盾，穿戴 2–4 件息金甲胄，可格挡、横斩、直刺和重劈。 |

|  | 材料 | 掉落来源 | 基础数量 |
| --- | --- | --- | --- |
| ![](src/main/resources/assets/purified_undead/textures/item/experimental_sludge.png) | **实验污泥** | 秽鬼溺尸 | 1–3 |
| ![](src/main/resources/assets/purified_undead/textures/item/candle_stub.png) | **残烛** | 秽鬼村民、秽鬼傀儡 | 1–3 |
| ![](src/main/resources/assets/purified_undead/textures/item/dirty_snow.png) | **脏雪** | 秽鬼流浪者 | 1–3 |
| ![](src/main/resources/assets/purified_undead/textures/item/sinner_shackles.png) | **罪人的镣铐** | 普通秽鬼僵尸、普通秽鬼骷髅、王下骑士秽鬼僵尸 | 40% 概率掉落 1–2 个 |
| ![](src/main/resources/assets/purified_undead/textures/item/blighted_twig.png) | **污秽枝条** | 秽鬼掠夺者、秽鬼女巫、秽鬼沼骸（仅 1.21.1） | 1–2 |
| ![](src/main/resources/assets/purified_undead/textures/item/broken_knight_sword.png) | **破落骑士之剑** | 王下骑士秽鬼僵尸 | 固定 1 把，不受抢夺影响 |

#### 秽鬼武器

|  | 武器 | 用法与效果 |
| --- | --- | --- |
| ![](src/main/resources/assets/purified_undead/textures/item/guardian_siegrid.png) | **守护者西丽德** | 地面使用时流星锤原地横扫，空中使用时竖向旋转并前进 3 格。持续 3 秒，每次命中造成 5 点伤害。 |
| ![](src/main/resources/assets/purified_undead/textures/item/western_merchant.png) | **西方商人** | 召唤渡鸦跟随玩家，每 1.5 秒向附近敌怪连发两枚魔弹。再次使用收回渡鸦。 |
| ![](src/main/resources/assets/purified_undead/textures/item/castle_town_maiden.png) | **城下的少女** | 召唤魔犬跟随、护主并主动攻击敌怪。再次使用召回身边，潜行使用解除召唤。 |
| ![](src/main/resources/assets/purified_undead/textures/item/fungal_sorcerer.png) | **菌之魔术师** | 生成 6×6 格孢子云，持续 20 秒。每轮造成 6 点中毒伤害并施加 4 秒缓慢 III。 |
| ![](src/main/resources/assets/purified_undead/textures/item/elder_crypt_keeper.png) | **古老的墓穴守卫** | 0.5 秒内抛射 8 枚魔炮弹。每枚在落点半径 2 格内造成 6 点伤害并施加 60 秒虚弱 I。 |
| ![](src/main/resources/assets/purified_undead/textures/item/fallen_archer.png) | **堕落的弓手** | 普通拉弓射出一箭。满弓时沿竖直方向射出 7 支初速不同的箭，同一目标可受多箭伤害。 |
| ![](src/main/resources/assets/purified_undead/textures/item/floral_witch.png) | **花之魔女** | 生成 6×6 格花瓣旋风，持续 5 秒，每轮造成 6 点凋零伤害并定身。与孢子云融合后形成 6×6 格花风毒雾，持续 20 秒，每轮造成 12 点中毒和 12 点凋零伤害。 |
| ![](src/main/resources/assets/purified_undead/textures/item/fungi_and_flowers.png) | **蕈与花** | 生成 9×9 格特殊花风毒雾，持续 30 秒。每轮造成 20 点中毒和 20 点凋零伤害并定身。非友方在雾中损失生命值的 50% 转为施放者的治疗量。雾中友方获得「遥远的思念」，抵消一次伤害或负面效果。 |
| ![](src/main/resources/assets/purified_undead/textures/item/fallen_sentinel.png) | **异变的守卫** | 蓄力 0.45 秒后松手，发射可穿墙的旋转剑影。射程 10 格，伤害等同于武器伤害。 |
| ![](src/main/resources/assets/purified_undead/textures/item/hidden_subject.png) | **隐藏的实验体** | 成功格挡时，盾面释放冲击波，对半径 5 格内的非友方造成 5 点伤害。 |
| ![](src/main/resources/assets/purified_undead/textures/item/dark_executioner.png) | **暗部的执行人** | 蓄力 0.45 秒后松手，锁定前方 16 格内最近的可见非友方，从其背后召出斧影劈下，造成武器伤害。 |
| ![](src/main/resources/assets/purified_undead/textures/item/half_blighted_criminal.png) | **半秽变的罪犯** | 主手持弯刀时可在空中或水中沿视线冲刺，以交叉刀光攻击沿途目标。冷却 10 秒，切换物品不重置。空中优先触发西丽亚与西丽德的冲刺。 |
| ![](src/main/resources/assets/purified_undead/textures/item/forbidden_warrior.png) | **禁区的战士** | 主手持爪时可在空中额外跳跃一次，以爪痕攻击沿途目标。落地后重置，可接在西丽亚与西丽德的二段跳之后。 |
| ![](src/main/resources/assets/purified_undead/textures/item/cliff_village_chief.png) | **悬崖村的村长** | 召唤村长向前飞扑并砸地，在落点周围 7×7 格范围内造成 20 点伤害，不破坏方块。冷却 30 秒。 |
| ![](src/main/resources/assets/purified_undead/textures/item/guardian_chief.png) | **守护者之长** | 长链刺锤以身前约 2 格处为圆心，沿半径 11 格的斜弧旋转 3 秒。每次命中造成 8 点伤害并施加 5 秒流血 II。 |
| ![](src/main/resources/assets/purified_undead/textures/item/one_eyed_kings_shield.png) | **单眼的王之盾** | 双手重剑。空中使用时滞空 0.2 秒后下砸。落差越大，震地范围越广，伤害随落差和速度提高。成功下砸免除本次摔伤。 |
| ![](src/main/resources/assets/purified_undead/textures/item/rot_dragon_orphan.png) | **腐龙的孤儿** | 召唤腐龙喷出 13×13 格迷雾，持续 60 秒。每半秒造成 1 点魔法伤害并叠加一层「蚀腐」，每层使目标的伤害减免降低 10 个百分点。 |

| 通用机制 | 效果 |
| --- | --- |
| **武器充能** | 充能型武器耗尽后保留，放在物品栏中每 30 秒恢复 1 点。堕落的弓手上限 180 点，其他充能型武器上限 9 点。 |
| **伤害与协同** | 范围和路径攻击可伤及中立及被动生物，友方单位免伤。近战武器的特殊攻击可触发费林协同。佩戴西丽亚与西丽德时，两种流星锤均享受协同攻击加成。 |

---

## English

### 1.3.1 · Lily Update

**Lily can now travel with you.** Equip **What Was Once Lost** to have her follow you, strike alongside Ferin and pray when your life is in danger.

| Step | Default rules |
| --- | --- |
| Find the church | At maximum Ancient Contract purification, craft an Eye of Purification with an ender pearl and a Blight Fragment. Pick it up after its flight. You can also discover the ruins at any level. |
| Recover the vessel | Look in newly generated Overworld terrain. Enter through the back and descend to the starting altar. Right-click the pedestal to claim the White Priestess Vessel. All players share one vessel per ruin. |
| Obtain the log | With the contract equipped, use a Blighted Spirit on a Warden, or expose a Warden to Blighted Rain under open sky. Defeat the Blighted Warden for one Forbidden Experiment Log under normal loot rules. |
| Forge the relic | Place the log at the top of the Purification Foundry, the vessel at the bottom, a Blighted Spirit on the left and a Pure Crystal on the right. Use one of each and wait 20 seconds. |
| Travel with Lily | Only one relic can be worn. It works even when empty. Right-click it in hand to open the 16-slot menu. Match items to the silhouettes to unlock Lily’s half-blighted form by default. |
| Fight together | Lily echoes each of Ferin’s strikes. Her damage and kills count as yours. She gains a prayer every 90 seconds by your side, up to three. Prayer can trigger below 45% health or on a lethal hit. |

**Existing worlds**　Eleine now requires an Ungifted Painting. Your kill progress carries over. Tired Heart is now a White Priestess relic that increases damage by 45% when submerged or exposed to rain. Back up your world and remove the standalone `lily_preview` demo before updating.

[Full changelog](docs/lily-update/README.md) · [Installation and migration](docs/RELEASE_V131.md) · [Model credits](docs/licenses/LILY_MODEL.md)

### 1.0 · Base mod

| Feature | Summary |
| --- | --- |
| **Ancient Contract** | Dying and respawning while blighted grants the contract. Purifying Blighted Spirits raises the White Witch’s talisman level. |
| **Undead Warriors** | Eight warrior accessories grant abilities including follow-up attacks, a double jump, an air dash and magic projectiles. |
| **White Witch Relics** | Equipped relics grant stat bonuses, healing or protection from lethal damage. |
| **Purification and forging** | Adds Pure Elixirs, Pure Forbidden Fruit, Immaculate armor and Blighted Guardian. The Purification Foundry processes materials and tablet fragments. |
| **White Witch’s Diary** | Documents warrior unlocks, purification, crafting recipes and progression. |
| **Lily’s Diary** | Tracks distinct undead types defeated while equipped, increasing critical chance and luck. Eight memory slots enhance warrior abilities. |

<details>
<summary><strong>1.0 details · Contract, warriors, relics, forging, memories and settings</strong></summary>

#### Contract and talisman

| Stage | Acquisition and effects |
| --- | --- |
| **Blight Fragment** | Eligible undead include zombies, zombie villagers, husks, drowned, skeletons, strays and wither skeletons. They have a 35% chance to drop 1–8 fragments on a player kill. Looting can increase the amount. |
| **Blight Elixir** | Four fragments craft one Blighted Spirit. Brewing it into an Awkward Potion produces a Blight Elixir, which grants Blighted Transformation. |
| **Ancient Contract** | In standard survival, dying while transformed grants the contract on respawn. In Hardcore, a transformed player who has yet to obtain the contract can survive one lethal hit and receive it. |
| **Equipment and curses** | Equipping the contract opens eight warrior slots and three White Witch relic slots. The contract stays equipped in Survival. Each equipped warrior reverses their own curse. |
| **White Witch’s Talisman** | With the contract equipped, using Blighted Spirits for 2 seconds consumes four, grants one level and yields four Pure Crystals. Purification remains available at level 15. The yield matches the configured cost. |
| **Damage taken and combos** | Incoming damage starts at 120% and falls by 4 percentage points per level to 60%. Ferin starts with three strikes and unlocks the fourth at level 5 and the fifth at level 10. |

#### Eight Undead Warriors

|  | Warrior | Current unlock condition | Curse | With the contract and warrior equipped |
| --- | --- | --- | --- | --- |
| ![](src/main/resources/assets/purified_undead/textures/item/ferin_warrior.png) | **Ferin** | Equip the Ancient Contract for the first time. | −30% melee damage. | +30% melee damage and coordinated strikes. Direct melee hits and Ferin’s assists restore 20% of health damage dealt. |
| ![](src/main/resources/assets/purified_undead/textures/item/groth_warrior.png) | **Gerrod** | Kill a Blighted Golem while wearing the contract. | +20% damage taken and −10% mining speed. | 20% less damage taken on the ground and +0.5 to the critical damage multiplier. A jumping strike stuns for 3 s with a 10 s cooldown. |
| ![](src/main/resources/assets/purified_undead/textures/item/guardian_warriors.png) | **Silva & Siegrid** | While wearing the contract and under Slow Falling, hold a Former Ornament in either hand. It is crafted from a feather and a Blighted Spirit. | Armor loses 5 points, then 10%. Toughness falls by 10%. | Armor gains 5 points, then 10%. Toughness rises by 10%. Grants a double jump, an air dash, 2 extra blocks of safe fall distance and half fall damage. |
| ![](src/main/resources/assets/purified_undead/textures/item/julius_warrior.png) | **Julius** | Kill a Blighted King while wearing the contract. | −1 final damage on direct melee hits and −20% sprint speed. | +1 block of attack reach, +20% sprint speed and Hero of the Village III. |
| ![](src/main/resources/assets/purified_undead/textures/item/ulv_warrior.png) | **Ulv** | Sleep at night for at least 5 s and wake normally with a Snow Flower in the main hand and a ghast tear in the offhand. A blue orchid and a Blighted Spirit craft the flower. | −20% attack speed. Hits from entities cost an extra 5% of maximum health. | +20% attack speed. Each stack adds 10% melee damage. Hits within 5 s maintain the combo. The hit after five stacks deals a 50% follow-up and clears the stacks. |
| ![](src/main/resources/assets/purified_undead/textures/item/eleine_warrior.png) | **Eleine** | With an Ungifted Painting in the offhand, kill three drowned, Blighted Drowned or Blighted Witches in any combination. Craft an Ungifted Painting with a painting and a Blighted Spirit. | −35% swimming speed. | +30% magic damage and Water Breathing underwater. Melee hits have a 30% chance to fire a magic orb for 45% of the hit’s damage. |
| ![](src/main/resources/assets/purified_undead/textures/item/hoenir_warrior.png) | **Hoenir** | Kill a Blighted creature while affected by at least three different harmful effects. | New harmful effects gain one level. | Halves the duration of new harmful effects and restores 5% of maximum health per second. Attacks credited to the wearer mark valid targets for 10 s. Ferin deals 50% more damage to the wearer’s marked targets. |
| ![](src/main/resources/assets/purified_undead/textures/item/faden_warrior.png) | **Faden** | Cure a zombie villager or Blighted Villager. | −0.15 knockback resistance. | +1 effective level of Fortune and Looting. Attacks credited to the wearer against valid targets have a 20% chance to inflict Poison I for 20 s. |

#### White Witch relics

|  | Relic | Source | Effect |
| --- | --- | --- | --- |
| ![](src/main/resources/assets/purified_undead/textures/item/bloodstained_ribbon.png) | **Bloodstained Ribbon** | Crafting table | +25% experience gained. |
| ![](src/main/resources/assets/purified_undead/textures/item/ancient_dragon_claw.png) | **Ancient Dragon Claw** | Crafting table | +135% projectile damage. |
| ![](src/main/resources/assets/purified_undead/textures/item/weathered_warrior_necklace.png) | **Weathered Warrior Necklace** | Crafting table | Kills restore 35% of missing health. |
| ![](src/main/resources/assets/purified_undead/textures/item/soiled_silver_rosary.png) | **Soiled Silver Rosary** | Crafting table | +5% maximum health. |
| ![](src/main/resources/assets/purified_undead/textures/item/blighted_finger.png) | **Blighted Finger** | Crafting table | +25% damage dealt. |
| ![](src/main/resources/assets/purified_undead/textures/item/kings_shield_badge.png) | **King’s Shield Badge** | Crafting table | +25% maximum health. |
| ![](src/main/resources/assets/purified_undead/textures/item/white_priestess_statue.png) | **White Priestess Statue** | Mineshaft, stronghold and ancient city chests | Survives a lethal hit at 1 health and grants Regeneration, Absorption and Fire Resistance. Cooldown of 2 min. |
| ![](src/main/resources/assets/purified_undead/textures/item/white_priestess_earrings.png) | **White Priestess Earrings** | Same chests, twice the chance of the statue | The same rescue and recovery effects as the statue, with a 10 min cooldown. |
| ![](src/main/resources/assets/purified_undead/textures/item/shining_guardian_treasure.png) | **Shining Guardian Treasure** | Crafted from all seven different forged tablet fragments | +100% maximum health. |

#### Purification and equipment

| Item | Crafting and use |
| --- | --- |
| **Pure Elixir** | Brew a Pure Crystal into an Awkward Potion for Resistance, Strength and Absorption. Redstone extends the duration and glowstone dust increases potency. All three variants come in drinkable, splash and lingering forms. |
| **White Lotus and Scarlet Lotus** | A lily pad with Pure Crystals and bone meal makes a White Lotus, which restores 50% of maximum health. Blighted Spirits and redstone turn a lily pad into a Scarlet Lotus, which grants Strength IV for 50 s. |
| **Pure Forbidden Fruit** | Eating the fruit while wearing the contract permanently adds one relic slot and one Wanderer Log slot. Each player can eat it once. |
| **Purified Arcsteel and smithing template** | Diamonds, iron ingots and Pure Crystals craft Purified Arcsteel. Its smithing template upgrades equipment to Immaculate gear. Version 1.3.0 changes the armor base to Breathgold. |
| **Immaculate Armor** | The helmet reduces projectile damage by 35%, the chestplate reduces magic damage by 70%, the leggings reduce fire damage by 35% and the boots reduce freezing damage by 35%. |
| **Pure Touch and Blighted Guardian** | Purified Arcsteel, Pure Crystals, Blighted Spirits and a nether star craft Pure Touch, a component of Blighted Guardian. The sword grants 10 armor in the main hand and fires a wave up to 15 blocks at full charge. Hold attack to repeat. |

#### Purification Foundry

The foundry takes Blighted Spirits on the left and Pure Crystals on the right. Each batch below uses one of each and takes 20 s by default.

| Upper input | Lower input | Output | Upper input after crafting |
| --- | --- | --- | --- |
| **Coal ×1** | Coal ×1 | Diamond ×2 | Consumed |
| **Iron ingot ×4** | Gold ingot ×4 | Netherite scrap ×1 | Consumed |
| **Amethyst shard ×1** | Ink sac ×1 | Echo shard ×1 | Consumed |
| **Gold ingot ×2** | Stick ×1 | Clock ×1 | Consumed |
| **Diamond ×16** | Wither skeleton skull ×1 | Nether star ×1 | Consumed |
| **Any warrior accessory except Ferin** | Stone Tablet Fragment ×1 | Matching Forged Tablet Fragment ×1 | Accessory retained |

#### Diaries and memory crafting

| Entry | Function |
| --- | --- |
| **White Witch’s Diary** | In-game guide to the contract, warriors, relics, purification, equipment and recipes. |
| **Lily’s Diary** | Combine the White Witch’s Diary and a Pure Elixir at a smithing table. While equipped in the Wanderer Log slot, each newly recorded undead type killed adds 3 percentage points of critical chance and 0.5 luck. |
| **Stone Tablet Fragment** | Eight stone blocks surrounding one Blight Fragment craft a tablet fragment. |
| **Cipher Manuscript** | Nine Cipher Fragments from chests form one manuscript. Combining it with a forged fragment produces the corresponding Blighted Memory and returns the forged fragment. |
| **Memory collection** | Collecting the other seven memories grants Ferin’s memory. Using Lily’s Diary in the main hand opens eight slots. Inserted memories work while the diary is equipped. Upgrades to warrior skills retain the original skill requirements. |

#### Eight Blighted Memories

|  | Memory | Effect |
| --- | --- | --- |
| ![](src/main/resources/assets/purified_undead/textures/item/blighted_memory_ferin.png) | **Ferin** | +150% damage to each assist strike. Also strengthens Blighted Guardian’s waves. |
| ![](src/main/resources/assets/purified_undead/textures/item/blighted_memory_groth.png) | **Gerrod** | Melee hits while falling deal 50% splash damage within 1.5 blocks. When a jumping strike stuns, nearby targets are stunned as well. |
| ![](src/main/resources/assets/purified_undead/textures/item/blighted_memory_guardians.png) | **Silva & Siegrid** | Adds about half a block of jump height and prevents fall damage. Dropping below 30% health grants Resistance III, Strength III and Regeneration III for 50 s, with a 3 min cooldown. |
| ![](src/main/resources/assets/purified_undead/textures/item/blighted_memory_julius.png) | **Julius** | Sprinting increases melee and projectile damage by 20%, plus 5% for every full 10% of movement speed gained beyond sprinting. |
| ![](src/main/resources/assets/purified_undead/textures/item/blighted_memory_ulv.png) | **Ulv** | Grants wall clinging and wall jumps. Restores 4 hunger and 4 saturation every 5 s. |
| ![](src/main/resources/assets/purified_undead/textures/item/blighted_memory_eleine.png) | **Eleine** | +50% swimming speed. Eleine’s orbs trigger on every eligible hit and deal 90% of its damage. |
| ![](src/main/resources/assets/purified_undead/textures/item/blighted_memory_hoenir.png) | **Hoenir** | Grants fire immunity. Melee hits roll independently for Wither, Poison, burning and freezing, each with a 25% chance and a 5 s duration. |
| ![](src/main/resources/assets/purified_undead/textures/item/blighted_memory_faden.png) | **Faden** | Grants Night Vision. Doubles eligible mob loot chances up to 100% without changing the quantity per drop. |

#### Configuration, administration and compatibility

| Category | Available settings |
| --- | --- |
| **Configuration** | [Settings, defaults and ranges](docs/CONFIG_REFERENCE.md) · [Commands and upgrades](docs/COMMANDS_AND_CONFIG.md) |
| **Acquisition and slots** | Fragment drop rate, warrior and relic slot counts, and individual unlock switches for the contract and warriors. |
| **Combat and movement** | Curse penalties, damage, critical hits, lifesteal, attack speed, reach, effect chances and durations, cooldowns, jump strength and dash speed. |
| **Progression and assists** | Talisman level cap, purification cost, Ferin’s damage and timing per strike, and level thresholds for the last two strikes. |
| **Relics and memories** | Relic strength, cooldown scaling, duplicate equipment rules, memory effects and the chest chance for Cipher Fragments. |
| **Foundry recipes** | A separate JSON file defines both inputs, output quantity, both fuel costs, processing time and template retention. Administrators can validate and reload recipes. Some general settings require a restart. |
| **Progress and add-ons** | Players can check their own progress. Administrators can manage warrior unlocks and progression. An API provides access to progression data for add-ons. |
| **Multiplayer** | Both the client and server require the mod, Curios API, GeckoLib and Patchouli for the matching Minecraft version and loader. |
| **Optional integrations** | Apothic Attributes with Placebo supports additional attributes. JEI displays processing recipes. Settings cover additional undead recognition and Malum soul harvesting with Blighted Guardian. |

</details>

### 1.1 · Blighted Rain

| Feature | Summary |
| --- | --- |
| **Blighted Rain and Snow** | Blighted precipitation in the Overworld gives exposed players Strength, Haste and Blight. Some mobs take damage or transform. |
| **Blighted mobs** | Adds Blighted variants of zombies, skeletons, villagers, illagers, livestock and spiders. A regular Pure Elixir cures Blighted Villagers. |
| **Weather controls** | Adds the eternal rain rule. The Still Rain Beacon suppresses natural Blighted Rain. The Blighted Rain Emblem triggers it on demand. |
| **Materials and food** | Adds Grave Mire Dust, Blighted Ruby, Blighted Meat and Cooked Blighted Meat. White and Scarlet Lotuses can be planted. |
| **Youth of the Cliff Village** | A rechargeable throwing weapon that deals area damage and stuns targets on impact. |
| **Headless Knight** | A shield that grants 5 armor when held in either hand. |

<details>
<summary><strong>1.1 details · Blighted Rain, creatures, drops and weapons</strong></summary>

#### Blighted precipitation and weather controls

| Feature | Default behavior |
| --- | --- |
| **Natural trigger** | While it is raining in the occupied Overworld and the event is ready, the world rolls a single 0.1% chance each second. |
| **Timing** | A message and sound give 15 s of warning. The event lasts 5–10 min and has a 15 min cooldown. Cold regions receive Blighted Snow. |
| **Exposure** | Exposed players gain Strength I, Haste I and Blighted Transformation. Roofs provide shelter and villagers seek cover. Susceptible mobs take 1 damage every 25 ticks. |
| **Immunity and ownership** | Undead other than phantoms are immune to rain damage. Tamed or owned mobs are protected. Blighted creatures do not burn in sunlight. |
| **Eternal Rain** | Disabling the rule restores the normal weather cycle. Ordinary rain can still turn Blighted. Each player receives one emblem on first joining a world created with Eternal Rain off. |
| **Still Rain Beacon** | Place a Shining Guardian Treasure above a beacon in the foundry. The treasure is retained. Powering the result with redstone on an amethyst block suppresses natural events and pauses the cooldown. It stays active when its chunk unloads. |
| **Blighted Rain Emblem** | Holding use for 2 s starts an event even during a cooldown or beacon suppression. Each use costs 1 of 20 durability. Active beacons resume suppression afterward. |

#### Blighted creatures and conversion

| Mobs | Conversion and traits |
| --- | --- |
| **Rain conversion** | Most eligible mobs convert after 10 s of accumulated exposure. Progress decays under cover. Villagers and chickens convert on lethal rain damage. |
| **Blighted Golem and Blighted King** | Use a Blighted Spirit with the contract equipped to convert an iron golem or evoker. From 1.3.1, the default immunity list prevents conversion by rain. The resulting mobs have 200 and 100 health respectively. |
| **Blighted Zombie, Drowned and Husk** | Higher health and attack damage, with slower movement. Drowned inflict Slowness and husks deal additional melee damage. |
| **Blighted Skeleton, Stray and Bogged** | Higher health and damage, slower movement and shooting. Strays retain Slowness arrows. Bogged retain poison arrows and are exclusive to 1.21.1. |
| **Blighted Villager** | Hostile after conversion. A drinkable Pure Elixir starts the cure, including extended and strong variants. Splash and lingering bottles do not work. |
| **Blighted Pillager, Vindicator and Witch** | Three hostile variants. Pillagers can still attack after losing their crossbows. Witches can drop Blight Elixirs. |
| **Blighted Pig, Cow, Sheep, Chicken, Horse and Donkey** | Pigs and cows also drop rotten flesh. Shearing sheep yields only red wool. Horses and donkeys retain their distinct appearances. |
| **Blighted Spider** | More health and slower movement. Each attack has a 10% chance to inflict Weakness for 10 s. |

#### Drops, food and weapons

|  | Item | Source and use |
| --- | --- | --- |
|  | **Grave Mire Dust** | Blighted Spiders have a 45% chance to drop 1–4. Looting can increase the amount. Used for both weapons below. |
|  | **Blighted Ruby** | Blighted Pillagers, Blighted Vindicators and the Blighted King have a 20% chance to drop one. Used for the Headless Knight. |
|  | **Blight Elixir and Blighted Rain Emblem** | Blighted Witches have a 25% chance to drop the elixir. Blighted zombie and skeleton variants have a 2.5% chance to drop an emblem, plus 1 percentage point per Looting level. |
|  | **Blighted Meat and Cooked Blighted Meat** | Some Blighted livestock drop extra meat. Raw meat briefly inflicts Poison and Weakness. Cooking in a furnace, smoker or campfire restores more hunger and removes both penalties. |
|  | **Lotuses** | White and Scarlet Lotuses can be placed as plants and retain their food effects. |
| ![](src/main/resources/assets/purified_undead/textures/item/cliff_village_youth.png) | **Youth of the Cliff Village** | Crafted with Blighted Meat, Blight Fragments and Grave Mire Dust. The projectile deals 7 base damage and stuns for 3 s within 2 blocks. It remains intact at zero charges and regains 1 of 10 every 30 s. Supports Power, Punch and Flame, excluding Infinity. |
| ![](src/main/resources/assets/purified_undead/textures/item/headless_knight.png) | **Headless Knight** | A shield crafted from planks, Grave Mire Dust and a Blighted Ruby. Grants 5 armor in either hand and accepts shield enchantments. |

#### Warrior unlocks and controls

| Feature | Change |
| --- | --- |
| **Eleine** | With an Ungifted Painting in the offhand, Blighted Drowned and Blighted Witches now count alongside ordinary drowned toward the three kills. |
| **Hoenir** | While affected by three or more harmful effects, killing any Blighted creature qualifies. Ordinary zombies no longer count. |
| **Faden** | Curing a Blighted Villager now also qualifies alongside curing a zombie villager. |
| **Abilities and settings** | Separate toggles control Ferin’s assists and the double jump/air dash pair. Both are enabled with unbound keys by default. Warrior and relic settings move to a dedicated accessory configuration. |
| **Guide and Creative mode** | The White Witch’s Diary adds weather, material and equipment entries. Blighted spawn eggs have their own Creative tab. |
| **1.1.1 hotfix** | Improves shader compatibility during rain and fixes accessory recovery after death, pending rewards when inventories fill up, and equipment and passenger handling during conversion. |

</details>

### 1.2 · Ferin Update

| Feature | Summary |
| --- | --- |
| **Ferin’s follow-up attacks** | The companion wisp launches a five-hit combo. Each slash has its own animation and flight path and briefly tracks its target. |
| **Knight Nocturne** | With Touhou Little Maid, a maid wearing the bound charm joins Ferin’s combo as an apparition. Her attack stats increase follow-up damage. |
| **Blighted Guardian** | Reworks the held model and sword waves. Each fully charged swing launches a random spectral weapon belonging to Ferin, Siegrid, Silva, Gerrod or Julius. |
| **Blighted conversion** | Wearing the Ancient Contract allows a Blighted Spirit to transform eligible mobs into Blighted variants. |
| **Items and interface** | Updates material, charm, memory, armor and spawn egg textures, the foundry model, Curios slot icons and Diary recipes. |
| **Tetra and Better Combat** | Pure Touch grants sword waves to socketed Tetra gear and supports repeated swings with Better Combat. Version 1.2.1 fixes missing waves on modified tools. |

<details>
<summary><strong>1.2 details · Ferin’s combo, Knight Nocturne, Guardian waves and integrations</strong></summary>

#### Ferin’s coordinated strikes

| Strike | Motion | Talisman level | Base multiplier |
| --- | --- | --- | --- |
| **First** | Diagonal slash | Starting level | 75% |
| **Second** | Rising return cut | Starting level | 75% |
| **Third** | Overhead chop | Starting level | 65% |
| **Fourth** | Spinning sweep | Level 5 | 65% |
| **Fifth** | Somersault finisher | Level 10 | 125% |

#### Traveling slashes and spectral weapons

| Feature | Effect |
| --- | --- |
| **Launch and tracking** | While the contract and Ferin are equipped, melee hits can trigger assists. Each slash launches from the orbiting wisp and tracks its target. If the target disappears, the slash continues in its current direction. |
| **Combo hits** | Each strike uses the damage of its own triggering hit and rolls its own critical chance. Later strikes can switch targets while earlier slashes remain in flight. |
| **Memory and mark** | Ferin’s memory multiplies each strike by 2.5. Hoenir’s mark adds a further 50% against a target marked by the same player. |
| **Blighted Guardian** | Each fully charged main-hand swing launches Ferin’s sword, Siegrid’s flail, Silva’s greathammer, Gerrod’s warhammer or Julius’s lance from the sword side. Each form has a 20% chance. |
| **Guardian wave** | Travels 1 block per tick for up to 15 blocks. Base damage is 120% of the triggering attack, with critical hits applied. Only fully charged swings release waves. A hit can trigger Ferin’s assist. |

#### Knight Nocturne and Touhou Little Maid

|  | Feature | Mechanic |
| --- | --- | --- |
| ![](src/main/resources/assets/purified_undead/textures/item/knight_nocturne.png) | **Altar crafting** | Knight Nocturne costs 0.1 power at the maid altar. The recipe uses one each of Pure Touch, a shrine, a netherite ingot, a diamond, a gold ingot and an iron ingot. |
|  | **Binding and equipment** | Sneak-use Knight Nocturne to bind it, then equip it in a maid’s accessory slot. The maid must belong to the bound player. Each player can bind one charm at a time. Sneak-using the same charm again unbinds it. |
|  | **Maid apparition** | The maid’s apparition attacks from the wisp during Ferin’s combo. Her base attack and attack modifiers contribute to assist damage. Supported Wine Fox models perform all five animations. |
|  | **Favor and death** | Every 20 hostile mobs killed by assists grant the maid 1 favor. If the bound maid dies, Ferin’s assists pause until the charm is unbound or worn again by the revived maid. |

#### Conversion, equipment integrations and interface

| Feature | Change |
| --- | --- |
| **Blighted Spirit** | With the contract equipped, a Blighted Spirit converts eligible mobs without rain. Successful conversions cost one spirit in Survival. Ownership protections still apply. |
| **Tetra socket** | Socketing Pure Touch at the workbench costs 1 integrity and grants 512 durability, 2 attack damage and the Blighted Guardian wave. |
| **Better Combat** | Blighted Guardian and socketed equipment release a wave on a fully charged main-hand strike, including held attacks. Feints do not trigger waves. |
| **Epic Fight** | Blighted Guardian releases waves on actual basic attacks. Holding a shared attack key prioritizes repeated swings. Bind the innate skill separately to use it. |
| **1.2.1 socket fix** | Already socketed modular swords, picks, shovels and cutting blades work without resocketing. A fully charged air swing also fires a wave. Damage scales with held attack damage. Removing the gem or breaking the item disables the effect. |
| **Equipment and models** | Redrawn materials, accessories, Lily’s Diary, all eight memories, Pure Touch, Pure Forbidden Fruit and Blighted spawn eggs. Updated Immaculate Armor icons and worn models, the Guardian’s blade and vortex, and the foundry chamber and suspended sword. |
| **Curios and White Witch’s Diary** | Distinct empty-slot icons identify the contract, warriors, relics and Wanderer Log. The diary adds missing recipes including the foundry, along with a Knight Nocturne entry. |

</details>

### 1.3.0 · Blighted Armaments

#### Breathgold and equipment

| Feature | Changes |
| --- | --- |
| **Breathgold Ore** | Player-placed Gold Ore in the Overworld converts to Breathgold Ore after 10 uninterrupted seconds of exposure to Blighted precipitation. |
| **Breathgold and Breathgold Ingot** | Mined Breathgold smelts into ingots in a furnace or blast furnace. Eight Gold Ingots around one Blighted Spirit yield eight Breathgold Ingots. |
| **Breathgold tools** | The sword, pickaxe, axe, shovel and hoe use Breathgold Ingots. Each has 375 durability and gold-tier enchantability. |
| **Breathgold armor** | The helmet, chestplate, leggings and boots have iron-tier defense, about 50% more durability than iron and gold-tier enchantability. |
| **Tetra integration** | Breathgold components use gold stats. Blighted Breath repairs held or worn gear exposed to Blighted precipitation. |

#### Immaculate equipment

| Feature | Changes |
| --- | --- |
| **Smithing and armor** | Immaculate armor now uses Breathgold armor in place of Netherite. Both tools and armor are upgraded with Purified Arcsteel and its smithing template. |
| **Immaculate tools** | Five new tools have diamond mining tier and Netherite durability. |
| **Immaculate Sword** | Melee hits remove one active buff and prevent it from returning. Removing another buff refreshes the 3-minute seal. Milk clears it. |
| **Immaculate Pickaxe** | Mining has a 30% chance to roll mineral drops again. Fortune applies to both rolls. Ore blocks are never duplicated. |
| **Immaculate Axe** | Chopping logs restores 1 durability. |
| **Immaculate Shovel** | Digging dirt or grass blocks has a 30% chance to yield 1–4 Blight Fragments. |
| **Immaculate Hoe** | Harvesting mature crops has a 30% chance to roll drops again. Fortune applies to both rolls. |
| **Blighted Guardian** | The new recipe uses Pure Touch, an Immaculate Sword and a Netherite Ingot down the middle column, in that order. |
| **Tetra integration** | Purified Arcsteel components use diamond stats and grant the same buff seal as the Immaculate Sword. |

#### Blighted ultimate spells

| Feature | Changes |
| --- | --- |
| **Secret Manuscript** | Crafted with eight sheets of paper around a Cipher Manuscript. Used in all eight ultimate scroll recipes. |
| **Blight-Eroded Witch’s Grimoire** | The base Grimoire has 8 slots. Tapping Use opens the wheel. Holding Use casts the selected spell. Each spell casts at level 5 with an independent cooldown. |
| **Iron’s Spells ’n Spellbooks** | The 10-slot Grimoire comes with 8 removable level 5 Blood scrolls. Equipping it grants +2 levels to all eight ultimates, +15% Blood spell power, +25% spell resistance and +300 maximum mana. |
| **Spell levels and damage** | Damage scales with the contract talisman level. The Arcane Anvil upgrades scrolls to level 10. Each spell level increases damage by 10% over the previous level. Effective level determines bonus effects. |

|  | Ultimate | Base cooldown | Effect and warrior bonus |
| --- | --- | --- | --- |
| ![](src/main/resources/assets/purified_undead/textures/item/thorn_cleave.png) | **Thorn Cleave** | 3 s | A 4-block downward slash erupts into thorns on impact. Counts as a Ferin follow-up attack. |
| ![](src/main/resources/assets/purified_undead/textures/item/lions_blood_roar.png) | **Lions Blood Roar** | 4 s | Releases four shockwaves in an 8-block radius. Gerrod adds a 3 s stun. |
| ![](src/main/resources/assets/purified_undead/textures/item/blasphemous_lance.png) | **Blasphemous Lance** | 7 s | After a 1.5 s charge, a 3×3 beam extends 16 blocks and hits every 0.5 s for 4 s. With Julius equipped, the beam ignores armor. Cooldown starts when the beam ends. |
| ![](src/main/resources/assets/purified_undead/textures/item/cleansing_needle_rain.png) | **Cleansing Needle Rain** | 6 s | A spinning blade fires 36 needles over 10 blocks. Hoenir adds 25% damage and inflicts Weakness V for 30 s. |
| ![](src/main/resources/assets/purified_undead/textures/item/blighted_howl.png) | **Blighted Howl** | 6 s | A ring of fire burns targets along its 4.5-block radius. Silva & Siegrid heal allies inside and grant Strength IV for 50 s. |
| ![](src/main/resources/assets/purified_undead/textures/item/blighted_orbs.png) | **Blighted Orbs** | 3 s | Fires 10 homing orbs. Eleine adds Blood Orb Exposure for 20 s, increasing damage taken by 10% per stack, up to 50 stacks. |
| ![](src/main/resources/assets/purified_undead/textures/item/wolf_slam.png) | **Wolf Slam** | 4 s | Strikes a 3.5×3.5 area ahead five times. With Ulv equipped, each target hit restores 5% of the caster’s maximum health. |
| ![](src/main/resources/assets/purified_undead/textures/item/wraith_talons.png) | **Wraith Talons** | 180 s | After 0.4 s, talons erupt 1 to 5 blocks ahead. Each target takes one hit. Faden adds one loot roll per mob struck. |

#### New Blighted mob drops

| New variant | Spawn conditions and combat |
| --- | --- |
| **Royal Knight Blighted Zombie** | Using another Blighted Spirit on a standard Blighted Zombie while wearing the Ancient Contract transforms it into a Royal Knight. It never spawns naturally. It has 200 health, a Breathgold Sword, a shield and 2–4 pieces of Breathgold armor. It can block, sweep, thrust and cleave. |

|  | Material | Dropped by | Base drop |
| --- | --- | --- | --- |
| ![](src/main/resources/assets/purified_undead/textures/item/experimental_sludge.png) | **Experimental Sludge** | Blighted Drowned | 1–3 |
| ![](src/main/resources/assets/purified_undead/textures/item/candle_stub.png) | **Candle Stub** | Blighted Villager, Blighted Golem | 1–3 |
| ![](src/main/resources/assets/purified_undead/textures/item/dirty_snow.png) | **Dirty Snow** | Blighted Stray | 1–3 |
| ![](src/main/resources/assets/purified_undead/textures/item/sinner_shackles.png) | **Sinner's Shackles** | Standard Blighted Zombie, standard Blighted Skeleton, Royal Knight Blighted Zombie | 40% chance of 1–2 |
| ![](src/main/resources/assets/purified_undead/textures/item/blighted_twig.png) | **Blighted Twig** | Blighted Pillager, Blighted Witch, Blighted Bogged (1.21.1 only) | 1–2 |
| ![](src/main/resources/assets/purified_undead/textures/item/broken_knight_sword.png) | **Ruined Knight's Sword** | Royal Knight Blighted Zombie | Always 1, unaffected by Looting |

#### Blighted weapons

|  | Weapon | Use and effect |
| --- | --- | --- |
| ![](src/main/resources/assets/purified_undead/textures/item/guardian_siegrid.png) | **Guardian Siegrid** | The flail circles in place on the ground. In midair it spins vertically and travels 3 blocks forward. Both attacks last 3 s and deal 5 damage per hit. |
| ![](src/main/resources/assets/purified_undead/textures/item/western_merchant.png) | **Western Merchant** | Summons a raven that follows the player and fires two magic bolts at nearby hostiles every 1.5 s. Using the bell again dismisses it. |
| ![](src/main/resources/assets/purified_undead/textures/item/castle_town_maiden.png) | **Castle Town Maiden** | Summons a hound that follows and defends its owner and hunts hostiles. Using the whistle recalls it. Sneaking while using it dismisses it. |
| ![](src/main/resources/assets/purified_undead/textures/item/fungal_sorcerer.png) | **Fungal Sorcerer** | Creates a 6×6 spore cloud for 20 s. Each pulse deals 6 poison damage and applies Slowness III for 4 s. |
| ![](src/main/resources/assets/purified_undead/textures/item/elder_crypt_keeper.png) | **Elder Crypt Keeper** | Lobs 8 shells in 0.5 s. Each deals 6 damage within 2 blocks of impact and inflicts Weakness I for 60 s. |
| ![](src/main/resources/assets/purified_undead/textures/item/fallen_archer.png) | **Fallen Archer** | Fires one arrow on a partial draw. A full draw fires 7 arrows at different speeds in a vertical spread. Each arrow can damage the same target. |
| ![](src/main/resources/assets/purified_undead/textures/item/floral_witch.png) | **Floral Witch** | Creates a 6×6 vortex for 5 s that roots targets and deals 6 Wither damage per pulse. Merging with spores creates a 6×6 mist for 20 s that deals 12 poison and 12 Wither damage per pulse. |
| ![](src/main/resources/assets/purified_undead/textures/item/fungi_and_flowers.png) | **Fungi and Flowers** | Creates a 9×9 mist for 30 s. Each pulse roots targets and deals 20 poison and 20 Wither damage. Half the health lost by non-allies inside heals the caster. Distant Longing protects allies inside from one hit or harmful effect. |
| ![](src/main/resources/assets/purified_undead/textures/item/fallen_sentinel.png) | **Mutated Sentinel** | Releasing after a 0.45 s charge launches a rotating spectral sword. It passes through walls and deals weapon damage over a 10-block path. |
| ![](src/main/resources/assets/purified_undead/textures/item/hidden_subject.png) | **Hidden Test Subject** | A successful block releases a shockwave that deals 5 damage to non-allies within 5 blocks. |
| ![](src/main/resources/assets/purified_undead/textures/item/dark_executioner.png) | **Dark Executioner** | After a 0.45 s charge, releasing summons an axe behind the nearest visible non-ally up to 16 blocks ahead. It strikes for weapon damage. |
| ![](src/main/resources/assets/purified_undead/textures/item/half_blighted_criminal.png) | **Half-Blighted Criminal** | Grants an air or underwater dash in the direction of aim while held in the main hand. Crossed slashes hit targets along the path. The 10 s cooldown persists through item swaps. Silva & Siegrid’s air dash takes priority. |
| ![](src/main/resources/assets/purified_undead/textures/item/forbidden_warrior.png) | **Warrior of the Forbidden Land** | Grants an extra midair jump with a rising claw attack while held in the main hand. Resets on landing and can follow Silva & Siegrid’s double jump. |
| ![](src/main/resources/assets/purified_undead/textures/item/cliff_village_chief.png) | **Cliff Village Chief** | Summons the Chief to leap forward and slam the ground, dealing 20 damage in a 7×7 area without breaking blocks. Cooldown of 30 s. |
| ![](src/main/resources/assets/purified_undead/textures/item/guardian_chief.png) | **Chief Guardian** | Swings a spiked flail for 3 s in an 11-block radius centered about 2 blocks ahead. Each hit deals 8 damage and inflicts Bleeding II for 5 s. |
| ![](src/main/resources/assets/purified_undead/textures/item/one_eyed_kings_shield.png) | **One-Eyed King's Shield** | A greatsword that suspends the wielder for 0.2 s before a plunge. Drop height increases the impact radius. Height and speed increase damage. A successful slam prevents fall damage. |
| ![](src/main/resources/assets/purified_undead/textures/item/rot_dragon_orphan.png) | **Orphan of the Rot Dragon** | Summons a dragon that leaves a 13×13 mist for 60 s. Every 0.5 s it deals 1 magic damage and adds a stack of Corrosion. Each stack lowers damage reduction by 10 percentage points. |

| Shared mechanics | Effect |
| --- | --- |
| **Weapon charges** | Rechargeable weapons remain intact when empty and regain one charge every 30 s in the inventory. Fallen Archer holds 180 charges. Other rechargeable weapons hold 9. |
| **Damage and assists** | Area and path attacks can hit neutral and passive mobs but spare allies. Special melee attacks can trigger Ferin’s assists. With Silva & Siegrid equipped, both flails benefit from assist damage bonuses. |

---

## 同人声明、素材与使用权限

莉莉模型制作参考了奶油桃（NaytoTime）公开的 YSM 模型。模组作者本人对原作者开源的精神深感钦佩，再次特表感谢。[完整署名与许可](docs/licenses/LILY_MODEL.md)

《涤净亡魂》是向《ENDER LILIES: Quietus of the Knights》致敬的非官方同人模组。项目与原作开发商、发行商及其他权利人无官方隶属、合作、授权或背书关系。原作名称、角色、世界观、音乐及其他相关内容的权利均归各自权利人所有。作者无意冒用官方身份、侵犯原作权利或替代原作游戏。

| 项目 | 说明 |
| --- | --- |
| 代码与图像 | 几乎全部代码采用 AI 辅助编程完成，由作者提出需求、实机测试并持续调整。几乎全部图像由 AI 生成或辅助修改，部分形象和像素风格可能与原作或 Minecraft 有出入。 |
| 音效 | 作者自行还原了部分原作音乐片段作为音效，未直接截取原作录音。原作音乐的创作权利归相应权利人所有。 |
| 代码与素材使用 | 项目原创代码和素材保留所有权利（All Rights Reserved）。公开源码不授予自由转载、提取素材或商业使用的许可。具体权限见[项目权利与署名说明](NOTICE.md)。 |
| 第三方内容 | 第三方内容遵循各自许可。白巫女手记沿用并修改的 Patchouli 书页纹理遵循 [CC BY-NC-SA 3.0](docs/licenses/PATCHOULI_TEXTURE.md)。 |
| 权利人联系 | 如相关权利人对内容使用有疑问，作者愿意沟通，并根据具体情况修改或移除相关内容。 |

## Fan project, credits and permissions

Special thanks to 奶油桃 (NaytoTime) and 龙某兄 for sharing the YSM model and animations we studied while creating Lily. [Credits and license](docs/licenses/LILY_MODEL.md)

Spirits of Purified Undead is an unofficial fan tribute to **ENDER LILIES: Quietus of the Knights**. It has no official affiliation, partnership, authorization or endorsement from the developers, publishers or other rights holders. The original game’s name, characters, setting, music and related content belong to their respective rights holders. The author has no intention of impersonating the creators, infringing their rights or replacing the original game.

| Subject | Statement |
| --- | --- |
| Code and artwork | Almost all code was developed with AI assistance. The author specified requirements, tested the mod in game and revised it throughout development. Almost all images were generated or edited with AI assistance. Details and pixel styles may differ from the original game or Minecraft. |
| Audio | The author recreated selected musical passages as sound effects without sampling the original recordings. Rights in the original compositions remain with their respective owners. |
| Code and asset use | All rights reserved for the project’s original code and assets. Public source access does not grant unrestricted permission to redistribute the project, extract assets or use them commercially. See the [project notices and credits](NOTICE.md). |
| Third-party content | Third-party content remains subject to its own licenses. The diary’s adapted Patchouli page textures are licensed under [CC BY-NC-SA 3.0](docs/licenses/PATCHOULI_TEXTURE.md). |
| Rights inquiries | The author welcomes inquiries from rights holders and will discuss appropriate changes or removal of the material concerned. |

---

[1.3.1 安装与更新 / Release guide](docs/RELEASE_V131.md) · [1.3.0 更新说明 / Release notes](docs/RELEASE_V130.md) · [早期版本 / Earlier releases](docs/HISTORY.md) · [配置 / Configuration](docs/COMMANDS_AND_CONFIG.md) · [API](docs/ADDON_API.md) · [许可与署名 / Credits and licenses](NOTICE.md)
