package work.art1st.javarailways.basic.safety

import work.art1st.javarailways.basic.rail.RailInfrastructureMetadata
import work.art1st.javarailways.basic.rail.RailAuthoringMetadata
import work.art1st.javarailways.basic.rail.CurveSafetyMetadata
import work.art1st.javarailways.basic.rail.SpeedLimitEntry
import work.art1st.javarailways.basic.rail.SpeedLimitMetadata
import work.art1st.javarailways.basic.rail.SpeedLimitType
import work.art1st.javarailways.basic.testing.TestBasicWorldDataRegistry
import work.art1st.javarailways.basic.basicWorldData
import work.art1st.javarailways.basic.rail.infrastructureMetadata as metadata
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import work.art1st.javarailways.core.api.control.TrainController
import work.art1st.javarailways.core.api.physics.train.Train
import work.art1st.javarailways.core.physics.CoreWorld
import work.art1st.javarailways.core.physics.rail.curve.PrimeCurveGenerator
import work.art1st.javarailways.core.physics.tick.PhysicsCoordinator
import work.art1st.javarailways.core.physics.train.TestWorldFixture
import work.art1st.javarailways.core.physics.train.createStraightRailFromSegments
import work.art1st.javarailways.core.physics.train.createTrainWithConfig
import work.art1st.javarailways.core.physics.train.setControllerForTest

class SpeedSafetyMonitorTest {
    private fun withWorld(test: (CoreWorld) -> Unit) =
        PhysicsCoordinator(1, automaticFallback = false).use { coordinator ->
            TestWorldFixture.create(coordinator).use { fixture ->
                TestBasicWorldDataRegistry.getOrCreate(fixture.world)
                test(fixture.world)
            }
        }

    @Test
    fun `exceeding operating limit alone does not derail`() = withWorld { world ->
        val rail = createStraightRailFromSegments(
            world,
            PrimeCurveGenerator.buildStraight(80.0, segmentCount = 1)
        )
        rail.metadata = RailInfrastructureMetadata(
            authoring = RailAuthoringMetadata(designSpeedMetersPerSecond = 15.0),
            speedLimits = SpeedLimitMetadata(listOf(
                SpeedLimitEntry(15.0, SpeedLimitType.SUBGRADE),
                SpeedLimitEntry(8.0, SpeedLimitType.CURVE)
            )),
            curveSafety = CurveSafetyMetadata(12.0)
        )
        val train = createTrainWithConfig("T0", rail, world, listOf(8.0))
        train.setControllerForTest(FixedSpeedController(train, 10.0))
        val monitor = SpeedSafetyMonitor(
            world,
            SpeedSafetyMonitor.Config(true, 0.0, 1)
        )
        val coordinator = startMonitor(world, monitor)

        val requests = step(coordinator, monitor)

        assertTrue(requests.isEmpty())
        assertFalse(train.isDerailed)
    }

    @Test
    fun `derails only after configured grace ticks`() = withWorld { world ->
        val rail = createStraightRailFromSegments(
            world,
            PrimeCurveGenerator.buildStraight(80.0, segmentCount = 1)
        )
        rail.metadata = RailInfrastructureMetadata(
            authoring = RailAuthoringMetadata(designSpeedMetersPerSecond = 8.0),
            speedLimits = SpeedLimitMetadata(listOf(SpeedLimitEntry(8.0, SpeedLimitType.SUBGRADE))),
            curveSafety = CurveSafetyMetadata(10.0)
        )
        val train = createTrainWithConfig("T1", rail, world, listOf(8.0))
        train.setControllerForTest(FixedSpeedController(train, 12.0))
        val monitor = SpeedSafetyMonitor(
            world,
            SpeedSafetyMonitor.Config(
                derailEnabled = true,
                toleranceMetersPerSecond = 1.0,
                graceTicks = 2
            )
        )
        val coordinator = startMonitor(world, monitor)

        assertTrue(step(coordinator, monitor).isEmpty())
        assertFalse(train.isDerailed)
        val first = world.latestWorldFrame().trains.single()
        monitor.process(first)
        assertTrue(monitor.drainRequests(first.physicsEpoch).isEmpty(), "same epoch must not consume grace twice")

        val requests = step(coordinator, monitor)

        assertEquals(1, requests.size)
        assertEquals(train.id, requests.single().trainId)
        assertEquals(2L, requests.single().observedPhysicsEpoch)
        assertFalse(train.isDerailed, "monitor returns a request; simulation owner applies it")
    }

    @Test
    fun `curve offset changes derail threshold but cannot exceed subgrade`() = withWorld { world ->
        val rail = createStraightRailFromSegments(
            world,
            PrimeCurveGenerator.buildStraight(80.0, segmentCount = 1)
        )
        rail.metadata = RailInfrastructureMetadata(
            authoring = RailAuthoringMetadata(designSpeedMetersPerSecond = 22.0),
            speedLimits = SpeedLimitMetadata(listOf(
                SpeedLimitEntry(22.0, SpeedLimitType.SUBGRADE),
                SpeedLimitEntry(18.0, SpeedLimitType.CURVE)
            )),
            curveSafety = CurveSafetyMetadata(20.0)
        )
        val train = createTrainWithConfig("offset", rail, world, listOf(8.0))
        world.basicWorldData.trainSpeedProfiles.put(train.id, TrainSpeedProfile(5.0))
        train.setControllerForTest(FixedSpeedController(train, 23.0))
        val monitor = SpeedSafetyMonitor(world, SpeedSafetyMonitor.Config(true, 0.0, 1))
        val coordinator = startMonitor(world, monitor)

        val request = step(coordinator, monitor).single()

        assertTrue(request.reason.contains("22.00 m/s"), request.reason)
    }

    private fun startMonitor(world: CoreWorld, monitor: SpeedSafetyMonitor): PhysicsCoordinator =
        world.physicsCoordinator.also {
            it.registerPublishedFrameProcessor(monitor)
            it.start()
        }

    private fun step(coordinator: PhysicsCoordinator, monitor: SpeedSafetyMonitor): List<DerailRequest> {
        val ticket = coordinator.stepSimulation(50.0)
        ticket.await()
        return monitor.drainRequests(ticket.epoch)
    }

    private class FixedSpeedController(train: Train, private val fixedSpeed: Double) : TrainController(train) {
        override fun tick(deltaT: Double) {
            speed = fixedSpeed
            super.tick(deltaT)
        }
    }
}
