# 伊莱恩魔弹与莉莉的渡鸦

适用 Forge 1.20.1 和 NeoForge 1.21.1 的 `1.3.1-lily.10`。客户端和服务端需一起更新到协议 20。旧客户端缺少魔弹新增的实体同步字段，尤其在 1.21.1 上，按旧数组下标接收新字段可能导致连接中断。

## 魔弹

- `EleineCombatEvents` 通过 `configure` 发射伊莱恩的协同魔弹。白金色亮核外有橙色碎焰、断开的紫环和稀疏的紫色光点。弹体靠近镜头时淡出，避免在第一人称遮住视野。触发、追踪、伤害、击中和寿命规则沿用原实现。
- 两种西方商人渡鸦均调用 `configureRaven`，沿用黑红弹体、烟尘、余烬和三道拖尾。两种发射方式共用实体 ID。同步字段 `ELEINE_EFFECT` 默认关闭，只区分渲染和尾粒子。伤害、阵营和速度判定不读取该字段。
- 图集 `textures/entity/eleine_orb.png` 为 256×256。前三排共 12 帧，末排储存尾迹截面和光点。客户端用同一张图集绘制，最多读取已有的 10 个历史点，在真实弹道上截取 1.85 格，最多补 5 个发光点。无需新增实体或逐刻同步尾迹。Forge 的相机局部 X 轴与 NeoForge 方向相反，已在渲染时对齐。
- 美术维护可将 pixelfx 本地检出放在项目根的 `.tools/pixelfx`，运行 `node scripts/generate-eleine-orb.mjs --preview`。生成器使用其数学和 PNG 工具。运行模组和构建 JAR 只需提交的图集。

## 渡鸦

莉莉的水平朝向在 `LilyConnections` 中取自随行实体，经过 `Keepsake.Companion` 传给渡鸦。出生、停留、转向和归队的悬停位置与朝向均跟随莉莉。瞄准和短暂的攻击收尾仍优先看向目标。玩家自己的渡鸦继续跟随玩家朝向。所有权、攻击归属与魔犬逻辑保持原样。渡鸦无需读取莉莉的骨骼、眼睛动画或模型文件。

## 专项复验

- 独立开发服运行 `runServer -I scripts/eleine-server.gradle`，使用开发服已有的 EULA 记录和新世界。核对 `ELEINE_ORB_OK`、`RAVEN_FACING_OK`、`ELEINE_SERVER_OK`，包括反向朝向、远距归队、锁敌和恢复。测试假玩家关闭额外暴击概率以便核对基础命中数值。
- 仅在一次性开发存档 `diary-validation` 内运行 `runClientSmoke -I scripts/eleine-client.gradle`。场景会移动测试玩家、调整时间并搭建临时背景。核对 `ELEINE_ORBS_TRACKING_OK` 和 `ELEINE_ORBS_OK`。先检查集成服追踪的两枚实体，再以可重复的客户端轨迹拍摄夜间对照、转弯、迎面、刚发射和白天对照。对照图上方是伊莱恩，下方是渡鸦。
- 从 NeoForge 工程运行时，初始化脚本使用上一级的 `../scripts/`。所有测试类只在开发环境启用。
