package work.art1st.javarailways.core.physics.tick

import work.art1st.javarailways.core.testing.IsolateGlobalHalt

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotSame
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.EnumSource
import org.junit.jupiter.params.provider.ValueSource
import work.art1st.javarailways.core.api.control.TrainController
import work.art1st.javarailways.core.api.event.CollisionEvent
import work.art1st.javarailways.core.api.event.PostTickEvent
import work.art1st.javarailways.core.api.event.PreTickEvent
import work.art1st.javarailways.core.api.event.TrainPostTickEvent
import work.art1st.javarailways.core.api.event.TrainPreTickEvent
import work.art1st.javarailways.core.api.event.processor.EventListener
import work.art1st.javarailways.core.api.event.processor.HandlesEvent
import work.art1st.javarailways.core.api.event.processor.PhysicsRailEventBus
import work.art1st.javarailways.core.api.event.processor.Priority
import work.art1st.javarailways.core.api.physics.RailwayEpochProcessor
import work.art1st.javarailways.core.api.physics.RailwayWorldFrameSnapshot
import work.art1st.javarailways.core.api.physics.WorldExecutionMode
import work.art1st.javarailways.core.api.physics.rail.RailPositionSnapshot
import work.art1st.javarailways.core.api.physics.rail.ViewDirection
import work.art1st.javarailways.core.api.physics.train.TrainFrameSnapshot
import work.art1st.javarailways.core.api.threading.ThreadGuard
import work.art1st.javarailways.core.api.util.annotation.AsyncEventApi
import work.art1st.javarailways.core.physics.CoreWorld
import work.art1st.javarailways.core.physics.rail.curve.PrimeCurveGenerator
import work.art1st.javarailways.core.physics.train.createTestWorld
import work.art1st.javarailways.core.physics.train.createStraightRailFromSegments
import work.art1st.javarailways.core.physics.train.createTrainWithConfig
import work.art1st.javarailways.core.physics.train.getViewsInOrder
import work.art1st.javarailways.core.physics.train.onOwnerForTest
import work.art1st.javarailways.core.physics.train.physicsSnapshotForTest
import work.art1st.javarailways.core.physics.train.setControllerForTest
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.CountDownLatch
import java.util.concurrent.ExecutionException
import java.util.concurrent.Executors
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicReference

@OptIn(AsyncEventApi::class)
class PhysicsEpochEventsTest {
    @ParameterizedTest
    @CsvSource("MAIN_THREAD,false", "MAIN_THREAD,true", "TIMER_FALLBACK,false", "TIMER_FALLBACK,true",
        "SIMULATION,false", "SIMULATION,true")
    fun `real wake paths notify once with exact committed frame including empty worlds`(
        source: PhysicsWakeSource, empty: Boolean
    ) {
        val clock = AtomicLong(1_000_000_000L)
        val coordinator = PhysicsCoordinator(1, nanoTime = clock::get, automaticFallback = false)
        withWorld(coordinator, if (source == PhysicsWakeSource.SIMULATION) WorldExecutionMode.SIMULATION
            else WorldExecutionMode.LIVE) { world ->
            val order = CopyOnWriteArrayList<String>()
            if (!empty) {
                val rail = createStraightRailFromSegments(world, PrimeCurveGenerator.buildStraight(500.0))
                val train = createTrainWithConfig("same-name", rail, world, listOf(10.0))
                train.setControllerForTest(object : TrainController(train) {
                    override fun tick(deltaT: Double) { order.add("controller") }
                })
            }
            coordinator.registerRailwayEpochProcessor(RailwayEpochProcessor { order.add("processor") })
            val observer = EpochObserver(world, before = { order.add("pre") }, after = { order.add("post") })
            PhysicsRailEventBus.register(observer).use {
                coordinator.start()
                assertEquals(0L, coordinator.captureCurrentTicket().epoch)
                assertTrue(observer.pre.isEmpty(), "bootstrap is not a computed epoch")
                val ticket = when (source) {
                    PhysicsWakeSource.MAIN_THREAD -> coordinator.wakeFromMainThread()
                    PhysicsWakeSource.SIMULATION -> coordinator.stepSimulation(75.0)
                    PhysicsWakeSource.TIMER_FALLBACK -> {
                        clock.addAndGet(TimeUnit.MILLISECONDS.toNanos(100))
                        coordinator.timerWake()
                        coordinator.captureCurrentTicket()
                    }
                }
                val metrics = ticket.completion.get(5, TimeUnit.SECONDS)
                assertTrue(observer.postFinished.await(5, TimeUnit.SECONDS))
                assertNull(observer.failure.get())
                assertEquals(listOf("pre") + (if (empty) emptyList() else listOf("controller")) +
                    listOf("processor", "post"), order)
                val pre = observer.pre.single()
                val post = observer.post.single()
                assertSame(world, pre.world)
                assertSame(world, post.world)
                assertEquals(ticket.epoch, pre.epoch)
                assertEquals(pre.epoch, post.epoch)
                assertEquals(metrics.deltaMillis, pre.deltaMillis)
                assertEquals(pre.deltaMillis, post.deltaMillis)
                assertEquals(source, metrics.source)
                assertSame(world.latestWorldFrame(), post.frame)
                assertEquals(ticket.epoch, post.frame.physicsEpoch)
                assertEquals(ticket.epoch, post.frame.occupancy.physicsEpoch)
                assertTrue(post.frame.trains.all { it.physicsEpoch == ticket.epoch })
                assertEquals(if (empty) 0 else 1, post.frame.trains.size)
            }
        }
    }

