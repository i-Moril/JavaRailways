package work.art1st.javarailways.decorations.wire

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.lang.reflect.InvocationTargetException
import java.nio.file.Files
import java.nio.file.Path
import java.util.UUID

class WireWorldCodecClassLoaderTest {
    @TempDir lateinit var directory: Path

    @Test fun `codec and disk store work with plugin Kotlin and host serialization class identities`() {
        val parent = javaClass.classLoader
        val plugin = WireKotlinLoader(parent)
        val hostFunction = Class.forName("kotlin.jvm.functions.Function1", true, parent)
        val pluginFunction = plugin.loadClass("kotlin.jvm.functions.Function1")
        assertNotSame(hostFunction, pluginFunction)
        assertSame(plugin, pluginFunction.classLoader)
        val hostJsonFactory = Class.forName("kotlinx.serialization.json.JsonKt", true, parent)
        assertSame(hostJsonFactory, plugin.loadClass(hostJsonFactory.name))
        assertSame(hostFunction, hostJsonFactory.methods.single { it.name == "Json" }.parameterTypes.last())

        // All values crossing reflection below are real production objects, not serializer stubs.
        val pointType = plugin.wireClass("WirePoint")
        val spanType = plugin.wireClass("WireSpanDefinition")
        val poleType = plugin.wireClass("WirePoleDefinition")
        val definitionType = plugin.wireClass("WireWorldDefinition")
        val codecType = plugin.wireClass("WireWorldCodec")
        val storeType = plugin.wireClass("WireWorldStore")
        assertSame(plugin, codecType.classLoader)
        val worldId = UUID.fromString("39d8f08e-633d-4b71-a132-bb7353aec43a")
        val pointConstructor = pointType.getConstructor(Double::class.javaPrimitiveType, Double::class.javaPrimitiveType, Double::class.javaPrimitiveType)
        val start = pointConstructor.newInstance(-23.125, 72.5, 42.75)
        val end = pointConstructor.newInstance(32.5, 75.125, -9.75)
        val foot = pointConstructor.newInstance(-25.625, 66.5, 42.75)
        val span = spanType.getConstructor(String::class.java, String::class.java, pointType, pointType)
            .newInstance("main line / 1", "custom shape", start, end)
        val pole = poleType.getConstructor(String::class.java, String::class.java, pointType, Double::class.javaPrimitiveType)
            .newInstance("north pole", "default", foot, -135.25)
        val definition = definitionType.getConstructor(UUID::class.java, Collection::class.java, Collection::class.java)
            .newInstance(worldId, listOf(span), listOf(pole))
        val codec = codecType.getField("INSTANCE").get(null)
        val encoded = codecType.getMethod("encode", definitionType).invoke(codec, definition) as String
        val decoded = codecType.getMethod("decode", String::class.java, UUID::class.java).invoke(codec, encoded, worldId)
        assertEquals(definition, decoded)

        val store = storeType.getConstructor(Path::class.java).newInstance(directory)
        val save = storeType.getMethod("save", definitionType)
        val load = storeType.getMethod("load", UUID::class.java)
        assertNull(load.invoke(store, worldId))
        save.invoke(store, definition)
        assertEquals(definition, load.invoke(store, worldId))
        val file = directory.resolve("worlds/$worldId.json")
        assertEquals(encoded, Files.readString(file))
        val damaged = "{broken author file"
        Files.writeString(file, damaged)
        assertInstanceOf(IllegalArgumentException::class.java,
            assertThrows(InvocationTargetException::class.java) { load.invoke(store, worldId) }.cause)
        assertEquals(damaged, Files.readString(file))
        assertInstanceOf(IllegalArgumentException::class.java,
            assertThrows(InvocationTargetException::class.java) { save.invoke(store, definition) }.cause)
        assertEquals(damaged, Files.readString(file))
    }

    /** Same dependency split as the affected server: owned Kotlin, inherited serialization. */
    private class WireKotlinLoader(parent: ClassLoader) : ClassLoader(parent) {
        fun wireClass(simpleName: String): Class<*> = loadClass("work.art1st.javarailways.decorations.wire.$simpleName")

        override fun loadClass(name: String, resolve: Boolean): Class<*> = synchronized(getClassLoadingLock(name)) {
            val loaded = findLoadedClass(name) ?: if (name.startsWith("kotlin.") || name.startsWith("work.art1st.javarailways.decorations.wire.")) {
                val bytes = requireNotNull(parent.getResourceAsStream(name.replace('.', '/') + ".class")) {
                    "Missing production class $name"
                }.use { it.readBytes() }
                defineClass(name, bytes, 0, bytes.size)
            } else super.loadClass(name, false)
            if (resolve) resolveClass(loaded)
            loaded
        }
    }
}
