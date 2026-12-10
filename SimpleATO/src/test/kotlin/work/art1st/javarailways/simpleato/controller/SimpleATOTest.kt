package work.art1st.javarailways.simpleato.controller

import work.art1st.javarailways.core.physics.train.physicsSnapshotForTest
import work.art1st.javarailways.core.physics.train.commitControllerForTest
import work.art1st.javarailways.core.physics.tick.PhysicsCoordinator
import work.art1st.javarailways.core.physics.CoreWorld
import org.junit.jupiter.api.function.Executable
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.AfterEach
import work.art1st.javarailways.core.physics.train.TestWorldFixture
import work.art1st.javarailways.core.util.IsolatedSimulationThreadMarker

import work.art1st.javarailways.core.physics.train.onOwnerForTest

import work.art1st.javarailways.core.physics.train.setControllerForTest

import work.art1st.javarailways.core.physics.createRailForTest

import org.joml.Vector3d
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import work.art1st.javarailways.basic.api.route.ExpandedRoute
import work.art1st.javarailways.basic.api.route.PlannedRoute
import work.art1st.javarailways.basic.api.route.RailViewRef
import work.art1st.javarailways.basic.api.route.RouteSegment
import work.art1st.javarailways.core.api.physics.rail.ViewDirection
import work.art1st.javarailways.simpleato.api.mission.AtoMission
import work.art1st.javarailways.simpleato.api.mission.AtoMissionLeg
import work.art1st.javarailways.simpleato.api.mission.AtoMissionOrigin
import work.art1st.javarailways.basic.BasicWorldData
import work.art1st.javarailways.basic.api.route.WayPoint
import work.art1st.javarailways.simpleato.api.ato.AtoSafetyProfile
import work.art1st.javarailways.simpleato.api.ato.AtoWorldCoordinator
import work.art1st.javarailways.simpleato.simpleAtoWorldData
import work.art1st.javarailways.simpleato.testing.KinematicTrainActuator
import work.art1st.javarailways.simpleato.api.constraint.AtoConstraint
import work.art1st.javarailways.simpleato.api.mission.AtoMissionPoint
import work.art1st.javarailways.simpleato.api.mission.AtoMissionRequest
import work.art1st.javarailways.simpleato.api.mission.AtoMissionSubmissionResult
import work.art1st.javarailways.simpleato.api.mission.WayPointRef
import work.art1st.javarailways.simpleato.api.constraint.ConstraintKey
import work.art1st.javarailways.simpleato.api.constraint.CurrentSpeedLimitConstraint
import work.art1st.javarailways.basic.api.ato.snapshot.RouteSegmentSnapshot
import work.art1st.javarailways.basic.api.ato.snapshot.RouteSnapshot
import work.art1st.javarailways.basic.api.observation.RailwayStateStamp
import work.art1st.javarailways.basic.rail.OperationalSpeedLimitSignal
import work.art1st.javarailways.basic.api.rail.OperationalSpeedLimitTransition
import work.art1st.javarailways.basic.api.ato.snapshot.ObservationTransition
import work.art1st.javarailways.core.physics.rail.RailLocationWithoutFacing
import work.art1st.javarailways.simpleato.testing.TestSimpleATOWorldDataRegistry
import work.art1st.javarailways.basic.rail.RailInfrastructureMetadata
import work.art1st.javarailways.basic.rail.SpeedLimitEntry
import work.art1st.javarailways.basic.rail.SpeedLimitMetadata
import work.art1st.javarailways.basic.rail.SpeedLimitType
import work.art1st.javarailways.simpleato.api.line.LineId
import work.art1st.javarailways.simpleato.timetable.LineMaximumSpeedResolver
import work.art1st.javarailways.simpleato.timetable.Timetable
import work.art1st.javarailways.simpleato.timetable.TimetableLineSpeedLimit
import work.art1st.javarailways.simpleato.timetable.TimetableService
import work.art1st.javarailways.basic.rail.infrastructureMetadata as metadata
import work.art1st.javarailways.core.api.physics.curve.Curve
import work.art1st.javarailways.core.physics.rail.configureTurnoutForTest
import work.art1st.javarailways.core.api.physics.curve.PrimeCurve
import work.art1st.javarailways.core.api.physics.rail.RailObject
import work.art1st.javarailways.core.api.physics.rail.RailObjectLifecycleState
import work.art1st.javarailways.core.api.physics.rail.RailObjectRef
import work.art1st.javarailways.core.physics.rail.CoreRail
import work.art1st.javarailways.core.physics.rail.RailLocationWithFacing
import work.art1st.javarailways.core.physics.rail.curve.PrimeCurveGenerator
import work.art1st.javarailways.core.physics.train.createStraightRailFromSegments
import work.art1st.javarailways.core.physics.train.createTrainWithConfig
import work.art1st.javarailways.core.util.AsyncTickTestSupport
import work.art1st.javarailways.simpleato.api.restriction.MovementAuthorityRestriction
import work.art1st.javarailways.simpleato.api.restriction.TrainRestrictionPublicationStatus
import work.art1st.javarailways.simpleato.api.route.FrozenRouteBinding
import work.art1st.javarailways.simpleato.api.restriction.TrainRestrictionSnapshot
import work.art1st.javarailways.simpleato.restriction.TrainRestrictionSnapshotProvider
import work.art1st.javarailways.simpleato.routing.FrozenMissionRoute
import work.art1st.javarailways.simpleato.routing.FrozenRouteSelectionResult
import work.art1st.javarailways.simpleato.routing.RouteAllocationTiming
import work.art1st.javarailways.simpleato.admission.RollingRouteAuthorityPlanner
import work.art1st.javarailways.simpleato.admission.RouteAuthorityAdmissionState
import work.art1st.javarailways.basic.api.route.RouteBoundary
import work.art1st.javarailways.simpleato.control.AtpDiagnosticContext

class SimpleATOTest {
    private val worldFixtures = mutableListOf<TestWorldFixture>()

    @AfterEach
    fun closeOwnedWorldFixtures() {
        val fixtures = worldFixtures.toList()
        worldFixtures.clear()
        assertAll(fixtures.flatMap { fixture ->
            listOf(
                Executable { TestSimpleATOWorldDataRegistry.unregister(fixture.world) },
                Executable { fixture.close() }
            )
        })
    }

    private fun createTestWorld(physicsCoordinator: PhysicsCoordinator? = null) = TestWorldFixture.create(physicsCoordinator).also(worldFixtures::add).world.also { TestSimpleATOWorldDataRegistry.getOrCreate(it) }

    private val profile = AtoSafetyProfile(
        accelerationMetersPerSecondSquared = 1.0,
        serviceDecelerationMetersPerSecondSquared = 1.0,
        reactionTimeSeconds = 0.0,
        safetyDistanceMeters = 2.0
    )

    @Test
    fun `permission hold remains distinct from an issued zero authority behind the actual head`() {
        val fixture = fixture("hold-versus-issued-zero")
        val rail = fixture.train.head.location.rail
        val head = fixture.train.head.location.arcLength
        // Initial placement is valid within the shared origin tolerance, but is already 0.1m
        // past mission coordinate zero. A waiting permission is not a physical boundary there.
        fixture.data.wayPoints.add(WayPoint("hold-origin", rail.id, head - 0.1))
        fixture.data.wayPoints.add(WayPoint("hold-target", rail.id, head + 40.0))
        val accepted = fixture.ato.submitMission(AtoMissionRequest("hold-zero", 1L,
            WayPointRef("hold-origin"), listOf(AtoMissionPoint.Stop(WayPointRef("hold-target")))))
            as AtoMissionSubmissionResult.Accepted
        fixture.ato.holdForMovementAuthority(accepted.mission.revision)
        tickAndPublish(fixture.ato, 50.0)
        val runtime = fixture.world.simpleAtoWorldData.controlRuntime
        assertEquals(0.0, fixture.train.physicsSnapshotForTest.speedMetersPerSecond)
        assertTrue(runtime.incidents.isEmpty(), runtime.incidents.toString())
        assertFalse(fixture.coordinator.isStalled)

        fixture.ato.setMovementAuthority(accepted.mission.revision, 0.0)
        tickAndPublish(fixture.ato, 50.0)

        val incident = requireNotNull(runtime.latestIntervention).event
        val authority = incident.targets.single { it.id.contains("authority/1") }
        assertEquals(-0.1, authority.distanceMeters, 1e-9)
        assertEquals(0.0, authority.targetSpeedMetersPerSecond)
        assertEquals(0.0, incident.state.speedMetersPerSecond)
        assertTrue(incident.judgement.status != work.art1st.javarailways.simpleato.api.atp.AtpStatus.SAFE)
    }

    @Test
    fun `operating hold reaches only reference targets and retains the issued authority`() {
        val fixture = fixture("operating-hold-authority")
        val rail = fixture.train.head.location.rail
        val head = fixture.train.head.location.arcLength
        fixture.data.wayPoints.add(WayPoint("hold-origin", rail.id, head - 0.1))
        fixture.data.wayPoints.add(WayPoint("hold-target", rail.id, head + 40.0))
        val accepted = fixture.ato.submitMission(AtoMissionRequest("hold-authority", 1L,
            WayPointRef("hold-origin"), listOf(AtoMissionPoint.Stop(WayPointRef("hold-target")))))
            as AtoMissionSubmissionResult.Accepted
        fixture.ato.setMovementAuthority(accepted.mission.revision, 0.0)
        fixture.ato.setOperatingHold("station-dwell")

        tickAndPublish(fixture.ato, 50.0)

        val incident = requireNotNull(fixture.world.simpleAtoWorldData.controlRuntime.latestIntervention).event
        val frame = (incident.context as AtpDiagnosticContext).frame
        val hold = frame.referenceTargets.single { it.id.contains("station-dwell") }
        assertEquals(0.0, hold.distanceMeters)
        assertEquals(0.0, hold.targetSpeedMetersPerSecond)
        assertFalse(frame.protectionTargets.any { it.id == hold.id })
        val authority = frame.protectionTargets.single { it.id.contains("authority/1") }
        assertEquals(-0.1, authority.distanceMeters, 1e-9)
        assertEquals(authority, incident.judgement.witness?.target)
        assertFalse(fixture.coordinator.isStalled, fixture.coordinator.lastStall.toString())
    }

