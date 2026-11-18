package work.art1st.javarailways.core.api.physics.train

import org.jetbrains.annotations.ApiStatus
import work.art1st.javarailways.core.api.control.TrainController
import work.art1st.javarailways.core.api.physics.World
import work.art1st.javarailways.core.api.physics.WorldElement
import work.art1st.javarailways.core.api.physics.rail.RailInterval
import work.art1st.javarailways.core.api.physics.rail.RailPositionSnapshot
import work.art1st.javarailways.core.api.util.Destroyable
import work.art1st.javarailways.core.api.util.annotation.MainThread
import work.art1st.javarailways.core.api.util.plugin.Extendable
import work.art1st.javarailways.core.api.util.tick.Synchronizable
import java.util.concurrent.Future

/**
 * Ordered set of rigid cars moving along connected rails.
 *
 * Read position, speed, and occupancy together from [physicsSnapshot]. A platform renderer may
 * commit the corresponding visible entities later on its main thread.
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
        get() = requireNotNull(physicsSnapshot) { "Train composition requires a published frame" }.composition

    /** Whether the operating direction is opposite to the stable [cars] order. */
    val isReversed: Boolean

    /** Cars from the current operating head to tail, derived without introducing mutable state. */
    val operatingCars: List<Car>
        get() = if (isReversed) cars.asReversed() else cars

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

    /**
     * This exact train's immutable record in its world's latest complete physics publication.
     * Returns null when that publication does not include this train or the implementation
     * does not publish frames. Capture the world frame once for a consistent multi-train query.
     */
    val physicsSnapshot: TrainFrameSnapshot? get() = null

    /**
     * Checks whether the complete train fits with its head at [target] along the selected rail path.
     * Returns false if placement is impossible. Overlap with other trains is the caller's policy.
     * Requires an active [World.withPhysicsStalled] scope for this train's world on its owner thread.
     * Returns false if this train is no longer registered or already has a pending placement.
     * This query changes no state and never waits for a physics step.
     *
     * @throws IllegalStateException outside the required scope or in a failed transaction.
     */
    fun canTeleport(target: RailPositionSnapshot): Boolean

    /**
     * Returns the immutable rail intervals the complete train would occupy with its head at [target],
     * following the currently selected path. This is a read-only calculation in the same scope
     * as [canTeleport]. A failed query leaves the maintenance transaction usable.
     *
     * @throws IllegalArgumentException if the train cannot be placed at [target].
     * @throws IllegalStateException outside the required scope or in a failed transaction.
     */
    fun occupiedIntervalsAt(target: RailPositionSnapshot): List<RailInterval>

    /**
     * Places the complete train with its head at [target], following the currently selected path.
     * The placement uses forward consist order, keeps each car's installed orientation, clears
     * physical motion and derailment, and retains controller commands. No movement traversal is created.
     * Requires the caller's [World.withPhysicsStalled] scope, whose outermost successful exit
     * publishes the change. A failure invalidates unpublished teleports in the same transaction.
     * Each train can be placed once per transaction.
     *
     * @throws IllegalArgumentException if the train cannot be placed at [target].
     * @throws IllegalStateException outside the required scope or in a failed transaction.
     */
    fun teleport(target: RailPositionSnapshot)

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
