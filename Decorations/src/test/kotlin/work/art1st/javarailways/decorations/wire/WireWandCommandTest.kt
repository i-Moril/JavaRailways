package work.art1st.javarailways.decorations.wire

import io.papermc.paper.threadedregions.scheduler.EntityScheduler
import net.kyori.adventure.text.Component
import net.minecraft.core.RegistryAccess
import net.minecraft.core.registries.BuiltInRegistries
import org.bukkit.Bukkit
import org.bukkit.FluidCollisionMode
import org.bukkit.Location
import org.bukkit.Material
import org.bukkit.NamespacedKey
import org.bukkit.Server
import org.bukkit.World
import org.bukkit.block.Block
import org.bukkit.block.BlockFace
import org.bukkit.command.Command
import org.bukkit.command.CommandSender
import org.bukkit.craftbukkit.CraftRegistry
import org.bukkit.craftbukkit.inventory.CraftItemFactory
import org.bukkit.craftbukkit.util.CraftMagicNumbers
import org.bukkit.entity.Player
import org.bukkit.event.Event
import org.bukkit.event.block.Action
import org.bukkit.event.block.BlockBreakEvent
import org.bukkit.event.player.PlayerChangedWorldEvent
import org.bukkit.event.player.PlayerInteractEvent
import org.bukkit.event.player.PlayerQuitEvent
import org.bukkit.inventory.EquipmentSlot
import org.bukkit.inventory.ItemStack
import org.bukkit.inventory.PlayerInventory
import org.bukkit.persistence.PersistentDataType
import org.bukkit.plugin.Plugin
import org.bukkit.util.RayTraceResult
import org.bukkit.util.Vector
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import work.art1st.javarailways.decorations.api.display.DisplayStyleService
import work.art1st.javarailways.decorations.display.DecorationsCommand
import work.art1st.javarailways.decorations.display.DisplayDistanceCommand
import work.art1st.javarailways.decorations.display.DisplayDistanceSettings
import work.art1st.javarailways.decorations.display.DisplayStyleCommand
import java.lang.reflect.Proxy
import java.util.UUID
import java.util.concurrent.CancellationException
import java.util.concurrent.CompletableFuture
import java.util.concurrent.CompletionException
import java.util.function.Consumer
import java.util.logging.Level
import java.util.logging.LogRecord
import java.util.logging.Logger
import kotlin.math.sqrt

class WireWandCommandTest {
    @Test fun `root command grants a genuinely PDC marked tool only on the player owner and completes tabs`() = withPaper {
        val f = Fixture()
        val root = DecorationsCommand(
            DisplayDistanceCommand(f.plugin, DisplayDistanceSettings()) {},
            DisplayStyleCommand(f.plugin, proxy<DisplayStyleService> { _, _ -> error("Wand does not access display styles") }),
            f.wand,
        )
        assertEquals(listOf("wand"), root.onTabComplete(f.player, command, "decorations", arrayOf("wa")))
        assertEquals(listOf("wire"), root.onTabComplete(f.player, command, "decorations", arrayOf("wand", "wi")))
        root.onCommand(f.player, command, "decorations", arrayOf("wand", "wire"))
        assertNull(f.tool)
        assertTrue(f.messages.isEmpty())
        f.drain()
        assertEquals(Material.BLAZE_ROD, f.tool!!.type)
        assertEquals(1.toByte(), f.tool!!.itemMeta.persistentDataContainer.get(
            NamespacedKey(f.plugin, "wire_wand"), PersistentDataType.BYTE))
        assertTrue(f.messages.last().contains("左键"))

        f.allowed = false
        f.grant()
        assertTrue(f.messages.last().contains("没有权限"))
        assertEquals(1, f.inventoryWrites)
        f.allowed = true
        f.full = true
        f.grant()
        assertTrue(f.messages.last().contains("背包已满"))
        assertEquals(2, f.inventoryWrites)
    }

