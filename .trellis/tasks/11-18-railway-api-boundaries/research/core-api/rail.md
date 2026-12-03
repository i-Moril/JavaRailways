# Core API · 轨道、几何与拓扑

- **建议公开。** 轨道身份、AB / BA 方向、沿轨取点、占用、拓扑连接和轨旁对象快照。需要并发读取时用已发布的值。
- **建议第一方或内部。** 通用 `RailView.selectNextRail` 是单方向写入，普通插件已有 `InfrastructureResourceService.selectTurnout`。第一方进路执行需要在其授权下切换。几何拼接、切片和持久化能力按实际作者用例决定归属。
- **待决。** 拓扑节点、边、切片和版本内部如何产生。保留插件实际查询所依赖的身份、范围和连接语义，逐项核实能否收回图构建与版本比较方法。

[总目录](../core-api-inventory.md) · [首轮调用链审查](../core-api-review.md)

## api.physics.curve

### Curve

模块外直接引用。Basic、BukkitPlugin、BukkitPluginDev、SimpleATO、SimpleSignals。[Basic/PhysicalRouteDependencyCompiler](../../../../../Basic/src/main/java/work/art1st/javarailways/basic/api/infrastructure/PhysicalRouteDependencyCompiler.kt#L12) · [BukkitPlugin/RailExtension](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/extension/rail/RailExtension.kt#L28) · [BukkitPluginDev/PhysTestCommand](../../../../../BukkitPluginDev/src/main/kotlin/work/art1st/javarailways/bukkit/tests/PhysTestCommand.kt#L23)

- `interface Curve` · 连续曲线，用弧长参数化。 · [11](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/curve/Curve.kt#L11)
- `data class Point( val position: Vector3dc, val tangent: Vector3dc, val normal: Vector3dc, val curve: PrimeCurve, val arcLength: Double )` · [12](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/curve/Curve.kt#L12)
- `Point · constructor( val position: Vector3dc, val tangent: Vector3dc, val normal: Vector3dc, val curve: PrimeCurve, val arcLength: Double )` · [12](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/curve/Curve.kt#L12)
- `Point · val position: Vector3dc` · [13](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/curve/Curve.kt#L13)
- `Point · val tangent: Vector3dc` · [14](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/curve/Curve.kt#L14)
- `Point · val normal: Vector3dc` · [15](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/curve/Curve.kt#L15)
- `Point · val curve: PrimeCurve` · [16](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/curve/Curve.kt#L16)
- `Point · val arcLength: Double` · [17](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/curve/Curve.kt#L17)
- `enum class SegmentType` · 采样段类型：决定 getPointAt 的插值策略 · [21](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/curve/Curve.kt#L21)
- `SegmentType · DISCRETE` · 离散密集采样点，getPointAt 在相邻点之间线性插值 · [23](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/curve/Curve.kt#L23)
- `SegmentType · LINE_START` · 直线段起点，与下一个 LINE_END 配对，中间精确定义为直线 · [25](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/curve/Curve.kt#L25)
- `SegmentType · LINE_END` · 直线段终点 · [27](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/curve/Curve.kt#L27)
- `data class RawPoint( val position: Vector3dc, val tangent: Vector3dc, val normal: Vector3dc, val arcLength: Double, val segmentType: SegmentType = SegmentType.DISCRETE )` · 仅用于创建曲线 · [31](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/curve/Curve.kt#L31)
- `RawPoint · constructor( val position: Vector3dc, val tangent: Vector3dc, val normal: Vector3dc, val arcLength: Double, val segmentType: SegmentType = SegmentType.DISCRETE )` · [31](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/curve/Curve.kt#L31)
- `RawPoint · val position: Vector3dc` · [32](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/curve/Curve.kt#L32)
- `RawPoint · val tangent: Vector3dc` · [33](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/curve/Curve.kt#L33)
- `RawPoint · val normal: Vector3dc` · [34](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/curve/Curve.kt#L34)
- `RawPoint · val arcLength: Double` · [35](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/curve/Curve.kt#L35)
- `RawPoint · val segmentType: SegmentType` · [36](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/curve/Curve.kt#L36)
- `val totalArcLength: Double` · [39](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/curve/Curve.kt#L39)
- `val reversed: Curve` · [40](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/curve/Curve.kt#L40)
- `fun getPointAt(arcLength: Double): Point` · 弧长参数化：返回 arcLength 处的精确点（根据段类型插值） · [43](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/curve/Curve.kt#L43)
- `@Heavy fun stream(): Stream<Point>` · [46](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/curve/Curve.kt#L46)
- `@Heavy fun getPointAt(position: Vector3dc): Point` · [49](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/curve/Curve.kt#L49)
- `@Heavy fun getNearestPoint(position: Vector3dc): Point` · [56](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/curve/Curve.kt#L56)
- `companion object` · [60](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/curve/Curve.kt#L60)
- `const val TOLERANCE: Double` · [61](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/curve/Curve.kt#L61)
- `const val PRECISION: Double` · [62](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/curve/Curve.kt#L62)

### CurveException

当前扫描未找到模块外直接引用。

- `class CurveException(message: String) : Exception(message)` · [3](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/curve/CurveException.kt#L3)
- `constructor(message: String)` · [3](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/curve/CurveException.kt#L3)

### PrimeCurve

模块外直接引用。Basic、BukkitPlugin、BukkitPluginDev。[Basic/RailGradeBounds](../../../../../Basic/src/main/java/work/art1st/javarailways/basic/api/ato/RailGradeBounds.kt#L3) · [BukkitPlugin/BukkitRailTargetService](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/api/internal/BukkitRailTargetService.kt#L10) · [BukkitPluginDev/PhysTestCommand](../../../../../BukkitPluginDev/src/main/kotlin/work/art1st/javarailways/bukkit/tests/PhysTestCommand.kt#L24)

继承的 Core 公共成员。[Curve](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/curve/Curve.kt#L11)（`getNearestPoint`, `getPointAt`, `reversed`, `stream`, `totalArcLength`）

- `interface PrimeCurve : Curve, PersistentBy<PrimeCurve.SavedPrimeCurve>` · [7](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/curve/PrimeCurve.kt#L7)
- `override val reversed: PrimeCurve` · [8](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/curve/PrimeCurve.kt#L8)
- `fun splitAt(arcLength: Double): Pair<PrimeCurve, PrimeCurve>` · 第一方候选 · RailWand 与 Basic 曲线分段 · [11](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/curve/PrimeCurve.kt#L11)
- `fun concatenate(next: PrimeCurve): PrimeCurve` · 第一方候选 · 建轨几何拼接 · [14](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/curve/PrimeCurve.kt#L14)
- `interface SavedPrimeCurve : Loads<PrimeCurve, Unit>` · 第一方候选 · 曲线持久化 · [16](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/curve/PrimeCurve.kt#L16)
- `companion object` · [18](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/curve/PrimeCurve.kt#L18)
- `fun fromPoints(points: List<Curve.RawPoint>) : PrimeCurve` · [19](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/curve/PrimeCurve.kt#L19)

## api.physics.rail

### IntervalOccupancyState

模块外直接引用。SimpleATO。[SimpleATO/TimetableDispatcher](../../../../../SimpleATO/src/main/kotlin/work/art1st/javarailways/simpleato/timetable/TimetableDispatcher.kt#L100)

- `enum class IntervalOccupancyState` · [25](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/RailIntervalOccupancy.kt#L25)
- `BEFORE_OCCUPANCY` · [26](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/RailIntervalOccupancy.kt#L26)
- `OCCUPIED` · [27](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/RailIntervalOccupancy.kt#L27)
- `RELEASED` · [28](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/RailIntervalOccupancy.kt#L28)

### Rail

模块外直接引用。Basic、BukkitPlugin、TunnelBridgeBuilder。[Basic/NativeRailSpeedLimits](../../../../../Basic/src/main/java/work/art1st/javarailways/basic/api/ato/NativeRailSpeedLimits.kt#L4) · [BukkitPlugin/RailTarget](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/api/rail/RailTarget.java#L3) · [TunnelBridgeBuilder/RailSweepService](../../../../../TunnelBridgeBuilder/src/main/kotlin/work/art1st/javarailways/tunnelbridgebuilder/rail/RailSweepService.kt#L14)

继承的 Core 公共成员。[Destroyable](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/Destroyable.kt#L6)（`destroy`） · [Extendable](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/plugin/Extendable.kt#L6)（`forEachExtensionData`, `getExtensionDataOrNull`, `registerExtensionData`, `requireExtensionData`）

- `interface Rail : Destroyable, Extendable<RenderableExtension<Rail>>` · A persistent rail with one canonical AB curve and two directional \[RailView\]s. · [11](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/Rail.kt#L11)
- `val id: UUID` · 公开 · 持久轨道身份 · [13](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/Rail.kt#L13)
- `val world: World` · 公开候选 · 所属世界 · [16](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/Rail.kt#L16)
- `val curve: PrimeCurve` · 简化公开 · 查询用曲线采样，目前包含建轨和保存能力 · [22](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/Rail.kt#L22)
- `fun getView(direction: ViewDirection): RailView` · 公开 · 读取 AB 或 BA 视图 · 调用 [SimpleATO/OperationalDestination](../../../../../SimpleATO/src/main/kotlin/work/art1st/javarailways/simpleato/api/destination/OperationalDestination.kt#L469) · [25](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/Rail.kt#L25)

### RailInterval

模块外直接引用。Basic、SimpleATO、SimpleSignals。[Basic/RailwayAreaOccupancy](../../../../../Basic/src/main/java/work/art1st/javarailways/basic/api/observation/RailwayAreaOccupancy.kt#L3) · [SimpleATO/TimetableDispatcher](../../../../../SimpleATO/src/main/kotlin/work/art1st/javarailways/simpleato/timetable/TimetableDispatcher.kt#L101) · [SimpleSignals/FixedBlockCatalog](../../../../../SimpleSignals/src/main/kotlin/work/art1st/javarailways/simplesignals/block/FixedBlockCatalog.kt#L7)

- `data class RailInterval( val railId: UUID, val minArcLengthInAbMeters: Double, val maxArcLengthInAbMeters: Double )` · Direction-independent closed interval in canonical rail AB arc coordinates. · [7](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/RailIntervalOccupancy.kt#L7)
- `constructor( val railId: UUID, val minArcLengthInAbMeters: Double, val maxArcLengthInAbMeters: Double )` · [7](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/RailIntervalOccupancy.kt#L7)
- `val railId: UUID` · [8](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/RailIntervalOccupancy.kt#L8)
- `val minArcLengthInAbMeters: Double` · [9](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/RailIntervalOccupancy.kt#L9)
- `val maxArcLengthInAbMeters: Double` · [10](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/RailIntervalOccupancy.kt#L10)
- `fun overlaps(other: RailInterval, toleranceMeters: Double = Curve.TOLERANCE): Boolean` · [17](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/RailIntervalOccupancy.kt#L17)

### RailIntervalReleaseDetector

模块外直接引用。SimpleATO。[SimpleATO/TimetableDispatcher](../../../../../SimpleATO/src/main/kotlin/work/art1st/javarailways/simpleato/timetable/TimetableDispatcher.kt#L102)

- `class RailIntervalReleaseDetector( protectedIntervals: Collection<RailInterval>, private val toleranceMeters: Double = Curve.TOLERANCE )` · Tracks one claim against physical train intervals. · [36](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/RailIntervalOccupancy.kt#L36)
- `constructor( protectedIntervals: Collection<RailInterval>, private val toleranceMeters: Double = Curve.TOLERANCE )` · [36](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/RailIntervalOccupancy.kt#L36)
- `var state: IntervalOccupancyState private set` · [41](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/RailIntervalOccupancy.kt#L41)
- `fun update(trainIntervals: Collection<RailInterval>): IntervalOccupancyState` · [49](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/RailIntervalOccupancy.kt#L49)

### RailLocation

模块外直接引用。BukkitPlugin、SimpleATO。[BukkitPlugin/RailSnapshotLocation](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/util/RailSnapshotLocation.kt#L4) · [SimpleATO/Station](../../../../../SimpleATO/src/main/kotlin/work/art1st/javarailways/simpleato/api/station/Station.kt#L6)

- `interface RailLocation` · [5](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/RailLocation.kt#L5)
- `val rail: Rail` · [6](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/RailLocation.kt#L6)
- `val position: Vector3dc` · [7](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/RailLocation.kt#L7)
- `val tangent: Vector3dc` · [8](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/RailLocation.kt#L8)
- `val normal: Vector3dc` · [9](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/RailLocation.kt#L9)
- `fun arcLengthIn(facing: ViewDirection): Double` · [11](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/RailLocation.kt#L11)

### RailObject

模块外直接引用。Basic、SimpleATO。[Basic/SelectedTrackAhead](../../../../../Basic/src/main/java/work/art1st/javarailways/basic/api/ato/SelectedTrackAhead.kt#L6) · [SimpleATO/Station](../../../../../SimpleATO/src/main/kotlin/work/art1st/javarailways/simpleato/api/station/Station.kt#L7)

- `interface RailObject` · Operational object that can be observed at a rail location. · [4](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/RailObject.kt#L4)
- `val ref: RailObjectRef` · Stable world-scoped identity used for observation diffing and persistence references. · [6](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/RailObject.kt#L6)
- `val lifecycleState: RailObjectLifecycleState` · Current published lifecycle. · [9](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/RailObject.kt#L9)
- `val location: RailLocation` · [11](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/RailObject.kt#L11)

### RailObjectLifecycleState

模块外直接引用。Basic、SimpleATO。[Basic/SelectedTrackAhead](../../../../../Basic/src/main/java/work/art1st/javarailways/basic/api/ato/SelectedTrackAhead.kt#L7) · [SimpleATO/Station](../../../../../SimpleATO/src/main/kotlin/work/art1st/javarailways/simpleato/api/station/Station.kt#L8)

- `enum class RailObjectLifecycleState` · Published lifecycle state of an operational rail object. · [4](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/RailObjectLifecycleState.kt#L4)
- `ACTIVE` · The object is registered and may participate in perception. · 直接引用 SimpleATO。[SimpleATO/ManualProtectionFrame](../../../../../SimpleATO/src/main/kotlin/work/art1st/javarailways/simpleato/control/ManualProtectionFrame.kt#L46) · [6](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/RailObjectLifecycleState.kt#L6)
- `REMOVED` · The object has been removed and its last location is diagnostic only. · [9](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/RailObjectLifecycleState.kt#L9)

### RailObjectRef

模块外直接引用。Basic、SimpleATO、SimpleSignals。[Basic/SelectedTrackAhead](../../../../../Basic/src/main/java/work/art1st/javarailways/basic/api/ato/SelectedTrackAhead.kt#L8) · [SimpleATO/Station](../../../../../SimpleATO/src/main/kotlin/work/art1st/javarailways/simpleato/api/station/Station.kt#L9) · [SimpleSignals/FixedBlockCatalog](../../../../../SimpleSignals/src/main/kotlin/work/art1st/javarailways/simplesignals/block/FixedBlockCatalog.kt#L8)

- `@Serializable data class RailObjectRef( val namespace: String, val id: String )` · Stable identity of one operational object within a JavaRailways world. · [13](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/RailObjectRef.kt#L13)
- `constructor( val namespace: String, val id: String )` · [13](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/RailObjectRef.kt#L13)
- `val namespace: String` · [14](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/RailObjectRef.kt#L14)
- `val id: String` · [15](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/RailObjectRef.kt#L15)
- `override fun toString(): String` · [29](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/RailObjectRef.kt#L29)

### RailObjectSnapshot

模块外直接引用。Basic、SimpleATO。[Basic/SelectedTrackAhead](../../../../../Basic/src/main/java/work/art1st/javarailways/basic/api/ato/SelectedTrackAhead.kt#L9) · [SimpleATO/AtoStallReportJson](../../../../../SimpleATO/src/main/kotlin/work/art1st/javarailways/simpleato/api/ato/AtoStallReportJson.kt#L12)

- `data class RailObjectSnapshot( val ref: RailObjectRef, val lifecycleState: RailObjectLifecycleState, val position: RailPositionSnapshot )` · Immutable identity, lifecycle, and position of an operational rail object. · [4](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/RailObjectSnapshot.kt#L4)
- `constructor( val ref: RailObjectRef, val lifecycleState: RailObjectLifecycleState, val position: RailPositionSnapshot )` · [4](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/RailObjectSnapshot.kt#L4)
- `val ref: RailObjectRef` · [5](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/RailObjectSnapshot.kt#L5)
- `val lifecycleState: RailObjectLifecycleState` · [6](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/RailObjectSnapshot.kt#L6)
- `val position: RailPositionSnapshot` · [7](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/RailObjectSnapshot.kt#L7)
- `companion object` · [9](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/RailObjectSnapshot.kt#L9)
- `fun capture( railObject: RailObject, facing: ViewDirection ): RailObjectSnapshot` · Capture a published \[railObject\] without retaining the live object. · [11](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/RailObjectSnapshot.kt#L11)

### RailPositionSnapshot

模块外直接引用。Basic、BukkitPlugin、SimpleATO、SimpleSignals。[Basic/SelectedTrackAhead](../../../../../Basic/src/main/java/work/art1st/javarailways/basic/api/ato/SelectedTrackAhead.kt#L10) · [BukkitPlugin/RailSnapshotLocation](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/util/RailSnapshotLocation.kt#L5) · [SimpleATO/AtoStallReportJson](../../../../../SimpleATO/src/main/kotlin/work/art1st/javarailways/simpleato/api/ato/AtoStallReportJson.kt#L13)

- `data class RailPositionSnapshot( val railId: UUID, val facing: ViewDirection, /** Arc length in the rail's canonical AB curve, in metres. */ val arcLengthInAbMeters: Double )` · Immutable route-oriented position captured from published rail state. · [6](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/RailPositionSnapshot.kt#L6)
- `constructor( val railId: UUID, val facing: ViewDirection, /** Arc length in the rail's canonical AB curve, in metres. */ val arcLengthInAbMeters: Double )` · [6](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/RailPositionSnapshot.kt#L6)
- `val railId: UUID` · [7](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/RailPositionSnapshot.kt#L7)
- `val facing: ViewDirection` · [8](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/RailPositionSnapshot.kt#L8)
- `val arcLengthInAbMeters: Double` · [10](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/RailPositionSnapshot.kt#L10)
- `companion object` · [18](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/RailPositionSnapshot.kt#L18)
- `fun capture(location: RailLocation, facing: ViewDirection): RailPositionSnapshot` · Capture \[location\] without retaining its live Rail reference. · [20](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/RailPositionSnapshot.kt#L20)

### RailView

模块外直接引用。Basic。[Basic/SelectedTrackAhead](../../../../../Basic/src/main/java/work/art1st/javarailways/basic/api/ato/SelectedTrackAhead.kt#L11)

- `interface RailView` · [6](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/RailView.kt#L6)
- `val rail: Rail` · 公开候选 · 视图对应轨道 · [7](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/RailView.kt#L7)
- `val viewDirection: ViewDirection` · [8](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/RailView.kt#L8)
- `val curve: PrimeCurve` · 简化公开 · 方向相关曲线查询 · [9](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/RailView.kt#L9)
- `val nextRails: List<RailView>` · 公开候选 · 当前拓扑允许的后续方向 · [10](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/RailView.kt#L10)
- `val nextActiveRail: RailView?` · 公开候选 · 当前实时选择，跨线程读已发布的选择 · [11](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/RailView.kt#L11)
- `val reversed: RailView` · [12](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/RailView.kt#L12)
- `val startPoint: Curve.Point` · [13](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/RailView.kt#L13)
- `val endPoint: Curve.Point` · [14](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/RailView.kt#L14)
- `fun getRailLocationAt(arcLength: Double): RailLocation` · 公开 · 以视图行进方向的弧长取点 · 调用 [SimpleATO/OperationalDestination](../../../../../SimpleATO/src/main/kotlin/work/art1st/javarailways/simpleato/api/destination/OperationalDestination.kt#L476) · [15](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/RailView.kt#L15)
- `fun selectNextRail(nextRail: RailView?)` · 第一方候选 · 单向连接写入，普通插件走 selectTurnout · 调用 [Basic/LiveTurnoutSelection](../../../../../Basic/src/main/java/work/art1st/javarailways/basic/infrastructure/LiveTurnoutSelection.kt#L65) · [16](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/RailView.kt#L16)

### RailwayOccupancySnapshot

模块外直接引用。Basic。[Basic/RailwayObservation](../../../../../Basic/src/main/java/work/art1st/javarailways/basic/api/observation/RailwayObservation.kt#L4)

- `class RailwayOccupancySnapshot private constructor( val physicsEpoch: Long, val trainIds: Set<String>, private val index: SweptOccupancyIndex, internal val collisionEnvelopes: Map<String, CollisionEnvelope>, internal val collisionTopologyRevision: Long?, internal val collisionActiveContinuations: ActiveRailContinuationsSnapshot? )` · Immutable query view over the swept train occupancy published for one completed physics epoch. · [21](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/RailwayOccupancySnapshot.kt#L21)
- `val physicsEpoch: Long` · completed physics epoch that produced every indexed span · [22](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/RailwayOccupancySnapshot.kt#L22)
- `val trainIds: Set<String>` · immutable stable IDs represented by the same world publication · [23](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/RailwayOccupancySnapshot.kt#L23)
- `fun blockingTrainIds( intervals: Collection<RailInterval>, excludedTrainId: String? = null ): List<String>` · Returns every train overlapping any \[intervals\], optionally excluding one stable train ID. · [42](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/RailwayOccupancySnapshot.kt#L42)
- `override fun equals(other: Any?): Boolean` · [59](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/RailwayOccupancySnapshot.kt#L59)
- `override fun hashCode(): Int` · [67](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/RailwayOccupancySnapshot.kt#L67)
- `companion object` · [71](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/RailwayOccupancySnapshot.kt#L71)
- `@JvmStatic fun create( physicsEpoch: Long, trains: Collection<TrainFrameSnapshot> ): RailwayOccupancySnapshot` · Builds one immutable index from train frames belonging to \[physicsEpoch\]. · [74](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/RailwayOccupancySnapshot.kt#L74)

### Reversible

当前扫描未找到模块外直接引用。

- `interface Reversible` · [5](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/Reversible.kt#L5)
- `@MainThread fun reverse()` · [7](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/Reversible.kt#L7)

### ViewDirection

模块外直接引用。Basic、BukkitPlugin、SimpleATO、SimpleSignals。[Basic/RailGradeBounds](../../../../../Basic/src/main/java/work/art1st/javarailways/basic/api/ato/RailGradeBounds.kt#L6) · [BukkitPlugin/IsolatedTimetableSimulationFactory](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/http/IsolatedTimetableSimulationFactory.kt#L38) · [SimpleATO/OperationalDestination](../../../../../SimpleATO/src/main/kotlin/work/art1st/javarailways/simpleato/api/destination/OperationalDestination.kt#L14)

- `@Serializable enum class ViewDirection` · [6](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/ViewDirection.kt#L6)
- `AB` · 直接引用 Basic、BukkitPlugin、BukkitPluginDev、SimpleATO。[Basic/ManualTurnoutSelectionRuntime](../../../../../Basic/src/main/java/work/art1st/javarailways/basic/infrastructure/ManualTurnoutSelectionRuntime.kt#L130) · [7](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/ViewDirection.kt#L7)
- `BA` · 直接引用 Basic。[Basic/FormationOutputAdmission](../../../../../Basic/src/main/java/work/art1st/javarailways/basic/infrastructure/admission/FormationOutputAdmission.kt#L165) · [8](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/ViewDirection.kt#L8)

## api.physics.rail.topology

### ActiveRailContinuationsSnapshot

模块外直接引用。Basic、SimpleATO、SimpleSignals。[Basic/RailwayObservation](../../../../../Basic/src/main/java/work/art1st/javarailways/basic/api/observation/RailwayObservation.kt#L7) · [SimpleATO/SignalEpochRuntime](../../../../../SimpleATO/src/main/kotlin/work/art1st/javarailways/simpleato/signal/SignalEpochRuntime.kt#L11) · [SimpleSignals/CurrentRoutePreview](../../../../../SimpleSignals/src/main/kotlin/work/art1st/javarailways/simplesignals/authoring/CurrentRoutePreview.kt#L8)

- `@ConsistentCopyVisibility data class ActiveRailContinuationsSnapshot private constructor( val topologyRevision: Long, val selectionRevision: Long, val selectedContinuationByEntry: Map<RailEndpointRef, RailEndpointRef> )` · Immutable live branch selections captured with one railway world frame. · [22](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/topology/ActiveRailContinuationsSnapshot.kt#L22)
- `val topologyRevision: Long` · structural topology revision whose turnout ports this snapshot uses · [23](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/topology/ActiveRailContinuationsSnapshot.kt#L23)
- `val selectionRevision: Long` · process-local monotonic live-selection revision · [24](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/topology/ActiveRailContinuationsSnapshot.kt#L24)
- `val selectedContinuationByEntry: Map<RailEndpointRef, RailEndpointRef>` · immutable selected exit keyed by the arriving rail endpoint · [25](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/topology/ActiveRailContinuationsSnapshot.kt#L25)
- `fun selectedContinuation(entry: RailEndpointRef): RailEndpointRef?` · Returns the selected exit for \[entry\], or `null` when that entry is currently unselected. · [36](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/topology/ActiveRailContinuationsSnapshot.kt#L36)
- `companion object` · Validated constructors for immutable active-continuation values. · [40](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/topology/ActiveRailContinuationsSnapshot.kt#L40)
- `@JvmStatic fun create( topologyRevision: Long, selectionRevision: Long, selectedContinuationByEntry: Map<RailEndpointRef, RailEndpointRef> ): ActiveRailContinuationsSnapshot` · Validates and defensively copies live selections in deterministic endpoint order. · [43](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/topology/ActiveRailContinuationsSnapshot.kt#L43)
- `@JvmStatic fun empty(topologyRevision: Long): ActiveRailContinuationsSnapshot` · Creates an empty live-selection snapshot for a topology without selected turnouts. · [60](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/topology/ActiveRailContinuationsSnapshot.kt#L60)

### AtGradeRailCrossing

模块外直接引用。Basic。[Basic/PhysicalTopologyResources](../../../../../Basic/src/main/java/work/art1st/javarailways/basic/infrastructure/PhysicalTopologyResources.kt#L8)

- `data class AtGradeRailCrossing( /** Crossing point on the rail with the lexicographically smaller persistent UUID. */ val first: RailCrossingPoint, /** Crossing point on the rail with the lexicographically larger persistent UUID. */ val second: RailCrossingPoint )` · Geometry-only observation of two rails intersecting at grade without becoming connected. · [183](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/topology/TopologyState.kt#L183)
- `constructor( /** Crossing point on the rail with the lexicographically smaller persistent UUID. */ val first: RailCrossingPoint, /** Crossing point on the rail with the lexicographically larger persistent UUID. */ val second: RailCrossingPoint )` · [183](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/topology/TopologyState.kt#L183)
- `val first: RailCrossingPoint` · [185](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/topology/TopologyState.kt#L185)
- `val second: RailCrossingPoint` · [187](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/topology/TopologyState.kt#L187)

### RailCrossingPoint

模块外直接引用。Basic、SimpleSignals。[Basic/PhysicalTopologyResources](../../../../../Basic/src/main/java/work/art1st/javarailways/basic/infrastructure/PhysicalTopologyResources.kt#L11) · [SimpleSignals/ProtectionBoundarySearch](../../../../../SimpleSignals/src/main/kotlin/work/art1st/javarailways/simplesignals/authoring/ProtectionBoundarySearch.kt#L7)

- `data class RailCrossingPoint( /** Persistent UUID of the crossed rail. */ val railId: UUID, /** Crossing position measured from the rail's canonical A endpoint. */ val arcLengthAbMeters: Double )` · One canonical point where a physical rail participates in an at-grade crossing. · [164](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/topology/TopologyState.kt#L164)
- `constructor( /** Persistent UUID of the crossed rail. */ val railId: UUID, /** Crossing position measured from the rail's canonical A endpoint. */ val arcLengthAbMeters: Double )` · [164](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/topology/TopologyState.kt#L164)
- `val railId: UUID` · [166](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/topology/TopologyState.kt#L166)
- `val arcLengthAbMeters: Double` · [168](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/topology/TopologyState.kt#L168)

### RailEndpoint

模块外直接引用。Basic、BukkitPlugin、BukkitPluginDev、SimpleATO、SimpleSignals。[Basic/LiveTurnoutSelection](../../../../../Basic/src/main/java/work/art1st/javarailways/basic/infrastructure/LiveTurnoutSelection.kt#L8) · [BukkitPlugin/RailWand](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/tool/RailWand.kt#L89) · [BukkitPluginDev/PhysTestCommand](../../../../../BukkitPluginDev/src/main/kotlin/work/art1st/javarailways/bukkit/tests/PhysTestCommand.kt#L25)

- `enum class RailEndpoint` · One canonical endpoint of a persistent rail. · [10](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/topology/TopologyState.kt#L10)
- `A` · [11](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/topology/TopologyState.kt#L11)
- `B` · [12](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/topology/TopologyState.kt#L12)
- `fun opposite(): RailEndpoint` · The other endpoint of the same rail. · [15](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/topology/TopologyState.kt#L15)

### RailEndpointRef

模块外直接引用。Basic、BukkitPlugin、BukkitPluginDev、SimpleATO、SimpleSignals。[Basic/ManualTurnoutSelection](../../../../../Basic/src/main/java/work/art1st/javarailways/basic/api/infrastructure/ManualTurnoutSelection.kt#L4) · [BukkitPlugin/RailWand](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/tool/RailWand.kt#L90) · [BukkitPluginDev/PhysTestCommand](../../../../../BukkitPluginDev/src/main/kotlin/work/art1st/javarailways/bukkit/tests/PhysTestCommand.kt#L26)

- `data class RailEndpointRef( /** Persistent UUID of the referenced physical rail. */ val railId: UUID, /** Endpoint in the rail's canonical A-to-B coordinate system. */ val endpoint: RailEndpoint ) : Comparable<RailEndpointRef>` · Stable rail identity plus one canonical endpoint. · [19](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/topology/TopologyState.kt#L19)
- `constructor( /** Persistent UUID of the referenced physical rail. */ val railId: UUID, /** Endpoint in the rail's canonical A-to-B coordinate system. */ val endpoint: RailEndpoint )` · [19](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/topology/TopologyState.kt#L19)
- `val railId: UUID` · [21](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/topology/TopologyState.kt#L21)
- `val endpoint: RailEndpoint` · [23](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/topology/TopologyState.kt#L23)
- `override fun compareTo(other: RailEndpointRef): Int` · Orders endpoints deterministically by rail UUID text and then endpoint. · [26](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/topology/TopologyState.kt#L26)

### RailSliceRef

模块外直接引用。Basic、SimpleSignals。[Basic/PhysicalTopologyResources](../../../../../Basic/src/main/java/work/art1st/javarailways/basic/infrastructure/PhysicalTopologyResources.kt#L12) · [SimpleSignals/ProtectionRegionTopology](../../../../../SimpleSignals/src/main/kotlin/work/art1st/javarailways/simplesignals/region/ProtectionRegionTopology.kt#L6)

- `data class RailSliceRef( /** Persistent UUID of the physical rail containing this traversal. */ val railId: UUID, /** Traversal start in metres from canonical endpoint A. */ val startAbMeters: Double, /** Traversal end in metres from canonical endpoint A; may be less than [startAbMeters]. */ val endAbMeters: Double )` · Ordered traversal of one physical rail in canonical AB metres. · [141](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/topology/TopologyState.kt#L141)
- `constructor( /** Persistent UUID of the physical rail containing this traversal. */ val railId: UUID, /** Traversal start in metres from canonical endpoint A. */ val startAbMeters: Double, /** Traversal end in metres from canonical endpoint A; may be less than [startAbMeters]. */ val endAbMeters: Double )` · [141](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/topology/TopologyState.kt#L141)
- `val railId: UUID` · [143](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/topology/TopologyState.kt#L143)
- `val startAbMeters: Double` · [145](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/topology/TopologyState.kt#L145)
- `val endAbMeters: Double` · [147](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/topology/TopologyState.kt#L147)
- `val lengthMeters: Double` · Positive physical length of this traversal in metres. · [160](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/topology/TopologyState.kt#L160)

### RailTopologyChange

模块外直接引用。Basic、SimpleATO、SimpleSignals。[Basic/RailwayAreaOccupancy](../../../../../Basic/src/main/java/work/art1st/javarailways/basic/api/observation/RailwayAreaOccupancy.kt#L188) · [SimpleATO/InspectionRuntime](../../../../../SimpleATO/src/main/kotlin/work/art1st/javarailways/simpleato/inspection/InspectionRuntime.kt#L22) · [SimpleSignals/CurrentRoutePreview](../../../../../SimpleSignals/src/main/kotlin/work/art1st/javarailways/simplesignals/authoring/CurrentRoutePreview.kt#L9)

- `class RailTopologyChange( val previous: TopologyState, val current: TopologyState, affectedRailIds: Collection<UUID> )` · One successful world-local structural transaction, delivered before \[current\] is published. · [12](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/topology/RailTopologyChange.kt#L12)
- `constructor( val previous: TopologyState, val current: TopologyState, affectedRailIds: Collection<UUID> )` · [12](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/topology/RailTopologyChange.kt#L12)
- `val previous: TopologyState` · [13](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/topology/RailTopologyChange.kt#L13)
- `val current: TopologyState` · [14](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/topology/RailTopologyChange.kt#L14)
- `val affectedRailIds: Set<UUID>` · [17](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/topology/RailTopologyChange.kt#L17)

### RailTopologyChangeListener

模块外直接引用。BukkitPlugin。[BukkitPlugin/InfrastructureResourceService](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/api/infrastructure/InfrastructureResourceService.java#L15)

- `fun interface RailTopologyChangeListener` · Synchronous safety invalidation at a successful transaction boundary. · [31](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/topology/RailTopologyChange.kt#L31)
- `fun onTopologyChange(change: RailTopologyChange)` · [32](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/topology/RailTopologyChange.kt#L32)

### TopologyEdgeEnd

模块外直接引用。Basic。[Basic/TopologyRouteProjector](../../../../../Basic/src/main/java/work/art1st/javarailways/basic/infrastructure/TopologyRouteProjector.kt#L10)

- `data class TopologyEdgeEnd( /** Revision-local structural node reached at this edge end. */ val nodeId: TopologyNodeId, /** Physical rail endpoint through which the edge meets [nodeId]. */ val port: RailEndpointRef )` · One end of a normalized track edge. · [197](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/topology/TopologyState.kt#L197)
- `constructor( /** Revision-local structural node reached at this edge end. */ val nodeId: TopologyNodeId, /** Physical rail endpoint through which the edge meets [nodeId]. */ val port: RailEndpointRef )` · [197](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/topology/TopologyState.kt#L197)
- `val nodeId: TopologyNodeId` · [199](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/topology/TopologyState.kt#L199)
- `val port: RailEndpointRef` · [201](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/topology/TopologyState.kt#L201)

### TopologyNode

模块外直接引用。Basic、BukkitPlugin、SimpleATO、SimpleSignals。[Basic/LiveTurnoutSelection](../../../../../Basic/src/main/java/work/art1st/javarailways/basic/infrastructure/LiveTurnoutSelection.kt#L10) · [BukkitPlugin/RailWandJunctionPolicy](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/tool/RailWandJunctionPolicy.kt#L6) · [SimpleATO/TerminalRouteMargin](../../../../../SimpleATO/src/main/kotlin/work/art1st/javarailways/simpleato/routing/TerminalRouteMargin.kt#L10)

- `sealed interface TopologyNode` · A structural connectivity node in one immutable \[TopologyState\]. · [67](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/topology/TopologyState.kt#L67)
- `val id: TopologyNodeId` · Revision-local identity of this node. · [69](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/topology/TopologyState.kt#L69)
- `val ports: List<RailEndpointRef>` · Canonical physical rail endpoints incident to this node. · [72](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/topology/TopologyState.kt#L72)
- `@ConsistentCopyVisibility data class Terminus private constructor( /** Revision-local identity of this terminus. */ override val id: TopologyNodeId, /** The single physical rail endpoint terminating here. */ override val ports: List<RailEndpointRef> ) : TopologyNode` · End of connected track. · [76](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/topology/TopologyState.kt#L76)
- `Terminus · override val id: TopologyNodeId` · [78](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/topology/TopologyState.kt#L78)
- `Terminus · override val ports: List<RailEndpointRef>` · [80](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/topology/TopologyState.kt#L80)
- `@ConsistentCopyVisibility data class Turnout private constructor( /** Revision-local identity shared by every traversal direction of this turnout. */ override val id: TopologyNodeId, /** Physical rail endpoints meeting at this turnout. */ override val ports: List<RailEndpointRef>, /** Legal destination ports keyed by the port from which the turnout is entered. */ val legalContinuations: Map<RailEndpointRef, Set<RailEndpointRef>> ) : TopologyNode` · Junction with one or more selectable physical continuations. · [94](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/topology/TopologyState.kt#L94)
- `Turnout · override val id: TopologyNodeId` · [96](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/topology/TopologyState.kt#L96)
- `Turnout · override val ports: List<RailEndpointRef>` · [98](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/topology/TopologyState.kt#L98)
- `Turnout · val legalContinuations: Map<RailEndpointRef, Set<RailEndpointRef>>` · [100](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/topology/TopologyState.kt#L100)
- `@ConsistentCopyVisibility data class LoopAnchor private constructor( /** Revision-local identity of this deterministic cycle anchor. */ override val id: TopologyNodeId, /** The two ports created by cutting the otherwise node-free cycle at this anchor. */ override val ports: List<RailEndpointRef> ) : TopologyNode` · Deterministic structural anchor inserted into an otherwise node-free cycle. · [123](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/topology/TopologyState.kt#L123)
- `LoopAnchor · override val id: TopologyNodeId` · [125](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/topology/TopologyState.kt#L125)
- `LoopAnchor · override val ports: List<RailEndpointRef>` · [127](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/topology/TopologyState.kt#L127)

### TopologyNodeId

模块外直接引用。Basic。[Basic/TopologyRouteProjector](../../../../../Basic/src/main/java/work/art1st/javarailways/basic/infrastructure/TopologyRouteProjector.kt#L12)

- `data class TopologyNodeId( /** Runtime topology revision in which this identity is valid. */ val revision: Long, /** Deterministic node index within [revision]. */ val index: Int )` · Node identity within exactly one runtime topology \[revision\]. · [37](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/topology/TopologyState.kt#L37)
- `constructor( /** Runtime topology revision in which this identity is valid. */ val revision: Long, /** Deterministic node index within [revision]. */ val index: Int )` · [37](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/topology/TopologyState.kt#L37)
- `val revision: Long` · [39](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/topology/TopologyState.kt#L39)
- `val index: Int` · [41](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/topology/TopologyState.kt#L41)

### TopologyState

模块外直接引用。Basic、BukkitPlugin、SimpleATO、SimpleSignals。[Basic/PhysicalRouteDependencyCompiler](../../../../../Basic/src/main/java/work/art1st/javarailways/basic/api/infrastructure/PhysicalRouteDependencyCompiler.kt#L11) · [BukkitPlugin/InfrastructureResourceService](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/api/infrastructure/InfrastructureResourceService.java#L14) · [SimpleATO/PreparedSimulationFeature](../../../../../SimpleATO/src/main/kotlin/work/art1st/javarailways/simpleato/api/simulation/PreparedSimulationFeature.kt#L13)

- `@ConsistentCopyVisibility data class TopologyState private constructor( /** Monotonic runtime structural revision; not a persistence schema version. */ val revision: Long, /** Structural nodes keyed by identities valid only in [revision]. */ val nodes: Map<TopologyNodeId, TopologyNode>, /** Normalized non-branching edges keyed by identities valid only in [revision]. */ val edges: Map<TrackEdgeId, TrackEdge>, /** Reverse projection from persistent rail UUIDs to their normalized edge slices. */ val railProjection: Map<UUID, List<TrackEdgeSlice>>, /** At-grade shared conflicts detected from geometry; never structural continuations. */ val atGradeCrossings: List<AtGradeRailCrossing>, /** Process-local physical rail incarnation; a same-UUID replacement has a new identity. */ val railIdentities: Map<UUID, UUID> )` · Immutable, value-only normalized physical connectivity for one runtime \[revision\]. · [265](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/topology/TopologyState.kt#L265)
- `val revision: Long` · [267](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/topology/TopologyState.kt#L267)
- `val nodes: Map<TopologyNodeId, TopologyNode>` · [269](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/topology/TopologyState.kt#L269)
- `val edges: Map<TrackEdgeId, TrackEdge>` · [271](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/topology/TopologyState.kt#L271)
- `val railProjection: Map<UUID, List<TrackEdgeSlice>>` · [273](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/topology/TopologyState.kt#L273)
- `val atGradeCrossings: List<AtGradeRailCrossing>` · [275](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/topology/TopologyState.kt#L275)
- `val railIdentities: Map<UUID, UUID>` · [277](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/topology/TopologyState.kt#L277)
- `fun preservesRails(previous: TopologyState, railIds: Collection<UUID>): Boolean` · Checks only the physical rails and structural relationships actually used by a request. · [280](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/topology/TopologyState.kt#L280)
- `fun continuationsAt(port: RailEndpointRef): Set<RailEndpointRef>` · Stable endpoint relationships, independent of revision-local node IDs. · [291](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/topology/TopologyState.kt#L291)
- `fun endpointGroupAt(port: RailEndpointRef): Set<RailEndpointRef>` · Immutable explicitly authored group containing \[port\], including the port itself. · [304](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/topology/TopologyState.kt#L304)
- `fun structuralNodeAt(port: RailEndpointRef): TopologyNode?` · Returns the structural node owning \[port\] in this immutable root. · [365](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/topology/TopologyState.kt#L365)
- `fun structuralNodeWithPorts(ports: Collection<RailEndpointRef>): TopologyNode?` · Resolves a structural node in this root by its persistent canonical port set. · [372](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/topology/TopologyState.kt#L372)
- `fun ordinaryContinuationAt(port: RailEndpointRef): RailEndpointRef?` · Returns the unique opposite port at an ordinary degree-2 joint in this root. · [379](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/topology/TopologyState.kt#L379)
- `fun atGradeCrossingsOn(railId: UUID): List<AtGradeRailCrossing>` · Returns the immutable at-grade crossings incident to \[railId\] in this exact root. · [385](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/topology/TopologyState.kt#L385)

### TrackEdge

模块外直接引用。Basic。[Basic/TopologyRouteProjector](../../../../../Basic/src/main/java/work/art1st/javarailways/basic/infrastructure/TopologyRouteProjector.kt#L14)

- `@ConsistentCopyVisibility data class TrackEdge private constructor( /** Revision-local identity of this edge. */ val id: TrackEdgeId, /** First structural endpoint in the edge's canonical distance direction. */ val first: TopologyEdgeEnd, /** Second structural endpoint in the edge's canonical distance direction. */ val second: TopologyEdgeEnd, /** Total physical length of the edge in metres. */ val lengthMeters: Double, /** Ordered rail traversals from [first] to [second]. */ val railSlices: List<RailSliceRef> )` · Non-branching physical path between two structural nodes. · [206](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/topology/TopologyState.kt#L206)
- `val id: TrackEdgeId` · [208](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/topology/TopologyState.kt#L208)
- `val first: TopologyEdgeEnd` · [210](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/topology/TopologyState.kt#L210)
- `val second: TopologyEdgeEnd` · [212](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/topology/TopologyState.kt#L212)
- `val lengthMeters: Double` · [214](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/topology/TopologyState.kt#L214)
- `val railSlices: List<RailSliceRef>` · [216](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/topology/TopologyState.kt#L216)

### TrackEdgeId

模块外直接引用。Basic。[Basic/TopologyRouteProjector](../../../../../Basic/src/main/java/work/art1st/javarailways/basic/infrastructure/TopologyRouteProjector.kt#L15)

- `data class TrackEdgeId( /** Runtime topology revision in which this identity is valid. */ val revision: Long, /** Deterministic edge index within [revision]. */ val index: Int )` · Edge identity within exactly one runtime topology \[revision\]. · [54](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/topology/TopologyState.kt#L54)
- `constructor( /** Runtime topology revision in which this identity is valid. */ val revision: Long, /** Deterministic edge index within [revision]. */ val index: Int )` · [54](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/topology/TopologyState.kt#L54)
- `val revision: Long` · [56](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/topology/TopologyState.kt#L56)
- `val index: Int` · [58](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/topology/TopologyState.kt#L58)

### TrackEdgeSlice

模块外直接引用。Basic。[Basic/TopologyRouteProjector](../../../../../Basic/src/main/java/work/art1st/javarailways/basic/infrastructure/TopologyRouteProjector.kt#L16)

- `data class TrackEdgeSlice( /** Revision-local edge containing the projected rail slice. */ val edgeId: TrackEdgeId, /** Inclusive accumulated distance from the edge's first end, in metres. */ val edgeStartMeters: Double, /** Accumulated end distance from the edge's first end, in metres. */ val edgeEndMeters: Double, /** Matching slice start in metres from the physical rail's canonical endpoint A. */ val railStartAbMeters: Double, /** Matching slice end in metres from the physical rail's canonical endpoint A. */ val railEndAbMeters: Double )` · Projection of one rail slice into accumulated edge distance, all in metres. · [237](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/topology/TopologyState.kt#L237)
- `constructor( /** Revision-local edge containing the projected rail slice. */ val edgeId: TrackEdgeId, /** Inclusive accumulated distance from the edge's first end, in metres. */ val edgeStartMeters: Double, /** Accumulated end distance from the edge's first end, in metres. */ val edgeEndMeters: Double, /** Matching slice start in metres from the physical rail's canonical endpoint A. */ val railStartAbMeters: Double, /** Matching slice end in metres from the physical rail's canonical endpoint A. */ val railEndAbMeters: Double )` · [237](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/topology/TopologyState.kt#L237)
- `val edgeId: TrackEdgeId` · [239](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/topology/TopologyState.kt#L239)
- `val edgeStartMeters: Double` · [241](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/topology/TopologyState.kt#L241)
- `val edgeEndMeters: Double` · [243](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/topology/TopologyState.kt#L243)
- `val railStartAbMeters: Double` · [245](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/topology/TopologyState.kt#L245)
- `val railEndAbMeters: Double` · [247](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/topology/TopologyState.kt#L247)
