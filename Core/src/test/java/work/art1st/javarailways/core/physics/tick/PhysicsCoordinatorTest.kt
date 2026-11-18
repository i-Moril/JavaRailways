package work.art1st.javarailways.core.physics.tick

import work.art1st.javarailways.core.physics.train.physicsSnapshotForTest
import work.art1st.javarailways.core.testing.IsolateGlobalHalt

import work.art1st.javarailways.core.physics.train.onOwnerForTest

import work.art1st.javarailways.core.physics.train.setControllerForTest

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import work.art1st.javarailways.core.api.control.TrainController
import work.art1st.javarailways.core.api.event.CollisionEvent
import work.art1st.javarailways.core.api.event.processor.EventListener
import work.art1st.javarailways.core.api.event.processor.PhysicsRailEventBus
import work.art1st.javarailways.core.api.event.processor.HandlesEvent
import work.art1st.javarailways.core.api.util.annotation.AsyncEventApi
import work.art1st.javarailways.core.api.physics.train.TrainFrameSnapshot
import work.art1st.javarailways.core.api.physics.rail.RailInterval
import work.art1st.javarailways.core.api.physics.RailwayEpochProcessor
import work.art1st.javarailways.core.api.util.tick.TickManager
import work.art1st.javarailways.core.api.threading.host.ThreadGuardHost
import work.art1st.javarailways.core.api.threading.host.ThreadGuardPlatformBridge
import work.art1st.javarailways.core.physics.CoreWorld
import work.art1st.javarailways.core.physics.rail.RailLocationWithFacing
import work.art1st.javarailways.core.physics.rail.curve.PrimeCurveGenerator
import work.art1st.javarailways.core.physics.train.CoreTrain
import work.art1st.javarailways.core.control.train.MockTrainController
import work.art1st.javarailways.core.physics.train.createStraightRailFromSegments
import work.art1st.javarailways.core.physics.train.createTrainWithConfig
import java.util.concurrent.Callable
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CountDownLatch
import java.util.concurrent.ExecutionException
import java.util.concurrent.Executors
import java.util.concurrent.Future
import java.util.concurrent.FutureTask
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicReference

class PhysicsCoordinatorTest {
    @Test
    fun `worker preparation sees candidate while close leaves both public frames untouched`() {
        val coordinator = PhysicsCoordinator(1, automaticFallback = false)
        val world = CoreWorld.createEmpty(DummyTickManager, coordinator)
        val entered = CountDownLatch(1)
        val release = CountDownLatch(1)
        val seen = AtomicReference<TrainFrameSnapshot>()
        val hookThread = AtomicReference<Thread>()
        try {
            val rail = createStraightRailFromSegments(world, PrimeCurveGenerator.buildStraight(200.0, 1))
            val train = createTrainWithConfig("frame-hook", rail, world, listOf(10.0))
            val old = train.physicsSnapshotForTest
            val oldWorld = world.latestWorldFrame()
            world.drainPublishedTrainFrames()
            train.setControllerForTest(object : TrainController(train) {
                override fun tick(deltaT: Double) { speed = 10.0; super.tick(deltaT) }
                override fun preparePhysicsStepPublication(frame: TrainFrameSnapshot) {
                    hookThread.set(Thread.currentThread())
                    seen.set(frame)
                    entered.countDown()
                    var interrupted = false
                    while (true) {
                        try { check(release.await(5, TimeUnit.SECONDS)); break }
                        catch (_: InterruptedException) { interrupted = true }
                    }
                    if (interrupted) Thread.currentThread().interrupt()
                }
            })
            coordinator.start()
            val ticket = coordinator.stepSimulation(50.0)
            assertTrue(entered.await(5, TimeUnit.SECONDS))
            val frame = seen.get()
            assertEquals(ticket.epoch, frame.physicsEpoch)
            assertEquals(old.head.arcLengthInAbMeters + 0.5, frame.head.arcLengthInAbMeters, 1e-9)
            assertEquals(10.0, frame.speedMetersPerSecond)
            assertTrue(frame.bodyTraversal.isNotEmpty())
            assertTrue(hookThread.get().name.startsWith("JavaRailways-PhysicsWorker-"))
            assertSame(old, train.physicsSnapshot)
            assertSame(oldWorld, world.latestWorldFrame())
            assertTrue(world.drainPublishedTrainFrames().isEmpty())
            // Worker preparation runs outside stateLock, so close can finish first.
            val closer = Executors.newSingleThreadExecutor()
            try { closer.submit { coordinator.close() }.get(5, TimeUnit.SECONDS) }
            finally { closer.shutdownNow() }
            assertThrows(ExecutionException::class.java) { ticket.completion.get(5, TimeUnit.SECONDS) }
            release.countDown()
            hookThread.get().join(5000)
            assertTrue(!hookThread.get().isAlive)
            assertSame(old, train.physicsSnapshot)
            assertSame(oldWorld, world.latestWorldFrame())
            assertTrue(world.drainPublishedTrainFrames().isEmpty())
            assertEquals(PhysicsCoordinatorStatus.CLOSED, coordinator.status)
        } finally { release.countDown(); coordinator.close() }
    }

    @ParameterizedTest
    @ValueSource(doubles = [75.0, 350.0])
    fun `public world timing bound matches the actual accepted simulation step`(maximumMillis: Double) {
        PhysicsCoordinator(1, automaticFallback = false, maxPhysicsDeltaMillis = maximumMillis).use { coordinator ->
            val world: work.art1st.javarailways.core.api.physics.World =
                CoreWorld.createEmpty(DummyTickManager, coordinator)
            assertEquals(maximumMillis * 0.001, world.maximumPhysicsDeltaSeconds)
            coordinator.start()
            coordinator.stepSimulation(maximumMillis).completion.get(5, TimeUnit.SECONDS)
            assertThrows(IllegalArgumentException::class.java) {
                coordinator.stepSimulation(maximumMillis + 1.0)
            }
        }
    }

    @Test
    fun `movement hold preserves occupancy while other trains move and release resumes`() {
        PhysicsCoordinator(2, automaticFallback = false).use { coordinator ->
            val world = CoreWorld.createEmpty(DummyTickManager, coordinator)
            try {
                val rail = createStraightRailFromSegments(world, PrimeCurveGenerator.buildStraight(500.0, 1))
                val held = createTrainWithConfig("held", rail, world, listOf(10.0))
                val moving = createTrainWithConfig("moving", rail, world, listOf(10.0))
                world.onOwnerForTest {
                    moving.setLocation(RailLocationWithFacing(rail.viewAB, 150.0))
                    moving.commit()
                }
                val heldTicks = AtomicInteger()
                // A hold clears published physical velocity. Resumption comes from a persistent
                // controller command, not restoration of a stale pre-hold speed buffer.
                held.setControllerForTest(object : TrainController(held) {
                    init { speed = 10.0 }
                    override fun tick(deltaT: Double) {
                        heldTicks.incrementAndGet()
                        speed = 10.0
                        moveControlledTrain(10.0 * deltaT * 0.001, 10.0)
                    }
                })
                moving.setControllerForTest(MockTrainController(moving, 10.0))
                val position = held.head.location.position.x()
                val otherPosition = moving.head.location.position.x()
                val occupancy = held.physicsSnapshotForTest.occupiedIntervals
                world.onOwnerForTest { held.setMovementHeld(true) }
                held.moveTrainForward(1.0)
                assertEquals(position, held.head.location.position.x())
                coordinator.start()
                coordinator.stepSimulation(50.0).completion.get(5, TimeUnit.SECONDS)
                assertEquals(position, held.head.location.position.x())
                assertEquals(0.0, held.physicsSnapshotForTest.speedMetersPerSecond)
                assertEquals(0, heldTicks.get(), "configuration hold must not invoke the ordinary control tick")
                assertEquals(occupancy, held.physicsSnapshotForTest.occupiedIntervals)
                assertTrue(held.physicsSnapshotForTest.cars.flatMap { listOf(it.state) + it.bogies }.all {
                    it.velocityX == 0.0 && it.velocityY == 0.0 && it.velocityZ == 0.0
                })
                assertEquals(otherPosition + 0.5, moving.head.location.position.x(), 1.0e-9)
                assertSame(held, world.getTrain(held.id))
                world.onOwnerForTest { held.setMovementHeld(false) }
                coordinator.stepSimulation(50.0).completion.get(5, TimeUnit.SECONDS)
                assertEquals(position + 0.5, held.head.location.position.x(), 1.0e-9)
                assertEquals(10.0, held.physicsSnapshotForTest.speedMetersPerSecond)
                assertEquals(1, heldTicks.get(), "release resumes the same controller's retained command")
            } finally {
                coordinator.close()
            }
        }
    }

    @Test
    fun `published collision freezes stationary controller before its tick can accelerate`() {
        PhysicsCoordinator(workerThreads = 2, automaticFallback = false).use { coordinator ->
            // use preserves the primary assertion failure while closing the owned coordinator.
            AutoCloseable {
                coordinator.close()
            }.use {
                val world = CoreWorld.createEmpty(DummyTickManager, coordinator)
                val rail = createStraightRailFromSegments(world, PrimeCurveGenerator.buildStraight(500.0))
                val first = createTrainWithConfig("first", rail, world, listOf(10.0))
                val second = createTrainWithConfig("second", rail, world, listOf(10.0))
                val calls = AtomicInteger()
                listOf(first, second).forEach { train ->
                    train.setControllerForTest(object : TrainController(train) {
                        override fun tick(deltaT: Double) {
                            calls.incrementAndGet()
                            moveControlledTrain(0.5, 10.0)
                        }
                    })
                }
                val before = listOf(first.physicsSnapshotForTest, second.physicsSnapshotForTest)
                coordinator.start()
                coordinator.stepSimulation(50.0).completion.get(5, TimeUnit.SECONDS)
                assertEquals(0, calls.get(), "neither controller may mutate beyond the collision observation")
                listOf(first, second).forEachIndexed { index, train ->
                    assertEquals(before[index].head, train.physicsSnapshotForTest.head)
                    assertEquals(before[index].tail, train.physicsSnapshotForTest.tail)
                }
            }
        }
    }

