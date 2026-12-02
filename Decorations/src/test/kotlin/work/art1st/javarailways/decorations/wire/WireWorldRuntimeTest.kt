package work.art1st.javarailways.decorations.wire

import org.bukkit.Material
import org.bukkit.World
import org.bukkit.entity.Player
import org.bukkit.event.EventPriority
import org.bukkit.event.world.WorldLoadEvent
import org.bukkit.event.world.WorldUnloadEvent
import org.bukkit.plugin.EventExecutor
import org.bukkit.plugin.Plugin
import org.bukkit.plugin.RegisteredListener
import org.junit.jupiter.api.Assertions.*
import org.joml.Quaterniond
import org.joml.Vector3d
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import work.art1st.javarailways.bukkit.api.model.EditorModelHighlightHandle
import work.art1st.javarailways.bukkit.api.model.ItemAppearance
import work.art1st.javarailways.bukkit.api.model.ModelAnimation
import work.art1st.javarailways.bukkit.api.model.ModelDefinition
import work.art1st.javarailways.bukkit.api.model.ModelHandle
import work.art1st.javarailways.bukkit.api.model.ModelPart
import work.art1st.javarailways.bukkit.api.model.ModelPick
import work.art1st.javarailways.bukkit.api.model.ModelPose
import work.art1st.javarailways.bukkit.api.model.ModelPresentation
import work.art1st.javarailways.bukkit.api.model.ModelPresentationService
import work.art1st.javarailways.bukkit.api.model.ModelRay
import work.art1st.javarailways.bukkit.api.model.ModelScale
import work.art1st.javarailways.bukkit.api.model.ModelSelectionBox
import work.art1st.javarailways.bukkit.api.model.asset.CompiledModelAsset
import work.art1st.javarailways.bukkit.api.model.asset.ModelAssetPlacement
import java.io.IOException
import java.lang.reflect.Proxy
import java.nio.file.Files
import java.nio.file.Path
import java.util.Optional
import java.util.UUID
import java.util.concurrent.AbstractExecutorService
import java.util.concurrent.CancellationException
import java.util.concurrent.CompletableFuture
import java.util.concurrent.CompletionStage
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.CountDownLatch
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.RejectedExecutionException
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.sqrt

class WireWorldRuntimeTest {
    @TempDir lateinit var folder: Path
    private val owner = proxy<Plugin> { name -> if (name == "isEnabled") true else null }
    private val failures = CopyOnWriteArrayList<Pair<String, Throwable>>()

    @Test fun `capture and generation run once on worker with world roots and compiled pole defaults`() {
        val worker = ControlledWorker()
        val models = RecordingModels()
        val worldId = UUID.randomUUID()
        val identity = Any()
        val span = WireSpanDefinition("east", "default", WirePoint(10.0, 65.0, 20.0), WirePoint(70.0, 68.0, 40.0))
        val pole = WirePoleDefinition("pillar", "default", WirePoint(11.0, 60.0, 21.0), 90.0)
        val poleAsset = poleAsset()
        var installedDefaults = 0
        var capturedAssets = 0
        var loadedWorlds = 0
        val runtime = runtime(worker, models,
            loadWorld = {
                assertTrue(worker.running)
                loadedWorlds++
                WireWorldDefinition(worldId, listOf(span), listOf(pole))
            },
            installDefaults = { assertTrue(worker.running); installedDefaults++ },
            loadAssets = { assertTrue(worker.running); capturedAssets++; WireAssets(mapOf("default" to SCRIPT), mapOf("default" to poleAsset)) },
        )
        try {
            runtime.start()
            runtime.install(worldId, identity, "test")
            assertEquals(0, installedDefaults)
            assertEquals(0, loadedWorlds)
            worker.drain()
            assertEquals(1, installedDefaults)
            assertEquals(1, capturedAssets)
            assertEquals(1, loadedWorlds)
            assertEquals(listOf("wires:span:east:leaf:0", "wires:span:east:leaf:1", "wires:pole:pillar"), models.created.map { it.id })
            models.created.take(2).forEach { handle ->
                assertEquals(ModelPose.IDENTITY, handle.definition.parts().single().pose())
                assertEquals(1, handle.presentations.size)
                assertEquals(0L, handle.presentations.single().revision())
            }
            assertEquals(ModelPose(10.0, 65.0, 20.0, 0.0, 0.0, 0.0, 1.0), models.created[0].presentations.single().transform())
            assertEquals(ModelPose(70.0, 68.0, 40.0, 0.0, 0.0, 0.0, 1.0), models.created[1].presentations.single().transform())
            val polePresentation = models.created.last().presentations.single()
            assertSame(poleAsset.definition(), models.created.last().definition)
            assertEquals(poleAsset.defaultScenes(), polePresentation.animationScenes())
            assertEquals(11.0, polePresentation.transform().x())
            assertEquals(sqrt(0.5), polePresentation.transform().rotationY(), 1e-12)
            assertEquals(sqrt(0.5), polePresentation.transform().rotationW(), 1e-12)
            runtime.install(worldId, identity, "test")
            worker.drain()
            assertEquals(1, loadedWorlds)
            assertEquals(3, models.created.size)
            assertTrue(failures.isEmpty())
        } finally {
            runtime.closeAsync()
            worker.drain()
        }
        assertTrue(models.created.all { it.closed })
        assertEquals(1, models.ownerCloseCalls.get())
        assertTrue(worker.isShutdown)
    }

    @Test fun `absent world stays empty and damaged or unresolved author files remain untouched`() {
        val worker = ControlledWorker()
        val models = RecordingModels()
        val damaged = UUID.randomUUID()
        val missingScript = UUID.randomUUID()
        val missingPole = UUID.randomUUID()
        val directory = Files.createDirectories(folder.resolve("worlds"))
        val damagedPath = directory.resolve("$damaged.json")
        val damagedText = "{broken author input"
        Files.writeString(damagedPath, damagedText)
        val store = WireWorldStore(folder)
        store.save(WireWorldDefinition(missingScript, listOf(span("unknown")), emptyList()))
        store.save(WireWorldDefinition(missingPole, listOf(span()), listOf(WirePoleDefinition("pole", "unknown", WirePoint(0.0, 0.0, 0.0), 0.0))))
        val scriptText = Files.readString(directory.resolve("$missingScript.json"))
        val poleText = Files.readString(directory.resolve("$missingPole.json"))
        val runtime = runtime(worker, models, store::load)
        try {
            runtime.start()
            runtime.install(UUID.randomUUID(), Any(), "absent")
            runtime.install(damaged, Any(), "damaged")
            runtime.install(missingScript, Any(), "missing script")
            runtime.install(missingPole, Any(), "missing pole")
            worker.drain()
            assertTrue(models.created.isEmpty()) // Missing pole is detected before any prepared wire is installed.
            assertEquals(3, failures.size)
            assertTrue(failures.any { it.first.contains(damaged.toString()) })
            assertTrue(failures.any { it.second.message.orEmpty().contains("unknown wire script") })
            assertTrue(failures.any { it.second.message.orEmpty().contains("missing model") })
            assertEquals(damagedText, Files.readString(damagedPath))
            assertEquals(scriptText, Files.readString(directory.resolve("$missingScript.json")))
            assertEquals(poleText, Files.readString(directory.resolve("$missingPole.json")))
        } finally {
            runtime.closeAsync()
            worker.drain()
        }
    }

