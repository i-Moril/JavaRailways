package work.art1st.javarailways.decorations.wire

import io.papermc.paper.threadedregions.scheduler.EntityScheduler
import net.kyori.adventure.text.Component
import net.minecraft.core.RegistryAccess
import net.minecraft.core.registries.BuiltInRegistries
import org.bukkit.Bukkit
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
import kotlin.math.floor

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
        assertTrue(f.messages.last().contains("右键方块连续选点铺设"))
        assertTrue(f.messages.last().contains("左键取消"))
        assertTrue(f.messages.last().contains("垂直棱"))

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

    @Test fun `right packet clicks chain A B C D only after each owner completion and pending clicks submit once`() = withPaper {
        val f = Fixture().apply { grant() }
        val points = listOf(WirePoint(0.0, 65.75, 0.0), WirePoint(1.0, 65.25, 0.0),
            WirePoint(2.0, 65.5, 0.0), WirePoint(3.0, 65.125, 1.0))
        val first = f.click(Action.RIGHT_CLICK_BLOCK, points.first())
        assertTrue(f.requests.isEmpty())
        assertEquals(Event.Result.DENY, first.useInteractedBlock())
        for (index in 1 until points.size) {
            val second = f.click(Action.RIGHT_CLICK_BLOCK, points[index])
            assertEquals(Event.Result.DENY, second.useItemInHand())
            assertEquals(index, f.requests.size)
            val request = f.requests.last()
            assertEquals(points[index - 1], request.start)
            assertEquals(points[index], request.end)
            assertSame(f.world, request.identity)
            assertEquals(f.worldId, request.worldId)
            f.click(Action.RIGHT_CLICK_BLOCK, points[index])
            assertEquals(index, f.requests.size)
            assertTrue(f.messages.last().contains("正在创建"))
            val messages = f.messages.size
            request.succeed("created-$index")
            assertEquals(messages, f.messages.size) // The future only queues player-owner work.
            f.click(Action.RIGHT_CLICK_BLOCK, points[index])
            assertEquals(index, f.requests.size) // Even completed futures await their owner callback.
            f.drain()
            assertTrue(f.messages.last().contains("已创建并保存：created-$index"))
            assertTrue(f.messages.last().contains("下一段起点"))
        }
        assertEquals(0, f.rayCalls)
    }

    @Test fun `right clicks require their packet point and never trace or substitute a block center`() = withPaper {
        val f = Fixture().apply { grant() }
        val a = WirePoint(0.2, 65.125, 0.0)
        val b = WirePoint(1.8, 65.875, 0.0)
        f.click(Action.RIGHT_CLICK_BLOCK, a, packetPoint = null)
        assertTrue(f.messages.last().contains("未能取得"))
        f.click(Action.RIGHT_CLICK_BLOCK, a)
        f.click(Action.RIGHT_CLICK_BLOCK, b, packetPoint = null)
        assertTrue(f.requests.isEmpty())
        f.click(Action.RIGHT_CLICK_BLOCK, b)
        assertEquals(WirePoint(0.0, a.y, 0.0), f.requests.single().start)
        assertEquals(WirePoint(2.0, b.y, 0.0), f.requests.single().end)
        assertEquals(0, f.rayCalls)
    }

    @Test fun `snapping picks the nearest vertical edge of positive and negative blocks preserving exact packet Y`() = withPaper {
        val cases = listOf(
            WirePoint(10.2, 65.125, 20.3) to WirePoint(10.0, 65.125, 20.0),
            WirePoint(10.8, 65.25, 20.3) to WirePoint(11.0, 65.25, 20.0),
            WirePoint(10.2, 65.375, 20.7) to WirePoint(10.0, 65.375, 21.0),
            WirePoint(10.8, 65.625, 20.7) to WirePoint(11.0, 65.625, 21.0),
            WirePoint(10.5, 65.75, 20.5) to WirePoint(11.0, 65.75, 21.0),
            WirePoint(-10.8, -3.875, -20.7) to WirePoint(-11.0, -3.875, -21.0),
            WirePoint(-10.2, -3.75, -20.7) to WirePoint(-10.0, -3.75, -21.0),
            WirePoint(-10.8, -3.625, -20.3) to WirePoint(-11.0, -3.625, -20.0),
            WirePoint(-10.2, -3.375, -20.3) to WirePoint(-10.0, -3.375, -20.0),
            WirePoint(-10.5, -3.25, -20.5) to WirePoint(-10.0, -3.25, -20.0),
            WirePoint(-10.0, 65.1875, 20.0) to WirePoint(-10.0, 65.1875, 20.0),
            WirePoint(-1.8, 65.375, 4.9) to WirePoint(-2.0, 65.375, 5.0),
            WirePoint(-1.5, 65.375, 4.5) to WirePoint(-1.0, 65.375, 5.0),
        )
        for ((raw, expected) in cases) {
            val f = Fixture().apply { grant() }
            val other = WirePoint(30.0, 66.0625, 40.0)
            f.click(Action.RIGHT_CLICK_BLOCK, raw)
            f.click(Action.RIGHT_CLICK_BLOCK, other)
            assertEquals(expected, f.requests.single().start)
            assertEquals(other, f.requests.single().end)
            f.requests.single().succeed("snapped")
            f.drain()
            f.click(Action.RIGHT_CLICK_BLOCK, raw)
            assertEquals(other, f.requests.last().start)
            assertEquals(expected, f.requests.last().end)
        }
    }

    @Test fun `two distinct clicks snapping to one endpoint preserve zero length rejection and selected start`() = withPaper {
        val f = Fixture().apply { grant() }
        f.click(Action.RIGHT_CLICK_BLOCK, WirePoint(0.1, 65.25, 0.0))
        f.click(Action.RIGHT_CLICK_BLOCK, WirePoint(0.4, 65.25, 0.0))
        assertTrue(f.requests.isEmpty())
        assertTrue(f.messages.last().contains("必须不同"))
        // The same vertical edge at a different height is a distinct endpoint.
        f.click(Action.RIGHT_CLICK_BLOCK, WirePoint(0.3, 65.75, 0.0))
        assertEquals(WirePoint(0.0, 65.25, 0.0), f.requests.single().start)
        assertEquals(WirePoint(0.0, 65.75, 0.0), f.requests.single().end)
    }

    @Test fun `failed creation logs source errors only on server and retries from the existing chain start`() = withPaper {
        val f = Fixture().apply { grant() }
        val a = WirePoint(0.0, 65.25, 0.0)
        val b = WirePoint(1.0, 65.75, 0.0)
        val c = WirePoint(2.0, 65.5, 0.0)
        f.click(Action.RIGHT_CLICK_BLOCK, a)
        f.click(Action.RIGHT_CLICK_BLOCK, b)
        val failure = IllegalStateException("disk failure\nat internal.Trace(source.kt:1)")
        f.requests.single().future.completeExceptionally(failure)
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
        assertEquals(a, f.requests.last().start)
        assertEquals(c, f.requests.last().end)
        f.requests.last().succeed("retried")
        f.drain()
        f.click(Action.RIGHT_CLICK_BLOCK, b)
        assertEquals(c, f.requests.last().start)
    }

    @Test fun `synchronous creation failure logs once and preserves the chain start for retry`() = withPaper {
        val f = Fixture().apply { grant() }
        val a = WirePoint(0.0, 65.25, 0.0)
        val b = WirePoint(1.0, 65.75, 0.0)
        f.click(Action.RIGHT_CLICK_BLOCK, a)
        val failure = IllegalStateException("immediate failure\ninternal details")
        f.immediateFailure = failure
        f.click(Action.RIGHT_CLICK_BLOCK, b)
        assertSame(failure, f.logs.single().thrown)
        assertEquals("接触网创建失败，请重新右键选择终点重试。", f.messages.last())
        assertTrue(f.messages.none { it.contains("internal details") || it.contains('\n') })
        f.immediateFailure = null
        f.click(Action.RIGHT_CLICK_BLOCK, b)
        assertEquals(a, f.requests.single().start)
        assertEquals(b, f.requests.single().end)
    }

    @Test fun `left block and air cancel without a hit and the next right click starts a fresh chain`() = withPaper {
        for (action in listOf(Action.LEFT_CLICK_BLOCK, Action.LEFT_CLICK_AIR)) {
            val f = Fixture().apply { grant() }
            val a = WirePoint(0.0, 65.25, 0.0)
            val b = WirePoint(1.0, 65.75, 0.0)
            val c = WirePoint(2.0, 65.5, 0.0)
            f.click(Action.RIGHT_CLICK_BLOCK, a)
            val cancel = f.click(action, if (action == Action.LEFT_CLICK_BLOCK) a else null)
            assertEquals(Event.Result.DENY, cancel.useInteractedBlock())
            assertEquals(Event.Result.DENY, cancel.useItemInHand())
            assertTrue(f.messages.last().contains("已取消"))
            assertEquals(0, f.rayCalls)
            f.click(Action.RIGHT_CLICK_BLOCK, b)
            assertTrue(f.requests.isEmpty())
            f.click(Action.RIGHT_CLICK_BLOCK, c)
            assertEquals(b, f.requests.single().start)
            assertEquals(c, f.requests.single().end)
        }
    }

    @Test fun `cancelled pending success and failure cannot revive selections or replace a newer chain`() = withPaper {
        for (success in listOf(false, true)) for (queuedBeforeCancel in listOf(false, true)) {
            for (restartBeforeCompletion in listOf(false, true)) {
                val f = Fixture().apply { grant() }
                val a = WirePoint(0.0, 65.25, 0.0)
                val b = WirePoint(1.0, 65.75, 0.0)
                val c = WirePoint(2.0, 65.5, 0.0)
                val d = WirePoint(3.0, 65.125, 0.0)
                f.click(Action.RIGHT_CLICK_BLOCK, a)
                f.click(Action.RIGHT_CLICK_BLOCK, b)
                val old = f.requests.single()
                fun finishOld() {
                    if (success) old.succeed("stale")
                    else old.future.completeExceptionally(IllegalStateException("stale failure\nprivate details"))
                }
                if (queuedBeforeCancel) finishOld()
                f.click(Action.LEFT_CLICK_AIR)
                assertFalse(old.future.isCancelled) // Clearing selection does not cancel a submitted span.
                if (restartBeforeCompletion) f.click(Action.RIGHT_CLICK_BLOCK, c)
                val messages = f.messages.size
                if (!queuedBeforeCancel) finishOld()
                f.drain()
                assertEquals(messages, f.messages.size)
                assertEquals(if (success) 0 else 1, f.logs.size)
                if (!restartBeforeCompletion) {
                    f.click(Action.RIGHT_CLICK_BLOCK, c)
                    assertEquals(1, f.requests.size)
                }
                f.click(Action.RIGHT_CLICK_BLOCK, d)
                assertEquals(2, f.requests.size)
                assertEquals(c, f.requests.last().start)
                assertEquals(d, f.requests.last().end)
            }
        }
    }

    @Test fun `unmarked offhand and denied interactions cannot select or cancel and wand prevents block breaking`() = withPaper {
        val f = Fixture().apply { grant() }
        val a = WirePoint(0.0, 65.25, 0.0)
        val b = WirePoint(1.0, 65.75, 0.0)
        val normal = ItemStack(Material.BLAZE_ROD)
        assertEquals(Event.Result.ALLOW, f.click(Action.RIGHT_CLICK_BLOCK, b, normal).useInteractedBlock())
        assertEquals(Event.Result.ALLOW, f.click(Action.RIGHT_CLICK_BLOCK, b, f.tool, EquipmentSlot.OFF_HAND).useInteractedBlock())
        f.allowed = false
        f.click(Action.RIGHT_CLICK_BLOCK, b)
        assertTrue(f.messages.last().contains("没有权限"))
        f.allowed = true
        f.click(Action.RIGHT_CLICK_BLOCK, a)
        assertTrue(f.requests.isEmpty())
        f.click(Action.LEFT_CLICK_AIR, item = normal)
        f.click(Action.LEFT_CLICK_AIR, hand = EquipmentSlot.OFF_HAND)
        f.allowed = false
        f.click(Action.LEFT_CLICK_AIR)
        f.allowed = true
        f.click(Action.RIGHT_CLICK_BLOCK, b)
        assertEquals(a, f.requests.single().start)
        val breakEvent = BlockBreakEvent(f.block, f.player)
        f.onOwner { f.wand.onBlockBreak(breakEvent) }
        assertTrue(breakEvent.isCancelled)
        f.tool = normal
        val ordinaryBreak = BlockBreakEvent(f.block, f.player)
        f.onOwner { f.wand.onBlockBreak(ordinaryBreak) }
        assertFalse(ordinaryBreak.isCancelled)
    }

    @Test fun `quit world change exact world replacement and disable suppress late completion state and feedback`() = withPaper {
        val a = WirePoint(0.0, 65.25, 0.0)
        val b = WirePoint(1.0, 65.75, 0.0)
        val c = WirePoint(2.0, 65.5, 0.0)
        val d = WirePoint(3.0, 65.125, 0.0)
        val retirements: List<(Fixture) -> Unit> = listOf(
            { f -> f.onOwner { f.wand.onQuit(PlayerQuitEvent(f.player, null as Component?, PlayerQuitEvent.QuitReason.DISCONNECTED)) } },
            { f ->
                val previous = f.world
                f.world = f.worldProxy()
                f.onOwner { f.wand.onWorldChange(PlayerChangedWorldEvent(f.player, previous)) }
            },
            { f -> f.world = f.worldProxy() }, // Same UUID, different World instance.
            { f -> f.wand.close() },
        )
        for ((index, retire) in retirements.withIndex()) for (success in listOf(false, true)) {
            val f = Fixture().apply { grant() }
            f.click(Action.RIGHT_CLICK_BLOCK, a)
            f.click(Action.RIGHT_CLICK_BLOCK, b)
            retire(f)
            val messages = f.messages.size
            if (success) f.requests.single().succeed("retired")
            else f.requests.single().future.completeExceptionally(CompletionException(IllegalStateException("guest failed\ninternal trace")))
            f.drain()
            assertEquals(messages, f.messages.size)
            assertEquals(if (success) 0 else 1, f.logs.size)
            f.click(Action.RIGHT_CLICK_BLOCK, c)
            assertEquals(1, f.requests.size)
            f.click(Action.RIGHT_CLICK_BLOCK, d)
            if (index == retirements.lastIndex) {
                assertEquals(1, f.requests.size)
                assertEquals(messages, f.messages.size) // Closed wand ignores interactions.
            } else {
                assertEquals(2, f.requests.size)
                assertEquals(c, f.requests.last().start)
                assertEquals(d, f.requests.last().end)
            }
        }
    }

    @Test fun `world retirement cancellation remains quiet after selection is cleared`() = withPaper {
        val f = Fixture().apply { grant() }
        f.click(Action.RIGHT_CLICK_BLOCK, WirePoint(0.0, 65.25, 0.0))
        f.click(Action.RIGHT_CLICK_BLOCK, WirePoint(1.0, 65.75, 0.0))
        f.wand.close()
        f.requests.single().future.completeExceptionally(CompletionException(CancellationException("Wire world was retired")))
        f.drain()
        assertTrue(f.logs.isEmpty())
    }

    private class Fixture {
        val worldId = UUID.randomUUID()
        private val playerId = UUID.randomUUID()
        var owner = false
        var allowed = true
        var full = false
        var tool: ItemStack? = null
        private var blockX = 0
        private var blockY = 65
        private var blockZ = 0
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
            "getEyeLocation" -> error("Wire selection must use the event packet, not a view ray")
            "getInventory" -> { assertTrue(owner); inventory }
            "hasPermission" -> { assertTrue(owner); assertEquals(WireWandCommand.PERMISSION, args!![0]); allowed }
            "sendMessage" -> { assertTrue(owner); messages.add(args!![0].toString()); null }
            else -> null
        } }
        val block = proxy<Block> { name, _ ->
            assertTrue(owner)
            when (name) {
                "getX" -> blockX
                "getY" -> blockY
                "getZ" -> blockZ
                "getLocation" -> Location(world, blockX.toDouble(), blockY.toDouble(), blockZ.toDouble())
                "rayTrace" -> { rayCalls++; error("Wire selection must not trace a replacement ray") }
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
        fun click(action: Action, point: WirePoint? = null, item: ItemStack? = tool, hand: EquipmentSlot = EquipmentSlot.HAND,
                  packetPoint: WirePoint? = point): PlayerInteractEvent {
            val clickedBlock = if (action == Action.LEFT_CLICK_BLOCK || action == Action.RIGHT_CLICK_BLOCK) {
                checkNotNull(point)
                blockX = floor(point.x).toInt()
                blockY = floor(point.y).toInt()
                blockZ = floor(point.z).toInt()
                block
            } else null
            val relative = if (action == Action.RIGHT_CLICK_BLOCK) packetPoint?.let {
                Vector(it.x - blockX, it.y - blockY, it.z - blockZ)
            } else null
            val event = PlayerInteractEvent(player, action, item, clickedBlock, BlockFace.NORTH, hand, relative)
            onOwner { wand.onInteract(event) }
            return event
        }
    }

    private data class Request(val worldId: UUID, val identity: Any, val start: WirePoint, val end: WirePoint,
                               val future: CompletableFuture<WireSpanDefinition>) {
        fun succeed(id: String) { future.complete(WireSpanDefinition(id, "default", start, end)) }
    }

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
