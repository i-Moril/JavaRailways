package work.art1st.javarailways.core.physics.tick

import work.art1st.javarailways.core.physics.train.physicsSnapshotForTest
import work.art1st.javarailways.core.testing.IsolateGlobalHalt

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import work.art1st.javarailways.core.api.control.TrainController
import work.art1st.javarailways.core.api.physics.train.Train
import work.art1st.javarailways.core.api.event.TrainSwitchDirectionEvent
import work.art1st.javarailways.core.api.event.processor.EventListener
import work.art1st.javarailways.core.api.event.processor.HandlesEvent
import work.art1st.javarailways.core.api.event.processor.MainRailEventBus
import work.art1st.javarailways.core.api.physics.RailwayEpochProcessor
import work.art1st.javarailways.core.api.physics.train.TrainFrameSnapshot
import work.art1st.javarailways.core.api.threading.ThreadGuard
import work.art1st.javarailways.core.api.threading.host.ThreadGuardHost
import work.art1st.javarailways.core.api.threading.host.ThreadGuardPlatformBridge
import work.art1st.javarailways.core.api.util.tick.TickManager
import work.art1st.javarailways.core.api.util.tick.TickingObject
import work.art1st.javarailways.core.physics.CoreWorld
import work.art1st.javarailways.core.physics.rail.curve.PrimeCurveGenerator
import work.art1st.javarailways.core.physics.train.createStraightRailFromSegments
import work.art1st.javarailways.core.physics.train.createTrainWithConfig
import work.art1st.javarailways.core.physics.train.setControllerForTest
import work.art1st.javarailways.core.physics.train.CoreTrain
import work.art1st.javarailways.core.physics.train.CoreCar
import work.art1st.javarailways.core.physics.train.CoreBogie
import java.util.concurrent.Callable
import java.util.concurrent.CompletableFuture
import java.util.concurrent.CountDownLatch
import java.util.concurrent.ExecutionException
import java.util.concurrent.Executors
import java.util.concurrent.Future
import java.util.concurrent.FutureTask
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong

class BetweenFramesOperationsTest {
    @Test
    fun `queued creation and deletion publish complete current epoch observations`() = withOwner {
        PhysicsCoordinator(1, automaticFallback = false).use { coordinator ->
            val world = CoreWorld.createEmpty(NoOpTickManager, coordinator)
            val entered = CountDownLatch(1)
            val release = CountDownLatch(1)
            val helper = Executors.newSingleThreadExecutor()
            try {
                val rail = createStraightRailFromSegments(world, PrimeCurveGenerator.buildStraight(200.0))
                val existing = createTrainWithConfig("existing-create", rail, world, listOf(10.0))
                existing.setControllerForTest(object : TrainController(existing) {
                    override fun tick(deltaT: Double) {
                        entered.countDown()
                        check(release.await(5, TimeUnit.SECONDS))
                    }
                })
                world.drainPublishedTrainFrames()
                coordinator.start()
                val ticket = coordinator.stepSimulation(50.0)
                assertTrue(entered.await(5, TimeUnit.SECONDS))
                val before = world.latestWorldFrame()
                val created = coordinator.submitBetweenFrames {
                    assertTrue(ticket.isDone)
                    val head = requireNotNull(rail.viewAB.getRailLocationAt(0.0).forward(80.0))
                    val initialBogie = requireNotNull(head.forward(-2.0))
                    val car = CoreCar.create("created-car", CoreBogie.create(initialBogie),
                        CoreBogie.create(initialBogie), 10.0, world = world)
                    CoreTrain.create("created-after-epoch", listOf(car), world).also { train ->
                        train.setLocation(head)
                        assertFalse(world.latestWorldFrame().trains.any { it.trainId == train.id })
                        assertFalse(world.drainPublishedTrainFrames().any { it.trainId == train.id })
                        world.publishOwnerChanges(listOf(train))
                    }
                }
                assertFalse(created.isDone)
                assertEquals(null, world.getTrain("created-after-epoch"))
                assertSame(before, world.latestWorldFrame())
                helper.submit { release.countDown() }
                coordinator.processBetweenFrames { coordinator.drainBetweenFramesOperations() }
                val train = created.get(5, TimeUnit.SECONDS)
                val frame = train.physicsSnapshotForTest
                assertEquals(ticket.epoch, frame.physicsEpoch)
                assertEquals(ticket.epoch, world.latestWorldFrame().physicsEpoch)
                assertTrue(world.latestWorldFrame().trains.any { it === frame })
                assertTrue(world.latestWorldFrame().occupancy.blockingTrainIds(frame.occupiedIntervals).contains(train.id))
                assertSame(frame, world.drainPublishedTrainFrames().single { it.trainId == train.id })
                assertFalse(before.trains.any { it.trainId == train.id })

                val oldWorld = world.latestWorldFrame()
                val removed = train.destroy().toCompletableFuture()
                assertSame(train, world.getTrain(train.id))
                assertFalse(removed.isDone)
                coordinator.processBetweenFrames { coordinator.drainBetweenFramesOperations() }
                removed.get(5, TimeUnit.SECONDS)
                assertEquals(null, world.getTrain(train.id))
                assertEquals(null, train.cars.single().train)
                assertFalse(world.latestWorldFrame().trains.any { it.trainId == train.id })
                assertFalse(world.latestWorldFrame().occupancy.blockingTrainIds(frame.occupiedIntervals).contains(train.id))
                assertFalse(world.drainPublishedTrainFrames().any { it.trainId == train.id })
                assertTrue(oldWorld.trains.any { it === frame })
                coordinator.stepSimulation(50.0).completion.get(5, TimeUnit.SECONDS)
                assertFalse(world.latestWorldFrame().trains.any { it.trainId == train.id })
            } finally {
                release.countDown()
                coordinator.close()
                helper.shutdownNow()
            }
        }
    }

