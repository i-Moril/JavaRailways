package work.art1st.javarailways.simpleato.api.ato

import work.art1st.javarailways.simpleato.api.atp.AtpTarget

/**
 * Operating speed target at a signed distance from the current physical train head.
 * Distance is in metres, positive ahead of the head. A target speed of zero is a stop at that point.
 */
data class MotionReferenceConstraint(
    val id: String,
    val distanceMeters: Double,
    val targetSpeedMetersPerSecond: Double
) {
    init {
        require(id.isNotEmpty() && distanceMeters.isFinite())
        require(targetSpeedMetersPerSecond.isFinite() && targetSpeedMetersPerSecond >= 0.0)
    }
}

/**
 * Complete controller-supplied input to the operating strategy and ATP for one control decision.
 *
 * Both target lists use signed metres from the current physical head. Supply lists whose contents
 * remain stable after returning from [AbstractATO.motionControlFrame].
 *
 * @property referenceTargets Operating speed and stopping targets.
 * @property protectionTargets Hard speed and stopping boundaries checked by ATP.
 * @property mostAdverseGrade Worst gradient known to the controller as the signed sine of the
 *   track slope angle, positive uphill in the direction of travel.
 *   ATP also takes account of the current gradient under the train.
 * @property unavailableReason Reason to treat the control input as unavailable, or null if available.
 */
data class TrainControlFrame(
    val referenceTargets: List<MotionReferenceConstraint>,
    val protectionTargets: List<AtpTarget>,
    val mostAdverseGrade: Double,
    val unavailableReason: String? = null
)