    @Test
    fun `operating hold and speed limit replace each other and clear through the existing removal command`() {
        val fixture = fixture("operating-hold-replacement")
        authorizeMovement(fixture)
        val key = "station-dwell"
        fixture.ato.setOperatingHold(key)
        assertFalse(fixture.ato.runtimeDiagnostics.constraints.any { it.contains(key) },
            "external commands take effect at the physics boundary")
        tickAndPublish(fixture.ato, 50.0)
        assertEquals(0.0, fixture.train.physicsSnapshotForTest.speedMetersPerSecond)
        assertTrue(fixture.ato.runtimeDiagnostics.constraints.single { it.contains(key) }
            .contains("operatingTarget=true"))

        fixture.ato.setSpeedLimit(key, 2.0)
        tickAndPublish(fixture.ato, 1_000.0)
        assertTrue(fixture.train.physicsSnapshotForTest.speedMetersPerSecond > 0.0, "replacing the hold must permit departure")
        assertTrue(fixture.ato.runtimeDiagnostics.constraints.single { it.contains(key) }
            .contains("maximumSpeedMetersPerSecond=2.0"))

        fixture.ato.setOperatingHold(key)
        repeat(40) { tickAndPublish(fixture.ato, 50.0) }
        assertEquals(0.0, fixture.train.physicsSnapshotForTest.speedMetersPerSecond)
        assertTrue(fixture.ato.runtimeDiagnostics.constraints.single { it.contains(key) }
            .contains("operatingTarget=true"))

        fixture.ato.removeSpeedLimit(key)
        tickAndPublish(fixture.ato, 1_000.0)
        assertFalse(fixture.ato.runtimeDiagnostics.constraints.any { it.contains(key) })
        assertTrue(fixture.train.physicsSnapshotForTest.speedMetersPerSecond > 0.0, "removal must release the operating hold")
        assertTrue(fixture.world.simpleAtoWorldData.controlRuntime.incidents.isEmpty())
        assertFalse(fixture.coordinator.isStalled, fixture.coordinator.lastStall.toString())
    }

    @Test
    fun `perception keeps maximum speed and declared inspection lead coverage`() {
        val fixture = fixture("perception-horizon")

        assertEquals(52.0, fixture.ato.inspectionDynamicLookaheadMeters(10.0), 1.0e-12)
        assertEquals(62.0, fixture.ato.routePerceptionHorizonMeters(), 1.0e-12)
        assertEquals(62.0, fixture.ato.routePerceptionHorizonMeters(5.0), 1.0e-12)
        assertEquals(150.0, fixture.ato.routePerceptionHorizonMeters(15.0), 1.0e-12)
    }

    @Test
    fun `resource window starts small and grows with braking setup and reaction distance`() {
        val fixture = fixture("rolling-request-window")
        val timing = RouteAllocationTiming(0.25, 0.25, 2.0)

        assertEquals(22.0, fixture.ato.routeAllocationRequestHorizonMeters(timing, 0.0), 1e-12)
        assertEquals(32.0, fixture.ato.routeAllocationRequestHorizonMeters(timing, 4.0), 1e-12)
        assertEquals(62.0, fixture.ato.routeAllocationRequestHorizonMeters(timing, 10.0), 1e-12,
            "the request window cannot outrun the shared perception horizon")
        assertEquals(62.0, fixture.ato.routePerceptionHorizonMeters(), 1e-12,
            "shorter resource requests do not shorten perception")
    }

    @Test
    fun `fast train does not reserve a whole short mission while stopped`() {
        val fixture = fixture("fast-train-startup-window", maximumSpeedMetersPerSecond = 40.0)
        val timing = RouteAllocationTiming(0.25, 0.25, 2.0)
        val request = fixture.ato.routeAllocationRequestHorizonMeters(timing, 0.0)

        assertTrue(fixture.ato.routePerceptionHorizonMeters() > 603.0)
        assertEquals(RouteBoundary(112.0), RollingRouteAuthorityPlanner.nextBoundary(
            routeLengthMeters = 693.0,
            headProgressMeters = 90.0,
            requestHorizonMeters = request,
            extensionTriggerMeters = fixture.ato.routeAllocationTriggerDistanceMeters(timing),
            admissionState = RouteAuthorityAdmissionState.EMPTY
        ))
    }

    @Test
    fun `very slow train still extends from a conservative stop before its authority margin`() {
        val fixture = fixture("very-slow-rolling-window", atoProfile = profile.copy(
            serviceDecelerationMetersPerSecondSquared = 2.0, safetyDistanceMeters = 5.0),
            maximumSpeedMetersPerSecond = 0.1)
        val timing = RouteAllocationTiming(0.25, 0.25, 2.0)
        val request = fixture.ato.routeAllocationRequestHorizonMeters(timing, 0.0)

        assertEquals(15.0025, request, 1e-12)
        assertEquals(RouteBoundary(109.7025), RollingRouteAuthorityPlanner.nextBoundary(
            routeLengthMeters = 200.0,
            headProgressMeters = 94.7,
            requestHorizonMeters = request,
            extensionTriggerMeters = fixture.ato.routeAllocationTriggerDistanceMeters(timing),
            admissionState = RouteAuthorityAdmissionState(RouteBoundary(100.0),
                pending = false, reversalPending = false)
        ))
    }

    @Test
    fun `rolling admission extends before a slow train stops at the global safety margin`() {
        val fixture = fixture("slow-default-margin", atoProfile = profile.copy(
            serviceDecelerationMetersPerSecondSquared = 2.0, safetyDistanceMeters = 5.0),
            maximumSpeedMetersPerSecond = 2.0)
        assertEquals(0.0, fixture.train.physicsSnapshotForTest.speedMetersPerSecond)
        assertEquals(25.0, fixture.ato.routeAllocationTriggerDistanceMeters(
            RouteAllocationTiming(0.25, 0.25, 2.0)), 1e-12,
            "the stopped train retains a positive reserve beyond the global5m safety margin")
        assertEquals(42.0, fixture.ato.routeAllocationTriggerDistanceMeters(
            RouteAllocationTiming(0.25, 0.25, 40.0)), 1e-12,
            "a larger configured setup threshold is preserved")
    }

    @Test
    fun `physics scan reads the published inspection maximum`() {
        var inspectionMaximum = 15.0
        val fixture = fixture("inspection-perception-horizon") { inspectionMaximum }

        tickAndPublish(fixture.ato, 50.0)
        assertEquals(150.0, fixture.ato.publishedState.perceptionHorizonMeters, 1.0e-12)
        assertEquals(
            150.0,
            requireNotNull(fixture.ato.publishedState.perception).route.totalLengthMeters,
            1.0e-12
        )

        inspectionMaximum = 20.0
        tickAndPublish(fixture.ato, 50.0)
        assertEquals(200.0, fixture.ato.publishedState.perceptionHorizonMeters, 1.0e-12)
        assertEquals(
            200.0,
            requireNotNull(fixture.ato.publishedState.perception).route.totalLengthMeters,
            1.0e-12
        )
    }

    @Test
    fun `ATO without a Mission remains stopped on an unconstrained rail`() {
        val fixture = fixture("no-mission")

        repeat(5) { tickAndPublish(fixture.ato, 1_000.0) }

        assertEquals(null, fixture.ato.currentMission)
        assertEquals(0.0, fixture.train.physicsSnapshotForTest.speedMetersPerSecond, 1.0e-9)
        assertEquals(0.0, fixture.ato.lifetimeTravelDistanceMeters, 1.0e-9)
        assertTrue(fixture.ato.isStopped(0.0))
        assertFalse(fixture.ato.isStopped(Double.MIN_VALUE))
        assertFalse(fixture.coordinator.isStalled)
        assertEquals(fixture.train.id, fixture.ato.initialTrainFrame.trainId)
    }

    @Test
    fun `resource authority restrictions use the controller constraint manager`() {
        val fixture = fixture("resource-authority")
        authorizeMovement(fixture)
        val head = fixture.ato.publishedState.trainFrame.head
        val topologyRevision = fixture.world.topologyState.revision
        val route = RouteSnapshot(
            routeId = "simpleato:test/resource-authority",
            revision = 1L,
            topologyRevision = topologyRevision,
            segments = listOf(
                RouteSegmentSnapshot(
                    railId = head.railId,
                    facing = head.facing,
                    startArcLengthMeters = 0.0,
                    endArcLengthMeters = fixture.train.head.location.rail.curve.totalArcLength
                )
            )
        )
        val stamp = RailwayStateStamp(fixture.coordinator.worldId, 0L, topologyRevision)
        val publication = fixture.ato.trainRestrictionPublisher.publish(
            TrainRestrictionSnapshot(
                sourceId = "simpleato:test-admission",
                revision = 0L,
                trainId = fixture.train.id,
                observationStamp = stamp,
                route = FrozenRouteBinding.from(route),
                restrictions = listOf(MovementAuthorityRestriction("simpleato:grant", head.arcLengthInAbMeters))
            )
        )

        assertEquals(TrainRestrictionPublicationStatus.ACCEPTED, publication.status)
        fixture.ato.bindTrainRestrictionRoute(
            observationStamp = stamp,
            route = FrozenMissionRoute(
                FrozenRouteSelectionResult.Selected(fixture.train.id, stamp, route),
                headDistanceFromRouteStartMeters = head.arcLengthInAbMeters,
                missionHeadProgressAtSelectionMeters = 0.0
            ),
            missionRevision = checkNotNull(fixture.ato.currentMission).revision,
            signalSnapshots = TrainRestrictionSnapshotProvider { emptyList() }
        )
        tickAndPublish(fixture.ato, 1_000.0)

        assertEquals(0.0, fixture.train.physicsSnapshotForTest.speedMetersPerSecond, 1.0e-9)
        assertTrue(fixture.ato.runtimeDiagnostics.constraints.any {
            it.contains("SIGNALLING/simpleato:external-restrictions:${fixture.train.id}") &&
                it.contains("simpleato:test-admission/simpleato:grant")
        })
        assertFalse(fixture.coordinator.isStalled)
    }