    @Test
    fun `failed staged placement preserves snapshots and motion then one batch publishes final placements`() = withOwner {
        PhysicsCoordinator(1, automaticFallback = false).use { coordinator ->
            val world = CoreWorld.createEmpty(NoOpTickManager, coordinator)
            try {
                val rail = createStraightRailFromSegments(world, PrimeCurveGenerator.buildStraight(200.0))
                val first = createTrainWithConfig("first-place", rail, world, listOf(10.0))
                val second = createTrainWithConfig("second-place", rail, world, listOf(10.0))
                coordinator.processBetweenFrames {
                    second.setLocation(requireNotNull(rail.viewAB.getRailLocationAt(0.0).forward(80.0)))
                    world.publishOwnerChanges(listOf(second))
                }
                first.setControllerForTest(object : TrainController(first) {
                    init { speed = 10.0 }
                    override fun tick(deltaT: Double) { moveControlledTrain(0.5, 10.0) }
                })
                coordinator.start()
                val ticket = coordinator.stepSimulation(50.0)
                ticket.completion.get(5, TimeUnit.SECONDS)
                val oldFirst = first.physicsSnapshotForTest
                val oldSecond = second.physicsSnapshotForTest
                val oldWorld = world.latestWorldFrame()
                world.drainPublishedTrainFrames()
                coordinator.processBetweenFrames {
                    val savedFirst = first.capturePlacementSnapshot()
                    val savedSecond = second.capturePlacementSnapshot()
                    first.setLocation(requireNotNull(rail.viewAB.getRailLocationAt(0.0).forward(120.0)))
                    assertSame(oldFirst, first.physicsSnapshotForTest)
                    assertThrows(Exception::class.java) { second.setLocation(rail.viewAB.getRailLocationAt(5.0)) }
                    first.restorePlacementSnapshot(savedFirst)
                    second.restorePlacementSnapshot(savedSecond)
                }
                assertSame(oldFirst, first.physicsSnapshotForTest)
                assertSame(oldSecond, second.physicsSnapshotForTest)
                assertSame(oldWorld, world.latestWorldFrame())
                assertTrue(world.drainPublishedTrainFrames().isEmpty())
                assertEquals(oldFirst.cars.single().state.velocityX, first.cars.single().velocity.x(), 1e-9)
                assertEquals(oldFirst.head.arcLengthInAbMeters, first.head.location.arcLengthIn(
                    work.art1st.javarailways.core.api.physics.rail.ViewDirection.AB), 1e-9)
                coordinator.processBetweenFrames {
                    first.setLocation(requireNotNull(rail.viewAB.getRailLocationAt(0.0).forward(120.0)))
                    second.setLocation(requireNotNull(rail.viewAB.getRailLocationAt(0.0).forward(160.0)))
                    assertTrue(world.drainPublishedTrainFrames().isEmpty())
                    world.publishOwnerChanges(listOf(first, second))
                }
                val published = world.latestWorldFrame()
                assertEquals(ticket.epoch, published.physicsEpoch)
                assertTrue(published.trains.all { it.physicsEpoch == ticket.epoch })
                assertEquals(setOf(first.id, second.id), world.drainPublishedTrainFrames().map { it.trainId }.toSet())
                assertEquals(120.0, first.head.location.position.x(), 1e-6)
                assertEquals(160.0, second.head.location.position.x(), 1e-6)
                assertTrue(first.physicsSnapshotForTest.headTraversal.isEmpty())
                assertTrue(second.physicsSnapshotForTest.headTraversal.isEmpty())
                assertEquals(0.0, first.cars.single().velocity.length(), 1e-9)
                coordinator.stepSimulation(50.0).completion.get(5, TimeUnit.SECONDS)
                assertEquals(120.5, first.head.location.position.x(), 1e-6)
                assertEquals(160.0, second.head.location.position.x(), 1e-6)
            } finally {
                coordinator.close()
            }
        }
    }