    @Test fun `late definition load cannot publish into another world instance with the same UUID`() {
        val worker = ControlledWorker()
        val models = RecordingModels()
        val worldId = UUID.randomUUID()
        val oldWorld = Any()
        val newWorld = Any()
        var calls = 0
        lateinit var runtime: WireWorldRuntime
        runtime = runtime(worker, models, loadWorld = {
            calls++
            if (calls == 1) {
                runtime.remove(worldId, oldWorld)
                runtime.install(worldId, newWorld, "new")
                WireWorldDefinition(worldId, listOf(span(startX = -100.0)), emptyList())
            } else WireWorldDefinition(worldId, listOf(span(startX = 100.0)), emptyList())
        })
        try {
            runtime.start()
            runtime.install(worldId, oldWorld, "old")
            worker.drain()
            assertEquals(2, calls)
            assertEquals(2, models.created.size)
            assertEquals(100.0, models.created.first().presentations.single().transform().x())
            runtime.remove(worldId, oldWorld)
            assertTrue(models.created.none { it.closed })
            runtime.remove(worldId, newWorld)
            assertTrue(models.created.all { it.closed })
            assertTrue(failures.isEmpty())
        } finally {
            runtime.closeAsync()
            worker.drain()
        }
    }

    @Test fun `asset preparation failure is reported once without loading worlds or inventing fallback models`() {
        val worker = ControlledWorker()
        val models = RecordingModels()
        val failure = IOException("pole asset cannot be read")
        val runtime = runtime(worker, models,
            loadWorld = { error("World input must not be loaded after asset capture failed") },
            loadAssets = { throw failure },
        )
        try {
            runtime.start()
            runtime.install(UUID.randomUUID(), Any(), "one")
            runtime.install(UUID.randomUUID(), Any(), "two")
            worker.drain()
            assertSame(failure, failures.single().second)
            assertTrue(models.created.isEmpty())
        } finally {
            runtime.closeAsync()
            worker.drain()
        }
        assertEquals(1, models.ownerCloseCalls.get())
    }

    @Test fun `create returning after retirement is closed before submission and new world still renders`() {
        val worker = ControlledWorker()
        val models = RecordingModels()
        val worldId = UUID.randomUUID()
        val oldWorld = Any()
        val newWorld = Any()
        val runtime = runtime(worker, models, { WireWorldDefinition(worldId, listOf(span()), emptyList()) })
        models.beforeCreateReturns = { handle ->
            if (models.created.size == 1) {
                runtime.remove(worldId, oldWorld)
                runtime.install(worldId, newWorld, "new")
                assertFalse(handle.closed)
            }
        }
        try {
            runtime.start()
            runtime.install(worldId, oldWorld, "old")
            worker.drain()
            assertEquals(3, models.created.size)
            assertTrue(models.created.first().closed)
            assertTrue(models.created.first().presentations.isEmpty())
            assertTrue(models.created.drop(1).all { !it.closed && it.presentations.size == 1 })
            assertTrue(failures.isEmpty())
        } finally {
            runtime.closeAsync()
            worker.drain()
        }
    }

    @Test fun `unregistered host world rejects this load and cleans partial models without retry`() {
        val worker = ControlledWorker()
        val models = RecordingModels()
        val failure = IllegalStateException("World is not registered")
        models.failCreateAt = 2
        models.createFailure = failure
        val worldId = UUID.randomUUID()
        val identity = Any()
        var loads = 0
        val runtime = runtime(worker, models, { loads++; WireWorldDefinition(worldId, listOf(span()), emptyList()) })
        try {
            runtime.start()
            runtime.install(worldId, identity, "world")
            worker.drain()
            assertEquals(1, models.created.size)
            assertTrue(models.created.single().closed)
            assertSame(failure, failures.single().second)
            runtime.install(worldId, identity, "world")
            worker.drain()
            assertEquals(1, loads)
            assertEquals(2, models.createCalls.get())
        } finally {
            runtime.closeAsync()
            worker.drain()
        }
    }

    @Test fun `cleanup attempts every handle after submit failure even if an earlier close fails`() {
        val worker = ControlledWorker()
        val models = RecordingModels()
        val worldId = UUID.randomUUID()
        val submitFailure = IllegalArgumentException("submit failed")
        val closeFailure = IOException("first close failed")
        models.beforeCreateReturns = { handle ->
            when (models.created.size) {
                1 -> handle.closeFailure = closeFailure
                2 -> handle.submitFailure = submitFailure
            }
        }
        val runtime = runtime(worker, models, { WireWorldDefinition(worldId, listOf(span()), emptyList()) })
        try {
            runtime.start()
            runtime.install(worldId, Any(), "world")
            worker.drain()
            assertTrue(models.created.all { it.closed })
            assertSame(submitFailure, failures.single().second)
            assertEquals(listOf(closeFailure), submitFailure.suppressed.toList())
        } finally {
            runtime.closeAsync()
            worker.drain()
        }
    }

    @Test fun `disable waits asynchronously for late create retirement and public cleanup completion`() {
        val worker = Executors.newSingleThreadExecutor()
        val models = RecordingModels()
        val enteredCreate = CountDownLatch(1)
        val returnCreate = CountDownLatch(1)
        models.ownerCleanup = CompletableFuture()
        models.beforeCreateReturns = {
            enteredCreate.countDown()
            check(returnCreate.await(20, TimeUnit.SECONDS))
        }
        val worldId = UUID.randomUUID()
        val runtime = runtime(worker, models, { WireWorldDefinition(worldId, listOf(span()), emptyList()) })
        try {
            runtime.start()
            runtime.install(worldId, Any(), "world")
            assertTrue(enteredCreate.await(20, TimeUnit.SECONDS))
            val cleanup = runtime.closeAsync().toCompletableFuture()
            assertFalse(cleanup.isDone)
            assertEquals(0, models.ownerCloseCalls.get())
            returnCreate.countDown()
            assertTrue(models.ownerCloseEntered.await(20, TimeUnit.SECONDS))
            assertTrue(models.created.single().closed)
            assertTrue(models.created.single().presentations.isEmpty())
            assertFalse(cleanup.isDone)
            models.ownerCleanup.complete(null)
            cleanup.get(20, TimeUnit.SECONDS)
            assertSame(cleanup, runtime.closeAsync().toCompletableFuture())
            assertEquals(1, models.ownerCloseCalls.get())
        } finally {
            returnCreate.countDown()
            models.ownerCleanup.complete(null)
            runtime.closeAsync()
            assertTrue(worker.awaitTermination(20, TimeUnit.SECONDS))
        }
    }

    @Test fun `Bukkit listener restores load and ignores cancelled unload using exact world tokens`() {
        val worker = ControlledWorker()
        val models = RecordingModels()
        val worldId = UUID.randomUUID()
        val runtime = runtime(worker, models, { WireWorldDefinition(worldId, listOf(span()), emptyList()) })
        val world = proxy<World> { name ->
            assertFalse(worker.running) // Worker must never dereference the captured Bukkit object.
            when (name) { "getUID" -> worldId; "getName" -> "world"; else -> null }
        }
        val listener = WireWorldLifecycleListener(runtime)
        val unload = RegisteredListener(listener,
            EventExecutor { _, event -> listener.onWorldUnload(event as WorldUnloadEvent) },
            EventPriority.MONITOR, owner, true,
        )
        try {
            runtime.start()
            listener.onWorldLoad(WorldLoadEvent(world))
            worker.drain()
            assertEquals(2, models.created.size)
            unload.callEvent(WorldUnloadEvent(world).apply { isCancelled = true })
            assertTrue(models.created.none { it.closed })
            unload.callEvent(WorldUnloadEvent(world))
            assertTrue(models.created.all { it.closed })
        } finally {
            runtime.closeAsync()
            worker.drain()
        }
    }

    @Test fun `public asynchronous cleanup failure remains visible on repeated disable`() {
        val worker = ControlledWorker()
        val models = RecordingModels()
        val failure = IOException("region deletion failed")
        models.ownerCleanup = CompletableFuture.failedFuture(failure)
        val runtime = runtime(worker, models, { null })
        runtime.start()
        val cleanup = runtime.closeAsync().toCompletableFuture()
        worker.drain()
        val observed = org.junit.jupiter.api.assertThrows<java.util.concurrent.CompletionException> { cleanup.join() }
        assertSame(failure, observed.cause)
        assertSame(cleanup, runtime.closeAsync().toCompletableFuture())
        assertEquals(1, models.ownerCloseCalls.get())
    }

