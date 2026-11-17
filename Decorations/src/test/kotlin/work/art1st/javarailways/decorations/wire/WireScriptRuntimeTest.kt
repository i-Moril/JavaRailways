package work.art1st.javarailways.decorations.wire

import org.bukkit.Material
import org.graalvm.polyglot.PolyglotException
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import work.art1st.javarailways.bukkit.api.model.ItemAppearance
import work.art1st.javarailways.bukkit.api.model.ModelPart
import java.util.concurrent.CountDownLatch
import java.util.concurrent.ExecutionException
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException
import kotlin.math.ceil
import kotlin.math.hypot

class WireScriptRuntimeTest {
    @Test
    fun `actual default script aligns contact messenger and droppers on an inclined span`() {
        val start = WirePoint(10.0, 64.0, -20.0)
        val end = WirePoint(43.0, 68.0, 5.0)
        WireScriptRuntime(mapOf("default" to defaultSource())).use { runtime ->
            val parts = runtime.generate("default", start, end)
            val intervals = ceil(distance(start, end) / 5.0).toInt()
            val droppers = parts.takeLast(intervals + 1)
            val messenger = parts.subList(1, parts.size - droppers.size)
            assertPoint(start, endpoints(parts.first()).first)
            assertPoint(end, endpoints(parts.first()).second)
            assertEquals(Material.PAPER, parts.first().appearance().material())
            assertTrue(parts.all { it.appearance().itemModelKey() == "javarailways:wire_rod" })
            // The real client rod is 1/16 block across: scale must yield the intended diameter.
            for (part in listOf(parts.first()) + messenger) {
                assertEquals(0.04, part.scale().x() / 16, 1e-12)
                assertEquals(0.04, part.scale().z() / 16, 1e-12)
            }
            for (dropper in droppers) {
                assertEquals(0.02, dropper.scale().x() / 16, 1e-12)
                assertEquals(0.02, dropper.scale().z() / 16, 1e-12)
            }
            assertTrue(parts.size < ceil(distance(start, end) / 0.5).toInt())
            assertThrows(UnsupportedOperationException::class.java) { (parts as MutableList<ModelPart.Item>).clear() }

            val messengerEnds = messenger.map(::endpoints)
            assertPoint(WirePoint(start.x, start.y + 1.5, start.z), messengerEnds.first().first)
            assertPoint(WirePoint(end.x, end.y + 1.5, end.z), messengerEnds.last().second)
            for (index in 1 until messengerEnds.size) {
                assertPoint(messengerEnds[index - 1].second, messengerEnds[index].first)
            }
            // Quadratic midpoint deviation is its maximum chord error on every generated segment.
            for ((a, b) in messengerEnds) {
                val mid = WirePoint((a.x + b.x) / 2, (a.y + b.y) / 2, (a.z + b.z) / 2)
                val t = (mid.x - start.x) / (end.x - start.x)
                val curveY = start.y + (end.y - start.y) * t + 1.5 - 3 * t * (1 - t)
                assertTrue(curveY <= mid.y + 1e-9)
                assertTrue(mid.y - curveY <= 0.01 + 1e-9)
            }
            for ((index, dropper) in droppers.withIndex()) {
                val t = index.toDouble() / intervals
                val (a, b) = endpoints(dropper)
                assertPoint(WirePoint(start.x + (end.x - start.x) * t,
                    start.y + (end.y - start.y) * t, start.z + (end.z - start.z) * t), a)
                assertPoint(WirePoint(a.x, a.y + 1.5 - 3 * t * (1 - t), a.z), b)
                assertTrue(messengerEnds.any { distance(it.first, b) < 1e-9 || distance(it.second, b) < 1e-9 })
            }
        }
    }

    @Test
    fun `short spans subdivide by curvature and downward rods retain exact endpoint transforms`() {
        WireScriptRuntime(mapOf("default" to defaultSource())).use { runtime ->
            for ((start, end) in listOf(
                WirePoint(0.0, 70.0, 0.0) to WirePoint(1.0, 70.0, 0.0),
                WirePoint(1.0, 70.0, 2.0) to WirePoint(1.0, 60.0, 2.0),
                WirePoint(2.0, 71.0, 3.0) to WirePoint(-5.0, 65.0, -7.0),
            )) {
                val parts = runtime.generate("default", start, end)
                val (a, b) = endpoints(parts.first())
                assertPoint(start, a)
                assertPoint(end, b)
                assertTrue(parts.all { part ->
                    val pose = part.pose()
                    listOf(pose.x(), pose.y(), pose.z(), pose.rotationX(), pose.rotationY(), pose.rotationZ(), pose.rotationW(),
                        part.scale().x(), part.scale().y(), part.scale().z()).all(Double::isFinite)
                })
                if (distance(start, end) == 1.0) assertTrue(parts.size > 4)
            }
        }
    }

