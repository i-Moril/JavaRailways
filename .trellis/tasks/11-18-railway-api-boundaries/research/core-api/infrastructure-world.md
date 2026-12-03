# Core API · 世界与基础设施

- **建议公开。** 世界与列车查找、一致的世界快照、已使用的拓扑查询和单次拆轨。外部资源提供者确有用例时，保留其所用的稳定身份和冲突事实。
- **建议第一方。** 帧提交前的 `RailwayEpochProcessor`、世界运行模式和调度装配、联挂验证与保持恢复。它们分别服务信号处理、宿主和 Basic / SimpleATO 的跨阶段流程。
- **待决。** 第三方是否需要跨阶段编辑及长期保护依赖。许可协议的版本字段与实际有效性检查脱节。各命令分支应由使用准备结果的操作明确报告。

[总目录](../core-api-inventory.md) · [首轮调用链审查](../core-api-review.md)

## api.physics

### RailwayEpochProcessor

模块外直接引用。SimpleATO。[SimpleATO/SignalEpochRuntime](../../../../../SimpleATO/src/main/kotlin/work/art1st/javarailways/simpleato/signal/SignalEpochRuntime.kt#L8)

- `fun interface RailwayEpochProcessor` · 第一方候选 · 提交前同步处理候选帧 · [14](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/RailwayEpochProcessor.kt#L14)
- `fun process(frame: RailwayWorldFrameSnapshot)` · Completes all synchronous work derived from this immutable \[frame\], or throws. · [16](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/RailwayEpochProcessor.kt#L16)

### RailwayWorldFrameSnapshot

模块外直接引用。Basic、BukkitPlugin、SimpleATO。[Basic/RailwayObservation](../../../../../Basic/src/main/java/work/art1st/javarailways/basic/api/observation/RailwayObservation.kt#L3) · [BukkitPlugin/DefaultRailwayObservationService](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/api/internal/DefaultRailwayObservationService.kt#L8) · [SimpleATO/SignalEpochRuntime](../../../../../SimpleATO/src/main/kotlin/work/art1st/javarailways/simpleato/signal/SignalEpochRuntime.kt#L9)

- `@ConsistentCopyVisibility data class RailwayWorldFrameSnapshot private constructor( val physicsEpoch: Long, val topologyRevision: Long, val trains: List<TrainFrameSnapshot>, val occupancy: RailwayOccupancySnapshot, val activeContinuations: ActiveRailContinuationsSnapshot )` · Immutable value-only publication for one completed world physics epoch. · [21](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/RailwayWorldFrameSnapshot.kt#L21)
- `val physicsEpoch: Long` · completed physics epoch represented by every train frame · [22](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/RailwayWorldFrameSnapshot.kt#L22)
- `val topologyRevision: Long` · runtime structural topology revision used by this publication · [23](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/RailwayWorldFrameSnapshot.kt#L23)
- `val trains: List<TrainFrameSnapshot>` · immutable train frames sorted by stable train ID · [24](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/RailwayWorldFrameSnapshot.kt#L24)
- `val occupancy: RailwayOccupancySnapshot` · immutable swept-occupancy index built once from these train frames · [25](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/RailwayWorldFrameSnapshot.kt#L25)
- `val activeContinuations: ActiveRailContinuationsSnapshot` · immutable live turnout selections captured for the same world frame · [26](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/RailwayWorldFrameSnapshot.kt#L26)
- `companion object` · [48](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/RailwayWorldFrameSnapshot.kt#L48)
- `@JvmStatic fun create( physicsEpoch: Long, topologyRevision: Long, trains: Collection<TrainFrameSnapshot>, activeContinuations: ActiveRailContinuationsSnapshot ): RailwayWorldFrameSnapshot` · Validates and defensively copies one completed world publication. · [51](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/RailwayWorldFrameSnapshot.kt#L51)

### World

模块外直接引用。Basic、BukkitPlugin、SimpleATO。[Basic/BasicWorldDataAccessors](../../../../../Basic/src/main/java/work/art1st/javarailways/basic/BasicWorldDataAccessors.kt#L3) · [BukkitPlugin/DefaultInfrastructureResourceService](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/api/internal/DefaultInfrastructureResourceService.kt#L57) · [SimpleATO/SimpleATOWorldData](../../../../../SimpleATO/src/main/kotlin/work/art1st/javarailways/simpleato/SimpleATOWorldData.kt#L5)

继承的 Core 公共成员。[Extendable](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/plugin/Extendable.kt#L6)（`forEachExtensionData`, `getExtensionDataOrNull`, `registerExtensionData`, `requireExtensionData`）

- `interface World : Extendable<Any>` · Platform-independent collection of rails, trains, Tick services, and module extension data. · [17](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/World.kt#L17)
- `val executionMode: WorldExecutionMode` · Immutable runtime mode; not part of the world's persisted infrastructure or runtime data. · [19](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/World.kt#L19)
- `val maximumPhysicsDeltaSeconds: Double` · Immutable upper bound on one controller physics step, in seconds. · [26](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/World.kt#L26)
- `val tickManager: TickManager` · 待审 · 注册任务和驱动宿主循环都可达 · [29](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/World.kt#L29)
- `val allTrains: Collection<Train>` · Currently loaded trains. · [32](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/World.kt#L32)
- `fun latestWorldFrame(): RailwayWorldFrameSnapshot?` · 公开 · 一次捕获完整世界帧，多车一致读取 · 调用 [SimpleATO/CurrentUnitCirculation](../../../../../SimpleATO/src/main/kotlin/work/art1st/javarailways/simpleato/timetable/CurrentUnitCirculation.kt#L15) · [39](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/World.kt#L39)
- `val topologyState: TopologyState` · 公开候选 · 读取结构拓扑 · [48](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/World.kt#L48)
- `fun registerTopologyChangeListener( listener: work.art1st.javarailways.core.api.physics.rail.topology.RailTopologyChangeListener ): AutoCloseable` · 待审 · 发布前时序和失败影响需写入契约 · [55](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/World.kt#L55)
- `fun <T> withPhysicsStalled(action: () -> T): T` · 公开 · 停帧摆位的事务范围 · 调用 [SimpleATO/TimetableDispatcher](../../../../../SimpleATO/src/main/kotlin/work/art1st/javarailways/simpleato/timetable/TimetableDispatcher.kt#L582) · [68](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/World.kt#L68)
- `fun getTrain(name: String): Train?` · 公开 · 查找当前列车 · [72](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/World.kt#L72)
- `fun inspectCouplingApproach( request: work.art1st.javarailways.core.api.physics.train.CouplingApproachRequest ): work.art1st.javarailways.core.api.physics.train.CouplingApproachInspection` · 第一方候选 · 联挂几何与运行授权的协调 · [79](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/World.kt#L79)
- `fun inspectCouplingModeEntry( approachingTrainId: String, stationaryTrainId: String, maximumGapMeters: Double ): work.art1st.javarailways.core.api.physics.train.CouplingApproachInspection` · 第一方候选 · 联挂模式准入 · 调用 [SimpleATO/CouplingModeRuntime](../../../../../SimpleATO/src/main/kotlin/work/art1st/javarailways/simpleato/coupling/CouplingModeRuntime.kt#L52) · [94](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/World.kt#L94)
- `@org.jetbrains.annotations.ApiStatus.Experimental fun completeCouplingContact( proof: work.art1st.javarailways.core.api.physics.train.CouplingApproachProof ): work.art1st.javarailways.core.api.physics.train.CouplingContactCompletion` · 第一方候选 · 执行物理接触步骤 · 调用 [Basic/PreparedFormationAdmission](../../../../../Basic/src/main/java/work/art1st/javarailways/basic/infrastructure/admission/PreparedFormationAdmission.kt#L429) · [112](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/World.kt#L112)
- `fun validateCouplingApproach( proof: work.art1st.javarailways.core.api.physics.train.CouplingApproachProof ): Boolean` · 第一方候选 · Basic 编组资源使用 · [119](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/World.kt#L119)
- `fun validateCouplingApproachGeometry( proof: work.art1st.javarailways.core.api.physics.train.CouplingApproachProof ): Boolean` · 第一方候选 · Basic 编组资源检查几何 · 调用 [Basic/RouteResourceAdmissionEngine](../../../../../Basic/src/main/java/work/art1st/javarailways/basic/infrastructure/admission/RouteResourceAdmissionEngine.kt#L1155) · [124](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/World.kt#L124)
- `fun validatePublishedCouplingApproach( proof: work.art1st.javarailways.core.api.physics.train.CouplingApproachProof ): Boolean` · 第一方候选 · 按发布状态复核 · 调用 [SimpleATO/RailwayControlRuntime](../../../../../SimpleATO/src/main/kotlin/work/art1st/javarailways/simpleato/control/RailwayControlRuntime.kt#L64) · [133](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/World.kt#L133)
- `fun clampCouplingApproachDistance( proof: work.art1st.javarailways.core.api.physics.train.CouplingApproachProof, requestedDistanceMeters: Double ): Double` · 第一方候选 · 控制器限制接近位移 · 调用 [SimpleATO/RailwayControlRuntime](../../../../../SimpleATO/src/main/kotlin/work/art1st/javarailways/simpleato/control/RailwayControlRuntime.kt#L151) · [142](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/World.kt#L142)
- `fun releaseFormationMovementHold( hold: work.art1st.javarailways.core.api.physics.train.FormationMovementHold ): Boolean` · 第一方候选 · 运营交接后解除物理保持 · 调用 [Basic/FormationOutputAdmission](../../../../../Basic/src/main/java/work/art1st/javarailways/basic/infrastructure/admission/FormationOutputAdmission.kt#L318) · [152](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/World.kt#L152)
- `fun restoreFormationMovementHold( trainId: String, expectedCarIds: List<String> ): work.art1st.javarailways.core.api.physics.train.FormationMovementHoldRestoration` · 第一方候选 · 启动恢复重新设置保持 · 调用 [SimpleATO/SimpleATOWorldData](../../../../../SimpleATO/src/main/kotlin/work/art1st/javarailways/simpleato/SimpleATOWorldData.kt#L66) · [162](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/World.kt#L162)
- `fun getRail(id: UUID): Rail?` · 公开 · 按持久轨道 ID 查找 · [170](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/World.kt#L170)
- `fun removeRail(rail: Rail): java.util.concurrent.CompletionStage<Void>` · 公开 · Core 计算影响，等待阶段表示清理完成 · 调用 [BukkitPluginDev/PhysTestCommand](../../../../../BukkitPluginDev/src/main/kotlin/work/art1st/javarailways/bukkit/tests/PhysTestCommand.kt#L320) · [177](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/World.kt#L177)

### WorldElement

当前扫描未找到模块外直接引用。

- `interface WorldElement` · [3](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/WorldElement.kt#L3)
- `val world: World` · [4](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/WorldElement.kt#L4)

### WorldExecutionMode

模块外直接引用。BukkitPlugin、SimpleATO。[BukkitPlugin/TrainReverseBehaviorListener](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/behavior/TrainReverseBehaviorListener.kt#L3) · [SimpleATO/RailwayControlRuntime](../../../../../SimpleATO/src/main/kotlin/work/art1st/javarailways/simpleato/control/RailwayControlRuntime.kt#L9)

- `enum class WorldExecutionMode` · Runtime mode selected when a world is created; it does not grant thread or platform access. · [4](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/WorldExecutionMode.kt#L4)
- `LIVE` · [5](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/WorldExecutionMode.kt#L5)
- `SIMULATION` · 直接引用 SimpleATO。[SimpleATO/TimetableDispatcher](../../../../../SimpleATO/src/main/kotlin/work/art1st/javarailways/simpleato/timetable/TimetableDispatcher.kt#L5157) · [6](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/WorldExecutionMode.kt#L6)

## api.physics.infrastructure

### InfrastructureBlocker

模块外直接引用。Basic。[Basic/ManualTurnoutSelection](../../../../../Basic/src/main/java/work/art1st/javarailways/basic/api/infrastructure/ManualTurnoutSelection.kt#L3)

- `class InfrastructureBlocker( val kind: InfrastructureBlockerKind, val owner: InfrastructureOwner, overlappingResources: Collection<InfrastructureResource> )` · One owner/revision preventing an edit or exclusive live claim. · [109](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/InfrastructureResource.kt#L109)
- `constructor( val kind: InfrastructureBlockerKind, val owner: InfrastructureOwner, overlappingResources: Collection<InfrastructureResource> )` · [109](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/InfrastructureResource.kt#L109)
- `val kind: InfrastructureBlockerKind` · [110](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/InfrastructureResource.kt#L110)
- `val owner: InfrastructureOwner` · [111](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/InfrastructureResource.kt#L111)
- `val overlappingResources: List<InfrastructureResource>` · [114](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/InfrastructureResource.kt#L114)

### InfrastructureBlockerKind

当前扫描未找到模块外直接引用。

- `enum class InfrastructureBlockerKind` · [101](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/InfrastructureResource.kt#L101)
- `LIVE_RUNTIME_CLAIM` · Exclusive resource use held by an admitted runtime route. · [103](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/InfrastructureResource.kt#L103)
- `EDIT_PERMIT` · Another infrastructure mutation is currently in progress. · [105](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/InfrastructureResource.kt#L105)

### InfrastructureClaimSnapshot

模块外直接引用。BukkitPlugin。[BukkitPlugin/InfrastructureResourceService](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/api/infrastructure/InfrastructureResourceService.java#L7)

- `data class InfrastructureClaimSnapshot( val owner: InfrastructureOwner, val footprint: InfrastructureFootprint )` · Immutable read-only diagnostic view of one live route claim. · [175](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/InfrastructureResource.kt#L175)
- `constructor( val owner: InfrastructureOwner, val footprint: InfrastructureFootprint )` · [175](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/InfrastructureResource.kt#L175)
- `val owner: InfrastructureOwner` · [176](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/InfrastructureResource.kt#L176)
- `val footprint: InfrastructureFootprint` · [177](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/InfrastructureResource.kt#L177)

### InfrastructureDependencies

模块外直接引用。Basic、SimpleATO。[Basic/PhysicalRouteDependencyCompiler](../../../../../Basic/src/main/java/work/art1st/javarailways/basic/api/infrastructure/PhysicalRouteDependencyCompiler.kt#L8) · [SimpleATO/TimetableDispatcher](../../../../../SimpleATO/src/main/kotlin/work/art1st/javarailways/simpleato/timetable/TimetableDispatcher.kt#L15)

- `class InfrastructureDependencies( railIds: Collection<UUID>, topologyNodeKeys: Collection<StableTopologyNodeKey>, resourceIds: Collection<StableInfrastructureResource> )` · Non-exclusive infrastructure references required by one long-lived runtime or plan owner. · [31](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/InfrastructureDependencies.kt#L31)
- `constructor( railIds: Collection<UUID>, topologyNodeKeys: Collection<StableTopologyNodeKey>, resourceIds: Collection<StableInfrastructureResource> )` · [31](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/InfrastructureDependencies.kt#L31)
- `val railIds: Set<UUID>` · [36](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/InfrastructureDependencies.kt#L36)
- `val topologyNodeKeys: Set<StableTopologyNodeKey>` · [37](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/InfrastructureDependencies.kt#L37)
- `val resourceIds: Set<StableInfrastructureResource>` · [38](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/InfrastructureDependencies.kt#L38)
- `override fun equals(other: Any?): Boolean` · [46](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/InfrastructureDependencies.kt#L46)
- `override fun hashCode(): Int` · [49](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/InfrastructureDependencies.kt#L49)

### InfrastructureDependencyMutationResult

模块外直接引用。BukkitPlugin、SimpleATO。[BukkitPlugin/InfrastructureResourceService](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/api/infrastructure/InfrastructureResourceService.java#L4) · [SimpleATO/InfrastructureDependencyService](../../../../../SimpleATO/src/main/kotlin/work/art1st/javarailways/simpleato/timetable/InfrastructureDependencyService.kt#L3)

- `data class InfrastructureDependencyMutationResult( val status: InfrastructureDependencyMutationStatus, val detail: String = "" )` · [75](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/InfrastructureDependencies.kt#L75)
- `constructor( val status: InfrastructureDependencyMutationStatus, val detail: String = "" )` · [75](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/InfrastructureDependencies.kt#L75)
- `val status: InfrastructureDependencyMutationStatus` · [76](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/InfrastructureDependencies.kt#L76)
- `val detail: String` · [77](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/InfrastructureDependencies.kt#L77)
- `val successful: Boolean` · [79](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/InfrastructureDependencies.kt#L79)

### InfrastructureDependencyMutationStatus

模块外直接引用。BukkitPlugin。[BukkitPlugin/DefaultInfrastructureResourceService](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/api/internal/DefaultInfrastructureResourceService.kt#L5)

- `enum class InfrastructureDependencyMutationStatus` · [63](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/InfrastructureDependencies.kt#L63)
- `APPLIED` · [64](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/InfrastructureDependencies.kt#L64)
- `REPLACED` · [65](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/InfrastructureDependencies.kt#L65)
- `REMOVED` · [66](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/InfrastructureDependencies.kt#L66)
- `UNCHANGED` · [67](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/InfrastructureDependencies.kt#L67)
- `INVALID_REFERENCE` · [68](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/InfrastructureDependencies.kt#L68)
- `OWNER_REVISION_CONFLICT` · [69](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/InfrastructureDependencies.kt#L69)
- `EDIT_IN_PROGRESS` · [70](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/InfrastructureDependencies.kt#L70)
- `WORLD_UNAVAILABLE` · [71](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/InfrastructureDependencies.kt#L71)
- `SERVICE_CLOSED` · [72](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/InfrastructureDependencies.kt#L72)

### InfrastructureDependencyRequest

模块外直接引用。BukkitPlugin、SimpleATO。[BukkitPlugin/InfrastructureResourceService](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/api/infrastructure/InfrastructureResourceService.java#L5) · [SimpleATO/FrozenRouteEditProtection](../../../../../SimpleATO/src/main/kotlin/work/art1st/javarailways/simpleato/timetable/FrozenRouteEditProtection.kt#L4)

- `data class InfrastructureDependencyRequest( val owner: InfrastructureOwner, val dependencies: InfrastructureDependencies )` · Applies or replaces one owner's complete dependency declaration against the current topology. · [53](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/InfrastructureDependencies.kt#L53)
- `constructor( val owner: InfrastructureOwner, val dependencies: InfrastructureDependencies )` · [53](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/InfrastructureDependencies.kt#L53)
- `val owner: InfrastructureOwner` · [54](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/InfrastructureDependencies.kt#L54)
- `val dependencies: InfrastructureDependencies` · [55](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/InfrastructureDependencies.kt#L55)

### InfrastructureDependencySnapshot

模块外直接引用。BukkitPlugin。[BukkitPlugin/InfrastructureResourceService](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/api/infrastructure/InfrastructureResourceService.java#L6)

- `data class InfrastructureDependencySnapshot( val owner: InfrastructureOwner, val dependencies: InfrastructureDependencies )` · [58](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/InfrastructureDependencies.kt#L58)
- `constructor( val owner: InfrastructureOwner, val dependencies: InfrastructureDependencies )` · [58](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/InfrastructureDependencies.kt#L58)
- `val owner: InfrastructureOwner` · [59](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/InfrastructureDependencies.kt#L59)
- `val dependencies: InfrastructureDependencies` · [60](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/InfrastructureDependencies.kt#L60)

### InfrastructureFootprint

模块外直接引用。Basic。[Basic/ManualTurnoutSelectionRuntime](../../../../../Basic/src/main/java/work/art1st/javarailways/basic/infrastructure/ManualTurnoutSelectionRuntime.kt#L6)

- `class InfrastructureFootprint(resources: Collection<InfrastructureResource>)` · Complete immutable live-claim resource set acquired or released as one atomic unit. · [83](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/InfrastructureResource.kt#L83)
- `constructor(resources: Collection<InfrastructureResource>)` · [83](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/InfrastructureResource.kt#L83)
- `val resources: List<InfrastructureResource>` · [84](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/InfrastructureResource.kt#L84)
- `override fun equals(other: Any?): Boolean` · [93](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/InfrastructureResource.kt#L93)
- `override fun hashCode(): Int` · [96](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/InfrastructureResource.kt#L96)
- `override fun toString(): String` · [98](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/InfrastructureResource.kt#L98)

### InfrastructureMutationResult

模块外直接引用。Basic、BukkitPlugin。[Basic/RouteResourceAdmissionEngine](../../../../../Basic/src/main/java/work/art1st/javarailways/basic/infrastructure/admission/RouteResourceAdmissionEngine.kt#L5) · [BukkitPlugin/DefaultInfrastructureResourceService](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/api/internal/DefaultInfrastructureResourceService.kt#L9)

- `class InfrastructureMutationResult( val status: InfrastructureMutationStatus, blockers: Collection<InfrastructureBlocker> = emptyList(), val detail: String = "" )` · Typed result; every non-successful mutation leaves the registry unchanged. · [148](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/InfrastructureResource.kt#L148)
- `constructor( val status: InfrastructureMutationStatus, blockers: Collection<InfrastructureBlocker> = emptyList(), val detail: String = "" )` · [148](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/InfrastructureResource.kt#L148)
- `val status: InfrastructureMutationStatus` · [149](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/InfrastructureResource.kt#L149)
- `val detail: String` · [151](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/InfrastructureResource.kt#L151)
- `val blockers: List<InfrastructureBlocker>` · [153](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/InfrastructureResource.kt#L153)
- `val successful: Boolean` · [155](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/InfrastructureResource.kt#L155)

### InfrastructureMutationStatus

模块外直接引用。Basic、BukkitPlugin。[Basic/ManualTurnoutSelectionRuntime](../../../../../Basic/src/main/java/work/art1st/javarailways/basic/infrastructure/ManualTurnoutSelectionRuntime.kt#L7) · [BukkitPlugin/DefaultInfrastructureResourceService](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/api/internal/DefaultInfrastructureResourceService.kt#L10)

- `enum class InfrastructureMutationStatus` · [122](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/InfrastructureResource.kt#L122)
- `ACQUIRED` · A new complete footprint was recorded. · [124](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/InfrastructureResource.kt#L124)
- `REPLACED` · An existing footprint was atomically replaced, possibly without changing its owner revision. · [126](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/InfrastructureResource.kt#L126)
- `RELEASED` · The exact owner revision was released. · [128](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/InfrastructureResource.kt#L128)
- `UNCHANGED` · The identical request was already held by the same platform owner. · [130](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/InfrastructureResource.kt#L130)
- `WORLD_UNAVAILABLE` · The world is unloaded, disabled, or was never registered. · [132](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/InfrastructureResource.kt#L132)
- `INVALID_RESOURCE` · A referenced rail/object does not exist according to its authoritative provider. · [134](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/InfrastructureResource.kt#L134)
- `RESOURCE_PROVIDER_FAILED` · An authoritative resource provider threw while validating; nothing was acquired. · [136](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/InfrastructureResource.kt#L136)
- `OWNER_REVISION_CONFLICT` · The logical owner, expected revision, or platform owner did not match. · [138](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/InfrastructureResource.kt#L138)
- `RESOURCE_CONFLICT` · At least one overlapping runtime claim or edit permit blocks the operation. · [140](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/InfrastructureResource.kt#L140)
- `NOT_FOUND` · The exact live claim requested for release or update was not found. · [142](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/InfrastructureResource.kt#L142)
- `SERVICE_CLOSED` · The world-local registry has already been closed. · [144](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/InfrastructureResource.kt#L144)

### InfrastructureOwner

模块外直接引用。Basic、BukkitPlugin、BukkitPluginDev、SimpleATO、SimpleSignals。[Basic/ActiveRouteAdmissionSnapshot](../../../../../Basic/src/main/java/work/art1st/javarailways/basic/api/route/ActiveRouteAdmissionSnapshot.kt#L4) · [BukkitPlugin/InfrastructureEditPermit](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/api/infrastructure/InfrastructureEditPermit.java#L3) · [BukkitPluginDev/PhysTestCommand](../../../../../BukkitPluginDev/src/main/kotlin/work/art1st/javarailways/bukkit/tests/PhysTestCommand.kt#L12)

- `data class InfrastructureOwner( val ownerId: String, val revision: Long )` · Stable logical owner and its applied/request revision. · [61](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/InfrastructureResource.kt#L61)
- `constructor( val ownerId: String, val revision: Long )` · [61](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/InfrastructureResource.kt#L61)
- `val ownerId: String` · [62](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/InfrastructureResource.kt#L62)
- `val revision: Long` · [63](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/InfrastructureResource.kt#L63)

### InfrastructureResource

模块外直接引用。Basic、BukkitPlugin、SimpleATO。[Basic/RouteAdmission](../../../../../Basic/src/main/java/work/art1st/javarailways/basic/api/route/RouteAdmission.kt#L4) · [BukkitPlugin/DefaultInfrastructureResourceService](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/api/internal/DefaultInfrastructureResourceService.kt#L12) · [SimpleATO/IsolatedTimetableSimulation](../../../../../SimpleATO/src/main/kotlin/work/art1st/javarailways/simpleato/timetable/simulation/IsolatedTimetableSimulation.kt#L8)

- `sealed interface InfrastructureResource` · Stable infrastructure identity used by live claims and runtime resource arbitration. · [7](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/InfrastructureResource.kt#L7)
- `fun overlaps(other: InfrastructureResource): Boolean` · Returns true when both identities protect any common infrastructure. · [9](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/InfrastructureResource.kt#L9)

### PhysicalResourceIdentity

模块外直接引用。Basic。[Basic/PhysicalTopologyResources](../../../../../Basic/src/main/java/work/art1st/javarailways/basic/infrastructure/PhysicalTopologyResources.kt#L4)

- `object PhysicalResourceIdentity` · Stable physical conflict identities shared by editing and route resource ownership. · [6](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/PhysicalResourceIdentity.kt#L6)
- `const val DIAMOND_TYPE_ID` · [7](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/PhysicalResourceIdentity.kt#L7)
- `fun diamond(crossing: AtGradeRailCrossing): StableInfrastructureResource` · [9](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/PhysicalResourceIdentity.kt#L9)

### RailIntervalResource

模块外直接引用。Basic、BukkitPlugin、SimpleATO。[Basic/CompiledTailReleaseQueue](../../../../../Basic/src/main/java/work/art1st/javarailways/basic/infrastructure/admission/CompiledTailReleaseQueue.kt#L4) · [BukkitPlugin/WorldManager](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/logic/WorldManager.kt#L29) · [SimpleATO/IsolatedTimetableSimulation](../../../../../SimpleATO/src/main/kotlin/work/art1st/javarailways/simpleato/timetable/simulation/IsolatedTimetableSimulation.kt#L11)

继承的 Core 公共成员。[InfrastructureResource](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/InfrastructureResource.kt#L7)（`overlaps`）

- `data class RailIntervalResource( val railId: UUID, val startAbMeters: Double, val endAbMeters: Double ) : InfrastructureResource` · One closed interval on exactly one rail, measured in metres from that rail's canonical A end. · [21](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/InfrastructureResource.kt#L21)
- `constructor( val railId: UUID, val startAbMeters: Double, val endAbMeters: Double )` · [21](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/InfrastructureResource.kt#L21)
- `val railId: UUID` · [22](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/InfrastructureResource.kt#L22)
- `val startAbMeters: Double` · [23](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/InfrastructureResource.kt#L23)
- `val endAbMeters: Double` · [24](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/InfrastructureResource.kt#L24)
- `override fun overlaps(other: InfrastructureResource): Boolean` · [32](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/InfrastructureResource.kt#L32)

### StableInfrastructureResource

模块外直接引用。Basic、BukkitPlugin、SimpleATO、SimpleSignals。[Basic/PhysicalRouteDependencyCompiler](../../../../../Basic/src/main/java/work/art1st/javarailways/basic/api/infrastructure/PhysicalRouteDependencyCompiler.kt#L9) · [BukkitPlugin/InfrastructureResourcePreparationHandler](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/api/infrastructure/InfrastructureResourcePreparationHandler.java#L3) · [SimpleATO/InspectionSource](../../../../../SimpleATO/src/main/kotlin/work/art1st/javarailways/simpleato/api/inspection/InspectionSource.kt#L5)

继承的 Core 公共成员。[InfrastructureResource](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/InfrastructureResource.kt#L7)（`overlaps`）

- `data class StableInfrastructureResource( val typeId: String, val resourceId: String ) : InfrastructureResource` · Stable identity of an actual runtime or operational resource. · [43](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/InfrastructureResource.kt#L43)
- `constructor( val typeId: String, val resourceId: String )` · [43](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/InfrastructureResource.kt#L43)
- `val typeId: String` · [44](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/InfrastructureResource.kt#L44)
- `val resourceId: String` · [45](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/InfrastructureResource.kt#L45)
- `override fun overlaps(other: InfrastructureResource): Boolean` · [52](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/InfrastructureResource.kt#L52)

### StableTopologyNodeKey

模块外直接引用。Basic、BukkitPlugin。[Basic/PhysicalRouteDependencyCompiler](../../../../../Basic/src/main/java/work/art1st/javarailways/basic/api/infrastructure/PhysicalRouteDependencyCompiler.kt#L10) · [BukkitPlugin/DefaultInfrastructureResourceService](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/api/internal/DefaultInfrastructureResourceService.kt#L17)

- `class StableTopologyNodeKey(ports: Collection<RailEndpointRef>)` · Stable identity of one structural topology node, independent of a runtime topology revision. · [15](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/InfrastructureDependencies.kt#L15)
- `constructor(ports: Collection<RailEndpointRef>)` · [15](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/InfrastructureDependencies.kt#L15)
- `val ports: List<RailEndpointRef>` · [16](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/InfrastructureDependencies.kt#L16)
- `override fun equals(other: Any?): Boolean` · [22](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/InfrastructureDependencies.kt#L22)
- `override fun hashCode(): Int` · [25](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/InfrastructureDependencies.kt#L25)
- `override fun toString(): String` · [27](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/InfrastructureDependencies.kt#L27)

### TopologyEditBlocker

当前扫描未找到模块外直接引用。

- `data class TopologyEditBlocker( val kind: TopologyEditBlockerKind, val owner: InfrastructureOwner, val overlap: TopologyEditOverlap )` · [57](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/TopologyEdit.kt#L57)
- `constructor( val kind: TopologyEditBlockerKind, val owner: InfrastructureOwner, val overlap: TopologyEditOverlap )` · [57](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/TopologyEdit.kt#L57)
- `val kind: TopologyEditBlockerKind` · [58](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/TopologyEdit.kt#L58)
- `val owner: InfrastructureOwner` · [59](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/TopologyEdit.kt#L59)
- `val overlap: TopologyEditOverlap` · [60](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/TopologyEdit.kt#L60)

### TopologyEditBlockerKind

当前扫描未找到模块外直接引用。

- `enum class TopologyEditBlockerKind` · [51](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/TopologyEdit.kt#L51)
- `INFRASTRUCTURE_DEPENDENCY` · [52](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/TopologyEdit.kt#L52)
- `LIVE_RUNTIME_CLAIM` · [53](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/TopologyEdit.kt#L53)
- `EDIT_PERMIT` · [54](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/TopologyEdit.kt#L54)

### TopologyEditDecision

模块外直接引用。BukkitPlugin、SimpleSignals。[BukkitPlugin/InfrastructureEditPermitResult](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/api/infrastructure/InfrastructureEditPermitResult.java#L3) · [SimpleSignals/SimpleSignalsWorldRuntime](../../../../../SimpleSignals/src/main/kotlin/work/art1st/javarailways/simplesignals/runtime/SimpleSignalsWorldRuntime.kt#L9)

- `class TopologyEditDecision( val status: TopologyEditStatus, blockers: Collection<TopologyEditBlocker> = emptyList(), val detail: String = "" )` · [72](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/TopologyEdit.kt#L72)
- `constructor( val status: TopologyEditStatus, blockers: Collection<TopologyEditBlocker> = emptyList(), val detail: String = "" )` · [72](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/TopologyEdit.kt#L72)
- `val status: TopologyEditStatus` · [73](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/TopologyEdit.kt#L73)
- `val detail: String` · [75](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/TopologyEdit.kt#L75)
- `val blockers: List<TopologyEditBlocker>` · [77](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/TopologyEdit.kt#L77)
- `val successful: Boolean` · [78](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/TopologyEdit.kt#L78)

### TopologyEditImpact

模块外直接引用。Basic、BukkitPlugin、BukkitPluginDev、SimpleSignals。[Basic/PhysicalTopologyResources](../../../../../Basic/src/main/java/work/art1st/javarailways/basic/infrastructure/PhysicalTopologyResources.kt#L7) · [BukkitPlugin/RailWandTopologyEditPlan](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/tool/RailWandTopologyEditPlan.kt#L7) · [BukkitPluginDev/PhysTestCommand](../../../../../BukkitPluginDev/src/main/kotlin/work/art1st/javarailways/bukkit/tests/PhysTestCommand.kt#L13)

- `class TopologyEditImpact( railIds: Collection<UUID>, topologyNodeKeys: Collection<StableTopologyNodeKey>, resourceIds: Collection<StableInfrastructureResource> )` · Exact infrastructure identities that one structural edit may change. · [8](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/TopologyEdit.kt#L8)
- `constructor( railIds: Collection<UUID>, topologyNodeKeys: Collection<StableTopologyNodeKey>, resourceIds: Collection<StableInfrastructureResource> )` · [8](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/TopologyEdit.kt#L8)
- `val railIds: Set<UUID>` · [13](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/TopologyEdit.kt#L13)
- `val topologyNodeKeys: Set<StableTopologyNodeKey>` · [14](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/TopologyEdit.kt#L14)
- `val resourceIds: Set<StableInfrastructureResource>` · [15](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/TopologyEdit.kt#L15)

### TopologyEditOverlap

当前扫描未找到模块外直接引用。

- `class TopologyEditOverlap( railIds: Collection<UUID>, topologyNodeKeys: Collection<StableTopologyNodeKey>, resourceIds: Collection<StableInfrastructureResource> )` · Exact field-wise intersection between an edit and one blocker. · [35](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/TopologyEdit.kt#L35)
- `constructor( railIds: Collection<UUID>, topologyNodeKeys: Collection<StableTopologyNodeKey>, resourceIds: Collection<StableInfrastructureResource> )` · [35](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/TopologyEdit.kt#L35)
- `val railIds: Set<UUID>` · [40](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/TopologyEdit.kt#L40)
- `val topologyNodeKeys: Set<StableTopologyNodeKey>` · [41](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/TopologyEdit.kt#L41)
- `val resourceIds: Set<StableInfrastructureResource>` · [42](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/TopologyEdit.kt#L42)

### TopologyEditRequest

模块外直接引用。BukkitPlugin、BukkitPluginDev、SimpleSignals。[BukkitPlugin/InfrastructureResourceService](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/api/infrastructure/InfrastructureResourceService.java#L11) · [BukkitPluginDev/PhysTestCommand](../../../../../BukkitPluginDev/src/main/kotlin/work/art1st/javarailways/bukkit/tests/PhysTestCommand.kt#L14) · [SimpleSignals/SimpleSignalsWorldRuntime](../../../../../SimpleSignals/src/main/kotlin/work/art1st/javarailways/simplesignals/runtime/SimpleSignalsWorldRuntime.kt#L11)

- `data class TopologyEditRequest( val topologyRevision: Long, val owner: InfrastructureOwner, val impact: TopologyEditImpact )` · 调用 [BukkitPlugin/RailWandTopologyEditPlan](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/tool/RailWandTopologyEditPlan.kt#L75) · [24](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/TopologyEdit.kt#L24)
- `constructor( val topologyRevision: Long, val owner: InfrastructureOwner, val impact: TopologyEditImpact )` · [24](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/TopologyEdit.kt#L24)
- `val topologyRevision: Long` · 拟删除 · 许可注册表不读取，准备方自行判断有效性 · [25](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/TopologyEdit.kt#L25)
- `val owner: InfrastructureOwner` · 待审 · 许可冲突诊断的归属与版本来源 · [26](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/TopologyEdit.kt#L26)
- `val impact: TopologyEditImpact` · 第一方候选 · 调用方自行准备的完整影响范围 · [27](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/TopologyEdit.kt#L27)

### TopologyEditStatus

模块外直接引用。BukkitPlugin、SimpleSignals。[BukkitPlugin/DefaultInfrastructureResourceService](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/api/internal/DefaultInfrastructureResourceService.kt#L20) · [SimpleSignals/SimpleSignalsWorldRuntime](../../../../../SimpleSignals/src/main/kotlin/work/art1st/javarailways/simplesignals/runtime/SimpleSignalsWorldRuntime.kt#L12)

- `enum class TopologyEditStatus` · [63](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/TopologyEdit.kt#L63)
- `GRANTED` · [64](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/TopologyEdit.kt#L64)
- `WORLD_UNAVAILABLE` · [65](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/TopologyEdit.kt#L65)
- `STALE_TOPOLOGY` · [66](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/TopologyEdit.kt#L66)
- `INVALID_REFERENCE` · [67](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/TopologyEdit.kt#L67)
- `CONFLICT` · [68](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/TopologyEdit.kt#L68)
- `SERVICE_CLOSED` · [69](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/TopologyEdit.kt#L69)

### TurnoutResourceIdentity

模块外直接引用。Basic。[Basic/LiveTurnoutSelection](../../../../../Basic/src/main/java/work/art1st/javarailways/basic/infrastructure/LiveTurnoutSelection.kt#L3)

- `object TurnoutResourceIdentity` · Canonical resource identity shared by every traversal direction of one physical turnout. · [7](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/TurnoutResourceIdentity.kt#L7)
- `const val TYPE_ID: String` · [8](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/TurnoutResourceIdentity.kt#L8)
- `fun fromPorts(ports: Collection<RailEndpointRef>): StableInfrastructureResource` · [10](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/infrastructure/TurnoutResourceIdentity.kt#L10)