    @Test fun `queued creations append to worker definition and leave existing spans poles and handles intact`() {
        val worker = ControlledWorker()
        val models = RecordingModels()
        val worldId = UUID.randomUUID()
        val identity = Any()
        val originalSpan = span()
        val pole = WirePoleDefinition("pole", "default", WirePoint(3.0, 60.0, 0.0), 90.0)
        val saved = arrayListOf<WireWorldDefinition>()
        val runtime = runtime(worker, models,
            loadWorld = { WireWorldDefinition(worldId, listOf(originalSpan), listOf(pole)) },
            loadAssets = { WireAssets(mapOf("default" to SCRIPT), mapOf("default" to poleAsset())) },
            saveWorld = { assertTrue(worker.running); saved.add(it) },
        )
        try {
            runtime.start()
            runtime.install(worldId, identity, "world")
            worker.drain()
            val originalHandles = models.created.toList()
            val first = runtime.createSpan(worldId, identity, WirePoint(5.0, 70.0, 0.0), WirePoint(15.0, 71.0, 0.0)).toCompletableFuture()
            val second = runtime.createSpan(worldId, identity, WirePoint(15.0, 71.0, 0.0), WirePoint(25.0, 72.0, 0.0)).toCompletableFuture()
            assertFalse(first.isDone)
            assertFalse(second.isDone)
            worker.drain()
            assertEquals(listOf(2, 3), saved.map { it.spans.size })
            assertEquals(listOf(originalSpan, first.join(), second.join()), saved.last().spans)
            assertEquals(listOf(pole), saved.last().poles)
            assertNotEquals(first.join().id, second.join().id)
            listOf(first.join(), second.join()).forEach { assertEquals(it.id, UUID.fromString(it.id).toString()); assertEquals("default", it.script) }
            assertEquals(7, models.created.size)
            assertTrue(originalHandles.all { !it.closed && it.presentations.size == 1 })
            assertTrue(failures.isEmpty())
        } finally { runtime.closeAsync(); worker.drain() }
    }

    @Test fun `creation queued behind absent load writes the existing current schema store`() {
        val worker = ControlledWorker()
        val models = RecordingModels()
        val store = WireWorldStore(folder)
        val worldId = UUID.randomUUID()
        val identity = Any()
        val runtime = runtime(worker, models, store::load, saveWorld = store::save)
        try {
            runtime.start()
            runtime.install(worldId, identity, "empty")
            val result = runtime.createSpan(worldId, identity, WirePoint(0.0, 70.0, 0.0), WirePoint(40.0, 70.0, 0.0)).toCompletableFuture()
            worker.drain()
            assertEquals(listOf(result.join()), store.load(worldId)!!.spans)
            assertTrue(store.load(worldId)!!.poles.isEmpty())
            assertEquals(2, models.created.size)
            assertTrue(failures.isEmpty())
        } finally { runtime.closeAsync(); worker.drain() }
    }

    @Test fun `save failure rolls back only new handles and next edit retains original definition`() {
        val worker = ControlledWorker()
        val models = RecordingModels()
        val worldId = UUID.randomUUID()
        val identity = Any()
        val original = span()
        val diskFailure = IOException("cannot replace author file")
        val attempted = arrayListOf<WireWorldDefinition>()
        val runtime = runtime(worker, models, { WireWorldDefinition(worldId, listOf(original), emptyList()) },
            saveWorld = { attempted.add(it); if (attempted.size == 1) throw diskFailure },
        )
        try {
            runtime.start(); runtime.install(worldId, identity, "world"); worker.drain()
            val failed = runtime.createSpan(worldId, identity, WirePoint(0.0, 75.0, 0.0), WirePoint(40.0, 75.0, 0.0)).toCompletableFuture()
            worker.drain()
            assertSame(diskFailure, assertThrows(java.util.concurrent.CompletionException::class.java) { failed.join() }.cause)
            assertTrue(models.created.take(2).none { it.closed })
            assertTrue(models.created.drop(2).all { it.closed })
            val successful = runtime.createSpan(worldId, identity, WirePoint(0.0, 80.0, 0.0), WirePoint(40.0, 80.0, 0.0)).toCompletableFuture()
            worker.drain()
            assertEquals(listOf(original, successful.join()), attempted.last().spans)
            assertFalse(attempted.last().spans.contains(attempted.first().spans.last()))
            assertEquals(6, models.created.size)
            assertTrue(models.created.takeLast(2).none { it.closed })
            assertTrue(failures.isEmpty())
        } finally { runtime.closeAsync(); worker.drain() }
    }

    @Test fun `generation create and submit failures preserve prior world and never save`() {
        for (phase in listOf("generation", "create", "submit")) {
            val worker = ControlledWorker()
            val models = RecordingModels()
            val worldId = UUID.randomUUID()
            val identity = Any()
            val script = "function generate(start, end) { if (start.x < 0) throw new Error('author generator failure'); return output(start, end); }\n" +
                SCRIPT.replace("function generate", "function output")
            var saves = 0
            val runtime = runtime(worker, models, { WireWorldDefinition(worldId, listOf(span()), emptyList()) },
                loadAssets = { WireAssets(mapOf("default" to script), emptyMap()) }, saveWorld = { saves++ })
            try {
                runtime.start(); runtime.install(worldId, identity, "world"); worker.drain()
                if (phase == "create") models.failCreateAt = 4
                if (phase == "submit") models.beforeCreateReturns = { if (models.created.size == 4) it.submitFailure = IOException("submit refused") }
                val result = runtime.createSpan(worldId, identity, WirePoint(if (phase == "generation") -1.0 else 1.0, 75.0, 0.0), WirePoint(40.0, 75.0, 0.0)).toCompletableFuture()
                worker.drain()
                assertTrue(result.isCompletedExceptionally, phase)
                assertEquals(0, saves, phase)
                assertTrue(models.created.take(2).none { it.closed }, phase)
                assertTrue(models.created.drop(2).all { it.closed }, phase)
                assertTrue(failures.isEmpty())
            } finally { runtime.closeAsync(); worker.drain() }
        }
    }

    @Test fun `equal endpoints and wrong world identity do not queue edits or save`() {
        val worker = ControlledWorker()
        val models = RecordingModels()
        val worldId = UUID.randomUUID()
        val identity = Any()
        var saves = 0
        val runtime = runtime(worker, models, { null }, saveWorld = { saves++ })
        try {
            runtime.start(); runtime.install(worldId, identity, "world"); worker.drain()
            val point = WirePoint(1.0, 70.0, 2.0)
            val equal = runtime.createSpan(worldId, identity, point, point).toCompletableFuture()
            val wrongWorld = runtime.createSpan(worldId, Any(), point, WirePoint(2.0, 70.0, 2.0)).toCompletableFuture()
            assertTrue(equal.isCompletedExceptionally)
            assertTrue(wrongWorld.isCompletedExceptionally)
            worker.drain()
            assertEquals(0, saves)
            assertTrue(models.created.isEmpty())
        } finally { runtime.closeAsync(); worker.drain() }
    }

    @Test fun `failed initial load never becomes an editable empty world`() {
        val worker = ControlledWorker()
        val models = RecordingModels()
        val worldId = UUID.randomUUID()
        val identity = Any()
        var saves = 0
        val runtime = runtime(worker, models, { throw IOException("damaged document") }, saveWorld = { saves++ })
        try {
            runtime.start(); runtime.install(worldId, identity, "damaged")
            val queued = runtime.createSpan(worldId, identity, WirePoint(0.0, 70.0, 0.0), WirePoint(40.0, 70.0, 0.0)).toCompletableFuture()
            worker.drain()
            assertTrue(queued.isCompletedExceptionally)
            assertTrue(runtime.createSpan(worldId, identity, WirePoint(0.0, 70.0, 0.0), WirePoint(40.0, 70.0, 0.0)).toCompletableFuture().isCompletedExceptionally)
            assertEquals(0, saves)
            assertTrue(models.created.isEmpty())
            assertEquals(1, failures.size)
        } finally { runtime.closeAsync(); worker.drain() }
    }