    @Test
    fun `a worker delivers the complete train result before another worker or the world commits`() {
        val coordinator = PhysicsCoordinator(2, automaticFallback = false, epochOverloadThresholdMillis = 60_000)
        withWorld(coordinator, WorldExecutionMode.SIMULATION) { world ->
            val rail = createStraightRailFromSegments(world, PrimeCurveGenerator.buildStraight(121.0, segmentCount = 4))
            val rails = getViewsInOrder(rail, isLoop = false).map { it.rail }
            val moving = createTrainWithConfig("moving", rail, world, listOf(10.0, 10.0))
            val idle = createTrainWithConfig("idle", rail, world, listOf(10.0))
            world.onOwnerForTest {
                world.withPhysicsStalled {
                    idle.teleport(RailPositionSnapshot(rails.last().id, ViewDirection.AB, 25.0))
                }
            }
            val order = CopyOnWriteArrayList<String>()
            val movingThread = AtomicReference<Thread>()
            moving.setControllerForTest(object : TrainController(moving) {
                override fun tick(deltaT: Double) {
                    order.add("moving tick")
                    movingThread.set(Thread.currentThread())
                    speed = 10.0
                    super.tick(deltaT)
                }
            })
            val previousWorld = world.latestWorldFrame()
            val previousMoving = moving.physicsSnapshotForTest
            val previousIdle = idle.physicsSnapshotForTest
            val preThreads = ConcurrentHashMap<String, Thread>()
            val computed = LinkedBlockingQueue<ObservedTrainResult>()
            val idleEntered = CountDownLatch(1)
            val releaseIdle = CountDownLatch(1)
            val coordinatorThread = AtomicReference<Thread>()
            coordinator.registerRailwayEpochProcessor(RailwayEpochProcessor { order.add("processor") })
            val observer = EpochObserver(world,
                before = {
                    order.add("world pre")
                    coordinatorThread.set(Thread.currentThread())
                },
                after = { order.add("world post") },
                beforeTrain = { event ->
                    order.add("${event.train.id} pre")
                    preThreads[event.train.id] = Thread.currentThread()
                    if (event.train === idle) {
                        idleEntered.countDown()
                        check(releaseIdle.await(10, TimeUnit.SECONDS))
                    }
                },
                afterTrain = { event ->
                    order.add("${event.train.id} post")
                    computed.add(ObservedTrainResult(event, Thread.currentThread(), event.train.physicsSnapshot,
                        world.latestWorldFrame()))
                })
            PhysicsRailEventBus.register(observer).use {
                try {
                    coordinator.start()
                    val ticket = coordinator.stepSimulation(50.0)
                    assertTrue(idleEntered.await(5, TimeUnit.SECONDS))
                    val result = checkNotNull(computed.poll(5, TimeUnit.SECONDS))
                    assertSame(world, result.event.world)
                    assertSame(moving, result.event.train)
                    assertEquals(ticket.epoch, result.event.epoch)
                    assertEquals(50.0, result.event.deltaMillis)
                    assertSame(preThreads[moving.id], result.thread)
                    assertSame(movingThread.get(), result.thread)
                    assertNotSame(preThreads[idle.id], result.thread)
                    assertNotSame(coordinatorThread.get(), result.thread)
                    assertSame(previousMoving, result.previousTrain)
                    assertSame(previousWorld, result.previousWorld)
                    assertSame(previousIdle, idle.physicsSnapshot)
                    assertSame(previousWorld, world.latestWorldFrame())
                    assertFalse(ticket.isDone)

                    val frame = result.event.frame
                    assertEquals(ticket.epoch, frame.physicsEpoch)
                    assertEquals(10.0, frame.speedMetersPerSecond)
                    assertEquals(rails[1].id, frame.head.railId)
                    assertEquals(0.25, frame.head.arcLengthInAbMeters, 1e-6)
                    assertEquals(listOf(rail.id, rails[1].id), frame.headTraversal.map { it.railId })
                    assertEquals(30.0, frame.headTraversal.first().startArcLengthInAbMeters, 1e-6)
                    assertEquals(30.25, frame.headTraversal.first().endArcLengthInAbMeters, 1e-6)
                    assertEquals(listOf(rail.id), frame.tailTraversal.map { it.railId })
                    assertEquals(previousMoving.tail.arcLengthInAbMeters + 0.5, frame.tail.arcLengthInAbMeters, 1e-6)
                    assertEquals(frame.tail.arcLengthInAbMeters,
                        frame.tailTraversal.single().endArcLengthInAbMeters, 1e-6)
                    assertEquals(listOf(rail.id, rails[1].id), frame.bodyTraversal.map { it.railId })
                    assertEquals(frame.bodyTraversal.map { it.railId }, frame.occupiedIntervals.map { it.railId })
                    assertEquals(previousMoving.composition, frame.composition)
                    assertEquals(2, frame.cars.size)
                    frame.cars.zip(previousMoving.cars).forEach { (car, previousCar) ->
                        assertEquals(2, car.bogies.size)
                        (listOf(car.state) + car.bogies).zip(listOf(previousCar.state) + previousCar.bogies)
                            .forEach { (state, previousState) ->
                                assertEquals(previousState.positionX + 0.5, state.positionX, 1e-6)
                                assertEquals(10.0, state.velocityX, 1e-6)
                            }
                    }

                    releaseIdle.countDown()
                    ticket.completion.get(5, TimeUnit.SECONDS)
                    assertTrue(observer.postFinished.await(5, TimeUnit.SECONDS))
                    assertNull(observer.failure.get())
                    val idleResult = computed.remove()
                    assertTrue(computed.isEmpty())
                    assertSame(idle, idleResult.event.train)
                    assertSame(preThreads[idle.id], idleResult.thread)
                    assertNotSame(coordinatorThread.get(), idleResult.thread)
                    assertSame(previousIdle, idleResult.previousTrain)
                    assertSame(previousWorld, idleResult.previousWorld)
                    val idleFrame = idleResult.event.frame
                    assertEquals(previousIdle.head, idleFrame.head)
                    assertEquals(previousIdle.tail, idleFrame.tail)
                    assertEquals(0.0, idleFrame.speedMetersPerSecond)
                    assertTrue(idleFrame.headTraversal.isEmpty() && idleFrame.tailTraversal.isEmpty())
                    assertTrue(observer.trainPre.all { it.epoch == ticket.epoch && it.deltaMillis == 50.0 })
                    val worldFrame = observer.post.single().frame
                    assertSame(frame, moving.physicsSnapshot)
                    assertSame(idleFrame, idle.physicsSnapshot)
                    assertSame(frame, worldFrame.trains.single { it.trainId == moving.id })
                    assertSame(idleFrame, worldFrame.trains.single { it.trainId == idle.id })
                    assertSame(world.latestWorldFrame(), worldFrame)
                    assertEquals(listOf("moving pre", "moving tick", "moving post"), order.filter { it.startsWith("moving") })
                    assertEquals(listOf("idle pre", "idle post"), order.filter { it.startsWith("idle") })
                    assertEquals("world pre", order.first())
                    assertEquals(listOf("processor", "world post"), order.takeLast(2))
                } finally {
                    releaseIdle.countDown()
                }
            }
        }
    }