    @Test
    fun `bootstrap operations are FIFO and nested submission waits for next batch`() = withOwner {
        PhysicsCoordinator(1, automaticFallback = false).use { coordinator ->
            val calls = mutableListOf<String>()
            lateinit var nested: CompletableFuture<String>
            val first = coordinator.submitBetweenFrames {
                calls += "first"
                nested = coordinator.submitBetweenFrames { calls += "nested"; "nested-result" }
                "first-result"
            }
            val failure = IllegalArgumentException("rejected operation")
            val rejected = coordinator.submitBetweenFrames<String> { calls += "failed"; throw failure }
            val last = coordinator.submitBetweenFrames { calls += "last"; 42 }
            assertFalse(first.isDone)
            assertThrows(IllegalStateException::class.java) { coordinator.ensureBetweenFrames("test") }
            coordinator.processBetweenFrames { ticket ->
                assertEquals(0L, ticket.epoch)
                coordinator.drainBetweenFramesOperations()
                coordinator.ensureBetweenFrames("test")
                calls += "host"
                assertFalse(nested.isDone)
                assertThrows(IllegalStateException::class.java) { coordinator.drainBetweenFramesOperations() }
            }
            assertEquals(listOf("first", "failed", "last", "host"), calls)
            assertEquals("first-result", first.get(5, TimeUnit.SECONDS))
            assertSame(failure, assertThrows(ExecutionException::class.java) { rejected.get() }.cause)
            assertEquals(42, last.get(5, TimeUnit.SECONDS))
            coordinator.processBetweenFrames { coordinator.drainBetweenFramesOperations() }
            assertEquals("nested-result", nested.get(5, TimeUnit.SECONDS))
        }
    }

