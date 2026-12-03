package work.art1st.javarailways.simpleato.api.ato

import work.art1st.javarailways.basic.api.ato.CarDynamicsProfile
import work.art1st.javarailways.basic.api.ato.TrainDynamicsProfile
import work.art1st.javarailways.basic.api.ato.ControlDemand
import work.art1st.javarailways.basic.api.ato.TrainActuator
import work.art1st.javarailways.basic.api.ato.TrainConfigurationController
import work.art1st.javarailways.basic.api.ato.VehicleControlCommand
import work.art1st.javarailways.simpleato.control.RailwayControlRuntime
import work.art1st.javarailways.simpleato.api.atp.AtpTarget
import work.art1st.javarailways.simpleato.simpleAtoWorldDataOrNull
import work.art1st.javarailways.basic.api.ato.snapshot.PerceptionSnapshot
import work.art1st.javarailways.basic.api.ato.snapshot.RouteSnapshot
import work.art1st.javarailways.core.api.control.TrainController
import work.art1st.javarailways.core.api.control.ControllerConsistState
import work.art1st.javarailways.core.api.control.PreparedControllerStateUpdate
import work.art1st.javarailways.core.api.physics.train.Car
import work.art1st.javarailways.basic.api.ato.ConfigurationDynamicsActuator
import work.art1st.javarailways.basic.api.ato.ConsistDynamicsActuator
import work.art1st.javarailways.basic.api.ato.DynamicsProfileSource
import work.art1st.javarailways.core.api.physics.World
import work.art1st.javarailways.core.api.physics.train.Train
import work.art1st.javarailways.core.api.physics.train.TrainFrameSnapshot
import work.art1st.javarailways.simpleato.api.constraint.AtoConstraint
import work.art1st.javarailways.simpleato.api.constraint.ConstraintOwner

