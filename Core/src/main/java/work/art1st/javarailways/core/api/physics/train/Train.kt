package work.art1st.javarailways.core.api.physics.train

import org.jetbrains.annotations.ApiStatus
import work.art1st.javarailways.core.api.control.TrainController
import work.art1st.javarailways.core.api.physics.WorldElement
import work.art1st.javarailways.core.api.physics.rail.RailInterval
import work.art1st.javarailways.core.api.physics.rail.RailLocation
import work.art1st.javarailways.core.api.util.Destroyable
import work.art1st.javarailways.core.api.util.annotation.MainThread
import work.art1st.javarailways.core.api.util.plugin.Extendable
import work.art1st.javarailways.core.api.util.tick.Synchronizable
import java.util.concurrent.Future

/**
 * Ordered set of rigid cars moving along connected rails.
 *
 * Position and speed are published physics state. A platform renderer may commit the corresponding
 * visible entities later on its main thread.
 */
interface Train : WorldElement, Destroyable, Synchronizable, Extendable<TrainExtension> {
    /** Stable runtime and persistence identity. */
    val id: String

    /** World-unique, player-assigned name used by timetable selectors. */
    val name: String

    /** Cars in stable consist and persistence order. Reversing the train does not reorder this list. */
    val cars: List<Car>

    /** Physical fixed-unit partition captured with the same immutable published frame. */
    val composition: TrainComposition
        get() = requireNotNull(publishedFrame) { "Train composition requires a published frame" }.composition

    /** Whether the operating direction is opposite to the stable [cars] order. */
    val isReversed: Boolean

    /** Cars from the current operating head to tail, derived without introducing mutable state. */
    val operatingCars: List<Car>
        get() = if (isReversed) cars.asReversed() else cars

    /** Published speed in metres per second; non-negative. */
    val speed: Double

    /**
     * Current live controller binding, or null when none is installed. This constant-time identity
     * read does not capture a physics frame or authorize access to the controller's mutable state.
     * Core publishes the reference through its existing volatile binding; it can change after a
     * read. Callers making a queued handoff must recheck the expected source identity on the world's
     * simulation owner, inside the same between-frames operation as their other handoff decisions.
     */
    val controller: TrainController?

    /**
     * Synchronously installs, replaces or removes this train's controller in the world's existing
     * between-frames simulation-owner scope. External callers must arrange that scope through
     * their owner scheduler before invoking this method; it neither enqueues work nor waits for
     * an in-flight physics epoch. No new physics epoch or persistent state is created.
     *
     * Setting the exact current reference, including null, is a no-op before all scope, train
     * lifecycle and controller-ownership checks, even outside the between-frames scope. A changed
     * reference first checks that scope, then that the world still holds this exact train instance,
     * then that the new controller belongs to this exact train. Registration is replaced before
     * the binding reference; validation failures leave the previous binding and registration intact.
     *
     * This operation does not compare a caller's previously captured controller, reset device
     * histories or coordinate other modules' state. The caller retains those handoff responsibilities
     * and performs any source-identity check inside its existing serialized owner operation.
     *
     * @param value controller whose [TrainController.train] is this exact train, or null to uninstall.
     * @throws IllegalStateException for a changed binding outside the required owner scope, a retired
     * train, or an inconsistent existing coordinator registration.
     * @throws IllegalArgumentException if a changed, non-null controller belongs to another train.
     */
    fun setController(value: TrainController?)

    /** Whether physics has marked the train as derailed. */
    val isDerailed: Boolean

    /** First immutable reason that caused derailment, when available. */
    val derailReason: String?

    /** Number of cars. */
    val length: Int

    /** Published location at the current head end. */
    val headLocation: RailLocation

    /** Published location at the current tail end. */
    val tailLocation: RailLocation

    /** Direction-independent conservative placement at the latest published epoch end, not its swept envelope. */
    val occupiedRailIntervals: List<RailInterval>

    /**
     * This exact train's immutable record in its world's latest complete physics publication.
     * Returns null when that publication does not include this train or the implementation
     * does not publish frames. Capture the world frame once for a consistent multi-train query.
     */
    val publishedFrame: TrainFrameSnapshot? get() = null

    /** Move along the selected rail path by [deltaS] metres. Called by the owning physics worker. */
    fun moveTrainForward(deltaS: Double)

    /**
     * Synchronously swap the operating head and tail on the simulation owner, with physics
     * excluded. May wait for the current complete physics frame. Core publishes coherent train,
     * occupancy and world observations before notifying direction listeners. Does not advance
     * the physics epoch or change controller commands; controllers use their queued reverse API.
     */
    @MainThread
    fun reverse()

    /**
     * Schedule a split before [carId] in stable [cars] order, retaining this train's prefix.
     *
     * Non-blocking submission to the world's serialized main-thread structural queue. The returned
     * future yields the new suffix train after both results are fully published. Unknown/ambiguous
     * IDs, an empty prefix, conflicting world identity, rejected decisions and preparation failures
     * complete it exceptionally without changing the original structure. Plugins receive a
     * [work.art1st.javarailways.core.api.event.TrainSplitEvent] before preparation and a
     * [work.art1st.javarailways.core.api.event.TrainSplitSuccessEvent] only after success.
     * Never wait for this future on the thread that must drain the structural queue.
     * This supported API is experimental: signatures and semantics may change without source or
     * binary compatibility guarantees, including for Java callers.
     */
    @ApiStatus.Experimental
    fun splitBefore(carId: String, newId: String): Future<Train>

    /** Enter a derailed state with a diagnostic [reason]. */
    @MainThread
    fun derail(reason: String)
}
