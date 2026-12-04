package work.art1st.javarailways.simpleatobukkit

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Test
import work.art1st.javarailways.core.api.util.plugin.PluginRegistry
import work.art1st.javarailways.simpleato.SimpleATOPlugin

class SimpleATOBukkitModuleTest {
    @Test
    fun `closing an installation only retires its own SimpleATO instance`() {
        val first = SimpleATOBukkitModule.install()
        try {
            SimpleATOBukkitModule.install().use {
                val current = SimpleATOPlugin.INSTANCE
                first.close()
                assertSame(current, PluginRegistry.plugins.single { it is SimpleATOPlugin })
            }
            assertFalse(PluginRegistry.plugins.any { it is SimpleATOPlugin })
        } finally {
            first.close()
        }
    }
}
