package work.art1st.javarailways.decorations.wire

import org.bukkit.plugin.Plugin
import work.art1st.javarailways.bukkit.api.model.ModelDefinition
import work.art1st.javarailways.bukkit.api.model.ModelHandle
import work.art1st.javarailways.bukkit.api.model.ModelPart
import work.art1st.javarailways.bukkit.api.model.ModelPose
import work.art1st.javarailways.bukkit.api.model.ModelPresentation
import work.art1st.javarailways.bukkit.api.model.ModelPresentationService
import work.art1st.javarailways.bukkit.api.model.ModelRay
import work.art1st.javarailways.bukkit.api.model.ModelSelectionBox
import java.nio.file.Path
import java.util.UUID
import java.util.concurrent.CancellationException
import java.util.concurrent.CompletableFuture
import java.util.concurrent.CompletionStage
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.RejectedExecutionException
import java.util.logging.Level
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

/** Static decorations with serialized author edits. Bukkit worlds are only opaque lifetime tokens. */
internal class WireWorldRuntime(
    private val owner: Plugin,
    private val dataFolder: Path,
    private val presentations: ModelPresentationService,
    private val installDefaults: () -> Unit,
    private val worker: ExecutorService = Executors.newSingleThreadExecutor { action ->
        Thread(action, "Decorations-wire-loader").apply { isDaemon = true }
    },
    private val loadAssets: () -> WireAssets = { WireAssets.load(dataFolder) },
    private val loadWorld: (UUID) -> WireWorldDefinition? = WireWorldStore(dataFolder)::load,
    private val saveWorld: (WireWorldDefinition) -> Unit = WireWorldStore(dataFolder)::save,
    private val report: (String, Throwable) -> Unit = { message, failure ->
        owner.logger.log(Level.WARNING, message, failure)
    },
) : AutoCloseable {
    private val lock = Any()
    private val worlds = hashMapOf<UUID, WorldEntry>()
    private val cleanup = CompletableFuture<Void>()
    private var started = false
    private var stopped = false

    // Only the owned worker accesses these captured resources.
    private var assets: WireAssets? = null
    private var assetFailure: Throwable? = null

    fun start() {
        synchronized(lock) {
            check(!started && !stopped) { "Wire world runtime has already started or stopped" }
            started = true
        }
        worker.execute {
            if (isStopped()) return@execute
            try {
                installDefaults()
                assets = loadAssets()
            } catch (failure: Throwable) {
                assetFailure = failure
                report("Failed to prepare Decorations wire assets; wire decorations are unavailable", failure)
            }
        }
    }

    /** Called with the world's ID/name captured on its Bukkit lifecycle boundary. */
    fun install(worldId: UUID, worldIdentity: Any, worldName: String) {
        var previous: RetiredWorld? = null
        val entry = synchronized(lock) {
            if (stopped) return
            check(started) { "Wire world runtime has not started" }
            val existing = worlds[worldId]
            if (existing?.identity === worldIdentity) return
            if (existing != null) previous = retireLocked(existing)
            WorldEntry(worldId, worldIdentity, worldName).also { worlds[worldId] = it }
        }
        previous?.let { release(it)?.let { failure -> report("Failed to retire replaced wire world '$worldName'", failure) } }
        try {
            worker.execute { prepareAndRender(entry) }
        } catch (failure: RejectedExecutionException) {
            failWorld(entry, failure)
        }
    }

    fun remove(worldId: UUID, worldIdentity: Any) {
        val retired = synchronized(lock) {
            val entry = worlds[worldId] ?: return
            if (entry.identity !== worldIdentity) return
            worlds.remove(worldId)
            retireLocked(entry)
        }
        release(retired)?.let { failure -> report("Failed to retire wire decorations for world $worldId", failure) }
    }

    /**
     * Adds one default span using start/end as lower contact-wire reference points. The generated
     * first rod determines the vertical lift needed for its lower cross-section corners to meet
     * those references; the saved endpoints remain actual contact centerline coordinates. Models
     * are regenerated from those saved coordinates before publication, without rebuilding old spans.
     * The future confirms persistence and accepted model submissions, not client display completion.
     * Retirement before persistence acceptance cancels this edit. Once accepted, save may finish
     * after unload and restore next load. Existing saved coordinates are never compensated again.
     */
    fun createSpan(
        worldId: UUID,
        worldIdentity: Any,
        start: WirePoint,
        end: WirePoint,
    ): CompletionStage<WireSpanDefinition> {
        if (start == end) return CompletableFuture.failedFuture(IllegalArgumentException("Wire endpoints must be different"))
        return enqueueEdit(worldId, worldIdentity) { entry, edit -> createSpan(entry, edit, start, end) }
    }

    /**
     * Removes the whole span owning the nearest picked wire leaf, or returns null for no owned span.
     * Success confirms persistence and handle close requests, not entity or client acknowledgment.
     * Save acceptance has the same retirement boundary as creation; cleanup failures are reported
     * separately because a committed deletion must not be rolled back or presented as a failed save.
     */
    fun deleteSpan(worldId: UUID, worldIdentity: Any, ray: ModelRay): CompletionStage<WireSpanDefinition?> =
        enqueueEdit(worldId, worldIdentity) { entry, edit -> deleteSpan(entry, edit, ray) }

    private fun <T> enqueueEdit(
        worldId: UUID,
        worldIdentity: Any,
        action: (WorldEntry, PendingEdit<T>) -> Unit,
    ): CompletionStage<T> {
        val edit = PendingEdit<T>()
        val entry = synchronized(lock) {
            worlds[worldId]?.takeIf { it.identity === worldIdentity && isCurrentLocked(it) }?.also {
                it.edits.add(edit)
            }
        } ?: return CompletableFuture.failedFuture(IllegalStateException("Wire decorations are unavailable for this world"))
        try {
            worker.execute {
                try { action(entry, edit) }
                finally { synchronized(lock) { entry.edits.remove(edit) } }
            }
        } catch (failure: RejectedExecutionException) {
            synchronized(lock) { entry.edits.remove(edit) }
            edit.result.completeExceptionally(failure)
        }
        return edit.result
    }

    private fun deleteSpan(entry: WorldEntry, edit: PendingEdit<WireSpanDefinition?>, ray: ModelRay) {
        try {
            checkCurrent(entry)
            val previous = checkNotNull(entry.definition) { "Wire definitions have not loaded successfully" }
            val pick = presentations.pick(owner, entry.worldId, ray).orElse(null)
            val spanId = synchronized(lock) {
                checkCurrentLocked(entry)
                entry.models.firstOrNull { it.id == pick?.objectId() }?.spanId
            }
            val selected = previous.spans.firstOrNull { it.id == spanId }
            if (selected == null) {
                edit.result.complete(null)
                return
            }
            val candidate = WireWorldDefinition(entry.worldId, previous.spans.filterNot { it.id == selected.id }, previous.poles)
            synchronized(lock) {
                checkCurrentLocked(entry)
                edit.saving = true
            }
            saveWorld(candidate)
            entry.definition = candidate
            val removed = synchronized(lock) {
                entry.models.filter { it.spanId == selected.id }.also { entry.models.removeAll(it.toSet()) }
            }
            val cleanupFailure = release(RetiredWorld(null, removed.map { it.handle }, emptyList()))
            edit.result.complete(selected)
            cleanupFailure?.let { report("Deleted wire span '${selected.id}' in world ${entry.worldId}, but model cleanup failed", it) }
        } catch (failure: Throwable) {
            edit.result.completeExceptionally(failure)
        }
    }

    private fun createSpan(entry: WorldEntry, edit: PendingEdit<WireSpanDefinition>, start: WirePoint, end: WirePoint) {
        val acquired = arrayListOf<OwnedModel>()
        try {
            checkCurrent(entry)
            assetFailure?.let { throw IllegalStateException("Wire assets are unavailable", it) }
            val previous = checkNotNull(entry.definition) { "Wire definitions have not loaded successfully" }
            val captured = checkNotNull(assets) { "Wire assets have not been prepared" }
            val requested = WireSpanDefinition(UUID.randomUUID().toString(), "default", start, end)
            var prepared = prepareModels(entry, WireWorldDefinition(entry.worldId, listOf(requested), emptyList()), captured)
            val lift = contactBottomLift(prepared.firstOrNull())
            val span = if (lift == 0.0) requested else requested.copy(
                start = start.copy(y = start.y + lift), end = end.copy(y = end.y + lift),
            )
            if (lift != 0.0) {
                // Generate from the canonical saved centerline, including absolute-height scripts.
                prepared = prepareModels(entry, WireWorldDefinition(entry.worldId, listOf(span), emptyList()), captured)
            }
            val candidate = WireWorldDefinition(entry.worldId, previous.spans + span, previous.poles)
            publishModels(entry, prepared, acquired)
            synchronized(lock) {
                checkCurrentLocked(entry)
                edit.saving = true
            }
            // Acceptance above is the commit boundary. Never hold the lifecycle lock during IO.
            saveWorld(candidate)
            entry.definition = candidate
            edit.result.complete(span)
        } catch (failure: Throwable) {
            val rollback = synchronized(lock) { acquired.filter { entry.models.remove(it) }.map { it.handle } }
            release(RetiredWorld(null, rollback, emptyList()))?.let(failure::addSuppressed)
            edit.result.completeExceptionally(failure)
        }
    }

    /** The default script emits its centered contact rod first; empty output has no lower surface. */
    private fun contactBottomLift(contact: PreparedModel?): Double {
        if (contact == null) return 0.0
        val scale = (contact.definition.parts().single() as ModelPart.Item).scale()
        val pose = contact.pose
        // Local X/Z are 1/16 block wide. Project their half-extents onto world Y;
        // longitudinal Y contributes to endpoint position, not cross-section thickness.
        val xToY = 2.0 * (pose.rotationX() * pose.rotationY() + pose.rotationZ() * pose.rotationW())
        val zToY = 2.0 * (pose.rotationY() * pose.rotationZ() - pose.rotationX() * pose.rotationW())
        return abs(xToY) * scale.x() / 32.0 + abs(zToY) * scale.z() / 32.0
    }

    private fun prepareAndRender(entry: WorldEntry) {
        if (!isCurrent(entry) || assetFailure != null) return
        try {
            val definition = loadWorld(entry.worldId) ?: WireWorldDefinition(entry.worldId, emptyList(), emptyList())
            if (!isCurrent(entry)) return
            val captured = checkNotNull(assets) { "Wire assets have not been prepared" }
            publishModels(entry, prepareModels(entry, definition, captured), arrayListOf())
            entry.definition = definition
        } catch (failure: Throwable) {
            failWorld(entry, failure)
        }
    }

    private fun publishModels(entry: WorldEntry, prepared: List<PreparedModel>, acquired: MutableList<OwnedModel>) {
        for (model in prepared) {
            checkCurrent(entry)
            // create allocates no entities. A create that races retirement is closed before submit.
            val handle = presentations.create(owner, entry.worldId, model.id, model.definition)
            val accepted = synchronized(lock) {
                if (isCurrentLocked(entry)) {
                    val owned = OwnedModel(model.id, model.spanId, handle)
                    entry.models.add(owned)
                    acquired.add(owned)
                    true
                } else false
            }
            if (!accepted) {
                try {
                    handle.close()
                } catch (failure: Throwable) {
                    report("Failed to retire late wire model '${model.id}' for world ${entry.worldId}", failure)
                }
                throw CancellationException("Wire world ${entry.worldId} was retired")
            }
            handle.submit(ModelPresentation(0, model.pose, model.scenes))
        }
    }

    private fun prepareModels(
        entry: WorldEntry,
        definition: WireWorldDefinition,
        captured: WireAssets,
    ): List<PreparedModel> {
        val prepared = arrayListOf<PreparedModel>()
        if (definition.spans.isNotEmpty()) {
            val scripts = WireScriptRuntime(captured.scripts)
            val accepted = synchronized(lock) {
                if (isCurrentLocked(entry)) {
                    entry.scripts = scripts
                    true
                } else false
            }
            if (!accepted) {
                scripts.close()
                return emptyList()
            }
            var generationFailure: Throwable? = null
            try {
                for (span in definition.spans) {
                    if (!isCurrent(entry)) break
                    val items = scripts.generate(span.script, span.start, span.end)
                    items.forEachIndexed { index, item ->
                        val scale = item.scale()
                        val localItem = ModelPart.Item(ModelPose.IDENTITY, scale, item.appearance(), item.animations())
                        // The centered rod is one block along local Y and 1/16 block across X/Z.
                        // Widen only its authored edit volume so thin wires remain easy to target.
                        val halfX = max(0.15, abs(scale.x()) / 32.0)
                        val halfY = max(0.15, abs(scale.y()) / 2.0)
                        val halfZ = max(0.15, abs(scale.z()) / 32.0)
                        prepared.add(PreparedModel(
                            "wires:span:${span.id}:leaf:$index",
                            span.id,
                            ModelDefinition(listOf(localItem), listOf(ModelSelectionBox(-halfX, -halfY, -halfZ, halfX, halfY, halfZ))),
                            item.pose(),
                            emptyMap(),
                        ))
                    }
                }
            } catch (failure: Throwable) {
                generationFailure = failure
                throw failure
            } finally {
                synchronized(lock) { if (entry.scripts === scripts) entry.scripts = null }
                try {
                    scripts.close()
                } catch (failure: Throwable) {
                    if (generationFailure == null) throw failure
                    generationFailure.addSuppressed(failure)
                }
            }
        }
        if (!isCurrent(entry)) return emptyList()
        definition.poles.forEach { pole ->
            val model = requireNotNull(captured.poles[pole.model]) {
                "Wire pole '${pole.id}' references missing model '${pole.model}'"
            }
            val halfYaw = Math.toRadians(pole.yawDegrees) / 2.0
            prepared.add(PreparedModel(
                "wires:pole:${pole.id}",
                null,
                model.definition(),
                ModelPose(pole.position.x, pole.position.y, pole.position.z, 0.0, sin(halfYaw), 0.0, cos(halfYaw)),
                model.defaultScenes(),
            ))
        }
        return prepared
    }

    private fun failWorld(entry: WorldEntry, failure: Throwable) {
        val retired = synchronized(lock) {
            if (!isCurrentLocked(entry)) return
            retireLocked(entry)
        }
        release(retired)?.let(failure::addSuppressed)
        report("Failed to render wire decorations for world '${entry.name}' (${entry.worldId}); definitions were preserved", failure)
    }

    /** Retire first; the final worker action observes public owner cleanup after every create has ended. */
    fun closeAsync(): CompletionStage<Void> {
        val retired = synchronized(lock) {
            if (stopped) return cleanup
            stopped = true
            worlds.values.map(::retireLocked).also { worlds.clear() }
        }
        var releaseFailure: Throwable? = null
        retired.forEach { world ->
            release(world)?.let { failure ->
                if (releaseFailure == null) releaseFailure = failure else releaseFailure.addSuppressed(failure)
            }
        }
        val initialFailure = releaseFailure
        try {
            worker.execute {
                assets = null
                assetFailure = null
                try {
                    presentations.closeOwner(owner).whenComplete { _, failure -> completeCleanup(initialFailure, failure) }
                } catch (failure: Throwable) {
                    completeCleanup(initialFailure, failure)
                }
            }
        } catch (failure: RejectedExecutionException) {
            completeCleanup(initialFailure, failure)
        } finally {
            worker.shutdown()
        }
        return cleanup
    }

    override fun close() { closeAsync() }

    private fun completeCleanup(initialFailure: Throwable?, failure: Throwable?) {
        if (initialFailure == null && failure == null) cleanup.complete(null)
        else {
            val result = initialFailure ?: failure!!
            if (initialFailure != null && failure != null && failure !== initialFailure) result.addSuppressed(failure)
            cleanup.completeExceptionally(result)
        }
    }

    private fun isStopped(): Boolean = synchronized(lock) { stopped }
    private fun isCurrent(entry: WorldEntry): Boolean = synchronized(lock) { isCurrentLocked(entry) }
    private fun isCurrentLocked(entry: WorldEntry): Boolean = !stopped && !entry.retired && worlds[entry.worldId] === entry
    private fun checkCurrent(entry: WorldEntry) = synchronized(lock) { checkCurrentLocked(entry) }
    private fun checkCurrentLocked(entry: WorldEntry) {
        if (!isCurrentLocked(entry)) throw CancellationException("Wire world ${entry.worldId} was retired")
    }

    private fun retireLocked(entry: WorldEntry): RetiredWorld {
        entry.retired = true
        return RetiredWorld(entry.scripts, entry.models.map { it.handle }, entry.edits.filter { !it.saving }).also {
            entry.scripts = null
            entry.models.clear()
        }
    }

    private fun release(world: RetiredWorld): Throwable? {
        var first: Throwable? = null
        fun attempt(close: () -> Unit) {
            try { close() } catch (failure: Throwable) {
                if (first == null) first = failure else if (first !== failure) first.addSuppressed(failure)
            }
        }
        world.edits.forEach { it.result.completeExceptionally(CancellationException("Wire world was retired before save acceptance")) }
        world.scripts?.let { attempt(it::close) }
        world.handles.forEach { attempt(it::close) }
        return first
    }

    private class WorldEntry(val worldId: UUID, val identity: Any, val name: String) {
        var retired = false
        var scripts: WireScriptRuntime? = null
        val models = arrayListOf<OwnedModel>()
        val edits = arrayListOf<PendingEdit<*>>()
        // Definition is confined to the same worker that loads and serializes edits.
        var definition: WireWorldDefinition? = null
    }

    private class PendingEdit<T> {
        val result = CompletableFuture<T>()
        var saving = false // Guarded by the runtime lifetime lock.
    }

    private data class RetiredWorld(
        val scripts: WireScriptRuntime?,
        val handles: List<ModelHandle>,
        val edits: List<PendingEdit<*>>,
    )
    private class OwnedModel(val id: String, val spanId: String?, val handle: ModelHandle)
    private data class PreparedModel(
        val id: String,
        val spanId: String?,
        val definition: ModelDefinition,
        val pose: ModelPose,
        val scenes: Map<String, String>,
    )
}
