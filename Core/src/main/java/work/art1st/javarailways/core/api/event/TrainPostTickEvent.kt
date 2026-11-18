package work.art1st.javarailways.core.api.event

import work.art1st.javarailways.core.api.physics.train.Train
import work.art1st.javarailways.core.api.physics.train.TrainFrameSnapshot
import work.art1st.javarailways.core.api.util.annotation.AsyncEventApi

/**
 * Synchronous notification on the same worker as [TrainPreTickEvent] after computing this train's
 * result and before the world commits it. Listeners on different workers can observe results
 * concurrently under the physics-worker access rules. [Train.physicsSnapshot] still reads the
 * last committed world snapshot. Movement remains under the train controller's authority.
 *
 * On normal commit [PostTickEvent] contains a world frame with this same [frame] instance.
 * A later failure can leave a delivered train result outside the published world snapshot.
 *
 * @property train train whose result was computed
 * @property epoch physics epoch being computed
 * @property deltaMillis actual physics delta in milliseconds, after wall-clock clamping
 * @property frame immutable result including [TrainFrameSnapshot.headTraversal] and [TrainFrameSnapshot.tailTraversal]
 */
@AsyncEventApi
class TrainPostTickEvent(
    override val train: Train,
    val epoch: Long,
    val deltaMillis: Double,
    val frame: TrainFrameSnapshot
) : PhysicsTrainEvent
