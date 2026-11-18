package example.signaladdon;

import java.util.function.Consumer;
import java.util.function.LongConsumer;
import work.art1st.javarailways.core.api.event.TrainPostTickEvent;
import work.art1st.javarailways.core.api.event.TrainPreTickEvent;
import work.art1st.javarailways.core.api.event.processor.EventListener;
import work.art1st.javarailways.core.api.event.processor.EventRegistration;
import work.art1st.javarailways.core.api.event.processor.HandlesEvent;
import work.art1st.javarailways.core.api.event.processor.PhysicsRailEventBus;
import work.art1st.javarailways.core.api.physics.train.TrainFrameSnapshot;

/** Compiles a Java add-on that observes a train's physics work and reads its computed frame. */
final class TrainPhysicsTickApiConsumer implements EventListener {
    private final LongConsumer onEpochStarting;
    private final Consumer<TrainFrameSnapshot> onTrainComputed;

    private TrainPhysicsTickApiConsumer(
            LongConsumer onEpochStarting, Consumer<TrainFrameSnapshot> onTrainComputed) {
        this.onEpochStarting = onEpochStarting;
        this.onTrainComputed = onTrainComputed;
    }

    static EventRegistration observe(LongConsumer onEpochStarting, Consumer<TrainFrameSnapshot> onTrainComputed) {
        return PhysicsRailEventBus.INSTANCE.register(new TrainPhysicsTickApiConsumer(onEpochStarting, onTrainComputed));
    }

    @HandlesEvent
    public void beforeTrainTick(TrainPreTickEvent event) {
        onEpochStarting.accept(event.getEpoch());
    }

    @HandlesEvent
    public void afterTrainTick(TrainPostTickEvent event) {
        onTrainComputed.accept(event.getFrame());
    }
}
