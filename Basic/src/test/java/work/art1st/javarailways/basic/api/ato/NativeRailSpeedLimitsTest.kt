package work.art1st.javarailways.basic.api.ato

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import work.art1st.javarailways.basic.rail.RailInfrastructureMetadata
import work.art1st.javarailways.basic.rail.SpeedLimitEntry
import work.art1st.javarailways.basic.rail.SpeedLimitMetadata
import work.art1st.javarailways.basic.rail.SpeedLimitType
import work.art1st.javarailways.basic.rail.infrastructureMetadata
import work.art1st.javarailways.basic.testing.TestBasicWorldDataRegistry
import work.art1st.javarailways.core.physics.rail.curve.PrimeCurveGenerator
import work.art1st.javarailways.core.physics.train.TestWorldFixture
import work.art1st.javarailways.core.physics.train.createStraightRailFromSegments

class NativeRailSpeedLimitsTest {
    @Test
    fun `native rail query samples effective metadata and leaves earlier scalar detached`() {
        TestWorldFixture.create().use { fixture ->
            val world = fixture.world
            TestBasicWorldDataRegistry.getOrCreate(world)
            try {
                val rail = createStraightRailFromSegments(world,
                    PrimeCurveGenerator.buildStraight(100.0, segmentCount = 1))
                assertNull(nativeRailSpeedLimit(rail))
                rail.infrastructureMetadata = RailInfrastructureMetadata(speedLimits = SpeedLimitMetadata(listOf(
                    SpeedLimitEntry(9.0, SpeedLimitType.SUBGRADE), SpeedLimitEntry(4.0, SpeedLimitType.CURVE))))
                val captured = nativeRailSpeedLimit(rail)
                assertEquals(4.0, captured)

                rail.infrastructureMetadata = RailInfrastructureMetadata(speedLimits = SpeedLimitMetadata(listOf(
                    SpeedLimitEntry(9.0, SpeedLimitType.SUBGRADE))))
                assertEquals(9.0, nativeRailSpeedLimit(rail))
                rail.infrastructureMetadata = RailInfrastructureMetadata()
                assertNull(nativeRailSpeedLimit(rail))
                assertEquals(4.0, captured)
            } finally {
                TestBasicWorldDataRegistry.unregister(world)
            }
        }
    }

}
