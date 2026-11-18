package work.art1st.javarailways.core.physics

import work.art1st.javarailways.core.api.physics.exception.PhysicsException
import work.art1st.javarailways.core.api.physics.rail.RailInterval
import work.art1st.javarailways.core.api.physics.rail.RailPositionSnapshot
import work.art1st.javarailways.core.api.physics.rail.ViewDirection
import work.art1st.javarailways.core.physics.train.CoreTrain

/** Core owns safe maintenance publication, while callers own selection and cross-train policy. */
internal class CorePhysicsMaintenance(
    private val issuingWorld: CoreWorld,
    parent: CorePhysicsMaintenance?
) {
    private class Transaction {
        val snapshots = linkedMapOf<CoreTrain, CoreTrain.PlacementSnapshot>()
        var failure: Throwable? = null
        var publicationStarted = false
    }

    private val transaction: Transaction = parent?.transaction ?: Transaction()
    private val outermost = parent == null

    private fun ensureActive() {
        issuingWorld.physicsCoordinator.ensurePhysicsStalled("Train teleport")
        transaction.failure?.let { throw IllegalStateException("Physics maintenance scope has failed", it) }
    }

    fun canTeleport(train: CoreTrain, target: RailPositionSnapshot): Boolean {
        ensureActive()
        return try {
            preparePlacement(train, target)
            true
        } catch (_: IllegalArgumentException) {
            false
        }
    }

    fun occupiedIntervalsAt(train: CoreTrain, target: RailPositionSnapshot): List<RailInterval> {
        ensureActive()
        return preparePlacement(train, target).geometry.placementIntervals
    }

    private fun preparePlacement(train: CoreTrain, target: RailPositionSnapshot): CoreTrain.PreparedTeleportGeometry {
        require(issuingWorld.getTrain(train.id) === train) {
            "Teleport requires an exact registered train in this world"
        }
        val rail = requireNotNull(issuingWorld.getRail(target.railId)) { "Teleport rail is missing: ${target.railId}" }
        return try {
            val ab = rail.viewAB.getRailLocationAt(target.arcLengthInAbMeters)
            train.prepareTeleportGeometry(if (target.facing == ViewDirection.AB) ab else ab.reversed)
        } catch (failure: PhysicsException) {
            throw IllegalArgumentException(
                "Train ${train.id} cannot fit at the requested position: ${failure.javaClass.simpleName}", failure
            )
        } catch (failure: IllegalArgumentException) {
            if (failure.message != null) throw failure
            throw IllegalArgumentException("Invalid teleport position", failure)
        } catch (failure: IllegalStateException) {
            throw IllegalArgumentException(failure.message ?: "Disconnected teleport placement", failure)
        }
    }

    fun teleport(train: CoreTrain, target: RailPositionSnapshot) {
        try {
            ensureActive()
            // The world owner serializes topology and turnout edits with this solve and installation.
            val prepared = preparePlacement(train, target)
            transaction.snapshots.putIfAbsent(train, prepared.source)
            train.applyPreparedTeleport(prepared)
        } catch (failure: Throwable) {
            fail(failure)
            throw failure
        }
    }

    fun finish() {
        ensureActive()
        if (outermost && transaction.snapshots.isNotEmpty()) {
            issuingWorld.publishMaintenanceChanges(transaction.snapshots.keys) {
                transaction.publicationStarted = true
            }
        }
    }

    fun fail(failure: Throwable) {
        if (transaction.failure != null || transaction.publicationStarted) return
        transaction.failure = failure
        var restorationFailed = false
        transaction.snapshots.entries.toList().asReversed().forEach { (train, snapshot) ->
            try {
                train.restorePlacementSnapshot(snapshot)
            } catch (restoreFailure: Throwable) {
                restorationFailed = true
                if (restoreFailure !== failure) failure.addSuppressed(restoreFailure)
            }
        }
        transaction.snapshots.clear()
        if (restorationFailed) {
            issuingWorld.physicsCoordinator.stall("Failed to restore physics maintenance placement", failure)
        }
    }
}
