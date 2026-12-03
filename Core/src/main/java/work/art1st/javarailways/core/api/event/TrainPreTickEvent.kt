package work.art1st.javarailways.core.api.event

import work.art1st.javarailways.core.api.physics.train.Train
import work.art1st.javarailways.core.api.util.annotation.AsyncEventApi

/**
 * Synchronous notification on the worker before this train's work for an epoch. Also delivered
 * for frozen and uncontrolled trains. Listeners on different workers can run concurrently.
 * [Train.physicsSnapshot] reads the latest committed world snapshot. Listeners observe the train
 * under the physics-worker access rules and must return before this train's work can begin.
 * Movement remains under the train controller's authority.
 *
 * @property train train assigned to this worker for the epoch
 * @property epoch physics epoch being computed
 * @property deltaMillis actual physics delta in milliseconds, after wall-clock clamping
 */
@AsyncEventApi
class TrainPreTickEvent(
    override val train: Train,
    val epoch: Long,
    val deltaMillis: Double
) : PhysicsTrainEvent
