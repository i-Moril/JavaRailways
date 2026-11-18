# API 边界设计

## 可见性原则

- 第三方公开接口表达需要跨边界传递的业务操作、值和扩展点。单次操作内部的准备、排队、提交、发布和清理归现有实现方。
- 同一 Gradle 模块独用的类可设为 Kotlin internal。仍需跨模块的实现协作保持第一方边界，先迁调用方再收回旧 API。直接复用语义清楚的接口，例如 PhysicalRouteDependencyCompiler，避免逐方法转发。
- Core 负责物理几何、编组、物理时序与发布。Basic 负责动力学和进路资源。SimpleATO 负责运营、控制策略与账本。Bukkit 负责平台装配和效果。独立的 SimpleSignals 决定信号和附加资源策略。

## 快照与事件

- 现状见 Core/src/main/java/work/art1st/javarailways/core/physics/tick/PhysicsCoordinator.kt:799 和 Core/src/main/java/work/art1st/javarailways/core/physics/CoreWorld.kt:1498。当前先发布各车，再构建世界候选，最后提交完整世界。
- 目标数据流为「计算各车结果 → 暂存本轮不可变数据 → 内部处理器消费本轮数据 → 提交完整世界快照 → 公共查询与世界 Post 事件」。World 提供完整快照查询，Train.publishedFrame 按 train ID 从该根查询。新建尚未发布的车和退休车要有明确查找结果，Core 的准备路径使用内部几何及暂存结果。
- 建车、反向、TP、联挂、解编和移除可能在同一物理编号内产生新快照。验收按发布对象及实际成员判断一致性。对外渲染通知随成功发布，现有渲染消费及 Dispatcher 的采样阶段保持。
- SpeedSafetyMonitor 直接消费本轮单车候选，SignalEpochRuntime 在提交前处理完整世界候选。取消协调器逐控制器同步发布回调。列车 worker 在本轮物理工作完成后准备 ATO 累计里程、控制和运营状态以及停站通知。只有对应世界帧成功发布时，读取方才可消费这些结果。保留编组保持和碰撞冻结分支，以及等待物理步成功后运行调度器的顺序。WebUI 实时地图每次采样一份世界根。
- 世界 Pre/Post 保留现有位置和顺序。在本项目物理语义中，协调器是世界的串行物理线程，逐车 worker 是并行工作线程。新增 TrainPreTickEvent / TrainPostTickEvent 配对包围逐车工作。TrainPostTickEvent 给出本轮车体结果与实际经过区间，发生在世界提交之前。监听器访问的状态、worker 允许的操作和失败语义要写清。冻结和无控制器的列车也应有明确的事件语义。传送门执行及 worker TP 何时更新占用另行设计。

## 单车 TP 与批量摆位

- 公共接口采用 Train.canTeleport(target)、Train.teleport(target) 和目标车体占用查询，以 RailPositionSnapshot 和 RailInterval 表达位置和占用。单车判断是沿当前选定轨道的整车几何可行性。
- 复用 CorePhysicsMaintenance、CoreTrain.prepareTeleportGeometry 等现有求解、事务和回滚机制。PhysicsMaintenance 的具体操作对象、TrainTeleportInspection、PreparedTrainTeleport 及暂存进入内部。停帧范围仍供 SimpleATO 执行整个批次。
- SimpleATO 负责选车、选位置，并以所有参与者完成 TP 后的布局比较目标和未移动列车。两个 canTeleport 为真不代表目标互不重叠。批量检查、应用和发布处于同一个停帧事务，应用失败仍回滚。来源见 TimetableInitialPositioner.kt:137。

## 资源保护与编组

- 基础设施编辑保留影响范围、请求及冲突诊断。同步编辑可用作用域操作收拢获取许可、校验、执行、清理。先对照 RailWandTopologyEditPlan 与 SimpleSignalsWorldRuntime 中实际许可范围，确认新入口覆盖完整事务后才收回公开许可对象。
- 保留普通进路申请、查询等待、授权范围和失败原因，同时区分申请者与资源提供者。设备准备的 Pending、成功、安全中止和失效有真实消费者。占用跟踪器维护和准备汇总留给宿主。反向的暂停释放及重新绑定继续由现有运营步骤驱动，保留跨阶段时序。
- Core 内部管理联挂接触、几何与运动保持。Basic 收回 FormationChangeHandle、九阶段状态及相关转换接口。SimpleATO 收回任务专用起点、结果接管和编组账本的写入与恢复。
- 普通联挂使用 couplingModes.enter/status，解编使用 Train.splitBefore。Core 成功事件公开物理结果。第三方信号仍收到计算附加资源和释放位置所需的列车、路线与资源事实。SimpleSignals 的 FixedBlockRouteResourcePolicy 在正式运行及仿真均需迁移。已有资源交接与恢复语义保留，改为结果列车直接按新车规划是后续独立变更。

## 控制器、插件扩展与宿主装配

- 保留第三方 AbstractATO 继承、TrainActuator、控制需求、制动及车辆控制值。子类通过 motionControlFrame 提供整份控制帧，并可自行决定是否复用默认参考目标、ATP 目标、坡度和输入不可用原因。基类把返回值交给 SimpleATO 内部的 RailwayControlRuntime 执行。内置控制器仍可在模块内部管理保护来源和联挂授权。
- 保留 TrainController.prepareConsistChange、ControllerConsistState、PreparedControllerStateUpdate 的现有支持。配置热换通过第一方 TrainConfigurationController 准备更新，保留 Basic 的设备历史及已有安装顺序。
- 检查回调以一个替换快照表达现有结果。站点解析让调用方提出允许的变更，由宿主保管已验证路径。公开注册及插件策略，隐藏注册表、站台登记、轮询和聚合对象。
- 运行图动作与 Basic 平台动作只在完成、取消、身份和失败语义一致时共享契约。隔离模拟保留先捕获定义、再创建目标世界独立状态的能力。保留 SimpleSignals 实际依赖的 SimulationDomainTarget 方法。
- Core 的轨道构建计划、摆位准备及精确停驶车体几何保留为第一方能力。宿主的线程桥接不扩散到业务代码。插件扩展注册和读取保留，可变槽位列表收回实现层。

## 验证与回退

接口变化与现有消费者同提交或同批 review。失败时按批回退，由既有事务负责状态回滚。保留当前持久化形状，不以兼容分支维持新旧 API。实现期间如发现某个接口必须同时改变采样时机、状态所有权、控制流程或持久化语义，先重审该批范围及验收条件。