    @Test fun `retirement fails queued edit immediately and new world instance receives no stale creation`() {
        val worker = ControlledWorker()
        val models = RecordingModels()
        val worldId = UUID.randomUUID()
        val oldWorld = Any()
        val newWorld = Any()
        var saves = 0
        val runtime = runtime(worker, models, { null }, saveWorld = { saves++ })
        try {
            runtime.start(); runtime.install(worldId, oldWorld, "old"); worker.drain()
            val result = runtime.createSpan(worldId, oldWorld, WirePoint(0.0, 70.0, 0.0), WirePoint(40.0, 70.0, 0.0)).toCompletableFuture()
            runtime.remove(worldId, oldWorld)
            assertThrows(CancellationException::class.java) { result.join() }
            runtime.install(worldId, newWorld, "new")
            worker.drain()
            assertEquals(0, saves)
            assertTrue(models.created.isEmpty())
        } finally { runtime.closeAsync(); worker.drain() }
    }

    @Test fun `retirement before create returns closes new handle and does not persist`() {
        val worker = ControlledWorker()
        val models = RecordingModels()
        val worldId = UUID.randomUUID()
        val oldWorld = Any()
        val newWorld = Any()
        var saves = 0
        val runtime = runtime(worker, models, { null }, saveWorld = { saves++ })
        models.beforeCreateReturns = {
            runtime.remove(worldId, oldWorld)
            runtime.install(worldId, newWorld, "new")
        }
        try {
            runtime.start(); runtime.install(worldId, oldWorld, "old"); worker.drain()
            val result = runtime.createSpan(worldId, oldWorld, WirePoint(0.0, 70.0, 0.0), WirePoint(40.0, 70.0, 0.0)).toCompletableFuture()
            worker.drain()
            assertThrows(CancellationException::class.java) { result.join() }
            assertEquals(0, saves)
            assertTrue(models.created.single().closed)
            assertTrue(models.created.single().presentations.isEmpty())
        } finally { runtime.closeAsync(); worker.drain() }
    }

    @Test fun `retirement cancels either reference or canonical creation guest and lets queued world work finish`() {
        val canonicalLoop = defaultSource() + """
            const originalGenerate = generate;
            generate = function(start, end) {
                if (start.y > 70) while (true) {}
                return originalGenerate(start, end);
            };
        """.trimIndent()
        for (source in listOf("function generate() { while (true) {} }", canonicalLoop)) {
            val worker = Executors.newSingleThreadExecutor()
            val models = RecordingModels()
            val worldId = UUID.randomUUID()
            val identity = Any()
            var saves = 0
            val runtime = runtime(worker, models, { null },
                loadAssets = { WireAssets(mapOf("default" to source), emptyMap()) },
                saveWorld = { saves++ },
            )
            try {
                runtime.start(); runtime.install(worldId, identity, "world")
                worker.submit {}.get(20, TimeUnit.SECONDS)
                val result = runtime.createSpan(worldId, identity, WirePoint(0.0, 70.0, 0.0), WirePoint(40.0, 70.0, 0.0)).toCompletableFuture()
                assertThrows(java.util.concurrent.TimeoutException::class.java) { result.get(1, TimeUnit.SECONDS) }
                runtime.remove(worldId, identity)
                assertThrows(CancellationException::class.java) { result.join() }
                worker.submit {}.get(20, TimeUnit.SECONDS)
                assertEquals(0, saves)
                assertTrue(models.created.isEmpty())
                assertTrue(failures.isEmpty())
            } finally {
                runtime.closeAsync().toCompletableFuture().get(20, TimeUnit.SECONDS)
                assertTrue(worker.awaitTermination(20, TimeUnit.SECONDS))
            }
        }
    }

    @Test fun `accepted save stays outside lifecycle lock and restores after unload during IO`() {
        val worker = Executors.newSingleThreadExecutor()
        val models = RecordingModels()
        val worldId = UUID.randomUUID()
        val oldWorld = Any()
        val newWorld = Any()
        val enteredSave = CountDownLatch(1)
        val finishSave = CountDownLatch(1)
        var persisted: WireWorldDefinition? = null
        val runtime = runtime(worker, models, { persisted }, saveWorld = {
            enteredSave.countDown()
            check(finishSave.await(20, TimeUnit.SECONDS))
            persisted = it
        })
        try {
            runtime.start(); runtime.install(worldId, oldWorld, "old")
            worker.submit {}.get(20, TimeUnit.SECONDS)
            val result = runtime.createSpan(worldId, oldWorld, WirePoint(0.0, 70.0, 0.0), WirePoint(40.0, 70.0, 0.0)).toCompletableFuture()
            assertTrue(enteredSave.await(20, TimeUnit.SECONDS))
            CompletableFuture.runAsync {
                runtime.remove(worldId, oldWorld)
                runtime.install(worldId, newWorld, "new")
            }.get(5, TimeUnit.SECONDS)
            assertTrue(models.created.all { it.closed })
            assertFalse(result.isDone) // Already accepted saves are not reported complete before IO ends.
            finishSave.countDown()
            val savedSpan = result.get(20, TimeUnit.SECONDS)
            worker.submit {}.get(20, TimeUnit.SECONDS)
            assertEquals(listOf(savedSpan), persisted!!.spans)
            assertEquals(4, models.created.size)
            assertTrue(models.created.take(2).all { it.closed && it.presentations.size == 1 })
            assertTrue(models.created.takeLast(2).none { it.closed })
            assertTrue(failures.isEmpty())
        } finally {
            finishSave.countDown()
            runtime.closeAsync().toCompletableFuture().get(20, TimeUnit.SECONDS)
            assertTrue(worker.awaitTermination(20, TimeUnit.SECONDS))
        }
    }

    @Test fun `new default spans meet requested lower references and reload the saved centerline unchanged`() {
        val source = defaultSource()
        val references = listOf(
            WirePoint(0.0, 64.0, 0.0) to WirePoint(20.0, 64.0, 0.0),
            WirePoint(20.0, 64.0, 0.0) to WirePoint(0.0, 64.0, 0.0),
            WirePoint(0.0, 64.0, 0.0) to WirePoint(0.0, 64.0, -20.0),
            WirePoint(0.0, 64.0, -20.0) to WirePoint(0.0, 64.0, 0.0),
            WirePoint(-12.0, 64.0, -8.0) to WirePoint(8.0, 64.0, 12.0),
            WirePoint(8.0, 64.0, 12.0) to WirePoint(-12.0, 64.0, -8.0),
            WirePoint(0.0, 64.0, 0.0) to WirePoint(20.0, 69.0, 0.0),
            WirePoint(20.0, 69.0, 0.0) to WirePoint(0.0, 64.0, 0.0),
            WirePoint(-12.0, 64.0, -8.0) to WirePoint(8.0, 71.0, 12.0),
            WirePoint(8.0, 71.0, 12.0) to WirePoint(-12.0, 64.0, -8.0),
            WirePoint(3.0, 64.0, 5.0) to WirePoint(3.0, 72.0, 5.0),
            WirePoint(3.0, 72.0, 5.0) to WirePoint(3.0, 64.0, 5.0),
        )
        for ((index, endpoints) in references.withIndex()) {
            val (start, end) = endpoints
            val worker = ControlledWorker()
            val models = RecordingModels()
            val store = WireWorldStore(folder.resolve("alignment-$index"))
            val worldId = UUID.randomUUID()
            val identity = Any()
            val runtime = runtime(worker, models, store::load,
                loadAssets = { WireAssets(mapOf("default" to source), emptyMap()) }, saveWorld = store::save)
            try {
                runtime.start(); runtime.install(worldId, identity, "world"); worker.drain()
                val creation = runtime.createSpan(worldId, identity, start, end).toCompletableFuture()
                worker.drain()
                val saved = creation.join()
                assertEquals(saved, store.load(worldId)!!.spans.single())
                assertPoint(start.copy(y = saved.start.y), saved.start)
                assertPoint(end.copy(y = saved.end.y), saved.end)
                assertEquals(saved.start.y - start.y, saved.end.y - end.y, 1e-9)
                assertTrue(saved.start.y >= start.y)
                assertContactLowerReferences(models.created.first(), saved, start.y, end.y)
                assertEquals(models.created.size, models.created.map { it.id }.distinct().size,
                    "Only the final generation may allocate handles")
                val original = models.created.map { it.definition to it.presentations.single() }
                val storedBeforeReload = Files.readString(folder.resolve("alignment-$index/worlds/$worldId.json"))
                val count = models.created.size
                runtime.remove(worldId, identity)
                runtime.install(worldId, Any(), "replacement")
                worker.drain()
                val reloaded = models.created.drop(count)
                assertEquals(original, reloaded.map { it.definition to it.presentations.single() })
                assertContactLowerReferences(reloaded.first(), saved, start.y, end.y)
                assertEquals(storedBeforeReload, Files.readString(folder.resolve("alignment-$index/worlds/$worldId.json")))
                assertTrue(failures.isEmpty())
            } finally { runtime.closeAsync(); worker.drain() }
        }
    }

