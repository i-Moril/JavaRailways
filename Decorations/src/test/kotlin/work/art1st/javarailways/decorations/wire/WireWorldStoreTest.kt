package work.art1st.javarailways.decorations.wire

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import java.util.UUID

class WireWorldStoreTest {
    @TempDir lateinit var directory: Path
    private val worldId = UUID.fromString("39d8f08e-633d-4b71-a132-bb7353aec43a")

    private fun fixture() = WireWorldDefinition(
        worldId,
        listOf(WireSpanDefinition("main line / 1", "custom shape", WirePoint(-23.125, 72.5, 42.75), WirePoint(32.5, 75.125, -9.75))),
        listOf(WirePoleDefinition("north pole", "default", WirePoint(-25.625, 66.5, 42.75), -135.25))
    )

    @Test fun `fixed current document preserves exact free coordinates identities and yaw`() {
        val contents = """
            {"schemaVersion":1,"worldId":"$worldId",
             "spans":[{"id":"main line / 1","script":"custom shape",
                       "start":{"x":-23.125,"y":72.5,"z":42.75},"end":{"x":32.5,"y":75.125,"z":-9.75}}],
             "poles":[{"id":"north pole","model":"default","position":{"x":-25.625,"y":66.5,"z":42.75},"yawDegrees":-135.25}]}
        """.trimIndent()
        val definition = WireWorldCodec.decode(contents, worldId)
        assertEquals(fixture(), definition)
        val encoded = WireWorldCodec.encode(definition)
        assertEquals(JsonPrimitive(1), Json.parseToJsonElement(encoded).jsonObject["schemaVersion"])
        assertEquals(definition, WireWorldCodec.decode(encoded, worldId))
    }

    @Test fun `current decoder rejects missing unknown and mistyped fields without coercion`() {
        val base = """{"schemaVersion":1,"worldId":"$worldId","spans":[],"poles":[]}"""
        listOf(
            base.replace("\"schemaVersion\":1", "\"schemaVersion\":2"),
            base.replace("\"schemaVersion\":1", "\"schemaVersion\":\"1\""),
            base.replace("\"spans\":[]", "\"spans\":[],\"typo\":true"),
            base.replace(",\"poles\":[]", ""),
            base.replace("\"spans\":[]", "\"spans\":null"),
            base.replace("\"spans\":[]", "\"spans\":[{\"id\":1,\"script\":\"default\",\"start\":{\"x\":0,\"y\":0,\"z\":0},\"end\":{\"x\":1,\"y\":1,\"z\":1}}]"),
            base.replace("\"poles\":[]", "\"poles\":[{\"id\":\"p\",\"model\":\"default\",\"position\":{\"x\":0,\"y\":0,\"z\":0},\"yawDegrees\":\"0\"}]")
        ).forEach { invalid -> assertThrows<IllegalArgumentException>(invalid) { WireWorldCodec.decode(invalid, worldId) } }
        assertThrows<IllegalArgumentException> { WireWorldCodec.decode(base, UUID.randomUUID()) }
        val encoded = WireWorldCodec.encode(fixture())
        val firstCoordinate = Regex(""""x"\s*:\s*-23\.125""")
        listOf(
            firstCoordinate.replaceFirst(encoded, "\"x\":\"-23.125\""),
            firstCoordinate.replaceFirst(encoded, "\"x\":1e309"),
            firstCoordinate.replaceFirst(encoded, "\"x\":-23.125,\"unexpected\":1"),
            Regex(""""x"\s*:\s*-23\.125\s*,""").replaceFirst(encoded, "")
        ).forEach { invalid ->
            assertNotEquals(encoded, invalid)
            assertThrows<IllegalArgumentException>(invalid) { WireWorldCodec.decode(invalid, worldId) }
        }
    }

    @Test fun `definition collections are immutable snapshots and IDs are unambiguous per kind`() {
        val span = fixture().spans.single()
        val pole = fixture().poles.single()
        val spans = mutableListOf(span)
        val poles = mutableListOf(pole)
        val definition = WireWorldDefinition(worldId, spans, poles)
        spans.clear()
        poles.clear()
        assertEquals(fixture(), definition)
        assertThrows<UnsupportedOperationException> { (definition.spans as MutableList).clear() }
        assertThrows<UnsupportedOperationException> { (definition.poles as MutableList).clear() }
        assertThrows<IllegalArgumentException> { WireWorldDefinition(worldId, listOf(span, span), emptyList()) }
        assertThrows<IllegalArgumentException> { WireWorldDefinition(worldId, emptyList(), listOf(pole, pole)) }
        assertThrows<IllegalArgumentException> { WirePoint(Double.NaN, 0.0, 0.0) }
        assertThrows<IllegalArgumentException> { pole.copy(yawDegrees = Double.POSITIVE_INFINITY) }
    }

    @Test fun `missing world stays absent while a saved definition round trips and atomically replaces`() {
        val store = WireWorldStore(directory)
        assertNull(store.load(worldId))
        assertFalse(Files.exists(directory.resolve("worlds")))
        store.save(fixture())
        assertEquals(fixture(), store.load(worldId))
        val changed = WireWorldDefinition(worldId, fixture().spans, listOf(fixture().poles.single().copy(yawDegrees = 21.75)))
        store.save(changed)
        assertEquals(changed, WireWorldStore(directory).load(worldId))
        Files.list(directory.resolve("worlds")).use { files ->
            assertEquals(listOf("$worldId.json"), files.map { it.fileName.toString() }.toList())
        }
    }

    @Test fun `malformed and wrong-world files remain byte identical after load or save failure`() {
        val store = WireWorldStore(directory)
        val worlds = Files.createDirectories(directory.resolve("worlds"))
        val file = worlds.resolve("$worldId.json")
        listOf("{broken author file", WireWorldCodec.encode(fixture()).replace(worldId.toString(), UUID.randomUUID().toString()))
            .forEach { damaged ->
                Files.writeString(file, damaged)
                assertThrows<IllegalArgumentException> { store.load(worldId) }
                assertEquals(damaged, Files.readString(file))
                assertThrows<IllegalArgumentException> { store.save(fixture()) }
                assertEquals(damaged, Files.readString(file))
                Files.list(worlds).use { files -> assertEquals(1L, files.count()) }
            }
    }

    @Test fun `unreadable file is an error rather than absent data`() {
        Files.createDirectories(directory.resolve("worlds/$worldId.json"))
        assertThrows<java.io.IOException> { WireWorldStore(directory).load(worldId) }
    }
}
