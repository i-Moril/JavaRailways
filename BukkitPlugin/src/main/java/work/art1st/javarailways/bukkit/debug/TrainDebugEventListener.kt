package work.art1st.javarailways.bukkit.debug

import work.art1st.javarailways.core.api.physics.WorldExecutionMode
import work.art1st.javarailways.bukkit.extension.bukkitWorldDataOrNull
import work.art1st.javarailways.core.api.event.DerailEvent
import work.art1st.javarailways.core.api.event.processor.EventListener
import work.art1st.javarailways.core.api.event.processor.HandlesEvent
import work.art1st.javarailways.core.physics.train.CoreTrain
/** Adds one-shot event rows to the train debug CSV for failures that happen between ticks. */
class TrainDebugEventListener : EventListener {
    @HandlesEvent
    fun onDerail(event: DerailEvent) {
        if (event.world.executionMode == WorldExecutionMode.SIMULATION) return
        if (!TrainDebugLog.enabled) return
        val train = event.train
        val coreTrain = train as? CoreTrain
        val bukkitWorld = train.world.bukkitWorldDataOrNull?.worldId
        val frame = train.frame ?: return
        val head = train.headForOperation()
        frame.cars.forEachIndexed { index, car ->
            val a = car.bogies.getOrNull(0)
            val b = car.bogies.getOrNull(1)
            TrainDebugLog.logRow(listOf(
                System.currentTimeMillis(), "derail", bukkitWorld, train.id, index, car.carId,
                frame.speedMetersPerSecond, frame.derailed, coreTrain?.controllerForOperation()?.javaClass?.simpleName ?: "",
                frame.head.railId,
                coreTrain?.head?.location?.arcLength,
                head.position.x(), head.position.y(), head.position.z(),
                car.state.positionX, car.state.positionY, car.state.positionZ,
                car.state.directionX, car.state.directionY, car.state.directionZ,
                car.state.normalX, car.state.normalY, car.state.normalZ,
                a?.positionX, a?.positionY, a?.positionZ,
                b?.positionX, b?.positionY, b?.positionZ,
                a?.directionX, a?.directionY, a?.directionZ,
                b?.directionX, b?.directionY, b?.directionZ,
                null, null, null, null, null, null, null,
                event.msg
            ))
        }
    }
}
