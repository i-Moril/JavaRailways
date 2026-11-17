package work.art1st.javarailways.decorations.wire

import org.bukkit.plugin.Plugin
import work.art1st.javarailways.bukkit.api.model.ModelDefinition
import work.art1st.javarailways.bukkit.api.model.ModelHandle
import work.art1st.javarailways.bukkit.api.model.ModelPart
import work.art1st.javarailways.bukkit.api.model.ModelPose
import work.art1st.javarailways.bukkit.api.model.ModelPresentation
import work.art1st.javarailways.bukkit.api.model.ModelPresentationService
import java.nio.file.Path
import java.util.UUID
import java.util.concurrent.CancellationException
import java.util.concurrent.CompletableFuture
import java.util.concurrent.CompletionStage
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.RejectedExecutionException
import java.util.logging.Level
import kotlin.math.cos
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
     * Adds one default span without rebuilding existing models. The future confirms persistence and
     * accepted model submissions, not client display completion. Retirement before persistence is
     * accepted cancels this edit. Once accepted, save may finish after unload and restore next load.
     */
    fun createSpan(
        worldId: UUID,
        worldIdentity: Any,
        start: WirePoint,
        end: WirePoint,
    ): CompletionStage<WireSpanDefinition> {
        if (start == end) return CompletableFuture.failedFuture(IllegalArgumentException("Wire endpoints must be different"))
        val edit = SpanCreation()
        val entry = synchronized(lock) {
            worlds[worldId]?.takeIf { it.identity === worldIdentity && isCurrentLocked(it) }?.also {
                it.creations.add(edit)
            }
        } ?: return CompletableFuture.failedFuture(IllegalStateException("Wire decorations are unavailable for this world"))
        try {
            worker.execute { createSpan(entry, edit, start, end) }
        } catch (failure: RejectedExecutionException) {
            synchronized(lock) { entry.creations.remove(edit) }
            edit.result.completeExceptionally(failure)
        }
        return edit.result
    }

    private fun createSpan(entry: WorldEntry, edit: SpanCreation, start: WirePoint, end: WirePoint) {
        val acquired = arrayListOf<ModelHandle>()
        try {
            checkCurrent(entry)
            assetFailure?.let { throw IllegalStateException("Wire assets are unavailable", it) }
            val previous = checkNotNull(entry.definition) { "Wire definitions have not loaded successfully" }
            val captured = checkNotNull(assets) { "Wire assets have not been prepared" }
            val span = WireSpanDefinition(UUID.randomUUID().toString(), "default", start, end)
            val addition = WireWorldDefinition(entry.worldId, listOf(span), emptyList())
            val candidate = WireWorldDefinition(entry.worldId, previous.spans + span, previous.poles)
            publishModels(entry, prepareModels(entry, addition, captured), acquired)
            synchronized(lock) {
                checkCurrentLocked(entry)
                edit.saving = true
            }
            // Acceptance above is the commit boundary. Never hold the lifecycle lock during IO.
            saveWorld(candidate)
            entry.definition = candidate
            edit.result.complete(span)
        } catch (failure: Throwable) {
            val rollback = synchronized(lock) { acquired.filter { entry.handles.remove(it) } }
            release(RetiredWorld(null, rollback, emptyList()))?.let(failure::addSuppressed)
            edit.result.completeExceptionally(failure)
        } finally {
            synchronized(lock) { entry.creations.remove(edit) }
        }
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

    private fun publishModels(entry: WorldEntry, prepared: List<PreparedModel>, acquired: MutableList<ModelHandle>) {
        for (model in prepared) {
            checkCurrent(entry)
            // create allocates no entities. A create that races retirement is closed before submit.
            val handle = presentations.create(owner, entry.worldId, model.id, model.definition)
            val accepted = synchronized(lock) {
                if (isCurrentLocked(entry)) {
                    entry.handles.add(handle)
                    acquired.add(handle)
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
                        val localItem = ModelPart.Item(ModelPose.IDENTITY, item.scale(), item.appearance(), item.animations())
                        prepared.add(PreparedModel(
                            "wires:span:${span.id}:leaf:$index",
                            ModelDefinition(listOf(localItem)),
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
        return RetiredWorld(entry.scripts, entry.handles.toList(), entry.creations.filter { !it.saving }).also {
            entry.scripts = null
            entry.handles.clear()
        }
    }

    private fun release(world: RetiredWorld): Throwable? {
        var first: Throwable? = null
        fun attempt(close: () -> Unit) {
            try { close() } catch (failure: Throwable) {
                if (first == null) first = failure else if (first !== failure) first.addSuppressed(failure)
            }
        }
        world.creations.forEach { it.result.completeExceptionally(CancellationException("Wire world was retired before save acceptance")) }
        world.scripts?.let { attempt(it::close) }
        world.handles.forEach { attempt(it::close) }
        return first
    }

    private class WorldEntry(val worldId: UUID, val identity: Any, val name: String) {
        var retired = false
        var scripts: WireScriptRuntime? = null
        val handles = arrayListOf<ModelHandle>()
        val creations = arrayListOf<SpanCreation>()
        // Definition is confined to the same worker that loads and serializes edits.
        var definition: WireWorldDefinition? = null
    }

    private class SpanCreation {
        val result = CompletableFuture<WireSpanDefinition>()
        var saving = false // Guarded by the runtime lifetime lock.
    }

    private data class RetiredWorld(
        val scripts: WireScriptRuntime?,
        val handles: List<ModelHandle>,
        val creations: List<SpanCreation>,
    )
    private data class PreparedModel(
        val id: String,
        val definition: ModelDefinition,
        val pose: ModelPose,
        val scenes: Map<String, String>,
    )
}
