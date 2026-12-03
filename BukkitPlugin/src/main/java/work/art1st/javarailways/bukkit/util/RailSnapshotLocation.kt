package work.art1st.javarailways.bukkit.util

import work.art1st.javarailways.core.api.physics.World
import work.art1st.javarailways.core.api.physics.rail.RailLocation
import work.art1st.javarailways.core.api.physics.rail.RailPositionSnapshot
import work.art1st.javarailways.core.api.physics.rail.ViewDirection

/** Projects a captured rail position against its world's current geometry on the simulation owner. */
internal fun RailPositionSnapshot.locationIn(world: World): RailLocation? {
    val rail = world.getRail(railId) ?: return null
    val directedArc = when (facing) {
        ViewDirection.AB -> arcLengthInAbMeters
        ViewDirection.BA -> rail.curve.totalArcLength - arcLengthInAbMeters
    }
    return rail.getView(facing).getRailLocationAt(directedArc)
}