    @Test fun `left block ray and right packet position preserve surface coordinates and pending creation cannot submit twice`() = withPaper {
        val f = Fixture().apply { grant() }
        val a = WirePoint(0.25, 65.75, 0.0)
        val b = WirePoint(0.75, 65.25, 0.0)
        val first = f.click(Action.LEFT_CLICK_BLOCK, a)
        f.click(Action.RIGHT_CLICK_BLOCK, b, packetPoint = null)
        assertTrue(f.requests.isEmpty())
        assertEquals(1, f.rayCalls) // A missing right packet position must not become a new view ray.
        val second = f.click(Action.RIGHT_CLICK_BLOCK, b, setHit = false)
        assertEquals(Event.Result.DENY, first.useInteractedBlock())
        assertEquals(Event.Result.DENY, second.useItemInHand())
        assertEquals(1, f.rayCalls)
        val request = f.requests.single()
        assertEquals(a, request.start)
        assertEquals(b, request.end)
        assertSame(f.world, request.identity)
        assertEquals(f.worldId, request.worldId)
        f.click(Action.RIGHT_CLICK_BLOCK, b)
        assertEquals(1, f.requests.size)
        assertTrue(f.messages.last().contains("正在创建"))
        val messageCount = f.messages.size
        request.future.complete(WireSpanDefinition("created", "default", a, b))
        assertEquals(messageCount, f.messages.size) // completion has only queued owner work
        f.drain()
        assertTrue(f.messages.last().contains("已创建并保存：created"))
        f.click(Action.RIGHT_CLICK_BLOCK, b)
        assertTrue(f.messages.last().contains("先左键"))
    }

    @Test fun `failed creation keeps the first point and a late failure cannot clear a newer first point`() = withPaper {
        val f = Fixture().apply { grant() }
        val a = WirePoint(0.2, 65.2, 0.0)
        val b = WirePoint(0.8, 65.8, 0.0)
        val c = WirePoint(0.4, 65.6, 0.0)
        f.click(Action.LEFT_CLICK_BLOCK, a)
        f.click(Action.RIGHT_CLICK_BLOCK, a)
        assertTrue(f.requests.isEmpty())
        assertTrue(f.messages.last().contains("必须不同"))
        f.click(Action.RIGHT_CLICK_BLOCK, b)
        val failure = IllegalStateException("disk failure\nat internal.Trace(source.kt:1)")
        f.requests[0].future.completeExceptionally(failure)
        f.drain()
        assertEquals("接触网创建失败，请重新右键选择终点重试。", f.messages.last())
        assertTrue(f.messages.none { it.contains("disk failure") || it.contains("internal.Trace") || it.contains('\n') })
        val record = f.logs.single()
        assertEquals(Level.WARNING, record.level)
        assertSame(failure, record.thrown)
        assertTrue(record.message.contains(f.worldId.toString()))
        assertTrue(record.message.contains(a.toString()))
        assertTrue(record.message.contains(b.toString()))
        f.click(Action.RIGHT_CLICK_BLOCK, c)
        assertEquals(a, f.requests[1].start)
        f.click(Action.LEFT_CLICK_BLOCK, b)
        val messages = f.messages.size
        val staleFailure = IllegalStateException("stale generation failed\nprivate details")
        f.requests[1].future.completeExceptionally(staleFailure)
        f.drain()
        assertEquals(messages, f.messages.size)
        assertEquals(2, f.logs.size)
        assertSame(staleFailure, f.logs.last().thrown)
        f.click(Action.RIGHT_CLICK_BLOCK, c)
        assertEquals(b, f.requests[2].start)
    }

    @Test fun `retired operations still log original failures while unload cancellation is quiet`() = withPaper {
        val a = WirePoint(0.2, 65.2, 0.0)
        val b = WirePoint(0.8, 65.8, 0.0)
        val retirements: List<(Fixture) -> Unit> = listOf(
            { f -> f.onOwner { f.wand.onQuit(PlayerQuitEvent(f.player, null as Component?, PlayerQuitEvent.QuitReason.DISCONNECTED)) } },
            { f -> f.wand.close() },
        )
        for (retire in retirements) {
            val f = Fixture().apply { grant() }
            f.click(Action.LEFT_CLICK_BLOCK, a)
            f.click(Action.RIGHT_CLICK_BLOCK, b)
            retire(f)
            val messages = f.messages.size
            val failure = CompletionException(IllegalStateException("guest failed\ninternal trace"))
            f.requests.single().future.completeExceptionally(failure)
            assertSame(failure, f.logs.single().thrown)
            f.drain()
            assertEquals(messages, f.messages.size)
        }
        val f = Fixture().apply { grant() }
        f.click(Action.LEFT_CLICK_BLOCK, a)
        f.click(Action.RIGHT_CLICK_BLOCK, b)
        f.wand.close()
        f.requests.single().future.completeExceptionally(CompletionException(CancellationException("Wire world was retired")))
        f.drain()
        assertTrue(f.logs.isEmpty())
    }

    @Test fun `synchronous creation failure logs once and preserves the start for retry`() = withPaper {
        val f = Fixture().apply { grant() }
        val a = WirePoint(0.2, 65.2, 0.0)
        val b = WirePoint(0.8, 65.8, 0.0)
        f.click(Action.LEFT_CLICK_BLOCK, a)
        val failure = IllegalStateException("immediate failure\ninternal details")
        f.immediateFailure = failure
        f.click(Action.RIGHT_CLICK_BLOCK, b)
        assertSame(failure, f.logs.single().thrown)
        assertEquals("接触网创建失败，请重新右键选择终点重试。", f.messages.last())
        f.immediateFailure = null
        f.click(Action.RIGHT_CLICK_BLOCK, b)
        assertEquals(a, f.requests.single().start)
    }

