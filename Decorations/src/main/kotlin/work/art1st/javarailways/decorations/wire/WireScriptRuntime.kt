package work.art1st.javarailways.decorations.wire

import org.bukkit.Material
import org.graalvm.polyglot.Context
import org.graalvm.polyglot.Engine
import org.graalvm.polyglot.EnvironmentAccess
import org.graalvm.polyglot.HostAccess
import org.graalvm.polyglot.PolyglotAccess
import org.graalvm.polyglot.Source
import org.graalvm.polyglot.Value
import org.graalvm.polyglot.io.IOAccess
import work.art1st.javarailways.bukkit.api.model.ItemAppearance
import work.art1st.javarailways.bukkit.api.model.ModelPart
import work.art1st.javarailways.bukkit.api.model.ModelPose
import work.art1st.javarailways.bukkit.api.model.ModelScale
import java.io.OutputStream

class WireScriptException(message: String, cause: Throwable? = null) : IllegalArgumentException(message, cause)

/** Captured static generators. Every call owns a fresh realm; returned item poses are world poses. */
class WireScriptRuntime(scripts: Map<String, String>) : AutoCloseable {
    private val engine = Engine.newBuilder()
        .out(OutputStream.nullOutputStream())
        .err(OutputStream.nullOutputStream())
        .build()
    private val sources = scripts.mapValues { (id, script) ->
        Source.newBuilder("js", """
            (() => {
                "use strict";
                $script
                if (typeof generate !== "function") {
                    throw new Error("wire script must define function generate(start, end)");
                }
                return generate;
            })()
        """.trimIndent(), "$id.js").cached(true).build()
    }
    private val lifecycle = Any()
    private val contexts = mutableSetOf<Context>()
    private var closed = false

    fun generate(scriptId: String, start: WirePoint, end: WirePoint): List<ModelPart.Item> {
        synchronized(lifecycle) { check(!closed) { "wire script runtime is closed" } }
        val source = sources[scriptId] ?: throw WireScriptException("unknown wire script '$scriptId'")
        val context = createContext()
        val accepted = synchronized(lifecycle) {
            if (closed) false else { contexts.add(context); true }
        }
        if (!accepted) {
            context.close(true)
            throw IllegalStateException("wire script runtime is closed")
        }
        try {
            // Guest-owned coordinate objects expose no Bukkit/host objects and cannot alter saved points.
            val point = context.eval("js", "(x, y, z) => Object.freeze({x, y, z})")
            val generate = context.eval(source)
            val result = generate.execute(
                point.execute(start.x, start.y, start.z),
                point.execute(end.x, end.y, end.z),
            )
            require(result.hasArrayElements()) { "generate(start, end) must return an array" }
            val parts = ArrayList<ModelPart.Item>()
            var index = 0L
            while (index < result.arraySize) {
                parts.add(decodeItem(result.getArrayElement(index), "parts[$index]"))
                index++
            }
            return java.util.List.copyOf(parts)
        } catch (error: Exception) {
            throw WireScriptException("wire script '$scriptId' failed: ${error.message}", error)
        } finally {
            try {
                // The output contract is synchronous: cancel pending guest jobs along with this realm.
                context.close(true)
            } finally {
                synchronized(lifecycle) { contexts.remove(context) }
            }
        }
    }

    override fun close() {
        val active = synchronized(lifecycle) {
            if (closed) return
            closed = true
            contexts.toList()
        }
        // No monitor spans guest execution or cancellation. Unload may cancel an infinite guest loop.
        var failure: Exception? = null
        for (context in active) {
            try { context.close(true) } catch (error: Exception) {
                if (failure == null) failure = error else failure.addSuppressed(error)
            }
        }
        try { engine.close(true) } catch (error: Exception) {
            if (failure == null) failure = error else failure.addSuppressed(error)
        }
        failure?.let { throw it }
    }

    private fun createContext(): Context = Context.newBuilder("js")
        .engine(engine)
        .allowHostAccess(HostAccess.NONE)
        .allowHostClassLookup { false }
        .allowCreateThread(false)
        .allowCreateProcess(false)
        .allowIO(IOAccess.NONE)
        .allowNativeAccess(false)
        .allowPolyglotAccess(PolyglotAccess.NONE)
        .allowEnvironmentAccess(EnvironmentAccess.NONE)
        .out(OutputStream.nullOutputStream())
        .err(OutputStream.nullOutputStream())
        .option("js.ecmascript-version", "2023")
        .option("js.unhandled-rejections", "throw")
        .build()

    private fun decodeItem(value: Value, path: String): ModelPart.Item {
        val position = member(value, "position", path)
        val rotation = member(value, "rotation", path)
        val scale = member(value, "scale", path)
        val item = member(value, "item", path)
        val brightness = optional(item, "brightness")?.let {
            ItemAppearance.Brightness(integer(it, "block", "$path.item.brightness"), integer(it, "sky", "$path.item.brightness"))
        }
        return ModelPart.Item(
            ModelPose(
                number(position, "x", "$path.position"), number(position, "y", "$path.position"), number(position, "z", "$path.position"),
                number(rotation, "x", "$path.rotation"), number(rotation, "y", "$path.rotation"),
                number(rotation, "z", "$path.rotation"), number(rotation, "w", "$path.rotation"),
            ),
            ModelScale(number(scale, "x", "$path.scale"), number(scale, "y", "$path.scale"), number(scale, "z", "$path.scale")),
            ItemAppearance(
                Material.valueOf(string(member(item, "material", "$path.item"), "$path.item.material")),
                optional(item, "itemModelKey")?.let { string(it, "$path.item.itemModelKey") },
                optional(item, "customModelData")?.let { integer(it, "$path.item.customModelData") },
                brightness,
            ),
            emptyList(),
        )
    }

    private fun member(value: Value, name: String, path: String): Value =
        optional(value, name) ?: throw IllegalArgumentException("$path.$name is required")

    private fun optional(value: Value, name: String): Value? =
        if (value.hasMembers()) value.getMember(name)?.takeUnless { it.isNull } else null

    private fun number(value: Value, name: String, path: String): Double {
        val component = member(value, name, path)
        require(component.isNumber) { "$path.$name must be a number" }
        return component.asDouble()
    }

    private fun integer(value: Value, name: String, path: String): Int = integer(member(value, name, path), "$path.$name")

    private fun integer(value: Value, path: String): Int {
        require(value.isNumber && value.fitsInInt()) { "$path must be an integer" }
        return value.asInt()
    }

    private fun string(value: Value, path: String): String {
        require(value.isString) { "$path must be a string" }
        return value.asString()
    }
}
