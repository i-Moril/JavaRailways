# Core 插件 API 首轮审查

源码基线为 `codex/railway-api-boundaries@cff9e675`。本轮沿 Infrastructure 编辑、Rail 查询与道岔操作、Train 观察与控制的生产路径审查。以下为拟议的发布边界，具体接口仍待定。代码位置以仓库相对路径表示，可用类名或方法名定位。

[Core 逐项接口清单](core-api-inventory.md)含具体签名、调用证据与源码位置。

## Infrastructure

### 单次拆轨

- **当前用法。** `World.removeRail(rail)` 已经能在世界要求的执行线程上直接拆轨。Core 在同一结构事务中收集被拆轨道及相连端点，计算受影响的轨道、拓扑节点及物理资源，向注册表取得保护，再检查受影响轨道的列车占用。调用返回的 `CompletionStage` 表示清理何时完成。旧句柄遇到同 ID 的新轨道会被拒绝。[World API](../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/World.kt) · [CoreWorld.removeRail 和 ensureRailEditProtected](../../../../Core/src/main/java/work/art1st/javarailways/core/physics/CoreWorld.kt)
- **建议契约。** 先沿用 `world.removeRail(rail)`。普通调用方提供轨道，并处理占用、资源冲突或对象已替换等领域错误。继续由 Core 计算影响范围并持有保护。当前同步拒绝与异步清理失败通过不同通道返回，发布文档应明确调用点与等待限制。如要统一失败类型，按实际需要先确定调用方是否会据此重试或给出诊断。
- **拟清理的调用方。** `/phys` 的创建和清理路径用 `permit.use { ... }`，实际类型退成 `AutoCloseable`，未进入 `permit.execute` 授权范围。Core 只复用当前线程已进入的许可，故已持有的同一份许可可能反过来阻挡实际改轨。清理路径在拆轨前已注销可视对象，还可能留下不一致的显示。先以真实创建、拆除入口验证，再改用已有许可的执行范围或已有单次拆轨入口。两条路径各自要保留的保护范围不同。[PhysTestCommand](../../../../BukkitPluginDev/src/main/kotlin/work/art1st/javarailways/bukkit/tests/PhysTestCommand.kt) · [InfrastructureEditPermit](../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/api/infrastructure/InfrastructureEditPermit.java) · [注册表的活动许可作用域](../../../../Core/src/main/java/work/art1st/javarailways/core/physics/infrastructure/InfrastructureCoordinationRegistry.kt)

### 跨阶段编辑与资源协调

- **当前用法。** RailWand 先获取影响范围的许可，异步准备撤销数据，再到世界 owner 上 `permit.execute { commit(...) }`，最后关闭许可。SimpleSignals 的定义编辑也有许可和暂存提交。Basic 的进路已分配资源，信号定义的长期依赖，以及编辑者的短期许可，是三种用途不同的保护。前两种会实际阻挡结构编辑，长期依赖本身允许相互重叠。[RailWand.prepareUndo 调用链](../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/tool/RailWand.kt) · [SimpleSignalsWorldRuntime 定义提交](../../../../SimpleSignals/src/main/kotlin/work/art1st/javarailways/simplesignals/runtime/SimpleSignalsWorldRuntime.kt) · [InfrastructureResourceService](../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/api/infrastructure/InfrastructureResourceService.java)
- **建议契约。** 跨阶段工具继续用已有的获取、执行和关闭许可。把 Core 的许可 ID、线程作用域栈、进入范围后的嵌套保护放在协调实现里。普通轨道编辑复用现有操作。确有独立信号或建轨插件要保护自定义编辑时，再决定哪些编辑影响和冲突信息要作为第三方稳定契约。Basic 的自定义资源提供需要稳定资源身份，字符串内部如何编码道岔端口或交叉点精度，当前由同一套工厂生成，可留在实现里。
- **发现的冗余字段。** `InfrastructureCoordinationRegistry.validateEdit` 校验编辑范围内的引用是否还存在。注册表另行检查冲突，但这两步都未读取 `TopologyEditRequest.topologyRevision`。Bukkit 的 `acquireEditPermit` 也只转发。RailWand 自己比较受影响轨道与准确对象身份，SimpleSignals 自己在许可取得后和最终提交时比较拓扑根。这些判断目前承担真实职责。建议去掉许可请求中未参与决策的版本字段，把过期结果归到使用准备结果的操作。直接恢复全局版本相等检查会改变无关建轨后是否仍可提交的行为，应作为单独决定。SimpleSignals 在解读许可获取结果时处理了 `STALE_TOPOLOGY`，现有注册表不会从这一步产生它。最终提交产生的 stale 结果仍有消费者。[TopologyEdit 数据类型](../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/TopologyEdit.kt) · [许可转发](../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/api/internal/DefaultInfrastructureResourceService.kt) · [RailWandTopologyEditPlan](../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/tool/RailWandTopologyEditPlan.kt)
- **暂保留的校验。** 活动 claim 与编辑许可之间的冲突、受影响轨道的实际占用、异步准备后的基线复核，分别覆盖不同失败条件。RailWand 同一 owner 回调中已经成功检查 `editPlan.isCurrent(expectedWorld)`，随后在收集通知前又执行一次 `editPlan.requireCurrent(expectedWorld)`。两者相邻，前者直接结束回调，后者抛出异常并进入失败处理。收敛前需核实该 owner 范围是否排除并行拓扑写入，以及保留哪种用户反馈。这和取得许可前、后隔着注册表调用的检查分开审查。

