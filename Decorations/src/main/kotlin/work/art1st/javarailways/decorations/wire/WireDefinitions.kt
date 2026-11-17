package work.art1st.javarailways.decorations.wire

import java.util.UUID

/** Free world coordinates in metres, independent of poles, rails and generated display parts. */
data class WirePoint(val x: Double, val y: Double, val z: Double) {
    init {
        require(x.isFinite() && y.isFinite() && z.isFinite()) { "Wire point coordinates must be finite" }
    }
}

data class WireSpanDefinition(val id: String, val script: String, val start: WirePoint, val end: WirePoint) {
    init {
        require(id.isNotBlank()) { "Wire span ID must not be blank" }
        require(script.isNotBlank()) { "Wire script ID must not be blank" }
    }
}

/** Yaw is the rotation about world +Y in degrees. */
data class WirePoleDefinition(val id: String, val model: String, val position: WirePoint, val yawDegrees: Double) {
    init {
        require(id.isNotBlank()) { "Wire pole ID must not be blank" }
        require(model.isNotBlank()) { "Wire pole model ID must not be blank" }
        require(yawDegrees.isFinite()) { "Wire pole yaw must be finite" }
    }
}

/** Author definitions only. Lists are copied before crossing worker/lifecycle boundaries. */
@ConsistentCopyVisibility
data class WireWorldDefinition private constructor(
    val worldId: UUID,
    val spans: List<WireSpanDefinition>,
    val poles: List<WirePoleDefinition>
) {
    constructor(worldId: UUID, spans: Collection<WireSpanDefinition>, poles: Collection<WirePoleDefinition>) : this(
        worldId, java.util.List.copyOf(spans), java.util.List.copyOf(poles)
    )

    init {
        require(spans.map { it.id }.distinct().size == spans.size) { "Duplicate wire span ID" }
        require(poles.map { it.id }.distinct().size == poles.size) { "Duplicate wire pole ID" }
    }
}
