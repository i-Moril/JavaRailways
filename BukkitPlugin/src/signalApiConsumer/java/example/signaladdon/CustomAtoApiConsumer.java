package example.signaladdon;

import java.util.List;
import work.art1st.javarailways.basic.api.ato.ControlDemand;
import work.art1st.javarailways.basic.api.ato.TrainActuator;
import work.art1st.javarailways.core.api.physics.World;
import work.art1st.javarailways.core.api.physics.train.Train;
import work.art1st.javarailways.simpleato.api.ato.AbstractATO;
import work.art1st.javarailways.simpleato.api.ato.AtoSafetyProfile;
import work.art1st.javarailways.simpleato.api.ato.AtoWorldCoordinator;
import work.art1st.javarailways.simpleato.api.ato.MotionReferenceConstraint;
import work.art1st.javarailways.simpleato.api.ato.TrainControlFrame;
import work.art1st.javarailways.simpleato.api.atp.AtpTarget;

/** Compilation fixture for a Java ATO that supplies its own complete control frame. */
final class CustomAtoApiConsumer extends AbstractATO {
    private final String unavailableReason;

    CustomAtoApiConsumer(
        Train train,
        World world,
        TrainActuator actuator,
        AtoSafetyProfile safetyProfile,
        AtoWorldCoordinator coordinator,
        String unavailableReason
    ) {
        super(train, world, actuator, safetyProfile, coordinator);
        this.unavailableReason = unavailableReason;
    }

    @Override
    protected ControlDemand plan(double deltaTimeSeconds) {
        return new ControlDemand(8.0, null);
    }

    @Override
    protected TrainControlFrame motionControlFrame(ControlDemand demand) {
        return new TrainControlFrame(
            List.of(new MotionReferenceConstraint("example/reference", 30.0, 5.0)),
            List.of(new AtpTarget("example/protection", 40.0, 0.0)),
            -0.01,
            unavailableReason
        );
    }
}