    @ParameterizedTest
    @CsvSource("false,false", "false,true", "true,false", "true,true")
    @OptIn(work.art1st.javarailways.core.api.util.annotation.AsyncEventApi::class)
    fun `new Mission retains actual distance to old complete or partial resource authority`(reversed: Boolean, partial: Boolean) {
        val fixture = fixture("authority-transition-$reversed-$partial",
            physicsCoordinator = PhysicsCoordinator(1, automaticFallback = false))
        fixture.world.onOwnerForTest {
            fixture.train.moveTrainForward(200.0)
            fixture.train.commit()
            if (reversed) fixture.train.reverse()
        }
        submitPhysicalMission(fixture, 1L)
        tickAndPublish(fixture.ato, 0.0)
        val head = fixture.train.physicsSnapshotForTest.head
        val rail = fixture.train.head.location.rail
        val headArc = if (head.facing == ViewDirection.AB) head.arcLengthInAbMeters
            else rail.curve.totalArcLength - head.arcLengthInAbMeters
        val route = RouteSnapshot("retained", 1L, fixture.world.topologyState.revision,
            listOf(RouteSegmentSnapshot(head.railId, head.facing, headArc - 10.0, headArc + 50.0)))
        val boundary = if (partial) 30.0 else route.totalLengthMeters
        bindPhysicalAuthority(fixture, route, 10.0, boundary, 1L)
        tickAndPublish(fixture.ato, 0.0)
        submitPhysicalMission(fixture, 2L)
        assertEquals(1L, fixture.ato.currentMission?.revision, "new Mission remains queued")

        fixture.world.physicsCoordinator.start()
        fixture.world.physicsCoordinator.stepSimulation(50.0).await()

        assertEquals(2L, fixture.ato.currentMission?.revision)
        assertEquals(boundary - 10.0, externalAuthorityDistance(fixture), 1e-12)
        assertTrue(fixture.world.simpleAtoWorldData.controlRuntime.incidents.isEmpty())
        assertFalse(fixture.coordinator.isStalled, fixture.coordinator.lastStall.toString())
        assertTrue(fixture.train.physicsSnapshotForTest.speedMetersPerSecond > 0.0, "old grant permits departure after Mission activation")
    }

    @Test
    fun `retired Mission and stopped reversed frame retain the old forward authority until rebind`() {
        val fixture = fixture("authority-retirement-reversal")
        fixture.world.onOwnerForTest { fixture.train.moveTrainForward(200.0); fixture.train.commit() }
        submitPhysicalMission(fixture, 1L)
        tickAndPublish(fixture.ato, 0.0)
        val head = fixture.train.physicsSnapshotForTest.head
        val route = RouteSnapshot("retained-reverse", 1L, fixture.world.topologyState.revision,
            listOf(RouteSegmentSnapshot(head.railId, head.facing, head.arcLengthInAbMeters - 10.0,
                head.arcLengthInAbMeters + 50.0)))
        bindPhysicalAuthority(fixture, route, 10.0, 30.0, 1L)
        tickAndPublish(fixture.ato, 0.0)
        fixture.ato.prepareForReverse(null, null)
        tickAndPublish(fixture.ato, 0.0)
        assertNull(fixture.ato.currentMission)
        assertEquals(20.0, externalAuthorityDistance(fixture))

        fixture.world.onOwnerForTest { fixture.train.reverse() }
        repeat(2) { tickAndPublish(fixture.ato, 50.0) }
        assertEquals(20.0, externalAuthorityDistance(fixture), "new tail is the old forward end, not old route end")
        assertEquals(0.0, fixture.train.physicsSnapshotForTest.speedMetersPerSecond)
        assertFalse(fixture.coordinator.isStalled, fixture.coordinator.lastStall.toString())

        val frame = fixture.train.physicsSnapshotForTest
        val length = fixture.train.head.location.rail.curve.totalArcLength
        val reversedRoute = RouteSnapshot(route.routeId, 2L, route.topologyRevision,
            listOf(RouteSegmentSnapshot(head.railId, ViewDirection.BA,
                length - frame.tail.arcLengthInAbMeters, length - frame.head.arcLengthInAbMeters)))
        bindPhysicalAuthority(fixture, reversedRoute, reversedRoute.totalLengthMeters,
            reversedRoute.totalLengthMeters, 1L, publicationRevision = 1L)
        tickAndPublish(fixture.ato, 50.0)
        assertEquals(0.0, externalAuthorityDistance(fixture), "rebased body-only grant ends at actual new head")
        assertTrue(fixture.world.simpleAtoWorldData.controlRuntime.incidents.isEmpty())
        assertFalse(fixture.coordinator.isStalled, fixture.coordinator.lastStall.toString())
    }

    @Test
    fun `new Mission cannot conceal a true overrun of retained partial authority`() {
        val fixture = fixture("authority-real-overrun")
        submitPhysicalMission(fixture, 1L)
        tickAndPublish(fixture.ato, 0.0)
        val head = fixture.train.physicsSnapshotForTest.head
        val route = RouteSnapshot("overrun", 1L, fixture.world.topologyState.revision,
            listOf(RouteSegmentSnapshot(head.railId, head.facing, head.arcLengthInAbMeters,
                head.arcLengthInAbMeters + 50.0)))
        bindPhysicalAuthority(fixture, route, 0.0, 10.0, 1L)
        tickAndPublish(fixture.ato, 0.0)
        fixture.world.onOwnerForTest { fixture.train.moveTrainForward(10.125); fixture.train.commit() }
        submitPhysicalMission(fixture, 2L)

        tickAndPublish(fixture.ato, 50.0)

        assertEquals(-0.125, externalAuthorityDistance(fixture))
        val incident = requireNotNull(fixture.world.simpleAtoWorldData.controlRuntime.latestIntervention).event
        assertEquals(-0.125, incident.targets.single { it.id.contains("test:physical-authority") }.distanceMeters)
        assertEquals(0.0, fixture.train.physicsSnapshotForTest.speedMetersPerSecond)
    }

    private fun submitPhysicalMission(fixture: Fixture, revision: Long) {
        val head = fixture.train.physicsSnapshotForTest.head
        val rail = fixture.train.head.location.rail
        val start = if (head.facing == ViewDirection.AB) head.arcLengthInAbMeters
            else rail.curve.totalArcLength - head.arcLengthInAbMeters
        val origin = work.art1st.javarailways.simpleato.api.mission.ObservedAtoMissionOrigin("test/$revision", head)
        val mission = AtoMission("authority-transition", revision, origin,
            listOf(AtoMissionLeg(0, AtoMissionPoint.Stop(WayPointRef("target")),
                PlannedRoute("physical", revision, ExpandedRoute(origin.id, "target",
                    listOf(RouteSegment(RailViewRef(head.railId, head.facing), start, start + 40.0)))))))
        assertTrue(fixture.ato.submitMission(mission) is AtoMissionSubmissionResult.Accepted)
        fixture.ato.setMovementAuthority(revision, 40.0)
    }

    @Test
    fun `physical occurrence survives same frame refresh and frozen prefix extension`() {
        val world = createTestWorld()
        val curves = PrimeCurveGenerator.buildCircle(140.0 / kotlin.math.PI, 2, step = 0.1)
        val first = world.createRailForTest(curves[0])
        val second = world.createRailForTest(curves[1])
        IsolatedSimulationThreadMarker.run {
            work.art1st.javarailways.core.physics.rail.RailView.connect(first.viewAB, second.viewBA)
            work.art1st.javarailways.core.physics.rail.RailView.connect(second.viewAB, first.viewBA)
        }
        val train = createTrainWithConfig("cursor-loop", first, world, listOf(10.0))
        val coordinator = AtoWorldCoordinator("cursor-world", reportSink = {})
        val data = BasicWorldData(safetyInterlock = coordinator.safetyInterlock)
        TestSimpleATOWorldDataRegistry.register(world, data, coordinator)
        val ato = SimpleATO(train, world, KinematicTrainActuator(10.0, profile), profile) { 0.0 }
        train.setControllerForTest(ato)
        val fixture = Fixture(world, train, ato, coordinator, data)
        val firstLength = first.curve.totalArcLength
        val secondLength = second.curve.totalArcLength
        val lap = firstLength + secondLength
        val initialHead = train.physicsSnapshotForTest.head.arcLengthInAbMeters
        val segments = listOf(RouteSegmentSnapshot(first.id, ViewDirection.AB, 0.0, firstLength),
            RouteSegmentSnapshot(second.id, ViewDirection.AB, 0.0, secondLength),
            RouteSegmentSnapshot(first.id, ViewDirection.AB, 0.0, firstLength),
            RouteSegmentSnapshot(second.id, ViewDirection.AB, 0.0, secondLength),
            RouteSegmentSnapshot(first.id, ViewDirection.AB, 0.0, 80.0))
        val route = RouteSnapshot("cursor-loop", 1L, world.topologyState.revision, segments)
        bindPhysicalAuthority(fixture, route, initialHead, route.totalLengthMeters, 1L)
        tickAndPublish(ato, 0.0)
        world.onOwnerForTest { train.moveTrainForward(lap + 10.0); train.commit() }
        val actual = lap + train.physicsSnapshotForTest.head.arcLengthInAbMeters
        assertTrue(train.physicsSnapshotForTest.headTraversal.size >= 3, "Core records the actual lap, not just final rail")
        // Plan twice against the exact same Core frame: its movement evidence must count once.
        AsyncTickTestSupport.run { ato.tick(0.0); ato.tick(0.0) }
        ato.commitControllerForTest()
        assertEquals(route.totalLengthMeters - actual, externalAuthorityDistance(fixture), 1e-9)
        // A refreshed binding still carries its original selection anchor, not today's position.
        bindPhysicalAuthority(fixture, route, initialHead, route.totalLengthMeters, 1L, 1L)
        tickAndPublish(ato, 0.0)
        assertEquals(route.totalLengthMeters - actual, externalAuthorityDistance(fixture), 1e-9)
        val appended = RouteSnapshot(route.routeId, 2L, route.topologyRevision,
            segments + RouteSegmentSnapshot(first.id, ViewDirection.AB, 80.0, 100.0))
        bindPhysicalAuthority(fixture, appended, initialHead, appended.totalLengthMeters, 1L, 2L)
        tickAndPublish(ato, 0.0)
        assertEquals(appended.totalLengthMeters - actual, externalAuthorityDistance(fixture), 1e-9)
        assertFalse(coordinator.isStalled, coordinator.lastStall.toString())
    }

