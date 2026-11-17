package work.art1st.javarailways.decorations.wire

import org.bukkit.World
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.world.WorldLoadEvent
import org.bukkit.event.world.WorldUnloadEvent

internal class WireWorldLifecycleListener(private val runtime: WireWorldRuntime) : Listener {
    fun installAlreadyLoaded(world: World) {
        runtime.install(world.uid, world, world.name)
    }

    @EventHandler(priority = EventPriority.MONITOR)
    fun onWorldLoad(event: WorldLoadEvent) { installAlreadyLoaded(event.world) }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun onWorldUnload(event: WorldUnloadEvent) { runtime.remove(event.world.uid, event.world) }
}