    @Test
    fun `pre and post callbacks release coordinator locks and post permits topology edits`() {
        val coordinator = PhysicsCoordinator(1, automaticFallback = false, epochOverloadThresholdMillis = 60_000)
        withWorld(coordinator) { world ->
            val executor = Executors.newSingleThreadExecutor()
            try {
                val observed = CopyOnWriteArrayList<Long>()
                val observer = EpochObserver(world,
                    before = {
                        observed.add(executor.submit<Long> { coordinator.captureCurrentTicket().epoch }
                            .get(5, TimeUnit.SECONDS))
                    },
                    after = { event ->
                        observed.add(executor.submit<Long> {
                            world.onOwnerForTest {
                                world.railTopologyTransaction { event.frame.physicsEpoch }
                            }
                        }.get(5, TimeUnit.SECONDS))
                    })
                PhysicsRailEventBus.register(observer).use {
                    coordinator.start()
                    val ticket = coordinator.stepSimulation(50.0)
                    ticket.completion.get(5, TimeUnit.SECONDS)
                    assertTrue(observer.postFinished.await(5, TimeUnit.SECONDS))
                    assertNull(observer.failure.get())
                    assertEquals(listOf(ticket.epoch, ticket.epoch), observed)
                }
            } finally { executor.shutdownNow() }
        }
    }