    @ParameterizedTest
    @org.junit.jupiter.params.provider.ValueSource(booleans = [false, true])
    fun `multi frame EB across a loop retains actual mission and physical authority occurrence`(bound: Boolean) {
        val world = createTestWorld()
        val curves = PrimeCurveGenerator.buildCircle(20.0 / kotlin.math.PI, 2, step = 0.1)
        val first = world.createRailForTest(curves[0])
        val second = world.createRailForTest(curves[1])
        world.onOwnerForTest {
            work.art1st.javarailways.core.physics.rail.RailView.connect(first.viewAB, second.viewBA)
            work.art1st.javarailways.core.physics.rail.RailView.connect(second.viewAB, first.viewBA)
        }
        val train = createTrainWithConfig("stall-loop-$bound", first, world, listOf(2.0), isLoop = true)
        val coordinator = AtoWorldCoordinator("stall-loop-$bound", reportSink = {})
        val data = BasicWorldData(safetyInterlock = coordinator.safetyInterlock)
        TestSimpleATOWorldDataRegistry.register(world, data, coordinator)
        val ato = SimpleATO(train, world, KinematicTrainActuator(10.0, profile), profile) { 0.0 }
        train.setControllerForTest(ato)
        val fixture = Fixture(world, train, ato, coordinator, data)
        val firstLength = first.curve.totalArcLength
        val secondLength = second.curve.totalArcLength
        val lap = firstLength + secondLength
        val initial = train.physicsSnapshotForTest.head
        val physicalSegments = (0 until 6).flatMap { listOf(
            RouteSegmentSnapshot(first.id, ViewDirection.AB, 0.0, firstLength),
            RouteSegmentSnapshot(second.id, ViewDirection.AB, 0.0, secondLength)) }
        val origin = work.art1st.javarailways.simpleato.api.mission.ObservedAtoMissionOrigin("stall-origin", initial)
        val missionSegments = physicalSegments.mapIndexed { index, segment ->
            RouteSegment(RailViewRef(segment.railId, segment.facing),
                if (index == 0) initial.arcLengthInAbMeters else segment.startArcLengthMeters, segment.endArcLengthMeters)
        }
        val route = ExpandedRoute(origin.id, "loop-target", missionSegments)
        assertTrue(ato.submitMission(AtoMission("stall-loop", 1L, origin,
            listOf(AtoMissionLeg(0, AtoMissionPoint.Stop(WayPointRef("loop-target")),
                PlannedRoute("stall-mission", 1L, route))))) is AtoMissionSubmissionResult.Accepted)
        ato.setMovementAuthority(1L, route.totalLength)
        val physical = RouteSnapshot("stall-physical", 1L, world.topologyState.revision, physicalSegments)
        if (bound) bindPhysicalAuthority(fixture, physical, initial.arcLengthInAbMeters, physical.totalLengthMeters, 1L)
        tickAndPublish(ato, 0.0)
        repeat(170) { tickAndPublish(ato, 50.0) }
        assertFalse(coordinator.isStalled, coordinator.lastStall.toString())
        val before = ato.lifetimeTravelDistanceMeters
        coordinator.stall(work.art1st.javarailways.simpleato.api.ato.AtoStallReport(
            coordinator.worldId, train.id, 1, "test", "world failure", "test", null, null, null, null, emptyMap()))
        repeat(200) { tickAndPublish(ato, 50.0) }
        assertEquals(0.0, train.physicsSnapshotForTest.speedMetersPerSecond)
        assertTrue(ato.lifetimeTravelDistanceMeters - before > lap * 0.5,
            "EB must travel far enough to make old occurrence hints ambiguous")
        coordinator.reset()
        tickAndPublish(ato, 0.0)
        assertFalse(coordinator.isStalled, coordinator.lastStall.toString())
        assertEquals(ato.lifetimeTravelDistanceMeters, ato.runtimeDiagnostics.projectedProgressMeters!!, 1e-8)
        if (bound) assertEquals(physical.totalLengthMeters - initial.arcLengthInAbMeters -
            ato.lifetimeTravelDistanceMeters, externalAuthorityDistance(fixture), 1e-8)
        val once = ato.runtimeDiagnostics.projectedProgressMeters
        tickAndPublish(ato, 0.0)
        assertEquals(once, ato.runtimeDiagnostics.projectedProgressMeters)
    }

    private fun bindPhysicalAuthority(fixture: Fixture, route: RouteSnapshot, headProgress: Double,
        boundary: Double, missionRevision: Long, publicationRevision: Long = 0L) {
        val stamp = RailwayStateStamp(fixture.coordinator.worldId, fixture.train.physicsSnapshotForTest.physicsEpoch,
            fixture.world.topologyState.revision)
        fixture.ato.trainRestrictionPublisher.publish(TrainRestrictionSnapshot("test:admission", publicationRevision,
            fixture.train.id, stamp, FrozenRouteBinding.from(route),
            listOf(MovementAuthorityRestriction("test:physical-authority", boundary))))
        fixture.ato.bindTrainRestrictionRoute(stamp, FrozenMissionRoute(
            FrozenRouteSelectionResult.Selected(fixture.train.id, stamp, route), headProgress, 0.0),
            missionRevision, TrainRestrictionSnapshotProvider { emptyList() })
    }

    private fun externalAuthorityDistance(fixture: Fixture): Double {
        val description = fixture.ato.runtimeDiagnostics.constraints.single { it.contains("test:physical-authority") }
        return Regex("remainingDistanceMeters=([^,)]+)").find(description)!!.groupValues[1].toDouble()
    }

    @Test
    fun `mission revisions replace atomically at a physics tick boundary`() {
        val fixture = fixture("mission-revision")
        val rail = fixture.train.head.location.rail
        val originArc = fixture.train.head.location.arcLength
        fixture.data.wayPoints.add(WayPoint("A", rail.id, originArc))
        fixture.data.wayPoints.add(WayPoint("B", rail.id, originArc + 20.0))
        fun request(revision: Long) = AtoMissionRequest(
            id = "service-1",
            revision = revision,
            origin = WayPointRef("A"),
            points = listOf(AtoMissionPoint.Stop(WayPointRef("B")))
        )

        assertTrue(fixture.ato.submitMission(request(1L)) is AtoMissionSubmissionResult.Accepted)
        val second = fixture.ato.submitMission(request(2L)) as AtoMissionSubmissionResult.Accepted
        assertTrue(fixture.ato.submitMission(request(1L)) is AtoMissionSubmissionResult.StaleRevision)
        val plannedRoute = second.mission.legs.single().plannedRoute
        assertEquals(null, fixture.ato.currentMission)

        val beforePublication = fixture.ato.publishedState
        AsyncTickTestSupport.run { fixture.ato.tick(50.0) }

        assertEquals(beforePublication, fixture.ato.publishedState)
        assertEquals(null, fixture.ato.currentMission)
        assertEquals(0.0, fixture.ato.lifetimeTravelDistanceMeters, 1.0e-9)

        fixture.ato.commitControllerForTest()

        assertEquals(2L, fixture.ato.currentMission?.revision)
        assertEquals(0.0, fixture.train.physicsSnapshotForTest.speedMetersPerSecond, 1.0e-9)
        assertTrue(fixture.ato.publishedState.runtimeDiagnostics.constraints.any {
            it.contains("mission/stop/2/0") && it.contains("stoppingMarginMeters=0.0")
        }, "ordinary mission targets must not be shifted backward by the arrival tolerance")
        assertFalse(fixture.coordinator.isStalled)

        fixture.ato.setMovementAuthority(
            second.mission.revision,
            fixture.ato.terminalMovementAuthorityLimitMeters(plannedRoute.expandedRoute.totalLength)
        )
        tickAndPublish(fixture.ato, 1_000.0)
        assertEquals(1.0, fixture.train.physicsSnapshotForTest.speedMetersPerSecond, 1.0e-9)

        assertTrue(fixture.ato.submitMission(request(3L)) is AtoMissionSubmissionResult.Accepted)
        tickAndPublish(fixture.ato, 50.0)
        assertEquals(3L, fixture.ato.currentMission?.revision)
        assertTrue(fixture.train.physicsSnapshotForTest.speedMetersPerSecond < 1.0)
    }

    @Test
    fun `unresolved mission is rejected without changing active mission`() {
        val fixture = fixture("mission-unresolved")
        val result = fixture.ato.submitMission(
            AtoMissionRequest(
                id = "service-1",
                revision = 1L,
                origin = WayPointRef("missing-origin"),
                points = listOf(AtoMissionPoint.Stop(WayPointRef("missing-target")))
            )
        )

        assertEquals(
            AtoMissionSubmissionResult.TargetUnresolved(WayPointRef("missing-origin")),
            result
        )
        assertEquals(null, fixture.ato.currentMission)
        assertFalse(fixture.coordinator.isStalled)
    }

    @Test
    fun `unavailable mission route is rejected before activation`() {
        val fixture = fixture("mission-unavailable")
        val currentRail = fixture.train.head.location.rail
        val disconnected = createStraightRailFromSegments(
            fixture.world,
            PrimeCurveGenerator.buildStraight(50.0, segmentCount = 1)
        )
        fixture.data.wayPoints.add(
            WayPoint("A", currentRail.id, fixture.train.head.location.arcLength)
        )
        fixture.data.wayPoints.add(WayPoint("B", disconnected.id, 20.0))

        val result = fixture.ato.submitMission(
            AtoMissionRequest(
                id = "service-1",
                revision = 1L,
                origin = WayPointRef("A"),
                points = listOf(AtoMissionPoint.Stop(WayPointRef("B")))
            )
        )

        assertTrue(result is AtoMissionSubmissionResult.RouteUnavailable)
        assertEquals(null, fixture.ato.currentMission)
        assertFalse(fixture.coordinator.isStalled)
    }

    @Test
    fun `configured rail limit overrides actuator maximum speed`() {
        val fixture = fixture("rail-limit")
        val rail = fixture.train.head.location.rail
        rail.metadata = rail.metadata.copy(
            speedLimits = SpeedLimitMetadata(listOf(SpeedLimitEntry(0.01, SpeedLimitType.CURVE)))
        )

        tickAndPublish(fixture.ato, 1_000.0)

        assertEquals(0.0, fixture.train.physicsSnapshotForTest.speedMetersPerSecond, 1.0e-9)
        assertFalse(fixture.coordinator.isStalled)
    }