    @Test
    fun `captured sources and fresh realms preserve independent results including full appearance`() {
        val sources = mutableMapOf("custom" to """
            let calls = 0;
            function generate(start, end) {
                calls++;
                return [{position: start, rotation: {x: 0, y: 0, z: 0, w: 1},
                    scale: {x: 0.5, y: calls, z: 0.25},
                    item: {material: "PAPER", itemModelKey: "test:wire", customModelData: 25,
                        brightness: {block: 3, sky: 12}}}];
            }
        """.trimIndent())
        WireScriptRuntime(sources).use { runtime ->
            sources["custom"] = "throw new Error('changed after capture')"
            repeat(2) {
                val part = runtime.generate("custom", WirePoint(7.0, 9.0, 11.0), WirePoint(8.0, 9.0, 10.0)).single()
                assertEquals(7.0, part.pose().x())
                assertEquals(1.0, part.scale().y())
                assertEquals(0.5, part.scale().x())
                assertEquals(0.25, part.scale().z())
                assertEquals(25, part.appearance().customModelData())
                assertEquals(ItemAppearance.Brightness(3, 12), part.appearance().brightness())
                assertTrue(part.animations().isEmpty())
            }
        }
    }

    @Test
    fun `script errors retain source identity and cannot publish a partial result`() {
        val point = WirePoint(0.0, 0.0, 0.0)
        WireScriptRuntime(mapOf(
            "syntax" to "function generate( {",
            "missing" to "const value = 1;",
            "output" to "function generate() { return [{position: {x: 0, y: 0, z: 0}}]; }",
        )).use { runtime ->
            for (id in listOf("syntax", "missing", "output")) {
                val error = assertThrows(WireScriptException::class.java) { runtime.generate(id, point, point) }
                assertTrue(error.message!!.contains(id))
                assertNotNull(error.cause)
            }
            assertThrows(WireScriptException::class.java) { runtime.generate("unknown", point, point) }
        }
    }

    @Test
    fun `close cancels an executing infinite guest loop and rejects later generation`() {
        val runtime = WireScriptRuntime(mapOf("loop" to "function generate() { while (true) {} }"))
        val executor = Executors.newFixedThreadPool(2)
        val entered = CountDownLatch(1)
        try {
            val generation = executor.submit<List<ModelPart.Item>> {
                entered.countDown()
                runtime.generate("loop", WirePoint(0.0, 0.0, 0.0), WirePoint(1.0, 0.0, 0.0))
            }
            assertTrue(entered.await(5, TimeUnit.SECONDS))
            assertThrows(TimeoutException::class.java) { generation.get(1, TimeUnit.SECONDS) }
            val closing = executor.submit { runtime.close() }
            closing.get(5, TimeUnit.SECONDS)
            val error = assertThrows(ExecutionException::class.java) { generation.get(5, TimeUnit.SECONDS) }
            assertTrue(generateSequence(error.cause) { it.cause }.any { it is PolyglotException && it.isCancelled })
            runtime.close()
            assertThrows(IllegalStateException::class.java) {
                runtime.generate("loop", WirePoint(0.0, 0.0, 0.0), WirePoint(1.0, 0.0, 0.0))
            }
        } finally {
            runtime.close()
            executor.shutdownNow()
            assertTrue(executor.awaitTermination(5, TimeUnit.SECONDS))
        }
    }

    private fun defaultSource() = requireNotNull(javaClass.getResource("/wires/scripts/default.js")).readText()

    private fun endpoints(part: ModelPart.Item): Pair<WirePoint, WirePoint> {
        val pose = part.pose()
        val x = pose.rotationX(); val y = pose.rotationY(); val z = pose.rotationZ(); val w = pose.rotationW()
        val half = part.scale().y() / 2
        val dx = 2 * (x * y - z * w) * half
        val dy = (1 - 2 * (x * x + z * z)) * half
        val dz = 2 * (y * z + x * w) * half
        return WirePoint(pose.x() - dx, pose.y() - dy, pose.z() - dz) to
            WirePoint(pose.x() + dx, pose.y() + dy, pose.z() + dz)
    }

    private fun assertPoint(expected: WirePoint, actual: WirePoint) {
        assertEquals(expected.x, actual.x, 1e-9)
        assertEquals(expected.y, actual.y, 1e-9)
        assertEquals(expected.z, actual.z, 1e-9)
    }

    private fun distance(a: WirePoint, b: WirePoint) = hypot(hypot(a.x - b.x, a.y - b.y), a.z - b.z)

    companion object {
        @JvmStatic @BeforeAll
        fun bootstrapItems() = PaperItemTestSupport.ensureInitialized()
    }
}