    @Test fun `bottom compensation follows the actual scripted diameter instead of a host thickness constant`() {
        val source = defaultSource().replace("const CONTACT_DIAMETER = 0.04;", "const CONTACT_DIAMETER = 0.12;")
        assertNotEquals(defaultSource(), source)
        val worker = ControlledWorker()
        val models = RecordingModels()
        val worldId = UUID.randomUUID()
        val identity = Any()
        var persisted: WireWorldDefinition? = null
        val runtime = runtime(worker, models, { persisted },
            loadAssets = { WireAssets(mapOf("default" to source), emptyMap()) }, saveWorld = { persisted = it })
        val start = WirePoint(-5.0, 64.0, 3.0)
        val end = WirePoint(15.0, 64.0, 23.0)
        try {
            runtime.start(); runtime.install(worldId, identity, "world"); worker.drain()
            val creation = runtime.createSpan(worldId, identity, start, end).toCompletableFuture()
            worker.drain()
            val saved = creation.join()
            assertEquals(0.06 * sqrt(2.0), saved.start.y - start.y, 1e-9)
            assertEquals(saved, persisted!!.spans.single())
            assertContactLowerReferences(models.created.first(), saved, start.y, end.y)
            assertTrue(failures.isEmpty())
        } finally { runtime.closeAsync(); worker.drain() }
    }

    @Test fun `final generation uses saved absolute height and is identical after reload`() {
        val source = defaultSource() + """
            const originalGenerate = generate;
            generate = function(start, end) {
                return originalGenerate(start, end).map(part => {
                    part.item.customModelData = Math.floor(start.y * 10000);
                    return part;
                });
            };
        """.trimIndent()
        val worker = ControlledWorker()
        val models = RecordingModels()
        val store = WireWorldStore(folder)
        val worldId = UUID.randomUUID()
        val identity = Any()
        val runtime = runtime(worker, models, store::load,
            loadAssets = { WireAssets(mapOf("default" to source), emptyMap()) }, saveWorld = store::save)
        try {
            runtime.start(); runtime.install(worldId, identity, "world"); worker.drain()
            val creation = runtime.createSpan(worldId, identity, WirePoint(0.0, 64.0, 0.0), WirePoint(20.0, 64.0, 0.0)).toCompletableFuture()
            worker.drain()
            val saved = creation.join()
            val expectedAppearance = kotlin.math.floor(saved.start.y * 10000).toInt()
            assertNotEquals(640000, expectedAppearance)
            assertTrue(models.created.all {
                (it.definition.parts().single() as ModelPart.Item).appearance().customModelData() == expectedAppearance
            })
            val original = models.created.map { it.definition to it.presentations.single() }
            val count = models.created.size
            runtime.remove(worldId, identity); runtime.install(worldId, Any(), "replacement"); worker.drain()
            assertEquals(original, models.created.drop(count).map { it.definition to it.presentations.single() })
            assertTrue(failures.isEmpty())
        } finally { runtime.closeAsync(); worker.drain() }
    }

    @Test fun `failure while generating canonical centerline publishes and saves no new models`() {
        val source = defaultSource() + """
            const originalGenerate = generate;
            generate = function(start, end) {
                if (start.y > 64) throw new Error("canonical generation failed");
                return originalGenerate(start, end);
            };
        """.trimIndent()
        val worker = ControlledWorker()
        val models = RecordingModels()
        val worldId = UUID.randomUUID()
        val identity = Any()
        var persisted: WireWorldDefinition? = null
        var saves = 0
        val runtime = runtime(worker, models, { persisted },
            loadAssets = { WireAssets(mapOf("default" to source), emptyMap()) }, saveWorld = { persisted = it; saves++ })
        try {
            runtime.start(); runtime.install(worldId, identity, "world"); worker.drain()
            val failed = runtime.createSpan(worldId, identity, WirePoint(0.0, 64.0, 0.0), WirePoint(20.0, 64.0, 0.0)).toCompletableFuture()
            worker.drain()
            assertTrue(failed.isCompletedExceptionally)
            assertEquals(0, saves)
            assertNull(persisted)
            assertTrue(models.created.isEmpty())
            val retry = runtime.createSpan(worldId, identity, WirePoint(0.0, 63.0, 0.0), WirePoint(20.0, 63.0, 0.0)).toCompletableFuture()
            worker.drain()
            assertEquals(retry.join(), persisted!!.spans.single())
            assertEquals(1, saves)
            assertContactLowerReferences(models.created.first(), retry.join(), 63.0, 63.0)
            assertTrue(failures.isEmpty())
        } finally { runtime.closeAsync(); worker.drain() }
    }

    @Test fun `empty generated output preserves its accepted definition without a thickness correction`() {
        val worker = ControlledWorker()
        val models = RecordingModels()
        val worldId = UUID.randomUUID()
        val identity = Any()
        var persisted: WireWorldDefinition? = null
        val runtime = runtime(worker, models, { persisted },
            loadAssets = { WireAssets(mapOf("default" to "function generate() { return []; }"), emptyMap()) }, saveWorld = { persisted = it })
        val start = WirePoint(0.0, 64.0, 0.0)
        val end = WirePoint(20.0, 65.0, 0.0)
        try {
            runtime.start(); runtime.install(worldId, identity, "world"); worker.drain()
            val creation = runtime.createSpan(worldId, identity, start, end).toCompletableFuture()
            worker.drain()
            val saved = creation.join()
            assertEquals(start, saved.start)
            assertEquals(end, saved.end)
            assertEquals(saved, persisted!!.spans.single())
            assertTrue(models.created.isEmpty())
            assertTrue(failures.isEmpty())
        } finally { runtime.closeAsync(); worker.drain() }
    }