    @Test
    fun `coalesced wake reuses ticket and ticket does not wait for post listener`() {
        val coordinator = PhysicsCoordinator(1, automaticFallback = false, epochOverloadThresholdMillis = 60_000)
        withWorld(coordinator) { world ->
            val preEntered = CountDownLatch(1)
            val releasePre = CountDownLatch(1)
            val postEntered = CountDownLatch(1)
            val releasePost = CountDownLatch(1)
            val observer = EpochObserver(world, before = {
                preEntered.countDown()
                check(releasePre.await(5, TimeUnit.SECONDS))
            }, after = {
                postEntered.countDown()
                check(releasePost.await(5, TimeUnit.SECONDS))
            })
            PhysicsRailEventBus.register(observer).use {
                try {
                    coordinator.start()
                    val ticket = coordinator.stepSimulation(50.0)
                    assertTrue(preEntered.await(5, TimeUnit.SECONDS))
                    assertSame(ticket, coordinator.wakeFromMainThread())
                    assertSame(ticket, coordinator.stepSimulation(50.0))
                    releasePre.countDown()
                    ticket.completion.get(5, TimeUnit.SECONDS)
                    assertTrue(postEntered.await(5, TimeUnit.SECONDS))
                    assertTrue(ticket.isDone)
                    assertEquals(1, observer.pre.size)
                    assertEquals(1, observer.post.size)
                    releasePost.countDown()
                    assertTrue(observer.postFinished.await(5, TimeUnit.SECONDS))
                    assertNull(observer.failure.get())
                } finally { releasePre.countDown(); releasePost.countDown() }
            }
        }
    }

