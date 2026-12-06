# 秽鬼武装第十一步 · 铁之咒语旧版兼容

开发版 `1.3.0-armaments.11`。铁之咒语仍是可选模组。

| Minecraft | 铁之咒语最低版本 | 官方发布 |
| --- | --- | --- |
| Forge 1.20.1 | `1.20.1-2.1.0` | [2.1.0](https://modrinth.com/mod/irons-spells-n-spellbooks/version/qkN5fpMc) |
| NeoForge 1.21.1 | `1.21-3.4.4` | [3.4.4](https://modrinth.com/mod/irons-spells-n-spellbooks/version/qoBnKL48) |

魔女之书的铁之咒语配方按物品注册表选择材料。有血腥羊皮纸时四角用血腥羊皮纸，缺少时四角改用原版纸。怨念污秽、颓残之书和下界合金锭的位置一致。未安装铁之咒语时继续使用本体的书与笔配方和八槽轮盘。

联动版魔女之书有十个槽位，初始八张五级奥义可以拆卸和转移。Forge 2.x 通过原生书页与卷轴 NBT 读写，已取出的书页会保持空置。该版本还为玩家补上法术书饰品槽，以支持佩戴属性和奥义等级加成。早期版本用铁之咒语自身的冷却表和同步方法，贯枪继续在释放结束后开始冷却。

## 验证和整合包限制

在独立游戏实例核对条件配方、原生铭刻台拆卷和换槽、佩戴五级升至七级、八招施放及原生冷却。针对不同版本的验证入口为 `src/smoke/java/dev/purifiedundead/validation/IronVersionChecks.java`，仅用于测试世界。各交付目录的 `validation.log` 列出实际运行的组合。

- Forge 铁之咒语 2.1.0 与 Tetra 6.9.0 同装时，铁之咒语自己的客户端 Tetra 属性面板会调用已经移除的 `StatGetterPercentAttribute.withOffset(double)` 并中止加载。2.1.0 的通过记录使用未安装 Tetra 的实例。需要 Tetra 6.9.0 的整合包可使用实测通过的铁之咒语 3.15.4。
- NeoForge 铁之咒语 3.4.4 的 Patchouli 指南有页面引用该包未注册的 `irons_spellbooks:arcane_debris`。该问题出现在铁之咒语自己的指南构建期间，八个奥义的运行时验证通过。
- Forge 源码构建会额外读取一个编译用的 3.16.3 API 来编译新版卷轴构造器。离线构建可通过 `-Piron_properties_api_jar=<官方 3.16.3 JAR 路径>` 指定。发布包只包含本模组的适配类。