    @Test
    fun `upcoming speed signal creates a route braking constraint`() {
        lateinit var next: CoreRail
        val fixture = fixture("speed-signal", railLengthMeters = 30.0, configureTrack = { world, rail ->
            next = world.createRailForTest(
                straightCurve(Vector3d(30.0, 0.0, 0.0), Vector3d(100.0, 0.0, 0.0))
            )
            world.onOwnerForTest { CoreRail.connect(rail, next) }
        })
        next.metadata = RailInfrastructureMetadata(
            speedLimits = SpeedLimitMetadata(
                listOf(SpeedLimitEntry(5.0, SpeedLimitType.CURVE))
            )
        )

        tickAndPublish(fixture.ato, 50.0)

        val constraints = fixture.ato.publishedState.runtimeDiagnostics.constraints
        assertTrue(constraints.any {
            it.contains("infrastructure-signal/") && it.contains("maximumSpeedMetersPerSecond=5.0")
        })
        assertFalse(constraints.any { it.contains("route-speed/") })
    }

    @Test
    fun `removing curve limit restores subgrade then timetable line maximum speed`() {
        lateinit var next: CoreRail
        val fixture = fixture("layered-speed", railLengthMeters = 30.0, configureTrack = { world, rail ->
            next = world.createRailForTest(
                straightCurve(Vector3d(30.0, 0.0, 0.0), Vector3d(100.0, 0.0, 0.0))
            )
            world.onOwnerForTest { CoreRail.connect(rail, next) }
        })
        val lineId = LineId("metro")
        fixture.ato.setLineMaximumSpeed(
            "line",
            LineMaximumSpeedResolver(Timetable(
                "tt",
                lineSpeedLimits = listOf(TimetableLineSpeedLimit(lineId, 8.0))
            )),
            TimetableService("service", lineId = lineId)
        )
        next.metadata = RailInfrastructureMetadata(speedLimits = SpeedLimitMetadata(listOf(
            SpeedLimitEntry(5.0, SpeedLimitType.CURVE),
            SpeedLimitEntry(7.0, SpeedLimitType.SUBGRADE)
        )))
        tickAndPublish(fixture.ato, 50.0)
        assertTrue(fixture.ato.publishedState.runtimeDiagnostics.constraints.any {
            it.contains("infrastructure-signal/") && it.contains("maximumSpeedMetersPerSecond=5.0")
        })

        next.metadata = RailInfrastructureMetadata(speedLimits = SpeedLimitMetadata(listOf(
            SpeedLimitEntry(7.0, SpeedLimitType.SUBGRADE)
        )))
        tickAndPublish(fixture.ato, 50.0)
        assertTrue(fixture.ato.publishedState.runtimeDiagnostics.constraints.any {
            it.contains("infrastructure-signal/") && it.contains("maximumSpeedMetersPerSecond=7.0")
        })

        next.metadata = RailInfrastructureMetadata()
        tickAndPublish(fixture.ato, 50.0)
        val constraints = fixture.ato.publishedState.runtimeDiagnostics.constraints
        assertFalse(constraints.any { it.contains("infrastructure-signal/") })
        assertTrue(constraints.any {
            it.contains("external/line") && it.contains("maximumSpeedMetersPerSecond=8.0")
        })
    }

    @Test
    fun `public speed transitions retain exact observation identity and PASS cap release`() {
        val fixture = fixture("public-speed-transition")
        val head = fixture.train.head.location
        fun transition(id: String, distance: Double, limit: Double?) = object : OperationalSpeedLimitTransition {
            override val ref = RailObjectRef("test", id)
            override val lifecycleState = RailObjectLifecycleState.ACTIVE
            override val location = RailLocationWithFacing(head.railView, head.arcLength + distance)
            override val speedLimitMetersPerSecond = limit
            override fun appliesTo(direction: ViewDirection) = direction == head.facing
        }
        val entry = transition("speed-entry", 2.0, 5.0)
        val release = transition("speed-release", 5.0, null)
        fixture.data.railObjects.register(entry)
        fixture.data.railObjects.register(release)
        authorizeMovement(fixture)
        assertSame(entry, fixture.data.railObjects.get(entry.ref))
        assertSame(release, fixture.data.railObjects.get(release.ref))
        var entered = false
        var released = false
        repeat(300) {
            tickAndPublish(fixture.ato, 50.0)
            assertFalse(fixture.coordinator.isStalled, fixture.coordinator.lastStall.toString())
            val published = fixture.ato.publishedState
            val passed = published.perception!!.observations
                .filter { it.transition == ObservationTransition.PASS }.map { it.subject.ref }
            val current = published.runtimeDiagnostics.constraints.filter { it.contains("value=infrastructure-current") }
            if (entry.ref in passed) {
                entered = true
                assertTrue(current.single().contains("maximumSpeedMetersPerSecond=5.0"))
            }
            if (release.ref in passed) {
                released = true
                assertTrue(entered)
                assertTrue(current.isEmpty(), current.toString())
            }
        }
        assertTrue(entered, "the entry must become the current cap on PASS")
        assertTrue(released, "the null transition must release that cap on PASS")
    }

    @Test
    fun `opposite facing generic speed transition adds neither forward nor PASS cap`() {
        val fixture = fixture("opposite-generic-speed-transition")
        val head = fixture.train.head.location
        val opposite = if (head.facing == ViewDirection.AB) ViewDirection.BA else ViewDirection.AB
        val transition = object : OperationalSpeedLimitTransition {
            override val ref = RailObjectRef("test", "opposite-speed-entry")
            override val lifecycleState = RailObjectLifecycleState.ACTIVE
            override val location = RailLocationWithFacing(head.railView, head.arcLength + 2.0)
            override val speedLimitMetersPerSecond = 0.01
            override fun appliesTo(direction: ViewDirection) = direction == opposite
        }
        // The generic store intentionally keeps the object observable in either direction.
        fixture.data.railObjects.register(transition)
        authorizeMovement(fixture)
        assertTrue(fixture.ato.publishedState.perception!!.observations.any { it.subject.ref == transition.ref })
        fun assertNoCap() {
            val constraints = fixture.ato.publishedState.runtimeDiagnostics.constraints
            assertFalse(constraints.any { it.contains("infrastructure-signal/${transition.ref.id}") }, constraints.toString())
            assertFalse(constraints.any { it.contains("value=infrastructure-current") }, constraints.toString())
        }
        assertNoCap()
        var passed = false
        repeat(300) {
            tickAndPublish(fixture.ato, 50.0)
            assertFalse(fixture.coordinator.isStalled, fixture.coordinator.lastStall.toString())
            assertNoCap()
            if (fixture.ato.publishedState.perception!!.observations.any {
                    it.subject.ref == transition.ref && it.transition == ObservationTransition.PASS
                }) passed = true
        }
        assertTrue(passed, "opposite-facing transition must remain observable through PASS without adding a cap")
    }

    @Test
    fun `following constraint holds behind a nearby stopped train`() {
        val fixture = fixture("following")
        authorizeMovement(fixture)
        val front = createTrainWithConfig("front", fixture.train.head.location.rail, fixture.world, listOf(10.0))
        fixture.world.onOwnerForTest {
            front.setLocation(fixture.train.head.location.forward(11.0)!!)
            front.commit()
        }

        tickAndPublish(fixture.ato, 1_000.0)

        assertEquals(0.0, fixture.train.physicsSnapshotForTest.speedMetersPerSecond, 1.0e-9)

        fixture.world.onOwnerForTest {
            front.setLocation(fixture.train.head.location.forward(200.0)!!)
            front.commit()
        }
        tickAndPublish(fixture.ato, 1_000.0)

        assertEquals(1.0, fixture.train.physicsSnapshotForTest.speedMetersPerSecond, 1.0e-9)
        assertFalse(fixture.coordinator.isStalled)
    }

    @Test
    fun `stopAt brakes to the observed RailObject`() {
        val fixture = fixture("stop-target")
        authorizeMovement(fixture)
        val head = fixture.train.head.location
        val targetArc = head.arcLength + 20.0
        val target = object : RailObject {
            override val ref = RailObjectRef("test", "stop-target")
            override val lifecycleState = RailObjectLifecycleState.ACTIVE
            override val location = RailLocationWithFacing(head.railView, targetArc)
        }
        fixture.data.railObjects.register(target)
        fixture.ato.stopAt("station", target)

        repeat(600) { tickAndPublish(fixture.ato, 50.0) }

        assertEquals(0.0, fixture.train.physicsSnapshotForTest.speedMetersPerSecond)
        assertEquals(targetArc, fixture.train.head.location.arcLength, 0.4)
        assertFalse(fixture.coordinator.isStalled)
    }

    @Test
    fun `observed stop target disappearance stalls its world`() {
        val fixture = fixture("lost-stop-target")
        val head = fixture.train.head.location
        val target = object : RailObject {
            override val ref = RailObjectRef("test", "lost-stop-target")
            override var lifecycleState = RailObjectLifecycleState.ACTIVE
            override val location = RailLocationWithFacing(head.railView, head.arcLength + 20.0)
        }
        fixture.data.railObjects.register(target)
        fixture.ato.stopAt("station", target)
        tickAndPublish(fixture.ato, 50.0)

        target.lifecycleState = RailObjectLifecycleState.REMOVED
        fixture.data.railObjects.unregister(target.ref)
        tickAndPublish(fixture.ato, 50.0)

        assertTrue(fixture.coordinator.isStalled)
        assertTrue(fixture.coordinator.lastStall?.message?.contains("disappeared") == true)
        assertEquals(0.0, fixture.train.physicsSnapshotForTest.speedMetersPerSecond, 1.0e-9)
    }

    @Test
    fun `distinct observed objects with the same world reference stall instead of shadowing`() {
        lateinit var nextRail: CoreRail
        val fixture = fixture("duplicate-rail-object-ref", railLengthMeters = 30.0, configureTrack = { world, rail ->
            nextRail = world.createRailForTest(
                straightCurve(Vector3d(30.0, 0.0, 0.0), Vector3d(130.0, 0.0, 0.0))
            )
            world.onOwnerForTest { CoreRail.connect(rail, nextRail) }
        })
        val ref = RailObjectRef("test", "duplicate")
        nextRail.signals.add(OperationalSpeedLimitSignal(
            ref, RailLocationWithoutFacing(nextRail, 0.0), nextRail.viewAB.viewDirection, null
        ))
        fixture.data.railObjects.register(object : RailObject {
            override val ref = ref
            override val lifecycleState = RailObjectLifecycleState.ACTIVE
            override val location = RailLocationWithFacing(nextRail.viewAB, 1.0)
        })

        tickAndPublish(fixture.ato, 50.0)

        assertTrue(fixture.coordinator.isStalled)
        assertTrue(
            fixture.coordinator.lastStall?.message?.contains("duplicate RailObjectRef") == true,
            fixture.coordinator.lastStall?.message
        )
    }

