package work.art1st.javarailways.decorations.wire

import net.minecraft.SharedConstants
import net.minecraft.server.Bootstrap

/** Use the real cached Paper item registry, without importing host test fixtures. */
internal object PaperItemTestSupport {
    @Synchronized
    fun ensureInitialized() {
        SharedConstants.tryDetectVersion()
        Bootstrap.bootStrap()
    }
}
