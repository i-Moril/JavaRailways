# 插件 API 审查与实施清单

## 接下来的工作

1. **核对覆盖范围。** 以三个模块当前生成的 Javadoc、源码声明及实际跨模块调用为入口。补上文档筛选遗漏的第一方协作、继承成员、扩展钩子和公开签名可达的返回类型。按模块、组件、调用方登记，标明待审查项。Core 的源码声明与入口证据见[逐项清单](research/core-api-inventory.md)。
2. **先审 Core 的 Infrastructure、Rail、Train。** 分别用编辑一段轨道与跨阶段撤销准备、读取轨道与扳动道岔、观察列车与安装控制器走通实际调用。针对每组留下当前调用示例、建议调用示例、底层机制的暴露理由和检查的去留；已有入口适用时直接保留。首轮调用链和待决项见 [Core 插件 API 首轮审查](research/core-api-review.md)。
3. **完成其余组件的审查。** Core 包括世界与事件、几何、渲染、线程和扩展宿主；Basic 包括动力学、进路、设备准备和编组资源；SimpleATO 包括第三方控制器、信号与停靠扩展、运行图动作、仿真和编组运营。回查原第 1–5 批的结果，并对照清单补齐遗漏的接口。原第 6–10 批涉及的领域纳入此处，具体接口取舍由新审查决定。
4. **按已定契约实施。** 一组操作可以独立迁移时，一起修改提供方、底层实现及调用方。记录删去了哪些检查、原来试图防止什么情况、剩余的有效约束由哪里保证。遇到需要选择公开能力或改变既有行为的问题，先交用户决策。
5. **验证与收尾。** 对照模块外 Java/Kotlin 用例、现有第一方消费者和生成的 Javadoc 复核可用性。按改动运行对应模块测试、Java 消费者编译及模块边界检查；若承诺已有插件二进制可继续工作，用旧版编译的调用方配新版提供方检查链接与行为。列明已验证范围和待决事项。

Trellis 自动注入会截断部分较长的规范。实施与复核时，直接从仓库读取与该组件相关的完整章节。

## 原第 1–5 批的实施与验证记录

以下记录对应截至 `f465f645` 已落地的工作，可用于复核兼容性与回归范围。

## 1. Basic → SimpleATO · 命令队列

已完成。队列源码只改包名和可见性，原有两个回归测试原样迁移。Basic 526 项和 SimpleATO 915 项测试通过，Basic 和 SimpleATO 的 Dokka、Java 插件示例编译及模块边界检查均通过。离线边界验证跳过 WebUI 前端安装和构建。

- 原样保留：命令、任务提交、版本拒绝及消费顺序。
- 简化后公开：无。
- 转 Internal：RevisionedCommandQueue、RevisionedCommand、CommandOfferResult 移入 SimpleATO。
- 迁移：SimpleATO.kt:187 的控制、任务、停靠队列及现有测试。检查相同输入下提交、拒绝和消费顺序。
- 校验：:Basic:test :SimpleATO:test。

## 2. SimpleATO / Basic · ATO 继承与动力学

已完成。第三方子类可继续完整替换 motionControlFrame，本批公开现有控制帧的值契约，保留执行器对该值的处理。Core 632 项、Basic 526 项、SimpleATO 917 项和 BukkitPlugin 976 项常规测试通过。另用仓库当前 S100 示例启用停车精度实验，三种停车方式在两个方向的六个场景均通过。旧冻结模型因部件动画格式过期在加载阶段被拒绝。Basic 和 SimpleATO 的 Dokka、Java 子类示例编译及模块边界检查均通过。离线验证跳过 WebUI 前端安装和构建。

- 原样保留：TrainController.prepareConsistChange、ControllerConsistState、PreparedControllerStateUpdate、TrainActuator、ControlDemand 及车辆控制数据。
- 简化后公开：AbstractATO 子类用 plan 提供需求，或通过 motionControlFrame 替换完整的 TrainControlFrame。ATP 确认状态查询及请求通过 Train 操作访问。停靠和手动接管时机保留。
- 转 Internal：RailwayControlRuntime、内置规划与可变约束管理。PreparedDynamicsChange 与 PreparedConfigurationDynamicsChange 成为 Basic、SimpleATO 和宿主之间的第一方配置接口。
- 迁移：AbstractATO.kt:29 和 SimpleATO.kt:784 附近的 motionControlFrame 扩展，以及 SimpleATO.kt:821、:873 的来源注册和联挂授权读取。Bukkit TrainResourceReloader.kt:174 迁到配置热换入口。保留现有状态更新安装。
- 校验：:Core:test :Basic:test :SimpleATO:test :BukkitPlugin:test。编译一个外部 AbstractATO 子类。覆盖控制器接管、编组变更、热换。

## 3. Core · 统一世界快照发布

已确认移除逐控制器同步发布回调。每辆车的 worker 在本轮工作结束后准备 ATO 状态和停站通知。完整世界帧的成功提交同时使本轮物理与 ATO 结果可读，等待本轮成功的调度器可以立即消费。