    @Test
    fun `derailed train remains a collision obstacle for a controlled train`() = withMainThread {
        PhysicsCoordinator(workerThreads = 2, automaticFallback = false).use { coordinator ->
            AutoCloseable {
                coordinator.close()
            }.use {
                val world = CoreWorld.createEmpty(DummyTickManager, coordinator)
                val rail = createStraightRailFromSegments(world, PrimeCurveGenerator.buildStraight(500.0))
                val moving = createTrainWithConfig("moving", rail, world, listOf(10.0))
                val obstacle = createTrainWithConfig("derailed", rail, world, listOf(10.0))
                obstacle.derail("test obstacle")
                assertTrue(obstacle.isDerailed)
                val calls = AtomicInteger()
                moving.setControllerForTest(object : TrainController(moving) {
                    override fun tick(deltaT: Double) {
                        calls.incrementAndGet()
                        moveControlledTrain(0.5, 10.0)
                    }
                })
                val before = moving.physicsSnapshotForTest
                val listener = CollisionCounter()
                PhysicsRailEventBus.register(listener).use {
                    coordinator.start()
                    coordinator.stepSimulation(50.0).completion.get(5, TimeUnit.SECONDS)
                    assertEquals(1, listener.count.get())
                    assertEquals(0, calls.get(), "a derailed obstacle must still freeze the approaching controller")
                    assertEquals(before.head, moving.physicsSnapshotForTest.head)
                    assertEquals(before.tail, moving.physicsSnapshotForTest.tail)
                    world.onOwnerForTest { coordinator.drainBetweenFramesOperations() }
                    assertTrue(moving.isDerailed)
                    assertEquals(1, listener.count.get())
                }
            }
        }
    }

    @Test
    fun `configured workers execute controller batches concurrently`() {
        val workerThreads = 4
        val controllerCount = 8
        PhysicsCoordinator(
            workerThreads = workerThreads,
            epochOverloadThresholdMillis = 1_000_000L,
            automaticFallback = false
        ).use { coordinator ->
            val world = CoreWorld.createEmpty(DummyTickManager, coordinator)
            val rail = createStraightRailFromSegments(world, PrimeCurveGenerator.buildStraight(500.0))
            val enteredWorkers = CountDownLatch(workerThreads)
            val releaseWorkers = CountDownLatch(1)
            val inFlight = AtomicInteger()
            val peakInFlight = AtomicInteger()
            val invocations = AtomicInteger()
            val workerNames = ConcurrentHashMap.newKeySet<String>()

            repeat(controllerCount) { index ->
                val train = createTrainWithConfig("concurrent-$index", rail, world, listOf(10.0))
                train.world.onOwnerForTest {
                    train.setLocation(checkNotNull(RailLocationWithFacing(rail.viewAB, 0.0).forward(20.0 + index * 30.0)))
                    train.commitMaintenancePlacement()
                }
                train.setControllerForTest(object : TrainController(train) {
                    override fun tick(deltaT: Double) {
                        val currentInFlight = inFlight.incrementAndGet()
                        peakInFlight.accumulateAndGet(currentInFlight, ::maxOf)
                        workerNames += Thread.currentThread().name
                        enteredWorkers.countDown()
                        try {
                            check(releaseWorkers.await(5, TimeUnit.SECONDS)) { "timed out waiting to release workers" }
                            invocations.incrementAndGet()
                        } finally {
                            inFlight.decrementAndGet()
                        }
                    }
                })
            }

            coordinator.start()
            try {
                val ticket = coordinator.stepSimulation(50.0)
                assertTrue(enteredWorkers.await(5, TimeUnit.SECONDS), "all configured workers should enter the epoch")
                assertEquals(workerThreads, peakInFlight.get())
                assertEquals(workerThreads, workerNames.size)
                assertTrue(workerNames.all { it.startsWith("JavaRailways-PhysicsWorker-") })

                releaseWorkers.countDown()
                ticket.await()
                assertEquals(controllerCount, invocations.get())
            } finally {
                releaseWorkers.countDown()
                coordinator.close()
            }
        }
    }

    @Test
    fun `isolated simulation advances with caller supplied logical delta`() {
        PhysicsCoordinator(
            workerThreads = 2,
            epochOverloadThresholdMillis = 1_000_000L,
            automaticFallback = false
        ).use { coordinator ->
            val world = CoreWorld.createEmpty(DummyTickManager, coordinator)
            val rail = createStraightRailFromSegments(world, PrimeCurveGenerator.buildStraight(500.0))
            val train = createTrainWithConfig("simulation-step", rail, world, listOf(10.0))
            val deltas = mutableListOf<Double>()
            train.setControllerForTest(object : TrainController(train) {
                override fun tick(deltaT: Double) { synchronized(deltas) { deltas += deltaT } }
            })
            coordinator.start()
            try {
                val first = coordinator.stepSimulation(50.0).await()
                val second = coordinator.stepSimulation(50.0).await()

                assertEquals(PhysicsWakeSource.SIMULATION, first.source)
                assertEquals(listOf(50.0, 50.0), deltas)
                assertEquals(first.epoch + 1, second.epoch)
            } finally {
                coordinator.close()
            }
        }
    }

    @Test
    fun `controllers and frame processors prepare concurrently before the world publishes`() {
        PhysicsCoordinator(
            workerThreads = 2,
            epochOverloadThresholdMillis = 1_000_000L,
            automaticFallback = false
        ).use { coordinator ->
            val world = CoreWorld.createEmpty(DummyTickManager, coordinator)
            val rail = createStraightRailFromSegments(world, PrimeCurveGenerator.buildStraight(500.0))
            val first = createTrainWithConfig("processor-first", rail, world, listOf(10.0))
            val second = createTrainWithConfig("processor-second", rail, world, listOf(10.0))
            world.onOwnerForTest {
                second.setLocation(RailLocationWithFacing(rail.viewAB, 75.0))
                second.commit()
            }
            val trains = listOf(first, second)
            val previous = world.latestWorldFrame()
            val prepared = CountDownLatch(trains.size)
            val preparedFrames = ConcurrentHashMap<String, TrainFrameSnapshot>()
            val processedThreads = ConcurrentHashMap<String, String>()
            trains.forEach { train ->
                train.setControllerForTest(object : TrainController(train) {
                    override fun tick(deltaT: Double) {
                        speed = 10.0
                        super.tick(deltaT)
                    }

                    override fun preparePhysicsStepPublication(frame: TrainFrameSnapshot) {
                        preparedFrames[train.id] = frame
                        prepared.countDown()
                        check(prepared.await(5, TimeUnit.SECONDS)) { "other train never prepared concurrently" }
                        assertSame(previous, world.latestWorldFrame())
                    }
                })
            }
            var completedEpoch = -1L
            coordinator.registerPublishedFrameProcessor(object : PublishedTrainFrameProcessor {
                override fun process(frame: TrainFrameSnapshot) {
                    processedThreads[frame.trainId] = Thread.currentThread().name
                    assertSame(preparedFrames[frame.trainId], frame)
                    assertEquals(previous.physicsEpoch + 1, frame.physicsEpoch)
                    assertSame(previous, world.latestWorldFrame())
                }

                override fun completeEpoch(liveTrainIds: Set<String>, physicsEpoch: Long) {
                    assertEquals(trains.map { it.id }.toSet(), liveTrainIds)
                    completedEpoch = physicsEpoch
                }
            })
            coordinator.start()
            try {
                val ticket = coordinator.stepSimulation(50.0)
                ticket.await()

                assertEquals(ticket.epoch, completedEpoch)
                assertEquals(trains.size, processedThreads.values.toSet().size)
                assertTrue(processedThreads.values.all { it.startsWith("JavaRailways-PhysicsWorker-") })
                world.latestWorldFrame().trains.forEach { frame ->
                    assertSame(preparedFrames[frame.trainId], frame)
                    assertSame(frame, world.getTrain(frame.trainId)?.physicsSnapshot)
                }
            } finally {
                coordinator.close()
            }
        }
    }

    @Test
    fun `physics publishes one immutable versioned frame per active train`() {
        PhysicsCoordinator(
            workerThreads = 1,
            fallbackPeriodMillis = 1_000_000L,
            mainHeartbeatTimeoutMillis = 1_000_000L,
            epochOverloadThresholdMillis = 1_000_000L
        ).use { coordinator ->
            val world = CoreWorld.createEmpty(DummyTickManager, coordinator)
            val rail = createStraightRailFromSegments(world, PrimeCurveGenerator.buildStraight(500.0))
            val train = createTrainWithConfig("render-dirty", rail, world, listOf(10.0))
            val initialFrame = train.physicsSnapshotForTest
            train.setControllerForTest(ConstantSpeedController(train))
            coordinator.start()
            try {
                val firstTicket = coordinator.wakeFromMainThread()
                firstTicket.await()
                val firstFrame = world.drainPublishedTrainFrames().single()

                assertEquals(firstTicket.epoch, firstFrame.physicsEpoch)
                assertTrue(firstFrame.revision > initialFrame.revision)
                assertEquals(train.id, firstFrame.trainId)
                assertNotEquals(initialFrame.cars.single().state.positionValue(), firstFrame.cars.single().state.positionValue())
                assertEquals(firstFrame, train.physicsSnapshotForTest)

                val secondTicket = coordinator.wakeFromMainThread()
                secondTicket.await()
                val thirdTicket = coordinator.wakeFromMainThread()
                thirdTicket.await()
                val coalesced = world.drainPublishedTrainFrames().single()

                assertEquals(thirdTicket.epoch, coalesced.physicsEpoch)
                assertTrue(coalesced.revision > firstFrame.revision)
            } finally {
                coordinator.close()
            }
        }
    }

