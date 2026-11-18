# 实施清单

按顺序落地十批。每批把保留、公开后的语义、Internal 和调用方一起审查。第 1 批可独立完成。第 3、4、5 批各自验收物理阶段。第 10 批在快照、控制和信号边界稳定后处理。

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

## 6. Core / Basic · 基础设施编辑、寻路与计算工具

- 原样保留：拓扑、资源标识、编辑影响、冲突结果、道岔请求与结果、路线限制注册。PhysicalRouteDependencyCompiler 作为可直接调用的第一方纯查询保留。
- 简化后公开：用可覆盖完整同步编辑事务的操作入口统一取得、执行和释放许可。现有许可在调用方都可迁移前保留。
- 转 Internal：注册表修改、许可安装释放、PreparedRailCreationBatch 等轨道构建计划留在实现层或第一方宿主。线程桥接标为宿主专用。ExtensionDataContainer 收回可变槽位列表，保留插件注册、读取。
- 迁移：RailWandTopologyEditPlan.kt:68、BukkitPluginDev PhysTestCommand 和 SimpleSignalsWorldRuntime.kt:1906 按实际事务保护范围迁移。冻结路线计算继续直接使用编译器。
- 校验：:Core:test :Basic:test :BukkitPlugin:test :SimpleSignals:test，必要时编译 BukkitPluginDev。验证占用冲突、过期拓扑和异常释放。

## 7. Basic · 普通进路与设备准备

- 原样保留：request/progress、授权标识及范围、失败诊断、Pending、设备准备结果及信号的只读观察。
- 简化后公开：普通路线申请方提交路线和范围。资源提供方单独提供贡献与准备策略。
- 转 Internal：占用跟踪器更换、准备汇总和注册表更新。暂停释放与重新绑定保留在第一方接口，由现有 SimpleATO 换向流程调用。
- 迁移：RouteAuthorityAdmissionClient、TimetableDispatcher 和 DefaultInfrastructureResourceService。保留 SimpleSignals 附加资源策略及当前跨阶段换向和失败状态。编组操作在第 10 批迁移。
- 校验：:Basic:test :SimpleATO:test :BukkitPlugin:test :SimpleSignals:test。验证准备、拒绝、授权延长和换向资源释放。

## 8. SimpleATO · 信号、检查和停靠扩展

- 原样保留：SignalEpochSource、观察、限制值和路线限制注册。
- 简化后公开：InspectionUpdateHandler 返回一个完整替换快照。StationCallResolutionProvider 返回接受、拒绝或允许修改的参数，已验证路线由宿主管理。
- 转 Internal：TrainRestrictionPublisher 及内部状态、站台登记和候选选择、解析器注册表实现。
- 迁移：SimpleSignals 的 FixedBlockInspectionSource、ProtectionRegionInspectionSource，Bukkit 站点注册服务和 Java 示例。以 InspectionUpdate.kt:20、StationCallResolutionProvider.kt:28 为当前接口锚点。
- 校验：:SimpleATO:test :SimpleSignals:test :BukkitPlugin:test :BukkitPlugin:compileSignalApiConsumerJava。检查限制清除、已验证路线保持、解析器停用。

## 9. SimpleATO / Basic · 运行图动作与隔离仿真

- 原样保留：条件、动作扩展和配置值，车门等实际操作，PreparedSimulationFeature.install 和实际使用的 SimulationDomainTarget 能力。普通任务提交、线路查询保留。
- 简化后公开：明确动作启动、完成、取消和失败。两套动作接口只有在身份和行为一致时共用必要契约。仿真保留捕获源定义、安装新实例两步。
- 转 Internal：Dispatcher 轮询适配、注册表实现、运行图和站点解析的仿真聚合对象、DefaultSimulationDomainTarget。线路重置中间候选归宿主。
- 迁移：Dispatcher、BukkitTrainOperationGateway、SimulationTrainOperationGateway、IsolatedTimetableSimulationFactory 和 SimpleSignals 仿真安装。保留运行图格式。
- 校验：:Basic:test :SimpleATO:test :BukkitPlugin:test :SimpleSignals:test，覆盖动作完成与取消、正式运行和仿真的状态隔离、现有运行图加载。

## 10. Core / Basic / SimpleATO · 联挂、解编与编组账本

- 原样保留：couplingModes.enter/status、Train.splitBefore、实际物理结果、SimpleSignals 决定资源与释放位置的能力。
- 简化后公开：物理成功事件提供实际列车与编组，信号策略只接收其所需的路线、列车和资源值。
- 转 Internal：Core CouplingApproachProof、限距、恢复保持，Basic FormationChangeHandle、阶段和 prepare/seal/bind/resume，SimpleATO 专用任务起点、结果接管、账本提交与恢复。精确车体几何继续供第一方复用。
- 迁移：先迁 SimpleSignals 的正式运行和仿真策略，再迁 CouplingModeRuntime、TimetableDispatcher、FixedFormationOutputHandoff、SimpleATO 及 Bukkit 恢复装配。保持物理、资源和运营结果一致。删除交接或改为新车重新计算属于独立行为变更。
- 校验：:Core:test :Basic:test :SimpleATO:test :BukkitPlugin:test :SimpleSignals:test。测试手动与 ATO 联挂、解编、资源释放、重启恢复。

## 每批合入前

- Trellis 会截断部分长规范的自动注入。相关批次的实施和检查应从仓库直接读取适用章节，尤其是 Core 的 runtime-publication、train-physics，Basic 的 route-resource-admission，SimpleATO 的 dispatcher-runtime 和 SimpleSignals 规范索引。
- 用生产调用点和 Java 示例验证没有遗留旧接口。公开签名改动运行 :BukkitPlugin:compileSignalApiConsumerJava、对应模块 :dokkaGeneratePublicationHtml 和根项目 verifySignalModuleBoundaries。运行 git diff --check。
- 核对同一批接口、实现、消费者和验证均在提交范围内。行为变化超出该批时，记录具体差异和验收方案，再进入对应的设计评审。
- 当前任务创建只交付规划文件。进入实现阶段前按 Trellis 工作流复核计划并显式启动任务。
