package work.art1st.javarailways.bukkit.extension.train

import work.art1st.javarailways.basic.api.operation.DoorSide
import work.art1st.javarailways.bukkit.BukkitPlugin
import work.art1st.javarailways.bukkit.behavior.TrainBehaviorActionDefinition
import work.art1st.javarailways.bukkit.behavior.CarOperationBatch
import work.art1st.javarailways.bukkit.behavior.tailForBehaviorAction
import work.art1st.javarailways.bukkit.config.TrainModelUpdatePolicy
import work.art1st.javarailways.bukkit.config.model.DriverControlEnd
import work.art1st.javarailways.bukkit.config.model.SavedTrainPackageSnapshot
import work.art1st.javarailways.bukkit.config.model.TrainActionConfig
import work.art1st.javarailways.bukkit.config.model.TrainControlConfig
import work.art1st.javarailways.bukkit.config.model.TrainResourceVersion
import work.art1st.javarailways.bukkit.extension.bukkitWorldData
import work.art1st.javarailways.bukkit.operation.RegionTrainOperationDispatcher
import work.art1st.javarailways.bukkit.persistence.TrainPackageSnapshotStore
import work.art1st.javarailways.core.api.physics.train.Train
import work.art1st.javarailways.core.api.threading.ThreadGuard
import work.art1st.javarailways.core.api.util.plugin.ExtensionData
import work.art1st.javarailways.core.api.util.plugin.SerializableExtensionData
import java.util.concurrent.CompletableFuture
import work.art1st.javarailways.core.api.physics.train.TrainExtension as CoreTrainExtension

@OptIn(ExtensionData::class)
val Train.rendererOrNull: TrainExtension?
    get() = BukkitPlugin.instanceOrNull()?.let { getExtensionDataOrNull<CoreTrainExtension>(it) as? TrainExtension }

val Train.renderer: TrainExtension
    get() = rendererOrNull ?: error("Train renderer 未注册到列车 $id 上")

sealed interface TrainModelOperationResult {
    data object Accepted : TrainModelOperationResult
    data class Rejected(val reason: String) : TrainModelOperationResult
}

/** Simulation-owner facade. JS and accepted effects belong to the captured car instances. */
class TrainExtension : CoreTrainExtension {
    lateinit var self: Train
    private var savedPackageName: String? = null
    private var savedPackageSnapshotHash: String? = null
    private var savedPackageSnapshot: SavedTrainPackageSnapshot? = null
    private var preparedPackageState = false

    override fun initialize(host: Train, savedExtensionData: Map<String, SerializableExtensionData>) {
        self = host
        if (preparedPackageState) return
        val state = savedExtensionData[BukkitPlugin.EXTENSION_ID] as? SavedTrainRenderState
        savedPackageName = state?.packageName
        savedPackageSnapshotHash = state?.packageSnapshotHash
    }

    private data class Target(val renderer: CarExtension, val tail: Boolean)

    private fun capture(): List<Target> {
        ThreadGuard.ensureMainThread("TrainExtension.captureBehaviorTargets")
        val controlTail = BukkitPlugin.INSTANCE.trainControlManager.operatingControlEndFor(self) == DriverControlEnd.TAIL
        return self.carsForOperation().map { car ->
            Target(car.carRenderer, car.tailForBehaviorAction(controlTail))
        }
    }

    fun executeDoorOperation(side: DoorSide, opening: Boolean, isPending: () -> Boolean = { true }): CompletableFuture<Unit> =
        broadcast(isPending = isPending) { target, done -> target.renderer.executeDoor(side, opening, target.tail, done) }

    /** Reset every captured car on its owning region before the train is restarted. */
    fun resetOperationalState(): CompletableFuture<Unit> {
        val captured = capture()
        val future = self.world.bukkitWorldData.trackModelOperation(CompletableFuture<Unit>())
        if (future.isDone) return future
        val dispatcher = RegionTrainOperationDispatcher(BukkitPlugin.INSTANCE)
        val calls = captured.map { target -> dispatcher.dispatch(target.renderer) { target.renderer.resetOperationalState() } }
        CompletableFuture.allOf(*calls.toTypedArray()).whenComplete { _, failure ->
            if (failure == null) future.complete(Unit) else future.completeExceptionally(failure)
        }
        return future
    }

    fun estimateDoorCloseDurationTicks(side: DoorSide): CompletableFuture<Long> {
        if (side == DoorSide.NONE) return CompletableFuture.completedFuture(0L)
        val captured = capture()
        val future = self.world.bukkitWorldData.trackModelOperation(CompletableFuture<Long>())
        if (future.isDone) return future
        val dispatcher = RegionTrainOperationDispatcher(BukkitPlugin.INSTANCE)
        val calls = captured.map { target -> dispatcher.dispatch(target.renderer) {
            target.renderer.estimateDoorCloseDurationTicks(side, target.tail)
        } }
        CompletableFuture.allOf(*calls.toTypedArray()).whenComplete { _, failure ->
            if (failure != null) future.completeExceptionally(failure)
            else future.complete(calls.maxOfOrNull { it.join() } ?: 0L)
        }
        return future
    }

    fun executeModelAction(name: String, isPending: () -> Boolean = { true }, hasControl: Boolean = true): CompletableFuture<Unit> =
        broadcast(isPending = isPending, customName = name, hasControl = hasControl) { target, done -> target.renderer.executeAction(name, target.tail, done) }

    fun callBehavior(method: String, args: List<Any?> = emptyList(), optional: Boolean = false): CompletableFuture<Unit> =
        broadcast { target, done -> target.renderer.executeBehavior(method, args, target.tail, done, optional) }