    @Test
    fun `same reference switching to a different live object across ticks stalls`() {
        val world = createTestWorld()
        val approach = world.createRailForTest(
            straightCurve(Vector3d(0.0, 0.0, 0.0), Vector3d(40.0, 0.0, 0.0))
        )
        val straight = world.createRailForTest(
            straightCurve(Vector3d(40.0, 0.0, 0.0), Vector3d(100.0, 0.0, 0.0))
        )
        val branch = world.createRailForTest(
            straightCurve(Vector3d(40.0, 0.0, 0.0), Vector3d(100.0, 0.0, 20.0))
        )
        configureTurnoutForTest(approach, listOf(straight, branch))
        world.onOwnerForTest { approach.viewAB.selectNextRail(straight.viewAB) }
        val train = createTrainWithConfig("cross-tick-duplicate", approach, world, listOf(10.0))
        val coordinator = AtoWorldCoordinator("cross-tick-duplicate", reportSink = {})
        val data = BasicWorldData(safetyInterlock = coordinator.safetyInterlock)
        TestSimpleATOWorldDataRegistry.register(world, data, coordinator)
        val ref = RailObjectRef("test", "cross-tick-duplicate")
        straight.signals.add(OperationalSpeedLimitSignal(
            ref, RailLocationWithoutFacing(straight, 0.0), straight.viewAB.viewDirection, null
        ))
        data.railObjects.register(object : RailObject {
            override val ref = ref
            override val lifecycleState = RailObjectLifecycleState.ACTIVE
            override val location = RailLocationWithFacing(branch.viewAB, 1.0)
        })
        val ato = SimpleATO(train, world, KinematicTrainActuator(10.0, profile), profile) { 0.0 }
        train.setControllerForTest(ato)

        tickAndPublish(ato, 50.0)
        world.onOwnerForTest { approach.viewAB.selectNextRail(branch.viewAB) }
        tickAndPublish(ato, 50.0)

        assertTrue(coordinator.isStalled)
        assertTrue(coordinator.lastStall?.message?.contains("duplicate RailObjectRef") == true)
    }

    @Test
    fun `turnout changed during object observation stalls before movement`() {
        lateinit var approach: CoreRail
        lateinit var straight: CoreRail
        lateinit var branch: CoreRail
        val fixture = fixture("late-turnout-change", railLengthMeters = 40.0, configureTrack = { world, rail ->
            approach = rail
            straight = world.createRailForTest(
                straightCurve(Vector3d(40.0, 0.0, 0.0), Vector3d(140.0, 0.0, 0.0)))
            branch = world.createRailForTest(
                straightCurve(Vector3d(40.0, 0.0, 0.0), Vector3d(140.0, 0.0, 20.0)))
            configureTurnoutForTest(approach, listOf(straight, branch))
        })
        var changeOnRead = false
        var changed = false
        val target = object : RailObject {
            override val ref = RailObjectRef("test", "switch-during-observation")
            override val lifecycleState = RailObjectLifecycleState.ACTIVE
            override val location: RailLocationWithFacing get() {
                if (changeOnRead && !changed) {
                    changed = true
                    fixture.world.onOwnerForTest { approach.viewAB.selectNextRail(branch.viewAB) }
                }
                return RailLocationWithFacing(approach.viewAB, 25.0)
            }
        }
        fixture.data.railObjects.register(target)
        val headBefore = fixture.train.physicsSnapshotForTest.head
        changeOnRead = true

        tickAndPublish(fixture.ato, 50.0)

        assertTrue(changed)
        assertSame(branch.viewAB, approach.viewAB.activeRail)
        assertTrue(fixture.coordinator.isStalled)
        assertEquals("turnout changed while ATO was planning at rail ${approach.id}",
            fixture.coordinator.lastStall?.message)
        assertEquals(headBefore, fixture.train.physicsSnapshotForTest.head)
        assertEquals(0.0, fixture.train.physicsSnapshotForTest.speedMetersPerSecond)
    }

    @ParameterizedTest
    @org.junit.jupiter.params.provider.ValueSource(strings = ["valid", "no-route", "wrong-boundary", "stale-target"])
    fun `registered contact authority drives only its exact current mission and route boundary`(mode: String) {
        PhysicsCoordinator(1, automaticFallback = false).use { physics ->
            val fixture = fixture("registered-contact-$mode", physicsCoordinator = physics)
            val train = fixture.train
            val world = fixture.world
            val rail = checkNotNull(world.getRail(train.physicsSnapshotForTest.head.railId))
            val target = createTrainWithConfig("contact-target", rail, world, listOf(10.0), carIdPrefix = "target-")
            val proof = world.onOwnerForTest {
                target.setLocation(RailLocationWithFacing(rail.viewAB, train.physicsSnapshotForTest.head.arcLengthInAbMeters + 12.0))
                target.commitMaintenancePlacement()
                org.junit.jupiter.api.Assertions.assertInstanceOf(
                    work.art1st.javarailways.core.api.physics.train.CouplingApproachInspection.Accepted::class.java,
                    world.inspectCouplingModeEntry(train.id, target.id, 5.0)).proof
            }
            val head = proof.approachingFrame.head
            val origin = AtoMissionOrigin.FormationContact("test:contact", head)
            val mission = AtoMission("registered-contact", 1L, origin,
                listOf(AtoMissionLeg(0, AtoMissionPoint.Stop(WayPointRef("contact")),
                    PlannedRoute("contact", 1L, ExpandedRoute(origin.id, "contact",
                        listOf(RouteSegment(RailViewRef(rail.id, head.facing), head.arcLengthInAbMeters,
                            proof.contactHead.arcLengthInAbMeters)))))))
            assertTrue(fixture.ato.submitMission(mission) is AtoMissionSubmissionResult.Accepted)
            fixture.ato.setMovementAuthority(mission.revision, proof.distanceToContactMeters +
                if (mode == "wrong-boundary") 0.1 else 0.0)
            val bodyLength = head.arcLengthInAbMeters - proof.approachingFrame.tail.arcLengthInAbMeters
            val boundary = RouteBoundary(bodyLength + proof.distanceToContactMeters)
            val authority = work.art1st.javarailways.basic.api.route.RouteAdmissionTestFixtures
                .couplingContactAuthority("test:contact", proof, boundary, 0.2)
            world.simpleAtoWorldData.controlRuntime.registerCouplingAuthority(train, authority)
            if (mode != "no-route") {
                val stamp = RailwayStateStamp(fixture.coordinator.worldId, train.physicsSnapshotForTest.physicsEpoch,
                    world.topologyState.revision)
                val route = RouteSnapshot("contact-frozen", 1L, world.topologyState.revision,
                    listOf(RouteSegmentSnapshot(rail.id, head.facing, proof.approachingFrame.tail.arcLengthInAbMeters,
                        proof.contactHead.arcLengthInAbMeters)))
                fixture.ato.bindTrainRestrictionRoute(stamp, FrozenMissionRoute(
                    FrozenRouteSelectionResult.Selected(train.id, stamp, route), bodyLength, 0.0),
                    mission.revision, TrainRestrictionSnapshotProvider { emptyList() })
            }
            if (mode == "stale-target") world.onOwnerForTest {
                target.setLocation(RailLocationWithFacing(rail.viewAB, target.physicsSnapshotForTest.head.arcLengthInAbMeters + 0.5))
                target.commitMaintenancePlacement()
            }
            val before = train.physicsSnapshotForTest
            physics.start()
            physics.stepSimulation(50.0).await()
            if (mode == "valid") {
                assertFalse(fixture.coordinator.isStalled, fixture.coordinator.lastStall.toString())
                assertTrue(train.physicsSnapshotForTest.head.arcLengthInAbMeters > before.head.arcLengthInAbMeters)
                assertTrue(train.physicsSnapshotForTest.speedMetersPerSecond <= 0.2)
                assertTrue(world.simpleAtoWorldData.controlRuntime.incidents.isEmpty())
            } else {
                assertTrue(fixture.coordinator.isStalled)
                assertEquals(before.head, train.physicsSnapshotForTest.head)
                assertEquals(0.0, train.physicsSnapshotForTest.speedMetersPerSecond)
                val message = fixture.coordinator.lastStall?.message.orEmpty()
                assertTrue(message.contains(if (mode == "no-route") "requires a bound restriction route"
                    else "does not match the current mission"), message)
            }
        }
    }

    @Test
    fun `temporary coupling hold processes queued missions and perception without actuation or motion`() {
        PhysicsCoordinator(1, automaticFallback = false).use { physics ->
            val equipment = work.art1st.javarailways.simpleato.control.ImmediateEquipmentFixture()
            val fixture = fixture("coupling-held-ato", physicsCoordinator = physics,
                actuatorFactory = { train -> work.art1st.javarailways.basic.control.HandleTrainActuator(train,
                    equipment.profile, listOf(equipment.car), 9.80665) })
            val runtime = fixture.world.simpleAtoWorldData.controlRuntime
            val first = runtime.acquireCouplingHold(fixture.train)
            val second = runtime.acquireCouplingHold(fixture.train)
            try {
                submitPhysicalMission(fixture, 1L)
                fixture.ato.attachTransferredProtection()
                val before = fixture.train.physicsSnapshotForTest
                physics.start()
                physics.stepSimulation(50.0).await()
                val planned = fixture.ato.publishedState
                assertEquals(1L, planned.currentMission?.revision)
                assertTrue(planned.perception != null)
                assertEquals(before.head, planned.trainFrame.head)
                assertEquals(0.0, planned.trainFrame.speedMetersPerSecond)
                assertNull(fixture.data.trainDynamicsHistory.latest(fixture.train))
                assertTrue(runtime.incidents.isEmpty())
                first.close()
                physics.stepSimulation(50.0).await()
                assertEquals(before.head, fixture.train.physicsSnapshotForTest.head)
                assertTrue(runtime.isMovementHeld(fixture.train))
                assertFalse(fixture.coordinator.isStalled, fixture.coordinator.lastStall.toString())
                second.close()
                repeat(5) { physics.stepSimulation(50.0).await() }
                assertTrue(fixture.train.physicsSnapshotForTest.head.arcLengthInAbMeters > before.head.arcLengthInAbMeters)
                assertTrue(fixture.data.trainDynamicsHistory.latest(fixture.train) != null)
                assertSame(fixture.ato, fixture.train.controllerForOperation())
                assertFalse(fixture.coordinator.isStalled, fixture.coordinator.lastStall.toString())
            } finally { first.close(); second.close() }
        }
    }

