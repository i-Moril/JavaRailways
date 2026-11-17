package work.art1st.javarailways.decorations.wire

import net.kyori.adventure.text.Component
import org.bukkit.FluidCollisionMode
import org.bukkit.Material
import org.bukkit.NamespacedKey
import org.bukkit.command.Command
import org.bukkit.command.CommandExecutor
import org.bukkit.command.CommandSender
import org.bukkit.command.TabCompleter
import org.bukkit.entity.Player
import org.bukkit.event.Event
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.block.Action
import org.bukkit.event.block.BlockBreakEvent
import org.bukkit.event.player.PlayerChangedWorldEvent
import org.bukkit.event.player.PlayerInteractEvent
import org.bukkit.event.player.PlayerQuitEvent
import org.bukkit.inventory.EquipmentSlot
import org.bukkit.inventory.ItemStack
import org.bukkit.persistence.PersistentDataType
import org.bukkit.plugin.IllegalPluginAccessException
import org.bukkit.plugin.Plugin
import java.util.UUID
import java.util.concurrent.CancellationException
import java.util.concurrent.CompletableFuture
import java.util.concurrent.CompletionException
import java.util.concurrent.CompletionStage
import java.util.logging.Level
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sqrt

/** Temporary two-point tool. Player state is read only by command/event/entity-owner callbacks. */
class WireWandCommand internal constructor(
    private val plugin: Plugin,
    private val createSpan: (UUID, Any, WirePoint, WirePoint) -> CompletionStage<WireSpanDefinition>,
) : CommandExecutor, TabCompleter, Listener, AutoCloseable {
    internal constructor(plugin: Plugin, runtime: () -> WireWorldRuntime?) : this(plugin, { worldId, identity, start, end ->
        runtime()?.createSpan(worldId, identity, start, end)
            ?: CompletableFuture.failedFuture(IllegalStateException("接触网尚未就绪。"))
    })

    private val marker = NamespacedKey(plugin, "wire_wand")
    private val lock = Any()
    private val selections = hashMapOf<UUID, Selection>()
    private var closed = false

    override fun onCommand(sender: CommandSender, command: Command, label: String, args: Array<out String>): Boolean {
        if (sender !is Player) {
            sender.sendMessage("该命令只能由玩家使用。")
            return true
        }
        val arguments = args.toList()
        sender.scheduler.run(plugin, { _ ->
            if (plugin.isEnabled && !isClosed()) giveWand(sender, label, arguments)
        }, null)
        return true
    }

    private fun giveWand(player: Player, label: String, args: List<String>) {
        if (!player.hasPermission(PERMISSION)) {
            player.sendMessage("你没有权限使用接触网选点工具。")
            return
        }
        if (args.size != 2 || !args[0].equals("wand", true) || !args[1].equals("wire", true)) {
            player.sendMessage("用法：/$label wand wire")
            return
        }
        val item = ItemStack(Material.BLAZE_ROD)
        item.editMeta { meta ->
            meta.displayName(Component.text("接触网选点工具"))
            meta.persistentDataContainer.set(marker, PersistentDataType.BYTE, 1.toByte())
        }
        if (player.inventory.addItem(item).isNotEmpty()) {
            player.sendMessage("背包已满，无法领取接触网选点工具。")
            return
        }
        player.sendMessage("已领取接触网选点工具：左键方块选起点，右键方块选终点并创建。")
    }

    @EventHandler
    fun onInteract(event: PlayerInteractEvent) {
        if (isClosed() || event.hand != EquipmentSlot.HAND || !isWand(event.item)) return
        event.setUseInteractedBlock(Event.Result.DENY)
        event.setUseItemInHand(Event.Result.DENY)
        if (event.action != Action.LEFT_CLICK_BLOCK && event.action != Action.RIGHT_CLICK_BLOCK) return
        val player = event.player
        if (!player.hasPermission(PERMISSION)) {
            player.sendMessage("你没有权限使用接触网选点工具。")
            return
        }
        val point = clickedPoint(event) ?: run {
            player.sendMessage("未能取得方块表面的点击位置，请重新瞄准。")
            return
        }
        val id = player.uniqueId
        val world = player.world
        val worldId = world.uid
        if (event.action == Action.LEFT_CLICK_BLOCK) {
            synchronized(lock) {
                if (closed) return
                selections[id] = Selection(worldId, world, point)
            }
            player.sendMessage("接触网起点：(${point.x}, ${point.y}, ${point.z})；右键选终点并创建。")
            return
        }
        val selection = synchronized(lock) { if (closed) null else selections[id] }
        if (selection == null) {
            player.sendMessage("请先左键方块选择接触网起点。")
            return
        }
        if (selection.worldIdentity !== world) {
            synchronized(lock) { if (selections[id] === selection) selections.remove(id) }
            player.sendMessage("起点不在当前世界，请重新左键选择。")
            return
        }
        if (selection.start == point) {
            player.sendMessage("起点和终点必须不同。")
            return
        }
        val accepted = synchronized(lock) {
            if (closed || selections[id] !== selection || selection.pending) false
            else { selection.pending = true; true }
        }
        if (!accepted) {
            player.sendMessage("接触网正在创建，请等待完成。")
            return
        }
        // Capture the thread-safe scheduler on the player owner; the completion reads no live Player state.
        val scheduler = player.scheduler
        val creation = try {
            createSpan(selection.worldId, selection.worldIdentity, selection.start, point)
        } catch (failure: Throwable) {
            logCreationFailure(selection, point, failure)
            complete(player, id, selection, null, failure)
            return
        }
        player.sendMessage("正在创建接触网……")
        creation.whenComplete { span, failure ->
            if (failure != null) logCreationFailure(selection, point, failure)
            if (isClosed()) return@whenComplete
            try {
                scheduler.run(plugin, { _ ->
                    if (plugin.isEnabled) complete(player, id, selection, span, failure)
                }, null)
            } catch (_: IllegalPluginAccessException) {
                // Disable can retire the plugin between the closed check and scheduling this completion.
            }
        }
    }

    private fun clickedPoint(event: PlayerInteractEvent): WirePoint? {
        val block = event.clickedBlock ?: return null
        if (event.action == Action.RIGHT_CLICK_BLOCK) {
            val point = event.interactionPoint ?: return null
            return WirePoint(point.x, point.y, point.z)
        }
        val eye = event.player.eyeLocation
        // LEFT_CLICK_BLOCK has no packet interactionPoint. Trace only its event block and precise shape.
        // The farthest cube corner bounds this block's ray interval without imposing a separate reach limit.
        fun furthest(axis: Double, blockAxis: Int) = max(abs(axis - blockAxis), abs(axis - (blockAxis + 1.0)))
        val dx = furthest(eye.x, block.x)
        val dy = furthest(eye.y, block.y)
        val dz = furthest(eye.z, block.z)
        val distance = Math.nextUp(sqrt(dx * dx + dy * dy + dz * dz))
        val hit = block.rayTrace(eye, eye.direction, distance, FluidCollisionMode.NEVER)?.hitPosition ?: return null
        return WirePoint(hit.x, hit.y, hit.z)
    }

    private fun complete(player: Player, id: UUID, selection: Selection, span: WireSpanDefinition?, failure: Throwable?) {
        val world = player.world
        val accepted = synchronized(lock) {
            if (closed || selections[id] !== selection) false
            else if (world !== selection.worldIdentity) {
                selections.remove(id)
                false
            } else {
                if (failure == null) selections.remove(id) else selection.pending = false
                true
            }
        }
        if (!accepted) return
        if (failure == null) {
            player.sendMessage("接触网已创建并保存：${checkNotNull(span).id}")
        } else {
            player.sendMessage("接触网创建失败，请重新右键选择终点重试。")
        }
    }

    private fun logCreationFailure(selection: Selection, end: WirePoint, failure: Throwable) {
        var cause = failure
        while (cause is CompletionException && cause.cause != null) cause = cause.cause!!
        if (cause is CancellationException) return
        plugin.logger.log(Level.WARNING,
            "Failed to create Decorations wire in world ${selection.worldId} from ${selection.start} to $end", failure)
    }

    @EventHandler
    fun onBlockBreak(event: BlockBreakEvent) {
        if (!isClosed() && isWand(event.player.inventory.itemInMainHand)) event.isCancelled = true
    }

    @EventHandler
    fun onQuit(event: PlayerQuitEvent) { forget(event.player.uniqueId) }

    @EventHandler
    fun onWorldChange(event: PlayerChangedWorldEvent) { forget(event.player.uniqueId) }

    private fun forget(id: UUID) { synchronized(lock) { selections.remove(id) } }

    private fun isWand(item: ItemStack?): Boolean = item?.type == Material.BLAZE_ROD &&
        item.itemMeta?.persistentDataContainer?.get(marker, PersistentDataType.BYTE) == 1.toByte()

    private fun isClosed(): Boolean = synchronized(lock) { closed }

    override fun onTabComplete(sender: CommandSender, command: Command, alias: String, args: Array<out String>): List<String> =
        when {
            sender !is Player -> emptyList()
            args.size == 1 -> listOf("wand").filter { it.startsWith(args[0], true) }
            args.size == 2 && args[0].equals("wand", true) -> listOf("wire").filter { it.startsWith(args[1], true) }
            else -> emptyList()
        }

    override fun close() {
        synchronized(lock) {
            closed = true
            selections.clear()
        }
    }

    private class Selection(val worldId: UUID, val worldIdentity: Any, val start: WirePoint, var pending: Boolean = false)

    companion object { const val PERMISSION = "decorations.wire-wand" }
}