    @Test
    fun `ticket completes only after an exact coherent world frame is published`() {
        PhysicsCoordinator(
            workerThreads = 1,
            epochOverloadThresholdMillis = 1_000_000L,
            automaticFallback = false
        ).use { coordinator ->
            val world = CoreWorld.createEmpty(DummyTickManager, coordinator)
            val rail = createStraightRailFromSegments(world, PrimeCurveGenerator.buildStraight(500.0))
            val trainB = createTrainWithConfig("world-frame-b", rail, world, listOf(10.0))
            val trainA = createTrainWithConfig("world-frame-a", rail, world, listOf(10.0))
            trainA.setControllerForTest(ConstantSpeedController(trainA))
            trainB.setControllerForTest(ConstantSpeedController(trainB))
            coordinator.start()
            try {
                val ticket = coordinator.stepSimulation(50.0)
                ticket.await()

                val frame = world.latestWorldFrame()
                assertEquals(ticket.epoch, frame.physicsEpoch)
                assertEquals(world.topologyRevision, frame.topologyRevision)
                assertEquals(ticket.epoch, frame.occupancy.physicsEpoch)
                assertEquals(listOf(trainA.id, trainB.id).sorted(), frame.trains.map { it.trainId })
                assertTrue(frame.trains.all { it.physicsEpoch == ticket.epoch })
                val trainASpan = frame.trains.single { it.trainId == trainA.id }.sweptSpans.single()
                assertEquals(
                    listOf(trainB.id),
                    frame.occupancy.blockingTrainIds(
                        listOf(RailInterval(trainASpan.railId, trainASpan.minArcAB, trainASpan.maxArcAB)),
                        excludedTrainId = trainA.id
                    )
                )
                assertThrows(UnsupportedOperationException::class.java) {
                    @Suppress("UNCHECKED_CAST")
                    (frame.trains as MutableList<TrainFrameSnapshot>).clear()
                }
            } finally {
                coordinator.close()
            }
        }
    }

    @Test
    fun `exact ticket waits for synchronous railway epoch processor`() {
        PhysicsCoordinator(
            workerThreads = 1,
            epochOverloadThresholdMillis = 1_000_000L,
            automaticFallback = false
        ).use { coordinator ->
            val world = CoreWorld.createEmpty(DummyTickManager, coordinator)
            val entered = CountDownLatch(1)
            val release = CountDownLatch(1)
            coordinator.registerRailwayEpochProcessor(RailwayEpochProcessor { frame ->
                assertEquals(1L, frame.physicsEpoch)
                entered.countDown()
                check(release.await(5, TimeUnit.SECONDS)) { "timed out waiting to release epoch processor" }
            })
            coordinator.start()
            try {
                val ticket = coordinator.stepSimulation(50.0)
                assertTrue(entered.await(5, TimeUnit.SECONDS))
                assertEquals(0L, world.latestWorldFrame().physicsEpoch)
                assertTrue(!ticket.isDone)

                release.countDown()
                ticket.await()
                assertEquals(ticket.epoch, world.latestWorldFrame().physicsEpoch)
            } finally {
                release.countDown()
                coordinator.close()
            }
        }
    }

    @Test
    @IsolateGlobalHalt
    fun `railway epoch processor failure stalls without publishing candidate frame`() {
        PhysicsCoordinator(
            workerThreads = 1,
            epochOverloadThresholdMillis = 1_000_000L,
            automaticFallback = false
        ).use { coordinator ->
            val world = CoreWorld.createEmpty(DummyTickManager, coordinator)
            coordinator.registerRailwayEpochProcessor(RailwayEpochProcessor {
                error("signal recomputation failed")
            })
            coordinator.start()
            try {
                val failure = assertThrows(ExecutionException::class.java) {
                    coordinator.stepSimulation(50.0).await()
                }

                assertTrue(failure.cause is PhysicsStalledException)
                assertEquals(PhysicsCoordinatorStatus.STALLED, coordinator.status)
                assertEquals(0L, world.latestWorldFrame().physicsEpoch)
            } finally {
                coordinator.close()
            }
        }
    }

    @Test
    fun `railway epoch processor membership is static after start`() {
        PhysicsCoordinator(
            workerThreads = 1,
            epochOverloadThresholdMillis = 1_000_000L,
            automaticFallback = false
        ).use { coordinator ->
            CoreWorld.createEmpty(DummyTickManager, coordinator)
            val processor = RailwayEpochProcessor { }
            coordinator.registerRailwayEpochProcessor(processor)
            coordinator.start()
            try {
                assertThrows(IllegalStateException::class.java) {
                    coordinator.registerRailwayEpochProcessor(RailwayEpochProcessor { })
                }
                assertThrows(IllegalStateException::class.java) {
                    coordinator.unregisterRailwayEpochProcessor(processor)
                }
            } finally {
                coordinator.close()
            }
        }
    }

    @Test
    fun `closed coordinator rejects new railway epoch processor`() {
        PhysicsCoordinator(
            workerThreads = 1,
            epochOverloadThresholdMillis = 1_000_000L,
            automaticFallback = false
        ).use { coordinator ->
            CoreWorld.createEmpty(DummyTickManager, coordinator)
            coordinator.close()

            assertThrows(IllegalStateException::class.java) {
                coordinator.registerRailwayEpochProcessor(RailwayEpochProcessor { })
            }
        }
    }

    @Test
    fun `close remains terminal after an in flight worker returns late`() {
        PhysicsCoordinator(
            workerThreads = 1,
            epochOverloadThresholdMillis = 1_000_000L,
            automaticFallback = false
        ).use { coordinator ->
            val world = CoreWorld.createEmpty(DummyTickManager, coordinator)
            val rail = createStraightRailFromSegments(world, PrimeCurveGenerator.buildStraight(500.0))
            val train = createTrainWithConfig("close-in-flight-worker", rail, world, listOf(10.0))
            val coordinatorThread = AtomicReference<Thread>()
            val workerThread = AtomicReference<Thread>()
            val entered = CountDownLatch(1)
            val interrupted = CountDownLatch(1)
            val release = CountDownLatch(1)
            val ticks = AtomicInteger()
            coordinator.registerRailwayEpochProcessor(RailwayEpochProcessor {
                coordinatorThread.set(Thread.currentThread())
            })
            train.setControllerForTest(object : TrainController(train) {
                override fun tick(deltaT: Double) {
                    if (ticks.incrementAndGet() == 1) return
                    workerThread.set(Thread.currentThread())
                    entered.countDown()
                    try {
                        check(release.await(5, TimeUnit.SECONDS)) { "timed out waiting to release worker" }
                    } catch (_: InterruptedException) {
                        interrupted.countDown()
                        check(release.await(5, TimeUnit.SECONDS)) { "timed out waiting for late worker return" }
                    }
                }
            })
            coordinator.start()
            try {
                coordinator.stepSimulation(50.0).completion.get(5, TimeUnit.SECONDS)
                val previousWorldFrame = world.latestWorldFrame()
                val previousTrainFrame = train.physicsSnapshotForTest
                val ticket = coordinator.stepSimulation(50.0)
                assertTrue(entered.await(5, TimeUnit.SECONDS), "worker should be running before close")

                coordinator.close()
                val failure = assertThrows(ExecutionException::class.java) {
                    ticket.completion.get(5, TimeUnit.SECONDS)
                }
                assertTrue(failure.cause is PhysicsStalledException)
                assertTrue(interrupted.await(5, TimeUnit.SECONDS), "close should interrupt the running worker")
                release.countDown()
                coordinatorThread.get().join(5_000L)
                workerThread.get().join(5_000L)

                assertTrue(!coordinatorThread.get().isAlive, "coordinator should exit after close")
                assertTrue(!workerThread.get().isAlive, "late worker should exit after release")
                assertEquals(PhysicsCoordinatorStatus.CLOSED, coordinator.status)
                assertSame(previousWorldFrame, world.latestWorldFrame())
                assertSame(previousTrainFrame, train.physicsSnapshotForTest)
                assertThrows(IllegalStateException::class.java) { coordinator.captureCurrentTicket() }
                assertThrows(IllegalStateException::class.java) { coordinator.stepSimulation(50.0) }
                coordinator.close()
                assertEquals(PhysicsCoordinatorStatus.CLOSED, coordinator.status)
            } finally {
                release.countDown()
                coordinator.close()
            }
        }
    }

    @Test
    fun `close before buffer publication rejects a completed worker epoch`() {
        val coordinatorThread = AtomicReference<Thread>()
        val publicationArmed = AtomicBoolean()
        val entered = CountDownLatch(1)
        val interrupted = CountDownLatch(1)
        val release = CountDownLatch(1)
        PhysicsCoordinator(
            workerThreads = 1,
            nanoTime = {
                // Only the coordinator's first clock read after workers finish is armed.
                // Main-thread request allocation and worker timing cannot enter this barrier.
                if (Thread.currentThread() === coordinatorThread.get() && publicationArmed.compareAndSet(true, false)) {
                    entered.countDown()
                    try {
                        check(release.await(5, TimeUnit.SECONDS)) { "timed out waiting to publish buffers" }
                    } catch (_: InterruptedException) {
                        interrupted.countDown()
                        check(release.await(5, TimeUnit.SECONDS)) { "timed out waiting after close" }
                    }
                }
                System.nanoTime()
            },
            epochOverloadThresholdMillis = 1_000_000L,
            automaticFallback = false
        ).use { coordinator ->
            val world = CoreWorld.createEmpty(DummyTickManager, coordinator)
            val rail = createStraightRailFromSegments(world, PrimeCurveGenerator.buildStraight(500.0))
            val train = createTrainWithConfig("close-before-publication", rail, world, listOf(10.0))
            train.setControllerForTest(MockTrainController(train, 10.0))
            coordinator.registerRailwayEpochProcessor(RailwayEpochProcessor {
                coordinatorThread.set(Thread.currentThread())
            })
            coordinator.start()
            try {
                coordinator.stepSimulation(50.0).completion.get(5, TimeUnit.SECONDS)
                val previousWorldFrame = world.latestWorldFrame()
                val previousTrainFrame = train.physicsSnapshotForTest
                val previousMetrics = coordinator.latestMetrics()
                val previousHead = train.head.location
                assertEquals(20.5, previousHead.position.x())
                assertEquals(10.0, train.speed)
                assertSame(previousTrainFrame, world.drainPublishedTrainFrames().single())
                publicationArmed.set(true)
                val ticket = coordinator.stepSimulation(50.0)
                assertTrue(entered.await(5, TimeUnit.SECONDS), "workers must finish before close")

                coordinator.close()
                val failure = assertThrows(ExecutionException::class.java) {
                    ticket.completion.get(5, TimeUnit.SECONDS)
                }
                assertTrue(failure.cause is PhysicsStalledException)
                assertTrue(interrupted.await(5, TimeUnit.SECONDS))
                release.countDown()
                coordinatorThread.get().join(5_000L)

                assertTrue(!coordinatorThread.get().isAlive)
                assertEquals(PhysicsCoordinatorStatus.CLOSED, coordinator.status)
                assertSame(previousWorldFrame, world.latestWorldFrame())
                assertSame(previousTrainFrame, train.physicsSnapshotForTest)
                assertSame(previousHead, train.head.location)
                assertEquals(10.0, train.speed)
                assertTrue(world.drainPublishedTrainFrames().isEmpty(), "closed epoch must not enqueue a visual frame")
                assertSame(previousMetrics, coordinator.latestMetrics())
            } finally {
                release.countDown()
                coordinator.close()
            }
        }
    }

