# Core API · 未确认用途的实现层可见声明

本页记录扫描中未发现显式跨模块引用或 API 签名直接引用的实现包声明。它们仍可能通过返回值、推断类型或外部插件使用。保留此页用于核对遗漏，收回任一成员前需确认实际消费者。

[总目录](../core-api-inventory.md) · [首轮调用链审查](../core-api-review.md)

## physics.rail

### PreparedRailCreation

当前扫描未找到模块外直接引用。

- `data class PreparedRailCreation( val railId: UUID, val curve: PrimeCurve )` · [12](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/PreparedRailCreationBatch.kt#L12)
- `constructor( val railId: UUID, val curve: PrimeCurve )` · [12](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/PreparedRailCreationBatch.kt#L12)
- `val railId: UUID` · [13](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/PreparedRailCreationBatch.kt#L13)
- `val curve: PrimeCurve` · [14](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/PreparedRailCreationBatch.kt#L14)

### PreparedRailCreationRejectionReason

当前扫描未找到模块外直接引用。

- `enum class PreparedRailCreationRejectionReason` · [78](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/PreparedRailCreationBatch.kt#L78)
- `WORLD_MISMATCH` · [79](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/PreparedRailCreationBatch.kt#L79)
- `STALE_TOPOLOGY` · [80](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/PreparedRailCreationBatch.kt#L80)
- `DIRTY_OUTER_TRANSACTION` · [81](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/PreparedRailCreationBatch.kt#L81)
- `INVALID_BATCH` · [82](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/PreparedRailCreationBatch.kt#L82)

### RailSegments

当前扫描未找到模块外直接引用。

- `class RailSegments internal constructor( private val segments: List<RailSegment> ) : List<RailSegment> by segments` · [28](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/RailSegment.kt#L28)
- `fun searchRailLocation(tolerance: Double, condition: ((RailLocationWithFacing) -> Double)): RailLocationWithFacing?` · [33](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/RailSegment.kt#L33)
- `fun <T> searchRailLocation(tolerance: Double, f: ((RailLocationWithFacing) -> T), condition: ((T) -> Double)): T?` · [37](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/RailSegment.kt#L37)

### RailSpatialIndex

当前扫描未找到模块外直接引用。

- `class RailSpatialIndex( val cellSize: Double = DEFAULT_CELL_SIZE )` · [15](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/RailSpatialIndex.kt#L15)
- `constructor( val cellSize: Double = DEFAULT_CELL_SIZE )` · [15](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/RailSpatialIndex.kt#L15)
- `val cellSize: Double` · [16](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/RailSpatialIndex.kt#L16)
- `@Synchronized fun removeRail(rail: CoreRail)` · [37](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/RailSpatialIndex.kt#L37)
- `@Synchronized fun query(position: Vector3dc, radius: Double): Set<CoreRail>` · [47](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/RailSpatialIndex.kt#L47)
- `@Synchronized fun queryAlongRay(origin: Vector3dc, direction: Vector3dc, maxDistance: Double, radius: Double): Set<CoreRail>` · [68](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/RailSpatialIndex.kt#L68)
- `companion object` · [146](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/RailSpatialIndex.kt#L146)

### SavedRailEndpointRef

当前扫描未找到模块外直接引用。

- `@Serializable data class SavedRailEndpointRef(val railId: String, val endpoint: RailEndpoint)` · [11](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/SavedRailEndpointRef.kt#L11)
- `constructor(val railId: String, val endpoint: RailEndpoint)` · [11](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/SavedRailEndpointRef.kt#L11)
- `val railId: String` · [11](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/SavedRailEndpointRef.kt#L11)
- `val endpoint: RailEndpoint` · [11](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/SavedRailEndpointRef.kt#L11)
- `companion object` · [12](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/SavedRailEndpointRef.kt#L12)

### SweptOccupancyQueryResult

当前扫描未找到模块外直接引用。

- `data class SweptOccupancyQueryResult( val collidingTrainId: String?, val checkedCandidates: Int )` · [29](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/SweptOccupancyIndex.kt#L29)
- `constructor( val collidingTrainId: String?, val checkedCandidates: Int )` · [29](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/SweptOccupancyIndex.kt#L29)
- `val collidingTrainId: String?` · [30](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/SweptOccupancyIndex.kt#L30)
- `val checkedCandidates: Int` · [31](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/SweptOccupancyIndex.kt#L31)

### SweptRailSpan

当前扫描未找到模块外直接引用。

- `data class SweptRailSpan( val trainId: String, val railId: UUID, val minArcAB: Double, val maxArcAB: Double, val collisionOnly: Boolean = false )` · [10](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/SweptOccupancyIndex.kt#L10)
- `constructor( val trainId: String, val railId: UUID, val minArcAB: Double, val maxArcAB: Double, val collisionOnly: Boolean = false )` · [10](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/SweptOccupancyIndex.kt#L10)
- `val trainId: String` · [11](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/SweptOccupancyIndex.kt#L11)
- `val railId: UUID` · [12](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/SweptOccupancyIndex.kt#L12)
- `val minArcAB: Double` · [13](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/SweptOccupancyIndex.kt#L13)
- `val maxArcAB: Double` · [14](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/SweptOccupancyIndex.kt#L14)
- `val collisionOnly: Boolean` · [15](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/SweptOccupancyIndex.kt#L15)
- `fun overlaps(other: SweptRailSpan, tolerance: Double = Curve.TOLERANCE): Boolean` · [23](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/SweptOccupancyIndex.kt#L23)

## physics.rail.curve

### PrimeCurveImpl

当前扫描未找到模块外直接引用。

继承的 Core 公共成员。[PrimeCurve](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/curve/PrimeCurve.kt#L7)（`concatenate`, `reversed`, `splitAt`） · [Curve](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/curve/Curve.kt#L11)（`getNearestPoint`, `getPointAt`, `reversed`, `stream`, `totalArcLength`）

- `open class PrimeCurveImpl : PrimeCurve` · [23](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/curve/PrimeCurveImpl.kt#L23)
- `constructor(points: List<Curve.RawPoint>)` · [26](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/curve/PrimeCurveImpl.kt#L26)
- `companion object` · [107](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/curve/PrimeCurveImpl.kt#L107)
- `override val totalArcLength: Double` · [138](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/curve/PrimeCurveImpl.kt#L138)
- `@Transient override val reversed: PrimeCurve` · [142](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/curve/PrimeCurveImpl.kt#L142)
- `@Heavy override fun getNearestPoint(position: Vector3dc): Curve.Point` · [145](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/curve/PrimeCurveImpl.kt#L145)
- `override fun getPointAt(arcLength: Double): Curve.Point` · [176](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/curve/PrimeCurveImpl.kt#L176)
- `override fun splitAt(arcLength: Double): Pair<PrimeCurve, PrimeCurve>` · [230](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/curve/PrimeCurveImpl.kt#L230)
- `override fun concatenate(next: PrimeCurve): PrimeCurve` · [283](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/curve/PrimeCurveImpl.kt#L283)
- `@Heavy override fun stream(): Stream<Curve.Point>` · [388](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/curve/PrimeCurveImpl.kt#L388)
- `override fun save(): PrimeCurve.SavedPrimeCurve` · [425](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/curve/PrimeCurveImpl.kt#L425)
- `@ConsistentCopyVisibility @Serializable data class SavedPrimeCurveV1 private constructor( private val pointList: List<InternalCurvePoint> ) : PrimeCurve.SavedPrimeCurve` · [431](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/curve/PrimeCurveImpl.kt#L431)
- `SavedPrimeCurveV1 · override fun load(dependency: Unit): PrimeCurve` · [434](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/curve/PrimeCurveImpl.kt#L434)
- `SavedPrimeCurveV1 · companion object` · [440](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/curve/PrimeCurveImpl.kt#L440)
- `SavedPrimeCurveV1.Companion · fun build(curve: PrimeCurveImpl): SavedPrimeCurveV1` · [441](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/curve/PrimeCurveImpl.kt#L441)

### ReversedCurve

当前扫描未找到模块外直接引用。

继承的 Core 公共成员。[PrimeCurve](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/curve/PrimeCurve.kt#L7)（`concatenate`, `reversed`, `splitAt`） · [Curve](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/curve/Curve.kt#L11)（`getNearestPoint`, `getPointAt`, `reversed`, `stream`, `totalArcLength`）

- `class ReversedCurve( origCurve: PrimeCurve, ) : PrimeCurve` · [14](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/curve/ReversedCurve.kt#L14)
- `constructor( origCurve: PrimeCurve, )` · [14](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/curve/ReversedCurve.kt#L14)
- `override val totalArcLength: Double` · [18](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/curve/ReversedCurve.kt#L18)
- `override val reversed: PrimeCurve` · [20](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/curve/ReversedCurve.kt#L20)
- `@Heavy override fun getNearestPoint(position: Vector3dc): Curve.Point` · [24](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/curve/ReversedCurve.kt#L24)
- `override fun getPointAt(arcLength: Double): Curve.Point` · [29](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/curve/ReversedCurve.kt#L29)
- `@Heavy override fun stream(): Stream<Curve.Point>` · [42](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/curve/ReversedCurve.kt#L42)
- `override fun splitAt(arcLength: Double): Pair<PrimeCurve, PrimeCurve>` · [54](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/curve/ReversedCurve.kt#L54)
- `override fun concatenate(next: PrimeCurve): PrimeCurve` · [59](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/curve/ReversedCurve.kt#L59)
- `override fun save(): PrimeCurve.SavedPrimeCurve` · [71](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/curve/ReversedCurve.kt#L71)

### Vector3dSerializer

当前扫描未找到模块外直接引用。

- `object Vector3dSerializer : KSerializer<Vector3d>` · [448](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/curve/PrimeCurveImpl.kt#L448)
- `override val descriptor: SerialDescriptor` · [449](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/curve/PrimeCurveImpl.kt#L449)
- `override fun serialize(encoder: Encoder, value: Vector3d)` · [455](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/curve/PrimeCurveImpl.kt#L455)
- `override fun deserialize(decoder: Decoder): Vector3d` · [463](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/curve/PrimeCurveImpl.kt#L463)

### reverseArcLength

当前扫描未找到模块外直接引用。

- `fun reverseArcLength(arcLength: Double, curve: Curve)` · [6](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/curve/CurveExt.kt#L6)

## physics.tick

### CollisionPair

当前扫描未找到模块外直接引用。

- `@ConsistentCopyVisibility data class CollisionPair private constructor(val firstTrainId: String, val secondTrainId: String)` · [50](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/PhysicsCoordinator.kt#L50)
- `val firstTrainId: String` · [50](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/PhysicsCoordinator.kt#L50)
- `val secondTrainId: String` · [50](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/PhysicsCoordinator.kt#L50)
- `companion object` · [51](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/PhysicsCoordinator.kt#L51)
- `fun of(trainAId: String, trainBId: String): CollisionPair` · [52](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/PhysicsCoordinator.kt#L52)

### LatestTrainFrameMailbox

当前扫描未找到模块外直接引用。

- `class LatestTrainFrameMailbox( val capacity: Int )` · [12](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/LatestTrainFrameMailbox.kt#L12)
- `constructor( val capacity: Int )` · [12](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/LatestTrainFrameMailbox.kt#L12)
- `val capacity: Int` · [13](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/LatestTrainFrameMailbox.kt#L13)
- `fun offer(frame: TrainFrameSnapshot): OfferResult` · [26](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/LatestTrainFrameMailbox.kt#L26)
- `fun drain(limit: Int = Int.MAX_VALUE): List<TrainFrameSnapshot>` · [50](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/LatestTrainFrameMailbox.kt#L50)
- `fun remove(trainId: String): TrainFrameSnapshot?` · [61](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/LatestTrainFrameMailbox.kt#L61)
- `fun clear()` · [65](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/LatestTrainFrameMailbox.kt#L65)
- `fun metrics(): Metrics` · [69](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/LatestTrainFrameMailbox.kt#L69)
- `enum class OfferResult` · [80](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/LatestTrainFrameMailbox.kt#L80)
- `OfferResult · ACCEPTED` · [81](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/LatestTrainFrameMailbox.kt#L81)
- `OfferResult · COALESCED` · [82](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/LatestTrainFrameMailbox.kt#L82)
- `OfferResult · DROPPED_STALE` · [83](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/LatestTrainFrameMailbox.kt#L83)
- `data class Metrics( val size: Int, val capacity: Int, val peakSize: Int, val coalescedFrames: Long, val droppedStaleFrames: Long, val droppedCapacityFrames: Long )` · [86](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/LatestTrainFrameMailbox.kt#L86)
- `Metrics · constructor( val size: Int, val capacity: Int, val peakSize: Int, val coalescedFrames: Long, val droppedStaleFrames: Long, val droppedCapacityFrames: Long )` · [86](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/LatestTrainFrameMailbox.kt#L86)
- `Metrics · val size: Int` · [87](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/LatestTrainFrameMailbox.kt#L87)
- `Metrics · val capacity: Int` · [88](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/LatestTrainFrameMailbox.kt#L88)
- `Metrics · val peakSize: Int` · [89](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/LatestTrainFrameMailbox.kt#L89)
- `Metrics · val coalescedFrames: Long` · [90](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/LatestTrainFrameMailbox.kt#L90)
- `Metrics · val droppedStaleFrames: Long` · [91](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/LatestTrainFrameMailbox.kt#L91)
- `Metrics · val droppedCapacityFrames: Long` · [92](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/LatestTrainFrameMailbox.kt#L92)

### PhysicsEpochMetrics

当前扫描未找到模块外直接引用。

- `data class PhysicsEpochMetrics( val epoch: Long, val source: PhysicsWakeSource, /** Delta passed to controllers after wall-clock clamping. */ val deltaMillis: Double, val rawDeltaMillis: Double, val droppedDeltaMillis: Double, val deltaClamped: Boolean, val clampedEpochCount: Long, val wallNanos: Long, val workerMaxNanos: Long, val workerTotalNanos: Long, val coordinatorNanos: Long, val activeTrainCount: Int, val totalTrainCount: Int, val spanCount: Int, val bucketReferenceCount: Int, val candidateChecks: Long, val collisionClaims: Int, val overloadCountInWindow: Int )` · [93](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/PhysicsCoordinator.kt#L93)
- `constructor( val epoch: Long, val source: PhysicsWakeSource, /** Delta passed to controllers after wall-clock clamping. */ val deltaMillis: Double, val rawDeltaMillis: Double, val droppedDeltaMillis: Double, val deltaClamped: Boolean, val clampedEpochCount: Long, val wallNanos: Long, val workerMaxNanos: Long, val workerTotalNanos: Long, val coordinatorNanos: Long, val activeTrainCount: Int, val totalTrainCount: Int, val spanCount: Int, val bucketReferenceCount: Int, val candidateChecks: Long, val collisionClaims: Int, val overloadCountInWindow: Int )` · [93](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/PhysicsCoordinator.kt#L93)
- `val epoch: Long` · [94](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/PhysicsCoordinator.kt#L94)
- `val source: PhysicsWakeSource` · [95](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/PhysicsCoordinator.kt#L95)
- `val deltaMillis: Double` · [97](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/PhysicsCoordinator.kt#L97)
- `val rawDeltaMillis: Double` · [98](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/PhysicsCoordinator.kt#L98)
- `val droppedDeltaMillis: Double` · [99](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/PhysicsCoordinator.kt#L99)
- `val deltaClamped: Boolean` · [100](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/PhysicsCoordinator.kt#L100)
- `val clampedEpochCount: Long` · [101](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/PhysicsCoordinator.kt#L101)
- `val wallNanos: Long` · [102](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/PhysicsCoordinator.kt#L102)
- `val workerMaxNanos: Long` · [103](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/PhysicsCoordinator.kt#L103)
- `val workerTotalNanos: Long` · [104](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/PhysicsCoordinator.kt#L104)
- `val coordinatorNanos: Long` · [105](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/PhysicsCoordinator.kt#L105)
- `val activeTrainCount: Int` · [106](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/PhysicsCoordinator.kt#L106)
- `val totalTrainCount: Int` · [107](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/PhysicsCoordinator.kt#L107)
- `val spanCount: Int` · [108](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/PhysicsCoordinator.kt#L108)
- `val bucketReferenceCount: Int` · [109](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/PhysicsCoordinator.kt#L109)
- `val candidateChecks: Long` · [110](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/PhysicsCoordinator.kt#L110)
- `val collisionClaims: Int` · [111](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/PhysicsCoordinator.kt#L111)
- `val overloadCountInWindow: Int` · [112](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/PhysicsCoordinator.kt#L112)

### PhysicsStalledException

当前扫描未找到模块外直接引用。

- `open class PhysicsStalledException(message: String, cause: Throwable? = null) : IllegalStateException(message, cause)` · [115](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/PhysicsCoordinator.kt#L115)
- `constructor(message: String, cause: Throwable? = null)` · [115](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/PhysicsCoordinator.kt#L115)

### PhysicsWakeSource

当前扫描未找到模块外直接引用。

- `enum class PhysicsWakeSource` · [37](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/PhysicsCoordinator.kt#L37)
- `MAIN_THREAD` · [38](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/PhysicsCoordinator.kt#L38)
- `TIMER_FALLBACK` · [39](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/PhysicsCoordinator.kt#L39)
- `SIMULATION` · [40](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/PhysicsCoordinator.kt#L40)

## physics.train

### CarConfigV1

当前扫描未找到模块外直接引用。

- `@Serializable data class CarConfigV1( val length: Double, val floorHeight: Double, val bogieAType: String?, val bogieAOffset: Double, val bogieBType: String?, val bogieBOffset: Double, val connectorLengthAtA: Double, val connectorLengthAtB: Double, @Serializable(with = ExtensionDataMapSerializer::class) val extension: Map<String, SerializableExtensionData> )` · [68](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/TrainPersistence.kt#L68)
- `constructor( val length: Double, val floorHeight: Double, val bogieAType: String?, val bogieAOffset: Double, val bogieBType: String?, val bogieBOffset: Double, val connectorLengthAtA: Double, val connectorLengthAtB: Double, @Serializable(with = ExtensionDataMapSerializer::class) val extension: Map<String, SerializableExtensionData> )` · [68](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/TrainPersistence.kt#L68)
- `val length: Double` · [69](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/TrainPersistence.kt#L69)
- `val floorHeight: Double` · [70](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/TrainPersistence.kt#L70)
- `val bogieAType: String?` · [71](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/TrainPersistence.kt#L71)
- `val bogieAOffset: Double` · [72](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/TrainPersistence.kt#L72)
- `val bogieBType: String?` · [73](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/TrainPersistence.kt#L73)
- `val bogieBOffset: Double` · [74](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/TrainPersistence.kt#L74)
- `val connectorLengthAtA: Double` · [75](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/TrainPersistence.kt#L75)
- `val connectorLengthAtB: Double` · [76](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/TrainPersistence.kt#L76)
- `@Serializable(with = ExtensionDataMapSerializer::class) val extension: Map<String, SerializableExtensionData>` · [78](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/TrainPersistence.kt#L78)

### CoreBogie

当前扫描未找到模块外直接引用。

继承的 Core 公共成员。[Bogie](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/Bogie.kt#L11)（`location`, `moveForward`, `peekCurve`） · [DynamicRenderable](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/render/DynamicRenderable.kt#L6)（`initialRenderState`） · [Reversible](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/Reversible.kt#L5)（`reverse`） · [Extendable](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/plugin/Extendable.kt#L6)（`forEachExtensionData`, `getExtensionDataOrNull`, `registerExtensionData`, `requireExtensionData`） · [work.art1st.javarailways.core.api.util.Destroyable](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/Destroyable.kt#L6)（`destroy`） · [WorldElement](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/WorldElement.kt#L3)（`world`） · [Renderable](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/render/Renderable.kt#L6)（`direction`, `normal`, `position`, `velocity`）

- `class CoreBogie @MainThread internal constructor( location: RailLocationWithFacing, /* isSameDirectionAsFacing: direction是否与location的facing一致. */ isSameDirectionAsFacing: Boolean = true, savedExtensionData: Map<String, SerializableExtensionData>, val extensionDataContainer: ExtensionDataContainer<RenderableExtension<Bogie>> = ExtensionDataContainer() ) : Bogie, DynamicRenderable, Reversible, Extendable<RenderableExtension<Bogie>> by extensionDataContainer, PersistentBy<SavedBogieV1>` · [30](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreBogie.kt#L30)
- `val extensionDataContainer: ExtensionDataContainer<RenderableExtension<Bogie>>` · [35](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreBogie.kt#L35)
- `companion object` · [38](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreBogie.kt#L38)
- `@JvmStatic fun create( location: RailLocationWithFacing, extensionData: Map<String, SerializableExtensionData> = emptyMap() ): CoreBogie` · [40](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreBogie.kt#L40)
- `override var location: RailLocationWithFacing private set` · [49](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreBogie.kt#L49)
- `override val position` · [54](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreBogie.kt#L54)
- `/* direction: Asset显示的方向 */ override val direction` · [57](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreBogie.kt#L57)
- `override val normal` · [59](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreBogie.kt#L59)
- `/* velocity: 速度的大小和方向 */ override var velocity: Vector3dc internal set` · [63](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreBogie.kt#L63)
- `override val world` · [68](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreBogie.kt#L68)
- `override val initialRenderState: RenderableStateSnapshot` · [71](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreBogie.kt#L71)
- `override fun destroy(): CompletionStage<Void>` · [89](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreBogie.kt#L89)
- `@Throws(BogieException::class) override fun moveForward(distance: Double)` · [96](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreBogie.kt#L96)
- `@MainThread override fun reverse()` · [171](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreBogie.kt#L171)
- `override fun save(): SavedBogieV1` · [184](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreBogie.kt#L184)

### PreparedTrainPlacement

当前扫描未找到模块外直接引用。

- `class PreparedTrainPlacement internal constructor( internal val world: CoreWorld, private val topologyIdentity: Any, internal val cars: List<CoreCar>, private val geometry: List<CoreCar.PreparedCarGeometry>, internal val head: RailLocationWithFacing, internal val tail: RailLocationWithFacing, private val body: List<RailSegment> )` · [26](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/UniqueTrainPlacement.kt#L26)

### SavedBogieV1

当前扫描未找到模块外直接引用。

- `@Serializable data class SavedBogieV1( val location: RailLocationWithFacing.SavedRailLocationWithFacingV1, val isSameDirectionAsFacing: Boolean, @Serializable(with = ExtensionDataMapSerializer::class) val extension: Map<String, SerializableExtensionData> ) : Loads<CoreBogie, CoreWorld>` · [105](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/TrainPersistence.kt#L105)
- `constructor( val location: RailLocationWithFacing.SavedRailLocationWithFacingV1, val isSameDirectionAsFacing: Boolean, @Serializable(with = ExtensionDataMapSerializer::class) val extension: Map<String, SerializableExtensionData> )` · [105](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/TrainPersistence.kt#L105)
- `val location: RailLocationWithFacing.SavedRailLocationWithFacingV1` · [106](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/TrainPersistence.kt#L106)
- `val isSameDirectionAsFacing: Boolean` · [107](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/TrainPersistence.kt#L107)
- `@Serializable(with = ExtensionDataMapSerializer::class) val extension: Map<String, SerializableExtensionData>` · [109](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/TrainPersistence.kt#L109)
- `override fun load(dependency: CoreWorld): CoreBogie` · [111](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/TrainPersistence.kt#L111)

### SavedCarV1

当前扫描未找到模块外直接引用。

- `@Serializable data class SavedCarV1( val id: String, val bogieA: SavedBogieV1, val bogieB: SavedBogieV1, val config: CarConfigV1, /** Physical B faces the stable start of its owning train when true. */ val installedReversed: Boolean = false ) : Loads<CoreCar, CoreWorld>` · [46](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/TrainPersistence.kt#L46)
- `constructor( val id: String, val bogieA: SavedBogieV1, val bogieB: SavedBogieV1, val config: CarConfigV1, /** Physical B faces the stable start of its owning train when true. */ val installedReversed: Boolean = false )` · [46](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/TrainPersistence.kt#L46)
- `val id: String` · [47](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/TrainPersistence.kt#L47)
- `val bogieA: SavedBogieV1` · [48](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/TrainPersistence.kt#L48)
- `val bogieB: SavedBogieV1` · [49](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/TrainPersistence.kt#L49)
- `val config: CarConfigV1` · [50](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/TrainPersistence.kt#L50)
- `val installedReversed: Boolean` · [52](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/TrainPersistence.kt#L52)
- `override fun load(dependency: CoreWorld): CoreCar` · [54](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/TrainPersistence.kt#L54)

### SavedTrainUnitComposition

当前扫描未找到模块外直接引用。

- `@Serializable data class SavedTrainUnitComposition(val unitId: String, val carIds: List<String>)` · [41](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/TrainPersistence.kt#L41)
- `constructor(val unitId: String, val carIds: List<String>)` · [41](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/TrainPersistence.kt#L41)
- `val unitId: String` · [41](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/TrainPersistence.kt#L41)
- `val carIds: List<String>` · [41](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/TrainPersistence.kt#L41)
- `fun restore(): TrainUnitComposition` · [42](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/TrainPersistence.kt#L42)

### StoppedContactHeadWindow

当前扫描未找到模块外直接引用。

- `data class StoppedContactHeadWindow(val railId: UUID, val facing: ViewDirection, val lowerAbMeters: Double, val upperAbMeters: Double)` · [459](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/StoppedBodyGeometry.kt#L459)
- `constructor(val railId: UUID, val facing: ViewDirection, val lowerAbMeters: Double, val upperAbMeters: Double)` · [459](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/StoppedBodyGeometry.kt#L459)
- `val railId: UUID` · [459](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/StoppedBodyGeometry.kt#L459)
- `val facing: ViewDirection` · [459](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/StoppedBodyGeometry.kt#L459)
- `val lowerAbMeters: Double` · [460](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/StoppedBodyGeometry.kt#L460)
- `val upperAbMeters: Double` · [460](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/StoppedBodyGeometry.kt#L460)

### StraightStoppedContact

当前扫描未找到模块外直接引用。

- `class StraightStoppedContact internal constructor(private val rail: Rail, private val curve: Curve, private val topology: TopologyState, val facing: ViewDirection, val lowerContactAbMeters: Double, val upperContactAbMeters: Double, val protectedTraversal: RailTraversalSegmentSnapshot)` · [465](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/StoppedBodyGeometry.kt#L465)
- `val facing: ViewDirection` · [466](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/StoppedBodyGeometry.kt#L466)
- `val lowerContactAbMeters: Double` · [467](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/StoppedBodyGeometry.kt#L467)
- `val upperContactAbMeters: Double` · [467](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/StoppedBodyGeometry.kt#L467)
- `val protectedTraversal: RailTraversalSegmentSnapshot` · [468](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/StoppedBodyGeometry.kt#L468)
- `fun requireCurrentContact(proof: work.art1st.javarailways.core.api.physics.train.CouplingApproachProof, currentTopology: TopologyState)` · [469](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/StoppedBodyGeometry.kt#L469)

### TrainCreation

当前扫描未找到模块外直接引用。

- `class TrainCreation internal constructor(private val world: CoreWorld)` · [11](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/TrainCreation.kt#L11)
- `fun bogie( location: RailLocationWithFacing, extensionData: Map<String, SerializableExtensionData> = emptyMap() ): CoreBogie` · [27](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/TrainCreation.kt#L27)
- `fun car( id: String, bogieA: CoreBogie, bogieB: CoreBogie, length: Double = 2.0, floorHeight: Double = 0.5, connectorLengthAtA: Double = 0.3, connectorLengthAtB: Double = 0.3, bogieAOffset: Double? = null, bogieBOffset: Double? = null, extensionData: Map<String, SerializableExtensionData> = emptyMap() ): CoreCar` · [36](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/TrainCreation.kt#L36)
- `fun prepareUniquePlacement( cars: List<CoreCar>, headLocation: RailLocationWithFacing, maximumPathExpansions: Int = 4096 ): TrainPlacementResult` · [73](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/TrainCreation.kt#L73)
- `fun train( id: String, cars: List<CoreCar>, name: String = id, extensionData: Map<String, SerializableExtensionData> = emptyMap(), preparedPlacement: PreparedTrainPlacement? = null, composition: TrainComposition? = null ): CoreTrain` · [82](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/TrainCreation.kt#L82)
- `fun onFailure(cleanup: () -> Unit)` · [122](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/TrainCreation.kt#L122)
- `fun publish()` · [128](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/TrainCreation.kt#L128)

## util

### CommitBuffer

当前扫描未找到模块外直接引用。

- `class CommitBuffer<T>( default: T, )` · [5](../../../../../Core/src/main/java/work/art1st/javarailways/core/util/CommitBuffer.kt#L5)
- `constructor( default: T, )` · [5](../../../../../Core/src/main/java/work/art1st/javarailways/core/util/CommitBuffer.kt#L5)
- `operator fun getValue(thisRef: Any?, property: KProperty<*>) : T` · [12](../../../../../Core/src/main/java/work/art1st/javarailways/core/util/CommitBuffer.kt#L12)
- `operator fun setValue(thisRef: Any?, property: KProperty<*>, value: T)` · [16](../../../../../Core/src/main/java/work/art1st/javarailways/core/util/CommitBuffer.kt#L16)
- `fun set(value: T)` · [20](../../../../../Core/src/main/java/work/art1st/javarailways/core/util/CommitBuffer.kt#L20)
- `@Suppress("UNCHECKED_CAST") fun get() : T` · [25](../../../../../Core/src/main/java/work/art1st/javarailways/core/util/CommitBuffer.kt#L25)
- `@Suppress("UNCHECKED_CAST") fun getActive() : T` · [31](../../../../../Core/src/main/java/work/art1st/javarailways/core/util/CommitBuffer.kt#L31)
- `fun commit()` · [36](../../../../../Core/src/main/java/work/art1st/javarailways/core/util/CommitBuffer.kt#L36)

### LatestTickCommitMailbox

当前扫描未找到模块外直接引用。

- `class LatestTickCommitMailbox( val capacity: Int )` · [10](../../../../../Core/src/main/java/work/art1st/javarailways/core/util/LatestTickCommitMailbox.kt#L10)
- `constructor( val capacity: Int )` · [10](../../../../../Core/src/main/java/work/art1st/javarailways/core/util/LatestTickCommitMailbox.kt#L10)
- `val capacity: Int` · [11](../../../../../Core/src/main/java/work/art1st/javarailways/core/util/LatestTickCommitMailbox.kt#L11)
- `fun offer(synchronizable: Synchronizable)` · [23](../../../../../Core/src/main/java/work/art1st/javarailways/core/util/LatestTickCommitMailbox.kt#L23)
- `fun remove(synchronizable: Synchronizable)` · [50](../../../../../Core/src/main/java/work/art1st/javarailways/core/util/LatestTickCommitMailbox.kt#L50)
- `fun drain(limit: Int = Int.MAX_VALUE): List<Synchronizable>` · [54](../../../../../Core/src/main/java/work/art1st/javarailways/core/util/LatestTickCommitMailbox.kt#L54)
- `fun clear()` · [67](../../../../../Core/src/main/java/work/art1st/javarailways/core/util/LatestTickCommitMailbox.kt#L67)
- `fun metrics(): TickCommitMailboxMetrics` · [72](../../../../../Core/src/main/java/work/art1st/javarailways/core/util/LatestTickCommitMailbox.kt#L72)

### ObjectPools

当前扫描未找到模块外直接引用。

- `object ObjectPools` · [10](../../../../../Core/src/main/java/work/art1st/javarailways/core/util/ObjectPools.kt#L10)
- `fun acquireVector3d(): Vector3d` · [14](../../../../../Core/src/main/java/work/art1st/javarailways/core/util/ObjectPools.kt#L14)
- `fun release(v: Vector3d)` · [18](../../../../../Core/src/main/java/work/art1st/javarailways/core/util/ObjectPools.kt#L18)
- `inline fun <R> withVector3d(block: (Vector3d) -> R): R` · [20](../../../../../Core/src/main/java/work/art1st/javarailways/core/util/ObjectPools.kt#L20)
- `inline fun <R> withTwoVector3d(block: (Vector3d, Vector3d) -> R): R` · [25](../../../../../Core/src/main/java/work/art1st/javarailways/core/util/ObjectPools.kt#L25)
