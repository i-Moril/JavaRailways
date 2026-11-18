package work.art1st.javarailways.simpleato.control

import work.art1st.javarailways.simpleato.api.ato.AtoSafetyProfile
import work.art1st.javarailways.basic.api.ato.GradeAwareBrakingEnvelope
import work.art1st.javarailways.simpleato.api.constraint.AtoConstraint
import work.art1st.javarailways.simpleato.api.constraint.ConstraintOwner

/** Owner-scoped constraint storage. Each [replace] is atomic. */
internal class ConstraintManager {
    private val lock = Any()
    private val constraints = LinkedHashMap<ConstraintOwner, List<AtoConstraint>>()

    fun replace(owner: ConstraintOwner, values: Collection<AtoConstraint>) {
        val copy = values.toList()
        require(copy.map { it.key }.toSet().size == copy.size) {
            "duplicate constraint key for owner $owner"
        }
        synchronized(lock) {
            if (copy.isEmpty()) constraints.remove(owner) else constraints[owner] = copy
        }
    }

    fun remove(owner: ConstraintOwner) {
        synchronized(lock) { constraints.remove(owner) }
    }

    fun permittedSpeedMetersPerSecond(
        currentSpeedMetersPerSecond: Double,
        maximumSpeedMetersPerSecond: Double,
        profile: AtoSafetyProfile,
        brakingEnvelope: GradeAwareBrakingEnvelope? = null
    ): Double {
        require(currentSpeedMetersPerSecond >= 0.0 && currentSpeedMetersPerSecond.isFinite())
        require(maximumSpeedMetersPerSecond > 0.0 && maximumSpeedMetersPerSecond.isFinite())
        return synchronized(lock) {
            var limit = maximumSpeedMetersPerSecond
            constraints.values.forEach { ownerConstraints ->
                ownerConstraints.forEach { constraint ->
                    limit = minOf(
                        limit,
                        constraint.permittedSpeedMetersPerSecond(
                            currentSpeedMetersPerSecond,
                            profile,
                            brakingEnvelope
                        )
                    )
                }
            }
            limit
        }
    }

    fun snapshot(): Map<ConstraintOwner, List<AtoConstraint>> = synchronized(lock) {
        constraints.mapValues { (_, values) -> values.toList() }
    }

}