    @Test
    fun `notifications use clamped controller delta and retain the prior immutable frame`() {
        val clock = AtomicLong(1_000_000_000L)
        val coordinator = PhysicsCoordinator(1, nanoTime = clock::get, automaticFallback = false)
        withWorld(coordinator) { world ->
            val delivered = LinkedBlockingQueue<PostTickEvent>()
            val observer = EpochObserver(world, after = { delivered.add(it) })
            PhysicsRailEventBus.register(observer).use {
                coordinator.start()
                coordinator.wakeFromMainThread().completion.get(5, TimeUnit.SECONDS)
                val first = checkNotNull(delivered.poll(5, TimeUnit.SECONDS))
                clock.addAndGet(TimeUnit.MILLISECONDS.toNanos(500))
                val metrics = coordinator.wakeFromMainThread().completion.get(5, TimeUnit.SECONDS)
                val second = checkNotNull(delivered.poll(5, TimeUnit.SECONDS))
                assertNull(observer.failure.get())
                assertEquals(listOf(50.0, 200.0), observer.pre.map { it.deltaMillis })
                assertEquals(200.0, second.deltaMillis)
                assertEquals(500.0, metrics.rawDeltaMillis)
                assertEquals(1L, first.frame.physicsEpoch)
                assertEquals(2L, second.frame.physicsEpoch)
                assertNotSame(first.frame, second.frame)
            }
        }
    }

    @Test
    fun `close cancels a queued epoch without pre or post`() {
        val coordinator = PhysicsCoordinator(1, automaticFallback = false)
        withWorld(coordinator) { world ->
            val entered = CountDownLatch(1)
            val interrupted = CountDownLatch(1)
            val release = CountDownLatch(1)
            val coordinatorThread = AtomicReference<Thread>()
            val observer = EpochObserver(world, after = {
                coordinatorThread.set(Thread.currentThread())
                entered.countDown()
                try { check(release.await(5, TimeUnit.SECONDS)) } catch (_: InterruptedException) {
                    interrupted.countDown()
                    check(release.await(5, TimeUnit.SECONDS))
                }
            })
            PhysicsRailEventBus.register(observer).use {
                try {
                    coordinator.start()
                    coordinator.stepSimulation(50.0).completion.get(5, TimeUnit.SECONDS)
                    assertTrue(entered.await(5, TimeUnit.SECONDS))
                    val queued = coordinator.stepSimulation(50.0)
                    assertEquals(2L, queued.epoch)
                    coordinator.close()
                    assertThrows(ExecutionException::class.java) { queued.completion.get(5, TimeUnit.SECONDS) }
                    assertTrue(interrupted.await(5, TimeUnit.SECONDS))
                    release.countDown()
                    coordinatorThread.get().join(5_000)
                    assertFalse(coordinatorThread.get().isAlive)
                    assertNull(observer.failure.get())
                    assertEquals(listOf(1L), observer.pre.map { it.epoch })
                    assertEquals(listOf(1L), observer.post.map { it.epoch })
                    assertEquals(1L, world.latestWorldFrame().physicsEpoch)
                } finally { release.countDown() }
            }
        }
    }

