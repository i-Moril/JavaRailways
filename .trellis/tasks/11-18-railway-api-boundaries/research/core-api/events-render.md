# Core API · 事件与渲染

- **已确认的时序。** 世界 Pre/Post 回调在协调线程。单车 Pre/Post 回调在各车 worker，并行执行。单车 Post 的参数是本轮候选，世界 Post 提供成功提交的帧。
- **待审。** 事件订阅、事件发出和改变事件结果是不同能力。核对各事件的发布者与正常插件能修改的字段。渲染快照读者与平台提交、构建数据的宿主职责也需要逐项核对。

[总目录](../core-api-inventory.md) · [首轮调用链审查](../core-api-review.md)

## api.event

### CollisionEvent

模块外直接引用。Basic。[Basic/PreparedFormationAdmission](../../../../../Basic/src/main/java/work/art1st/javarailways/basic/infrastructure/admission/PreparedFormationAdmission.kt#L105)

继承的 Core 公共成员。[WorldEvent](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/WorldEvent.kt#L6)（`world`）

- `@AsyncEventApi class CollisionEvent( val epoch: Long, override val world: World, val trainAId: String, val trainBId: String, val relativeSpeed: Double ) : PhysicsRailEvent, WorldEvent` · Synchronous physics decision for a detected collision; the outcome is applied next epoch. · [26](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/CollisionEvent.kt#L26)
- `constructor( val epoch: Long, override val world: World, val trainAId: String, val trainBId: String, val relativeSpeed: Double )` · [26](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/CollisionEvent.kt#L26)
- `val epoch: Long` · physics epoch in which the collision was detected · [27](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/CollisionEvent.kt#L27)
- `override val world: World` · exact runtime world containing both participants · [28](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/CollisionEvent.kt#L28)
- `val trainAId: String` · stable ID of the first collision participant · [29](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/CollisionEvent.kt#L29)
- `val trainBId: String` · stable ID of the second collision participant · [30](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/CollisionEvent.kt#L30)
- `val relativeSpeed: Double` · magnitude of the participants' relative velocity in metres per second · [31](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/CollisionEvent.kt#L31)
- `val resolution: CollisionResolution` · Requested outcome; defaults to derailment until a listener requests linking. · [36](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/CollisionEvent.kt#L36)
- `@ApiStatus.Experimental fun requestLink()` · 实验 · [44](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/CollisionEvent.kt#L44)

### CollisionResolution

当前扫描未找到模块外直接引用。

- `enum class CollisionResolution` · Default collision outcome. · [9](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/CollisionEvent.kt#L9)
- `DERAIL` · [10](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/CollisionEvent.kt#L10)
- `LINK` · [11](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/CollisionEvent.kt#L11)

### DerailEvent

模块外直接引用。BukkitPlugin。[BukkitPlugin/TrainDebugEventListener](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/debug/TrainDebugEventListener.kt#L5)

继承的 Core 公共成员。[TrainEvent](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/TrainEvent.kt#L7)（`train`, `world`） · [WorldEvent](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/WorldEvent.kt#L6)（`world`）

- `class DerailEvent( override val train: Train, val msg: String ) : MainThreadTrainEvent` · Synchronous derailment notification owned by the simulation/main context. · [5](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/DerailEvent.kt#L5)
- `constructor( override val train: Train, val msg: String )` · [5](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/DerailEvent.kt#L5)
- `override val train: Train` · [6](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/DerailEvent.kt#L6)
- `val msg: String` · [7](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/DerailEvent.kt#L7)

### Event

当前扫描未找到模块外直接引用。

- `interface Event` · Marker for events dispatched by a typed JavaRailways event bus. · [10](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/Event.kt#L10)

### MainThreadRailEvent

当前扫描未找到模块外直接引用。

- `interface MainThreadRailEvent : Event` · Event that may only be published synchronously on the platform main thread. · [13](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/Event.kt#L13)

### MainThreadTrainEvent

当前扫描未找到模块外直接引用。

继承的 Core 公共成员。[TrainEvent](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/TrainEvent.kt#L7)（`train`, `world`） · [WorldEvent](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/WorldEvent.kt#L6)（`world`）

- `interface MainThreadTrainEvent : TrainEvent, MainThreadRailEvent` · Train event published on the platform main thread. · [15](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/TrainEvent.kt#L15)

### PassSignalEvent

当前扫描未找到模块外直接引用。

继承的 Core 公共成员。[TrainEvent](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/TrainEvent.kt#L7)（`train`, `world`） · [WorldEvent](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/WorldEvent.kt#L6)（`world`）

- `@AsyncEventApi class PassSignalEvent( override val train: Train, val signal: Signal ) : PhysicsTrainEvent` · [8](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/PassSignalEvent.kt#L8)
- `constructor( override val train: Train, val signal: Signal )` · [8](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/PassSignalEvent.kt#L8)
- `override val train: Train` · [9](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/PassSignalEvent.kt#L9)
- `val signal: Signal` · [10](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/PassSignalEvent.kt#L10)

### PhysicsRailEvent

当前扫描未找到模块外直接引用。

- `interface PhysicsRailEvent : Event` · Event published synchronously in a JavaRailways physics coordinator or worker context. · [16](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/Event.kt#L16)

### PhysicsTrainEvent

当前扫描未找到模块外直接引用。

继承的 Core 公共成员。[TrainEvent](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/TrainEvent.kt#L7)（`train`, `world`） · [WorldEvent](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/WorldEvent.kt#L6)（`world`）

- `interface PhysicsTrainEvent : TrainEvent, PhysicsRailEvent` · Train event published synchronously in a physics coordinator or worker context. · [18](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/TrainEvent.kt#L18)

### PostTickEvent

当前扫描未找到模块外直接引用。

继承的 Core 公共成员。[WorldEvent](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/WorldEvent.kt#L6)（`world`）

- `@AsyncEventApi class PostTickEvent( override val world: World, val epoch: Long, val deltaMillis: Double, val frame: RailwayWorldFrameSnapshot ) : PhysicsRailEvent, WorldEvent` · 公开 · 成功世界发布后的完整帧 · [18](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/PostTickEvent.kt#L18)
- `constructor( override val world: World, val epoch: Long, val deltaMillis: Double, val frame: RailwayWorldFrameSnapshot )` · [18](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/PostTickEvent.kt#L18)
- `override val world: World` · exact runtime world that committed this epoch; not a cross-thread state snapshot · [19](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/PostTickEvent.kt#L19)
- `val epoch: Long` · successfully committed physics epoch · [20](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/PostTickEvent.kt#L20)
- `val deltaMillis: Double` · actual controller delta in milliseconds, after wall-clock clamping · [21](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/PostTickEvent.kt#L21)
- `val frame: RailwayWorldFrameSnapshot` · immutable complete result of this epoch, retained even if the world advances · [22](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/PostTickEvent.kt#L22)

### PreTickEvent

当前扫描未找到模块外直接引用。

继承的 Core 公共成员。[WorldEvent](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/WorldEvent.kt#L6)（`world`）

- `@AsyncEventApi class PreTickEvent( override val world: World, val epoch: Long, val deltaMillis: Double ) : PhysicsRailEvent, WorldEvent` · Synchronous coordinator notification before an epoch applies decisions or computes physics. · [15](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/PreTickEvent.kt#L15)
- `constructor( override val world: World, val epoch: Long, val deltaMillis: Double )` · [15](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/PreTickEvent.kt#L15)
- `override val world: World` · exact runtime world executing this epoch · [16](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/PreTickEvent.kt#L16)
- `val epoch: Long` · physics epoch that is beginning computation · [17](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/PreTickEvent.kt#L17)
- `val deltaMillis: Double` · actual controller delta in milliseconds, after wall-clock clamping · [18](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/PreTickEvent.kt#L18)

### RenderableEvent

当前扫描未找到模块外直接引用。

- `interface RenderableEvent : MainThreadRailEvent` · Main-thread event concerning a platform renderable. · [6](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/RenderableEvent.kt#L6)
- `val renderable: Renderable` · [7](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/RenderableEvent.kt#L7)

### TrainEvent

当前扫描未找到模块外直接引用。

继承的 Core 公共成员。[WorldEvent](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/WorldEvent.kt#L6)（`world`）

- `interface TrainEvent : WorldEvent` · Event whose World source is the participating train's runtime world. · [7](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/TrainEvent.kt#L7)
- `val train: Train` · Participating live train; access remains subject to the event's thread contract. · [9](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/TrainEvent.kt#L9)
- `override val world: World` · Exact runtime world containing \[train\]. · [11](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/TrainEvent.kt#L11)

### TrainLinkEvent

模块外直接引用。Basic。[Basic/PreparedFormationAdmission](../../../../../Basic/src/main/java/work/art1st/javarailways/basic/infrastructure/admission/PreparedFormationAdmission.kt#L5)

继承的 Core 公共成员。[WorldEvent](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/WorldEvent.kt#L6)（`world`）

- `@ApiStatus.Experimental class TrainLinkEvent internal constructor( val firstTrain: Train, val secondTrain: Train, val firstEnd: TrainEndSide, val secondEnd: TrainEndSide, val firstSpeedBeforeCollision: Double, val secondSpeedBeforeCollision: Double, /** Host-solved head placement at the exact recorded contact, before any structure mutation. */ val firstContactHead: work.art1st.javarailways.core.api.physics.rail.RailPositionSnapshot, val secondContactHead: work.art1st.javarailways.core.api.physics.rail.RailPositionSnapshot, private val defaultMaster: Train ) : MainThreadRailEvent, WorldEvent` · 实验 · [34](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/TrainLinkEvent.kt#L34)
- `val firstTrain: Train` · first collision participant, in event order · [35](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/TrainLinkEvent.kt#L35)
- `val secondTrain: Train` · second collision participant, in event order · [36](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/TrainLinkEvent.kt#L36)
- `val firstEnd: TrainEndSide` · stable consist end of \[firstTrain\] at contact · [37](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/TrainLinkEvent.kt#L37)
- `val secondEnd: TrainEndSide` · stable consist end of \[secondTrain\] at contact · [38](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/TrainLinkEvent.kt#L38)
- `val firstSpeedBeforeCollision: Double` · first participant's nonnegative speed magnitude in m/s before collision handling · [39](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/TrainLinkEvent.kt#L39)
- `val secondSpeedBeforeCollision: Double` · second participant's nonnegative speed magnitude in m/s before collision handling · [40](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/TrainLinkEvent.kt#L40)
- `val firstContactHead: work.art1st.javarailways.core.api.physics.rail.RailPositionSnapshot` · [42](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/TrainLinkEvent.kt#L42)
- `val secondContactHead: work.art1st.javarailways.core.api.physics.rail.RailPositionSnapshot` · [43](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/TrainLinkEvent.kt#L43)
- `override val world: World` · [46](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/TrainLinkEvent.kt#L46)
- `val firstCarIds: List<String>` · [47](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/TrainLinkEvent.kt#L47)
- `val secondCarIds: List<String>` · [48](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/TrainLinkEvent.kt#L48)
- `val firstReversed: Boolean` · [49](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/TrainLinkEvent.kt#L49)
- `val secondReversed: Boolean` · [50](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/TrainLinkEvent.kt#L50)
- `val masterTrain: Train` · [51](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/TrainLinkEvent.kt#L51)
- `val resultReversed: Boolean` · [52](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/TrainLinkEvent.kt#L52)
- `var rejectionReason: String? private set` · [53](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/TrainLinkEvent.kt#L53)
- `val isRejected: Boolean` · [55](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/TrainLinkEvent.kt#L55)
- `var holdResultMovement: Boolean private set` · Whether the resulting survivor must remain fenced until operational reconciliation. · [57](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/TrainLinkEvent.kt#L57)
- `fun reject(reason: String)` · Irrevocably veto this attempt; subsequent listeners cannot clear the first reason. · [65](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/TrainLinkEvent.kt#L65)
- `fun requestMasterTrain(train: Train)` · Select one of the two exact source instances to retain identity and controller. · [72](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/TrainLinkEvent.kt#L72)
- `fun requestDirection(reversed: Boolean)` · Select operation direction relative to the result's stable order, rooted in its master. · [80](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/TrainLinkEvent.kt#L80)
- `fun requestMovementHold()` · Requests a separate Core output fence; it cannot be cleared by another decision listener. · [87](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/TrainLinkEvent.kt#L87)

### TrainLinkSuccessEvent

模块外直接引用。Basic。[Basic/PreparedFormationAdmission](../../../../../Basic/src/main/java/work/art1st/javarailways/basic/infrastructure/admission/PreparedFormationAdmission.kt#L6)

继承的 Core 公共成员。[TrainEvent](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/TrainEvent.kt#L7)（`train`, `world`） · [WorldEvent](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/WorldEvent.kt#L6)（`world`）

- `@ApiStatus.Experimental class TrainLinkSuccessEvent internal constructor( override val train: Train, val removedTrain: Train, val firstTrain: Train, val secondTrain: Train, val firstEnd: TrainEndSide, val secondEnd: TrainEndSide, firstCarIds: Collection<String>, secondCarIds: Collection<String>, val firstReversed: Boolean, val secondReversed: Boolean, /** Present only when the decision requested an atomic output movement fence. */ val movementHold: work.art1st.javarailways.core.api.physics.train.FormationMovementHold? = null ) : MainThreadTrainEvent` · 实验 · [27](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/TrainLinkSuccessEvent.kt#L27)
- `override val train: Train` · live surviving consist after the complete link commit · [28](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/TrainLinkSuccessEvent.kt#L28)
- `val removedTrain: Train` · retired source consist; it must no longer be operated · [29](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/TrainLinkSuccessEvent.kt#L29)
- `val firstTrain: Train` · first source instance from the decision event · [30](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/TrainLinkSuccessEvent.kt#L30)
- `val secondTrain: Train` · second source instance from the decision event · [31](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/TrainLinkSuccessEvent.kt#L31)
- `val firstEnd: TrainEndSide` · stable consist end of the first source at contact · [32](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/TrainLinkSuccessEvent.kt#L32)
- `val secondEnd: TrainEndSide` · stable consist end of the second source at contact · [33](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/TrainLinkSuccessEvent.kt#L33)
- `val firstReversed: Boolean` · first source's operation-direction flag before linking · [36](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/TrainLinkSuccessEvent.kt#L36)
- `val secondReversed: Boolean` · second source's operation-direction flag before linking · [37](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/TrainLinkSuccessEvent.kt#L37)
- `val movementHold: work.art1st.javarailways.core.api.physics.train.FormationMovementHold?` · [39](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/TrainLinkSuccessEvent.kt#L39)
- `val firstCarIds: List<String>` · [41](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/TrainLinkSuccessEvent.kt#L41)
- `val secondCarIds: List<String>` · [42](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/TrainLinkSuccessEvent.kt#L42)

### TrainPostTickEvent

当前扫描未找到模块外直接引用。

继承的 Core 公共成员。[TrainEvent](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/TrainEvent.kt#L7)（`train`, `world`） · [WorldEvent](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/WorldEvent.kt#L6)（`world`）

- `@AsyncEventApi class TrainPostTickEvent( override val train: Train, val epoch: Long, val deltaMillis: Double, val frame: TrainFrameSnapshot ) : PhysicsTrainEvent` · 公开 · 该车 worker 在本轮计算结束时发出 · [22](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/TrainPostTickEvent.kt#L22)
- `constructor( override val train: Train, val epoch: Long, val deltaMillis: Double, val frame: TrainFrameSnapshot )` · [22](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/TrainPostTickEvent.kt#L22)
- `override val train: Train` · train whose result was computed · [23](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/TrainPostTickEvent.kt#L23)
- `val epoch: Long` · physics epoch being computed · [24](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/TrainPostTickEvent.kt#L24)
- `val deltaMillis: Double` · actual physics delta in milliseconds, after wall-clock clamping · [25](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/TrainPostTickEvent.kt#L25)
- `val frame: TrainFrameSnapshot` · immutable result including \[TrainFrameSnapshot.headTraversal\] and \[TrainFrameSnapshot.tailTraversal\] · [26](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/TrainPostTickEvent.kt#L26)

### TrainPreTickEvent

当前扫描未找到模块外直接引用。

继承的 Core 公共成员。[TrainEvent](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/TrainEvent.kt#L7)（`train`, `world`） · [WorldEvent](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/WorldEvent.kt#L6)（`world`）

- `@AsyncEventApi class TrainPreTickEvent( override val train: Train, val epoch: Long, val deltaMillis: Double ) : PhysicsTrainEvent` · 公开 · 该车 worker 在开始物理工作前发出 · [18](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/TrainPreTickEvent.kt#L18)
- `constructor( override val train: Train, val epoch: Long, val deltaMillis: Double )` · [18](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/TrainPreTickEvent.kt#L18)
- `override val train: Train` · train assigned to this worker for the epoch · [19](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/TrainPreTickEvent.kt#L19)
- `val epoch: Long` · physics epoch being computed · [20](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/TrainPreTickEvent.kt#L20)
- `val deltaMillis: Double` · actual physics delta in milliseconds, after wall-clock clamping · [21](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/TrainPreTickEvent.kt#L21)

### TrainSplitEvent

模块外直接引用。Basic。[Basic/PreparedFormationAdmission](../../../../../Basic/src/main/java/work/art1st/javarailways/basic/infrastructure/admission/PreparedFormationAdmission.kt#L7)

继承的 Core 公共成员。[TrainEvent](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/TrainEvent.kt#L7)（`train`, `world`） · [WorldEvent](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/WorldEvent.kt#L6)（`world`）

- `@ApiStatus.Experimental class TrainSplitEvent internal constructor( override val train: Train, val carId: String, val newTrainId: String ) : MainThreadTrainEvent` · 实验 · [20](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/TrainSplitEvent.kt#L20)
- `override val train: Train` · [21](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/TrainSplitEvent.kt#L21)
- `val carId: String` · [22](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/TrainSplitEvent.kt#L22)
- `val newTrainId: String` · [23](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/TrainSplitEvent.kt#L23)
- `val originalCarIds: List<String>` · Immutable original stable storage order, not the operating head-to-tail view. · [26](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/TrainSplitEvent.kt#L26)
- `val originalReversed: Boolean` · [27](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/TrainSplitEvent.kt#L27)
- `var rejectionReason: String? private set` · [29](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/TrainSplitEvent.kt#L29)
- `val isRejected: Boolean` · [31](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/TrainSplitEvent.kt#L31)
- `val retainedReversed: Boolean` · [32](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/TrainSplitEvent.kt#L32)
- `val separatedReversed: Boolean` · [33](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/TrainSplitEvent.kt#L33)
- `var holdResultMovement: Boolean private set` · Both results remain fenced until their operational owners are ready. · [35](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/TrainSplitEvent.kt#L35)
- `fun reject(reason: String)` · Irrevocably reject this operation; the first diagnostic is retained. · [43](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/TrainSplitEvent.kt#L43)
- `fun requestRetainedDirection(reversed: Boolean)` · Select the stable prefix's operating direction, without changing its physical orientation. · [50](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/TrainSplitEvent.kt#L50)
- `fun requestSeparatedDirection(reversed: Boolean)` · Select the stable suffix's operating direction independently of the retained prefix. · [60](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/TrainSplitEvent.kt#L60)
- `fun requestMovementHold()` · Requests distinct Core output fences for both results, without mutating the source. · [70](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/TrainSplitEvent.kt#L70)

### TrainSplitSuccessEvent

模块外直接引用。Basic。[Basic/PreparedFormationAdmission](../../../../../Basic/src/main/java/work/art1st/javarailways/basic/infrastructure/admission/PreparedFormationAdmission.kt#L8)

继承的 Core 公共成员。[TrainEvent](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/TrainEvent.kt#L7)（`train`, `world`） · [WorldEvent](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/WorldEvent.kt#L6)（`world`）

- `@ApiStatus.Experimental class TrainSplitSuccessEvent internal constructor( override val train: Train, val separatedTrain: Train, val carId: String, originalCarIds: Collection<String>, val originalReversed: Boolean, val retainedMovementHold: work.art1st.javarailways.core.api.physics.train.FormationMovementHold? = null, val separatedMovementHold: work.art1st.javarailways.core.api.physics.train.FormationMovementHold? = null ) : MainThreadTrainEvent` · 实验 · [18](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/TrainSplitSuccessEvent.kt#L18)
- `override val train: Train` · [19](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/TrainSplitSuccessEvent.kt#L19)
- `val separatedTrain: Train` · [20](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/TrainSplitSuccessEvent.kt#L20)
- `val carId: String` · [21](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/TrainSplitSuccessEvent.kt#L21)
- `val originalReversed: Boolean` · [23](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/TrainSplitSuccessEvent.kt#L23)
- `val retainedMovementHold: work.art1st.javarailways.core.api.physics.train.FormationMovementHold?` · [24](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/TrainSplitSuccessEvent.kt#L24)
- `val separatedMovementHold: work.art1st.javarailways.core.api.physics.train.FormationMovementHold?` · [25](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/TrainSplitSuccessEvent.kt#L25)
- `val originalCarIds: List<String>` · [27](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/TrainSplitSuccessEvent.kt#L27)

### TrainSwitchDirectionEvent

模块外直接引用。BukkitPlugin。[BukkitPlugin/TrainReverseBehaviorListener](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/behavior/TrainReverseBehaviorListener.kt#L6)

继承的 Core 公共成员。[TrainEvent](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/TrainEvent.kt#L7)（`train`, `world`） · [WorldEvent](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/WorldEvent.kt#L6)（`world`）

- `data class TrainSwitchDirectionEvent( override val train: Train ) : MainThreadTrainEvent` · Fired when a train switches its physical running direction. · [6](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/TrainSwitchDirectionEvent.kt#L6)
- `constructor( override val train: Train )` · [6](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/TrainSwitchDirectionEvent.kt#L6)
- `override val train: Train` · [7](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/TrainSwitchDirectionEvent.kt#L7)

### WorldEvent

当前扫描未找到模块外直接引用。

- `interface WorldEvent : Event` · Event originating in one runtime world, including isolated simulation worlds. · [6](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/WorldEvent.kt#L6)
- `val world: World` · Exact originating runtime World instance; its execution mode identifies simulation events. · [8](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/WorldEvent.kt#L8)

## api.event.processor

### EventListener

模块外直接引用。Basic、BukkitPlugin。[Basic/RouteResourceAdmissionRuntime](../../../../../Basic/src/main/java/work/art1st/javarailways/basic/infrastructure/admission/RouteResourceAdmissionRuntime.kt#L281) · [BukkitPlugin/TrainReverseBehaviorListener](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/behavior/TrainReverseBehaviorListener.kt#L7)

- `interface EventListener` · Marker for an object registered with \[MainRailEventBus\] or \[PhysicsRailEventBus\]. · [26](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/processor/EventListener.kt#L26)

### EventRegistration

模块外直接引用。BukkitPlugin。[BukkitPlugin/BukkitPlugin](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/BukkitPlugin.kt#L75)

- `interface EventRegistration : AutoCloseable` · Scoped registration returned by a JavaRailways event bus. · [10](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/processor/EventRegistration.kt#L10)
- `val isClosed: Boolean` · Whether close has been requested; this is not a callback-completion barrier. · [12](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/processor/EventRegistration.kt#L12)
- `override fun close()` · [14](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/processor/EventRegistration.kt#L14)

### HandlesEvent

模块外直接引用。Basic、BukkitPlugin。[Basic/RouteResourceAdmissionRuntime](../../../../../Basic/src/main/java/work/art1st/javarailways/basic/infrastructure/admission/RouteResourceAdmissionRuntime.kt#L282) · [BukkitPlugin/TrainReverseBehaviorListener](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/behavior/TrainReverseBehaviorListener.kt#L8)

- `@Target(AnnotationTarget.FUNCTION) @Retention(AnnotationRetention.RUNTIME) annotation class HandlesEvent( /** Handler order, from [Priority.HIGHEST] to [Priority.LOWEST]. */ val priority: Priority = Priority.MEDIUM )` · Marks a member function as a typed JavaRailways event-bus handler. · [6](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/processor/EventListener.kt#L6)
- `constructor( /** Handler order, from [Priority.HIGHEST] to [Priority.LOWEST]. */ val priority: Priority = Priority.MEDIUM )` · [6](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/processor/EventListener.kt#L6)
- `val priority: Priority` · [8](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/processor/EventListener.kt#L8)

### MainRailEventBus

模块外直接引用。BukkitPlugin。[BukkitPlugin/BukkitPlugin](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/BukkitPlugin.kt#L76)

- `object MainRailEventBus` · Process-wide synchronous bus for events owned by the platform main thread. · [13](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/processor/MainRailEventBus.kt#L13)
- `fun register(listener: EventListener): EventRegistration` · 直接引用 Basic。[Basic/RouteResourceAdmissionRuntime](../../../../../Basic/src/main/java/work/art1st/javarailways/basic/infrastructure/admission/RouteResourceAdmissionRuntime.kt#L280) · [16](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/processor/MainRailEventBus.kt#L16)
- `fun unregister(listener: EventListener)` · [18](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/processor/MainRailEventBus.kt#L18)
- `fun publish(event: MainThreadRailEvent)` · [20](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/processor/MainRailEventBus.kt#L20)

### PhysicsRailEventBus

当前扫描未找到模块外直接引用。

- `object PhysicsRailEventBus` · Process-wide synchronous bus for events emitted by JavaRailways physics coordinators and workers. · [14](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/processor/PhysicsRailEventBus.kt#L14)
- `fun register(listener: EventListener): EventRegistration` · 直接引用 Basic。[Basic/RouteResourceAdmissionRuntime](../../../../../Basic/src/main/java/work/art1st/javarailways/basic/infrastructure/admission/RouteResourceAdmissionRuntime.kt#L299) · [17](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/processor/PhysicsRailEventBus.kt#L17)
- `fun unregister(listener: EventListener)` · [19](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/processor/PhysicsRailEventBus.kt#L19)
- `@AsyncEventApi fun publish(event: PhysicsRailEvent)` · [22](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/processor/PhysicsRailEventBus.kt#L22)

### Priority

当前扫描未找到模块外直接引用。

- `enum class Priority(val value: Int)` · Event handler order. · [12](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/processor/EventListener.kt#L12)
- `val value: Int` · [12](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/processor/EventListener.kt#L12)
- `HIGHEST` · [13](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/processor/EventListener.kt#L13)
- `HIGH` · [14](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/processor/EventListener.kt#L14)
- `MEDIUM` · [15](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/processor/EventListener.kt#L15)
- `LOW` · [16](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/processor/EventListener.kt#L16)
- `LOWEST` · [17](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/event/processor/EventListener.kt#L17)

## api.render

### DynamicRenderable

当前扫描未找到模块外直接引用。

继承的 Core 公共成员。[Renderable](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/render/Renderable.kt#L6)（`direction`, `normal`, `position`, `velocity`） · [WorldElement](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/WorldElement.kt#L3)（`world`）

- `interface DynamicRenderable : Renderable` · [6](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/render/DynamicRenderable.kt#L6)
- `val initialRenderState: RenderableStateSnapshot` · Immutable render state captured at construction. · [13](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/render/DynamicRenderable.kt#L13)

### Renderable

模块外直接引用。BukkitPlugin。[BukkitPlugin/BukkitRenderable](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/extension/BukkitRenderable.kt#L5)

继承的 Core 公共成员。[WorldElement](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/WorldElement.kt#L3)（`world`）

- `interface Renderable : WorldElement` · [6](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/render/Renderable.kt#L6)
- `val position: Vector3dc` · [7](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/render/Renderable.kt#L7)
- `val direction: Vector3dc` · [8](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/render/Renderable.kt#L8)
- `val normal: Vector3dc` · [9](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/render/Renderable.kt#L9)
- `val velocity: Vector3dc` · World-space linear velocity in metres per second. · [11](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/render/Renderable.kt#L11)

### RenderableExtension

模块外直接引用。BukkitPlugin。[BukkitPlugin/BukkitRenderable](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/extension/BukkitRenderable.kt#L6)

继承的 Core 公共成员。[Extension](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/plugin/Extension.kt#L8)（`initialize`, `save`） · [Synchronizable](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/tick/Synchronizable.kt#L3)（`commit`） · [Destroyable](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/Destroyable.kt#L6)（`destroy`）

- `interface RenderableExtension<T> : Extension<T>, Synchronizable, Destroyable` · [8](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/render/RenderableExtension.kt#L8)

### RenderableFrameSnapshot

模块外直接引用。Basic、BukkitPlugin、SimpleATO。[Basic/FormationOutputAdmission](../../../../../Basic/src/main/java/work/art1st/javarailways/basic/infrastructure/admission/FormationOutputAdmission.kt#L523) · [BukkitPlugin/CarExtension](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/extension/train/CarExtension.kt#L25) · [SimpleATO/CurrentUnitCirculation](../../../../../SimpleATO/src/main/kotlin/work/art1st/javarailways/simpleato/timetable/CurrentUnitCirculation.kt#L24)

- `data class RenderableFrameSnapshot( val positionX: Double, val positionY: Double, val positionZ: Double, val directionX: Double, val directionY: Double, val directionZ: Double, val normalX: Double, val normalY: Double, val normalZ: Double, val velocityX: Double, val velocityY: Double, val velocityZ: Double )` · Flat value-only render state. · [29](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/render/RenderableFrameSnapshot.kt#L29)
- `constructor( val positionX: Double, val positionY: Double, val positionZ: Double, val directionX: Double, val directionY: Double, val directionZ: Double, val normalX: Double, val normalY: Double, val normalZ: Double, val velocityX: Double, val velocityY: Double, val velocityZ: Double )` · [29](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/render/RenderableFrameSnapshot.kt#L29)
- `val positionX: Double` · [30](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/render/RenderableFrameSnapshot.kt#L30)
- `val positionY: Double` · [31](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/render/RenderableFrameSnapshot.kt#L31)
- `val positionZ: Double` · [32](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/render/RenderableFrameSnapshot.kt#L32)
- `val directionX: Double` · [33](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/render/RenderableFrameSnapshot.kt#L33)
- `val directionY: Double` · [34](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/render/RenderableFrameSnapshot.kt#L34)
- `val directionZ: Double` · [35](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/render/RenderableFrameSnapshot.kt#L35)
- `val normalX: Double` · [36](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/render/RenderableFrameSnapshot.kt#L36)
- `val normalY: Double` · [37](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/render/RenderableFrameSnapshot.kt#L37)
- `val normalZ: Double` · [38](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/render/RenderableFrameSnapshot.kt#L38)
- `val velocityX: Double` · [39](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/render/RenderableFrameSnapshot.kt#L39)
- `val velocityY: Double` · [40](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/render/RenderableFrameSnapshot.kt#L40)
- `val velocityZ: Double` · [41](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/render/RenderableFrameSnapshot.kt#L41)
- `fun positionVector(): Vector3d` · [52](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/render/RenderableFrameSnapshot.kt#L52)
- `fun directionVector(): Vector3d` · [53](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/render/RenderableFrameSnapshot.kt#L53)
- `fun normalVector(): Vector3d` · [54](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/render/RenderableFrameSnapshot.kt#L54)
- `fun velocityVector(): Vector3d` · [55](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/render/RenderableFrameSnapshot.kt#L55)
- `fun positionValue(): Vector3Snapshot` · [56](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/render/RenderableFrameSnapshot.kt#L56)
- `companion object` · [58](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/render/RenderableFrameSnapshot.kt#L58)
- `fun create( position: Vector3Snapshot, direction: Vector3Snapshot, normal: Vector3Snapshot, velocity: Vector3Snapshot ): RenderableFrameSnapshot` · [59](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/render/RenderableFrameSnapshot.kt#L59)
- `fun capture(renderable: Renderable): RenderableFrameSnapshot` · [71](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/render/RenderableFrameSnapshot.kt#L71)

### RenderableStateSnapshot

当前扫描未找到模块外直接引用。

- `data class RenderableStateSnapshot( val position: Vector3dc, val direction: Vector3dc, val normal: Vector3dc, val velocity: Vector3dc, val world: World )` · [6](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/render/RenderableStateSnapshot.kt#L6)
- `constructor( val position: Vector3dc, val direction: Vector3dc, val normal: Vector3dc, val velocity: Vector3dc, val world: World )` · [6](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/render/RenderableStateSnapshot.kt#L6)
- `val position: Vector3dc` · [7](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/render/RenderableStateSnapshot.kt#L7)
- `val direction: Vector3dc` · [8](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/render/RenderableStateSnapshot.kt#L8)
- `val normal: Vector3dc` · [9](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/render/RenderableStateSnapshot.kt#L9)
- `val velocity: Vector3dc` · [10](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/render/RenderableStateSnapshot.kt#L10)
- `val world: World` · [11](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/render/RenderableStateSnapshot.kt#L11)

### Vector3Snapshot

模块外直接引用。BukkitPlugin。[BukkitPlugin/RenderChunkManager](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/render/chunk/RenderChunkManager.kt#L29)

- `data class Vector3Snapshot( val x: Double, val y: Double, val z: Double )` · Immutable value vector safe to publish across simulation and platform threads. · [7](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/render/RenderableFrameSnapshot.kt#L7)
- `constructor( val x: Double, val y: Double, val z: Double )` · [7](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/render/RenderableFrameSnapshot.kt#L7)
- `val x: Double` · [8](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/render/RenderableFrameSnapshot.kt#L8)
- `val y: Double` · [9](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/render/RenderableFrameSnapshot.kt#L9)
- `val z: Double` · [10](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/render/RenderableFrameSnapshot.kt#L10)
- `fun toVector3d(): Vector3d` · [16](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/render/RenderableFrameSnapshot.kt#L16)
- `companion object` · [18](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/render/RenderableFrameSnapshot.kt#L18)
- `fun capture(vector: Vector3dc): Vector3Snapshot` · [19](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/render/RenderableFrameSnapshot.kt#L19)
