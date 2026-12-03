package work.art1st.javarailways.bukkit.api.passenger

import org.bukkit.entity.Player
import work.art1st.javarailways.core.api.physics.train.CarFrameSnapshot

/** Passenger membership in the player's current world. Call on the player's entity owner. */
fun interface RailwayPassengerService {
    /** Published carriage occupied in a fixed seat or on a managed walking platform, if any. */
    fun aboard(player: Player): CarFrameSnapshot?
}
