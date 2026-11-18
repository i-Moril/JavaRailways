package work.art1st.javarailways.bukkit.util

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import work.art1st.javarailways.core.api.physics.rail.RailPositionSnapshot
import work.art1st.javarailways.core.api.physics.rail.ViewDirection
import work.art1st.javarailways.core.physics.rail.curve.PrimeCurveGenerator
import work.art1st.javarailways.core.physics.train.TestWorldFixture
import work.art1st.javarailways.core.physics.train.createStraightRailFromSegments

class RailSnapshotLocationTest {
    @Test
    fun `projection recovers facing relative arc and position for BA head`() {
        TestWorldFixture.create().use { fixture ->
            val world = fixture.world
            val rail = createStraightRailFromSegments(world, PrimeCurveGenerator.buildStraight(100.0, segmentCount = 1, step = 1.0))
            val facing = ViewDirection.BA
            val original = rail.getView(facing).getRailLocationAt(20.0)
            val snapshot = RailPositionSnapshot.capture(original, facing)
            val projected = checkNotNull(snapshot.locationIn(world))

            assertEquals(80.0, snapshot.arcLengthInAbMeters, 1e-9)
            assertEquals(20.0, projected.arcLengthIn(facing), 1e-9)
            assertEquals(0.0, original.position.distance(projected.position), 1e-9)
        }
    }
}