    @Test fun `contact messenger and dropper picks remove their whole structural span without rebuilding survivors`() {
        for (kind in listOf("contact", "messenger", "dropper")) {
            val worker = ControlledWorker()
            val models = RecordingModels()
            val store = WireWorldStore(folder.resolve(kind))
            val worldId = UUID.randomUUID()
            val identity = Any()
            val target = span().copy(id = "target:leaf:7:wires:span:any")
            val survivor = span(startX = 100.0).copy(id = "survivor:leaf:0")
            val pole = WirePoleDefinition("pole:leaf:0", "default", WirePoint(3.0, 60.0, 0.0), 90.0)
            store.save(WireWorldDefinition(worldId, listOf(target, survivor), listOf(pole)))
            val script = javaClass.getResource("/wires/scripts/default.js")!!.readText()
            var saves = 0
            val runtime = runtime(worker, models, store::load,
                loadAssets = { WireAssets(mapOf("default" to script), mapOf("default" to poleAsset())) },
                saveWorld = {
                    assertTrue(worker.running)
                    assertTrue(models.created.none { it.closed }, "Save must precede model cleanup")
                    store.save(it)
                    saves++
                },
            )
            try {
                runtime.start(); runtime.install(worldId, identity, "world"); worker.drain()
                val originalHandles = models.created.toList()
                val targetHandles = originalHandles.takeWhile { it.id.startsWith("wires:span:${target.id}:leaf:") }
                val index = when (kind) {
                    "contact" -> 0
                    "messenger" -> 1
                    else -> targetHandles.indexOfFirst { (it.definition.parts().single() as ModelPart.Item).scale().x() == 0.32 }
                }
                assertTrue(index >= 0)
                val hit = targetHandles[index]
                models.pickResult = ModelPick(hit.id, 2.0, 0)
                models.beforePickReturns = { assertTrue(worker.running) }
                val ray = ray()
                val deletion = runtime.deleteSpan(worldId, identity, ray).toCompletableFuture()
                assertFalse(deletion.isDone)
                worker.drain()
                assertEquals(target, deletion.join(), kind)
                assertEquals(WireWorldDefinition(worldId, listOf(survivor), listOf(pole)), store.load(worldId))
                assertEquals(1, saves)
                assertEquals(originalHandles, models.created.toList())
                assertTrue(targetHandles.all { it.closed })
                assertTrue(originalHandles.drop(targetHandles.size).none { it.closed })
                assertTrue(originalHandles.all { it.presentations.size == 1 })
                assertSame(owner, models.picks.single().first)
                assertEquals(worldId, models.picks.single().second)
                assertSame(ray, models.picks.single().third)
                // A stale presentation-service hit cannot delete anything after owned handles detach.
                val stale = runtime.deleteSpan(worldId, identity, ray).toCompletableFuture()
                worker.drain()
                assertNull(stale.join())
                assertEquals(1, saves)
                assertTrue(failures.isEmpty())
            } finally { runtime.closeAsync(); worker.drain() }
        }
    }

    @Test fun `authored selection boxes follow each rod root pose with minimum transverse pick width`() {
        val worker = ControlledWorker()
        val models = RecordingModels()
        val worldId = UUID.randomUUID()
        val script = """
            function generate(start, end) {
                return [{position: start, rotation: {x: 0, y: 0, z: 0.6, w: 0.8},
                    scale: {x: 16, y: 6, z: 8}, item: {material: "PAPER"}},
                    {position: end, rotation: {x: 1, y: 0, z: 0, w: 0},
                    scale: {x: 0.64, y: 0.1, z: 0.64}, item: {material: "PAPER"}}];
            }
        """
        val runtime = runtime(worker, models, { WireWorldDefinition(worldId, listOf(span()), emptyList()) },
            loadAssets = { WireAssets(mapOf("default" to script), emptyMap()) })
        try {
            runtime.start(); runtime.install(worldId, Any(), "world"); worker.drain()
            val first = models.created[0]
            assertEquals(ModelSelectionBox(-0.5, -3.0, -0.25, 0.5, 3.0, 0.25), first.definition.selectionBoxes().single())
            assertEquals(ModelPose.IDENTITY, first.definition.parts().single().pose())
            assertEquals(ModelPose(0.0, 65.0, 0.0, 0.0, 0.0, 0.6, 0.8), first.presentations.single().transform())
            assertEquals(ModelSelectionBox(-0.15, -0.15, -0.15, 0.15, 0.15, 0.15), models.created[1].definition.selectionBoxes().single())
            assertEquals(1.0, models.created[1].presentations.single().transform().rotationX())
            assertTrue(failures.isEmpty())
        } finally { runtime.closeAsync(); worker.drain() }
    }

    @Test fun `empty pole unknown and stale wire hits do not save or close live handles`() {
        val worker = ControlledWorker()
        val models = RecordingModels()
        val worldId = UUID.randomUUID()
        val identity = Any()
        val pole = WirePoleDefinition("pole", "default", WirePoint(0.0, 0.0, 0.0), 0.0)
        var saves = 0
        val runtime = runtime(worker, models, { WireWorldDefinition(worldId, listOf(span()), listOf(pole)) },
            loadAssets = { WireAssets(mapOf("default" to SCRIPT), mapOf("default" to poleAsset())) }, saveWorld = { saves++ })
        try {
            runtime.start(); runtime.install(worldId, identity, "world"); worker.drain()
            for (id in listOf(null, "wires:pole:pole", "another-plugin-model", "wires:span:span:leaf:999")) {
                models.pickResult = id?.let { ModelPick(it, 2.0, 0) }
                val result = runtime.deleteSpan(worldId, identity, ray()).toCompletableFuture()
                worker.drain()
                assertNull(result.join())
                assertEquals(0, saves)
                assertEquals(3, models.created.size)
                assertTrue(models.created.none { it.closed })
            }
            assertTrue(failures.isEmpty())
        } finally { runtime.closeAsync(); worker.drain() }
    }

    @Test fun `failed deletion save retains disk definition and all visuals for a successful retry`() {
        val worker = ControlledWorker()
        val models = RecordingModels()
        val store = WireWorldStore(folder)
        val worldId = UUID.randomUUID()
        val identity = Any()
        val original = WireWorldDefinition(worldId, listOf(span(), span(startX = 100.0).copy(id = "other")), emptyList())
        store.save(original)
        val diskFailure = IOException("cannot atomically replace author file")
        var attempts = 0
        val runtime = runtime(worker, models, store::load, saveWorld = {
            assertTrue(models.created.none { it.closed })
            if (++attempts == 1) throw diskFailure
            store.save(it)
        })
        try {
            runtime.start(); runtime.install(worldId, identity, "world"); worker.drain()
            models.pickResult = ModelPick(models.created.first().id, 1.0, 0)
            val failed = runtime.deleteSpan(worldId, identity, ray()).toCompletableFuture()
            worker.drain()
            assertSame(diskFailure, assertThrows(java.util.concurrent.CompletionException::class.java) { failed.join() }.cause)
            assertEquals(original, store.load(worldId))
            assertTrue(models.created.none { it.closed })
            val retry = runtime.deleteSpan(worldId, identity, ray()).toCompletableFuture()
            worker.drain()
            assertEquals(original.spans.first(), retry.join())
            assertEquals(WireWorldDefinition(worldId, original.spans.drop(1), original.poles), store.load(worldId))
            assertTrue(models.created.take(2).all { it.closed })
            assertTrue(models.created.drop(2).none { it.closed })
            assertEquals(4, models.created.size)
            assertEquals(2, attempts)
            assertTrue(failures.isEmpty())
        } finally { runtime.closeAsync(); worker.drain() }
    }

    @Test fun `creations and deletions use one worker ordered definition without resurrecting removed spans`() {
        for (createFirst in listOf(true, false)) {
            val worker = ControlledWorker()
            val models = RecordingModels()
            val worldId = UUID.randomUUID()
            val identity = Any()
            val original = span()
            val saved = arrayListOf<WireWorldDefinition>()
            val runtime = runtime(worker, models, { WireWorldDefinition(worldId, listOf(original), emptyList()) }, saveWorld = { saved.add(it) })
            try {
                runtime.start(); runtime.install(worldId, identity, "world"); worker.drain()
                models.pickResult = ModelPick(models.created.first().id, 1.0, 0)
                fun create() = runtime.createSpan(worldId, identity, WirePoint(4.0, 75.0, 0.0), WirePoint(44.0, 75.0, 0.0)).toCompletableFuture()
                val creation: CompletableFuture<WireSpanDefinition>
                val deletion: CompletableFuture<WireSpanDefinition?>
                if (createFirst) { creation = create(); deletion = runtime.deleteSpan(worldId, identity, ray()).toCompletableFuture() }
                else { deletion = runtime.deleteSpan(worldId, identity, ray()).toCompletableFuture(); creation = create() }
                worker.drain()
                assertEquals(original, deletion.join())
                assertEquals(listOf(creation.join()), saved.last().spans)
                assertEquals(if (createFirst) listOf(2, 1) else listOf(0, 1), saved.map { it.spans.size })
                assertEquals(4, models.created.size)
                assertTrue(models.created.take(2).all { it.closed })
                assertTrue(models.created.drop(2).none { it.closed })
                assertTrue(failures.isEmpty())
            } finally { runtime.closeAsync(); worker.drain() }
        }
    }