    @Test
    fun `replacement routed protection retains applied and pending external limits holds and stop targets`() {
        val fixture = fixture("transferred-external-protection")
        val head = fixture.train.head.location
        val target = object : RailObject {
            override val ref = RailObjectRef("test", "transferred-stop-target")
            override val lifecycleState = RailObjectLifecycleState.ACTIVE
            override val location = RailLocationWithFacing(head.railView, head.arcLength + 20.0)
        }
        fixture.data.railObjects.register(target)
        fixture.ato.setSpeedLimit("retained-limit", 2.0)
        tickAndPublish(fixture.ato, 0.0)
        fixture.ato.setSpeedLimit("retained-limit", 3.0)
        fixture.ato.setOperatingHold("retained-hold")
        fixture.ato.stopAt("retained-stop", target, 1.0)
        val replacement = SimpleATO(fixture.train, fixture.world,
            KinematicTrainActuator(10.0, profile), profile) { 0.0 }
        val before = fixture.train.physicsSnapshotForTest
        fixture.world.onOwnerForTest {
            fixture.ato.transferOperationalProtectionTo(replacement)
            fixture.train.setController(replacement)
            replacement.attachTransferredProtection()
        }
        tickAndPublish(replacement, 0.0)
        val constraints = replacement.runtimeDiagnostics.constraints
        assertTrue(constraints.any { it.contains("retained-limit") && it.contains("maximumSpeedMetersPerSecond=3.0") },
            constraints.toString())
        assertTrue(constraints.any { it.contains("retained-hold") && it.contains("operatingTarget=true") },
            constraints.toString())
        assertTrue(constraints.any { it.contains("retained-stop") && it.contains("remainingDistanceMeters=19.0") },
            constraints.toString())
        assertNull(replacement.currentMission, "only external operational inputs may transfer")
        assertEquals(before.head, fixture.train.physicsSnapshotForTest.head)
        assertEquals(0.0, replacement.lifetimeTravelDistanceMeters)
        assertFalse(fixture.coordinator.isStalled, fixture.coordinator.lastStall.toString())
        replacement.removeSpeedLimit("retained-hold")
        replacement.removeSpeedLimit("retained-stop")
        tickAndPublish(replacement, 0.0)
        assertFalse(replacement.runtimeDiagnostics.constraints.any {
            it.contains("retained-hold") || it.contains("retained-stop") })
        assertTrue(replacement.runtimeDiagnostics.constraints.any { it.contains("retained-limit") })
    }

    @Test
    fun `route end is treated as a stop target`() {
        val fixture = fixture("route-end", railLengthMeters = 30.0)
        authorizeMovement(fixture)

        repeat(600) { tickAndPublish(fixture.ato, 50.0) }

        assertEquals(0.0, fixture.train.physicsSnapshotForTest.speedMetersPerSecond)
        assertEquals(
            fixture.train.head.location.rail.curve.totalArcLength,
            fixture.train.head.location.arcLength,
            0.4
        )
        assertFalse(fixture.coordinator.isStalled)
    }

    @OptIn(work.art1st.javarailways.core.api.util.annotation.AsyncEventApi::class)
    @ParameterizedTest
    @CsvSource("false,false", "false,true", "true,false", "true,true")
    fun `formation mission activates only at its exact physical head before any movement`(reversed: Boolean, stale: Boolean) {
        PhysicsCoordinator(1, automaticFallback = false).use { physics ->
            val fixture = fixture("formation-origin-$reversed-$stale", physicsCoordinator = physics)
            val train = fixture.train
            if (reversed) fixture.world.onOwnerForTest { train.reverse() }
            val anchor = train.physicsSnapshotForTest.head
            val rail = train.head.location.rail
            val origin = AtoMissionOrigin.FormationOutput("cycle-0/split", "first", anchor)
            val start = if (anchor.facing == ViewDirection.AB) anchor.arcLengthInAbMeters
                else rail.curve.totalArcLength - anchor.arcLengthInAbMeters
            val mission = AtoMission("formation-origin", 1, origin,
                listOf(AtoMissionLeg(0, AtoMissionPoint.Stop(WayPointRef("target")),
                    PlannedRoute("selected", 1, ExpandedRoute(origin.id, "target",
                        listOf(RouteSegment(RailViewRef(rail.id, anchor.facing), start, start + 5.0)))))))
            assertNull(fixture.data.wayPoints[origin.id])
            assertTrue(fixture.ato.submitMission(mission) is AtoMissionSubmissionResult.Accepted)
            fixture.ato.setMovementAuthority(mission.revision, 5.0)
            assertNull(fixture.ato.currentMission, "submission is queued, not evidence of activation")
            if (stale) fixture.world.onOwnerForTest { train.moveTrainForward(1.0); train.commit() }
            val before = train.physicsSnapshotForTest.head
            fixture.world.physicsCoordinator.start()
            repeat(2) { fixture.world.physicsCoordinator.stepSimulation(50.0).await() }
            if (stale) {
                assertTrue(fixture.coordinator.isStalled)
                assertTrue(fixture.coordinator.lastStall?.message?.contains("formation Mission origin changed before activation") == true)
                assertNull(fixture.ato.currentMission)
                assertEquals(before, train.physicsSnapshotForTest.head)
                assertEquals(0.0, train.physicsSnapshotForTest.speedMetersPerSecond)
            } else {
                assertFalse(fixture.coordinator.isStalled, fixture.coordinator.lastStall.toString())
                assertSame(mission, fixture.ato.currentMission)
                assertTrue(train.physicsSnapshotForTest.head != before, "the activated mission must drive real Core publication")
                assertEquals(anchor.facing, train.physicsSnapshotForTest.head.facing)
            }
        }
    }

    @ParameterizedTest
    @org.junit.jupiter.params.provider.ValueSource(booleans = [false, true])
    fun `formation retirement clears only consumed mission and preserves later submission`(submitNext: Boolean) {
        val fixture = fixture("retire-formation-$submitNext")
        authorizeMovement(fixture)
        val consumed = checkNotNull(fixture.ato.currentMission)
        fixture.ato.setSpeedLimit("retained-external", 0.7)
        fixture.world.onOwnerForTest {
            org.junit.jupiter.api.Assertions.assertThrows(IllegalStateException::class.java) {
                fixture.ato.retireMissionForFormation()
            }
            fixture.train.setMovementHeld(true)
            org.junit.jupiter.api.Assertions.assertThrows(IllegalStateException::class.java) {
                fixture.ato.retireMissionForFormation()
            }
            fixture.train.setMovementHeld(false)
            val held = fixture.world.restoreFormationMovementHold(fixture.train.id, fixture.train.cars.map { it.id })
                as work.art1st.javarailways.core.api.physics.train.FormationMovementHoldRestoration.Accepted
            fixture.ato.retireMissionForFormation()
            assertSame(consumed, fixture.ato.currentMission, "retirement is queued")
            if (submitNext) {
                val next = AtoMission(consumed.id, 2, consumed.origin, consumed.legs.map { leg ->
                    AtoMissionLeg(leg.index, leg.point, PlannedRoute(leg.plannedRoute.routeId, 2, leg.plannedRoute.expandedRoute))
                })
                assertTrue(fixture.ato.submitMission(next) is AtoMissionSubmissionResult.Accepted)
            }
            assertTrue(fixture.world.releaseFormationMovementHold(held.hold))
        }
        tickAndPublish(fixture.ato, 0.0)
        assertEquals(if (submitNext) 2L else null, fixture.ato.currentMission?.revision)
        assertSame(fixture.ato, fixture.train.controllerForOperation())
        assertTrue(fixture.ato.runtimeDiagnostics.constraints.any { it.contains("retained-external") })
        assertFalse(fixture.coordinator.isStalled, fixture.coordinator.lastStall.toString())
    }

