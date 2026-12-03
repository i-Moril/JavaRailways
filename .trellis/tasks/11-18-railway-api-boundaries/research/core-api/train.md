# Core API · 列车与控制器

- **建议公开。** 列车身份、世界帧中的位置与速度、现有停帧摆位和控制器安装。允许第三方继承控制器时，保留同一 tick 的位移和速度输入与必要的前方轨道读取。
- **建议内部。** `Train.commit` 与 `TrainController.commit` 暴露整世界发布，`Bogie.moveForward` 暴露局部解算。应迁移物理发布和实现调用方后收回。
- **待决。** 普通插件是否需要直接距离移动。编组保持、接触、恢复和底层异常牵涉 Basic 与 SimpleATO 的流程，需跟实际运营入口一起审查。

[总目录](../core-api-inventory.md) · [首轮调用链审查](../core-api-review.md)

## api.control

### ControllerConsistState

模块外直接引用。Basic、SimpleATO。[Basic/HandleTrainActuator](../../../../../Basic/src/main/java/work/art1st/javarailways/basic/control/HandleTrainActuator.kt#L18) · [SimpleATO/AbstractATO](../../../../../SimpleATO/src/main/kotlin/work/art1st/javarailways/simpleato/api/ato/AbstractATO.kt#L15)

- `@ApiStatus.Experimental class ControllerConsistState<T>(initialValue: T)` · 实验 · [12](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/control/ControllerConsistState.kt#L12)
- `constructor(initialValue: T)` · [12](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/control/ControllerConsistState.kt#L12)
- `@Volatile var value: T private set` · Visible live reference; non-blocking O(1) read, not a defensive copy or a multi-cell snapshot. · [15](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/control/ControllerConsistState.kt#L15)
- `fun prepare(value: T): PreparedControllerStateUpdate` · Prepare an O(1), non-blocking reference replacement without installing it or copying \[value\]. · [23](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/control/ControllerConsistState.kt#L23)

### PreparedControllerStateUpdate

模块外直接引用。Basic、BukkitPlugin、SimpleATO。[Basic/ConfigurationDynamicsActuator](../../../../../Basic/src/main/java/work/art1st/javarailways/basic/api/ato/ConfigurationDynamicsActuator.kt#L3) · [BukkitPlugin/TrainResourceReloader](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/logic/TrainResourceReloader.kt#L15) · [SimpleATO/AbstractATO](../../../../../SimpleATO/src/main/kotlin/work/art1st/javarailways/simpleato/api/ato/AbstractATO.kt#L16)

- `@ApiStatus.Experimental class PreparedControllerStateUpdate private constructor(private val assignment: () -> Unit)` · 实验 · [35](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/control/ControllerConsistState.kt#L35)
- `companion object` · Core-owned construction; consumers prepare updates through their typed state cell. · [39](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/control/ControllerConsistState.kt#L39)

### TrainController

模块外直接引用。Basic、BukkitPlugin、SimpleATO。[Basic/RealisticManualController](../../../../../Basic/src/main/java/work/art1st/javarailways/basic/control/RealisticManualController.kt#L10) · [BukkitPlugin/TrainCommand](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/command/TrainCommand.kt#L36) · [SimpleATO/AbstractATO](../../../../../SimpleATO/src/main/kotlin/work/art1st/javarailways/simpleato/api/ato/AbstractATO.kt#L14)

继承的 Core 公共成员。[TickingObject](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/tick/TickingObject.kt#L6)（`tick`） · [Synchronizable](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/tick/Synchronizable.kt#L3)（`commit`） · [TickProfiled](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/tick/TickMetrics.kt#L38)（`profileCategory`, `profileId`）

- `abstract class TrainController( train: Train ) : TickingObject, Synchronizable, TickProfiled` · Base class for a controller evaluated by the owning world's physics Coordinator. · [24](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/control/TrainController.kt#L24)
- `constructor( train: Train )` · [24](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/control/TrainController.kt#L24)
- `val train: Train` · [28](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/control/TrainController.kt#L28)
- `override val profileCategory: String` · [30](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/control/TrainController.kt#L30)
- `override val profileId: String` · [31](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/control/TrainController.kt#L31)
- `var speed: Double protected set` · Controller speed buffer in metres per second. · [37](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/control/TrainController.kt#L37)
- `protected val activeSpeed: Double` · 子类 · 当前控制步的速度 · [44](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/control/TrainController.kt#L44)
- `protected val headRailView: RailView` · 子类 · worker 的当前车头采样点 · 调用 [SimpleATO/SimpleATO](../../../../../SimpleATO/src/main/kotlin/work/art1st/javarailways/simpleato/controller/SimpleATO.kt#L1222) · [56](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/control/TrainController.kt#L56)
- `@ApiStatus.Experimental open fun prepareConsistChange(cars: List<Car>, counterpart: TrainController?): List<PreparedControllerStateUpdate>` · 实验 · 跨编组更新的控制器扩展 · [76](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/control/TrainController.kt#L76)
- `open fun reverse(): CompletableFuture<Unit>` · Queue reversal on the world's simulation owner between complete physics frames. · [87](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/control/TrainController.kt#L87)
- `open fun prepareWhileFormationHeld(deltaT: Double)` · 第一方候选 · 保持期间的准备钩子 · [126](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/control/TrainController.kt#L126)
- `override fun tick(deltaT: Double)` · 待审 · 子类扩展与宿主执行同名入口 · 调用 [Core/PhysicsCoordinator](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/PhysicsCoordinator.kt#L706) · [146](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/control/TrainController.kt#L146)
- `protected fun moveControlledTrain(deltaS: Double, speedMetersPerSecond: Double)` · 子类 · 同一 tick 同时提供位移和速度 · [160](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/control/TrainController.kt#L160)
- `protected open fun preparePhysicsStepPublication(frame: TrainFrameSnapshot)` · 待审 · worker 为对应世界帧准备控制结果 · [185](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/control/TrainController.kt#L185)
- `override fun commit()` · 内部 · 现在可转调 Train.commit 发布完整世界帧 · [188](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/control/TrainController.kt#L188)

## api.physics.exception

### BogieException

当前扫描未找到模块外直接引用。

- `class BogieException(bogie: Bogie) : PhysicsException()` · Captures the bogie's published position as diagnostic text without retaining the live bogie. · [6](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/exception/BogieException.kt#L6)
- `constructor(bogie: Bogie)` · [6](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/exception/BogieException.kt#L6)
- `override val message: String` · [7](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/exception/BogieException.kt#L7)

### CannotConnectRailException

当前扫描未找到模块外直接引用。

- `class CannotConnectRailException : RailException()` · [4](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/exception/CannotConnectRailException.kt#L4)
- `constructor()` · [4](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/exception/CannotConnectRailException.kt#L4)

### CannotCreateTrainException

当前扫描未找到模块外直接引用。

- `class CannotCreateTrainException @JvmOverloads constructor( override val message: String? = null ) : PhysicsException()` · Train creation failed, optionally with captured diagnostic text rather than live objects. · [7](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/exception/CannotCreateTrainException.kt#L7)
- `@JvmOverloads constructor( override val message: String? = null )` · [7](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/exception/CannotCreateTrainException.kt#L7)
- `override val message: String?` · [8](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/exception/CannotCreateTrainException.kt#L8)

### CannotMoveForwardException

当前扫描未找到模块外直接引用。

- `class CannotMoveForwardException( component: Any? ) : PhysicsException()` · [3](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/exception/CannotMoveForwardException.kt#L3)
- `constructor( component: Any? )` · [3](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/exception/CannotMoveForwardException.kt#L3)
- `override val message: String?` · [6](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/exception/CannotMoveForwardException.kt#L6)

### InvalidActiveRailException

当前扫描未找到模块外直接引用。

- `class InvalidActiveRailException(railView: RailView, invalidNextActiveRail: RailView?) : RailException()` · Captures the rejected selection as text without retaining either live rail view. · [6](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/exception/InvalidActiveRailException.kt#L6)
- `constructor(railView: RailView, invalidNextActiveRail: RailView?)` · [6](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/exception/InvalidActiveRailException.kt#L6)
- `override val message: String` · [7](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/exception/InvalidActiveRailException.kt#L7)

### PhysicsException

当前扫描未找到模块外直接引用。

- `open class PhysicsException : Exception()` · [3](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/exception/PhysicsException.kt#L3)
- `constructor()` · [3](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/exception/PhysicsException.kt#L3)

### RailException

当前扫描未找到模块外直接引用。

- `open class RailException : PhysicsException()` · [3](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/exception/RailException.kt#L3)
- `constructor()` · [3](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/exception/RailException.kt#L3)

## api.physics.train

### Bogie

当前扫描未找到模块外直接引用。

继承的 Core 公共成员。[work.art1st.javarailways.core.api.util.Destroyable](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/Destroyable.kt#L6)（`destroy`） · [WorldElement](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/WorldElement.kt#L3)（`world`） · [DynamicRenderable](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/render/DynamicRenderable.kt#L6)（`initialRenderState`） · [Extendable](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/plugin/Extendable.kt#L6)（`forEachExtensionData`, `getExtensionDataOrNull`, `registerExtensionData`, `requireExtensionData`） · [Renderable](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/render/Renderable.kt#L6)（`direction`, `normal`, `position`, `velocity`）

- `interface Bogie : work.art1st.javarailways.core.api.util.Destroyable, WorldElement, DynamicRenderable, Extendable<RenderableExtension<Bogie>>` · [11](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/Bogie.kt#L11)
- `val location: RailLocationWithFacing` · 简化公开 · 当前公开签名返回实现类 · [12](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/Bogie.kt#L12)
- `fun peekCurve(distance: Double)` · 待审 · 前视能力当前通过实现位置对象取得 · [14](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/Bogie.kt#L14)
- `@Throws(BogieException::class) fun moveForward(distance: Double)` · 内部候选 · 单转向架解算 · [17](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/Bogie.kt#L17)

### Car

模块外直接引用。Basic、BukkitPlugin、SimpleATO。[Basic/ConsistDynamics](../../../../../Basic/src/main/java/work/art1st/javarailways/basic/api/ato/ConsistDynamics.kt#L4) · [BukkitPlugin/CarBehaviorTargets](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/behavior/CarBehaviorTargets.kt#L4) · [SimpleATO/AbstractATO](../../../../../SimpleATO/src/main/kotlin/work/art1st/javarailways/simpleato/api/ato/AbstractATO.kt#L17)

继承的 Core 公共成员。[DynamicRenderable](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/render/DynamicRenderable.kt#L6)（`initialRenderState`） · [Extendable](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/plugin/Extendable.kt#L6)（`forEachExtensionData`, `getExtensionDataOrNull`, `registerExtensionData`, `requireExtensionData`） · [Renderable](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/render/Renderable.kt#L6)（`direction`, `normal`, `position`, `velocity`） · [WorldElement](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/WorldElement.kt#L3)（`world`）

- `interface Car : DynamicRenderable, Extendable<RenderableExtension<Car>>` · TODO: Add more APIs · [11](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/Car.kt#L11)
- `val id: String` · Stable persisted identity, unchanged by operating reversal or structural transfer. · [16](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/Car.kt#L16)
- `val train: Train?` · Current owning train instance, or null before attachment or after its ownership is retired. · [26](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/Car.kt#L26)
- `val operatingDirection: Vector3dc` · Published unit direction followed when the owning train advances by a positive distance. · [34](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/Car.kt#L34)
- `val bogies: List<Bogie>` · [35](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/Car.kt#L35)
- `val length: Double` · [36](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/Car.kt#L36)
- `val floorHeight: Double` · [37](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/Car.kt#L37)
- `val bogieAOffset: Double` · [38](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/Car.kt#L38)
- `val bogieBOffset: Double` · [39](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/Car.kt#L39)
- `val seats: List<Seat>` · [40](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/Car.kt#L40)

### CarFrameSnapshot

模块外直接引用。BukkitPlugin。[BukkitPlugin/TrainDebugLog](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/debug/TrainDebugLog.kt#L9)

- `@ConsistentCopyVisibility data class CarFrameSnapshot private constructor( val carId: String, val lengthMeters: Double, val state: RenderableFrameSnapshot, val bogies: List<RenderableFrameSnapshot> )` · Immutable render state for one car and all bogies owned by that car. · [11](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/TrainFrameSnapshot.kt#L11)
- `val carId: String` · [12](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/TrainFrameSnapshot.kt#L12)
- `val lengthMeters: Double` · [13](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/TrainFrameSnapshot.kt#L13)
- `val state: RenderableFrameSnapshot` · [14](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/TrainFrameSnapshot.kt#L14)
- `val bogies: List<RenderableFrameSnapshot>` · [15](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/TrainFrameSnapshot.kt#L15)
- `companion object` · [22](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/TrainFrameSnapshot.kt#L22)
- `fun create( carId: String, lengthMeters: Double, state: RenderableFrameSnapshot, bogies: Collection<RenderableFrameSnapshot> ): CarFrameSnapshot` · [23](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/TrainFrameSnapshot.kt#L23)

### CouplingApproachInspection

模块外直接引用。SimpleATO。[SimpleATO/TimetableDispatcher](../../../../../SimpleATO/src/main/kotlin/work/art1st/javarailways/simpleato/timetable/TimetableDispatcher.kt#L96)

- `sealed interface CouplingApproachInspection` · [50](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/CouplingApproach.kt#L50)
- `data class Accepted(val proof: CouplingApproachProof) : CouplingApproachInspection` · [51](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/CouplingApproach.kt#L51)
- `Accepted · constructor(val proof: CouplingApproachProof)` · [51](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/CouplingApproach.kt#L51)
- `Accepted · val proof: CouplingApproachProof` · [51](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/CouplingApproach.kt#L51)
- `data class Rejected(val reason: String) : CouplingApproachInspection` · No movement, publication, claim or direction is changed on rejection. · [53](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/CouplingApproach.kt#L53)
- `Rejected · constructor(val reason: String)` · [53](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/CouplingApproach.kt#L53)
- `Rejected · val reason: String` · [53](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/CouplingApproach.kt#L53)

### CouplingApproachProof

模块外直接引用。Basic、SimpleATO。[Basic/FormationChange](../../../../../Basic/src/main/java/work/art1st/javarailways/basic/api/route/FormationChange.kt#L3) · [SimpleATO/FixedUnitCouplePlan](../../../../../SimpleATO/src/main/kotlin/work/art1st/javarailways/simpleato/timetable/FixedUnitCouplePlan.kt#L6)

- `class CouplingApproachProof internal constructor( val request: CouplingApproachRequest, val approachingFrame: TrainFrameSnapshot, val stationaryFrame: TrainFrameSnapshot, val contactHead: RailPositionSnapshot, /** * Actual endpoint separation less both connector lengths, in metres, using Core's collision * contact geometry. This is distinct from selected head travel and raw leading-bogie travel; * the selected connected path has already been established before this value is issued. */ val couplerGapMeters: Double, headTraversal: Collection<RailTraversalSegmentSnapshot>, protectedTraversal: Collection<RailTraversalSegmentSnapshot>, internal val hostEvidence: Any )` · 第一方候选 · 当前编组接近的几何凭据 · [27](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/CouplingApproach.kt#L27)
- `val request: CouplingApproachRequest` · [28](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/CouplingApproach.kt#L28)
- `val approachingFrame: TrainFrameSnapshot` · [29](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/CouplingApproach.kt#L29)
- `val stationaryFrame: TrainFrameSnapshot` · [30](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/CouplingApproach.kt#L30)
- `val contactHead: RailPositionSnapshot` · [31](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/CouplingApproach.kt#L31)
- `val couplerGapMeters: Double` · [37](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/CouplingApproach.kt#L37)
- `val headTraversal: List<RailTraversalSegmentSnapshot>` · [42](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/CouplingApproach.kt#L42)
- `val protectedTraversal: List<RailTraversalSegmentSnapshot>` · Complete captured approaching body, selected bridge and oriented stationary body. · [44](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/CouplingApproach.kt#L44)
- `val distanceToContactMeters: Double` · [45](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/CouplingApproach.kt#L45)

### CouplingApproachRequest

模块外直接引用。SimpleATO。[SimpleATO/TimetableDispatcher](../../../../../SimpleATO/src/main/kotlin/work/art1st/javarailways/simpleato/timetable/TimetableDispatcher.kt#L95)

- `data class CouplingApproachRequest( val approachingTrainId: String, val approachingEnd: TrainEndSide, val stationaryTrainId: String, val stationaryEnd: TrainEndSide )` · Exact stable ends for a bounded, collision-driven approach in one runtime world. · [6](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/CouplingApproach.kt#L6)
- `constructor( val approachingTrainId: String, val approachingEnd: TrainEndSide, val stationaryTrainId: String, val stationaryEnd: TrainEndSide )` · [6](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/CouplingApproach.kt#L6)
- `val approachingTrainId: String` · [7](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/CouplingApproach.kt#L7)
- `val approachingEnd: TrainEndSide` · [8](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/CouplingApproach.kt#L8)
- `val stationaryTrainId: String` · [9](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/CouplingApproach.kt#L9)
- `val stationaryEnd: TrainEndSide` · [10](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/CouplingApproach.kt#L10)

### CouplingContactCompletion

成员或嵌套类型的静态引用。Basic。[Basic/PreparedFormationAdmission](../../../../../Basic/src/main/java/work/art1st/javarailways/basic/infrastructure/admission/PreparedFormationAdmission.kt#L430)

- `sealed interface CouplingContactCompletion` · Owner-side outcome for an already admitted pair of physically touching, stopped couplers. · [59](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/CouplingApproach.kt#L59)
- `data class Completed(val train: Train) : CouplingContactCompletion` · Actual surviving live train after the ordinary guarded structural transaction publishes. · [61](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/CouplingApproach.kt#L61)
- `Completed · constructor(val train: Train)` · [61](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/CouplingApproach.kt#L61)
- `Completed · val train: Train` · [61](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/CouplingApproach.kt#L61)
- `data object NotInContact : CouplingContactCompletion` · Both valid participants remain apart; no movement, structural event or publication occurs. · [63](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/CouplingApproach.kt#L63)
- `data class Rejected(val reason: String) : CouplingContactCompletion` · Invalid/stale participants or a normal structural veto; no permission is invented. · [65](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/CouplingApproach.kt#L65)
- `Rejected · constructor(val reason: String)` · [65](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/CouplingApproach.kt#L65)
- `Rejected · val reason: String` · [65](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/CouplingApproach.kt#L65)

### FormationMovementHold

模块外直接引用。Basic、SimpleATO。[Basic/FormationOutputAdmission](../../../../../Basic/src/main/java/work/art1st/javarailways/basic/infrastructure/admission/FormationOutputAdmission.kt#L8) · [SimpleATO/SimpleATOWorldData](../../../../../SimpleATO/src/main/kotlin/work/art1st/javarailways/simpleato/SimpleATOWorldData.kt#L6)

- `class FormationMovementHold internal constructor( val trainId: String, internal val source: Train )` · 第一方候选 · 精确编组输出的运动保持 · [12](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/FormationMovementHold.kt#L12)
- `val trainId: String` · [13](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/FormationMovementHold.kt#L13)

### FormationMovementHoldRestoration

模块外直接引用。SimpleATO。[SimpleATO/SimpleATOWorldData](../../../../../SimpleATO/src/main/kotlin/work/art1st/javarailways/simpleato/SimpleATOWorldData.kt#L7)

- `sealed interface FormationMovementHoldRestoration` · [17](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/FormationMovementHold.kt#L17)
- `data class Accepted(val hold: FormationMovementHold) : FormationMovementHoldRestoration` · [18](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/FormationMovementHold.kt#L18)
- `Accepted · constructor(val hold: FormationMovementHold)` · [18](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/FormationMovementHold.kt#L18)
- `Accepted · val hold: FormationMovementHold` · [18](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/FormationMovementHold.kt#L18)
- `data class Rejected(val reason: String) : FormationMovementHoldRestoration` · [19](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/FormationMovementHold.kt#L19)
- `Rejected · constructor(val reason: String)` · [19](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/FormationMovementHold.kt#L19)
- `Rejected · val reason: String` · [19](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/FormationMovementHold.kt#L19)

### RailTraversalSegmentSnapshot

模块外直接引用。Basic、SimpleATO。[Basic/RailGradeBounds](../../../../../Basic/src/main/java/work/art1st/javarailways/basic/api/ato/RailGradeBounds.kt#L5) · [SimpleATO/EntryClearance](../../../../../SimpleATO/src/main/kotlin/work/art1st/javarailways/simpleato/inspection/EntryClearance.kt#L3)

- `data class RailTraversalSegmentSnapshot( val railId: UUID, val facing: ViewDirection, val startArcLengthInAbMeters: Double, val endArcLengthInAbMeters: Double )` · One directed, ordered rail segment in an immutable train path. · [59](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/TrainFrameSnapshot.kt#L59)
- `constructor( val railId: UUID, val facing: ViewDirection, val startArcLengthInAbMeters: Double, val endArcLengthInAbMeters: Double )` · [59](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/TrainFrameSnapshot.kt#L59)
- `val railId: UUID` · stable identity of the traversed rail · [60](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/TrainFrameSnapshot.kt#L60)
- `val facing: ViewDirection` · local direction followed on that rail occurrence · [61](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/TrainFrameSnapshot.kt#L61)
- `val startArcLengthInAbMeters: Double` · traversal start in canonical AB metres · [62](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/TrainFrameSnapshot.kt#L62)
- `val endArcLengthInAbMeters: Double` · traversal end in canonical AB metres · [63](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/TrainFrameSnapshot.kt#L63)

### Seat

当前扫描未找到模块外直接引用。

- `interface Seat` · 座位接口。 · [9](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/Seat.kt#L9)
- `val car: Car` · [10](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/Seat.kt#L10)
- `val seatIndex: Int` · 车厢内的座位编号，从 0 开始 · [12](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/Seat.kt#L12)
- `val position: Vector3dc` · 座位所在位置（世界坐标） · [14](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/Seat.kt#L14)
- `val direction: Vector3dc` · 座位朝向（乘客面朝方向） · [16](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/Seat.kt#L16)

### SweptRailSpanSnapshot

模块外直接引用。Basic。[Basic/RailwayObservation](../../../../../Basic/src/main/java/work/art1st/javarailways/basic/api/observation/RailwayObservation.kt#L9)

- `data class SweptRailSpanSnapshot( val railId: UUID, val minArcAB: Double, val maxArcAB: Double )` · Value-only copy of one occupied interval in canonical rail AB coordinates. · [33](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/TrainFrameSnapshot.kt#L33)
- `constructor( val railId: UUID, val minArcAB: Double, val maxArcAB: Double )` · [33](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/TrainFrameSnapshot.kt#L33)
- `val railId: UUID` · [34](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/TrainFrameSnapshot.kt#L34)
- `val minArcAB: Double` · [35](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/TrainFrameSnapshot.kt#L35)
- `val maxArcAB: Double` · [36](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/TrainFrameSnapshot.kt#L36)

### Train

模块外直接引用。Basic、BukkitPlugin、SimpleATO。[Basic/NativeBodySpeedLimits](../../../../../Basic/src/main/java/work/art1st/javarailways/basic/api/ato/NativeBodySpeedLimits.kt#L5) · [BukkitPlugin/CarBehaviorTargets](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/behavior/CarBehaviorTargets.kt#L5) · [SimpleATO/SimpleATOWorldData](../../../../../SimpleATO/src/main/kotlin/work/art1st/javarailways/simpleato/SimpleATOWorldData.kt#L38)

继承的 Core 公共成员。[WorldElement](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/WorldElement.kt#L3)（`world`） · [Destroyable](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/Destroyable.kt#L6)（`destroy`） · [Synchronizable](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/tick/Synchronizable.kt#L3)（`commit`） · [Extendable](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/plugin/Extendable.kt#L6)（`forEachExtensionData`, `getExtensionDataOrNull`, `registerExtensionData`, `requireExtensionData`）

- `interface Train : WorldElement, Destroyable, Synchronizable, Extendable<TrainExtension>` · Ordered set of rigid cars moving along connected rails. · [21](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/Train.kt#L21)
- `val id: String` · 公开 · 稳定列车标识 · [23](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/Train.kt#L23)
- `val name: String` · 公开 · 世界内的列车名称 · [26](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/Train.kt#L26)
- `val cars: List<Car>` · 公开候选 · 固定编组顺序，实时对象可达能力待审 · [29](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/Train.kt#L29)
- `val composition: TrainComposition` · 公开候选 · 读取编组事实，复核与帧一致性 · [32](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/Train.kt#L32)
- `val isReversed: Boolean` · Whether the operating direction is opposite to the stable \[cars\] order. · [36](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/Train.kt#L36)
- `val operatingCars: List<Car>` · 公开候选 · 运营头尾顺序，跨线程使用帧 · [39](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/Train.kt#L39)
- `val controller: TrainController?` · 公开候选 · 当前绑定的实时身份 · [49](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/Train.kt#L49)
- `fun setController(value: TrainController?)` · 公开 · 帧间更换，简化文档的内部顺序承诺 · 调用 [SimpleATO/TimetableDispatcher](../../../../../SimpleATO/src/main/kotlin/work/art1st/javarailways/simpleato/timetable/TimetableDispatcher.kt#L822) · [72](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/Train.kt#L72)
- `val isDerailed: Boolean` · Whether physics has marked the train as derailed. · [75](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/Train.kt#L75)
- `val derailReason: String?` · First immutable reason that caused derailment, when available. · [78](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/Train.kt#L78)
- `val length: Int` · Number of cars. · [81](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/Train.kt#L81)
- `val physicsSnapshot: TrainFrameSnapshot?` · 公开 · 读取世界发布内该列车的记录 · 调用 [SimpleATO/TimetableInitialPositioner](../../../../../SimpleATO/src/main/kotlin/work/art1st/javarailways/simpleato/timetable/TimetableInitialPositioner.kt#L124) · [88](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/Train.kt#L88)
- `fun canTeleport(target: RailPositionSnapshot): Boolean` · 公开 · 停帧内查询整车几何可行性 · [99](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/Train.kt#L99)
- `fun occupiedIntervalsAt(target: RailPositionSnapshot): List<RailInterval>` · 公开 · 批量摆位预测最终占用 · 调用 [SimpleATO/TimetableInitialPositioner](../../../../../SimpleATO/src/main/kotlin/work/art1st/javarailways/simpleato/timetable/TimetableInitialPositioner.kt#L135) · [109](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/Train.kt#L109)
- `fun teleport(target: RailPositionSnapshot)` · 公开 · 停帧内执行整车摆位 · 调用 [SimpleATO/TimetableInitialPositioner](../../../../../SimpleATO/src/main/kotlin/work/art1st/javarailways/simpleato/timetable/TimetableInitialPositioner.kt#L160) · [122](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/Train.kt#L122)
- `fun moveTrainForward(deltaS: Double)` · 待决 · 普通插件是否需要直接位移；Core 固定传入零速度 · 调用 [Core/TrainController](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/control/TrainController.kt#L165) · [125](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/Train.kt#L125)
- `@MainThread fun reverse()` · 公开候选 · 帧间交换运营头尾 · 调用 [SimpleATO/TimetableDispatcher](../../../../../SimpleATO/src/main/kotlin/work/art1st/javarailways/simpleato/timetable/TimetableDispatcher.kt#L2894) · [134](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/Train.kt#L134)
- `@ApiStatus.Experimental fun splitBefore(carId: String, newId: String): Future<Train>` · 实验 · 沿既有异步解编入口审查 · 调用 [SimpleATO/FixedFormationOperation](../../../../../SimpleATO/src/main/kotlin/work/art1st/javarailways/simpleato/timetable/FixedFormationOperation.kt#L63) · [150](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/Train.kt#L150)
- `@MainThread fun derail(reason: String)` · 待决 · 插件主动脱轨权限需要实际场景 · [154](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/Train.kt#L154)

### TrainComposition

模块外直接引用。BukkitPlugin。[BukkitPlugin/SimulationFormationBlueprint](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/http/SimulationFormationBlueprint.kt#L4)

- `@ConsistentCopyVisibility data class TrainComposition private constructor(val units: List<TrainUnitComposition>)` · Immutable partition of the stable physical car order; whole-unit reversal retains its identity. · [26](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/TrainComposition.kt#L26)
- `val units: List<TrainUnitComposition>` · [26](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/TrainComposition.kt#L26)
- `fun unitsFor(physicalCarIds: List<String>): List<TrainUnitComposition>` · Returns only complete units, ordered as they occur in the supplied physical formation. · [28](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/TrainComposition.kt#L28)
- `fun splitAt(physicalCarIds: List<String>, index: Int, separatedTrainId: String): TrainCompositionSplit` · Prepares both partitions, retaining complete unit identities and canonical fragment order. · [56](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/TrainComposition.kt#L56)
- `companion object` · [82](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/TrainComposition.kt#L82)
- `fun single(carIds: List<String>, unitId: String): TrainComposition` · [83](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/TrainComposition.kt#L83)
- `fun create(units: Collection<TrainUnitComposition>, physicalCarIds: List<String>): TrainComposition` · [86](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/TrainComposition.kt#L86)

### TrainCompositionSplit

当前扫描未找到模块外直接引用。

- `data class TrainCompositionSplit(val retained: TrainComposition, val separated: TrainComposition)` · [102](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/TrainComposition.kt#L102)
- `constructor(val retained: TrainComposition, val separated: TrainComposition)` · [102](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/TrainComposition.kt#L102)
- `val retained: TrainComposition` · [102](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/TrainComposition.kt#L102)
- `val separated: TrainComposition` · [102](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/TrainComposition.kt#L102)

### TrainEndRailObject

模块外直接引用。Basic、SimpleATO。[Basic/SelectedTrackAhead](../../../../../Basic/src/main/java/work/art1st/javarailways/basic/api/ato/SelectedTrackAhead.kt#L14) · [SimpleATO/SimpleATO](../../../../../SimpleATO/src/main/kotlin/work/art1st/javarailways/simpleato/controller/SimpleATO.kt#L66)

继承的 Core 公共成员。[RailObject](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/RailObject.kt#L4)（`lifecycleState`, `location`, `ref`）

- `interface TrainEndRailObject : RailObject` · Live train-end identity for first-party physical observation consumers. · [18](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/TrainEndRailObject.kt#L18)
- `val trainOrNull: Train?` · Live owning train, or null after REMOVED; each access reads the current lifecycle. · [20](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/TrainEndRailObject.kt#L20)
- `val isHead: Boolean` · Whether this is the travel-direction HEAD rather than TAIL, not the persistent physical A/B side. · [22](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/TrainEndRailObject.kt#L22)

### TrainEndSide

模块外直接引用。Basic、SimpleATO。[Basic/PreparedFormationAdmission](../../../../../Basic/src/main/java/work/art1st/javarailways/basic/infrastructure/admission/PreparedFormationAdmission.kt#L22) · [SimpleATO/ManualProtectionFrame](../../../../../SimpleATO/src/main/kotlin/work/art1st/javarailways/simpleato/control/ManualProtectionFrame.kt#L12)

- `@ApiStatus.Experimental enum class TrainEndSide` · 实验 · [12](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/TrainEndSide.kt#L12)
- `A` · 直接引用 SimpleATO。[SimpleATO/SimpleATO](../../../../../SimpleATO/src/main/kotlin/work/art1st/javarailways/simpleato/controller/SimpleATO.kt#L997) · [12](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/TrainEndSide.kt#L12)
- `B` · [12](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/TrainEndSide.kt#L12)

### TrainExtension

模块外直接引用。BukkitPlugin。[BukkitPlugin/SimulationTrainExtension](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/extension/train/SimulationTrainExtension.kt#L6)

继承的 Core 公共成员。[Extension](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/plugin/Extension.kt#L8)（`initialize`, `save`）

- `interface TrainExtension : Extension<Train>` · [6](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/TrainExtension.kt#L6)
- `@ApiStatus.Experimental fun splitBefore(carId: String, newId: String): TrainExtension` · 实验 · [23](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/TrainExtension.kt#L23)
- `@ApiStatus.Experimental fun prepareLink(masterTrain: Train, removedTrain: Train, counterpart: TrainExtension?): TrainExtension` · 实验 · [38](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/TrainExtension.kt#L38)

### TrainFrameSnapshot

模块外直接引用。Basic、BukkitPlugin、SimpleATO。[Basic/NativeBodySpeedLimits](../../../../../Basic/src/main/java/work/art1st/javarailways/basic/api/ato/NativeBodySpeedLimits.kt#L6) · [BukkitPlugin/AbnormalTrainMarker](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/debug/AbnormalTrainMarker.kt#L12) · [SimpleATO/AbstractATO](../../../../../SimpleATO/src/main/kotlin/work/art1st/javarailways/simpleato/api/ato/AbstractATO.kt#L23)

- `@ConsistentCopyVisibility data class TrainFrameSnapshot private constructor( val trainId: String, val trainName: String, /** Per-train monotonic publication revision used for stale-frame rejection. */ val revision: Long, /** Physics epoch that produced this state, or zero for the initial frame. */ val physicsEpoch: Long, val speedMetersPerSecond: Double, val derailed: Boolean, val reversed: Boolean, val cars: List<CarFrameSnapshot>, val head: RailPositionSnapshot, val tail: RailPositionSnapshot, val occupiedIntervals: List<RailInterval>, val bodyTraversal: List<RailTraversalSegmentSnapshot>, val sweptSpans: List<SweptRailSpanSnapshot>, val headTraversal: List<RailTraversalSegmentSnapshot>, val tailTraversal: List<RailTraversalSegmentSnapshot>, val derailReason: String? = null, val composition: TrainComposition )` · Complete value-only state of one train for a physics epoch. · [103](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/TrainFrameSnapshot.kt#L103)
- `val trainId: String` · [104](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/TrainFrameSnapshot.kt#L104)
- `val trainName: String` · [105](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/TrainFrameSnapshot.kt#L105)
- `val revision: Long` · [107](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/TrainFrameSnapshot.kt#L107)
- `val physicsEpoch: Long` · [109](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/TrainFrameSnapshot.kt#L109)
- `val speedMetersPerSecond: Double` · [110](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/TrainFrameSnapshot.kt#L110)
- `val derailed: Boolean` · [111](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/TrainFrameSnapshot.kt#L111)
- `val reversed: Boolean` · [112](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/TrainFrameSnapshot.kt#L112)
- `val cars: List<CarFrameSnapshot>` · [113](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/TrainFrameSnapshot.kt#L113)
- `val head: RailPositionSnapshot` · [114](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/TrainFrameSnapshot.kt#L114)
- `val tail: RailPositionSnapshot` · [115](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/TrainFrameSnapshot.kt#L115)
- `val occupiedIntervals: List<RailInterval>` · conservative train placement on each rail at epoch end · [116](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/TrainFrameSnapshot.kt#L116)
- `val bodyTraversal: List<RailTraversalSegmentSnapshot>` · ordered epoch-end placement from the conservative tail to the head · [117](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/TrainFrameSnapshot.kt#L117)
- `val sweptSpans: List<SweptRailSpanSnapshot>` · [118](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/TrainFrameSnapshot.kt#L118)
- `val headTraversal: List<RailTraversalSegmentSnapshot>` · [119](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/TrainFrameSnapshot.kt#L119)
- `val tailTraversal: List<RailTraversalSegmentSnapshot>` · [120](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/TrainFrameSnapshot.kt#L120)
- `val derailReason: String?` · [121](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/TrainFrameSnapshot.kt#L121)
- `val composition: TrainComposition` · [122](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/TrainFrameSnapshot.kt#L122)
- `companion object` · [134](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/TrainFrameSnapshot.kt#L134)
- `fun create( trainId: String, trainName: String, revision: Long, physicsEpoch: Long, speedMetersPerSecond: Double, derailed: Boolean, reversed: Boolean, cars: Collection<CarFrameSnapshot>, head: RailPositionSnapshot, tail: RailPositionSnapshot, occupiedIntervals: Collection<RailInterval>, bodyTraversal: Collection<RailTraversalSegmentSnapshot>, sweptSpans: Collection<SweptRailSpanSnapshot>, headTraversal: Collection<RailTraversalSegmentSnapshot>, tailTraversal: Collection<RailTraversalSegmentSnapshot>, derailReason: String? = null, composition: TrainComposition = if (cars.isEmpty()) TrainComposition.create(emptyList(), emptyList()) else TrainComposition.single(cars.map { it.carId }, trainId) ): TrainFrameSnapshot` · [135](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/TrainFrameSnapshot.kt#L135)

### TrainUnitComposition

模块外直接引用。BukkitPlugin。[BukkitPlugin/SimulationFormationBlueprint](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/http/SimulationFormationBlueprint.kt#L5)

- `@ConsistentCopyVisibility data class TrainUnitComposition private constructor(val unitId: String, val carIds: List<String>)` · One permanent unit's canonical car order, independent of the current train's operating end. · [5](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/TrainComposition.kt#L5)
- `val unitId: String` · [5](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/TrainComposition.kt#L5)
- `val carIds: List<String>` · [5](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/TrainComposition.kt#L5)
- `constructor(unitId: String, carIds: Collection<String>)` · [6](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/TrainComposition.kt#L6)
- `fun isReversedIn(physicalCarIds: List<String>): Boolean` · [15](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/TrainComposition.kt#L15)