    @ParameterizedTest
    @ValueSource(booleans = [false, true])
    fun `close rejects late epoch processor publication even after interruption is consumed`(overloaded: Boolean) {
        val clock = AtomicLong()
        PhysicsCoordinator(
            workerThreads = 1,
            nanoTime = clock::get,
            epochOverloadThresholdMillis = 1L,
            overloadsBeforeStall = 1,
            automaticFallback = false
        ).use { coordinator ->
            val world = CoreWorld.createEmpty(DummyTickManager, coordinator)
            val coordinatorThread = AtomicReference<Thread>()
            val entered = CountDownLatch(1)
            val interrupted = CountDownLatch(1)
            val release = CountDownLatch(1)
            coordinator.registerRailwayEpochProcessor(RailwayEpochProcessor { frame ->
                coordinatorThread.set(Thread.currentThread())
                if (frame.physicsEpoch > 1L) {
                    entered.countDown()
                    try {
                        check(release.await(5, TimeUnit.SECONDS)) { "timed out waiting to release epoch processor" }
                    } catch (_: InterruptedException) {
                        interrupted.countDown()
                        check(release.await(5, TimeUnit.SECONDS)) { "timed out waiting for late processor return" }
                    }
                    if (overloaded) clock.addAndGet(TimeUnit.MILLISECONDS.toNanos(2L))
                }
            })
            coordinator.start()
            try {
                coordinator.stepSimulation(50.0).completion.get(5, TimeUnit.SECONDS)
                val previousFrame = world.latestWorldFrame()
                val previousMetrics = coordinator.latestMetrics()
                val ticket = coordinator.stepSimulation(50.0)
                assertTrue(entered.await(5, TimeUnit.SECONDS), "processor should be running before close")

                coordinator.close()
                val failure = assertThrows(ExecutionException::class.java) {
                    ticket.completion.get(5, TimeUnit.SECONDS)
                }
                assertTrue(failure.cause is PhysicsStalledException)
                assertTrue(interrupted.await(5, TimeUnit.SECONDS), "processor should consume shutdown interruption")
                release.countDown()
                coordinatorThread.get().join(5_000L)

                assertTrue(!coordinatorThread.get().isAlive, "coordinator should exit after late processor return")
                assertEquals(PhysicsCoordinatorStatus.CLOSED, coordinator.status)
                assertSame(previousFrame, world.latestWorldFrame())
                assertSame(previousMetrics, coordinator.latestMetrics())
                assertTrue(ticket.completion.isCompletedExceptionally)
            } finally {
                release.countDown()
                coordinator.close()
            }
        }
    }

    @Test
    @IsolateGlobalHalt
    fun `candidate occupancy is revalidated after railway epoch processing`() {
        PhysicsCoordinator(
            workerThreads = 1,
            epochOverloadThresholdMillis = 1_000_000L,
            automaticFallback = false
        ).use { coordinator ->
            val world = CoreWorld.createEmpty(DummyTickManager, coordinator)
            val entered = CountDownLatch(1)
            val release = CountDownLatch(1)
            coordinator.registerRailwayEpochProcessor(RailwayEpochProcessor {
                entered.countDown()
                check(release.await(5, TimeUnit.SECONDS)) { "timed out waiting to release epoch processor" }
            })
            coordinator.start()
            try {
                val ticket = coordinator.stepSimulation(50.0)
                assertTrue(entered.await(5, TimeUnit.SECONDS))
                world.rebuildSweptOccupancyIndex(ticket.epoch)
                release.countDown()

                val failure = assertThrows(ExecutionException::class.java) { ticket.await() }
                assertTrue(failure.cause is PhysicsStalledException)
                assertEquals(PhysicsCoordinatorStatus.STALLED, coordinator.status)
                assertEquals(0L, world.latestWorldFrame().physicsEpoch)
            } finally {
                release.countDown()
                coordinator.close()
            }
        }
    }

    @Test
    fun `railway epoch processor time contributes to epoch metrics`() {
        val clock = AtomicLong()
        PhysicsCoordinator(
            workerThreads = 1,
            nanoTime = clock::get,
            epochOverloadThresholdMillis = 1_000_000L,
            automaticFallback = false
        ).use { coordinator ->
            CoreWorld.createEmpty(DummyTickManager, coordinator)
            coordinator.registerRailwayEpochProcessor(RailwayEpochProcessor {
                clock.addAndGet(TimeUnit.MILLISECONDS.toNanos(7L))
            })
            coordinator.start()
            try {
                val metrics = coordinator.stepSimulation(50.0).await()

                assertEquals(TimeUnit.MILLISECONDS.toNanos(7L), metrics.coordinatorNanos)
                assertEquals(TimeUnit.MILLISECONDS.toNanos(7L), metrics.wallNanos)
            } finally {
                coordinator.close()
            }
        }
    }

    @Test
    fun `stationary active train does not publish visual frames`() {
        PhysicsCoordinator(
            workerThreads = 1,
            fallbackPeriodMillis = 1_000_000L,
            mainHeartbeatTimeoutMillis = 1_000_000L,
            epochOverloadThresholdMillis = 1_000_000L
        ).use { coordinator ->
            val world = CoreWorld.createEmpty(DummyTickManager, coordinator)
            val rail = createStraightRailFromSegments(world, PrimeCurveGenerator.buildStraight(500.0))
            val train = createTrainWithConfig("stationary-render", rail, world, listOf(10.0))
            train.setControllerForTest(MutableSpeedController(train, requestedSpeed = 0.0))
            world.drainPublishedTrainFrames()
            coordinator.start()
            try {
                repeat(3) { coordinator.wakeFromMainThread().await() }

                assertTrue(world.drainPublishedTrainFrames().isEmpty())
            } finally {
                coordinator.close()
            }
        }
    }

    @Test
    fun `moving train publishes one terminal frame when speed reaches zero`() {
        PhysicsCoordinator(
            workerThreads = 1,
            fallbackPeriodMillis = 1_000_000L,
            mainHeartbeatTimeoutMillis = 1_000_000L,
            epochOverloadThresholdMillis = 1_000_000L
        ).use { coordinator ->
            val world = CoreWorld.createEmpty(DummyTickManager, coordinator)
            val rail = createStraightRailFromSegments(world, PrimeCurveGenerator.buildStraight(500.0))
            val train = createTrainWithConfig("stopping-render", rail, world, listOf(10.0))
            val controller = MutableSpeedController(train, requestedSpeed = 10.0)
            train.setControllerForTest(controller)
            coordinator.start()
            try {
                coordinator.wakeFromMainThread().await()
                assertEquals(10.0, world.drainPublishedTrainFrames().single().speedMetersPerSecond)

                controller.requestedSpeed = 0.0
                coordinator.wakeFromMainThread().await()
                assertEquals(0.0, world.drainPublishedTrainFrames().single().speedMetersPerSecond)

                coordinator.wakeFromMainThread().await()
                assertTrue(world.drainPublishedTrainFrames().isEmpty())
            } finally {
                coordinator.close()
            }
        }
    }

    @Test
    fun `physics keeps publishing while visual frames are not consumed`() {
        PhysicsCoordinator(
            workerThreads = 1,
            fallbackPeriodMillis = 1_000_000L,
            mainHeartbeatTimeoutMillis = 1_000_000L,
            epochOverloadThresholdMillis = 1_000_000L
        ).use { coordinator ->
            val world = CoreWorld.createEmpty(DummyTickManager, coordinator)
            val rail = createStraightRailFromSegments(world, PrimeCurveGenerator.buildStraight(500.0))
            val train = createTrainWithConfig("slow-consumer", rail, world, listOf(10.0))
            world.drainPublishedTrainFrames()
            val mailboxBaseline = world.trainFrameMailboxMetrics()
            train.setControllerForTest(ConstantSpeedController(train))
            coordinator.start()
            try {
                repeat(32) { coordinator.wakeFromMainThread().await() }

                val metrics = world.trainFrameMailboxMetrics()
                assertEquals(1, metrics.size)
                assertEquals(mailboxBaseline.coalescedFrames + 31L, metrics.coalescedFrames)
                assertEquals(mailboxBaseline.droppedCapacityFrames, metrics.droppedCapacityFrames)
                assertEquals(32L, world.drainPublishedTrainFrames().single().physicsEpoch)
            } finally {
                coordinator.close()
            }
        }
    }

