package work.art1st.javarailways.bukkit.render.model

import org.bukkit.entity.Entity
import org.bukkit.entity.Interaction
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.entity.EntityDismountEvent
import org.bukkit.plugin.EventExecutor
import org.bukkit.plugin.Plugin
import org.bukkit.plugin.RegisteredListener
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import work.art1st.javarailways.bukkit.util.PlatformDispatcher
import work.art1st.javarailways.core.api.physics.train.Car
import work.art1st.javarailways.core.api.physics.train.Train
import java.lang.reflect.Proxy
import java.util.UUID

class SeatDismountTest {
    @Test
    fun `cancelled dismount is ignored and accepted dismount aligns and schedules cleanup at monitor`() {
        val listener = SeatModel.SeatInteractionListener
        val annotation = listener.javaClass.getMethod("onPlayerDismountSeat", EntityDismountEvent::class.java).getAnnotation(EventHandler::class.java)
        assertEquals(EventPriority.MONITOR, annotation.priority)
        assertTrue(annotation.ignoreCancelled)
        var alignments = 0
        var scheduled = 0
        var vacated = 0
        val train = proxy<Train> { null }
        val ownerCar = proxy<Car> { if (it == "trainForOperation") train else null }
        val vacatedHandler: (Player, Train) -> Unit = { _, actual -> assertSame(train, actual); vacated++ }
        listener.addDriverSeatVacatedHandler(vacatedHandler)
        val carrierId = UUID.randomUUID()
        val carrier = proxy<Entity> { if (it == "getUniqueId") carrierId else null }
        val playerId = UUID.randomUUID()
        val player = proxy<Player> { if (it == "getUniqueId") playerId else null }
        val binding = SeatModel.SeatBinding(proxy<Interaction> { null }, carrier, ownerCar, true, null,
            { carrier }, {}, { alignments++ })
        val dispatcher = proxy<PlatformDispatcher> {
            if (it == "runForEntityLater") scheduled++
            null
        }
        listener.bindCarrier(binding, carrier)
        try {
            val registered = RegisteredListener(listener, EventExecutor { _, event ->
                listener.handleDismount(event as EntityDismountEvent, dispatcher)
            }, annotation.priority, proxy<Plugin> { null }, annotation.ignoreCancelled)
            val event = EntityDismountEvent(player, carrier)
            event.isCancelled = true
            registered.callEvent(event)
            assertEquals(0, alignments)
            assertEquals(0, scheduled)
            assertEquals(0, vacated)
            event.isCancelled = false
            registered.callEvent(event)
            assertEquals(1, alignments)
            assertEquals(1, scheduled)
            assertEquals(1, vacated)
        } finally {
            listener.unbindCarrier(carrier)
            val handlers = listener.javaClass.getDeclaredField("driverSeatVacatedHandlers").apply { isAccessible = true }
            @Suppress("UNCHECKED_CAST")
            (handlers.get(listener) as MutableCollection<(Player, Train) -> Unit>).remove(vacatedHandler)
        }
    }

    @Test
    fun `occupied seat includes passenger and driver seats and ends on dismount`() {
        val playerId = UUID.randomUUID()
        val carrierId = UUID.randomUUID()
        lateinit var carrier: Entity
        var mounted = true
        val player = proxy<Player> {
            when (it) {
                "getUniqueId" -> playerId
                "getVehicle" -> if (mounted) carrier else null
                else -> null
            }
        }
        carrier = proxy<Entity> {
            when (it) {
                "getUniqueId" -> carrierId
                "getPassengers" -> if (mounted) listOf(player) else emptyList<Player>()
                else -> null
            }
        }
        val train = proxy<Train> { null }
        val car = proxy<Car> { if (it == "trainForOperation") train else null }
        val seats = SeatModel.SeatInteractionListener
        for (driver in listOf(false, true)) {
            val binding = SeatModel.SeatBinding(proxy<Interaction> { null }, carrier, car, driver, null,
                { carrier }, {}, {})
            mounted = true
            seats.bindCarrier(binding, carrier)
            try {
                assertSame(car, seats.occupiedSeat(player)?.ownerCar)
                assertSame(if (driver) train else null, seats.drivingTrainFor(player))
                mounted = false
                assertNull(seats.occupiedSeat(player))
            } finally {
                seats.unbindCarrier(carrier)
            }
        }
    }

    private inline fun <reified T> proxy(crossinline call: (String) -> Any?): T =
        Proxy.newProxyInstance(T::class.java.classLoader, arrayOf(T::class.java)) { _, method, _ -> call(method.name) } as T
}