    @Test
    fun `queued work follows full real epoch and excludes both wake sources through host work`() = withOwner {
        val clock = AtomicLong(1_000_000_000L)
        val entered = CountDownLatch(1)
        val release = CountDownLatch(1)
        PhysicsCoordinator(1, nanoTime = clock::get, automaticFallback = false).use { coordinator ->
            val world = CoreWorld.createEmpty(NoOpTickManager, coordinator)
            val helper = Executors.newSingleThreadExecutor()
            try {
                val rail = createStraightRailFromSegments(world, PrimeCurveGenerator.buildStraight(200.0))
                val train = createTrainWithConfig("frame-operation", rail, world, listOf(10.0))
                val publicTrain: Train = train
                var oldTicks = 0
                var newTicks = 0
                val oldController = object : TrainController(train) {
                    override fun tick(deltaT: Double) {
                        oldTicks++
                        entered.countDown()
                        check(release.await(5, TimeUnit.SECONDS))
                    }
                }
                val replacement = object : TrainController(train) {
                    override fun tick(deltaT: Double) { newTicks++ }
                }
                train.setControllerForTest(oldController)
                coordinator.start()
                val ticket = coordinator.stepSimulation(50.0)
                assertTrue(entered.await(5, TimeUnit.SECONDS))
                // Same-reference binding remains a no-op even while the old worker is in flight.
                publicTrain.setController(oldController)
                assertSame(oldController, publicTrain.controllerForOperation())
                assertThrows(IllegalStateException::class.java) { publicTrain.setController(replacement) }
                assertSame(oldController, publicTrain.controllerForOperation())
                val result = coordinator.submitBetweenFrames {
                    assertTrue(ticket.isDone)
                    assertEquals(ticket.epoch, world.latestWorldFrame().physicsEpoch)
                    val otherThreadWake = helper.submit<PhysicsTicket> {
                        clock.addAndGet(100_000_000L)
                        coordinator.timerWake()
                        coordinator.wakeFromMainThread()
                    }.get(5, TimeUnit.SECONDS)
                    assertSame(ticket, otherThreadWake)
                    assertSame(oldController, publicTrain.controllerForOperation())
                    val differentTrainInstance = object : Train by publicTrain {}
                    val wrongOwner = object : TrainController(differentTrainInstance) {}
                    assertThrows(IllegalArgumentException::class.java) { publicTrain.setController(wrongOwner) }
                    assertSame(oldController, publicTrain.controllerForOperation())
                    publicTrain.setController(replacement)
                    "applied"
                }
                assertFalse(result.isDone)
                assertSame(oldController, publicTrain.controllerForOperation())
                assertEquals(0, newTicks)
                helper.submit { release.countDown() }
                coordinator.processBetweenFrames { completed ->
                    assertSame(ticket, completed)
                    coordinator.drainBetweenFramesOperations()
                    assertEquals("applied", result.get(5, TimeUnit.SECONDS))
                    // The host/dispatcher portion retains the same gate after the queued work.
                    clock.addAndGet(100_000_000L)
                    coordinator.timerWake()
                    assertSame(ticket, coordinator.wakeFromMainThread())
                }
                val next = coordinator.stepSimulation(50.0)
                next.completion.get(5, TimeUnit.SECONDS)
                assertEquals(ticket.epoch + 1, next.epoch)
                assertEquals(1, oldTicks)
                assertEquals(1, newTicks)
                assertSame(replacement, publicTrain.controllerForOperation())
                val staleReplacement = coordinator.submitBetweenFrames {
                    check(publicTrain.controllerForOperation() === oldController) { "captured controller was replaced" }
                    publicTrain.setController(oldController)
                }
                val removal = coordinator.submitBetweenFrames { publicTrain.setController(null) }
                coordinator.processBetweenFrames { coordinator.drainBetweenFramesOperations() }
                assertThrows(ExecutionException::class.java) { staleReplacement.get(5, TimeUnit.SECONDS) }
                removal.get(5, TimeUnit.SECONDS)
                coordinator.stepSimulation(50.0).completion.get(5, TimeUnit.SECONDS)
                assertEquals(1, oldTicks)
                assertEquals(1, newTicks)
                assertEquals(null, publicTrain.controllerForOperation())
                // Null identity is also a no-op outside a between-frames operation.
                publicTrain.setController(null)
                val destroyed = publicTrain.destroy().toCompletableFuture()
                coordinator.processBetweenFrames { coordinator.drainBetweenFramesOperations() }
                destroyed.get(5, TimeUnit.SECONDS)
                assertEquals(null, world.getTrain(publicTrain.id))
                // Identity short-circuit precedes even the retired-train check.
                publicTrain.setController(null)
                coordinator.processBetweenFrames {
                    val failure = assertThrows(IllegalStateException::class.java) {
                        publicTrain.setController(replacement)
                    }
                    assertEquals("Cannot control a retired train '${publicTrain.id}'", failure.message)
                    assertEquals(null, publicTrain.controllerForOperation())
                }
            } finally {
                release.countDown()
                coordinator.close()
                helper.shutdownNow()
            }
        }
    }

