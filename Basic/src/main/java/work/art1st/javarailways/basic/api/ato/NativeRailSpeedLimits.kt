package work.art1st.javarailways.basic.api.ato

import work.art1st.javarailways.basic.rail.infrastructureMetadata
import work.art1st.javarailways.core.api.physics.rail.Rail

/**
 * Reads this rail's current effective native cap (minimum CURVE/SUBGRADE), in m/s; null means no
 * finite native limit. Reads the existing world-local metadata once, without geometric
 * recalculation, mutation or caching. The returned scalar is detached from later metadata changes.
 *
 * Call synchronously in the rail world's allowed simulation/physics context. The caller owns
 * rail/world lifecycle and sampling order; no frame/epoch currentness is inferred or checked.
 * Metadata lookup is O(1), plus the existing per-type minimum calculation; access failures propagate
 * unchanged. No object registration, resource grant or persistence change is involved.
 *
 * @param rail existing live Core API rail supplying its own world's metadata.
 * @return effective cap in m/s, or null when native limits are absent.
 */
fun nativeRailSpeedLimit(rail: Rail): Double? =
    rail.infrastructureMetadata.speedLimits.effectiveLimitMetersPerSecond()