    @Test fun `unmarked offhand and permission denied interactions cannot create and tool prevents block breaking`() = withPaper {
        val f = Fixture().apply { grant() }
        val point = WirePoint(0.3, 65.3, 0.0)
        val marked = f.tool
        val normal = ItemStack(Material.BLAZE_ROD)
        assertEquals(Event.Result.ALLOW, f.click(Action.LEFT_CLICK_BLOCK, point, normal).useInteractedBlock())
        assertEquals(Event.Result.ALLOW, f.click(Action.LEFT_CLICK_BLOCK, point, f.tool, EquipmentSlot.OFF_HAND).useInteractedBlock())
        assertEquals(0, f.rayCalls)
        f.allowed = false
        f.click(Action.LEFT_CLICK_BLOCK, point)
        assertEquals(0, f.rayCalls)
        f.allowed = true
        f.click(Action.RIGHT_CLICK_BLOCK, point)
        assertTrue(f.requests.isEmpty())
        val breakEvent = BlockBreakEvent(f.block, f.player)
        f.onOwner { f.wand.onBlockBreak(breakEvent) }
        assertTrue(breakEvent.isCancelled)
        f.tool = normal
        val ordinaryBreak = BlockBreakEvent(f.block, f.player)
        f.onOwner { f.wand.onBlockBreak(ordinaryBreak) }
        assertFalse(ordinaryBreak.isCancelled)
        f.hit = null
        f.click(Action.LEFT_CLICK_BLOCK, point, marked, setHit = false)
        assertTrue(f.messages.last().contains("未能取得"))
        assertTrue(f.requests.isEmpty())
    }

    @Test fun `quit world change same UUID world replacement and disable retire selections and completion messages`() = withPaper {
        val a = WirePoint(0.2, 65.2, 0.0)
        val b = WirePoint(0.8, 65.8, 0.0)
        fun verifyRetirement(retire: (Fixture) -> Unit) {
            val f = Fixture().apply { grant() }
            f.click(Action.LEFT_CLICK_BLOCK, a)
            f.click(Action.RIGHT_CLICK_BLOCK, b)
            retire(f)
            val messages = f.messages.size
            f.requests.single().future.complete(WireSpanDefinition("retired", "default", a, b))
            f.drain()
            assertEquals(messages, f.messages.size)
        }
        verifyRetirement { f -> f.onOwner { f.wand.onQuit(PlayerQuitEvent(f.player, null as Component?, PlayerQuitEvent.QuitReason.DISCONNECTED)) } }
        verifyRetirement { f ->
            val previous = f.world
            f.world = f.worldProxy()
            f.onOwner { f.wand.onWorldChange(PlayerChangedWorldEvent(f.player, previous)) }
        }
        verifyRetirement { f -> f.world = f.worldProxy() } // exact World identity gate, UUID unchanged
        verifyRetirement { f -> f.wand.close() }

        val f = Fixture().apply { grant() }
        f.click(Action.LEFT_CLICK_BLOCK, a)
        f.onOwner { f.wand.onQuit(PlayerQuitEvent(f.player, null as Component?, PlayerQuitEvent.QuitReason.DISCONNECTED)) }
        f.click(Action.RIGHT_CLICK_BLOCK, b)
        assertTrue(f.requests.isEmpty())
    }

