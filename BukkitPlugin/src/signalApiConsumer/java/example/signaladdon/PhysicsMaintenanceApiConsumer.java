package example.signaladdon;

import java.util.List;
import work.art1st.javarailways.core.api.physics.World;
import work.art1st.javarailways.core.api.physics.rail.RailInterval;
import work.art1st.javarailways.core.api.physics.rail.RailPositionSnapshot;
import work.art1st.javarailways.core.api.physics.train.Train;

/** Compiles a Java add-on that checks geometry and teleports within a caller-managed physics stall. */
final class PhysicsMaintenanceApiConsumer {
    static boolean canTeleport(World world, Train train, RailPositionSnapshot target) {
        return world.withPhysicsStalled(() -> train.canTeleport(target));
    }

    static List<RailInterval> teleport(World world, Train train, RailPositionSnapshot target) {
        return world.withPhysicsStalled(() -> {
            List<RailInterval> occupied = train.occupiedIntervalsAt(target);
            train.teleport(target);
            return occupied;
        });
    }
}