    @Test
    fun `tick end capture returns the currently running ticket`() {
        PhysicsCoordinator(
            workerThreads = 1,
            fallbackPeriodMillis = 1_000_000L,
            mainHeartbeatTimeoutMillis = 1_000_000L,
            epochOverloadThresholdMillis = 1_000_000L
        ).use { coordinator ->
            val world = CoreWorld.createEmpty(DummyTickManager, coordinator)
            val rail = createStraightRailFromSegments(world, PrimeCurveGenerator.buildStraight(500.0))
            val train = createTrainWithConfig("blocking", rail, world, listOf(10.0))
            val entered = CountDownLatch(1)
            val release = CountDownLatch(1)
            train.setControllerForTest(BlockingController(train, entered, release))
            coordinator.start()
            try {
                val startedTicket = coordinator.wakeFromMainThread()
                assertTrue(entered.await(5, TimeUnit.SECONDS), "controller should enter the epoch")
                val duplicateWakeTicket = coordinator.wakeFromMainThread()
                val capturedAtTickEnd = coordinator.captureCurrentTicket()
                assertTrue(startedTicket === duplicateWakeTicket)
                assertTrue(startedTicket === capturedAtTickEnd)
                release.countDown()
                capturedAtTickEnd.await()
            } finally {
                release.countDown()
                coordinator.close()
            }
        }
    }

    @Test
    fun `structural mutation awaits current ticket and blocks new epochs without holding state lock`() {
        val clock = AtomicLong(1_000_000_000L)
        PhysicsCoordinator(
            workerThreads = 1,
            nanoTime = clock::get,
            mainHeartbeatTimeoutMillis = 1L,
            epochOverloadThresholdMillis = 1_000_000L,
            automaticFallback = false
        ).use { coordinator ->
            val world = CoreWorld.createEmpty(DummyTickManager, coordinator)
            val entered = CountDownLatch(1)
            val release = CountDownLatch(1)
            val executor = Executors.newSingleThreadExecutor()
            try {
                val rail = createStraightRailFromSegments(world, PrimeCurveGenerator.buildStraight(500.0))
                val train = createTrainWithConfig("structural-wait", rail, world, listOf(10.0))
                train.setControllerForTest(BlockingController(train, entered, release))
                coordinator.start()
                val ticket = coordinator.stepSimulation(50.0)
                assertTrue(entered.await(5, TimeUnit.SECONDS))
                val mutationStarted = CountDownLatch(1)
                val mutationEntered = CountDownLatch(1)
                val releaseMutation = CountDownLatch(1)
                try {
                    val mutation = executor.submit {
                        withMainThread {
                            mutationStarted.countDown()
                            coordinator.withStructuralMutation {
                                check(ticket.isDone) { "mutation must await the captured epoch" }
                                mutationEntered.countDown()
                                check(releaseMutation.await(5, TimeUnit.SECONDS))
                            }
                        }
                    }
                    assertTrue(mutationStarted.await(5, TimeUnit.SECONDS))
                    release.countDown()
                    assertTrue(mutationEntered.await(5, TimeUnit.SECONDS))
                    val frame = world.latestWorldFrame()
                    assertEquals(ticket.epoch, frame.physicsEpoch)
                    clock.addAndGet(TimeUnit.MILLISECONDS.toNanos(100L))
                    // These calls run on a different thread from the held mutation callback. They
                    // must return, and cannot allocate another epoch even though the timer is due.
                    coordinator.timerWake()
                    assertSame(ticket, coordinator.wakeFromMainThread())
                    assertSame(ticket, coordinator.captureCurrentTicket())
                    assertSame(frame, world.latestWorldFrame())
                    releaseMutation.countDown()
                    mutation.get(5, TimeUnit.SECONDS)

                    clock.addAndGet(TimeUnit.MILLISECONDS.toNanos(100L))
                    coordinator.timerWake()
                    val next = coordinator.captureCurrentTicket()
                    assertEquals(ticket.epoch + 1L, next.epoch)
                    assertEquals(PhysicsWakeSource.TIMER_FALLBACK, next.completion.get(5, TimeUnit.SECONDS).source)
                } finally {
                    releaseMutation.countDown()
                }
            } finally {
                release.countDown()
                executor.shutdownNow()
                try {
                    assertTrue(executor.awaitTermination(5, TimeUnit.SECONDS))
                } finally {
                    coordinator.close()
                }
            }
        }
    }

    @Test
    fun `failed structural edit restores epoch admission`() {
        PhysicsCoordinator(workerThreads = 1, automaticFallback = false).use { coordinator ->
            val world = CoreWorld.createEmpty(DummyTickManager, coordinator)
            try {
                coordinator.start()
                val expected = IllegalArgumentException("prepare failed")
                withMainThread {
                    assertSame(expected, assertThrows(IllegalArgumentException::class.java) {
                        coordinator.withStructuralMutation { throw expected }
                    })
                }
                val next = coordinator.stepSimulation(50.0)
                assertEquals(1L, next.completion.get(5, TimeUnit.SECONDS).epoch)
            } finally {
                coordinator.close()
            }
        }
    }

    @ParameterizedTest
    @ValueSource(strings = ["shutdown", "stall", "close"])
    @IsolateGlobalHalt("stall")
    fun `structural scope exit cannot reopen shutdown or terminal coordinator`(transition: String) {
        PhysicsCoordinator(workerThreads = 1, automaticFallback = false).use { coordinator ->
            val world = CoreWorld.createEmpty(DummyTickManager, coordinator)
            try {
                coordinator.start()
                val previous = coordinator.stepSimulation(50.0)
                previous.completion.get(5, TimeUnit.SECONDS)
                val frame = world.latestWorldFrame()
                withMainThread {
                    coordinator.withStructuralMutation {
                        when (transition) {
                            "shutdown" -> coordinator.beginShutdown()
                            "stall" -> coordinator.stall("structural invariant failed")
                            "close" -> coordinator.close()
                        }
                    }
                }
                coordinator.timerWake()
                assertThrows(IllegalStateException::class.java) { coordinator.wakeFromMainThread() }
                assertSame(frame, world.latestWorldFrame())
                assertEquals(
                    when (transition) {
                        "stall" -> PhysicsCoordinatorStatus.STALLED
                        "close" -> PhysicsCoordinatorStatus.CLOSED
                        else -> PhysicsCoordinatorStatus.RUNNING
                    }, coordinator.status
                )
            } finally {
                coordinator.close()
            }
        }
    }

    @Test
    fun `begin shutdown waits for the exact running epoch and prevents later wakes`() {
        val clock = AtomicLong(1_000_000_000L)
        PhysicsCoordinator(
            workerThreads = 1,
            nanoTime = clock::get,
            mainHeartbeatTimeoutMillis = 1L,
            epochOverloadThresholdMillis = 1_000_000L,
            automaticFallback = false
        ).use { coordinator ->
            val world = CoreWorld.createEmpty(DummyTickManager, coordinator)
            val rail = createStraightRailFromSegments(world, PrimeCurveGenerator.buildStraight(500.0))
            val train = createTrainWithConfig("shutdown-running", rail, world, listOf(10.0))
            val entered = CountDownLatch(1)
            val release = CountDownLatch(1)
            val invocations = AtomicInteger()
            train.setControllerForTest(object : TrainController(train) {
                override fun tick(deltaT: Double) {
                    invocations.incrementAndGet()
                    entered.countDown()
                    check(release.await(5, TimeUnit.SECONDS)) { "timed out waiting to release shutdown worker" }
                    speed = 10.0
                    train.moveTrainForward(activeSpeed * deltaT * 0.001)
                }
            })
            coordinator.start()
            try {
                val previousFrame = world.latestWorldFrame()
                val previousHead = train.head.location.arcLength
                val runningTicket = coordinator.stepSimulation(50.0)
                assertTrue(entered.await(5, TimeUnit.SECONDS), "worker should be running before shutdown begins")

                val shutdownTicket = coordinator.beginShutdown()
                assertSame(runningTicket, shutdownTicket)
                assertSame(shutdownTicket, coordinator.beginShutdown())
                assertTrue(!shutdownTicket.isDone, "beginShutdown must not complete or cancel the running epoch")
                assertSame(previousFrame, world.latestWorldFrame())
                assertEquals(PhysicsCoordinatorStatus.RUNNING, coordinator.status)
                assertThrows(IllegalStateException::class.java) { coordinator.wakeFromMainThread() }
                assertThrows(IllegalStateException::class.java) { coordinator.stepSimulation(50.0) }
                assertThrows(IllegalStateException::class.java) { coordinator.start() }
                clock.addAndGet(TimeUnit.MILLISECONDS.toNanos(100L))
                coordinator.timerWake()

                release.countDown()
                val metrics = shutdownTicket.completion.get(5, TimeUnit.SECONDS)
                val finalFrame = world.latestWorldFrame()
                assertEquals(shutdownTicket.epoch, metrics.epoch)
                assertEquals(shutdownTicket.epoch, finalFrame.physicsEpoch)
                assertEquals(shutdownTicket.epoch, finalFrame.occupancy.physicsEpoch)
                assertEquals(shutdownTicket.epoch, finalFrame.trains.single().physicsEpoch)
                assertEquals(previousHead + 0.5, train.head.location.arcLength, 1e-6)
                assertSame(shutdownTicket, coordinator.captureCurrentTicket())
                assertSame(shutdownTicket, coordinator.beginShutdown())

                clock.addAndGet(TimeUnit.MILLISECONDS.toNanos(100L))
                repeat(3) { coordinator.timerWake() }
                assertSame(shutdownTicket, coordinator.captureCurrentTicket())
                assertSame(finalFrame, world.latestWorldFrame())
                assertSame(metrics, coordinator.latestMetrics())
                assertEquals(1, invocations.get())
                assertEquals(PhysicsCoordinatorStatus.RUNNING, coordinator.status)
            } finally {
                release.countDown()
                coordinator.close()
            }
        }
    }

