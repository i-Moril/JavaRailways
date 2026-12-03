package work.art1st.javarailways.core.physics.tick

import work.art1st.javarailways.core.api.physics.train.TrainFrameSnapshot

/** First-party physics processor for immutable candidate train frames before world publication. */
interface PublishedTrainFrameProcessor {
    /** Called concurrently for distinct trains; one train is processed at most once per epoch. */
    fun process(frame: TrainFrameSnapshot)

    /** Called once on the physics coordinator after every train has been processed. */
    fun completeEpoch(liveTrainIds: Set<String>, physicsEpoch: Long)
}