    @Test fun `real equipment releases held brakes and stops at station mark within independent authority`() {
        val dynamics = object : work.art1st.javarailways.basic.api.ato.TrainDynamicsProfile {
            override val maxSpeed = 8.0
            override val powerHandles = listOf("P1", "P2")
            override val brakeHandles = listOf("B1", "B2", "EB")
            override val brakeApplyTime = 0.8
            override val brakeReleaseTime = 1.2
            override val adhesionCoefficient = 0.25
            override val tractionJerk = 1.0
            override val brakeJerk = 1.0
            override fun normalizedPowerScale(handle: String) = when(handle) { "P1" -> 0.5; "P2" -> 1.0; else -> 0.0 }
            override fun normalizedBrakeScale(handle: String) = when(handle) { "B1" -> 0.5; "B2", "EB" -> 1.0; else -> 0.0 }
            override fun resistanceForceAt(speed: Double) = 300.0
        }
        val car = object : work.art1st.javarailways.basic.api.ato.CarDynamicsProfile {
            override val mass = 30_000.0
            override val effectiveMass = 32_000.0
            override val motorAdhesionMassRatio = 1.0
            override val brakeMaxForce = 60_000.0
            override val electricBrakeMaxForce = 20_000.0
            override val brakeAdhesionMassRatio = 1.0
            override fun motorForceAt(speed: Double) = 40_000.0
            override fun resistanceForceAt(speed: Double, defaultResistance: (Double) -> Double) = defaultResistance(speed)
        }
        val safety = AtoSafetyProfile(
            serviceDecelerationMetersPerSecondSquared = work.art1st.javarailways.basic.control.TrainDynamics.flatServiceDeceleration(dynamics, listOf(car), 9.80665),
            reactionTimeSeconds = work.art1st.javarailways.basic.control.HandleTrainActuator.serviceBrakeReactionTimeSeconds(dynamics, listOf(car), 9.80665),
            safetyDistanceMeters = 5.0)
        lateinit var actuator: work.art1st.javarailways.basic.control.HandleTrainActuator
        val fixture = fixture("equipment-station", atoProfile = safety, actuatorFactory = { train ->
            work.art1st.javarailways.basic.control.HandleTrainActuator(train, dynamics, listOf(car), 9.80665).also { made ->
                actuator = made
                repeat(80) { made.step(0.0, work.art1st.javarailways.basic.control.TrainDynamics.commandForHandle(dynamics,
                    work.art1st.javarailways.basic.control.TrainDynamics.strongestServiceBrakeHandle(dynamics)), 0.05) }
            }
        })
        val source = fixture.train.cars.single()
        assertTrue(checkNotNull(fixture.ato.dynamicsDeviceStateFor(source)).pressureKpa > 100.0)
        assertEquals(actuator.dynamicsDeviceStateFor(source), fixture.ato.dynamicsDeviceStateFor(source))
        val rail = fixture.train.head.location.rail
        val origin = fixture.train.head.location.arcLength
        fixture.data.wayPoints.add(WayPoint("equipment-origin", rail.id, origin))
        fixture.data.wayPoints.add(WayPoint("equipment-stop", rail.id, origin + 100.0))
        val accepted = fixture.ato.submitMission(AtoMissionRequest("equipment-mission", 1,
            WayPointRef("equipment-origin"), listOf(AtoMissionPoint.Stop(WayPointRef("equipment-stop"), stationStop = true))))
            as AtoMissionSubmissionResult.Accepted
        assertEquals(100.3, fixture.ato.terminalMovementAuthorityLimitMeters(100.0, true), 1e-12)
        assertEquals(105.0, fixture.ato.terminalMovementAuthorityLimitMeters(100.0, false), 1e-12)
        fixture.ato.setMovementAuthority(accepted.mission.revision, 100.3)
        var peak = 0.0
        val trace = mutableListOf<String>()
        repeat(6000) { tick ->
            tickAndPublish(fixture.ato, 50.0)
            if ((tick < 100 && tick % 10 == 0) || tick % 500 == 0) trace +=
                "tick=$tick speed=${fixture.train.physicsSnapshotForTest.speedMetersPerSecond} handle=${actuator.selectedHandle} head=${fixture.train.head.location.arcLength - origin} " +
                    "device=${actuator.dynamicsDeviceStateFor(source)} demand=${fixture.ato.runtimeDiagnostics.permittedSpeedMetersPerSecond}"
            assertFalse(fixture.coordinator.isStalled, fixture.coordinator.lastStall.toString())
            val progress = fixture.train.head.location.arcLength - origin
            assertTrue(progress <= 100.3 + 1e-6, "actual head crossed independent authority: $progress")
            peak = maxOf(peak, fixture.train.physicsSnapshotForTest.speedMetersPerSecond)
        }
        assertTrue(peak > 1.0, "held-brake departure must not remain neutral: peak=$peak\n${trace.joinToString("\n")}")
        assertEquals(100.0, fixture.train.head.location.arcLength - origin, 0.15)
        assertTrue(fixture.ato.isStopped(fixture.train.physicsSnapshotForTest.speedMetersPerSecond))
    }

    @Test
    fun `world Stall retains real EB travel until planning resumes and leaves queued work untouched`() {
        val fixture = fixture("stall-odometer")
        val origin = fixture.train.physicsSnapshotForTest.head.arcLengthInAbMeters
        authorizeMovement(fixture)
        repeat(40) { tickAndPublish(fixture.ato, 50.0) }
        assertTrue(fixture.train.physicsSnapshotForTest.speedMetersPerSecond > 1.0)
        val mission = fixture.ato.currentMission
        val before = fixture.ato.publishedState
        fixture.coordinator.stall(work.art1st.javarailways.simpleato.api.ato.AtoStallReport(
            fixture.coordinator.worldId, fixture.train.id, 1, "test", "world failure", "test",
            null, null, null, null, emptyMap()))
        fixture.ato.setSpeedLimit("queued-during-stall", 0.0)
        repeat(100) { tickAndPublish(fixture.ato, 50.0) }
        assertEquals(0.0, fixture.train.physicsSnapshotForTest.speedMetersPerSecond)
        assertTrue(fixture.ato.lifetimeTravelDistanceMeters > before.lifetimeTravelDistanceMeters)
        assertEquals(fixture.train.physicsSnapshotForTest.head.arcLengthInAbMeters - origin,
            fixture.ato.lifetimeTravelDistanceMeters, 1e-9)
        assertSame(mission, fixture.ato.currentMission)
        assertFalse(fixture.ato.runtimeDiagnostics.constraints.any { it.contains("queued-during-stall") })
        // Perception/mission planning stays at its last completed planning sample during EB.
        assertSame(before.perception, fixture.ato.publishedState.perception)
        fixture.coordinator.reset()
        tickAndPublish(fixture.ato, 0.0)
        val expectedDistance = fixture.ato.lifetimeTravelDistanceMeters
        assertEquals(expectedDistance, fixture.ato.runtimeDiagnostics.odometerProgressMeters, 1e-9)
        assertTrue(fixture.ato.runtimeDiagnostics.constraints.any { it.contains("queued-during-stall") })
        tickAndPublish(fixture.ato, 0.0)
        assertEquals(expectedDistance, fixture.ato.runtimeDiagnostics.odometerProgressMeters, 1e-9,
            "planning again must not double count EB travel")
        assertFalse(fixture.coordinator.isStalled, fixture.coordinator.lastStall.toString())

        fixture.coordinator.stall(work.art1st.javarailways.simpleato.api.ato.AtoStallReport(
            fixture.coordinator.worldId, fixture.train.id, 2, "test", "second failure", "test",
            null, null, null, null, emptyMap()))
        submitPhysicalMission(fixture, 2L)
        tickAndPublish(fixture.ato, 50.0)
        assertSame(mission, fixture.ato.currentMission, "Stall must not activate a queued mission")
        fixture.coordinator.reset()
        tickAndPublish(fixture.ato, 0.0)
        assertEquals(2L, fixture.ato.currentMission?.revision)
        assertEquals(0.0, fixture.ato.runtimeDiagnostics.odometerProgressMeters, 1e-9,
            "new mission must not inherit old mission's brake travel")
        assertFalse(fixture.coordinator.isStalled, fixture.coordinator.lastStall.toString())
    }

    private fun authorizeMovement(fixture: Fixture) {
        val rail = fixture.train.head.location.rail
        val originArc = fixture.train.head.location.arcLength
        val originId = "${fixture.train.id}-mission-origin"
        val targetId = "${fixture.train.id}-mission-target"
        fixture.data.wayPoints.add(WayPoint(originId, rail.id, originArc))
        fixture.data.wayPoints.add(WayPoint(
            targetId,
            rail.id,
            rail.curve.totalArcLength
        ))
        val accepted = fixture.ato.submitMission(AtoMissionRequest(
            id = "${fixture.train.id}-mission",
            revision = 1L,
            origin = WayPointRef(originId),
            points = listOf(AtoMissionPoint.Stop(WayPointRef(targetId)))
        )) as AtoMissionSubmissionResult.Accepted
        val route = accepted.mission.legs.single().plannedRoute
        fixture.ato.setMovementAuthority(
            accepted.mission.revision,
            fixture.ato.terminalMovementAuthorityLimitMeters(route.expandedRoute.totalLength)
        )
        tickAndPublish(fixture.ato, 0.0)
    }

    private fun fixture(
        id: String,
        railLengthMeters: Double = 500.0,
        configureTrack: (CoreWorld, CoreRail) -> Unit = { _, _ -> },
        physicsCoordinator: PhysicsCoordinator? = null,
        atoProfile: AtoSafetyProfile = profile,
        maximumSpeedMetersPerSecond: Double = 10.0,
        actuatorFactory: ((work.art1st.javarailways.core.physics.train.CoreTrain) -> work.art1st.javarailways.basic.api.ato.TrainActuator)? = null,
        inspectionMaximumLeadTimeSeconds: (String) -> Double = { 0.0 }
    ): Fixture {
        val world = createTestWorld(physicsCoordinator)
        val rail = createStraightRailFromSegments(
            world,
            PrimeCurveGenerator.buildStraight(railLengthMeters, segmentCount = 1, step = 1.0)
        )
        configureTrack(world, rail)
        val train = createTrainWithConfig(id, rail, world, listOf(10.0))
        val coordinator = AtoWorldCoordinator("world-$id", reportSink = {})
        val data = BasicWorldData(safetyInterlock = coordinator.safetyInterlock)
        TestSimpleATOWorldDataRegistry.register(world, data, coordinator)
        val ato = SimpleATO(
            train = train,
            world = world,
            actuator = actuatorFactory?.invoke(train) ?: KinematicTrainActuator(maximumSpeedMetersPerSecond, atoProfile),
            safetyProfile = atoProfile,
            inspectionMaximumLeadTimeSeconds = inspectionMaximumLeadTimeSeconds
        )
        train.setControllerForTest(ato)
        return Fixture(world, train, ato, coordinator, data)
    }

    private fun tickAndPublish(ato: SimpleATO, deltaMillis: Double) {
        AsyncTickTestSupport.run { ato.tick(deltaMillis) }
        ato.commitControllerForTest()
    }

    private fun straightCurve(from: Vector3d, to: Vector3d): PrimeCurve {
        val tangent = Vector3d(to).sub(from).normalize()
        val normal = Vector3d(0.0, 1.0, 0.0)
        val length = from.distance(to)
        return PrimeCurve.fromPoints(listOf(
            Curve.RawPoint(Vector3d(from), Vector3d(tangent), Vector3d(normal), 0.0, Curve.SegmentType.LINE_START),
            Curve.RawPoint(Vector3d(to), Vector3d(tangent), Vector3d(normal), length, Curve.SegmentType.LINE_END)
        ))
    }

    private data class Fixture(
        val world: work.art1st.javarailways.core.physics.CoreWorld,
        val train: work.art1st.javarailways.core.physics.train.CoreTrain,
        val ato: SimpleATO,
        val coordinator: AtoWorldCoordinator,
        val data: BasicWorldData
    )
}