## Rail

### 方向、位置和轨道几何

- **当前用法。** 查站点位置时，SimpleATO 根据 AB 或 BA 手动转换弧长，再用 `rail.getView(direction).getRailLocationAt(directedArc)`。Bukkit 把 `RailPositionSnapshot` 转回实时位置也再做一次同样的换算。`Rail.curve` 与 `RailView.curve` 的类型均为 `PrimeCurve`，沿返回类型可见切割、拼接、采样构造和持久化协议。`Bogie.location` 的公开类型直接来自实现包 `RailLocationWithFacing`，还可经 `Bogie.moveForward` 单独移动转向架。[Rail 与 RailView](../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/RailView.kt) · [PrimeCurve](../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/curve/PrimeCurve.kt) · [Bogie](../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/Bogie.kt) · [Bukkit 位置解析](../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/util/RailSnapshotLocation.kt)
- **建议契约。** 查询方能读取轨道身份、弧长、位置、切向与法向，以及按方向读取可达和当前选定的后续轨道。单点采样的调用示例为 `rail.getView(ViewDirection.AB).getRailLocationAt(10.0)`。已有 `RailPositionSnapshot` 值形式继续用于位置传递，若需要重复解析该类型，可复用同一套位置转换逻辑。发布前审查直接读取 `Rail.curve` 的调用者，再决定保留哪个现有几何类型供查询。建轨消费者仍需要切割拼接，如 RailWand 和 Basic 的 RailCurvePartitioner。持久化由第一方宿主使用，单独移动转向架归 Core 解算。编组渲染仍按快照采样车体及转向架。
- **有效检查。** 弧长越界、AB 与 BA 换算及当前轨道身份会改变查询结果。几何改型应覆盖同一坐标的双向采样、切向方向与端点边界，避免只验证调用编译。

### 扳道岔

- **已有第三方路径。** `infrastructure.selectTurnout(plugin, worldId, request)` 进入 Basic 的 `ManualTurnoutSelectionRuntime`。它在帧间用当前拓扑解析端点，检查冲突与占用，使用同一 claim 设置两条对应的有向连接，然后发布最新选择。结果区分已选中、已有该选择、资源冲突和物理占用。[Bukkit 服务](../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/api/infrastructure/InfrastructureResourceService.java) · [ManualTurnoutSelectionRuntime](../../../../Basic/src/main/java/work/art1st/javarailways/basic/infrastructure/ManualTurnoutSelectionRuntime.kt)
- **拟收回的能力。** `RailView.selectNextRail(other)` 更改单向的后续连接，还可传 null 清除；内部检查连接合法性与资源/占用。普通扳道岔直接使用现有第三方入口。Basic 路线准备已经持有资源授权，可以继续用第一方执行能力，保留 `LiveTurnoutSelection` 对两端的准备和应用。迁移时需保留部分失败和占用检查的实际语义。只有在两个方向的写入共用同一个有效检查范围时，才考虑合并 Core 与 Basic 的重复解析或占用检查。[单向写入](../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/RailView.kt) · [Basic 的双向操作](../../../../Basic/src/main/java/work/art1st/javarailways/basic/infrastructure/LiveTurnoutSelection.kt)
- **版本的实际含义。** 该请求的拓扑版本用于临时 claim 的 owner revision，选路使用的是当前拓扑。现有测试特意验证了旧版本号在端点仍合法时可成功。应先修正契约表述，是否删掉版本字段与迁移调用方一并评估。[TurnoutWandSelectionTest](../../../../BukkitPlugin/src/test/java/work/art1st/javarailways/bukkit/tool/TurnoutWandSelectionTest.kt)

## Train