    @Test fun `deletion rejects a wrong identity damaged initial load and rejected worker without saving`() {
        val worker = ControlledWorker()
        val models = RecordingModels()
        val worldId = UUID.randomUUID()
        val identity = Any()
        var saves = 0
        val runtime = runtime(worker, models, { null }, saveWorld = { saves++ })
        runtime.start(); runtime.install(worldId, identity, "world"); worker.drain()
        assertTrue(runtime.deleteSpan(worldId, Any(), ray()).toCompletableFuture().isCompletedExceptionally)
        worker.shutdown()
        val rejected = runtime.deleteSpan(worldId, identity, ray()).toCompletableFuture()
        assertInstanceOf(RejectedExecutionException::class.java, assertThrows(java.util.concurrent.CompletionException::class.java) { rejected.join() }.cause)
        runtime.remove(worldId, identity)
        assertEquals(0, saves)
        assertTrue(models.picks.isEmpty())
        runtime.closeAsync()

        val damagedWorker = ControlledWorker()
        val damaged = runtime(damagedWorker, models, { throw IOException("damaged author input") }, saveWorld = { saves++ })
        try {
            damaged.start(); damaged.install(worldId, identity, "damaged")
            val queued = damaged.deleteSpan(worldId, identity, ray()).toCompletableFuture()
            damagedWorker.drain()
            assertThrows(CancellationException::class.java) { queued.join() }
            assertEquals(0, saves)
            assertTrue(models.picks.isEmpty())
        } finally { damaged.closeAsync(); damagedWorker.drain() }
    }

    @Test fun `queued deletion is cancelled promptly on unload replacement and disable before pick or save`() {
        for (retirement in listOf("unload", "replacement", "disable")) {
            val worker = ControlledWorker()
            val models = RecordingModels()
            val worldId = UUID.randomUUID()
            val identity = Any()
            var saves = 0
            val runtime = runtime(worker, models, { WireWorldDefinition(worldId, listOf(span()), emptyList()) }, saveWorld = { saves++ })
            try {
                runtime.start(); runtime.install(worldId, identity, "old"); worker.drain()
                models.pickResult = ModelPick(models.created.first().id, 1.0, 0)
                val deletion = runtime.deleteSpan(worldId, identity, ray()).toCompletableFuture()
                when (retirement) {
                    "unload" -> runtime.remove(worldId, identity)
                    "replacement" -> runtime.install(worldId, Any(), "new")
                    else -> runtime.closeAsync()
                }
                assertThrows(CancellationException::class.java) { deletion.join() }
                worker.drain()
                assertEquals(0, saves)
                assertTrue(models.picks.isEmpty())
                assertTrue(models.created.take(2).all { it.closed })
                if (retirement == "replacement") assertTrue(models.created.drop(2).none { it.closed })
                assertTrue(failures.isEmpty())
            } finally { runtime.closeAsync(); worker.drain() }
        }
    }

    @Test fun `retirement during public pick cancels promptly without holding lifecycle lock or persisting`() {
        val worker = ControlledWorker()
        val models = RecordingModels()
        val worldId = UUID.randomUUID()
        val identity = Any()
        var saves = 0
        val runtime = runtime(worker, models, { WireWorldDefinition(worldId, listOf(span()), emptyList()) }, saveWorld = { saves++ })
        try {
            runtime.start(); runtime.install(worldId, identity, "old"); worker.drain()
            models.pickResult = ModelPick(models.created.first().id, 1.0, 0)
            lateinit var deletion: CompletableFuture<WireSpanDefinition?>
            models.beforePickReturns = {
                CompletableFuture.runAsync { runtime.install(worldId, Any(), "replacement") }.get(5, TimeUnit.SECONDS)
                assertThrows(CancellationException::class.java) { deletion.join() }
            }
            deletion = runtime.deleteSpan(worldId, identity, ray()).toCompletableFuture()
            worker.drain()
            assertThrows(CancellationException::class.java) { deletion.join() }
            assertEquals(0, saves)
            assertTrue(models.created.take(2).all { it.closed })
            assertTrue(models.created.drop(2).none { it.closed })
            assertTrue(failures.isEmpty())
        } finally { runtime.closeAsync(); worker.drain() }
    }

    @Test fun `accepted deletion save finishes after unload replacement or disable without touching new world handles`() {
        for (retirement in listOf("unload", "replacement", "disable")) {
            val worker = Executors.newSingleThreadExecutor()
            val models = RecordingModels()
            val worldId = UUID.randomUUID()
            val identity = Any()
            val original = span()
            val survivor = span(startX = 100.0).copy(id = "survivor")
            var persisted = WireWorldDefinition(worldId, listOf(original, survivor), emptyList())
            val enteredSave = CountDownLatch(1)
            val finishSave = CountDownLatch(1)
            val runtime = runtime(worker, models, { persisted }, saveWorld = {
                enteredSave.countDown()
                check(finishSave.await(20, TimeUnit.SECONDS))
                persisted = it
            })
            try {
                runtime.start(); runtime.install(worldId, identity, "old")
                worker.submit {}.get(20, TimeUnit.SECONDS)
                models.pickResult = ModelPick(models.created.first().id, 1.0, 0)
                val deletion = runtime.deleteSpan(worldId, identity, ray()).toCompletableFuture()
                assertTrue(enteredSave.await(20, TimeUnit.SECONDS))
                CompletableFuture.runAsync {
                    when (retirement) {
                        "unload" -> runtime.remove(worldId, identity)
                        "replacement" -> runtime.install(worldId, Any(), "new")
                        else -> runtime.closeAsync()
                    }
                }.get(5, TimeUnit.SECONDS)
                assertFalse(deletion.isDone)
                assertTrue(models.created.all { it.closed })
                finishSave.countDown()
                assertEquals(original, deletion.get(20, TimeUnit.SECONDS))
                if (retirement != "disable") worker.submit {}.get(20, TimeUnit.SECONDS)
                assertEquals(listOf(survivor), persisted.spans)
                assertTrue(models.created.take(4).all { it.closed && it.closeCalls.get() == 1 })
                if (retirement == "replacement") {
                    assertEquals(6, models.created.size)
                    assertTrue(models.created.takeLast(2).none { it.closed })
                } else assertEquals(4, models.created.size)
                assertTrue(failures.isEmpty())
            } finally {
                finishSave.countDown()
                runtime.closeAsync().toCompletableFuture().get(20, TimeUnit.SECONDS)
                assertTrue(worker.awaitTermination(20, TimeUnit.SECONDS))
            }
        }
    }

    @Test fun `committed deletion attempts all closes reports aggregated cleanup failure and stays committed`() {
        val worker = ControlledWorker()
        val models = RecordingModels()
        val store = WireWorldStore(folder)
        val worldId = UUID.randomUUID()
        val identity = Any()
        val original = span()
        val survivor = span(startX = 100.0).copy(id = "survivor")
        store.save(WireWorldDefinition(worldId, listOf(original, survivor), emptyList()))
        val runtime = runtime(worker, models, store::load, saveWorld = store::save)
        try {
            runtime.start(); runtime.install(worldId, identity, "world"); worker.drain()
            val firstFailure = IOException("first selected close failed")
            val nextFailure = IOException("second selected close failed")
            models.created[0].closeFailure = firstFailure
            models.created[1].closeFailure = nextFailure
            models.pickResult = ModelPick(models.created[1].id, 1.0, 0)
            val deletion = runtime.deleteSpan(worldId, identity, ray()).toCompletableFuture()
            worker.drain()
            assertEquals(original, deletion.join())
            assertEquals(listOf(survivor), store.load(worldId)!!.spans)
            assertTrue(models.created.take(2).all { it.closed && it.closeCalls.get() == 1 })
            assertTrue(models.created.drop(2).none { it.closed })
            assertSame(firstFailure, failures.single().second)
            assertEquals(listOf(nextFailure), firstFailure.suppressed.toList())
            assertTrue(failures.single().first.contains(original.id))
            val stale = runtime.deleteSpan(worldId, identity, ray()).toCompletableFuture()
            worker.drain()
            assertNull(stale.join())
            assertEquals(4, models.created.size)
        } finally { runtime.closeAsync(); worker.drain() }
    }