    @ParameterizedTest
    @ValueSource(booleans = [false, true])
    fun `idle shutdown is idempotent and cannot be reopened by start`(started: Boolean) {
        val clock = AtomicLong(1_000_000_000L)
        PhysicsCoordinator(
            workerThreads = 1,
            nanoTime = clock::get,
            mainHeartbeatTimeoutMillis = 1L,
            epochOverloadThresholdMillis = 1_000_000L,
            automaticFallback = false
        ).use { coordinator ->
            val world = CoreWorld.createEmpty(DummyTickManager, coordinator)
            try {
                if (started) {
                    coordinator.start()
                    clock.addAndGet(TimeUnit.MILLISECONDS.toNanos(100L))
                    coordinator.timerWake()
                    val metrics = coordinator.captureCurrentTicket().completion.get(5, TimeUnit.SECONDS)
                    assertEquals(PhysicsWakeSource.TIMER_FALLBACK, metrics.source)
                    assertEquals(1L, metrics.epoch)
                }
                val completedTicket = coordinator.captureCurrentTicket()
                val finalFrame = world.latestWorldFrame()

                val shutdownTicket = coordinator.beginShutdown()
                assertSame(completedTicket, shutdownTicket)
                assertTrue(shutdownTicket.isDone)
                assertEquals(if (started) 1L else 0L, shutdownTicket.completion.get(5, TimeUnit.SECONDS).epoch)
                assertSame(shutdownTicket, coordinator.beginShutdown())
                assertThrows(IllegalStateException::class.java) { coordinator.start() }
                assertThrows(IllegalStateException::class.java) { coordinator.wakeFromMainThread() }
                assertThrows(IllegalStateException::class.java) { coordinator.stepSimulation(50.0) }
                clock.addAndGet(TimeUnit.MILLISECONDS.toNanos(100L))
                coordinator.timerWake()
                assertSame(finalFrame, world.latestWorldFrame())
                assertSame(shutdownTicket, coordinator.captureCurrentTicket())
                assertEquals(PhysicsCoordinatorStatus.RUNNING, coordinator.status)

                coordinator.close()
                assertThrows(IllegalStateException::class.java) { coordinator.beginShutdown() }
            } finally {
                coordinator.close()
            }
        }
    }

    @Test
    @IsolateGlobalHalt
    fun `failed shutdown ticket never falls back to the previous successful epoch`() {
        PhysicsCoordinator(
            workerThreads = 1,
            epochOverloadThresholdMillis = 1_000_000L,
            automaticFallback = false
        ).use { coordinator ->
            val world = CoreWorld.createEmpty(DummyTickManager, coordinator)
            val rail = createStraightRailFromSegments(world, PrimeCurveGenerator.buildStraight(500.0))
            val train = createTrainWithConfig("shutdown-failure", rail, world, listOf(10.0))
            val entered = CountDownLatch(1)
            val release = CountDownLatch(1)
            val invocations = AtomicInteger()
            train.setControllerForTest(object : TrainController(train) {
                override fun tick(deltaT: Double) {
                    if (invocations.incrementAndGet() == 1) return
                    entered.countDown()
                    check(release.await(5, TimeUnit.SECONDS)) { "timed out waiting to fail shutdown worker" }
                    error("shutdown worker failed")
                }
            })
            coordinator.start()
            try {
                coordinator.stepSimulation(50.0).completion.get(5, TimeUnit.SECONDS)
                val previousFrame = world.latestWorldFrame()
                val previousMetrics = coordinator.latestMetrics()
                val runningTicket = coordinator.stepSimulation(50.0)
                assertTrue(entered.await(5, TimeUnit.SECONDS), "worker should enter the failing epoch")
                val shutdownTicket = coordinator.beginShutdown()
                assertSame(runningTicket, shutdownTicket)
                assertTrue(!shutdownTicket.isDone)

                release.countDown()
                val failure = assertThrows(ExecutionException::class.java) {
                    shutdownTicket.completion.get(5, TimeUnit.SECONDS)
                }
                assertTrue(failure.cause is PhysicsStalledException)
                assertEquals(PhysicsCoordinatorStatus.STALLED, coordinator.status)
                assertSame(previousFrame, world.latestWorldFrame())
                assertSame(previousMetrics, coordinator.latestMetrics())
                assertThrows(PhysicsStalledException::class.java) { coordinator.beginShutdown() }
                assertThrows(PhysicsStalledException::class.java) { coordinator.captureCurrentTicket() }
                assertThrows(PhysicsStalledException::class.java) { coordinator.wakeFromMainThread() }
                coordinator.timerWake()
                assertSame(previousFrame, world.latestWorldFrame())
            } finally {
                release.countDown()
                coordinator.close()
            }
        }
    }

    @Test
    fun `active train detects static overlap once and both derail at the next owner boundary`() {
        PhysicsCoordinator(
            workerThreads = 2,
            fallbackPeriodMillis = 1_000_000L,
            mainHeartbeatTimeoutMillis = 1_000_000L,
            epochOverloadThresholdMillis = 1_000_000L
        ).use { coordinator ->
            val world = CoreWorld.createEmpty(DummyTickManager, coordinator)
            val rail = createStraightRailFromSegments(world, PrimeCurveGenerator.buildStraight(500.0))
            val moving = createTrainWithConfig("A", rail, world, listOf(10.0))
            val stationary = createTrainWithConfig("B", rail, world, listOf(10.0))
            moving.setControllerForTest(MockTrainController(moving, 10.0))
            val listener = CollisionCounter()
            val registration = PhysicsRailEventBus.register(listener)
            coordinator.start()
            assertEquals("B", world.querySweptCollision(moving).collidingTrainId)
            try {
                coordinator.wakeFromMainThread().await()
                assertEquals(1, listener.count.get())
                assertTrue(
                    moving.physicsSnapshotForTest.cars.flatMap { listOf(it.state) + it.bogies }.all { frame ->
                        frame.velocityX == 0.0 && frame.velocityY == 0.0 && frame.velocityZ == 0.0
                    },
                    "collision suppression must not publish the previous requested speed"
                )
                world.onOwnerForTest { coordinator.drainBetweenFramesOperations() }

                assertTrue(moving.isDerailed)
                assertTrue(stationary.isDerailed)
                assertEquals(1, listener.count.get())
            } finally {
                registration.close()
                coordinator.close()
            }
        }
    }

    @Test
    fun `publishes controller movement before ticket completes`() {
        PhysicsCoordinator(
            workerThreads = 2,
            fallbackPeriodMillis = 1_000_000L,
            mainHeartbeatTimeoutMillis = 1_000_000L,
            epochOverloadThresholdMillis = 1_000_000L
        ).use { coordinator ->
            val world = CoreWorld.createEmpty(DummyTickManager, coordinator)
            val rail = createStraightRailFromSegments(world, PrimeCurveGenerator.buildStraight(500.0))
            val train = createTrainWithConfig("T1", rail, world, listOf(10.0))
            train.setControllerForTest(ConstantSpeedController(train))
            val before = train.head.location.arcLength
            coordinator.start()
            try {
                coordinator.wakeFromMainThread().await()
                assertTrue(train.head.location.arcLength > before)
            } finally {
                coordinator.close()
            }
        }
    }

    @Test
    fun `measures delta between adjacent physics epoch starts`() {
        val clock = AtomicLong(1_000_000_000L)
        PhysicsCoordinator(
            workerThreads = 2,
            nanoTime = clock::get,
            fallbackPeriodMillis = 1_000_000L,
            mainHeartbeatTimeoutMillis = 1_000_000L,
            epochOverloadThresholdMillis = 1_000_000L
        ).use { coordinator ->
            CoreWorld.createEmpty(DummyTickManager, coordinator)
            coordinator.start()
            try {
                val first = coordinator.wakeFromMainThread().await()
                clock.addAndGet(73_000_000L)
                val second = coordinator.wakeFromMainThread().await()

                assertEquals(PhysicsCoordinator.BOOTSTRAP_DELTA_MILLIS, first.deltaMillis)
                assertEquals(73.0, second.rawDeltaMillis, 0.0001)
                assertEquals(73.0, second.deltaMillis, 0.0001)
                assertEquals(0.0, second.droppedDeltaMillis, 0.0001)
                assertEquals(2L, second.epoch)
            } finally {
                coordinator.close()
            }
        }
    }

    @Test
    fun `wall clock delta is clamped to two hundred milliseconds without catch up debt`() {
        val clock = AtomicLong(1_000_000_000L)
        PhysicsCoordinator(
            workerThreads = 1,
            nanoTime = clock::get,
            fallbackPeriodMillis = 1_000_000L,
            mainHeartbeatTimeoutMillis = 1_000_000L,
            epochOverloadThresholdMillis = 1_000_000L,
            maxPhysicsDeltaMillis = 200.0
        ).use { coordinator ->
            val world = CoreWorld.createEmpty(DummyTickManager, coordinator)
            val rail = createStraightRailFromSegments(world, PrimeCurveGenerator.buildStraight(500.0))
            val train = createTrainWithConfig("clamped-delta", rail, world, listOf(10.0))
            val deltas = mutableListOf<Double>()
            train.setControllerForTest(object : TrainController(train) {
                override fun tick(deltaT: Double) { deltas += deltaT }
            })
            coordinator.start()
            try {
                coordinator.wakeFromMainThread().await()
                clock.addAndGet(500_000_000L)
                val clamped = coordinator.wakeFromMainThread().await()
                clock.addAndGet(20_000_000L)
                val normal = coordinator.wakeFromMainThread().await()

                assertEquals(listOf(50.0, 200.0, 20.0), deltas)
                assertEquals(500.0, clamped.rawDeltaMillis, 0.0001)
                assertEquals(200.0, clamped.deltaMillis, 0.0001)
                assertEquals(300.0, clamped.droppedDeltaMillis, 0.0001)
                assertTrue(clamped.deltaClamped)
                assertEquals(1L, clamped.clampedEpochCount)
                assertEquals(20.0, normal.rawDeltaMillis, 0.0001)
                assertEquals(20.0, normal.deltaMillis, 0.0001)
                assertEquals(0.0, normal.droppedDeltaMillis, 0.0001)
                assertTrue(!normal.deltaClamped)
            } finally {
                coordinator.close()
            }
        }
    }

    @Test
    fun `explicit simulation delta above one tick limit is rejected`() {
        PhysicsCoordinator(
            workerThreads = 1,
            epochOverloadThresholdMillis = 1_000_000L,
            maxPhysicsDeltaMillis = 200.0,
            automaticFallback = false
        ).use { coordinator ->
            CoreWorld.createEmpty(DummyTickManager, coordinator)
            coordinator.start()
            try {
                assertThrows(IllegalArgumentException::class.java) {
                    coordinator.stepSimulation(200.001)
                }
            } finally {
                coordinator.close()
            }
        }
    }