    @ParameterizedTest
    @ValueSource(strings = ["processor", "controller", "overload", "close"])
    @IsolateGlobalHalt("processor", "controller")
    fun `failed or closed epoch has pre without successful post`(phase: String) {
        val clock = AtomicLong(1_000_000_000L)
        val coordinator = PhysicsCoordinator(1, nanoTime = clock::get, automaticFallback = false,
            overloadsBeforeStall = 1)
        withWorld(coordinator) { world ->
            val rail = createStraightRailFromSegments(world, PrimeCurveGenerator.buildStraight(500.0))
            val train = createTrainWithConfig("failure", rail, world, listOf(10.0))
            train.setControllerForTest(object : TrainController(train) {
                override fun tick(deltaT: Double) {
                    if (phase == "controller") error("controller failure")
                    speed = 10.0
                    super.tick(deltaT)
                }
            })
            val coordinatorThread = AtomicReference<Thread>()
            coordinator.registerRailwayEpochProcessor(RailwayEpochProcessor {
                coordinatorThread.set(Thread.currentThread())
                when (phase) {
                    "processor" -> error("processor failure")
                    "overload" -> clock.addAndGet(TimeUnit.MILLISECONDS.toNanos(100))
                    "close" -> coordinator.close()
                }
            })
            val observer = EpochObserver(world)
            PhysicsRailEventBus.register(observer).use {
                coordinator.start()
                val previous = world.latestWorldFrame()
                val previousTrain = train.physicsSnapshotForTest
                val ticket = coordinator.stepSimulation(50.0)
                assertThrows(ExecutionException::class.java) { ticket.completion.get(5, TimeUnit.SECONDS) }
                // close interrupts the coordinator itself; join it so absence of a later Post is observable.
                if (phase == "close") {
                    coordinatorThread.get().join(5_000)
                    assertFalse(coordinatorThread.get().isAlive)
                }
                assertEquals(listOf(ticket.epoch), observer.pre.map { it.epoch })
                assertTrue(observer.post.isEmpty())
                assertSame(previous, world.latestWorldFrame())
                assertSame(previousTrain, train.physicsSnapshot)
                assertEquals(listOf(ticket.epoch), observer.trainPre.map { it.epoch })
                if (phase == "controller") {
                    assertTrue(observer.trainPost.isEmpty())
                } else {
                    val computed = observer.trainPost.single()
                    assertEquals(ticket.epoch, computed.frame.physicsEpoch)
                    assertEquals(previousTrain.head.arcLengthInAbMeters + 0.5,
                        computed.frame.head.arcLengthInAbMeters, 1e-6)
                }
                assertEquals(if (phase == "close") PhysicsCoordinatorStatus.CLOSED else PhysicsCoordinatorStatus.STALLED,
                    coordinator.status)
            }
        }
    }

    @Test
    fun `ordinary listener failures do not prevent compute publication or later listeners`() {
        val coordinator = PhysicsCoordinator(1, automaticFallback = false)
        withWorld(coordinator) { world ->
            val rail = createStraightRailFromSegments(world, PrimeCurveGenerator.buildStraight(500.0))
            val train = createTrainWithConfig("listener-failure", rail, world, listOf(10.0))
            train.setControllerForTest(object : TrainController(train) {
                override fun tick(deltaT: Double) {
                    speed = 10.0
                    super.tick(deltaT)
                }
            })
            val observer = EpochObserver(world)
            val failing = object : EventListener {
                @HandlesEvent(priority = Priority.HIGHEST)
                fun pre(event: PreTickEvent) { if (event.world === world) error("pre listener") }
                @HandlesEvent(priority = Priority.HIGHEST)
                fun post(event: PostTickEvent) { if (event.world === world) error("post listener") }
                @HandlesEvent(priority = Priority.HIGHEST)
                fun trainPre(event: TrainPreTickEvent) { if (event.world === world) error("train pre listener") }
                @HandlesEvent(priority = Priority.HIGHEST)
                fun trainPost(event: TrainPostTickEvent) { if (event.world === world) error("train post listener") }
            }
            PhysicsRailEventBus.register(failing).use {
                PhysicsRailEventBus.register(observer).use {
                    coordinator.start()
                    val ticket = coordinator.stepSimulation(50.0)
                    ticket.completion.get(5, TimeUnit.SECONDS)
                    assertTrue(observer.postFinished.await(5, TimeUnit.SECONDS))
                    assertNull(observer.failure.get())
                    assertEquals(1, observer.pre.size)
                    assertEquals(1, observer.post.size)
                    assertSame(train, observer.trainPre.single().train)
                    assertSame(train.physicsSnapshot, observer.trainPost.single().frame)
                    assertEquals(10.0, observer.trainPost.single().frame.speedMetersPerSecond)
                    assertEquals(PhysicsCoordinatorStatus.RUNNING, coordinator.status)
                    assertSame(ticket, coordinator.captureCurrentTicket())
                }
            }
        }
    }

