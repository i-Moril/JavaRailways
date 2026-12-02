package work.art1st.javarailways.decorations.wire

import net.kyori.adventure.text.Component
import org.bukkit.Material
import org.bukkit.NamespacedKey
import org.bukkit.attribute.Attribute
import org.bukkit.block.BlockFace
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
import org.bukkit.event.player.PlayerSwapHandItemsEvent
import org.bukkit.inventory.EquipmentSlot
import org.bukkit.inventory.ItemStack
import org.bukkit.persistence.PersistentDataType
import org.bukkit.plugin.IllegalPluginAccessException
import org.bukkit.plugin.Plugin
import work.art1st.javarailways.bukkit.api.model.ModelRay
import work.art1st.javarailways.bukkit.api.wand.WandModeSwitch
import java.util.UUID
import java.util.concurrent.CancellationException
import java.util.concurrent.CompletableFuture
import java.util.concurrent.CompletionException
import java.util.concurrent.CompletionStage
import java.util.logging.Level

/** Temporary continuous wire tool. Player state is read only by command/event/entity-owner callbacks. */
class WireWandCommand internal constructor(
    private val plugin: Plugin,
    private val createSpan: (UUID, Any, WirePoint, WirePoint) -> CompletionStage<WireSpanDefinition>,
    private val deleteSpan: (UUID, Any, ModelRay) -> CompletionStage<WireSpanDefinition?>,
) : CommandExecutor, TabCompleter, Listener, AutoCloseable {
    internal constructor(plugin: Plugin, runtime: () -> WireWorldRuntime?) : this(plugin,
        { worldId, identity, start, end ->
            runtime()?.createSpan(worldId, identity, start, end)
                ?: CompletableFuture.failedFuture(IllegalStateException("接触网尚未就绪。"))
        },
        { worldId, identity, ray ->
            runtime()?.deleteSpan(worldId, identity, ray)
                ?: CompletableFuture.failedFuture(IllegalStateException("接触网尚未就绪。"))
        },
    )

    private val marker = NamespacedKey(plugin, "wire_wand")
    private val lock = Any()
    private val selections = hashMapOf<UUID, ModeState>()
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
        player.sendMessage("已领取接触网选点工具：右键方块连续选点铺设，左键取消选择；只点击竖直侧面，选点吸附到方块中间竖线，接触线下缘贴齐方块底部。按 F 切换删除模式，右键线缆删除整跨，左键退出删除模式。")
    }

    @EventHandler
    fun onInteract(event: PlayerInteractEvent) {
        if (isClosed() || event.hand != EquipmentSlot.HAND || !isWand(event.item)) return
        event.setUseInteractedBlock(Event.Result.DENY)
        event.setUseItemInHand(Event.Result.DENY)
        if (event.action != Action.LEFT_CLICK_BLOCK && event.action != Action.LEFT_CLICK_AIR &&
            event.action != Action.RIGHT_CLICK_BLOCK && event.action != Action.RIGHT_CLICK_AIR) return
        val player = event.player
        if (!player.hasPermission(PERMISSION)) {
            player.sendMessage("你没有权限使用接触网选点工具。")
            return
        }
        val id = player.uniqueId
        if (event.action == Action.LEFT_CLICK_BLOCK || event.action == Action.LEFT_CLICK_AIR) {
            val previous = forget(id)
            player.sendMessage(if (previous is DeleteSelection) "已退出接触网删除模式；右键方块开始新的连续铺设。"
                else "已取消接触网选择；右键方块开始新的连续铺设。")
            return
        }
        val world = player.world
        val worldId = world.uid
        val state = synchronized(lock) { if (closed) return else selections[id] }
        if (state is DeleteSelection) {
            if (state.worldIdentity !== world) {
                synchronized(lock) { if (selections[id] === state) selections.remove(id) }
                player.sendMessage("删除模式不在当前世界，请重新按 F 切换。")
            } else delete(event, player, id, state)
            return
        }
        if (event.action != Action.RIGHT_CLICK_BLOCK) return
        val point = clickedPoint(event) ?: run {
            player.sendMessage(when (event.blockFace) {
                BlockFace.NORTH, BlockFace.SOUTH, BlockFace.EAST, BlockFace.WEST ->
                    "未能取得方块表面的点击位置，请重新瞄准。"
                else -> "请点击方块的竖直侧面，顶面和底面不能用于铺设。"
            })
            return
        }
        val selection = synchronized(lock) {
            if (closed) return
            (selections[id] as Selection?).also {
                if (it == null) selections[id] = Selection(worldId, world, point)
            }
        }
        if (selection == null) {
            player.sendMessage("接触网起点：(${point.x}, ${point.y}, ${point.z})；已对齐方块中间竖线和底部，右键继续铺设，左键取消。")
            return
        }
        if (selection.worldIdentity !== world) {
            synchronized(lock) { if (selections[id] === selection) selections.remove(id) }
            player.sendMessage("起点不在当前世界，请重新右键选择。")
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
            complete(player, id, selection, point, null, failure)
            return
        }
        player.sendMessage("正在创建接触网……")
        creation.whenComplete { span, failure ->
            if (failure != null) logCreationFailure(selection, point, failure)
            if (isClosed()) return@whenComplete
            try {
                scheduler.run(plugin, { _ ->
                    if (plugin.isEnabled) complete(player, id, selection, point, span, failure)
                }, null)
            } catch (_: IllegalPluginAccessException) {
                // Disable can retire the plugin between the closed check and scheduling this completion.
            }
        }
    }

    @EventHandler
    fun onSwapHands(event: PlayerSwapHandItemsEvent) {
        if (isClosed()) return
        WandModeSwitch.handle(event, ::isWand, ::switchMode)
    }

    private fun switchMode(player: Player) {
        if (!player.hasPermission(PERMISSION)) {
            player.sendMessage("你没有权限使用接触网选点工具。")
            return
        }
        val id = player.uniqueId
        val world = player.world
        val worldId = world.uid
        val deleting = synchronized(lock) {
            if (closed) return
            if (selections[id] is DeleteSelection && selections[id]?.worldIdentity === world) {
                selections.remove(id)
                false
            } else {
                selections[id] = DeleteSelection(worldId, world)
                true
            }
        }
        player.sendMessage(if (deleting) "已切换到接触网删除模式：瞄准线缆右键删除整跨，左键退出；按 F 切换铺设模式。"
            else "已切换到接触网铺设模式：右键方块开始新的连续铺设，左键取消选择。")
    }

    private fun delete(event: PlayerInteractEvent, player: Player, id: UUID, selection: DeleteSelection) {
        if (synchronized(lock) { selection.pending }) {
            player.sendMessage("接触网正在删除，请等待完成。")
            return
        }
        // Capture only player-owned state and the packet's block obstruction, never live block rays.
        val point = if (event.action == Action.RIGHT_CLICK_BLOCK) event.interactionPoint ?: run {
            player.sendMessage("未能取得方块表面的点击位置，请重新瞄准。")
            return
        } else null
        val eye = player.eyeLocation
        val direction = eye.direction.normalize()
        val reach = player.getAttribute(Attribute.BLOCK_INTERACTION_RANGE)!!.value
        val limit = if (point == null) reach else minOf(reach, point.distance(eye))
        if (limit <= 0.0) {
            player.sendMessage("未选中接触网，请瞄准线缆后右键重试；左键退出删除模式。")
            return
        }
        val ray = ModelRay(eye.x, eye.y, eye.z, direction.x, direction.y, direction.z, limit)
        val accepted = synchronized(lock) {
            if (closed || selections[id] !== selection || selection.pending) false
            else { selection.pending = true; true }
        }
        if (!accepted) return
        val scheduler = player.scheduler
        val deletion = try {
            deleteSpan(selection.worldId, selection.worldIdentity, ray)
        } catch (failure: Throwable) {
            logDeletionFailure(selection, ray, failure)
            completeDelete(player, id, selection, null, failure)
            return
        }
        player.sendMessage("正在删除接触网……")
        deletion.whenComplete { span, failure ->
            if (failure != null) logDeletionFailure(selection, ray, failure)
            if (isClosed()) return@whenComplete
            try {
                scheduler.run(plugin, { _ ->
                    if (plugin.isEnabled) completeDelete(player, id, selection, span, failure)
                }, null)
            } catch (_: IllegalPluginAccessException) {
                // Disable can retire the plugin between the closed check and scheduling this completion.
            }
        }
    }

    private fun completeDelete(player: Player, id: UUID, selection: DeleteSelection,
                               span: WireSpanDefinition?, failure: Throwable?) {
        val world = player.world
        val accepted = synchronized(lock) {
            if (closed || selections[id] !== selection) false
            else if (world !== selection.worldIdentity) {
                selections.remove(id)
                false
            } else {
                selection.pending = false
                true
            }
        }
        if (!accepted) return
        player.sendMessage(when {
            failure != null -> "接触网删除失败，请重新右键重试；左键退出删除模式。"
            span == null -> "未选中接触网，请瞄准线缆后右键重试；左键退出删除模式。"
            else -> "接触网已删除并保存：${span.id}；右键继续删除，左键退出删除模式。"
        })
    }

    private fun clickedPoint(event: PlayerInteractEvent): WirePoint? {
        val block = event.clickedBlock ?: return null
        val point = event.interactionPoint ?: return null
        // The clicked face fixes its inward middle plane; choose the nearer vertical side line.
        // Y is the requested lower edge. The runtime derives the actual contact centerline height.
        val x = block.x.toDouble()
        val y = block.y.toDouble()
        val z = block.z.toDouble()
        return when (event.blockFace) {
            BlockFace.NORTH, BlockFace.SOUTH ->
                WirePoint(x + if (point.x - x >= 0.5) 1.0 else 0.0, y, z + 0.5)
            BlockFace.EAST, BlockFace.WEST ->
                WirePoint(x + 0.5, y, z + if (point.z - z >= 0.5) 1.0 else 0.0)
            else -> null
        }
    }

    private fun complete(player: Player, id: UUID, selection: Selection, end: WirePoint,
                         span: WireSpanDefinition?, failure: Throwable?) {
        val world = player.world
        val accepted = synchronized(lock) {
            if (closed || selections[id] !== selection) false
            else if (world !== selection.worldIdentity) {
                selections.remove(id)
                false
            } else {
                if (failure == null) selections[id] = Selection(selection.worldId, selection.worldIdentity, end)
                else selection.pending = false
                true
            }
        }
        if (!accepted) return
        if (failure == null) {
            player.sendMessage("接触网已创建并保存：${checkNotNull(span).id}；终点已作为下一段起点，右键继续铺设，左键取消。")
        } else {
            player.sendMessage("接触网创建失败，请重新右键选择终点重试。")
        }
    }

    private fun logCreationFailure(selection: Selection, end: WirePoint, failure: Throwable) = logFailure(
        "Failed to create Decorations wire in world ${selection.worldId} from ${selection.start} to $end", failure)

    private fun logDeletionFailure(selection: DeleteSelection, ray: ModelRay, failure: Throwable) = logFailure(
        "Failed to delete Decorations wire in world ${selection.worldId} for $ray", failure)

    private fun logFailure(message: String, failure: Throwable) {
        var cause = failure
        while (cause is CompletionException && cause.cause != null) cause = cause.cause!!
        if (cause is CancellationException) return
        plugin.logger.log(Level.WARNING, message, failure)
    }

    @EventHandler
    fun onBlockBreak(event: BlockBreakEvent) {
        if (!isClosed() && isWand(event.player.inventory.itemInMainHand)) event.isCancelled = true
    }

    @EventHandler
    fun onQuit(event: PlayerQuitEvent) { forget(event.player.uniqueId) }

    @EventHandler
    fun onWorldChange(event: PlayerChangedWorldEvent) { forget(event.player.uniqueId) }

    private fun forget(id: UUID): ModeState? = synchronized(lock) { selections.remove(id) }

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

    private sealed class ModeState(val worldId: UUID, val worldIdentity: Any, var pending: Boolean = false)
    private class Selection(worldId: UUID, worldIdentity: Any, val start: WirePoint) : ModeState(worldId, worldIdentity)
    private class DeleteSelection(worldId: UUID, worldIdentity: Any) : ModeState(worldId, worldIdentity)

    companion object { const val PERMISSION = "decorations.wire-wand" }
}
