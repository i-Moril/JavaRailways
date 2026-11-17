package work.art1st.javarailways.decorations.wire

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.put
import java.nio.file.Files
import java.nio.file.NoSuchFileException
import java.nio.file.Path
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.nio.file.StandardCopyOption.REPLACE_EXISTING
import java.util.UUID

/** The current independent Decorations world document; no generated geometry is persisted. */
object WireWorldCodec {
    const val SCHEMA_VERSION = 1
    // Manual tree fields need no builder settings or plugin-loaded Kotlin callback into the host serializer.
    private val json = Json.Default

    fun encode(definition: WireWorldDefinition): String = json.encodeToString(JsonElement.serializer(), buildJsonObject {
        put("schemaVersion", SCHEMA_VERSION)
        put("worldId", definition.worldId.toString())
        put("spans", JsonArray(definition.spans.map { span -> buildJsonObject {
            put("id", span.id)
            put("script", span.script)
            put("start", point(span.start))
            put("end", point(span.end))
        } }))
        put("poles", JsonArray(definition.poles.map { pole -> buildJsonObject {
            put("id", pole.id)
            put("model", pole.model)
            put("position", point(pole.position))
            put("yawDegrees", pole.yawDegrees)
        } }))
    })

    fun decode(contents: String, expectedWorldId: UUID): WireWorldDefinition {
        val root = json.parseToJsonElement(contents).fields("$", setOf("schemaVersion", "worldId", "spans", "poles"))
        val version = root.getValue("schemaVersion") as? JsonPrimitive
        require(version != null && !version.isString && version.intOrNull == SCHEMA_VERSION) {
            "Unsupported wire world schemaVersion: ${root.getValue("schemaVersion")}"
        }
        val worldId = UUID.fromString(root.getValue("worldId").string("worldId"))
        require(worldId == expectedWorldId) { "Wire definitions belong to world $worldId, expected $expectedWorldId" }
        val spans = root.getValue("spans").elements("spans").mapIndexed { index, element ->
            val path = "spans[$index]"
            val fields = element.fields(path, setOf("id", "script", "start", "end"))
            WireSpanDefinition(
                fields.getValue("id").string("$path.id"),
                fields.getValue("script").string("$path.script"),
                fields.getValue("start").point("$path.start"),
                fields.getValue("end").point("$path.end")
            )
        }
        val poles = root.getValue("poles").elements("poles").mapIndexed { index, element ->
            val path = "poles[$index]"
            val fields = element.fields(path, setOf("id", "model", "position", "yawDegrees"))
            WirePoleDefinition(
                fields.getValue("id").string("$path.id"),
                fields.getValue("model").string("$path.model"),
                fields.getValue("position").point("$path.position"),
                fields.getValue("yawDegrees").number("$path.yawDegrees")
            )
        }
        return WireWorldDefinition(worldId, spans, poles)
    }

    private fun point(point: WirePoint): JsonObject = buildJsonObject {
        put("x", point.x); put("y", point.y); put("z", point.z)
    }

    private fun JsonElement.point(path: String): WirePoint {
        val fields = fields(path, setOf("x", "y", "z"))
        return WirePoint(fields.getValue("x").number("$path.x"), fields.getValue("y").number("$path.y"),
            fields.getValue("z").number("$path.z"))
    }

    private fun JsonElement.fields(path: String, expected: Set<String>): JsonObject {
        val fields = this as? JsonObject ?: throw IllegalArgumentException("$path must be an object")
        require(fields.keys == expected) {
            "$path fields differ: missing ${expected - fields.keys}, unknown ${fields.keys - expected}"
        }
        return fields
    }

    private fun JsonElement.elements(path: String): JsonArray = this as? JsonArray
        ?: throw IllegalArgumentException("$path must be an array")

    private fun JsonElement.string(path: String): String {
        val primitive = this as? JsonPrimitive
        require(primitive != null && primitive.isString) { "$path must be a string" }
        return primitive.content
    }

    private fun JsonElement.number(path: String): Double {
        val primitive = this as? JsonPrimitive
        val value = primitive?.takeUnless { it.isString }?.doubleOrNull
        require(value != null && value.isFinite()) { "$path must be a finite number" }
        return value
    }
}

/** Blocking worker-side IO. Missing is null; malformed/unreadable files throw and remain untouched. */
class WireWorldStore(dataFolder: Path) {
    private val worldsDirectory = dataFolder.resolve("worlds")
    private val lock = Any()

    fun load(worldId: UUID): WireWorldDefinition? = synchronized(lock) {
        val file = worldsDirectory.resolve("$worldId.json")
        val contents = try {
            Files.readString(file)
        } catch (_: NoSuchFileException) {
            return@synchronized null
        }
        WireWorldCodec.decode(contents, worldId)
    }

    /** Refuse to overwrite damaged author data; atomic replacement either succeeds or keeps the prior file. */
    fun save(definition: WireWorldDefinition): Unit = synchronized(lock) {
        val contents = WireWorldCodec.encode(definition)
        load(definition.worldId)
        Files.createDirectories(worldsDirectory)
        val file = worldsDirectory.resolve("${definition.worldId}.json")
        val staged = Files.createTempFile(worldsDirectory, ".${definition.worldId}-", ".tmp")
        var failure: Throwable? = null
        try {
            Files.writeString(staged, contents)
            Files.move(staged, file, ATOMIC_MOVE, REPLACE_EXISTING)
        } catch (error: Throwable) {
            failure = error
            throw error
        } finally {
            try {
                Files.deleteIfExists(staged)
            } catch (cleanup: Exception) {
                if (failure != null) failure.addSuppressed(cleanup) else throw cleanup
            }
        }
    }
}
