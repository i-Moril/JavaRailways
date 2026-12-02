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
import org.bukkit.attribute.Attribute
import org.bukkit.attribute.AttributeInstance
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
import org.bukkit.event.player.PlayerSwapHandItemsEvent
import org.bukkit.inventory.EquipmentSlot
import org.bukkit.inventory.ItemStack
import org.bukkit.inventory.PlayerInventory
import org.bukkit.persistence.PersistentDataType
import org.bukkit.plugin.Plugin
import org.bukkit.util.Vector
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import work.art1st.javarailways.bukkit.api.model.ModelRay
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
        assertTrue(f.messages.last().contains("方块中间竖线"))
        assertTrue(f.messages.last().contains("贴齐方块底部"))
        assertTrue(f.messages.last().contains("按 F 切换删除模式"))
        assertTrue(f.messages.last().contains("右键线缆删除整跨"))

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
        val points = listOf(WirePoint(0.0, 65.0, 0.5), WirePoint(1.0, 65.0, 0.5),
            WirePoint(2.0, 65.0, 0.5), WirePoint(3.0, 65.0, 1.5))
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
        assertEquals(0, f.eyeReads)
        assertEquals(0, f.reachReads)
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
        assertEquals(WirePoint(0.0, 65.0, 0.5), f.requests.single().start)
        assertEquals(WirePoint(2.0, 65.0, 0.5), f.requests.single().end)
        assertEquals(0, f.rayCalls)
    }

    @Test fun `four side faces use their middle plane and nearest side line at the block bottom`() = withPaper {
        data class Placement(val face: BlockFace, val origin: Triple<Int, Int, Int>,
                             val hit: WirePoint, val expected: WirePoint)
        val positive = Triple(10, 64, 20)
        val negative = Triple(-2, -4, -6)
        val cases = listOf(
            Placement(BlockFace.NORTH, positive, WirePoint(10.2, 64.125, 20.0), WirePoint(10.0, 64.0, 20.5)),
            Placement(BlockFace.NORTH, positive, WirePoint(10.8, 64.875, 20.0), WirePoint(11.0, 64.0, 20.5)),
            Placement(BlockFace.NORTH, positive, WirePoint(10.5, 64.5, 20.0), WirePoint(11.0, 64.0, 20.5)),
            Placement(BlockFace.SOUTH, positive, WirePoint(10.2, 64.875, 21.0), WirePoint(10.0, 64.0, 20.5)),
            Placement(BlockFace.SOUTH, positive, WirePoint(10.8, 64.125, 21.0), WirePoint(11.0, 64.0, 20.5)),
            Placement(BlockFace.SOUTH, positive, WirePoint(10.5, 64.5, 21.0), WirePoint(11.0, 64.0, 20.5)),
            Placement(BlockFace.WEST, positive, WirePoint(10.0, 64.125, 20.2), WirePoint(10.5, 64.0, 20.0)),
            Placement(BlockFace.WEST, positive, WirePoint(10.0, 64.875, 20.8), WirePoint(10.5, 64.0, 21.0)),
            Placement(BlockFace.WEST, positive, WirePoint(10.0, 64.5, 20.5), WirePoint(10.5, 64.0, 21.0)),
            Placement(BlockFace.EAST, positive, WirePoint(11.0, 64.875, 20.2), WirePoint(10.5, 64.0, 20.0)),
            Placement(BlockFace.EAST, positive, WirePoint(11.0, 64.125, 20.8), WirePoint(10.5, 64.0, 21.0)),
            Placement(BlockFace.EAST, positive, WirePoint(11.0, 64.5, 20.5), WirePoint(10.5, 64.0, 21.0)),
            Placement(BlockFace.NORTH, negative, WirePoint(-1.8, -3.875, -6.0), WirePoint(-2.0, -4.0, -5.5)),
            Placement(BlockFace.NORTH, negative, WirePoint(-1.5, -3.25, -6.0), WirePoint(-1.0, -4.0, -5.5)),
            Placement(BlockFace.SOUTH, negative, WirePoint(-1.2, -3.125, -5.0), WirePoint(-1.0, -4.0, -5.5)),
            Placement(BlockFace.WEST, negative, WirePoint(-2.0, -3.75, -5.8), WirePoint(-1.5, -4.0, -6.0)),
            Placement(BlockFace.EAST, negative, WirePoint(-1.0, -3.5, -5.5), WirePoint(-1.5, -4.0, -5.0)),
            Placement(BlockFace.EAST, negative, WirePoint(-1.0, -3.375, -5.2), WirePoint(-1.5, -4.0, -5.0)),
        )
        for ((face, origin, hit, expected) in cases) {
            val f = Fixture().apply { grant() }
            val otherHit = WirePoint(30.1, 66.75, 40.0)
            val other = WirePoint(30.0, 66.0, 40.5)
            f.click(Action.RIGHT_CLICK_BLOCK, hit, face = face, blockOrigin = origin)
            f.click(Action.RIGHT_CLICK_BLOCK, otherHit)
            assertEquals(expected, f.requests.single().start)
            assertEquals(other, f.requests.single().end)
            f.requests.single().succeed("snapped")
            f.drain()
            f.click(Action.RIGHT_CLICK_BLOCK, hit, face = face, blockOrigin = origin)
            assertEquals(other, f.requests.last().start)
            assertEquals(expected, f.requests.last().end)
            assertEquals(0, f.rayCalls)
        }
    }

    @Test fun `click heights in one block share a bottom point while a higher block selects a new height`() = withPaper {
        val f = Fixture().apply { grant() }
        f.click(Action.RIGHT_CLICK_BLOCK, WirePoint(0.1, 65.125, 0.0))
        f.click(Action.RIGHT_CLICK_BLOCK, WirePoint(0.4, 65.875, 0.0))
        assertTrue(f.requests.isEmpty())
        assertTrue(f.messages.last().contains("必须不同"))
        f.click(Action.RIGHT_CLICK_BLOCK, WirePoint(0.3, 66.125, 0.0))
        assertEquals(WirePoint(0.0, 65.0, 0.5), f.requests.single().start)
        assertEquals(WirePoint(0.0, 66.0, 0.5), f.requests.single().end)
    }

    @Test fun `unsupported faces leave both the selected start and successful chain endpoint intact`() = withPaper {
        for (face in listOf(BlockFace.UP, BlockFace.DOWN, BlockFace.SELF)) {
            val f = Fixture().apply { grant() }
            val a = WirePoint(0.0, 65.0, 0.5)
            val b = WirePoint(1.0, 65.0, 0.5)
            val c = WirePoint(2.0, 65.0, 0.5)
            f.click(Action.RIGHT_CLICK_BLOCK, a, face = face, packetPoint = null)
            assertTrue(f.messages.last().contains("竖直侧面"))
            f.click(Action.RIGHT_CLICK_BLOCK, a)
            f.click(Action.RIGHT_CLICK_BLOCK, b, face = face)
            assertTrue(f.messages.last().contains("竖直侧面"))
            assertTrue(f.requests.isEmpty())
            f.click(Action.RIGHT_CLICK_BLOCK, b)
            assertEquals(a, f.requests.single().start)
            assertEquals(b, f.requests.single().end)
            f.requests.single().succeed("first")
            f.drain()
            f.click(Action.RIGHT_CLICK_BLOCK, c, face = face)
            assertEquals(1, f.requests.size)
            f.click(Action.RIGHT_CLICK_BLOCK, c)
            assertEquals(b, f.requests.last().start)
            assertEquals(c, f.requests.last().end)
        }
    }

    @Test fun `continuous placement retains the bottom reference instead of a stored lifted centerline`() = withPaper {
        val f = Fixture().apply { grant() }
        val a = WirePoint(0.0, 65.0, 0.5)
        val b = WirePoint(1.0, 66.0, 0.5)
        val c = WirePoint(2.0, 67.0, 0.5)
        f.click(Action.RIGHT_CLICK_BLOCK, a)
        f.click(Action.RIGHT_CLICK_BLOCK, b)
        val request = f.requests.single()
        request.future.complete(WireSpanDefinition("lifted", "default",
            a.copy(y = a.y + 0.031), b.copy(y = b.y + 0.031)))
        f.drain()
        f.click(Action.RIGHT_CLICK_BLOCK, c)
        assertEquals(b, f.requests.last().start)
        assertEquals(c, f.requests.last().end)
    }

    @Test fun `deletion still accepts top and bottom block hits as obstruction bounds`() = withPaper {
        for (face in listOf(BlockFace.UP, BlockFace.DOWN)) {
            val f = Fixture().apply { grant() }
            f.swap()
            f.click(Action.RIGHT_CLICK_BLOCK, WirePoint(0.25, 65.0, 0.25),
                face = face, blockOrigin = Triple(0, if (face == BlockFace.UP) 64 else 65, 0))
            assertEquals(1, f.deletions.size)
            assertTrue(f.requests.isEmpty())
            assertEquals(0, f.rayCalls)
        }
    }

    @Test fun `failed creation logs source errors only on server and retries from the existing chain start`() = withPaper {
        val f = Fixture().apply { grant() }
        val a = WirePoint(0.0, 65.0, 0.5)
        val b = WirePoint(1.0, 65.0, 0.5)
        val c = WirePoint(2.0, 65.0, 0.5)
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
        val a = WirePoint(0.0, 65.0, 0.5)
        val b = WirePoint(1.0, 65.0, 0.5)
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
            val a = WirePoint(0.0, 65.0, 0.5)
            val b = WirePoint(1.0, 65.0, 0.5)
            val c = WirePoint(2.0, 65.0, 0.5)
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
                val a = WirePoint(0.0, 65.0, 0.5)
                val b = WirePoint(1.0, 65.0, 0.5)
                val c = WirePoint(2.0, 65.0, 0.5)
                val d = WirePoint(3.0, 65.0, 0.5)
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
        val a = WirePoint(0.0, 65.0, 0.5)
        val b = WirePoint(1.0, 65.0, 0.5)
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
        val a = WirePoint(0.0, 65.0, 0.5)
        val b = WirePoint(1.0, 65.0, 0.5)
        val c = WirePoint(2.0, 65.0, 0.5)
        val d = WirePoint(3.0, 65.0, 0.5)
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
        f.click(Action.RIGHT_CLICK_BLOCK, WirePoint(0.0, 65.0, 0.5))
        f.click(Action.RIGHT_CLICK_BLOCK, WirePoint(1.0, 65.0, 0.5))
        f.wand.close()
        f.requests.single().future.completeExceptionally(CompletionException(CancellationException("Wire world was retired")))
        f.drain()
        assertTrue(f.logs.isEmpty())
    }

    @Test fun `F with or without sneaking toggles delete mode through current main hand clearing placement anchor`() = withPaper {
        for (sneaking in listOf(false, true)) {
            val f = Fixture().apply { grant(); this.sneaking = sneaking }
            val a = WirePoint(0.0, 65.0, 0.5)
            val b = WirePoint(1.0, 65.0, 0.5)
            val c = WirePoint(2.0, 65.0, 0.5)
            f.click(Action.RIGHT_CLICK_BLOCK, a, sneaking = sneaking)
            val toggle = f.swap()
            // Swap-event items describe the future hands, while the inventory still holds the tool.
            assertEquals(Material.AIR, toggle.mainHandItem!!.type)
            assertEquals(f.tool, toggle.offHandItem)
            assertTrue(toggle.isCancelled)
            assertTrue(f.messages.last().contains("已切换到接触网删除模式"))
            assertTrue(f.requests.isEmpty())
            assertTrue(f.deletions.isEmpty())
            assertEquals(0, f.eyeReads)
            assertTrue(f.swap().isCancelled)
            assertTrue(f.messages.last().contains("已切换到接触网铺设模式"))
            f.click(Action.RIGHT_CLICK_AIR) // Air does not become a placement point.
            f.click(Action.RIGHT_CLICK_BLOCK, b)
            assertTrue(f.requests.isEmpty())
            f.click(Action.RIGHT_CLICK_BLOCK, c)
            assertEquals(b, f.requests.single().start)
            assertEquals(c, f.requests.single().end)
        }
    }

    @Test fun `sneak right keeps the current mode selecting placement points or submitting deletion`() = withPaper {
        val f = Fixture().apply { grant() }
        val a = WirePoint(0.0, 65.0, 0.5)
        val b = WirePoint(1.0, 65.0, 0.5)
        f.click(Action.RIGHT_CLICK_BLOCK, a, sneaking = true)
        assertTrue(f.messages.last().contains("接触网起点"))
        f.click(Action.RIGHT_CLICK_BLOCK, b, sneaking = true)
        assertEquals(a, f.requests.single().start)
        assertEquals(b, f.requests.single().end)
        f.swap()
        f.click(Action.RIGHT_CLICK_AIR, sneaking = true)
        assertEquals(1, f.deletions.size)
        assertTrue(f.messages.last().contains("正在删除"))
    }

    @Test fun `delete captures normalized owner eye ray and actual attribute reach clipped to packet block hit`() = withPaper {
        for (action in listOf(Action.RIGHT_CLICK_BLOCK, Action.RIGHT_CLICK_AIR)) {
            for (reach in listOf(2.0, 9.0)) {
                val f = Fixture().apply {
                    grant()
                    eye = Location(null, -2.5, 70.125, 3.25, -63.5f, 27.25f)
                    this.reach = reach
                }
                f.swap()
                val blockHit = WirePoint(0.5, 70.125, 3.25)
                f.click(action, if (action == Action.RIGHT_CLICK_BLOCK) blockHit else null)
                val request = f.deletions.single()
                assertEquals(f.worldId, request.worldId)
                assertSame(f.world, request.identity)
                val ray = request.ray
                val direction = f.eye.direction.normalize()
                assertEquals(f.eye.x, ray.originX())
                assertEquals(f.eye.y, ray.originY())
                assertEquals(f.eye.z, ray.originZ())
                assertEquals(direction.x, ray.directionX(), 1e-12)
                assertEquals(direction.y, ray.directionY(), 1e-12)
                assertEquals(direction.z, ray.directionZ(), 1e-12)
                assertEquals(1.0, ray.directionX() * ray.directionX() + ray.directionY() * ray.directionY() +
                    ray.directionZ() * ray.directionZ(), 1e-12)
                assertEquals(if (action == Action.RIGHT_CLICK_BLOCK) minOf(reach, 3.0) else reach, ray.maxDistance())
                assertEquals(1, f.eyeReads)
                assertEquals(1, f.reachReads)
                assertEquals(0, f.rayCalls)
                assertTrue(f.requests.isEmpty())
            }
        }
    }

    @Test fun `delete block clicks require a packet point and nonpositive reach or block distance selects nothing`() = withPaper {
        val f = Fixture().apply { grant() }
        f.swap()
        val hit = WirePoint(0.0, 65.0, 0.5)
        f.click(Action.RIGHT_CLICK_BLOCK, hit, packetPoint = null)
        assertTrue(f.messages.last().contains("未能取得"))
        assertEquals(0, f.eyeReads)
        assertTrue(f.deletions.isEmpty())
        f.reach = 0.0
        f.click(Action.RIGHT_CLICK_AIR)
        assertTrue(f.messages.last().contains("未选中"))
        f.reach = -1.0
        f.click(Action.RIGHT_CLICK_AIR)
        f.reach = 5.0
        f.eye = Location(null, hit.x, hit.y, hit.z)
        f.click(Action.RIGHT_CLICK_BLOCK, hit)
        assertTrue(f.deletions.isEmpty())
        assertEquals(0, f.rayCalls)
        f.click(Action.RIGHT_CLICK_AIR)
        assertEquals(1, f.deletions.size) // Rejected rays leave delete mode available.
    }

    @Test fun `delete submits once while pending and remains in mode after no hit success and failure`() = withPaper {
        val f = Fixture().apply { grant() }
        f.swap()
        for (result in listOf("no-hit", "deleted", "failed")) {
            val previous = f.deletions.size
            f.click(Action.RIGHT_CLICK_AIR)
            assertEquals(previous + 1, f.deletions.size)
            assertTrue(f.messages.last().contains("正在删除"))
            f.click(Action.RIGHT_CLICK_AIR)
            assertEquals(previous + 1, f.deletions.size)
            val request = f.deletions.last()
            val count = f.messages.size
            when (result) {
                "no-hit" -> request.future.complete(null)
                "deleted" -> request.succeed("deleted-span")
                else -> request.future.completeExceptionally(IllegalStateException("disk failure\ninternal trace"))
            }
            assertEquals(count, f.messages.size)
            f.click(Action.RIGHT_CLICK_AIR)
            assertEquals(previous + 1, f.deletions.size) // Future completion still awaits owner callback.
            f.drain()
            assertTrue(f.messages.last().contains(when (result) {
                "no-hit" -> "未选中接触网"
                "deleted" -> "已删除并保存：deleted-span"
                else -> "删除失败"
            }))
        }
        assertTrue(f.requests.isEmpty())
        assertTrue(f.messages.none { it.contains("disk failure") || it.contains("internal trace") || it.contains('\n') })
        val record = f.logs.single()
        assertTrue(record.message.contains(f.worldId.toString()))
        assertTrue(record.message.contains(f.deletions.last().ray.toString()))
        assertEquals(Level.WARNING, record.level)
    }

    @Test fun `synchronous delete failure logs original context and permits another deletion`() = withPaper {
        val f = Fixture().apply { grant() }
        f.swap()
        val failure = IllegalStateException("synchronous private failure\nstack trace")
        f.immediateDeleteFailure = failure
        f.click(Action.RIGHT_CLICK_AIR)
        assertSame(failure, f.logs.single().thrown)
        assertTrue(f.logs.single().message.contains(f.worldId.toString()))
        assertTrue(f.logs.single().message.contains("ModelRay"))
        assertEquals("接触网删除失败，请重新右键重试；左键退出删除模式。", f.messages.last())
        assertTrue(f.messages.none { it.contains("private failure") || it.contains('\n') })
        f.immediateDeleteFailure = null
        f.click(Action.RIGHT_CLICK_AIR)
        assertEquals(1, f.deletions.size)
        assertTrue(f.requests.isEmpty())
    }

    @Test fun `left block and air exit deletion mode and begin a fresh placement chain`() = withPaper {
        for (action in listOf(Action.LEFT_CLICK_BLOCK, Action.LEFT_CLICK_AIR)) {
            val f = Fixture().apply { grant() }
            val a = WirePoint(0.0, 65.0, 0.5)
            val b = WirePoint(1.0, 65.0, 0.5)
            val c = WirePoint(2.0, 65.0, 0.5)
            f.click(Action.RIGHT_CLICK_BLOCK, a)
            f.swap()
            f.click(action, if (action == Action.LEFT_CLICK_BLOCK) a else null)
            assertTrue(f.messages.last().contains("已退出接触网删除模式"))
            assertEquals(0, f.eyeReads)
            f.click(Action.RIGHT_CLICK_BLOCK, b)
            assertTrue(f.requests.isEmpty())
            f.click(Action.RIGHT_CLICK_BLOCK, c)
            assertEquals(b, f.requests.single().start)
            assertEquals(c, f.requests.single().end)
            assertTrue(f.deletions.isEmpty())
        }
    }

    @Test fun `switching to delete during pending creation never restores the old placement state`() = withPaper {
        for (success in listOf(false, true)) for (queuedBeforeSwitch in listOf(false, true)) {
            val f = Fixture().apply { grant() }
            f.click(Action.RIGHT_CLICK_BLOCK, WirePoint(0.0, 65.0, 0.5))
            f.click(Action.RIGHT_CLICK_BLOCK, WirePoint(1.0, 65.0, 0.5))
            val old = f.requests.single()
            fun finish() {
                if (success) old.succeed("created-before-switch")
                else old.future.completeExceptionally(IllegalStateException("private creation failure"))
            }
            if (queuedBeforeSwitch) finish()
            f.swap()
            val messages = f.messages.size
            if (!queuedBeforeSwitch) finish()
            f.drain()
            assertEquals(messages, f.messages.size)
            assertEquals(if (success) 0 else 1, f.logs.size)
            assertFalse(old.future.isCancelled)
            f.click(Action.RIGHT_CLICK_AIR)
            assertEquals(1, f.deletions.size)
            assertEquals(1, f.requests.size)
        }
    }

    @Test fun `switch or left exit during pending delete suppresses stale callbacks and preserves a new chain`() = withPaper {
        for (swapExit in listOf(false, true)) {
            for (success in listOf(false, true)) for (queuedBeforeExit in listOf(false, true)) {
                val f = Fixture().apply { grant() }
                f.swap()
                f.click(Action.RIGHT_CLICK_AIR)
                val old = f.deletions.single()
                fun finish() {
                    if (success) old.succeed("stale-deletion")
                    else old.future.completeExceptionally(CompletionException(IllegalStateException("private deletion failure")))
                }
                if (queuedBeforeExit) finish()
                if (swapExit) f.swap() else f.click(Action.LEFT_CLICK_AIR)
                val c = WirePoint(2.0, 65.0, 0.5)
                val d = WirePoint(3.0, 65.0, 0.5)
                f.click(Action.RIGHT_CLICK_BLOCK, c)
                val messages = f.messages.size
                if (!queuedBeforeExit) finish()
                f.drain()
                assertEquals(messages, f.messages.size)
                assertEquals(if (success) 0 else 1, f.logs.size)
                assertFalse(old.future.isCancelled)
                f.click(Action.RIGHT_CLICK_BLOCK, d)
                assertEquals(c, f.requests.single().start)
                assertEquals(d, f.requests.single().end)
                assertEquals(1, f.deletions.size)
            }
        }
    }

    @Test fun `retiring delete selection suppresses late feedback and no stale mode survives world identity replacement`() = withPaper {
        val retirements: List<(Fixture) -> Unit> = listOf(
            { f -> f.onOwner { f.wand.onQuit(PlayerQuitEvent(f.player, null as Component?, PlayerQuitEvent.QuitReason.DISCONNECTED)) } },
            { f ->
                val previous = f.world
                f.world = f.worldProxy()
                f.onOwner { f.wand.onWorldChange(PlayerChangedWorldEvent(f.player, previous)) }
            },
            { f -> f.world = f.worldProxy() },
            { f -> f.wand.close() },
        )
        for ((index, retire) in retirements.withIndex()) for (success in listOf(false, true)) {
            val f = Fixture().apply { grant() }
            f.swap()
            f.click(Action.RIGHT_CLICK_AIR)
            retire(f)
            val count = f.messages.size
            if (success) f.deletions.single().succeed("retired")
            else f.deletions.single().future.completeExceptionally(IllegalStateException("private retired error"))
            f.drain()
            assertEquals(count, f.messages.size)
            assertEquals(if (success) 0 else 1, f.logs.size)
            f.click(Action.RIGHT_CLICK_AIR)
            assertEquals(1, f.deletions.size)
            val a = WirePoint(0.0, 65.0, 0.5)
            val b = WirePoint(1.0, 65.0, 0.5)
            f.click(Action.RIGHT_CLICK_BLOCK, a)
            f.click(Action.RIGHT_CLICK_BLOCK, b)
            assertEquals(if (index == retirements.lastIndex) 0 else 1, f.requests.size)
        }
    }

    @Test fun `exact world replacement invalidates idle deletion mode before any backend call`() = withPaper {
        val f = Fixture().apply { grant() }
        f.swap()
        f.world = f.worldProxy()
        f.click(Action.RIGHT_CLICK_AIR)
        assertTrue(f.messages.last().contains("不在当前世界"))
        assertTrue(f.deletions.isEmpty())
        assertEquals(0, f.eyeReads)
        f.click(Action.RIGHT_CLICK_BLOCK, WirePoint(0.0, 65.0, 0.5))
        f.click(Action.RIGHT_CLICK_BLOCK, WirePoint(1.0, 65.0, 0.5))
        assertEquals(1, f.requests.size)
    }

    @Test fun `ordinary and offhand-only tools keep actual swapping while denied main-hand wand stays put`() = withPaper {
        val f = Fixture().apply { grant() }
        val wand = f.tool!!
        val normal = ItemStack(Material.BLAZE_ROD)
        val a = WirePoint(0.0, 65.0, 0.5)
        val b = WirePoint(1.0, 65.0, 0.5)
        f.click(Action.RIGHT_CLICK_BLOCK, a)
        val messages = f.messages.size
        f.tool = normal
        assertFalse(f.swap().isCancelled)
        f.offHand = wand
        val offhandOnly = f.swap()
        assertEquals(wand, offhandOnly.mainHandItem)
        assertEquals(normal, offhandOnly.offHandItem)
        assertFalse(offhandOnly.isCancelled)
        assertEquals(messages, f.messages.size)
        f.tool = wand
        f.offHand = ItemStack(Material.AIR)
        f.allowed = false
        assertTrue(f.swap().isCancelled)
        assertTrue(f.messages.last().contains("没有权限"))
        f.allowed = true
        f.click(Action.RIGHT_CLICK_BLOCK, b)
        assertEquals(a, f.requests.single().start)
        assertEquals(b, f.requests.single().end)
        assertTrue(f.deletions.isEmpty())
        assertEquals(0, f.eyeReads)
    }

    @Test fun `cancelled swaps and duplicate delivery do not switch twice and closed wand ignores F`() = withPaper {
        val f = Fixture().apply { grant() }
        val a = WirePoint(0.0, 65.0, 0.5)
        val b = WirePoint(1.0, 65.0, 0.5)
        f.click(Action.RIGHT_CLICK_BLOCK, a)
        val messages = f.messages.size
        assertTrue(f.swap(cancelled = true).isCancelled)
        assertEquals(messages, f.messages.size)
        f.click(Action.RIGHT_CLICK_BLOCK, b)
        assertEquals(a, f.requests.single().start)
        val toggle = f.swap()
        val switchedMessages = f.messages.size
        f.onOwner { f.wand.onSwapHands(toggle) }
        assertEquals(switchedMessages, f.messages.size)
        f.click(Action.RIGHT_CLICK_AIR)
        assertEquals(1, f.deletions.size)
        f.wand.close()
        val closedMessages = f.messages.size
        assertFalse(f.swap().isCancelled)
        assertEquals(closedMessages, f.messages.size)
    }

    @Test fun `normal cancellation remains quiet for an already retired deletion`() = withPaper {
        val f = Fixture().apply { grant() }
        f.swap()
        f.click(Action.RIGHT_CLICK_AIR)
        f.wand.close()
        f.deletions.single().future.completeExceptionally(CompletionException(CancellationException("Wire world was retired")))
        f.drain()
        assertTrue(f.logs.isEmpty())
    }

    private class Fixture {
        val worldId = UUID.randomUUID()
        private val playerId = UUID.randomUUID()
        var owner = false
        var allowed = true
        var full = false
        var sneaking = false
        var eye = Location(null, 0.0, 66.5, 0.0, -90.0f, 0.0f)
        var reach = 4.5
        var eyeReads = 0
        var reachReads = 0
        var tool: ItemStack? = null
        var offHand: ItemStack = ItemStack(Material.AIR)
        private var blockX = 0
        private var blockY = 65
        private var blockZ = 0
        var world: World = worldProxy()
        val messages = mutableListOf<String>()
        val requests = mutableListOf<Request>()
        val deletions = mutableListOf<Deletion>()
        val logs = mutableListOf<LogRecord>()
        var immediateFailure: Throwable? = null
        var immediateDeleteFailure: Throwable? = null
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
                "getItemInOffHand" -> offHand
                else -> null
            }
        }
        private val reachAttribute = proxy<AttributeInstance> { name, _ ->
            assertTrue(owner)
            if (name == "getValue") reach else null
        }
        val player = proxy<Player> { name, args -> when (name) {
            "getScheduler" -> scheduler
            "getUniqueId" -> { assertTrue(owner); playerId }
            "getWorld" -> { assertTrue(owner); world }
            "getEyeLocation" -> { assertTrue(owner); eyeReads++; eye.clone().also { it.world = world } }
            "isSneaking" -> { assertTrue(owner); sneaking }
            "getAttribute" -> {
                assertTrue(owner)
                assertEquals(Attribute.BLOCK_INTERACTION_RANGE, args!![0])
                reachReads++
                reachAttribute
            }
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
        val wand = WireWandCommand(plugin,
            { worldId: UUID, identity: Any, start: WirePoint, end: WirePoint ->
                assertTrue(owner)
                immediateFailure?.let { throw it }
                CompletableFuture<WireSpanDefinition>().also { requests.add(Request(worldId, identity, start, end, it)) }
            },
            { worldId: UUID, identity: Any, ray: ModelRay ->
                assertTrue(owner)
                immediateDeleteFailure?.let { throw it }
                CompletableFuture<WireSpanDefinition?>().also { deletions.add(Deletion(worldId, identity, ray, it)) }
            },
        )

        fun worldProxy(): World = proxy { name, _ -> when (name) {
            "getUID" -> worldId
            "rayTraceBlocks" -> { rayCalls++; error("Wand must not read live blocks on another Folia region") }
            else -> null
        } }
        fun onOwner(action: () -> Unit) { owner = true; try { action() } finally { owner = false } }
        fun drain() { while (tasks.isNotEmpty()) onOwner { tasks.removeFirst().accept(null) } }
        fun grant() { wand.onCommand(player, command, "decorations", arrayOf("wand", "wire")); drain() }
        fun swap(cancelled: Boolean = false): PlayerSwapHandItemsEvent {
            val event = PlayerSwapHandItemsEvent(player, offHand, tool ?: ItemStack(Material.AIR))
            event.isCancelled = cancelled
            onOwner { wand.onSwapHands(event) }
            return event
        }
        fun click(action: Action, point: WirePoint? = null, item: ItemStack? = tool, hand: EquipmentSlot = EquipmentSlot.HAND,
                  packetPoint: WirePoint? = point, sneaking: Boolean = false,
                  face: BlockFace = BlockFace.NORTH, blockOrigin: Triple<Int, Int, Int>? = null): PlayerInteractEvent {
            this.sneaking = sneaking
            val clickedBlock = if (action == Action.LEFT_CLICK_BLOCK || action == Action.RIGHT_CLICK_BLOCK) {
                checkNotNull(point)
                blockX = blockOrigin?.first ?: floor(point.x).toInt()
                blockY = blockOrigin?.second ?: floor(point.y).toInt()
                blockZ = blockOrigin?.third ?: floor(point.z).toInt()
                block
            } else null
            val relative = if (action == Action.RIGHT_CLICK_BLOCK) packetPoint?.let {
                Vector(it.x - blockX, it.y - blockY, it.z - blockZ)
            } else null
            val event = PlayerInteractEvent(player, action, item, clickedBlock, face, hand, relative)
            onOwner { wand.onInteract(event) }
            return event
        }
    }

    private data class Request(val worldId: UUID, val identity: Any, val start: WirePoint, val end: WirePoint,
                               val future: CompletableFuture<WireSpanDefinition>) {
        fun succeed(id: String) { future.complete(WireSpanDefinition(id, "default", start, end)) }
    }

    private data class Deletion(val worldId: UUID, val identity: Any, val ray: ModelRay,
                                val future: CompletableFuture<WireSpanDefinition?>) {
        fun succeed(id: String) {
            future.complete(WireSpanDefinition(id, "default", WirePoint(0.0, 65.0, 0.0), WirePoint(1.0, 65.0, 0.0)))
        }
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
