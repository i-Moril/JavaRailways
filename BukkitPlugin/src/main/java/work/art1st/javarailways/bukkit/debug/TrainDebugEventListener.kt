package work.art1st.javarailways.bukkit.debug

import work.art1st.javarailways.core.api.physics.WorldExecutionMode
import work.art1st.javarailways.bukkit.extension.bukkitWorldDataOrNull
import work.art1st.javarailways.core.api.event.DerailEvent
import work.art1st.javarailways.core.api.event.processor.EventListener
import work.art1st.javarailways.core.api.event.processor.HandlesEvent
/** Adds one-shot event rows to the train debug CSV for failures that happen between ticks. */
class TrainDebugEventListener : EventListener {
    @HandlesEvent
    fun onDerail(event: DerailEvent) {
        if (event.world.executionMode == WorldExecutionMode.SIMULATION) return
        if (!TrainDebugLog.enabled) return
        val train = event.train
        val frame = train.frame ?: return
        val carIdentityHashes = train.carsForOperation().associate { it.id to it.hashCode() }
        TrainDebugLog.logPhysicsSnapshot(
            "derail", train.world, train.world.bukkitWorldDataOrNull?.worldId, frame,
            train.controllerForOperation()?.javaClass?.simpleName.orEmpty(), event.msg
        ) { carIdentityHashes[it.carId] }
    }
}
