package work.art1st.javarailways.core.api.physics.train

import work.art1st.javarailways.core.api.physics.WorldElement
import work.art1st.javarailways.core.api.render.RenderableExtension
import work.art1st.javarailways.core.api.util.plugin.Extendable

/** A car's stable identity and geometry. Moving state belongs to a complete [frame]. */
interface Car : WorldElement, Extendable<RenderableExtension<Car>> {
    /** Persisted identity. A car ID alone does not identify a car across the world. */
    val id: String
    val length: Double
    val floorHeight: Double
    val bogieAOffset: Double
    val bogieBOffset: Double

    /** Latest published state of this car, or null before attachment or after retirement. */
    val frame: CarFrameSnapshot?

    /** Live bogies for owner-scoped rail traversal and equipment operations. Use the frame for poses. */
    fun bogiesForOperation(): List<Bogie>

    /** Current seats for owner-scoped passenger operations. */
    fun seatsForOperation(): List<Seat>

    /** Owner-scoped control input; captures the operating-direction grade at the control sample. */
    fun gradeForControl(): Double

    /** Current train handle for actions. The association may change following structural transfer. */
    fun trainForOperation(): Train?
}
