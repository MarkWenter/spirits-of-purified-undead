# 莉莉更新 · 随行模块

开发版本 `1.3.1-lily.1`。随行已内置于 `purified_undead`。安装对应主模组和原来的前置即可。请移除老的独立 `lily_preview` 演示包，避免重复注册 `/lily` 和播放两套效果。无需迁移存档。

## 试用

在允许指令的开发世界中，由拥有权限等级 2 的玩家执行。

| 指令 | 行为 |
| --- | --- |
| `/lily normal` | 开启随行或换为原初外观 |
| `/lily blight` | 开启随行或换为半秽变外观 |
| `/lily corrupt` | 开启随行或换为完全秽变外观 |
| `/lily status` | 查看当前移动状态、驻留或搜索信息及对象编号 |
| `/lily assist` | 触发召唤动画，可连续使用 |
| `/lily off` | 结束自己的随行并清理显示对象 |

三种形态共用行为。切换外观不重置随行进度，登出后清除测试开关。显示对象 `purified_undead:lily` 无生命值，不保存。由随行模块负责生成和回收，单独执行 `/summon` 不会绑定玩家。

本阶段沿用两处已有联动。玩家实际佩戴「西丽亚与西丽德」时，莉莉可按地形选择二段跳和接续冲刺。玩家的费林显示对象进入世界并通过归属检查后，莉莉配合做召唤动作。没有额外剑气、伤害、正式饰品、配方、获取流程或追忆结算。

## 维护边界

[莉莉模块](../../src/main/java/dev/purifiedundead/lilyupdate/)与主模组之间只有初始化和传送通知两个外部入口。

| 位置 | 责任 | 调整时需要注意 |
| --- | --- | --- |
| [LilyUpdateContent](../../src/main/java/dev/purifiedundead/lilyupdate/LilyUpdateContent.java) | 注册随行显示类型、事件和客户端入口 | 只由主类初始化一次，专服不初始化客户端 |
| [LilyConnections](../../src/main/java/dev/purifiedundead/lilyupdate/LilyConnections.java) | 读取有效饰品槽、观察费林加入事件 | 只读。起跳与冲刺时均重新判断，保留主模组原有战斗流程 |
| [LilyTeleportMixin](../../src/main/java/dev/purifiedundead/mixin/LilyTeleportMixin.java) | 在原版玩家传送返回后通知随行模块 | 不改传送坐标、返回值或取消状态。通知会按随行记录合并 |
| `LilyFollow` | 保存当前会话、清理、切换形态、调度寻路预算 | 每个玩家最多一条有效记录。禁用或退出后释放对象 |
| `LilyBrain`、`LilyGround`、`LilyPath`、`LilyJump` | 驻留、轨迹、地形、局部寻路和位移 | 不读取骨骼、动画名或具体装备。只接收二段跳资格判断 |
| `LilyFigure`、`LilyForm`、`LilyMove` | 同步主人、形态、移动意图、开始时间、召唤和隐藏状态 | 保持枚举顺序和同步字段一致，世界位移只由服务端决定 |
| [client](../../src/main/java/dev/purifiedundead/lilyupdate/client/) | 独立的动作时钟、骨骼采样、外观、挂点照明和足下特效 | 每个显示对象单独保留过渡姿势。模型重载后按骨架更新缓存 |

模型和动画位于 `assets/purified_undead/` 下的 `geo/lily/`、`animations/lily/`、`textures/entity/lily/`，特效轨迹在 `fx/lily/`。三套模型各复用 83 段动作。调整头发、服饰和贴图时只改对应资源。改动骨骼和动作名时，同时检查 `LilyClient`、`LilyPlayer`、`LilyClips` 和 `LilyMotion` 的挂点、时长、循环与映射。只有行动语义发生变化时才需要检查服务端状态。展示路线、录制场景和测试探针不打入主模组。

## 回归

[模块边界测试](../../src/test/java/dev/purifiedundead/lilyupdate/client/LilyBoundaryTest.java)随 Gradle 的 `test` 任务运行，检查主模组引用、服务端与客户端隔离、三套资源骨骼和动画时序。另需在开发实例中验证小范围驻留、转向、跨沟时更换饰品、潜行召唤、深水、飞行、短距离传送、被移除后重建、旁观与关闭清理。专服检查 `help lily`、`help purifiedundead` 和无主显示对象清理。
