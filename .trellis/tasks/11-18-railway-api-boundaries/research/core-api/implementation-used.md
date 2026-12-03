# Core API · 第一方实现协作与公开签名泄漏

以下类型已有模块外显式引用，或出现在 Core 的 API 签名里。为方便追踪权限，列出同一类型的全部 public / protected 声明。类型上的引用证据表示确有跨模块接触，成员是否应该稳定仍需按实际用例核实。若独立插件当前直接碰到实现包，按迁移候选处理。

[总目录](../core-api-inventory.md) · [首轮调用链审查](../core-api-review.md)

## control.signal

### Signal

模块外直接引用。Basic。[Basic/OperationalSpeedLimitSignal](../../../../../Basic/src/main/java/work/art1st/javarailways/basic/rail/OperationalSpeedLimitSignal.kt#L11)
公开签名可达。`api.event.PassSignalEvent`、`api.event.PassSignalEvent.<init>`、`api.event.PassSignalEvent.signal`

继承的 Core 公共成员。[Renderable](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/render/Renderable.kt#L6)（`direction`, `normal`, `position`, `velocity`） · [RailObject](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/RailObject.kt#L4)（`lifecycleState`, `location`, `ref`） · [work.art1st.javarailways.core.api.util.Destroyable](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/Destroyable.kt#L6)（`destroy`） · [WorldElement](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/WorldElement.kt#L3)（`world`）

- `abstract class Signal( final override val ref: RailObjectRef, override val location: RailLocationWithoutFacing ) : Renderable, RailObject, work.art1st.javarailways.core.api.util.Destroyable` · [18](../../../../../Core/src/main/java/work/art1st/javarailways/core/control/signal/Signal.kt#L18)
- `constructor( final override val ref: RailObjectRef, override val location: RailLocationWithoutFacing )` · [18](../../../../../Core/src/main/java/work/art1st/javarailways/core/control/signal/Signal.kt#L18)
- `final override val ref: RailObjectRef` · [19](../../../../../Core/src/main/java/work/art1st/javarailways/core/control/signal/Signal.kt#L19)
- `override val location: RailLocationWithoutFacing` · [20](../../../../../Core/src/main/java/work/art1st/javarailways/core/control/signal/Signal.kt#L20)
- `abstract override val lifecycleState: RailObjectLifecycleState` · [22](../../../../../Core/src/main/java/work/art1st/javarailways/core/control/signal/Signal.kt#L22)
- `open fun appliesTo(direction: ViewDirection): Boolean` · [25](../../../../../Core/src/main/java/work/art1st/javarailways/core/control/signal/Signal.kt#L25)
- `override val position: Vector3dc` · [26](../../../../../Core/src/main/java/work/art1st/javarailways/core/control/signal/Signal.kt#L26)
- `override val direction: Vector3dc` · [28](../../../../../Core/src/main/java/work/art1st/javarailways/core/control/signal/Signal.kt#L28)
- `override val normal: Vector3dc` · [30](../../../../../Core/src/main/java/work/art1st/javarailways/core/control/signal/Signal.kt#L30)
- `override val world: World` · [32](../../../../../Core/src/main/java/work/art1st/javarailways/core/control/signal/Signal.kt#L32)

## persistence

### WorldSnapshotCodec

模块外直接引用。BukkitPlugin。[BukkitPlugin/RailInfrastructureMetadataMigration](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/persistence/RailInfrastructureMetadataMigration.kt#L22)

- `object WorldSnapshotCodec` · [13](../../../../../Core/src/main/java/work/art1st/javarailways/core/persistence/WorldSnapshotCodec.kt#L13)
- `fun encodeInfrastructure(snapshot: CoreWorld.SavedInfrastructureV2): String` · [19](../../../../../Core/src/main/java/work/art1st/javarailways/core/persistence/WorldSnapshotCodec.kt#L19)
- `fun decodeInfrastructure(data: String): CoreWorld.SavedInfrastructureV2` · [22](../../../../../Core/src/main/java/work/art1st/javarailways/core/persistence/WorldSnapshotCodec.kt#L22)
- `fun encodeRuntime(snapshot: CoreWorld.SavedRuntimeV1): String` · [26](../../../../../Core/src/main/java/work/art1st/javarailways/core/persistence/WorldSnapshotCodec.kt#L26)
- `fun decodeRuntime(data: String): CoreWorld.SavedRuntimeV1` · [29](../../../../../Core/src/main/java/work/art1st/javarailways/core/persistence/WorldSnapshotCodec.kt#L29)

## physics

### CoreWorld

模块外直接引用。Basic、BukkitPlugin、BukkitPluginDev、SimpleATO。[Basic/OperationalSpeedLimitSignalMaterializer](../../../../../Basic/src/main/java/work/art1st/javarailways/basic/rail/OperationalSpeedLimitSignalMaterializer.kt#L5) · [BukkitPlugin/BukkitPlugin](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/BukkitPlugin.kt#L240) · [BukkitPluginDev/PhysTestCommand](../../../../../BukkitPluginDev/src/main/kotlin/work/art1st/javarailways/bukkit/tests/PhysTestCommand.kt#L27)

继承的 Core 公共成员。[World](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/World.kt#L17)（`allTrains`, `clampCouplingApproachDistance`, `completeCouplingContact`, `executionMode`, `getRail`, `getTrain`, `inspectCouplingApproach`, `inspectCouplingModeEntry`, `latestWorldFrame`, `maximumPhysicsDeltaSeconds`, `registerTopologyChangeListener`, `releaseFormationMovementHold`, `removeRail`, `restoreFormationMovementHold`, `tickManager`, `topologyState`, `validateCouplingApproach`, `validateCouplingApproachGeometry`, `validatePublishedCouplingApproach`, `withPhysicsStalled`） · [Extendable](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/plugin/Extendable.kt#L6)（`forEachExtensionData`, `getExtensionDataOrNull`, `registerExtensionData`, `requireExtensionData`）

- `class CoreWorld( private val rails: MutableMap<UUID, CoreRail>, private val trains: MutableMap<String, CoreTrain>, override val tickManager: TickManager, val physicsCoordinator: PhysicsCoordinator, private val extensionDataContainer: ExtensionDataContainer<Any> = ExtensionDataContainer(), override val executionMode: WorldExecutionMode = WorldExecutionMode.LIVE ) : World, Extendable<Any> by extensionDataContainer` · [82](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/CoreWorld.kt#L82)
- `constructor( private val rails: MutableMap<UUID, CoreRail>, private val trains: MutableMap<String, CoreTrain>, override val tickManager: TickManager, val physicsCoordinator: PhysicsCoordinator, private val extensionDataContainer: ExtensionDataContainer<Any> = ExtensionDataContainer(), override val executionMode: WorldExecutionMode = WorldExecutionMode.LIVE )` · [82](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/CoreWorld.kt#L82)
- `override val tickManager: TickManager` · [85](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/CoreWorld.kt#L85)
- `val physicsCoordinator: PhysicsCoordinator` · [86](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/CoreWorld.kt#L86)
- `override val executionMode: WorldExecutionMode` · [88](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/CoreWorld.kt#L88)
- `override fun <T> withPhysicsStalled(action: () -> T): T` · [92](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/CoreWorld.kt#L92)
- `override val maximumPhysicsDeltaSeconds: Double` · [115](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/CoreWorld.kt#L115)
- `val executionOwner: WorldExecutionOwner` · [118](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/CoreWorld.kt#L118)
- `val runtimeId: String` · [126](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/CoreWorld.kt#L126)
- `val infrastructureCoordination` · [156](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/CoreWorld.kt#L156)
- `companion object` · [257](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/CoreWorld.kt#L257)
- `const val INFRASTRUCTURE_SNAPSHOT_FORMAT_VERSION` · [258](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/CoreWorld.kt#L258)
- `const val RUNTIME_SNAPSHOT_FORMAT_VERSION` · [259](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/CoreWorld.kt#L259)
- `fun createEmpty( tickManager: TickManager, physicsCoordinator: PhysicsCoordinator = PhysicsCoordinator(1), executionMode: WorldExecutionMode = WorldExecutionMode.LIVE ): CoreWorld` · [262](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/CoreWorld.kt#L262)
- `fun load( infrastructure: SavedInfrastructureV2, runtime: SavedRuntimeV1?, dependency: SnapshotDependency ): CoreWorld` · [268](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/CoreWorld.kt#L268)
- `@MainThread fun validateDefaultTrainCreationIdentity(id: String, name: String = id)` · [342](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/CoreWorld.kt#L342)
- `override fun getTrain(name: String): CoreTrain?` · [378](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/CoreWorld.kt#L378)
- `@MainThread fun renameTrain(train: CoreTrain, newName: String)` · [387](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/CoreWorld.kt#L387)
- `override val allTrains: Collection<CoreTrain>` · [405](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/CoreWorld.kt#L405)
- `@MainThread fun awaitCurrentPhysicsEpoch(): Long` · [412](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/CoreWorld.kt#L412)
- `@MainThread fun publishPendingDerailEvents()` · [420](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/CoreWorld.kt#L420)
- `fun occupyingTrainIds(railIds: Set<UUID>): Set<String>` · [427](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/CoreWorld.kt#L427)
- `@OptIn(Heavy::class) fun prepareRailCreationBatch( curvesInOrder: List<PrimeCurve>, excludedExistingRailIds: Set<UUID> = emptySet() ): PreparedRailCreationBatch` · [456](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/CoreWorld.kt#L456)
- `@JvmSynthetic @OptIn(Heavy::class) fun prepareRailWorldSnapshotRestore( currentSnapshot: List<CoreRail.SavedRailV1>, targetSnapshot: List<CoreRail.SavedRailV1> ): PreparedRailWorldSnapshotPlan` · [517](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/CoreWorld.kt#L517)
- `@JvmSynthetic @OptIn(Heavy::class) fun prepareRailWorldSnapshotRestorePreservingActiveSelections( currentSnapshot: List<CoreRail.SavedRailV1>, targetSnapshot: List<CoreRail.SavedRailV1> ): PreparedRailWorldSnapshotPlan` · [529](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/CoreWorld.kt#L529)
- `@JvmSynthetic @OptIn(Heavy::class) fun prepareRailTopologyUpdate(plan: PreparedRailConnectionPlan): PreparedRailTopologyUpdate` · [592](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/CoreWorld.kt#L592)
- `@JvmSynthetic fun capturePreparedRailConnectionPlan( preparedBatch: PreparedRailCreationBatch, finalConnections: Collection<PreparedRailEndpointConnection> ): PreparedRailConnectionPlan` · [626](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/CoreWorld.kt#L626)
- `@JvmSynthetic fun capturePreparedRailConnectionPlan( preparedBatch: PreparedRailCreationBatch, replacementEndpoints: Map<RailEndpointRef, RailEndpointRef>, addedConnections: Collection<Pair<RailEndpointRef, RailEndpointRef>> ): PreparedRailConnectionPlan` · [636](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/CoreWorld.kt#L636)
- `@JvmSynthetic @OptIn(Heavy::class) fun prepareRailRemovalTopologyUpdate( baseRoot: TopologyState, removedRailIds: Set<UUID> ): PreparedRailTopologyUpdate` · [653](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/CoreWorld.kt#L653)
- `@OptIn(Heavy::class) fun prepareRailCreation( curve: PrimeCurve, excludedExistingRailIds: Set<UUID> = emptySet() ): PreparedRailCreationBatch` · [912](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/CoreWorld.kt#L912)
- `@MainThread fun installPreparedRails(batch: PreparedRailCreationBatch): List<CoreRail>` · [923](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/CoreWorld.kt#L923)
- `@MainThread fun <T> railTopologyTransaction(action: () -> T): T` · [1053](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/CoreWorld.kt#L1053)
- `@MainThread fun <T> railTopologyTransaction(prepared: PreparedRailTopologyUpdate, action: () -> T): T` · [1127](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/CoreWorld.kt#L1127)
- `val topologyRevision: Long` · [1236](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/CoreWorld.kt#L1236)
- `override val topologyState: TopologyState` · [1239](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/CoreWorld.kt#L1239)
- `override fun registerTopologyChangeListener( listener: RailTopologyChangeListener ): AutoCloseable` · [1242](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/CoreWorld.kt#L1242)
- `fun isRailTopologyTransactionActiveOnCurrentThread(): Boolean` · [1254](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/CoreWorld.kt#L1254)
- `val allRails: Collection<CoreRail>` · [1257](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/CoreWorld.kt#L1257)
- `override fun getRail(id: UUID): CoreRail?` · [1268](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/CoreWorld.kt#L1268)
- `fun getRailsNear(position: Vector3dc, radius: Double): Collection<CoreRail>` · [1270](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/CoreWorld.kt#L1270)
- `fun getRailsAlongRay(origin: Vector3dc, direction: Vector3dc, maxDistance: Double, radius: Double): Collection<CoreRail>` · [1273](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/CoreWorld.kt#L1273)
- `@OptIn(Heavy::class) fun getNearestRail(position: Vector3dc): CoreRail?` · [1277](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/CoreWorld.kt#L1277)
- `fun <T> collectRailCleanup(action: () -> T): Pair<T, java.util.concurrent.CompletionStage<Void>>` · [1289](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/CoreWorld.kt#L1289)
- `fun trackRailCleanup(result: java.util.concurrent.CompletionStage<Void>): java.util.concurrent.CompletionStage<Void>` · [1306](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/CoreWorld.kt#L1306)
- `@MainThread override fun removeRail(rail: Rail): java.util.concurrent.CompletionStage<Void>` · [1312](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/CoreWorld.kt#L1312)
- `fun publishOwnerChanges(changedTrains: Collection<CoreTrain>)` · [1375](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/CoreWorld.kt#L1375)
- `fun publishOwnerSelectionChanges()` · [1402](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/CoreWorld.kt#L1402)
- `override fun latestWorldFrame(): RailwayWorldFrameSnapshot` · [1692](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/CoreWorld.kt#L1692)
- `override fun inspectCouplingApproach( request: work.art1st.javarailways.core.api.physics.train.CouplingApproachRequest ): work.art1st.javarailways.core.api.physics.train.CouplingApproachInspection` · [1715](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/CoreWorld.kt#L1715)
- `override fun inspectCouplingModeEntry( approachingTrainId: String, stationaryTrainId: String, maximumGapMeters: Double ): work.art1st.javarailways.core.api.physics.train.CouplingApproachInspection` · [1722](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/CoreWorld.kt#L1722)
- `override fun completeCouplingContact( proof: work.art1st.javarailways.core.api.physics.train.CouplingApproachProof ): work.art1st.javarailways.core.api.physics.train.CouplingContactCompletion` · [1733](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/CoreWorld.kt#L1733)
- `override fun validateCouplingApproach( proof: work.art1st.javarailways.core.api.physics.train.CouplingApproachProof ): Boolean` · [1740](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/CoreWorld.kt#L1740)
- `override fun validateCouplingApproachGeometry( proof: work.art1st.javarailways.core.api.physics.train.CouplingApproachProof ): Boolean` · [1747](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/CoreWorld.kt#L1747)
- `override fun validatePublishedCouplingApproach( proof: work.art1st.javarailways.core.api.physics.train.CouplingApproachProof ): Boolean` · [1754](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/CoreWorld.kt#L1754)
- `override fun clampCouplingApproachDistance( proof: work.art1st.javarailways.core.api.physics.train.CouplingApproachProof, requestedDistanceMeters: Double ): Double` · [1758](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/CoreWorld.kt#L1758)
- `override fun releaseFormationMovementHold( hold: work.art1st.javarailways.core.api.physics.train.FormationMovementHold ): Boolean` · [1766](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/CoreWorld.kt#L1766)
- `override fun restoreFormationMovementHold( trainId: String, expectedCarIds: List<String> ): work.art1st.javarailways.core.api.physics.train.FormationMovementHoldRestoration` · [1774](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/CoreWorld.kt#L1774)
- `fun publishCurrentTrainFrame(trainId: String): Boolean` · [1804](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/CoreWorld.kt#L1804)
- `fun drainPublishedTrainFrames(limit: Int = Int.MAX_VALUE): List<TrainFrameSnapshot>` · [1815](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/CoreWorld.kt#L1815)
- `fun trainFrameMailboxMetrics(): LatestTrainFrameMailbox.Metrics` · [1818](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/CoreWorld.kt#L1818)
- `fun saveInfrastructure(infrastructureRevision: Long): SavedInfrastructureV2` · [1820](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/CoreWorld.kt#L1820)
- `fun saveRuntime(infrastructureRevision: Long, physicsEpoch: Long): SavedRuntimeV1` · [1829](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/CoreWorld.kt#L1829)
- `@Serializable data class SavedInfrastructureV2( val formatVersion: Int, val infrastructureRevision: Long, val rails: List<CoreRail.SavedRailV1> )` · [1840](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/CoreWorld.kt#L1840)
- `SavedInfrastructureV2 · constructor( val formatVersion: Int, val infrastructureRevision: Long, val rails: List<CoreRail.SavedRailV1> )` · [1840](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/CoreWorld.kt#L1840)
- `SavedInfrastructureV2 · val formatVersion: Int` · [1841](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/CoreWorld.kt#L1841)
- `SavedInfrastructureV2 · val infrastructureRevision: Long` · [1842](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/CoreWorld.kt#L1842)
- `SavedInfrastructureV2 · val rails: List<CoreRail.SavedRailV1>` · [1843](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/CoreWorld.kt#L1843)
- `@Serializable data class SavedRuntimeV1( val formatVersion: Int, val infrastructureRevision: Long, val physicsEpoch: Long, val trains: List<SavedTrainV1> )` · [1847](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/CoreWorld.kt#L1847)
- `SavedRuntimeV1 · constructor( val formatVersion: Int, val infrastructureRevision: Long, val physicsEpoch: Long, val trains: List<SavedTrainV1> )` · [1847](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/CoreWorld.kt#L1847)
- `SavedRuntimeV1 · val formatVersion: Int` · [1848](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/CoreWorld.kt#L1848)
- `SavedRuntimeV1 · val infrastructureRevision: Long` · [1849](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/CoreWorld.kt#L1849)
- `SavedRuntimeV1 · val physicsEpoch: Long` · [1850](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/CoreWorld.kt#L1850)
- `SavedRuntimeV1 · val trains: List<SavedTrainV1>` · [1851](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/CoreWorld.kt#L1851)
- `data class SnapshotDependency( val tickManager: TickManager, val physicsCoordinator: PhysicsCoordinator = PhysicsCoordinator(1), val executionMode: WorldExecutionMode = WorldExecutionMode.LIVE )` · [1854](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/CoreWorld.kt#L1854)
- `SnapshotDependency · constructor( val tickManager: TickManager, val physicsCoordinator: PhysicsCoordinator = PhysicsCoordinator(1), val executionMode: WorldExecutionMode = WorldExecutionMode.LIVE )` · [1854](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/CoreWorld.kt#L1854)
- `SnapshotDependency · val tickManager: TickManager` · [1855](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/CoreWorld.kt#L1855)
- `SnapshotDependency · val physicsCoordinator: PhysicsCoordinator` · [1856](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/CoreWorld.kt#L1856)
- `SnapshotDependency · val executionMode: WorldExecutionMode` · [1857](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/CoreWorld.kt#L1857)

### WorldExecutionOwner

模块外直接引用。BukkitPlugin。[BukkitPlugin/DefaultInfrastructureResourceService](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/api/internal/DefaultInfrastructureResourceService.kt#L56)

- `class WorldExecutionOwner` · [8](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/WorldExecutionOwner.kt#L8)
- `constructor()` · [8](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/WorldExecutionOwner.kt#L8)
- `fun <T> run(action: () -> T): T` · [14](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/WorldExecutionOwner.kt#L14)
- `companion object` · [26](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/WorldExecutionOwner.kt#L26)
- `fun ensureNoOwner(operation: String)` · [30](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/WorldExecutionOwner.kt#L30)
- `fun <T> runTogether(owners: Collection<WorldExecutionOwner>, action: () -> T): T` · [35](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/WorldExecutionOwner.kt#L35)
- `fun <T> runWithoutOwners(action: () -> T): T` · [46](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/WorldExecutionOwner.kt#L46)

## physics.infrastructure

### InfrastructureClaimRequest

模块外直接引用。Basic、BukkitPlugin。[Basic/ManualTurnoutSelectionRuntime](../../../../../Basic/src/main/java/work/art1st/javarailways/basic/infrastructure/ManualTurnoutSelectionRuntime.kt#L4) · [BukkitPlugin/DefaultInfrastructureResourceService](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/api/internal/DefaultInfrastructureResourceService.kt#L42)

- `data class InfrastructureClaimRequest( val owner: InfrastructureOwner, val footprint: InfrastructureFootprint )` · [31](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/infrastructure/InfrastructureCoordinationRegistry.kt#L31)
- `constructor( val owner: InfrastructureOwner, val footprint: InfrastructureFootprint )` · [31](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/infrastructure/InfrastructureCoordinationRegistry.kt#L31)
- `val owner: InfrastructureOwner` · [32](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/infrastructure/InfrastructureCoordinationRegistry.kt#L32)
- `val footprint: InfrastructureFootprint` · [33](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/infrastructure/InfrastructureCoordinationRegistry.kt#L33)

### InfrastructureCoordinationRegistry

模块外直接引用。Basic、BukkitPlugin。[Basic/ManualTurnoutSelectionRuntime](../../../../../Basic/src/main/java/work/art1st/javarailways/basic/infrastructure/ManualTurnoutSelectionRuntime.kt#L5) · [BukkitPlugin/DefaultInfrastructureResourceService](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/api/internal/DefaultInfrastructureResourceService.kt#L41)

- `class InfrastructureCoordinationRegistry( private val currentTopologyRevision: () -> Long, private val resourceExists: (InfrastructureResource) -> Boolean, private val railExists: (UUID) -> Boolean = { false }, private val topologyNodeExists: (StableTopologyNodeKey) -> Boolean = { false } )` · [42](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/infrastructure/InfrastructureCoordinationRegistry.kt#L42)
- `constructor( private val currentTopologyRevision: () -> Long, private val resourceExists: (InfrastructureResource) -> Boolean, private val railExists: (UUID) -> Boolean = { false }, private val topologyNodeExists: (StableTopologyNodeKey) -> Boolean = { false } )` · [42](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/infrastructure/InfrastructureCoordinationRegistry.kt#L42)
- `class EditPermit internal constructor(val id: UUID, val decision: TopologyEditDecision)` · [48](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/infrastructure/InfrastructureCoordinationRegistry.kt#L48)
- `EditPermit · val id: UUID` · [48](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/infrastructure/InfrastructureCoordinationRegistry.kt#L48)
- `EditPermit · val decision: TopologyEditDecision` · [48](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/infrastructure/InfrastructureCoordinationRegistry.kt#L48)
- `class ClaimMutation internal constructor( val result: InfrastructureMutationResult, internal val rollbackToken: UUID? )` · [51](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/infrastructure/InfrastructureCoordinationRegistry.kt#L51)
- `ClaimMutation · val result: InfrastructureMutationResult` · [52](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/infrastructure/InfrastructureCoordinationRegistry.kt#L52)
- `class ClaimAppendReservation internal constructor( val result: InfrastructureMutationResult, internal val token: UUID? )` · [57](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/infrastructure/InfrastructureCoordinationRegistry.kt#L57)
- `ClaimAppendReservation · val result: InfrastructureMutationResult` · [58](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/infrastructure/InfrastructureCoordinationRegistry.kt#L58)
- `data class ClaimShrinkResult( val mutation: InfrastructureMutationResult, /** True only when every remaining resource is the caller's still-pending append delta. */ val pendingAppendOnly: Boolean )` · [63](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/infrastructure/InfrastructureCoordinationRegistry.kt#L63)
- `ClaimShrinkResult · constructor( val mutation: InfrastructureMutationResult, /** True only when every remaining resource is the caller's still-pending append delta. */ val pendingAppendOnly: Boolean )` · [63](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/infrastructure/InfrastructureCoordinationRegistry.kt#L63)
- `ClaimShrinkResult · val mutation: InfrastructureMutationResult` · [64](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/infrastructure/InfrastructureCoordinationRegistry.kt#L64)
- `ClaimShrinkResult · val pendingAppendOnly: Boolean` · [66](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/infrastructure/InfrastructureCoordinationRegistry.kt#L66)
- `fun setInfrastructureDependencies( platformOwner: Any, request: InfrastructureDependencyRequest ): InfrastructureDependencyMutationResult` · [121](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/infrastructure/InfrastructureCoordinationRegistry.kt#L121)
- `fun removeInfrastructureDependencies( platformOwner: Any, owner: InfrastructureOwner ): InfrastructureDependencyMutationResult` · [159](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/infrastructure/InfrastructureCoordinationRegistry.kt#L159)
- `fun acquireClaim(platformOwner: Any, request: InfrastructureClaimRequest): InfrastructureMutationResult` · [182](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/infrastructure/InfrastructureCoordinationRegistry.kt#L182)
- `fun beginAcquireClaim( platformOwner: Any, request: InfrastructureClaimRequest ): ClaimMutation` · [185](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/infrastructure/InfrastructureCoordinationRegistry.kt#L185)
- `fun beginAppendClaim( platformOwner: Any, expectedOwner: InfrastructureOwner, deltaResources: Collection<InfrastructureResource> ): ClaimAppendReservation` · [196](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/infrastructure/InfrastructureCoordinationRegistry.kt#L196)
- `fun releaseClaim(platformOwner: Any, owner: InfrastructureOwner): InfrastructureMutationResult` · [258](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/infrastructure/InfrastructureCoordinationRegistry.kt#L258)
- `fun shrinkClaim( platformOwner: Any, expectedOwner: InfrastructureOwner, resourcesToRelease: Collection<InfrastructureResource> ): InfrastructureMutationResult` · [286](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/infrastructure/InfrastructureCoordinationRegistry.kt#L286)
- `fun shrinkClaimWithEvidence( platformOwner: Any, expectedOwner: InfrastructureOwner, resourcesToRelease: Collection<InfrastructureResource> ): ClaimShrinkResult` · [296](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/infrastructure/InfrastructureCoordinationRegistry.kt#L296)
- `fun completeClaimMutation(mutation: ClaimMutation): Boolean` · [366](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/infrastructure/InfrastructureCoordinationRegistry.kt#L366)
- `fun rollbackClaimMutation(mutation: ClaimMutation): InfrastructureMutationResult` · [375](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/infrastructure/InfrastructureCoordinationRegistry.kt#L375)
- `fun completeClaimAppend(reservation: ClaimAppendReservation): Boolean` · [398](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/infrastructure/InfrastructureCoordinationRegistry.kt#L398)
- `fun rollbackClaimAppend( reservation: ClaimAppendReservation ): InfrastructureMutationResult` · [414](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/infrastructure/InfrastructureCoordinationRegistry.kt#L414)
- `fun registerResourceValidator(validator: (InfrastructureResource) -> Boolean): AutoCloseable` · [458](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/infrastructure/InfrastructureCoordinationRegistry.kt#L458)
- `fun enterEditPermit(platformOwner: Any, permitId: UUID): AutoCloseable` · [470](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/infrastructure/InfrastructureCoordinationRegistry.kt#L470)
- `fun <T> withEditPermit(platformOwner: Any, permitId: UUID, action: () -> T): T` · [490](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/infrastructure/InfrastructureCoordinationRegistry.kt#L490)
- `fun <T> withClaim(platformOwner: Any, owner: InfrastructureOwner, action: () -> T): T` · [496](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/infrastructure/InfrastructureCoordinationRegistry.kt#L496)
- `fun ensureSelectionProtected(resource: StableInfrastructureResource): AutoCloseable` · [520](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/infrastructure/InfrastructureCoordinationRegistry.kt#L520)
- `fun ensureEditProtected(impact: TopologyEditImpact): AutoCloseable` · [530](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/infrastructure/InfrastructureCoordinationRegistry.kt#L530)
- `fun acquireEditPermit(platformOwner: Any, request: TopologyEditRequest): EditPermit` · [551](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/infrastructure/InfrastructureCoordinationRegistry.kt#L551)
- `fun releaseEditPermit(platformOwner: Any, permitId: UUID): Boolean` · [585](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/infrastructure/InfrastructureCoordinationRegistry.kt#L585)
- `fun dependencySnapshots(): List<InfrastructureDependencySnapshot>` · [592](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/infrastructure/InfrastructureCoordinationRegistry.kt#L592)
- `fun dependenciesOwnedBy(platformOwner: Any): List<InfrastructureDependencySnapshot>` · [598](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/infrastructure/InfrastructureCoordinationRegistry.kt#L598)
- `fun dependenciesUsingResourceTypes( typeIds: Set<String> ): List<InfrastructureDependencySnapshot>` · [605](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/infrastructure/InfrastructureCoordinationRegistry.kt#L605)
- `fun claimSnapshots(): List<InfrastructureClaimSnapshot>` · [614](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/infrastructure/InfrastructureCoordinationRegistry.kt#L614)
- `fun releasePlatformOwner(platformOwner: Any)` · [619](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/infrastructure/InfrastructureCoordinationRegistry.kt#L619)
- `fun close()` · [639](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/infrastructure/InfrastructureCoordinationRegistry.kt#L639)

## physics.rail

### CoreRail

模块外直接引用。Basic、BukkitPlugin、BukkitPluginDev。[Basic/OperationalSpeedLimitSignalMaterializer](../../../../../Basic/src/main/java/work/art1st/javarailways/basic/rail/OperationalSpeedLimitSignalMaterializer.kt#L6) · [BukkitPlugin/RailArcVisualSegment](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/extension/rail/RailArcVisualSegment.kt#L19) · [BukkitPluginDev/PhysTestCommand](../../../../../BukkitPluginDev/src/main/kotlin/work/art1st/javarailways/bukkit/tests/PhysTestCommand.kt#L28)

继承的 Core 公共成员。[Rail](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/Rail.kt#L11)（`curve`, `getView`, `id`, `world`） · [Extendable](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/plugin/Extendable.kt#L6)（`forEachExtensionData`, `getExtensionDataOrNull`, `registerExtensionData`, `requireExtensionData`） · [Destroyable](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/Destroyable.kt#L6)（`destroy`）

- `class CoreRail @MainThread private constructor( override val id: UUID, override val world: CoreWorld, curveAB: PrimeCurve, nextRailsA: Collection<RailView>, nextRailsB: Collection<RailView>, activeTrackAtA: RailView?, activeTrackAtB: RailView?, val signals: MutableCollection<Signal>, // trains is maintained only on runtime val trains: ConcurrentLinkedQueue<TrainEnd>, val extensionDataContainer: ExtensionDataContainer<RenderableExtension<Rail>> ) : Rail, Extendable<RenderableExtension<Rail>> by extensionDataContainer, PersistentBy<CoreRail.SavedRailV1>` · [34](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/CoreRail.kt#L34)
- `override val id: UUID` · [35](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/CoreRail.kt#L35)
- `override val world: CoreWorld` · [36](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/CoreRail.kt#L36)
- `val signals: MutableCollection<Signal>` · [42](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/CoreRail.kt#L42)
- `val trains: ConcurrentLinkedQueue<TrainEnd>` · [44](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/CoreRail.kt#L44)
- `val extensionDataContainer: ExtensionDataContainer<RenderableExtension<Rail>>` · [45](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/CoreRail.kt#L45)
- `override val curve: PrimeCurve` · [48](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/CoreRail.kt#L48)
- `val viewAB: RailView` · [49](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/CoreRail.kt#L49)
- `val viewBA: RailView` · [56](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/CoreRail.kt#L56)
- `override fun getView(direction: ViewDirection): RailView` · [64](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/CoreRail.kt#L64)
- `override fun destroy(): CompletionStage<Void>` · [94](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/CoreRail.kt#L94)
- `override fun save(): SavedRailV1` · [105](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/CoreRail.kt#L105)
- `@Serializable data class SavedRailV1( val id: String, val curveAB: PrimeCurveImpl.SavedPrimeCurveV1, val connectionsAtA: List<SavedRailEndpointRef>, val connectionsAtB: List<SavedRailEndpointRef>, val activeConnectionAtA: SavedRailEndpointRef?, val activeConnectionAtB: SavedRailEndpointRef?, val joinedEndpointsAtA: List<SavedRailEndpointRef>, val joinedEndpointsAtB: List<SavedRailEndpointRef> ) : Loads<CoreRail, SavedRailV1.Dependency>` · [120](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/CoreRail.kt#L120)
- `SavedRailV1 · constructor( val id: String, val curveAB: PrimeCurveImpl.SavedPrimeCurveV1, val connectionsAtA: List<SavedRailEndpointRef>, val connectionsAtB: List<SavedRailEndpointRef>, val activeConnectionAtA: SavedRailEndpointRef?, val activeConnectionAtB: SavedRailEndpointRef?, val joinedEndpointsAtA: List<SavedRailEndpointRef>, val joinedEndpointsAtB: List<SavedRailEndpointRef> )` · [120](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/CoreRail.kt#L120)
- `SavedRailV1 · val id: String` · [121](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/CoreRail.kt#L121)
- `SavedRailV1 · val curveAB: PrimeCurveImpl.SavedPrimeCurveV1` · [122](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/CoreRail.kt#L122)
- `SavedRailV1 · val connectionsAtA: List<SavedRailEndpointRef>` · [123](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/CoreRail.kt#L123)
- `SavedRailV1 · val connectionsAtB: List<SavedRailEndpointRef>` · [124](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/CoreRail.kt#L124)
- `SavedRailV1 · val activeConnectionAtA: SavedRailEndpointRef?` · [125](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/CoreRail.kt#L125)
- `SavedRailV1 · val activeConnectionAtB: SavedRailEndpointRef?` · [126](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/CoreRail.kt#L126)
- `SavedRailV1 · val joinedEndpointsAtA: List<SavedRailEndpointRef>` · [127](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/CoreRail.kt#L127)
- `SavedRailV1 · val joinedEndpointsAtB: List<SavedRailEndpointRef>` · [128](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/CoreRail.kt#L128)
- `SavedRailV1 · override fun load(dependency: Dependency): CoreRail` · [130](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/CoreRail.kt#L130)
- `SavedRailV1 · fun loadDisconnected(dependency: Dependency): CoreRail` · [137](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/CoreRail.kt#L137)
- `SavedRailV1 · fun restoreConnections(rail: CoreRail, dependency: Dependency)` · [144](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/CoreRail.kt#L144)
- `SavedRailV1 · data class Dependency( val world: CoreWorld )` · [195](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/CoreRail.kt#L195)
- `SavedRailV1.Dependency · constructor( val world: CoreWorld )` · [195](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/CoreRail.kt#L195)
- `SavedRailV1.Dependency · val world: CoreWorld` · [196](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/CoreRail.kt#L196)
- `companion object` · [200](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/CoreRail.kt#L200)
- `fun isSamePoint(pointA: Vector3dc, pointB: Vector3dc): Boolean` · [226](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/CoreRail.kt#L226)
- `@Throws(CannotConnectRailException::class) fun connect(rail1: CoreRail, rail2: CoreRail)` · [231](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/CoreRail.kt#L231)

### PreparedRailConnectionPlan

模块外直接引用。BukkitPlugin、BukkitPluginDev。[BukkitPlugin/RailWandExplicitConnections](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/tool/RailWandExplicitConnections.kt#L5) · [BukkitPluginDev/PhysTestCommand](../../../../../BukkitPluginDev/src/main/kotlin/work/art1st/javarailways/bukkit/tests/PhysTestCommand.kt#L31)

- `class PreparedRailConnectionPlan private constructor( private val world: CoreWorld, private val preparedBatch: PreparedRailCreationBatch, val topologyRoot: TopologyState, private val affectedExistingRails: Map<UUID, CoreRail>, private val mutations: List<EndpointMutation>, private val initialRailCount: Int, affectedExistingEndpoints: Set<RailEndpointRef>, prospectiveCrossingExistingRailIds: Set<UUID> )` · [63](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/PreparedRailConnectionPlan.kt#L63)
- `val topologyRoot: TopologyState` · [66](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/PreparedRailConnectionPlan.kt#L66)
- `val affectedExistingEndpoints: Set<RailEndpointRef>` · [73](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/PreparedRailConnectionPlan.kt#L73)
- `val prospectiveCrossingExistingRailIds: Set<UUID>` · [75](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/PreparedRailConnectionPlan.kt#L75)
- `val affectedExistingRailIds: Set<UUID>` · [77](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/PreparedRailConnectionPlan.kt#L77)
- `fun isCurrent(candidateWorld: CoreWorld): Boolean` · [84](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/PreparedRailConnectionPlan.kt#L84)
- `fun requireCurrent(candidateWorld: CoreWorld)` · [89](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/PreparedRailConnectionPlan.kt#L89)
- `fun requireReadyToApply(candidateWorld: CoreWorld)` · [96](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/PreparedRailConnectionPlan.kt#L96)
- `fun prepareTopologyUpdate(): PreparedRailTopologyUpdate` · [104](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/PreparedRailConnectionPlan.kt#L104)
- `fun apply(candidateWorld: CoreWorld, installedRails: Collection<CoreRail>)` · [114](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/PreparedRailConnectionPlan.kt#L114)
- `companion object` · [186](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/PreparedRailConnectionPlan.kt#L186)
- `fun capture( world: CoreWorld, preparedBatch: PreparedRailCreationBatch, finalConnections: Collection<PreparedRailEndpointConnection> ): PreparedRailConnectionPlan` · [187](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/PreparedRailConnectionPlan.kt#L187)
- `fun captureExplicit( world: CoreWorld, preparedBatch: PreparedRailCreationBatch, replacementEndpoints: Map<RailEndpointRef, RailEndpointRef> = emptyMap(), addedConnections: Collection<Pair<RailEndpointRef, RailEndpointRef>> = emptyList() ): PreparedRailConnectionPlan` · [195](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/PreparedRailConnectionPlan.kt#L195)

### PreparedRailCreationBatch

模块外直接引用。BukkitPlugin、BukkitPluginDev。[BukkitPlugin/RailWand](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/tool/RailWand.kt#L94) · [BukkitPluginDev/PhysTestCommand](../../../../../BukkitPluginDev/src/main/kotlin/work/art1st/javarailways/bukkit/tests/PhysTestCommand.kt#L30)

- `class PreparedRailCreationBatch private constructor( @get:JvmSynthetic internal val ownerWorld: CoreWorld, @get:JvmSynthetic internal val topologyRoot: TopologyState, creations: List<PreparedRailCreation>, excludedExistingRailIds: Set<UUID>, sampledRails: List<AtGradeRailCrossingIndex.SampledRail>, crossings: List<AtGradeRailCrossing>, internal val candidateSnapshot: AtGradeRailCrossingIndex.CandidateSnapshot )` · [25](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/PreparedRailCreationBatch.kt#L25)
- `val topologyRevision: Long` · [34](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/PreparedRailCreationBatch.kt#L34)
- `val creations: List<PreparedRailCreation>` · [35](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/PreparedRailCreationBatch.kt#L35)
- `val excludedExistingRailIds: Set<UUID>` · [36](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/PreparedRailCreationBatch.kt#L36)
- `companion object` · [54](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/PreparedRailCreationBatch.kt#L54)

### PreparedRailCreationRejectedException

模块外直接引用。BukkitPluginDev。[BukkitPluginDev/PhysTestCommand](../../../../../BukkitPluginDev/src/main/kotlin/work/art1st/javarailways/bukkit/tests/PhysTestCommand.kt#L33)

- `class PreparedRailCreationRejectedException( val reason: PreparedRailCreationRejectionReason, message: String ) : IllegalStateException(message)` · [85](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/PreparedRailCreationBatch.kt#L85)
- `constructor( val reason: PreparedRailCreationRejectionReason, message: String )` · [85](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/PreparedRailCreationBatch.kt#L85)
- `val reason: PreparedRailCreationRejectionReason` · [86](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/PreparedRailCreationBatch.kt#L86)

### PreparedRailEndpointConnection

模块外直接引用。BukkitPluginDev。[BukkitPluginDev/PhysTestCommand](../../../../../BukkitPluginDev/src/main/kotlin/work/art1st/javarailways/bukkit/tests/PhysTestCommand.kt#L32)

- `class PreparedRailEndpointConnection private constructor( val endpoint: RailEndpointRef, connectedEndpoints: List<RailEndpointRef>, val activeEndpoint: RailEndpointRef?, internal val usesDefaultSelection: Boolean, joinedEndpoints: Collection<RailEndpointRef> )` · [17](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/PreparedRailConnectionPlan.kt#L17)
- `val endpoint: RailEndpointRef` · [18](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/PreparedRailConnectionPlan.kt#L18)
- `val activeEndpoint: RailEndpointRef?` · [20](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/PreparedRailConnectionPlan.kt#L20)
- `constructor(endpoint: RailEndpointRef, connectedEndpoints: List<RailEndpointRef>)` · [24](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/PreparedRailConnectionPlan.kt#L24)
- `constructor(endpoint: RailEndpointRef, connectedEndpoints: List<RailEndpointRef>, activeEndpoint: RailEndpointRef?)` · [27](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/PreparedRailConnectionPlan.kt#L27)
- `constructor(endpoint: RailEndpointRef, connectedEndpoints: List<RailEndpointRef>, activeEndpoint: RailEndpointRef?, joinedEndpoints: Collection<RailEndpointRef>)` · [30](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/PreparedRailConnectionPlan.kt#L30)
- `val joinedEndpoints: Set<RailEndpointRef>` · [34](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/PreparedRailConnectionPlan.kt#L34)
- `val connectedEndpoints: List<RailEndpointRef>` · [37](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/PreparedRailConnectionPlan.kt#L37)

### PreparedRailTopologyUpdate

模块外直接引用。BukkitPlugin。[BukkitPlugin/RailWandTopologyEditPlan](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/tool/RailWandTopologyEditPlan.kt#L19)

- `class PreparedRailTopologyUpdate internal constructor( @get:JvmSynthetic internal val ownerWorld: CoreWorld, val baseRoot: TopologyState, val targetRoot: TopologyState, baseRailSnapshot: List<CoreRail.SavedRailV1>, targetRailSnapshot: List<CoreRail.SavedRailV1>, val expectedRailCount: Int, baseRailCount: Int, baseRails: Map<UUID, CoreRail?>, baseConnections: Map<RailEndpointRef, Set<RailEndpointRef>>, baseJoinedEndpoints: Map<RailEndpointRef, Set<RailEndpointRef>>, baseCrossings: Map<AtGradeRailCrossingIndex.RailPair, AtGradeRailCrossing?>, expectedAddedRailCurves: Map<UUID, PrimeCurve>, removedRailIds: Set<UUID>, expectedConnections: Map<RailEndpointRef, Set<RailEndpointRef>>, expectedJoinedEndpoints: Map<RailEndpointRef, Set<RailEndpointRef>>, expectedCrossings: Map<AtGradeRailCrossingIndex.RailPair, AtGradeRailCrossing?> )` · [19](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/PreparedRailTopologyUpdate.kt#L19)
- `val baseRoot: TopologyState` · [21](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/PreparedRailTopologyUpdate.kt#L21)
- `val targetRoot: TopologyState` · [22](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/PreparedRailTopologyUpdate.kt#L22)
- `val expectedRailCount: Int` · [25](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/PreparedRailTopologyUpdate.kt#L25)
- `val topologyChange: RailTopologyChange?` · [38](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/PreparedRailTopologyUpdate.kt#L38)
- `val baseRailSnapshot: List<CoreRail.SavedRailV1>` · [57](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/PreparedRailTopologyUpdate.kt#L57)
- `val targetRailSnapshot: List<CoreRail.SavedRailV1>` · [61](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/PreparedRailTopologyUpdate.kt#L61)

### PreparedRailWorldSnapshotPlan

模块外直接引用。BukkitPlugin。[BukkitPlugin/RailWandTopologyEditPlan](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/tool/RailWandTopologyEditPlan.kt#L20)

- `class PreparedRailWorldSnapshotPlan private constructor( @get:JvmSynthetic internal val ownerWorld: CoreWorld, val topologyRoot: TopologyState, currentRails: Map<UUID, CoreRail>, removedOrReplacedRailIds: Set<UUID>, createdOrReplacedRailIds: Set<UUID>, changedExistingEndpoints: Set<RailEndpointRef>, @get:JvmSynthetic internal val preparedCreations: PreparedRailCreationBatch?, @get:JvmSynthetic internal val targetEndpointStates: Map<RailEndpointRef, SnapshotEndpointState>, removedCrossings: Set<AtGradeRailCrossing>, affectedExistingRailIds: Set<UUID>, private val capturedEndpointStates: Map<RailEndpointRef, SnapshotEndpointState>, @get:JvmSynthetic internal val preserveCurrentActiveSelections: Boolean, val topologyUpdate: PreparedRailTopologyUpdate )` · [26](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/PreparedRailWorldSnapshotPlan.kt#L26)
- `val topologyRoot: TopologyState` · [28](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/PreparedRailWorldSnapshotPlan.kt#L28)
- `val topologyUpdate: PreparedRailTopologyUpdate` · [39](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/PreparedRailWorldSnapshotPlan.kt#L39)
- `val removedOrReplacedRailIds: Set<UUID>` · [42](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/PreparedRailWorldSnapshotPlan.kt#L42)
- `val createdOrReplacedRailIds: Set<UUID>` · [44](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/PreparedRailWorldSnapshotPlan.kt#L44)
- `val changedExistingEndpoints: Set<RailEndpointRef>` · [46](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/PreparedRailWorldSnapshotPlan.kt#L46)
- `val removedCrossings: Set<AtGradeRailCrossing>` · [48](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/PreparedRailWorldSnapshotPlan.kt#L48)
- `val affectedExistingRailIds: Set<UUID>` · [50](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/PreparedRailWorldSnapshotPlan.kt#L50)
- `fun isCurrent(candidateWorld: CoreWorld): Boolean` · [53](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/PreparedRailWorldSnapshotPlan.kt#L53)
- `fun requireCurrent(candidateWorld: CoreWorld)` · [62](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/PreparedRailWorldSnapshotPlan.kt#L62)
- `fun requireReadyToApply(candidateWorld: CoreWorld)` · [68](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/PreparedRailWorldSnapshotPlan.kt#L68)
- `@JvmSynthetic fun apply(candidateWorld: CoreWorld)` · [77](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/PreparedRailWorldSnapshotPlan.kt#L77)
- `companion object` · [97](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/PreparedRailWorldSnapshotPlan.kt#L97)

### RailEndpointGeometry

模块外直接引用。BukkitPlugin。[BukkitPlugin/RailWandJunctionPolicy](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/tool/RailWandJunctionPolicy.kt#L10)

- `object RailEndpointGeometry` · [12](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/RailEndpointGeometry.kt#L12)
- `fun canContinue(first: Curve.Point, firstEndpoint: RailEndpoint, second: Curve.Point, secondEndpoint: RailEndpoint): Boolean` · [14](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/RailEndpointGeometry.kt#L14)
- `fun legalContinuations( ports: Collection<RailEndpointRef>, curveById: (UUID) -> PrimeCurve ): Map<RailEndpointRef, Set<RailEndpointRef>>` · [34](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/RailEndpointGeometry.kt#L34)

### RailLocationWithFacing

模块外直接引用。Basic、BukkitPlugin、BukkitPluginDev。[Basic/SelectedTrackAhead](../../../../../Basic/src/main/java/work/art1st/javarailways/basic/api/ato/SelectedTrackAhead.kt#L15) · [BukkitPlugin/TrainCommand](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/command/TrainCommand.kt#L39) · [BukkitPluginDev/PhysTestCommand](../../../../../BukkitPluginDev/src/main/kotlin/work/art1st/javarailways/bukkit/tests/PhysTestCommand.kt#L29)
公开签名可达。`api.physics.train.Bogie.location`

继承的 Core 公共成员。[RailLocation](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/RailLocation.kt#L5)（`arcLengthIn`, `normal`, `position`, `rail`, `tangent`）

- `@ConsistentCopyVisibility data class RailLocationWithFacing internal constructor( val railView: RailView, private val point: Curve.Point ): RailLocation, PersistentBy<RailLocationWithFacing.SavedRailLocationWithFacingV1>` · [20](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/RailLocationWithFacing.kt#L20)
- `val railView: RailView` · [21](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/RailLocationWithFacing.kt#L21)
- `// 弧长构造：在 railView 上弧长为 arcLength 处创建位置。 constructor(railView: RailView, arcLength: Double)` · [25](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/RailLocationWithFacing.kt#L25)
- `override val rail` · [30](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/RailLocationWithFacing.kt#L30)
- `override val position` · [32](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/RailLocationWithFacing.kt#L32)
- `override val tangent` · [35](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/RailLocationWithFacing.kt#L35)
- `override val normal` · [38](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/RailLocationWithFacing.kt#L38)
- `val arcLength` · [41](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/RailLocationWithFacing.kt#L41)
- `val facing` · [44](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/RailLocationWithFacing.kt#L44)
- `override fun arcLengthIn(facing: ViewDirection): Double` · [47](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/RailLocationWithFacing.kt#L47)
- `// 反向位置：用反向弧长在反向视图上创建 val reversed: RailLocationWithFacing` · [52](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/RailLocationWithFacing.kt#L52)
- `fun forward(deltaS: Double): RailLocationWithFacing?` · [58](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/RailLocationWithFacing.kt#L58)
- `fun peekCurve(distance: Double): RailSegments` · [88](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/RailLocationWithFacing.kt#L88)
- `fun peekRailObjects(distance: Double): List<RailObject>` · [125](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/RailLocationWithFacing.kt#L125)
- `fun peekSignals(distance: Double): List<Signal>` · [148](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/RailLocationWithFacing.kt#L148)
- `fun peekTrains(distance: Double): List<TrainEnd>` · [164](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/RailLocationWithFacing.kt#L164)
- `@Serializable data class SavedRailLocationWithFacingV1( val railId: String, // 弧长存储在原始 viewAB 曲线上的位置 val arcLengthInCurveAB: Double, val direction: ViewDirection ) : Loads<RailLocationWithFacing, World>` · [181](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/RailLocationWithFacing.kt#L181)
- `SavedRailLocationWithFacingV1 · constructor( val railId: String, // 弧长存储在原始 viewAB 曲线上的位置 val arcLengthInCurveAB: Double, val direction: ViewDirection )` · [181](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/RailLocationWithFacing.kt#L181)
- `SavedRailLocationWithFacingV1 · val railId: String` · [182](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/RailLocationWithFacing.kt#L182)
- `SavedRailLocationWithFacingV1 · val arcLengthInCurveAB: Double` · [184](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/RailLocationWithFacing.kt#L184)
- `SavedRailLocationWithFacingV1 · val direction: ViewDirection` · [185](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/RailLocationWithFacing.kt#L185)
- `SavedRailLocationWithFacingV1 · @Throws(CorruptedDataException::class) override fun load(dependency: World): RailLocationWithFacing` · [188](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/RailLocationWithFacing.kt#L188)
- `override fun save(): SavedRailLocationWithFacingV1` · [202](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/RailLocationWithFacing.kt#L202)

### RailLocationWithoutFacing

模块外直接引用。Basic。[Basic/OperationalSpeedLimitSignal](../../../../../Basic/src/main/java/work/art1st/javarailways/basic/rail/OperationalSpeedLimitSignal.kt#L12)

继承的 Core 公共成员。[RailLocation](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/RailLocation.kt#L5)（`arcLengthIn`, `normal`, `position`, `rail`, `tangent`）

- `@ConsistentCopyVisibility data class RailLocationWithoutFacing private constructor( override val rail: CoreRail, val point: Curve.Point, // Point is always viewAB, guaranteed by internal constructor ) : RailLocation` · [8](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/RailLocationWithoutFacing.kt#L8)
- `override val rail: CoreRail` · [9](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/RailLocationWithoutFacing.kt#L9)
- `val point: Curve.Point` · [10](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/RailLocationWithoutFacing.kt#L10)
- `// 根据 viewAB 上的弧长构造 constructor(rail: CoreRail, arcLengthInCurveAB: Double)` · [13](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/RailLocationWithoutFacing.kt#L13)
- `override val position` · [17](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/RailLocationWithoutFacing.kt#L17)
- `override val tangent` · [20](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/RailLocationWithoutFacing.kt#L20)
- `override val normal` · [23](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/RailLocationWithoutFacing.kt#L23)
- `fun withFacing(facing: ViewDirection): RailLocationWithFacing` · [26](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/RailLocationWithoutFacing.kt#L26)
- `override fun arcLengthIn(facing: ViewDirection): Double` · [34](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/RailLocationWithoutFacing.kt#L34)

### RailSegment

模块外直接引用。Basic。[Basic/SelectedTrackAhead](../../../../../Basic/src/main/java/work/art1st/javarailways/basic/api/ato/SelectedTrackAhead.kt#L16)

- `data class RailSegment( val railView: RailView, /** 起始弧长（在 railView.curve 坐标系中） */ val startArcLength: Double, /** 终止弧长 */ val endArcLength: Double )` · [9](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/RailSegment.kt#L9)
- `constructor( val railView: RailView, /** 起始弧长（在 railView.curve 坐标系中） */ val startArcLength: Double, /** 终止弧长 */ val endArcLength: Double )` · [9](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/RailSegment.kt#L9)
- `val railView: RailView` · [10](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/RailSegment.kt#L10)
- `val startArcLength: Double` · [12](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/RailSegment.kt#L12)
- `val endArcLength: Double` · [14](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/RailSegment.kt#L14)
- `constructor(railSegment: RailSegment, start: Double, end: Double)` · [17](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/RailSegment.kt#L17)
- `constructor(railView: RailView)` · [21](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/RailSegment.kt#L21)
- `val totalArcLength: Double` · [24](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/RailSegment.kt#L24)

### RailTopologyEditor

模块外直接引用。BukkitPlugin。[BukkitPlugin/RailWand](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/tool/RailWand.kt#L95)

- `object RailTopologyEditor` · [9](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/RailTopologyEditor.kt#L9)
- `data class SplitResult( val before: CoreRail, val after: CoreRail, val operationId: String )` · [10](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/RailTopologyEditor.kt#L10)
- `SplitResult · constructor( val before: CoreRail, val after: CoreRail, val operationId: String )` · [10](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/RailTopologyEditor.kt#L10)
- `SplitResult · val before: CoreRail` · [11](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/RailTopologyEditor.kt#L11)
- `SplitResult · val after: CoreRail` · [12](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/RailTopologyEditor.kt#L12)
- `SplitResult · val operationId: String` · [13](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/RailTopologyEditor.kt#L13)
- `fun mergeEligibilityError( before: CoreRail, after: CoreRail, signalCanBeRebuilt: (Signal) -> Boolean = { false } ): String?` · [16](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/RailTopologyEditor.kt#L16)

### RailView

模块外直接引用。Basic、BukkitPlugin。[Basic/SelectedTrackAhead](../../../../../Basic/src/main/java/work/art1st/javarailways/basic/api/ato/SelectedTrackAhead.kt#L109) · [BukkitPlugin/RailWand](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/tool/RailWand.kt#L96)
公开签名可达。`api.physics.exception.InvalidActiveRailException`、`api.physics.exception.InvalidActiveRailException.<init>`

- `class RailView( override val rail: CoreRail, override val viewDirection: ViewDirection, override val curve: PrimeCurve, mutableNextRails: MutableList<RailView>, nextActiveRail: RailView? = null ) : ApiRailView` · [15](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/RailView.kt#L15)
- `constructor( override val rail: CoreRail, override val viewDirection: ViewDirection, override val curve: PrimeCurve, mutableNextRails: MutableList<RailView>, nextActiveRail: RailView? = null )` · [15](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/RailView.kt#L15)
- `override val rail: CoreRail` · [16](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/RailView.kt#L16)
- `override val viewDirection: ViewDirection` · [17](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/RailView.kt#L17)
- `override val curve: PrimeCurve` · [18](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/RailView.kt#L18)
- `val joinedEndpoints: Set<RailEndpointRef>` · [26](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/RailView.kt#L26)
- `override val nextRails: List<RailView>` · [34](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/RailView.kt#L34)
- `fun restoreConnections(nextRails: List<RailView>, activeRail: RailView?, joinedEndpoints: Collection<RailEndpointRef>)` · [37](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/RailView.kt#L37)
- `var activeRail: RailView?` · [82](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/RailView.kt#L82)
- `override val nextActiveRail: ApiRailView?` · [96](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/RailView.kt#L96)
- `// 曲线起点（弧长 0） override val startPoint: Curve.Point` · [100](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/RailView.kt#L100)
- `// 曲线终点（弧长 totalArcLength） override val endPoint: Curve.Point` · [104](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/RailView.kt#L104)
- `val staticRailObjects: Collection<Signal>` · [107](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/RailView.kt#L107)
- `val dynamicRailObjects: Collection<TrainEnd>` · [113](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/RailView.kt#L113)
- `override val reversed: RailView` · [116](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/RailView.kt#L116)
- `override fun selectNextRail(nextRail: ApiRailView?)` · [126](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/RailView.kt#L126)
- `// 根据弧长获取 RailLocationWithFacing（唯一的公共入口） override fun getRailLocationAt(arcLength: Double) : RailLocationWithFacing` · [133](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/RailView.kt#L133)
- `companion object` · [138](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/RailView.kt#L138)
- `@Throws(CannotConnectRailException::class) fun connect(viewIJ: RailView, viewKJ: RailView)` · [144](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/RailView.kt#L144)

### SweptOccupancyIndex

公开签名可达。`api.physics.rail.RailwayOccupancySnapshot`

- `class SweptOccupancyIndex( spans: Collection<SweptRailSpan>, val bucketSize: Double = DEFAULT_BUCKET_SIZE )` · [43](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/SweptOccupancyIndex.kt#L43)
- `constructor( spans: Collection<SweptRailSpan>, val bucketSize: Double = DEFAULT_BUCKET_SIZE )` · [43](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/SweptOccupancyIndex.kt#L43)
- `val bucketSize: Double` · [45](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/SweptOccupancyIndex.kt#L45)
- `val spanCount: Int` · [58](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/SweptOccupancyIndex.kt#L58)
- `val bucketReferenceCount: Int` · [59](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/SweptOccupancyIndex.kt#L59)
- `fun queryFirstCollision( trainId: String, ownSpans: Collection<SweptRailSpan>, tolerance: Double = Curve.TOLERANCE, acceptConnector: (String) -> Boolean = { true }, connectorPriority: (String) -> Double = { 0.0 } ): SweptOccupancyQueryResult` · [75](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/SweptOccupancyIndex.kt#L75)
- `fun blockingTrainIds( intervals: Collection<RailInterval>, excludedTrainId: String?, tolerance: Double = Curve.TOLERANCE ): List<String>` · [128](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/SweptOccupancyIndex.kt#L128)
- `companion object` · [194](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/SweptOccupancyIndex.kt#L194)
- `const val DEFAULT_BUCKET_SIZE` · [195](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/SweptOccupancyIndex.kt#L195)
- `val EMPTY` · [197](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/rail/SweptOccupancyIndex.kt#L197)

## physics.tick

### PhysicsCoordinator

模块外直接引用。BukkitPlugin、SimpleATO。[BukkitPlugin/RailWorldFactory](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/logic/RailWorldFactory.kt#L37) · [SimpleATO/IsolatedTimetableSimulation](../../../../../SimpleATO/src/main/kotlin/work/art1st/javarailways/simpleato/timetable/simulation/IsolatedTimetableSimulation.kt#L37)

- `class PhysicsCoordinator( workerThreads: Int, private val nanoTime: () -> Long = System::nanoTime, private val fallbackPeriodMillis: Long = FALLBACK_PERIOD_MILLIS, private val mainHeartbeatTimeoutMillis: Long = MAIN_HEARTBEAT_TIMEOUT_MILLIS, private val epochOverloadThresholdMillis: Long = DEFAULT_EPOCH_OVERLOAD_THRESHOLD_MILLIS, private val maxPhysicsDeltaMillis: Double = DEFAULT_MAX_PHYSICS_DELTA_MILLIS, private val overloadWindowMillis: Long = OVERLOAD_WINDOW_MILLIS, private val overloadsBeforeStall: Int = OVERLOADS_BEFORE_STALL, private val automaticFallback: Boolean = true ) : AutoCloseable` · [137](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/PhysicsCoordinator.kt#L137)
- `constructor( workerThreads: Int, private val nanoTime: () -> Long = System::nanoTime, private val fallbackPeriodMillis: Long = FALLBACK_PERIOD_MILLIS, private val mainHeartbeatTimeoutMillis: Long = MAIN_HEARTBEAT_TIMEOUT_MILLIS, private val epochOverloadThresholdMillis: Long = DEFAULT_EPOCH_OVERLOAD_THRESHOLD_MILLIS, private val maxPhysicsDeltaMillis: Double = DEFAULT_MAX_PHYSICS_DELTA_MILLIS, private val overloadWindowMillis: Long = OVERLOAD_WINDOW_MILLIS, private val overloadsBeforeStall: Int = OVERLOADS_BEFORE_STALL, private val automaticFallback: Boolean = true )` · [137](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/PhysicsCoordinator.kt#L137)
- `val maximumPhysicsDeltaSeconds: Double` · [161](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/PhysicsCoordinator.kt#L161)
- `var status: PhysicsCoordinatorStatus private set` · [205](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/PhysicsCoordinator.kt#L205)
- `fun attachWorld(world: CoreWorld)` · [236](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/PhysicsCoordinator.kt#L236)
- `fun start()` · [243](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/PhysicsCoordinator.kt#L243)
- `fun resetStall(): CompletableFuture<Boolean>` · [275](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/PhysicsCoordinator.kt#L275)
- `fun registerPublishedFrameProcessor(processor: PublishedTrainFrameProcessor)` · [336](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/PhysicsCoordinator.kt#L336)
- `fun unregisterPublishedFrameProcessor(processor: PublishedTrainFrameProcessor)` · [340](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/PhysicsCoordinator.kt#L340)
- `fun registerRailwayEpochProcessor(processor: RailwayEpochProcessor)` · [345](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/PhysicsCoordinator.kt#L345)
- `fun unregisterRailwayEpochProcessor(processor: RailwayEpochProcessor)` · [355](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/PhysicsCoordinator.kt#L355)
- `fun wakeFromMainThread(): PhysicsTicket` · [364](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/PhysicsCoordinator.kt#L364)
- `fun stepSimulation(deltaMillis: Double): PhysicsTicket` · [372](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/PhysicsCoordinator.kt#L372)
- `fun captureCurrentTicket(): PhysicsTicket` · [385](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/PhysicsCoordinator.kt#L385)
- `fun <T> submitBetweenFrames(action: () -> T): CompletableFuture<T>` · [396](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/PhysicsCoordinator.kt#L396)
- `fun <T> processBetweenFrames(action: (PhysicsTicket) -> T): T` · [420](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/PhysicsCoordinator.kt#L420)
- `fun drainBetweenFramesOperations()` · [442](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/PhysicsCoordinator.kt#L442)
- `fun ensureBetweenFrames(operation: String)` · [475](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/PhysicsCoordinator.kt#L475)
- `fun <T> withStructuralMutation(action: () -> T): T` · [489](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/PhysicsCoordinator.kt#L489)
- `fun <T> withPhysicsStalled(action: () -> T): T` · [502](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/PhysicsCoordinator.kt#L502)
- `fun ensurePhysicsStalled(operation: String)` · [526](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/PhysicsCoordinator.kt#L526)
- `fun beginShutdown(): PhysicsTicket` · [566](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/PhysicsCoordinator.kt#L566)
- `fun latestMetrics(): PhysicsEpochMetrics?` · [576](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/PhysicsCoordinator.kt#L576)
- `fun latestControllerDurationsNanos(): Map<String, Long>` · [578](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/PhysicsCoordinator.kt#L578)
- `fun stopAndAwait(timeoutMillis: Long = STOP_TIMEOUT_MILLIS)` · [1058](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/PhysicsCoordinator.kt#L1058)
- `override fun close()` · [1105](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/PhysicsCoordinator.kt#L1105)
- `fun closeAndAwaitTermination()` · [1131](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/PhysicsCoordinator.kt#L1131)
- `companion object` · [1187](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/PhysicsCoordinator.kt#L1187)
- `const val BOOTSTRAP_DELTA_MILLIS` · [1188](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/PhysicsCoordinator.kt#L1188)
- `const val FALLBACK_PERIOD_MILLIS` · [1190](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/PhysicsCoordinator.kt#L1190)
- `const val MAIN_HEARTBEAT_TIMEOUT_MILLIS` · [1191](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/PhysicsCoordinator.kt#L1191)
- `const val DEFAULT_EPOCH_OVERLOAD_THRESHOLD_MILLIS` · [1192](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/PhysicsCoordinator.kt#L1192)
- `const val DEFAULT_MAX_PHYSICS_DELTA_MILLIS` · [1193](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/PhysicsCoordinator.kt#L1193)
- `const val OVERLOAD_WINDOW_MILLIS` · [1194](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/PhysicsCoordinator.kt#L1194)
- `const val OVERLOADS_BEFORE_STALL` · [1195](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/PhysicsCoordinator.kt#L1195)

### PhysicsCoordinatorStatus

成员或嵌套类型的静态引用。BukkitPlugin。[BukkitPlugin/DefaultInfrastructureResourceService](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/api/internal/DefaultInfrastructureResourceService.kt#L938)

- `enum class PhysicsCoordinatorStatus` · [43](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/PhysicsCoordinator.kt#L43)
- `RUNNING` · 直接引用 BukkitPlugin。[BukkitPlugin/DefaultInfrastructureResourceService](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/api/internal/DefaultInfrastructureResourceService.kt#L938) · [44](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/PhysicsCoordinator.kt#L44)
- `STALLED` · 直接引用 BukkitPlugin。[BukkitPlugin/WorldManager](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/logic/WorldManager.kt#L575) · [45](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/PhysicsCoordinator.kt#L45)
- `CLOSED` · [46](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/PhysicsCoordinator.kt#L46)

### PhysicsOverloadException

模块外直接引用。BukkitPlugin。[BukkitPlugin/WorldManager](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/logic/WorldManager.kt#L1044)

- `class PhysicsOverloadException(message: String) : PhysicsStalledException(message)` · [118](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/PhysicsCoordinator.kt#L118)
- `constructor(message: String)` · [118](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/PhysicsCoordinator.kt#L118)

### PhysicsTicket

模块外直接引用。BukkitPlugin。[BukkitPlugin/WorldManager](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/logic/WorldManager.kt#L60)

- `class PhysicsTicket internal constructor( val epoch: Long, internal val completion: CompletableFuture<PhysicsEpochMetrics> )` · [123](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/PhysicsCoordinator.kt#L123)
- `val epoch: Long` · [124](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/PhysicsCoordinator.kt#L124)
- `fun await(): PhysicsEpochMetrics` · [127](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/PhysicsCoordinator.kt#L127)
- `val isDone: Boolean` · [128](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/PhysicsCoordinator.kt#L128)

### PublishedTrainFrameProcessor

模块外直接引用。Basic。[Basic/SpeedSafetyMonitor](../../../../../Basic/src/main/java/work/art1st/javarailways/basic/safety/SpeedSafetyMonitor.kt#L7)

- `interface PublishedTrainFrameProcessor` · [6](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/PublishedTrainFrameProcessor.kt#L6)
- `fun process(frame: TrainFrameSnapshot)` · [8](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/PublishedTrainFrameProcessor.kt#L8)
- `fun completeEpoch(liveTrainIds: Set<String>, physicsEpoch: Long)` · [11](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/PublishedTrainFrameProcessor.kt#L11)

### RailwaySimulationHalt

模块外直接引用。BukkitPlugin。[BukkitPlugin/DefaultSignalEpochSourceService](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/api/internal/DefaultSignalEpochSourceService.kt#L3)
成员或嵌套类型的静态引用。BukkitPlugin、SimpleATO。[BukkitPlugin/CarBehavior](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/behavior/CarBehavior.kt#L45) · [SimpleATO/OperationalWorldRuntime](../../../../../SimpleATO/src/main/kotlin/work/art1st/javarailways/simpleato/runtime/OperationalWorldRuntime.kt#L54)

- `object RailwaySimulationHalt` · [9](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/RailwaySimulationHalt.kt#L9)
- `val isHalted: Boolean` · [14](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/RailwaySimulationHalt.kt#L14)
- `fun ensureRunning()` · 直接引用 SimpleATO。[SimpleATO/OperationalWorldRuntime](../../../../../SimpleATO/src/main/kotlin/work/art1st/javarailways/simpleato/runtime/OperationalWorldRuntime.kt#L56) · [16](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/RailwaySimulationHalt.kt#L16)
- `fun halt(message: String, cause: Throwable? = null): PhysicsStalledException` · 直接引用 BukkitPlugin、SimpleATO。[BukkitPlugin/CarBehavior](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/behavior/CarBehavior.kt#L45) · [20](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/tick/RailwaySimulationHalt.kt#L20)

## physics.train

### CoreCar

模块外直接引用。BukkitPlugin、BukkitPluginDev。[BukkitPlugin/CarBehaviorTargets](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/behavior/CarBehaviorTargets.kt#L6) · [BukkitPluginDev/PhysTestCommand](../../../../../BukkitPluginDev/src/main/kotlin/work/art1st/javarailways/bukkit/tests/PhysTestCommand.kt#L34)

继承的 Core 公共成员。[Car](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/Car.kt#L11)（`bogieAOffset`, `bogieBOffset`, `bogies`, `floorHeight`, `id`, `length`, `operatingDirection`, `seats`, `train`） · [DynamicRenderable](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/render/DynamicRenderable.kt#L6)（`initialRenderState`） · [Reversible](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/Reversible.kt#L5)（`reverse`） · [Extendable](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/plugin/Extendable.kt#L6)（`forEachExtensionData`, `getExtensionDataOrNull`, `registerExtensionData`, `requireExtensionData`） · [Renderable](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/render/Renderable.kt#L6)（`direction`, `normal`, `position`, `velocity`） · [WorldElement](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/WorldElement.kt#L3)（`world`）

- `class CoreCar @MainThread internal constructor( override val id: String, /* 转向架 - 转向架偏移量 */ override val bogies: List<CoreBogie>, val bogiesOffsets: List<Double>, override val length: Double, // 车厢长度 override val floorHeight: Double, val connectorLengthAtA: Double, val connectorLengthAtB: Double, override val world: CoreWorld, savedExtensionData: Map<String, SerializableExtensionData>, val extensionDataContainer: ExtensionDataContainer<RenderableExtension<Car>> = ExtensionDataContainer() ) : Car, DynamicRenderable, Reversible, Extendable<RenderableExtension<Car>> by extensionDataContainer, PersistentBy<SavedCarV1>` · [39](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreCar.kt#L39)
- `override val id: String` · [40](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreCar.kt#L40)
- `override val bogies: List<CoreBogie>` · [42](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreCar.kt#L42)
- `val bogiesOffsets: List<Double>` · [43](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreCar.kt#L43)
- `override val length: Double` · [44](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreCar.kt#L44)
- `override val floorHeight: Double` · [45](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreCar.kt#L45)
- `val connectorLengthAtA: Double` · [46](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreCar.kt#L46)
- `val connectorLengthAtB: Double` · [47](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreCar.kt#L47)
- `override val world: CoreWorld` · [48](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreCar.kt#L48)
- `val extensionDataContainer: ExtensionDataContainer<RenderableExtension<Car>>` · [50](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreCar.kt#L50)
- `override val train: Train?` · [55](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreCar.kt#L55)
- `fun isOwnedByPublicationStream(streamId: UUID): Boolean` · [58](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreCar.kt#L58)
- `override val seats: List<Seat>` · [71](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreCar.kt#L71)
- `fun addSeat(): Seat` · [79](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreCar.kt#L79)
- `fun removeLastSeat(): Seat?` · [101](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreCar.kt#L101)
- `data class MotionState( var tangentialVelocity: Vector3dc, var angularVelocity: Vector3dc, )` · [102](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreCar.kt#L102)
- `MotionState · constructor( var tangentialVelocity: Vector3dc, var angularVelocity: Vector3dc, )` · [102](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreCar.kt#L102)
- `MotionState · var tangentialVelocity: Vector3dc` · [103](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreCar.kt#L103)
- `MotionState · var angularVelocity: Vector3dc` · [104](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreCar.kt#L104)
- `override var position: Vector3dc private set` · [108](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreCar.kt#L108)
- `// 渲染的朝向，与速度方向无关 override var direction: Vector3dc private set` · [115](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreCar.kt#L115)
- `override val operatingDirection: Vector3dc` · [117](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreCar.kt#L117)
- `override var normal: Vector3dc private set` · [123](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreCar.kt#L123)
- `var motionState: MotionState private set` · [129](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreCar.kt#L129)
- `override val velocity: Vector3dc` · [133](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreCar.kt#L133)
- `override val initialRenderState: RenderableStateSnapshot` · [136](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreCar.kt#L136)
- `var isReversed: Boolean protected set` · [141](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreCar.kt#L141)
- `val bogieA` · [204](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreCar.kt#L204)
- `/* Should be positive. Distance from bogie A to the A/head endpoint. */ val bogieAToEndPointOffset` · [208](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreCar.kt#L208)
- `override val bogieAOffset` · [212](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreCar.kt#L212)
- `val bogieB` · [215](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreCar.kt#L215)
- `/* Should be positive. Distance from bogie B to the B/tail endpoint. */ val bogieBToEndPointOffset` · [219](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreCar.kt#L219)
- `protected val bogieDistance` · 待审 · 子类可用 · [222](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreCar.kt#L222)
- `override val bogieBOffset` · [226](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreCar.kt#L226)
- `val headBogie` · [229](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreCar.kt#L229)
- `val tailBogie` · [231](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreCar.kt#L231)
- `/* Should be positive */ val headBogieToEndPointOffset` · [238](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreCar.kt#L238)
- `/* Should be positive */ val tailBogieToEndPointOffset` · [241](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreCar.kt#L241)
- `val headConnectorLength` · [248](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreCar.kt#L248)
- `val tailConnectorLength` · [250](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreCar.kt#L250)
- `protected data class IntermediateResult( val headBogieNewLocation: RailLocationWithFacing, val tailBogieNewLocation: RailLocationWithFacing, val carNewPosition: Vector3dc, val carNewDirection: Vector3dc, val headPathDistance: Double? = null, val tailPathDistance: Double? = null, )` · 待审 · 子类可用 · [257](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreCar.kt#L257)
- `IntermediateResult · constructor( val headBogieNewLocation: RailLocationWithFacing, val tailBogieNewLocation: RailLocationWithFacing, val carNewPosition: Vector3dc, val carNewDirection: Vector3dc, val headPathDistance: Double? = null, val tailPathDistance: Double? = null, )` · 待审 · 子类可用 · [257](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreCar.kt#L257)
- `IntermediateResult · val headBogieNewLocation: RailLocationWithFacing` · 待审 · 子类可用 · [258](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreCar.kt#L258)
- `IntermediateResult · val tailBogieNewLocation: RailLocationWithFacing` · 待审 · 子类可用 · [259](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreCar.kt#L259)
- `IntermediateResult · val carNewPosition: Vector3dc` · 待审 · 子类可用 · [260](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreCar.kt#L260)
- `IntermediateResult · val carNewDirection: Vector3dc` · 待审 · 子类可用 · [261](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreCar.kt#L261)
- `IntermediateResult · val headPathDistance: Double?` · 待审 · 子类可用 · [262](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreCar.kt#L262)
- `IntermediateResult · val tailPathDistance: Double?` · 待审 · 子类可用 · [263](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreCar.kt#L263)
- `@Throws(BogieException::class) protected fun calculatePositionByHeadBogie( headBogieNewLocation: RailLocationWithFacing, deltaS: Double? = null ): IntermediateResult` · 待审 · 子类可用 · [393](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreCar.kt#L393)
- `@Throws(BogieException::class) protected fun calculatePositionByTailBogie( tailBogieNewLocation: RailLocationWithFacing, desiredReversed: Boolean = activeIsReversed ): IntermediateResult` · 待审 · 子类可用 · [436](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreCar.kt#L436)
- `@Throws(BogieException::class) fun updateByHeadBogie( headBogieNewLocation: RailLocationWithFacing, deltaS: Double? = null )` · [702](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreCar.kt#L702)
- `@Throws(BogieException::class) fun updateByPrevCar(prevCar: CoreCar, deltaS: Double? = null)` · [718](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreCar.kt#L718)
- `@MainThread override fun reverse()` · [804](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreCar.kt#L804)
- `companion object` · [864](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreCar.kt#L864)
- `@JvmStatic fun create( id: String, bogieA: CoreBogie, bogieB: CoreBogie, length: Double = 2.0, floorHeight: Double = 0.5, connectorLengthAtA: Double = 0.3, connectorLengthAtB: Double = 0.3, bogieAOffset: Double? = null, bogieBOffset: Double? = null, world: CoreWorld, extensionData: Map<String, SerializableExtensionData> = emptyMap() ): CoreCar` · [871](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreCar.kt#L871)
- `protected fun getHeadPosition(position: Vector3dc, tailToHeadDirection: Vector3dc, carLength: Double): Vector3dc` · 待审 · 子类可用 · [901](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreCar.kt#L901)
- `protected fun getTailPosition(position: Vector3dc, tailToHeadDirection: Vector3dc, carLength: Double): Vector3dc` · 待审 · 子类可用 · [905](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreCar.kt#L905)
- `// A standalone car has no consist-relative installation direction. override fun save(): SavedCarV1` · [919](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreCar.kt#L919)

### CoreTrain

模块外直接引用。Basic、BukkitPlugin、BukkitPluginDev、SimpleATO。[Basic/RealisticManualController](../../../../../Basic/src/main/java/work/art1st/javarailways/basic/control/RealisticManualController.kt#L14) · [BukkitPlugin/JavaRailwaysCommand](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/command/JavaRailwaysCommand.kt#L44) · [BukkitPluginDev/PhysTestCommand](../../../../../BukkitPluginDev/src/main/kotlin/work/art1st/javarailways/bukkit/tests/PhysTestCommand.kt#L35)

继承的 Core 公共成员。[Train](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/Train.kt#L21)（`canTeleport`, `cars`, `composition`, `controller`, `derail`, `derailReason`, `id`, `isDerailed`, `isReversed`, `length`, `moveTrainForward`, `name`, `occupiedIntervalsAt`, `operatingCars`, `physicsSnapshot`, `reverse`, `setController`, `splitBefore`, `teleport`） · [Destroyable](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/Destroyable.kt#L6)（`destroy`） · [Synchronizable](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/tick/Synchronizable.kt#L3)（`commit`） · [Extendable](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/plugin/Extendable.kt#L6)（`forEachExtensionData`, `getExtensionDataOrNull`, `registerExtensionData`, `requireExtensionData`） · [WorldElement](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/WorldElement.kt#L3)（`world`）

- `open class CoreTrain @MainThread internal constructor( override val id: String, cars: List<CoreCar>, override val world: CoreWorld, savedExtensionData: Map<String, SerializableExtensionData>, initialName: String = id, val extensionDataContainer: ExtensionDataContainer<TrainExtension> = ExtensionDataContainer(), private val persistedHeadLocation: RailLocationWithFacing? = null, private val persistedTailLocation: RailLocationWithFacing? = null, initialReversed: Boolean = false, initialComposition: TrainComposition? = null, transferringCompositionFrom: CoreTrain? = null, ) : Train, Destroyable, Synchronizable, Extendable<TrainExtension> by extensionDataContainer, PersistentBy<SavedTrainV1>` · [61](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreTrain.kt#L61)
- `override val id: String` · [62](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreTrain.kt#L62)
- `override val world: CoreWorld` · [64](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreTrain.kt#L64)
- `val extensionDataContainer: ExtensionDataContainer<TrainExtension>` · [67](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreTrain.kt#L67)
- `override val composition: TrainComposition` · [78](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreTrain.kt#L78)
- `val publicationStreamId: UUID` · [86](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreTrain.kt#L86)
- `override val name: String` · [90](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreTrain.kt#L90)
- `final override val controller: TrainController?` · [99](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreTrain.kt#L99)
- `@Volatile var movementHeld: Boolean private set` · [102](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreTrain.kt#L102)
- `val hasFormationMovementHold: Boolean` · [108](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreTrain.kt#L108)
- `fun setMovementHeld(held: Boolean)` · [114](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreTrain.kt#L114)
- `override var cars: List<CoreCar> protected set` · [142](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreTrain.kt#L142)
- `override val physicsSnapshot: TrainFrameSnapshot?` · [178](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreTrain.kt#L178)
- `class PlacementSnapshot internal constructor( internal val trainId: String, internal val headLocation: RailLocationWithFacing, internal val tailLocation: RailLocationWithFacing, internal val reversed: Boolean, internal val derailed: Boolean, internal val derailReason: String?, internal val frame: TrainFrameSnapshot, internal val carStates: List<CoreCar.PlacementState> )` · [186](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreTrain.kt#L186)
- `override val isDerailed: Boolean` · [196](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreTrain.kt#L196)
- `override val derailReason: String?` · [198](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreTrain.kt#L198)
- `override var isReversed: Boolean protected set` · [202](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreTrain.kt#L202)
- `override val length` · [211](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreTrain.kt#L211)
- `var head: TrainEnd protected set` · [213](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreTrain.kt#L213)
- `val tail: TrainEnd` · [215](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreTrain.kt#L215)
- `val headCar` · [271](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreTrain.kt#L271)
- `val tailCar` · [273](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreTrain.kt#L273)
- `val headBogie: CoreBogie` · [275](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreTrain.kt#L275)
- `val tailBogie: CoreBogie` · [277](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreTrain.kt#L277)
- `@OptIn(AsyncEventApi::class) override fun moveTrainForward(deltaS: Double)` · [300](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreTrain.kt#L300)
- `@Throws(PhysicsException::class) fun setLocation(headLocation: RailLocationWithFacing)` · [393](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreTrain.kt#L393)
- `override fun canTeleport(target: RailPositionSnapshot): Boolean` · [429](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreTrain.kt#L429)
- `override fun occupiedIntervalsAt(target: RailPositionSnapshot): List<RailInterval>` · [432](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreTrain.kt#L432)
- `override fun teleport(target: RailPositionSnapshot)` · [435](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreTrain.kt#L435)
- `@MainThread fun capturePlacementSnapshot(): PlacementSnapshot` · [483](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreTrain.kt#L483)
- `@MainThread fun restorePlacementSnapshot(snapshot: PlacementSnapshot)` · [502](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreTrain.kt#L502)
- `@MainThread fun commitMaintenancePlacement()` · [522](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreTrain.kt#L522)
- `@MainThread fun activePlacementEnvelope(): List<SweptRailSpan>` · [560](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreTrain.kt#L560)
- `@MainThread override fun reverse()` · [810](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreTrain.kt#L810)
- `@ApiStatus.Experimental @OptIn(ExtensionData::class) @Throws(CannotCreateTrainException::class) override fun splitBefore(carId: String, newId: String): Future<Train>` · 实验 · [878](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreTrain.kt#L878)
- `override fun commit()` · [1406](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreTrain.kt#L1406)
- `override fun destroy(): CompletionStage<Void>` · [1426](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreTrain.kt#L1426)
- `final override fun setController(value: TrainController?)` · [1453](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreTrain.kt#L1453)
- `fun applyControllerConfiguration( expectedController: TrainController, updates: List<PreparedControllerStateUpdate> )` · [1462](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreTrain.kt#L1462)
- `fun removeController()` · [1479](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreTrain.kt#L1479)
- `@MainThread override fun derail(reason: String)` · [1488](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreTrain.kt#L1488)
- `fun derailAsync(reason: String): CompletableFuture<Unit>` · [1511](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreTrain.kt#L1511)
- `protected fun clearDerailed()` · 待审 · 子类可用 · [1537](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreTrain.kt#L1537)
- `companion object` · [1549](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreTrain.kt#L1549)
- `const val COLLISION_SPEED` · [1550](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreTrain.kt#L1550)
- `fun <T> createOwned(world: CoreWorld, create: TrainCreation.() -> T): T` · [1554](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreTrain.kt#L1554)
- `@JvmStatic fun create( id: String, cars: List<CoreCar>, world: CoreWorld, name: String = id, extensionData: Map<String, SerializableExtensionData> = emptyMap(), composition: TrainComposition? = null ): CoreTrain` · [1565](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreTrain.kt#L1565)
- `override fun save(): SavedTrainV1` · [1598](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/CoreTrain.kt#L1598)

### SavedTrainV1

模块外直接引用。BukkitPlugin。[BukkitPlugin/AbnormalTrainMarker](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/debug/AbnormalTrainMarker.kt#L15)

- `@Serializable data class SavedTrainV1( val id: String, val name: String, val cars: List<SavedCarV1>, val reversed: Boolean, @Serializable(with = ExtensionDataMapSerializer::class) val extension: Map<String, SerializableExtensionData>, val headLocation: RailLocationWithFacing.SavedRailLocationWithFacingV1, val tailLocation: RailLocationWithFacing.SavedRailLocationWithFacingV1, val composition: List<SavedTrainUnitComposition> = emptyList() ) : Loads<CoreTrain, CoreWorld>` · [12](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/TrainPersistence.kt#L12)
- `constructor( val id: String, val name: String, val cars: List<SavedCarV1>, val reversed: Boolean, @Serializable(with = ExtensionDataMapSerializer::class) val extension: Map<String, SerializableExtensionData>, val headLocation: RailLocationWithFacing.SavedRailLocationWithFacingV1, val tailLocation: RailLocationWithFacing.SavedRailLocationWithFacingV1, val composition: List<SavedTrainUnitComposition> = emptyList() )` · [12](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/TrainPersistence.kt#L12)
- `val id: String` · [13](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/TrainPersistence.kt#L13)
- `val name: String` · [14](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/TrainPersistence.kt#L14)
- `val cars: List<SavedCarV1>` · [15](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/TrainPersistence.kt#L15)
- `val reversed: Boolean` · [16](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/TrainPersistence.kt#L16)
- `@Serializable(with = ExtensionDataMapSerializer::class) val extension: Map<String, SerializableExtensionData>` · [18](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/TrainPersistence.kt#L18)
- `val headLocation: RailLocationWithFacing.SavedRailLocationWithFacingV1` · [19](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/TrainPersistence.kt#L19)
- `val tailLocation: RailLocationWithFacing.SavedRailLocationWithFacingV1` · [20](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/TrainPersistence.kt#L20)
- `val composition: List<SavedTrainUnitComposition>` · [21](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/TrainPersistence.kt#L21)
- `override fun load(dependency: CoreWorld): CoreTrain` · [23](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/TrainPersistence.kt#L23)

### StoppedBodyEnvelope

模块外直接引用。SimpleATO。[SimpleATO/StructuralOutputCorridor](../../../../../SimpleATO/src/main/kotlin/work/art1st/javarailways/simpleato/timetable/StructuralOutputCorridor.kt#L15)

- `class StoppedBodyEnvelope internal constructor(private val geometry: StoppedBodyGeometry, private val topology: TopologyState, original: List<RailTraversalSegmentSnapshot>, hull: List<RailTraversalSegmentSnapshot>, private val curves: List<FrozenCurve>, members: List<String>, val maximumEndpointReachMeters: Double)` · [349](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/StoppedBodyGeometry.kt#L349)
- `val maximumEndpointReachMeters: Double` · [352](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/StoppedBodyGeometry.kt#L352)
- `val originalTraversal: List<RailTraversalSegmentSnapshot>` · [353](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/StoppedBodyGeometry.kt#L353)
- `val bodyHull: List<RailTraversalSegmentSnapshot>` · [354](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/StoppedBodyGeometry.kt#L354)
- `val memberCarIds: List<String>` · [355](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/StoppedBodyGeometry.kt#L355)
- `fun requireCurrent(frame: TrainFrameSnapshot, currentTopology: TopologyState, expectedCarIds: List<String>)` · [356](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/StoppedBodyGeometry.kt#L356)

### StoppedBodyGeometry

模块外直接引用。SimpleATO。[SimpleATO/StructuralOutputCorridor](../../../../../SimpleATO/src/main/kotlin/work/art1st/javarailways/simpleato/timetable/StructuralOutputCorridor.kt#L14)

- `class StoppedBodyGeometry private constructor(private val world: World, private val roots: List<Root>, private val members: List<Member>)` · [25](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/StoppedBodyGeometry.kt#L25)
- `val initialFrames: List<TrainFrameSnapshot>` · [27](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/StoppedBodyGeometry.kt#L27)
- `fun requireConfiguration(frame: TrainFrameSnapshot, expectedCarIds: List<String>)` · [43](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/StoppedBodyGeometry.kt#L43)
- `fun enclose(topology: TopologyState, retained: List<RailTraversalSegmentSnapshot>, railId: UUID, facing: ViewDirection, lowerAbMeters: Double, upperAbMeters: Double, expectedCarIds: List<String>): StoppedBodyEnvelope` · [58](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/StoppedBodyGeometry.kt#L58)
- `fun configuredLengths(ids: List<String>): Map<String, Double>` · [204](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/StoppedBodyGeometry.kt#L204)
- `companion object` · [214](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/StoppedBodyGeometry.kt#L214)
- `fun straightContact(topology: TopologyState, approaching: StoppedBodyGeometry, approachingIds: List<String>, approachingReversed: Boolean, approachingTraversal: List<RailTraversalSegmentSnapshot>, approachingWindow: StoppedContactHeadWindow, stationary: StoppedBodyGeometry, stationaryIds: List<String>, stationaryReversed: Boolean, stationaryTraversal: List<RailTraversalSegmentSnapshot>, stationaryWindow: StoppedContactHeadWindow, stationaryAtHead: Boolean): StraightStoppedContact` · [220](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/StoppedBodyGeometry.kt#L220)
- `fun combine(approaching: StoppedBodyGeometry, approachingCarIds: List<String>, stationary: StoppedBodyGeometry, stationaryCarIds: List<String>, outputCarIds: List<String>, flipStationary: Boolean): StoppedBodyGeometry` · [306](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/StoppedBodyGeometry.kt#L306)
- `fun capture(train: Train): StoppedBodyGeometry` · [323](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/StoppedBodyGeometry.kt#L323)

### TrainEnd

模块外直接引用。Basic。[Basic/SelectedTrackAhead](../../../../../Basic/src/main/java/work/art1st/javarailways/basic/api/ato/SelectedTrackAhead.kt#L17)

继承的 Core 公共成员。[TrainEndRailObject](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/train/TrainEndRailObject.kt#L18)（`isHead`, `trainOrNull`） · [Reversible](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/Reversible.kt#L5)（`reverse`） · [Destroyable](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/Destroyable.kt#L6)（`destroy`） · [Synchronizable](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/tick/Synchronizable.kt#L3)（`commit`） · [RailObject](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/physics/rail/RailObject.kt#L4)（`lifecycleState`, `location`, `ref`）

- `open class TrainEnd( location: RailLocationWithFacing, train: CoreTrain, val type: Type ) : TrainEndRailObject, Reversible, Destroyable, Synchronizable` · [20](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/TrainEnd.kt#L20)
- `constructor( location: RailLocationWithFacing, train: CoreTrain, val type: Type )` · [20](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/TrainEnd.kt#L20)
- `val type: Type` · [23](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/TrainEnd.kt#L23)
- `override val ref: RailObjectRef` · [29](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/TrainEnd.kt#L29)
- `@Volatile final override var lifecycleState: RailObjectLifecycleState private set` · [35](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/TrainEnd.kt#L35)
- `final override val trainOrNull: CoreTrain?` · [40](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/TrainEnd.kt#L40)
- `final override val isHead: Boolean` · [43](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/TrainEnd.kt#L43)
- `val train: CoreTrain` · [45](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/TrainEnd.kt#L45)
- `override var location: RailLocationWithFacing internal set` · [51](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/TrainEnd.kt#L51)
- `override fun commit()` · [78](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/TrainEnd.kt#L78)
- `@MainThread override fun destroy(): CompletionStage<Void>` · [83](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/TrainEnd.kt#L83)
- `@MainThread override fun reverse()` · [90](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/TrainEnd.kt#L90)
- `enum class Type` · [98](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/TrainEnd.kt#L98)
- `Type · HEAD` · [99](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/TrainEnd.kt#L99)
- `Type · TAIL` · [100](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/TrainEnd.kt#L100)

### TrainPlacementResult

模块外直接引用。BukkitPlugin。[BukkitPlugin/IsolatedTimetableSimulationFactory](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/http/IsolatedTimetableSimulationFactory.kt#L43)

- `sealed interface TrainPlacementResult` · [14](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/UniqueTrainPlacement.kt#L14)
- `class Unique(val placement: PreparedTrainPlacement) : TrainPlacementResult` · [15](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/UniqueTrainPlacement.kt#L15)
- `Unique · constructor(val placement: PreparedTrainPlacement)` · [15](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/UniqueTrainPlacement.kt#L15)
- `Unique · val placement: PreparedTrainPlacement` · [15](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/UniqueTrainPlacement.kt#L15)
- `class Unplaceable(val reason: String) : TrainPlacementResult` · [16](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/UniqueTrainPlacement.kt#L16)
- `Unplaceable · constructor(val reason: String)` · [16](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/UniqueTrainPlacement.kt#L16)
- `Unplaceable · val reason: String` · [16](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/UniqueTrainPlacement.kt#L16)
- `class Ambiguous : TrainPlacementResult` · [17](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/UniqueTrainPlacement.kt#L17)
- `Ambiguous · constructor()` · [17](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/UniqueTrainPlacement.kt#L17)
- `class SearchLimit(val reason: String) : TrainPlacementResult` · [18](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/UniqueTrainPlacement.kt#L18)
- `SearchLimit · constructor(val reason: String)` · [18](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/UniqueTrainPlacement.kt#L18)
- `SearchLimit · val reason: String` · [18](../../../../../Core/src/main/java/work/art1st/javarailways/core/physics/train/UniqueTrainPlacement.kt#L18)

## util

### IsolatedSimulationThreadMarker

模块外直接引用。SimpleATO。[SimpleATO/IsolatedTimetableSimulation](../../../../../SimpleATO/src/main/kotlin/work/art1st/javarailways/simpleato/timetable/simulation/IsolatedTimetableSimulation.kt#L38)

- `object IsolatedSimulationThreadMarker` · [10](../../../../../Core/src/main/java/work/art1st/javarailways/core/util/IsolatedSimulationThreadMarker.kt#L10)
- `fun isActive(): Boolean` · [13](../../../../../Core/src/main/java/work/art1st/javarailways/core/util/IsolatedSimulationThreadMarker.kt#L13)
- `fun <T> run(action: () -> T): T` · [15](../../../../../Core/src/main/java/work/art1st/javarailways/core/util/IsolatedSimulationThreadMarker.kt#L15)

### TickManagerImpl

模块外直接引用。BukkitPlugin、SimpleATO。[BukkitPlugin/RailWorldFactory](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/logic/RailWorldFactory.kt#L36) · [SimpleATO/IsolatedTimetableSimulation](../../../../../SimpleATO/src/main/kotlin/work/art1st/javarailways/simpleato/timetable/simulation/IsolatedTimetableSimulation.kt#L39)

继承的 Core 公共成员。[TickManager](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/tick/TickManager.kt#L6)（`asyncObjectMetrics`, `drainPendingCommits`, `latestAsyncPhaseMetrics`, `latestMainThreadTickMetrics`, `pendingCommitMetrics`, `postTick`, `preTick`, `register`, `scheduleMainThreadPostTickTask`, `topAsyncObjectMetrics`, `unregister`）

- `class TickManagerImpl( private val scheduler: ScheduledExecutorService, private var currentTick: Long ) : TickManager, AutoCloseable` · [23](../../../../../Core/src/main/java/work/art1st/javarailways/core/util/TickManagerImpl.kt#L23)
- `constructor( private val scheduler: ScheduledExecutorService, private var currentTick: Long )` · [23](../../../../../Core/src/main/java/work/art1st/javarailways/core/util/TickManagerImpl.kt#L23)
- `override fun register(obj: TickingObject)` · [44](../../../../../Core/src/main/java/work/art1st/javarailways/core/util/TickManagerImpl.kt#L44)
- `override fun unregister(obj: TickingObject)` · [50](../../../../../Core/src/main/java/work/art1st/javarailways/core/util/TickManagerImpl.kt#L50)
- `override fun preTick(currentTimeMs: Long)` · [58](../../../../../Core/src/main/java/work/art1st/javarailways/core/util/TickManagerImpl.kt#L58)
- `override fun postTick()` · [141](../../../../../Core/src/main/java/work/art1st/javarailways/core/util/TickManagerImpl.kt#L141)
- `fun finishPendingAsyncTick()` · [170](../../../../../Core/src/main/java/work/art1st/javarailways/core/util/TickManagerImpl.kt#L170)
- `override fun <T> scheduleMainThreadPostTickTask(task: Callable<T>): Future<T>` · [182](../../../../../Core/src/main/java/work/art1st/javarailways/core/util/TickManagerImpl.kt#L182)
- `override fun drainPendingCommits(limit: Int): List<Synchronizable>` · [190](../../../../../Core/src/main/java/work/art1st/javarailways/core/util/TickManagerImpl.kt#L190)
- `override fun pendingCommitMetrics(): work.art1st.javarailways.core.api.util.tick.TickCommitMailboxMetrics` · [192](../../../../../Core/src/main/java/work/art1st/javarailways/core/util/TickManagerImpl.kt#L192)
- `override fun latestAsyncPhaseMetrics(): AsyncTickPhaseMetrics?` · [195](../../../../../Core/src/main/java/work/art1st/javarailways/core/util/TickManagerImpl.kt#L195)
- `override fun latestMainThreadTickMetrics(): MainThreadTickMetrics?` · [197](../../../../../Core/src/main/java/work/art1st/javarailways/core/util/TickManagerImpl.kt#L197)
- `override fun asyncObjectMetrics(category: String, id: String): AsyncTickObjectMetrics?` · [199](../../../../../Core/src/main/java/work/art1st/javarailways/core/util/TickManagerImpl.kt#L199)
- `override fun topAsyncObjectMetrics(limit: Int): List<AsyncTickObjectMetrics>` · [203](../../../../../Core/src/main/java/work/art1st/javarailways/core/util/TickManagerImpl.kt#L203)
- `override fun close()` · [250](../../../../../Core/src/main/java/work/art1st/javarailways/core/util/TickManagerImpl.kt#L250)
- `fun closeAndAwaitTermination(worldRuntimeId: String)` · [256](../../../../../Core/src/main/java/work/art1st/javarailways/core/util/TickManagerImpl.kt#L256)
- `companion object` · [265](../../../../../Core/src/main/java/work/art1st/javarailways/core/util/TickManagerImpl.kt#L265)