### 观察、维护与局部物理工作

- **建议保留的真实调用。** 同步观察取得一次 `val frame = train.physicsSnapshot ?: return`，从同一份帧读位置、速度、占用和方向。多车同时读取一次 `world.latestWorldFrame()`。逐车 worker 在 `TrainPostTickEvent.frame` 取得本轮该车的候选值。停帧守卫和摆位入口沿用 `world.withPhysicsStalled { if (train.canTeleport(target)) train.teleport(target) }`。批量 TP 还要用 `occupiedIntervalsAt` 比较最终布局，仍由 SimpleATO 决策。[Train](../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/Train.kt) · [逐车事件触发](../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/PhysicsCoordinator.kt) · [SimpleATO 初始摆位](../../../../SimpleATO/src/main/kotlin/work/art1st/javarailways/simpleato/timetable/TimetableInitialPositioner.kt)
- **拟收回的发布入口。** `Train.commit()` 可直接重建世界占用并发布完整世界帧。`TrainController.commit()` 也会转调它。帧间 TP 和正常物理步已有提交所有者。要同时审两条继承链，并把仍需显式发布的 Core 构造、测试和第一方驱动路径迁回对应的发布入口。保留渲染对象用于平台提交的 `Synchronizable` 用法。[CoreTrain.commit](../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreTrain.kt) · [TrainController.commit](../../../../Core/src/main/java/work/art1st/javarailways/core/api/control/TrainController.kt)
- **控制器真实需求。** SimpleATO 调度器和 Bukkit 控制管理、命令都要安装或移除控制器。外部 Java 示例也编译了该操作。保留 `train.setController(replacement)` 在世界 owner 帧间完成替换的契约。文档写清新控制器属于该车、退休车不能换绑、失败时原绑定有效。登记表和引用的更新顺序留在实现。直接在 owner 上更换与排队更换有不同的完成时机。如果后续要给第三方自动调度，需要单独决定是否暴露由宿主调度的操作。[Java 插件消费示例](../../../../BukkitPlugin/src/signalApiConsumer/java/example/signaladdon/SignalApiConsumerPlugin.java) · [Bukkit TrainControlManager](../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/control/TrainControlManager.kt)
- **移动权限。** 现有第三方控制器子类已可用 `moveControlledTrain(distance, speed)` 提交同一 tick 的位移和速度。公开的 `Train.moveTrainForward(distance)` 在 Core 走相同的移动实现，但速度参数固定为零。现有文档将时机限定在拥有该车的控制器 tick，方法本身没有检查调用者身份。建议将此能力限定在正确的控制器职责内。若第一方还有直接调用，需要逐一迁移。逐车事件中的 TP 保留为已有待设计议题，和本轮的距离移动接口分开处理。
- **实质性保护。** `setController` 对当前列车对象的检查阻止退休对象换绑，对 `controller.train` 的检查阻止其他车的控制器误绑。协调器登记一致性检查属于内部断言。当前对同一引用重复赋值会在这些检查前直接返回，弱化文档承诺与改变运行行为是两件不同的事。
- **待进一步审查。** `World` 上的联挂证据、接触、限距以及保持恢复有 Basic 与 SimpleATO 消费者。先按第一方的物理与运营职责追踪，随后再决定是否保留证据与复核步骤。高级编组流程、车体精确几何证明及各个停止校验未在本轮定案。

## 待决项与验证

1. **第三方轨道编辑范围。** 已有拆轨和道岔操作，第一方 RailWand 使用完整建轨和跨阶段撤销。需要确认第三方发布目标是否包含建轨、接轨、替换曲线或跨阶段编辑。这个决定直接影响要稳定的几何构建、准备结果及许可类型。
2. **第三方直接移动列车。** 建议第三方用控制器提出位移和速度，常规维护用已有停帧 TP。需要确认普通插件是否存在独立于这两种入口的直接位移用例。该决定影响能否从通用 Train 移除距离移动。
3. **验证范围。** 本轮为静态核对，`/phys` 及其他行为尚未运行。后续验证应包含 Core、Basic、BukkitPlugin、SimpleATO 和 SimpleSignals 受影响入口，外部 Java/Kotlin 消费示例及 Javadoc。收回接口成员或改返回类型是源码和 JVM 链接变更，发布前需核对真实使用者。
4. **Core 剩余覆盖。** 世界执行模式与 tick 管理器、事件总线、渲染与平台提交、线程宿主、扩展数据与销毁、异常类、拓扑完整数据形状，以及三个模块间的深层编组流程待后续审查。此记录只覆盖上述真实入口和可从签名直接达到的能力。
