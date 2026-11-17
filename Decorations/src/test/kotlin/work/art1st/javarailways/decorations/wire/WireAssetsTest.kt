package work.art1st.javarailways.decorations.wire

import org.bukkit.Material
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.io.TempDir
import work.art1st.javarailways.bukkit.api.model.ModelPart
import java.nio.file.Files
import java.nio.file.Path

class WireAssetsTest {
    @TempDir lateinit var directory: Path

    @Test fun `sources are captured once and catalog maps cannot change`() {
        val scriptsDirectory = Files.createDirectories(directory.resolve("wires/scripts"))
        val source = scriptsDirectory.resolve("custom shape.js")
        Files.writeString(source, "function generate(start,end) { return []; }")
        val assets = WireAssets.load(directory)
        Files.writeString(source, "changed after capture")
        assertEquals("function generate(start,end) { return []; }", assets.scripts.getValue("custom shape"))
        val mutable = assets.scripts.toMutableMap()
        val captured = WireAssets(mutable, assets.poles)
        mutable.clear()
        assertEquals(assets.scripts, captured.scripts)
        assertThrows<UnsupportedOperationException> { (assets.scripts as MutableMap).clear() }
        assertThrows<UnsupportedOperationException> { (assets.poles as MutableMap).clear() }
    }

    @Test fun `bundled pole is genuine ordinary geometry compiled by the public model compiler`() {
        val poleDirectory = Files.createDirectories(directory.resolve("wires/poles"))
        val source = requireNotNull(javaClass.getResourceAsStream("/wires/poles/default.yml")).use { it.readAllBytes() }
        Files.write(poleDirectory.resolve("default.yml"), source)
        val assets = WireAssets.load(directory)
        val pole = assets.poles.getValue("default")
        val parts = pole.definition().parts().map { it as ModelPart.Item }
        assertEquals(6, parts.size)
        assertTrue(parts.all { it.appearance().material() != Material.AIR && it.scale().x() > 0 && it.scale().y() > 0 && it.scale().z() > 0 })
        assertEquals(Material.IRON_BLOCK, parts[1].appearance().material())
        assertEquals(7.0, parts[1].scale().y())
        assertEquals(3.5, parts[1].pose().y())
        assertTrue(parts.any { it.pose().x() > 2.0 }, "pole has a real cantilever and insulator")
        assertTrue(pole.defaultScenes().isEmpty())
        Files.writeString(poleDirectory.resolve("default.yml"), "broken after capture")
        assertSame(pole, assets.poles.getValue("default"))
    }

    @Test fun `public compilation keeps complete scene and placement metadata and resolves captured model imports`() {
        val poleDirectory = Files.createDirectories(directory.resolve("wires/poles"))
        Files.writeString(poleDirectory.resolve("mast.yml"), """
            parts:
              - type: item_display
                item: {type: IRON_BLOCK}
                animations:
                  - name: lamp
                    scenes:
                      dark: {}
                      bright: {item: {type: SEA_LANTERN}}
            default: {lamp: dark}
            variants: {lit: {lamp: bright}}
            rail-placement:
              follow-rail-tilt: true
              presets:
                left: {offset: {x: 1.25}, rotation: {y: 45}}
        """.trimIndent())
        Files.writeString(poleDirectory.resolve("assembly.yml"), """
            parts:
              - import: mast
                offset: {y: 2.0}
            default: {lamp: bright}
        """.trimIndent())
        val assets = WireAssets.load(directory)
        val mast = assets.poles.getValue("mast")
        assertEquals(mapOf("lamp" to "dark"), mast.defaultScenes())
        assertEquals(mapOf("lamp" to "bright"), mast.variants().getValue("lit"))
        assertTrue(mast.placement().followReferenceTilt())
        assertEquals(1.25, mast.placement().presets().getValue("left").localPose().x())
        val assembly = assets.poles.getValue("assembly")
        assertEquals(mapOf("lamp" to "bright"), assembly.defaultScenes())
        assertEquals(2.0, (assembly.definition().parts().single() as ModelPart.Group).pose().y())
    }

    @Test fun `missing asset directories are empty while damaged captured input fails`() {
        val missing = WireAssets.load(directory)
        assertTrue(missing.scripts.isEmpty() && missing.poles.isEmpty())
        val poles = Files.createDirectories(directory.resolve("wires/poles"))
        val file = Files.writeString(poles.resolve("broken.yml"), "parts: []\ndefault: {}\n")
        assertTrue(assertThrows<IllegalArgumentException> { WireAssets.load(directory) }.message.orEmpty().contains("broken.yml"))
        assertEquals("parts: []\ndefault: {}\n", Files.readString(file))
        Files.delete(file)
        val scripts = Files.createDirectories(directory.resolve("wires/scripts"))
        Files.write(scripts.resolve("broken.js"), byteArrayOf(0xc3.toByte(), 0x28))
        assertThrows<java.nio.charset.CharacterCodingException> { WireAssets.load(directory) }
    }

    @Test fun `asset scanning preserves ordinary-file and directory boundaries`() {
        val scripts = Files.createDirectories(directory.resolve("wires/scripts"))
        val outside = Files.writeString(directory.resolve("outside.js"), "external")
        Files.createSymbolicLink(scripts.resolve("linked.js"), outside)
        assertThrows<IllegalArgumentException> { WireAssets.load(directory) }
        Files.delete(scripts.resolve("linked.js"))
        Files.delete(scripts)
        Files.createSymbolicLink(scripts, directory)
        assertThrows<IllegalArgumentException> { WireAssets.load(directory) }
    }

    companion object {
        @BeforeAll @JvmStatic fun initializeItems() { PaperItemTestSupport.ensureInitialized() }
    }
}