    fun applyAnimation(name: String, scene: String? = null): CompletableFuture<Unit> = broadcast { target, done ->
        val playback = target.renderer.executeAnimationTracked(name, scene)
        playback.whenComplete { _, failure -> done(if (failure == null) Result.success(Unit) else Result.failure(failure)) }
        if (playback.isCompletedExceptionally) TrainModelOperationResult.Rejected("car animation is unavailable: $name")
        else TrainModelOperationResult.Accepted
    }

    private fun broadcast(
        isPending: () -> Boolean = { true }, customName: String? = null, hasControl: Boolean = true,
        invoke: (Target, (Result<Unit>) -> Unit) -> TrainModelOperationResult
    ): CompletableFuture<Unit> {
        val captured = capture()
        val future = self.world.bukkitWorldData.trackModelOperation(CompletableFuture<Unit>())
        val dispatcher = RegionTrainOperationDispatcher(BukkitPlugin.INSTANCE)
        val targets = captured.map { target ->
            CarOperationBatch.Target(
                metadata = { dispatcher.dispatch(target.renderer) { target.renderer.behaviorActions(target.tail) } },
                execute = { done ->
                    dispatcher.dispatch(target.renderer) {
                        if (future.isDone || !isPending()) TrainModelOperationResult.Rejected("operation cancelled before car dispatch")
                        else invoke(target, done)
                    }
                }
            )
        }
        return CarOperationBatch.execute(targets, future, isPending, customName, hasControl)
    }

    /** Metadata executes on car owners, not the player's region. */
    fun loadBehaviorActions(): CompletableFuture<List<TrainBehaviorActionDefinition>> {
        val targets = capture()
        val future = self.world.bukkitWorldData.trackModelOperation(CompletableFuture<List<TrainBehaviorActionDefinition>>())
        if (future.isDone) return future
        val dispatcher = RegionTrainOperationDispatcher(BukkitPlugin.INSTANCE)
        val calls = targets.map { target -> dispatcher.dispatch(target.renderer) { target.renderer.behaviorActions(target.tail) } }
        CompletableFuture.allOf(*calls.toTypedArray()).whenComplete { _, failure ->
            if (failure != null) future.completeExceptionally(failure)
            else future.complete(calls.flatMap { it.join() }.groupBy { it.name }.values.map { entries ->
                entries.first().copy(executable = entries.all { it.executable }, requiresControl = entries.any { it.requiresControl })
            })
        }
        return future
    }

    /** Immutable YAML values; no Context initialization. Durations include every source car. */
    fun resolveActions(): Map<String, TrainActionConfig> {
        ThreadGuard.ensureMainThread("TrainExtension.resolveActions")
        return self.carsForOperation().flatMap { it.carRenderer.resolveActions().values }.groupBy { it.name }.mapValues { (_, entries) ->
            entries.first().copy(executable = entries.all { it.executable }, requiresControl = entries.any { it.requiresControl },
                animations = entries.flatMap { it.animations }, sounds = entries.flatMap { it.sounds })
        }
    }

    fun modelPackageName(): String? = resolvePackageName()

    fun bindCreatedResources(type: String, version: TrainResourceVersion) {
        savedPackageName = type
        savedPackageSnapshot = version.packageSnapshot
        savedPackageSnapshotHash = version.packageSnapshot.hash
    }

    fun resolveControl(): TrainControlConfig {
        val type = requireNotNull(resolvePackageName()) { "Train '${self.id}' has no creation template" }
        if (BukkitPlugin.INSTANCE.javaRailwaysConfig.trainModelUpdatePolicy == TrainModelUpdatePolicy.FOLLOW_PACKAGE)
            return BukkitPlugin.INSTANCE.modelManager.resourceVersion(type).packageSnapshot.control
        return requireNotNull(operationalSnapshot()) { "Train '${self.id}' has no creation-time configuration snapshot" }.control
    }

    private fun operationalSnapshot(): SavedTrainPackageSnapshot? {
        if (BukkitPlugin.INSTANCE.javaRailwaysConfig.trainModelUpdatePolicy != TrainModelUpdatePolicy.SNAPSHOT) return null
        savedPackageSnapshot?.let { return it }
        val hash = requireNotNull(savedPackageSnapshotHash) { "Train '${self.id}' has no creation-time configuration snapshot" }
        return requireNotNull(TrainPackageSnapshotStore.load(hash)) {
            "Pinned train package snapshot '$hash' is unavailable"
        }.also { savedPackageSnapshot = it }
    }

    private fun resolvePackageName(): String? = savedPackageName

    override fun splitBefore(carId: String, newId: String): CoreTrainExtension = TrainExtension().also {
        it.savedPackageName = savedPackageName
        it.savedPackageSnapshotHash = savedPackageSnapshotHash
        it.savedPackageSnapshot = savedPackageSnapshot
        it.preparedPackageState = true
    }
    override fun prepareLink(masterTrain: Train, removedTrain: Train, counterpart: CoreTrainExtension?): CoreTrainExtension =
        TrainExtension().also {
            it.savedPackageName = savedPackageName
            it.savedPackageSnapshotHash = savedPackageSnapshotHash
            it.savedPackageSnapshot = savedPackageSnapshot
            it.preparedPackageState = true
        }

    override fun save(): Pair<String, SerializableExtensionData> = BukkitPlugin.EXTENSION_ID to SavedTrainRenderState(
        packageName = resolvePackageName(),
        packageSnapshotHash = savedPackageSnapshotHash)
}