/** Fixed ATO Tick boundary: plan and move, brake for a world Stall, or freeze a local failure. */
abstract class AbstractATO(
    train: Train,
    world: World,
    protected val actuator: TrainActuator,
    safetyProfile: AtoSafetyProfile,
    protected val atoCoordinator: AtoWorldCoordinator
) : TrainController(train), TrainConfigurationController {
    private val consistSafety = ControllerConsistState(safetyProfile)
    private val unboundControlRuntime by lazy { RailwayControlRuntime(atoCoordinator.worldId) }
    @get:JvmSynthetic
    internal val railwayControlRuntime: RailwayControlRuntime
        get() = world.simpleAtoWorldDataOrNull?.controlRuntime ?: unboundControlRuntime
    protected val safetyProfile: AtoSafetyProfile get() = consistSafety.value

    /**
     * Prepare intrinsic actuator bindings and derived braking limits while physics is excluded.
     * All lookups/derivation may fail here without changing controller state. Core later installs
     * both reference updates before physics resumes; this is not a cross-thread multi-cell snapshot.
     * Preserve non-braking safety overrides and actuator history. Actuators without intrinsic
     * consist dynamics have no such bindings or limits to replace and return no updates.
     */
    override fun prepareConsistChange(cars: List<Car>, counterpart: TrainController?): List<PreparedControllerStateUpdate> {
        val dynamics = actuator as? ConsistDynamicsActuator ?: return emptyList()
        val prepared = dynamics.prepareDynamicsChange(cars, counterpart as? DynamicsProfileSource)
        val safety = safetyProfile.copy(
            serviceDecelerationMetersPerSecondSquared = prepared.serviceDecelerationMetersPerSecondSquared,
            reactionTimeSeconds = prepared.reactionTimeSeconds
        )
        return prepared.updates + consistSafety.prepare(safety)
    }
    /**
     * Prepares actuator configuration and derived safety limits on the simulation owner with
     * physics excluded. Uses the optional Basic configuration capability; preparation does not
     * install state or replace the controller, device history, mission or non-braking overrides.
     * Core installs the returned ordered updates only after the complete operation succeeds.
     * @param trainProfile stable replacement train parameters in SI units.
     * @param carProfiles stable replacement parameters in the current exact-car order.
     * @return uninstalled actuator updates followed by the controller's safety-profile update.
     * @throws IllegalStateException if the actuator does not support configuration replacement.
     * @throws IllegalArgumentException if configuration preparation or safety validation rejects.
     */
    final override fun prepareConfigurationChange(
        trainProfile: TrainDynamicsProfile,
        carProfiles: List<CarDynamicsProfile>
    ): List<PreparedControllerStateUpdate> {
        val dynamics = actuator as? ConfigurationDynamicsActuator
            ?: error("ATO actuator does not support configuration replacement")
        val prepared = dynamics.prepareConfigurationChange(trainProfile, carProfiles)
        val safety = safetyProfile.copy(
            serviceDecelerationMetersPerSecondSquared = prepared.serviceDecelerationMetersPerSecondSquared,
            reactionTimeSeconds = prepared.reactionTimeSeconds
        )
        return prepared.updates + consistSafety.prepare(safety)
    }

    protected data class PublishedAtoState(
        val trainFrame: TrainFrameSnapshot,
        val lifetimeTravelDistanceMeters: Double,
        val controllerState: Any?
    )

    private data class AtoPublication(
        val lastCommitted: PublishedAtoState,
        val prepared: PublishedAtoState? = null
    ) {
        fun visibleAt(committedEpoch: Long?): PublishedAtoState =
            prepared?.takeIf { committedEpoch != null && it.trainFrame.physicsEpoch <= committedEpoch } ?: lastCommitted
    }

    val world: World = world

    protected var lastTravelDistanceMeters: Double = 0.0
        private set

    protected var latestRouteSnapshot: RouteSnapshot? = null
    protected var latestPerceptionSnapshot: PerceptionSnapshot? = null

    private var activeLifetimeTravelDistanceMeters: Double = 0.0
    private var atoTick: Long = 0L
    private var localFailureStall: AtoStallReport? = null

    /** Physical frame at this controller's creation; released with its owning controller. */
    val initialTrainFrame: TrainFrameSnapshot =
        requireNotNull(train.frame) { "ATO requires a published frame for ${train.id}" }

    @Volatile
    private var publication = AtoPublication(
        lastCommitted = PublishedAtoState(initialTrainFrame, 0.0, null)
    )

    val currentTrainFrame: TrainFrameSnapshot
        get() = publishedAtoState().trainFrame

    val lifetimeTravelDistanceMeters: Double
        get() = publishedAtoState().lifetimeTravelDistanceMeters

    protected val activeLifetimeTravelDistance: Double
        get() = activeLifetimeTravelDistanceMeters

    init {
        railwayControlRuntime.prepare(train, actuator.controlCapabilities(train.controllerForOperation()?.speed ?: 0.0))
    }

    final override fun tick(deltaT: Double) {
        atoTick++
        val deltaTimeSeconds = deltaT * 0.001
        if (!atoCoordinator.isStalled) {
            localFailureStall = null
            try {
                if (tickWhileRunning(deltaTimeSeconds)) return
            } catch (failure: Exception) {
                stallLocally(failure)
                freeze()
                return
            }
        }

        // Emergency dynamics must reach Core's worker-failure path if they fail. Converting an
        // unsafe braking result into a successful frozen epoch would conceal that failure.
        if (localFailureStall != null && localFailureStall === atoCoordinator.lastStall) {
            freeze()
        } else {
            localFailureStall = null
            if (deltaTimeSeconds <= 0.0) return
            if (railwayControlRuntime.isMovementHeld(train)) freeze()
            else actuateAndMove(VehicleControlCommand.EMERGENCY_BRAKE, deltaTimeSeconds)
        }
    }

    /** Returns false when a world Stall interrupts ordinary control before actuation. */
    private fun tickWhileRunning(deltaTimeSeconds: Double): Boolean {
        processPendingCommands()
        if (atoCoordinator.isStalled) return false
        val demand = plan(deltaTimeSeconds)
        if (atoCoordinator.isStalled) return false
        validateBeforeMovement()
        if (atoCoordinator.isStalled) return false
        if (deltaTimeSeconds <= 0.0) return true
        if (railwayControlRuntime.isMovementHeld(train)) {
            freeze()
            return true
        }
        val command = railwayControlRuntime.automatic(train, actuator.controlState(activeSpeed),
            actuator.controlCapabilities(activeSpeed), motionControlFrame(demand), deltaTimeSeconds, controlMissionRevision())
        if (atoCoordinator.isStalled) return false
        actuateAndMove(command, deltaTimeSeconds)
        return true
    }

    private fun actuateAndMove(command: VehicleControlCommand, deltaTimeSeconds: Double) {
        val step = actuator.step(activeSpeed, command, deltaTimeSeconds)
        val distance = constrainMovementDistance(step.distanceMeters)
        check(distance.isFinite() && distance >= 0.0 && distance <= step.distanceMeters) {
            "controller movement boundary may only shorten the actuator step"
        }
        speed = step.speedMetersPerSecond
        moveControlledTrain(distance, step.speedMetersPerSecond)
        lastTravelDistanceMeters = distance
        activeLifetimeTravelDistanceMeters += distance
    }

    private fun stallLocally(failure: Exception) {
        atoCoordinator.stall(createStallReport(failure))
        // The winning report identifies this incident even if another controller failed first.
        // A reset followed by a new Stall must not keep this controller frozen for an old fault.
        localFailureStall = atoCoordinator.lastStall
    }

    /** Publish mission/inspection readiness without advancing actuator history or physical motion. */
    final override fun prepareWhileFormationHeld(deltaT: Double) {
        atoTick++
        speed = 0.0
        // The last movement belongs to the pre-publication formation, never the new mission.
        lastTravelDistanceMeters = 0.0
        if (atoCoordinator.isStalled) return
        localFailureStall = null
        try {
            processPendingCommands()
            if (atoCoordinator.isStalled) return
            plan(deltaT * 0.001)
            if (atoCoordinator.isStalled) return
            validateBeforeMovement()
        } catch (failure: Exception) {
            stallLocally(failure)
        } finally {
            speed = 0.0
            lastTravelDistanceMeters = 0.0
        }
    }

    protected open fun processPendingCommands() = Unit

    protected abstract fun plan(deltaTimeSeconds: Double): ControlDemand

    /**
     * Supply the complete control input for this step. The default maps [demand] to a speed
     * reference and uses a separate vehicle maximum speed target for ATP. An override can replace
     * both target lists, the gradient and the unavailable reason by returning its own frame.
     */
    protected open fun motionControlFrame(demand: ControlDemand): TrainControlFrame = TrainControlFrame(
        listOf(MotionReferenceConstraint("planner/demand", 0.0, demand.targetSpeedMetersPerSecond)),
        listOf(AtpTarget("vehicle/maximum", 0.0, actuator.maximumSpeedMetersPerSecond)),
        actuator.controlCapabilities(activeSpeed).worstCurrentGrade)

    protected open fun controlMissionRevision(): Long? = null

    /** Refresh a routed manual transfer using current geometry, without integrating motion. */
    @JvmSynthetic
    internal fun refreshTransferredProtection(deltaSeconds: Double): TrainControlFrame {
        // Use the installed manual controller's speed at this control boundary, including its
        // initial buffer state before the first manually controlled physics step commits.
        speed = train.controllerForOperation()?.speed ?: 0.0
        lastTravelDistanceMeters = 0.0
        processPendingCommands()
        val demand = plan(deltaSeconds)
        validateBeforeMovement()
        return motionControlFrame(demand)
    }

    protected open fun validateBeforeMovement() = Unit

    /** Exact host physical boundary; ordinary movement retains the complete actuator result. */
    protected open fun constrainMovementDistance(requestedDistanceMeters: Double): Double = requestedDistanceMeters

    protected open fun constraintSnapshot(): Map<ConstraintOwner, List<AtoConstraint>> = emptyMap()

    private fun freeze() {
        actuator.freeze()
        speed = 0.0
        moveControlledTrain(0.0, 0.0)
        lastTravelDistanceMeters = 0.0
    }

    final override fun preparePhysicsStepPublication(frame: TrainFrameSnapshot) {
        publication = AtoPublication(
            lastCommitted = publishedAtoState(),
            prepared = PublishedAtoState(
                trainFrame = frame,
                lifetimeTravelDistanceMeters = activeLifetimeTravelDistanceMeters,
                controllerState = captureControllerStateForPublication(frame)
            )
        )
    }

    /**
     * Capture an immutable controller result on the physics worker. [frame] is this step's
     * candidate physical frame. The result becomes visible when the world publishes the step.
     */
    protected open fun captureControllerStateForPublication(frame: TrainFrameSnapshot): Any? = null

    protected fun publishedAtoState(): PublishedAtoState {
        // The worker writes the pair before Core can commit its world epoch. Take the pair first,
        // so a reader can select a matching immutable result even while the next step starts.
        val captured = publication
        return captured.visibleAt(world.latestWorldFrame()?.physicsEpoch)
    }

    private fun createStallReport(failure: Exception): AtoStallReport = AtoStallReport(
        worldId = atoCoordinator.worldId,
        trainId = train.id,
        tick = atoTick,
        errorType = failure::class.qualifiedName ?: failure::class.java.name,
        message = failure.message,
        stackTrace = failure.stackTraceToString(),
        initialTrain = initialTrainFrame,
        currentTrain = train.frame,
        route = latestRouteSnapshot,
        perception = latestPerceptionSnapshot,
        constraints = constraintSnapshot()
    )

}