    @Test
    fun `repeated overloads stall without returning an old successful epoch`() {
        val clock = AtomicLong(0L)
        PhysicsCoordinator(
            workerThreads = 1,
            nanoTime = { clock.addAndGet(30_000_000L) },
            fallbackPeriodMillis = 1_000_000L,
            mainHeartbeatTimeoutMillis = 1_000_000L,
            epochOverloadThresholdMillis = 50L,
            overloadWindowMillis = 1_000_000L,
            overloadsBeforeStall = 3
        ).use { coordinator ->
            CoreWorld.createEmpty(DummyTickManager, coordinator)
            coordinator.start()
            try {
                coordinator.wakeFromMainThread().await()
                coordinator.wakeFromMainThread().await()
                assertThrows(ExecutionException::class.java) {
                    coordinator.wakeFromMainThread().await()
                }
                assertEquals(PhysicsCoordinatorStatus.STALLED, coordinator.status)
                assertThrows(PhysicsStalledException::class.java) {
                    coordinator.captureCurrentTicket()
                }
            } finally {
                coordinator.close()
            }
        }
    }

    @Test
    fun `manual reset preserves movement and restores exact publication without replaying failed ticket`() {
        val clock = AtomicLong(1_000_000_000L)
        val slow = AtomicBoolean(true)
        PhysicsCoordinator(1, nanoTime = clock::get, automaticFallback = false,
            epochOverloadThresholdMillis = 1L, overloadWindowMillis = 1_000_000L,
            overloadsBeforeStall = 2).use { coordinator ->
            val world = CoreWorld.createEmpty(DummyTickManager, coordinator)
            val rail = createStraightRailFromSegments(world, PrimeCurveGenerator.buildStraight(500.0))
            val train = createTrainWithConfig("reset-moving", rail, world, listOf(10.0))
            val controller = object : TrainController(train) {
                override fun tick(deltaT: Double) {
                    speed = 10.0
                    super.tick(deltaT)
                    if (slow.get()) clock.addAndGet(2_000_000L)
                }
            }
            train.setControllerForTest(controller)
            coordinator.start()
            assertFalse(coordinator.resetStall().get(5, TimeUnit.SECONDS))
            coordinator.wakeFromMainThread().completion.get(5, TimeUnit.SECONDS)
            val previousWorldFrame = world.latestWorldFrame()
            clock.addAndGet(50_000_000L)
            val failed = coordinator.wakeFromMainThread()
            val failedEpoch = assertThrows(ExecutionException::class.java) {
                failed.completion.get(5, TimeUnit.SECONDS)
            }
            assertTrue(failedEpoch.cause is PhysicsOverloadException)
            val stalledWake: PhysicsStalledException =
                assertThrows(PhysicsOverloadException::class.java) { coordinator.wakeFromMainThread() }
            val stalledFrame = train.stagedFrame
            assertEquals(failed.epoch, stalledFrame.physicsEpoch)
            assertSame(previousWorldFrame, world.latestWorldFrame())
            assertSame(previousWorldFrame.trains.single(), train.physicsSnapshot)
            clock.addAndGet(TimeUnit.SECONDS.toNanos(30))

            assertTrue(coordinator.resetStall().get(5, TimeUnit.SECONDS))
            assertEquals(PhysicsCoordinatorStatus.RUNNING, coordinator.status)
            val boundary = coordinator.captureCurrentTicket()
            assertTrue(boundary !== failed)
            assertEquals(failed.epoch, boundary.completion.get(5, TimeUnit.SECONDS).epoch)
            assertEquals(failed.epoch, world.latestWorldFrame().physicsEpoch)
            assertSame(stalledFrame, world.latestWorldFrame().trains.single())
            assertSame(stalledFrame, train.physicsSnapshot)
            assertEquals(failed.epoch, world.latestWorldFrame().occupancy.physicsEpoch)
            assertSame(controller, train.controller)
            val afterResetFailure = assertThrows(ExecutionException::class.java) {
                failed.completion.get(5, TimeUnit.SECONDS)
            }
            assertSame(failedEpoch.cause, afterResetFailure.cause)
            assertTrue(afterResetFailure.cause is PhysicsOverloadException)
            assertTrue(stalledWake is PhysicsOverloadException)

            val resumed = coordinator.wakeFromMainThread().completion.get(5, TimeUnit.SECONDS)
            assertEquals(50.0, resumed.rawDeltaMillis)
            assertFalse(resumed.deltaClamped)
            assertEquals(1, resumed.overloadCountInWindow)
            assertEquals(stalledFrame.head.arcLengthInAbMeters + 0.5, train.physicsSnapshotForTest.head.arcLengthInAbMeters, 1.0e-9)
            assertEquals(resumed.epoch, train.physicsSnapshotForTest.physicsEpoch)
            slow.set(false)
            clock.addAndGet(50_000_000L)
            coordinator.wakeFromMainThread().completion.get(5, TimeUnit.SECONDS)
            assertEquals(PhysicsCoordinatorStatus.RUNNING, coordinator.status)
            assertFalse(coordinator.resetStall().get(5, TimeUnit.SECONDS))
        }
    }

    @ParameterizedTest
    @ValueSource(booleans = [false, true])
    fun `reset waits for stalled epoch callbacks to exit and close settles queued reset`(close: Boolean) {
        val clock = AtomicLong(1_000_000_000L)
        PhysicsCoordinator(1, nanoTime = { clock.addAndGet(2_000_000L) },
            automaticFallback = false, epochOverloadThresholdMillis = 1L,
            overloadsBeforeStall = 1).use { coordinator ->
            CoreWorld.createEmpty(DummyTickManager, coordinator)
            val entered = CountDownLatch(1)
            val release = CountDownLatch(1)
            val pending = coordinator.submitBetweenFrames { }
            pending.whenComplete { _, _ ->
                entered.countDown()
                var waiting = true
                while (waiting) {
                    try { waiting = !release.await(5, TimeUnit.SECONDS) }
                    catch (_: InterruptedException) { /* keep the epoch tail held through close */ }
                }
            }
            coordinator.start()
            try {
                val failed = coordinator.wakeFromMainThread()
                assertThrows(ExecutionException::class.java) { failed.completion.get(5, TimeUnit.SECONDS) }
                assertTrue(entered.await(5, TimeUnit.SECONDS))
                val reset = coordinator.resetStall()
                assertFalse(reset.isDone, "reset must remain behind the stalled epoch's callbacks")
                if (close) {
                    coordinator.close()
                    assertThrows(ExecutionException::class.java) { reset.get(5, TimeUnit.SECONDS) }
                    assertEquals(PhysicsCoordinatorStatus.CLOSED, coordinator.status)
                } else {
                    release.countDown()
                    assertTrue(reset.get(5, TimeUnit.SECONDS))
                    assertEquals(PhysicsCoordinatorStatus.RUNNING, coordinator.status)
                }
            } finally { release.countDown() }
        }
    }

    @Test
    fun `reset queued behind epoch tail can complete and teardown while host holds world owner`() {
        val clock = AtomicLong(1_000_000_000L)
        PhysicsCoordinator(1, nanoTime = { clock.addAndGet(2_000_000L) },
            automaticFallback = false, epochOverloadThresholdMillis = 1L,
            overloadsBeforeStall = 1).use { coordinator ->
            val world = CoreWorld.createEmpty(DummyTickManager, coordinator)
            val entered = CountDownLatch(1)
            val release = CountDownLatch(1)
            coordinator.submitBetweenFrames { }.whenComplete { _, _ ->
                entered.countDown()
                check(release.await(5, TimeUnit.SECONDS))
            }
            coordinator.start()
            try {
                val failed = coordinator.wakeFromMainThread()
                assertThrows(ExecutionException::class.java) { failed.completion.get(5, TimeUnit.SECONDS) }
                assertTrue(entered.await(5, TimeUnit.SECONDS))
                withMainThread {
                    world.executionOwner.run {
                        val reset = coordinator.resetStall()
                        assertFalse(reset.isDone)
                        release.countDown()
                        assertTrue(reset.get(5, TimeUnit.SECONDS), "reset must not acquire the held host owner")
                        coordinator.closeAndAwaitTermination()
                        assertEquals(PhysicsCoordinatorStatus.CLOSED, coordinator.status)
                    }
                }
            } finally { release.countDown() }
        }
    }

    @ParameterizedTest
    @ValueSource(strings = ["shutdown", "close", "halt"])
    @IsolateGlobalHalt("halt")
    fun `reset cannot reopen shutdown close or process halt`(transition: String) {
        PhysicsCoordinator(1, automaticFallback = false).use { coordinator ->
            CoreWorld.createEmpty(DummyTickManager, coordinator)
            coordinator.start()
            when (transition) {
                "shutdown" -> coordinator.beginShutdown()
                "close" -> coordinator.close()
                "halt" -> RailwaySimulationHalt.halt("test invariant failure")
            }
            assertThrows(ExecutionException::class.java) { coordinator.resetStall().get(5, TimeUnit.SECONDS) }
            if (transition == "halt") assertTrue(RailwaySimulationHalt.isHalted)
            assertThrows(IllegalStateException::class.java) { coordinator.wakeFromMainThread() }
        }
    }

    @Test
    fun `reset preserves frozen collision decision for next owner boundary`() {
        val clock = AtomicLong(1_000_000_000L)
        PhysicsCoordinator(1, nanoTime = { clock.addAndGet(2_000_000L) },
            automaticFallback = false, epochOverloadThresholdMillis = 1L,
            overloadsBeforeStall = 1).use { coordinator ->
            val world = CoreWorld.createEmpty(DummyTickManager, coordinator)
            val rail = createStraightRailFromSegments(world, PrimeCurveGenerator.buildStraight(500.0))
            val first = createTrainWithConfig("reset-A", rail, world, listOf(10.0))
            val second = createTrainWithConfig("reset-B", rail, world, listOf(10.0))
            first.setControllerForTest(MockTrainController(first, 10.0))
            coordinator.start()
            val failed = coordinator.wakeFromMainThread()
            assertThrows(ExecutionException::class.java) { failed.completion.get(5, TimeUnit.SECONDS) }
            assertFalse(first.isDerailed)
            assertFalse(second.isDerailed)
            assertTrue(coordinator.resetStall().get(5, TimeUnit.SECONDS))
            world.onOwnerForTest { coordinator.drainBetweenFramesOperations() }
            assertTrue(first.isDerailed)
            assertTrue(second.isDerailed)
        }
    }