    private class Fixture {
        val worldId = UUID.randomUUID()
        private val playerId = UUID.randomUUID()
        var owner = false
        var allowed = true
        var full = false
        var tool: ItemStack? = null
        var hit: WirePoint? = null
        var world: World = worldProxy()
        val messages = mutableListOf<String>()
        val requests = mutableListOf<Request>()
        val logs = mutableListOf<LogRecord>()
        var immediateFailure: Throwable? = null
        private val logger = object : Logger("wire-wand-test", null) {
            override fun log(record: LogRecord) { logs.add(record) }
        }
        var inventoryWrites = 0
        var rayCalls = 0
        private val tasks = ArrayDeque<Consumer<Any?>>()
        val plugin = proxy<Plugin> { name, _ -> when (name) {
            "isEnabled" -> true
            "getName" -> "Decorations"
            "namespace" -> "decorations"
            "getLogger" -> logger
            else -> null
        } }
        private val scheduler = proxy<EntityScheduler> { name, args ->
            if (name == "run") {
                @Suppress("UNCHECKED_CAST")
                tasks.addLast(args!![1] as Consumer<Any?>)
            }
            null
        }
        private val inventory = proxy<PlayerInventory> { name, args ->
            assertTrue(owner)
            when (name) {
                "addItem" -> {
                    inventoryWrites++
                    val added = (args!![0] as Array<*>).single() as ItemStack
                    if (full) hashMapOf(0 to added) else { tool = added; hashMapOf<Int, ItemStack>() }
                }
                "getItemInMainHand" -> tool
                else -> null
            }
        }
        val player = proxy<Player> { name, args -> when (name) {
            "getScheduler" -> scheduler
            "getUniqueId" -> { assertTrue(owner); playerId }
            "getWorld" -> { assertTrue(owner); world }
            "getEyeLocation" -> { assertTrue(owner); Location(world, 0.5, 65.5, -2.0) }
            "getInventory" -> { assertTrue(owner); inventory }
            "hasPermission" -> { assertTrue(owner); assertEquals(WireWandCommand.PERMISSION, args!![0]); allowed }
            "sendMessage" -> { assertTrue(owner); messages.add(args!![0].toString()); null }
            else -> null
        } }
        val block = proxy<Block> { name, args ->
            assertTrue(owner)
            when (name) {
                "getX", "getZ" -> 0
                "getY" -> 65
                "getLocation" -> Location(world, 0.0, 65.0, 0.0)
                "rayTrace" -> {
                    rayCalls++
                    assertEquals(FluidCollisionMode.NEVER, args!![3])
                    assertTrue((args[2] as Double) >= sqrt(0.5 * 0.5 + 0.5 * 0.5 + 3.0 * 3.0))
                    hit?.let { RayTraceResult(Vector(it.x, it.y, it.z)) }
                }
                else -> null
            }
        }
        val wand = WireWandCommand(plugin) { worldId: UUID, identity: Any, start: WirePoint, end: WirePoint ->
            assertTrue(owner)
            immediateFailure?.let { throw it }
            CompletableFuture<WireSpanDefinition>().also { requests.add(Request(worldId, identity, start, end, it)) }
        }

        fun worldProxy(): World = proxy { name, _ -> if (name == "getUID") worldId else null }
        fun onOwner(action: () -> Unit) { owner = true; try { action() } finally { owner = false } }
        fun drain() { while (tasks.isNotEmpty()) onOwner { tasks.removeFirst().accept(null) } }
        fun grant() { wand.onCommand(player, command, "decorations", arrayOf("wand", "wire")); drain() }
        fun click(action: Action, point: WirePoint, item: ItemStack? = tool, hand: EquipmentSlot = EquipmentSlot.HAND,
                  setHit: Boolean = true, packetPoint: WirePoint? = point): PlayerInteractEvent {
            if (setHit) hit = point
            val relative = if (action == Action.RIGHT_CLICK_BLOCK) packetPoint?.let { Vector(it.x, it.y - 65, it.z) } else null
            val event = PlayerInteractEvent(player, action, item, block, BlockFace.NORTH, hand, relative)
            onOwner { wand.onInteract(event) }
            return event
        }
    }

    private data class Request(val worldId: UUID, val identity: Any, val start: WirePoint, val end: WirePoint,
                               val future: CompletableFuture<WireSpanDefinition>)

    companion object {
        private val command = object : Command("decorations") {
            override fun execute(sender: CommandSender, label: String, args: Array<out String>) = true
        }

        @Suppress("DEPRECATION")
        private fun <T> withPaper(action: () -> T): T = synchronized(Bukkit::class.java) {
            PaperItemTestSupport.ensureInitialized()
            if (CraftRegistry.getMinecraftRegistry() == null) {
                CraftRegistry.setMinecraftRegistry(RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY))
            }
            val field = Bukkit::class.java.getDeclaredField("server").apply { isAccessible = true }
            val previous = field.get(null)
            val server = proxy<Server> { name, _ -> when (name) {
                "getUnsafe" -> CraftMagicNumbers.INSTANCE
                "getItemFactory" -> CraftItemFactory.instance()
                else -> null
            } }
            field.set(null, server)
            try { action() } finally { field.set(null, previous) }
        }

        private inline fun <reified T> proxy(crossinline call: (String, Array<out Any?>?) -> Any?): T =
            Proxy.newProxyInstance(T::class.java.classLoader, arrayOf(T::class.java)) { self, method, args -> when (method.name) {
                "hashCode" -> System.identityHashCode(self)
                "equals" -> self === args?.get(0)
                "toString" -> "${T::class.java.simpleName} wire test owner"
                else -> call(method.name, args)
            } } as T
    }
}
