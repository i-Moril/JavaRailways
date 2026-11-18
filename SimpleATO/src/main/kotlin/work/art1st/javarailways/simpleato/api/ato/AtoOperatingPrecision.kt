package work.art1st.javarailways.simpleato.api.ato

import work.art1st.javarailways.core.api.physics.train.Train
import work.art1st.javarailways.simpleato.simpleAtoWorldDataOrNull

/** Whether the ordinary driving strategy can track its operating targets. */
enum class OperatingPrecisionStatus {
    TRACKING,
    TARGET_UNREACHABLE,
    MODEL_UNAVAILABLE
}

/**
 * Operating precision of this exact train's latest automatic control decision.
 * Read after a completed physics step. Returns null if there is no decision for this train.
 */
fun Train.latestAtoOperatingPrecisionStatus(): OperatingPrecisionStatus? =
    world.simpleAtoWorldDataOrNull?.controlRuntime?.latestDecision(this)?.precisionStatus