    @ParameterizedTest
    @ValueSource(strings = ["shutdown", "stall", "close", "epoch-failure"])
    @IsolateGlobalHalt("stall", "epoch-failure")
    fun `terminal transitions fail pending work and notify outside state lock`(transition: String) = withOwner {
        PhysicsCoordinator(1, automaticFallback = false).use { coordinator ->
            val world = CoreWorld.createEmpty(NoOpTickManager, coordinator)
            val observer = Executors.newSingleThreadExecutor()
            try {
                val pending = coordinator.submitBetweenFrames { error("must never execute") }
                val notified = pending.handle { _, _ ->
                    observer.submit<Boolean> {
                        runCatching { coordinator.captureCurrentTicket() }
                        true
                    }.get(5, TimeUnit.SECONDS)
                }
                when (transition) {
                    "shutdown" -> coordinator.beginShutdown()
                    "stall" -> coordinator.stall("test terminal transition")
                    "close" -> coordinator.close()
                    "epoch-failure" -> {
                        coordinator.registerRailwayEpochProcessor(RailwayEpochProcessor { error("epoch failure") })
                        coordinator.start()
                        assertThrows(ExecutionException::class.java) {
                            coordinator.stepSimulation(50.0).completion.get(5, TimeUnit.SECONDS)
                        }
                    }
                }
                assertThrows(ExecutionException::class.java) { pending.get(5, TimeUnit.SECONDS) }
                assertTrue(notified.get(5, TimeUnit.SECONDS))
                assertTrue(coordinator.submitBetweenFrames { "too late" }.isCompletedExceptionally)
            } finally {
                coordinator.close()
                observer.shutdownNow()
            }
        }
    }

    @Test
    fun `shutdown during captured batch rejects its remainder and newly submitted requests`() = withOwner {
        PhysicsCoordinator(1, automaticFallback = false).use { coordinator ->
            val first = coordinator.submitBetweenFrames { coordinator.beginShutdown().epoch }
            val second = coordinator.submitBetweenFrames { error("captured work must not run after shutdown") }
            assertThrows(IllegalStateException::class.java) {
                coordinator.processBetweenFrames { coordinator.drainBetweenFramesOperations() }
            }
            assertEquals(0L, first.get(5, TimeUnit.SECONDS))
            assertThrows(ExecutionException::class.java) { second.get(5, TimeUnit.SECONDS) }
        }
    }

    @Test
    fun `queued reversal notifies coherent owner state and next worker moves without a skipped epoch`() = withOwner {
        PhysicsCoordinator(1, automaticFallback = false).use { coordinator ->
            val world = CoreWorld.createEmpty(NoOpTickManager, coordinator)
            try {
                val rail = createStraightRailFromSegments(world, PrimeCurveGenerator.buildStraight(200.0))
                val train = createTrainWithConfig("owner-reverse", rail, world, listOf(10.0))
                var ticks = 0
                val controller = object : TrainController(train) {
                    init { speed = 10.0 }
                    override fun tick(deltaT: Double) {
                        ticks++
                        moveControlledTrain(0.5, 10.0)
                    }
                }
                train.setControllerForTest(controller)
                coordinator.start()
                val first = coordinator.stepSimulation(50.0)
                first.completion.get(5, TimeUnit.SECONDS)
                val oldFrame = train.physicsSnapshotForTest
                val oldWorld = world.latestWorldFrame()
                val owner = Thread.currentThread()
                var eventThread: Thread? = null
                var eventFrame: TrainFrameSnapshot? = null
                var coherent = false
                MainRailEventBus.register(object : EventListener {
                    @HandlesEvent
                    fun switched(event: TrainSwitchDirectionEvent) {
                        eventThread = Thread.currentThread()
                        eventFrame = event.train.physicsSnapshotForTest
                        val observed = world.latestWorldFrame()
                        coherent = !ThreadGuard.isAsyncTickThread() &&
                            observed.physicsEpoch == first.epoch &&
                            observed.occupancy.physicsEpoch == first.epoch &&
                            observed.trains.single() === eventFrame
                    }
                }).use {
                    val reverse = controller.reverse()
                    assertFalse(reverse.isDone)
                    assertSame(oldFrame, train.physicsSnapshotForTest)
                    coordinator.processBetweenFrames { coordinator.drainBetweenFramesOperations() }
                    reverse.get(5, TimeUnit.SECONDS)
                }
                assertSame(owner, eventThread)
                assertSame(train.physicsSnapshotForTest, eventFrame)
                assertTrue(coherent)
                assertTrue(train.isReversed)
                assertEquals(1, ticks)
                assertEquals(first.epoch, train.physicsSnapshotForTest.physicsEpoch)
                assertEquals(oldFrame.tail.arcLengthInAbMeters, train.physicsSnapshotForTest.head.arcLengthInAbMeters)
                assertTrue(train.physicsSnapshotForTest.headTraversal.isEmpty())
                assertFalse(oldFrame.reversed)
                assertSame(oldFrame, oldWorld.trains.single())
                val reversedHead = train.head.location.position.x()
                val next = coordinator.stepSimulation(50.0)
                next.completion.get(5, TimeUnit.SECONDS)
                assertEquals(first.epoch + 1L, next.epoch)
                assertEquals(2, ticks)
                assertEquals(reversedHead - 0.5, train.head.location.position.x(), 1e-6)
                assertFalse(train.physicsSnapshotForTest.headTraversal.isEmpty())

                // Owner creation now publishes at the completed epoch, so reversal stays usable.
                val created = createTrainWithConfig("new-before-publication", rail, world, listOf(10.0))
                assertEquals(next.epoch, created.physicsSnapshotForTest.physicsEpoch)
                val beforeReverse = train.physicsSnapshotForTest
                val reversedAgain = controller.reverse()
                coordinator.processBetweenFrames { coordinator.drainBetweenFramesOperations() }
                reversedAgain.get(5, TimeUnit.SECONDS)
                assertFalse(train.isReversed)
                assertTrue(beforeReverse.reversed)
                assertEquals(next.epoch, world.latestWorldFrame().physicsEpoch)
                assertTrue(world.latestWorldFrame().trains.all { it.physicsEpoch == next.epoch })
                assertEquals(PhysicsCoordinatorStatus.RUNNING, coordinator.status)
            } finally {
            }
        }
    }