世界快照与 ATO 发布部分已验证。Core 633 项、Basic 526 项、SimpleATO 919 项、BukkitPlugin 978 项、SimpleSignals 672 项、WebUI 后端 71 项和 TunnelBridgeBuilder 34 项通过。WebUI 前端离线构建与 537 项测试通过。BukkitPlugin 启用仓库 S100 模型的停车精度实验，六个场景全部通过。Core、Basic 与 SimpleATO Dokka、Java 模块外消费者编译及模块边界检查通过。

独立速度、端点位置和占用属性已收回，单车快照属性已改为 Train.physicsSnapshot。同步调用方迁到现有快照值。控制器通过受保护的 headRailView 取得原限速采样点的实际轨道和朝向，前视与接管保留当前绑定的控制速度。

复验 7 个 JVM 模块共 3,832 项通过，BukkitPluginDev 编译通过。Java 消费者、Core／Basic／SimpleATO Dokka、模块边界及 S100 六个停车场景均通过。回归覆盖控制器解绑后快照保持原引用、跟车和控制初速度取零，以及 BA 方向位置投影。

- 原样保留：RailwayWorldFrameSnapshot、TrainFrameSnapshot、CarFrameSnapshot、RailwayOccupancySnapshot 的值用途与世界 Pre/Post 时序。
- 简化后公开：World.latestWorldFrame() 和 Train.physicsSnapshot。两个入口从相同的世界发布根取值，多车查询捕获一次。
- 转 Internal：单车计算暂存、候选构建、处理器注册、渲染通知。收回独立公开发布。
- 迁移：PhysicsCoordinator、CoreWorld 及建车、移除、反向、TP、编组发布路径。Basic SpeedSafetyMonitor 显式接收本轮单车候选，SignalEpochRuntime 继续处理完整候选。ATO 在 worker 准备控制结果，使用世界成功提交的边界决定结果与停站通知的可见性。Bukkit RailMapPreviewService 从同一世界快照读取。Dispatcher 保持原帧间读点。
- 校验：:Core:test :Basic:test :SimpleATO:test :BukkitPlugin:test，以及渲染和 WebUI 相关测试。验证提交前、提交后、失败、帧间变更和渲染通知，无未提交的新单车状态泄漏。

## 4. Core · 单车 TP 与 SimpleATO 批量摆位

已确认停帧由调用方负责，本批沿用现有坐标命名。现有维护摆位当场切换车端位置和轨道索引。worker 内摆位另行确定可见性和碰撞时机。

已完成。七个 JVM 模块共 3,833 项测试通过，其中 Core 的 17 项摆位测试覆盖了查询无副作用、嵌套发布、失败回滚及换向通知。Core、Basic 与 SimpleATO Dokka、Java 插件 API 编译和模块边界检查通过。使用仓库 S100 示例复验了六个停车场景。验证沿用已构建的 WebUI 前端产物。

- 原样保留：RailPositionSnapshot、RailInterval、整车摆位算法、停帧范围内统一发布与失败回滚。
- 简化后公开：World.withPhysicsStalled { ... }、Train.canTeleport(target)、Train.occupiedIntervalsAt(target) 和 Train.teleport(target)。单车查询只判断选定轨道的整车几何，跨列车政策由调用方负责。
- 转 Internal：PhysicsMaintenance 操作对象、TrainTeleportInspection、PreparedTrainTeleport 及事务暂存。复用 CorePhysicsMaintenance。
- 迁移：TimetableInitialPositioner.kt:137 读取占用并按最终布局检查后逐车 TP。TimetableDispatcher.kt:582 与 Bukkit GlobalTimetableReloadCoordinator.kt:266 均移除维护对象参数。
- 校验：:Core:test :SimpleATO:test :BukkitPlugin:test。覆盖两车换位、目标相撞、与未移动列车重叠以及后车失败时回滚前车。

## 5. Core · 逐车物理事件

已完成。八个 JVM 模块共 3,836 项测试通过，包含 18 项物理事件测试和 5 项冻结测试。Core Dokka、Java 插件订阅示例、BukkitPluginDev 编译及模块边界检查通过。仓库 S100 的六个停车场景与第 4 批相比，仿真步数、速度和停车结果一致。WebUI 验证沿用已构建的前端产物。

- 原样保留：世界级 PreTickEvent、PostTickEvent 在协调线程执行。现有碰撞事件保持原语义。
- 新增公开：TrainPreTickEvent、TrainPostTickEvent 在同一列车 worker 包住本轮物理工作。Post 携带 worker 从本车计算缓冲组装的完整 TrainFrameSnapshot，包含本轮列车结果和实际经过的区间。
- 转 Internal：worker 排班、控制器分支和结果转世界快照的暂存。
- 迁移：调整 PhysicsCoordinator 的工作循环和 CoreTrain 的快照组装，覆盖冻结或无控制器的车。协调线程复用同一份候选，保留全局占用、处理器和发布边界。以 Java 插件编译验证事件订阅和快照读取。
- 校验：:Core:test，覆盖世界与列车事件的线程、顺序、失败语义及不同列车状态。传送门或 worker TP 生效契约不在本批。