    @ParameterizedTest
    @EnumSource(WorldExecutionMode::class)
    fun `default collision applies derail in both world modes`(mode: WorldExecutionMode) {
        val coordinator = PhysicsCoordinator(2, automaticFallback = false)
        withWorld(coordinator, mode) { world ->
            val rail = createStraightRailFromSegments(world, PrimeCurveGenerator.buildStraight(500.0))
            val first = createTrainWithConfig("first", rail, world, listOf(10.0))
            val second = createTrainWithConfig("second", rail, world, listOf(10.0))
            first.setControllerForTest(object : TrainController(first) {
                override fun tick(deltaT: Double) { moveControlledTrain(0.5, 10.0) }
            })
            val collisions = CopyOnWriteArrayList<CollisionEvent>()
            PhysicsRailEventBus.register(object : EventListener {
                @HandlesEvent fun collision(event: CollisionEvent) {
                    if (event.world === world) collisions.add(event)
                }
            }).use {
                coordinator.start()
                coordinator.stepSimulation(50.0).completion.get(5, TimeUnit.SECONDS)
                assertFalse(first.isDerailed)
                assertEquals(1, collisions.size)
                assertSame(world, collisions.single().world)
                assertEquals(mode, collisions.single().world.executionMode)
                world.onOwnerForTest { coordinator.drainBetweenFramesOperations() }
                assertTrue(first.isDerailed)
                assertTrue(second.isDerailed)
                assertEquals(1, collisions.size)
            }
        }
    }

    private fun withWorld(coordinator: PhysicsCoordinator, mode: WorldExecutionMode = WorldExecutionMode.LIVE,
                          action: (CoreWorld) -> Unit) {
        val world = try { createTestWorld(coordinator, mode) } catch (failure: Throwable) {
            coordinator.close()
            throw failure
        }
        (world.tickManager as AutoCloseable).use {
            run { coordinator.use { action(world) } }
        }
    }

    private data class ObservedTrainResult(
        val event: TrainPostTickEvent,
        val thread: Thread,
        val previousTrain: TrainFrameSnapshot?,
        val previousWorld: RailwayWorldFrameSnapshot
    )

    private class EpochObserver(val world: CoreWorld,
                                val before: (PreTickEvent) -> Unit = {},
                                val after: (PostTickEvent) -> Unit = {},
                                val beforeTrain: (TrainPreTickEvent) -> Unit = {},
                                val afterTrain: (TrainPostTickEvent) -> Unit = {}) : EventListener {
        val pre = CopyOnWriteArrayList<PreTickEvent>()
        val post = CopyOnWriteArrayList<PostTickEvent>()
        val trainPre = CopyOnWriteArrayList<TrainPreTickEvent>()
        val trainPost = CopyOnWriteArrayList<TrainPostTickEvent>()
        val postFinished = CountDownLatch(1)
        val failure = AtomicReference<Throwable>()
        @HandlesEvent fun pre(event: PreTickEvent) {
            if (event.world !== world) return
            pre.add(event)
            try {
                ThreadGuard.ensureAsyncTickThread("PreTick test")
                before(event)
            } catch (t: Throwable) { failure.set(t) }
        }
        @HandlesEvent fun post(event: PostTickEvent) {
            if (event.world !== world) return
            post.add(event)
            try {
                ThreadGuard.ensureAsyncTickThread("PostTick test")
                after(event)
            } catch (t: Throwable) { failure.set(t) }
            finally { postFinished.countDown() }
        }
        @HandlesEvent fun trainPre(event: TrainPreTickEvent) {
            if (event.world !== world) return
            trainPre.add(event)
            try {
                ThreadGuard.ensureAsyncTickThread("TrainPreTick test")
                beforeTrain(event)
            } catch (t: Throwable) { failure.set(t) }
        }
        @HandlesEvent fun trainPost(event: TrainPostTickEvent) {
            if (event.world !== world) return
            trainPost.add(event)
            try {
                ThreadGuard.ensureAsyncTickThread("TrainPostTick test")
                afterTrain(event)
            } catch (t: Throwable) { failure.set(t) }
        }
    }
}