    @Test
    fun `reversal parity cancellation and stale controller failures do not affect another request`() = withOwner {
        PhysicsCoordinator(1, automaticFallback = false).use { coordinator ->
            val world = CoreWorld.createEmpty(NoOpTickManager, coordinator)
            try {
                val rail = createStraightRailFromSegments(world, PrimeCurveGenerator.buildStraight(200.0))
                val train = createTrainWithConfig("reverse-parity", rail, world, listOf(10.0))
                val controller = object : TrainController(train) {}
                train.setControllerForTest(controller)
                val oldFrame = train.physicsSnapshotForTest
                val first = controller.reverse()
                val second = controller.reverse()
                coordinator.processBetweenFrames { coordinator.drainBetweenFramesOperations() }
                first.get(5, TimeUnit.SECONDS)
                second.get(5, TimeUnit.SECONDS)
                assertSame(oldFrame, train.physicsSnapshotForTest)

                val cancelledObserver = controller.reverse()
                val observer = controller.reverse()
                val last = controller.reverse()
                cancelledObserver.cancel(false)
                coordinator.processBetweenFrames { coordinator.drainBetweenFramesOperations() }
                observer.get(5, TimeUnit.SECONDS)
                last.get(5, TimeUnit.SECONDS)
                assertTrue(train.isReversed)

                val stale = controller.reverse()
                train.setControllerForTest(null)
                coordinator.processBetweenFrames { coordinator.drainBetweenFramesOperations() }
                assertThrows(ExecutionException::class.java) { stale.get(5, TimeUnit.SECONDS) }
                assertTrue(train.isReversed)
                train.setControllerForTest(controller)
                val pending = controller.reverse()
                coordinator.beginShutdown()
                assertThrows(ExecutionException::class.java) { pending.get(5, TimeUnit.SECONDS) }
                assertTrue(controller.reverse().isCompletedExceptionally)
                assertTrue(train.isReversed)
            } finally {
            }
        }
    }

    private fun <T> withOwner(action: () -> T): T {
        val owner = Thread.currentThread()
        return ThreadGuardHost.registerPlatformBridge(object : ThreadGuardPlatformBridge {
            override fun isMainThread(): Boolean = Thread.currentThread() === owner
        }).use { action() }
    }

    private object NoOpTickManager : TickManager {
        override fun register(obj: TickingObject) = Unit
        override fun unregister(obj: TickingObject) = Unit
        override fun preTick(currentTimeMs: Long) = Unit
        override fun postTick() = Unit
        override fun <T> scheduleMainThreadPostTickTask(task: Callable<T>): Future<T> =
            FutureTask(task).also { it.run() }
    }
}