    @Test
    fun `stop seals new epochs and awaits publication before final snapshot`() {
        val coordinator = PhysicsCoordinator(
            workerThreads = 1,
            automaticFallback = false,
            epochOverloadThresholdMillis = 1_000_000L
        )
        val world = CoreWorld.createEmpty(DummyTickManager, coordinator)
        val rail = createStraightRailFromSegments(world, PrimeCurveGenerator.buildStraight(500.0))
        val train = createTrainWithConfig("stop-in-flight", rail, world, listOf(10.0))
        val entered = CountDownLatch(1)
        val release = CountDownLatch(1)
        train.setControllerForTest(BlockingController(train, entered, release))
        val shutdownExecutor = Executors.newSingleThreadExecutor()
        coordinator.start()
        try {
            val ticket = coordinator.stepSimulation(50.0)
            assertTrue(entered.await(5, TimeUnit.SECONDS))
            val stopped = shutdownExecutor.submit { coordinator.stopAndAwait() }
            awaitWakeRejection(coordinator)
            assertFalse(stopped.isDone, "stop must await the running epoch")
            assertFalse(ticket.isDone)
            release.countDown()
            stopped.get(5, TimeUnit.SECONDS)

            assertEquals(ticket.epoch, coordinator.captureCurrentTicket().await().epoch)
            assertEquals(ticket.epoch, train.physicsSnapshotForTest.physicsEpoch)
            assertEquals(PhysicsCoordinatorStatus.RUNNING, coordinator.status)
            coordinator.stopAndAwait()
            assertThrows(IllegalStateException::class.java) { coordinator.start() }
            assertThrows(IllegalStateException::class.java) { coordinator.stepSimulation(50.0) }
            coordinator.close()
            coordinator.close()
            assertEquals(PhysicsCoordinatorStatus.CLOSED, coordinator.status)
        } finally {
            release.countDown()
            shutdownExecutor.shutdownNow()
            coordinator.close()
        }
    }

    @Test
    @IsolateGlobalHalt
    fun `stop preserves failed epoch instead of returning previous successful ticket`() {
        val coordinator = PhysicsCoordinator(
            workerThreads = 1,
            automaticFallback = false,
            epochOverloadThresholdMillis = 1_000_000L
        )
        val world = CoreWorld.createEmpty(DummyTickManager, coordinator)
        val rail = createStraightRailFromSegments(world, PrimeCurveGenerator.buildStraight(500.0))
        val train = createTrainWithConfig("stop-failed", rail, world, listOf(10.0))
        coordinator.start()
        try {
            coordinator.stepSimulation(50.0).await()
            train.setControllerForTest(object : TrainController(train) {
                override fun tick(deltaT: Double) { error("controller failed") }
            })
            val ticket = coordinator.stepSimulation(50.0)
            assertThrows(ExecutionException::class.java) { ticket.await() }
            assertThrows(PhysicsStalledException::class.java) { coordinator.stopAndAwait() }
            assertThrows(PhysicsStalledException::class.java) { coordinator.captureCurrentTicket() }
            assertEquals(PhysicsCoordinatorStatus.STALLED, coordinator.status)
            assertEquals(1L, train.physicsSnapshotForTest.physicsEpoch)
        } finally {
            coordinator.close()
        }
    }

    @Test
    @IsolateGlobalHalt
    fun `stop joins sibling workers after one controller fails`() {
        val coordinator = PhysicsCoordinator(
            workerThreads = 2,
            automaticFallback = false,
            epochOverloadThresholdMillis = 1_000_000L
        )
        val world = CoreWorld.createEmpty(DummyTickManager, coordinator)
        val rail = createStraightRailFromSegments(world, PrimeCurveGenerator.buildStraight(500.0))
        val siblingEntered = CountDownLatch(1)
        val siblingExited = CountDownLatch(1)
        val failing = createTrainWithConfig("a-fails", rail, world, listOf(10.0))
        failing.setControllerForTest(object : TrainController(failing) {
            override fun tick(deltaT: Double) {
                check(siblingEntered.await(5, TimeUnit.SECONDS))
                error("controller failed while sibling is running")
            }
        })
        val sibling = createTrainWithConfig("b-blocks", rail, world, listOf(10.0))
        world.onOwnerForTest {
            sibling.setLocation(RailLocationWithFacing(rail.viewAB, 75.0))
            sibling.commit()
        }
        sibling.setControllerForTest(object : TrainController(sibling) {
            override fun tick(deltaT: Double) {
                siblingEntered.countDown()
                try {
                    CountDownLatch(1).await()
                } finally {
                    siblingExited.countDown()
                }
            }
        })
        coordinator.start()
        try {
            val ticket = coordinator.stepSimulation(50.0)
            assertTrue(siblingEntered.await(5, TimeUnit.SECONDS))
            // Modern awaitWorkers deliberately joins all siblings before settling the ticket.
            // Wait for its global failure signal, then shutdown must interrupt the blocked sibling.
            val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5)
            while (!RailwaySimulationHalt.isHalted) {
                check(System.nanoTime() < deadline) { "controller failure did not halt physics" }
                Thread.yield()
            }
            assertEquals(1L, siblingExited.count)
            assertThrows(PhysicsStalledException::class.java) { coordinator.stopAndAwait() }
            assertThrows(ExecutionException::class.java) { ticket.await() }
            assertEquals(0L, siblingExited.count)
            assertEquals(0L, failing.physicsSnapshotForTest.physicsEpoch)
            assertEquals(0L, sibling.physicsSnapshotForTest.physicsEpoch)
        } finally {
            coordinator.close()
        }
    }

    @Test
    @IsolateGlobalHalt
    fun `stop timeout interrupts worker and cannot publish abandoned frame`() {
        val coordinator = PhysicsCoordinator(
            workerThreads = 1,
            automaticFallback = false,
            epochOverloadThresholdMillis = 1_000_000L
        )
        val world = CoreWorld.createEmpty(DummyTickManager, coordinator)
        val rail = createStraightRailFromSegments(world, PrimeCurveGenerator.buildStraight(500.0))
        val train = createTrainWithConfig("stop-timeout", rail, world, listOf(10.0))
        val entered = CountDownLatch(1)
        val interrupted = CountDownLatch(1)
        train.setControllerForTest(object : TrainController(train) {
            override fun tick(deltaT: Double) {
                entered.countDown()
                try {
                    CountDownLatch(1).await()
                } catch (_: InterruptedException) {
                    interrupted.countDown()
                }
            }
        })
        coordinator.start()
        try {
            val initialFrame = train.physicsSnapshotForTest
            val ticket = coordinator.stepSimulation(50.0)
            assertTrue(entered.await(5, TimeUnit.SECONDS))
            assertThrows(java.util.concurrent.TimeoutException::class.java) {
                coordinator.stopAndAwait(timeoutMillis = 1)
            }
            assertTrue(interrupted.await(5, TimeUnit.SECONDS))
            assertThrows(ExecutionException::class.java) { ticket.await() }
            coordinator.close()
            assertEquals(initialFrame, train.physicsSnapshotForTest)
            assertEquals(PhysicsCoordinatorStatus.CLOSED, coordinator.status)
        } finally {
            coordinator.close()
        }
    }

    private fun awaitWakeRejection(coordinator: PhysicsCoordinator) {
        val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5)
        while (true) {
            try {
                coordinator.stepSimulation(50.0)
            } catch (_: IllegalStateException) {
                return
            }
            check(System.nanoTime() < deadline) { "shutdown did not seal new epochs" }
            Thread.yield()
        }
    }

    @OptIn(AsyncEventApi::class)
    class CollisionCounter : EventListener {
        val count = AtomicInteger()

        @HandlesEvent
        fun onCollision(event: CollisionEvent) {
            count.incrementAndGet()
        }
    }

    private fun <T> withMainThread(action: () -> T): T {
        val owner = Thread.currentThread()
        return ThreadGuardHost.registerPlatformBridge(object : ThreadGuardPlatformBridge {
            override fun isMainThread(): Boolean = Thread.currentThread() === owner
        }).use { action() }
    }

    private class BlockingController(
        train: CoreTrain,
        private val entered: CountDownLatch,
        private val release: CountDownLatch
    ) : TrainController(train) {
        override fun tick(deltaT: Double) {
            entered.countDown()
            check(release.await(5, TimeUnit.SECONDS)) { "timed out waiting to release blocking controller" }
        }
    }

    private class ConstantSpeedController(train: CoreTrain) : TrainController(train) {
        override fun tick(deltaT: Double) {
            speed = 10.0
            moveControlledTrain(activeSpeed * deltaT * 0.001, activeSpeed)
        }
    }

    private class MutableSpeedController(
        train: CoreTrain,
        @Volatile var requestedSpeed: Double
    ) : TrainController(train) {
        override fun tick(deltaT: Double) {
            speed = requestedSpeed
            moveControlledTrain(activeSpeed * deltaT * 0.001, activeSpeed)
        }
    }

    private object DummyTickManager : TickManager {
        override fun register(obj: work.art1st.javarailways.core.api.util.tick.TickingObject) = Unit
        override fun unregister(obj: work.art1st.javarailways.core.api.util.tick.TickingObject) = Unit
        override fun preTick(currentTimeMs: Long) = Unit
        override fun postTick() = Unit


        override fun <T> scheduleMainThreadPostTickTask(task: Callable<T>): Future<T> =
            FutureTask(task).also { it.run() }
    }
}