    private fun defaultSource() = javaClass.getResource("/wires/scripts/default.js")!!.readText()

    /** Transform all four real rod cross-section corners at each longitudinal endpoint. */
    private fun assertContactLowerReferences(handle: RecordedHandle, saved: WireSpanDefinition,
                                             startBottom: Double, endBottom: Double) {
        val item = handle.definition.parts().single() as ModelPart.Item
        val scale = item.scale()
        val pose = handle.presentations.single().transform()
        val rotation = Quaterniond(pose.rotationX(), pose.rotationY(), pose.rotationZ(), pose.rotationW())
        fun worldPoint(x: Double, y: Double, z: Double): WirePoint {
            val v = rotation.transform(Vector3d(x, y, z))
            return WirePoint(pose.x() + v.x, pose.y() + v.y, pose.z() + v.z)
        }
        fun lowerCorner(y: Double) = listOf(-1.0, 1.0).flatMap { x ->
            listOf(-1.0, 1.0).map { z -> worldPoint(x * scale.x() / 32.0, y, z * scale.z() / 32.0).y }
        }.min()
        assertPoint(saved.start, worldPoint(0.0, -scale.y() / 2.0, 0.0))
        assertPoint(saved.end, worldPoint(0.0, scale.y() / 2.0, 0.0))
        assertEquals(startBottom, lowerCorner(-scale.y() / 2.0), 1e-9)
        assertEquals(endBottom, lowerCorner(scale.y() / 2.0), 1e-9)
    }

    private fun assertPoint(expected: WirePoint, actual: WirePoint) {
        assertEquals(expected.x, actual.x, 1e-9)
        assertEquals(expected.y, actual.y, 1e-9)
        assertEquals(expected.z, actual.z, 1e-9)
    }

    private fun ray() = ModelRay(0.0, 70.0, 0.0, 1.0, 0.0, 0.0, 8.0)

    private fun runtime(
        worker: ExecutorService,
        models: RecordingModels,
        loadWorld: (UUID) -> WireWorldDefinition?,
        installDefaults: () -> Unit = {},
        loadAssets: () -> WireAssets = { WireAssets(mapOf("default" to SCRIPT), emptyMap()) },
        saveWorld: (WireWorldDefinition) -> Unit = {},
    ) = WireWorldRuntime(owner, folder, models, installDefaults, worker, loadAssets, loadWorld, saveWorld) { message, failure ->
        failures.add(message to failure)
    }

    private fun span(script: String = "default", startX: Double = 0.0) = WireSpanDefinition(
        "span", script, WirePoint(startX, 65.0, 0.0), WirePoint(40.0, 66.0, 0.0),
    )

    private fun poleAsset(): CompiledModelAsset {
        val animation = ModelAnimation("bracket", listOf(ModelAnimation.Frame(0.0, "upright", ModelPose.IDENTITY, ModelScale.UNIT, null)))
        val part = ModelPart.Item(ModelPose.IDENTITY, ModelScale.UNIT, ItemAppearance(Material.IRON_INGOT, null, null, null), listOf(animation))
        return CompiledModelAsset(ModelDefinition(listOf(part)), mapOf("bracket" to "upright"), emptyMap(), ModelAssetPlacement(false, emptyMap()))
    }

    private class ControlledWorker : AbstractExecutorService() {
        private val pending = ArrayDeque<Runnable>()
        private var stopped = false
        var running = false
            private set
        override fun execute(command: Runnable) {
            if (stopped) throw RejectedExecutionException()
            pending.add(command)
        }
        fun drain() {
            while (pending.isNotEmpty()) {
                running = true
                try { pending.removeFirst().run() } finally { running = false }
            }
        }
        override fun shutdown() { stopped = true }
        override fun shutdownNow(): List<Runnable> = pending.toList().also { pending.clear(); stopped = true }
        override fun isShutdown() = stopped
        override fun isTerminated() = stopped && pending.isEmpty() && !running
        override fun awaitTermination(timeout: Long, unit: TimeUnit) = isTerminated
    }

    private class RecordingModels : ModelPresentationService {
        val created = CopyOnWriteArrayList<RecordedHandle>()
        val createCalls = AtomicInteger()
        val ownerCloseCalls = AtomicInteger()
        val ownerCloseEntered = CountDownLatch(1)
        var ownerCleanup = CompletableFuture.completedFuture<Void>(null)
        var beforeCreateReturns: (RecordedHandle) -> Unit = {}
        var failCreateAt: Int? = null
        var createFailure: Throwable = IllegalStateException("create failed")
        var pickResult: ModelPick? = null
        var beforePickReturns: () -> Unit = {}
        val picks = CopyOnWriteArrayList<Triple<Plugin, UUID, ModelRay>>()

        override fun create(owner: Plugin, worldId: UUID, objectId: String, definition: ModelDefinition): ModelHandle {
            if (createCalls.incrementAndGet() == failCreateAt) throw createFailure
            return RecordedHandle(objectId, definition).also { created.add(it); beforeCreateReturns(it) }
        }
        override fun closeOwner(owner: Plugin): CompletionStage<Void> {
            ownerCloseCalls.incrementAndGet()
            created.forEach { if (!it.closed) it.close() }
            ownerCloseEntered.countDown()
            return ownerCleanup
        }
        override fun createEditorHighlight(owner: Plugin, viewer: Player, sessionId: String): EditorModelHighlightHandle = error("No editing")
        override fun pick(owner: Plugin, worldId: UUID, ray: ModelRay): Optional<ModelPick> {
            picks.add(Triple(owner, worldId, ray))
            beforePickReturns()
            return Optional.ofNullable(pickResult)
        }
    }

    private class RecordedHandle(val id: String, val definition: ModelDefinition) : ModelHandle {
        val presentations = CopyOnWriteArrayList<ModelPresentation>()
        @Volatile var closed = false
            private set
        var closeFailure: Throwable? = null
        var submitFailure: Throwable? = null
        val closeCalls = AtomicInteger()

        override fun submit(presentation: ModelPresentation) {
            if (closed) return
            submitFailure?.let { throw it }
            presentations.add(presentation)
        }

        override fun close() {
            closeCalls.incrementAndGet()
            if (closed) return
            closed = true
            closeFailure?.let { throw it }
        }
    }

    private inline fun <reified T> proxy(crossinline invoke: (String) -> Any?): T =
        T::class.java.cast(Proxy.newProxyInstance(T::class.java.classLoader, arrayOf(T::class.java)) { target, method, args ->
            when (method.name) {
                "equals" -> target === args?.firstOrNull()
                "hashCode" -> System.identityHashCode(target)
                "toString" -> "${T::class.java.simpleName} test owner"
                else -> invoke(method.name)
            }
        })

    companion object {
        private const val SCRIPT = """
            function generate(start, end) {
                return [start, end].map(position => ({position,
                    rotation: {x: 0, y: 0, z: 0, w: 1}, scale: {x: 1, y: 1, z: 1},
                    item: {material: "PAPER"}}));
            }
        """

        @BeforeAll @JvmStatic fun initializeItems() { PaperItemTestSupport.ensureInitialized() }
    }
}
