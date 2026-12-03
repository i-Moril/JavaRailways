package work.art1st.javarailways.bukkit.behavior

import work.art1st.javarailways.bukkit.config.model.TrainActionConfig
import work.art1st.javarailways.core.api.physics.train.Car
import work.art1st.javarailways.core.physics.train.CoreCar
import work.art1st.javarailways.core.physics.train.CoreTrain
import work.art1st.javarailways.core.api.physics.train.CarFrameSnapshot
import work.art1st.javarailways.core.api.physics.train.TrainFrameSnapshot

/** Operating end relative to one exact car's installed orientation. */
internal fun TrainFrameSnapshot.behaviorRelativeTail(car: CarFrameSnapshot, controlTail: Boolean): Boolean =
    controlTail xor (car.operatingReversed xor reversed)

/** Sample the installed direction when an owner accepts an action, including unpublished placement changes. */
internal fun Car.tailForBehaviorAction(controlTail: Boolean? = null): Boolean {
    val car = this as CoreCar
    if (controlTail == null) return car.isReversed
    val train = requireNotNull(car.trainForOperation()) as CoreTrain
    return controlTail xor (car.isReversed xor train.isReversed)
}

internal fun carBehaviorActions(
    yaml: Map<String, TrainActionConfig>,
    scripted: List<TrainBehaviorActionDefinition>
): List<TrainBehaviorActionDefinition> =
    (yaml.values.map { value ->
        TrainBehaviorActionDefinition(value.name, value.displayName, value.executable, value.requiresControl)
    }.associateBy { it.name } + scripted.associateBy { it.name }).values.toList()
