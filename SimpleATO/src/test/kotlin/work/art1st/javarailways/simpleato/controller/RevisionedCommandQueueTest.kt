package work.art1st.javarailways.simpleato.controller

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

class RevisionedCommandQueueTest {
    @Test
    fun `revisioned queue assigns ordered revisions across producers`() {
        val queue = RevisionedCommandQueue<Int>()
        val executor = Executors.newFixedThreadPool(4)
        val start = CountDownLatch(1)
        try {
            val futures = (0 until 100).map { value ->
                executor.submit<Long> {
                    start.await()
                    queue.enqueue(value).revision
                }
            }
            start.countDown()
            futures.forEach { it.get(5, TimeUnit.SECONDS) }

            val revisions = queue.drain().map { it.revision }
            assertEquals((0L until 100L).toList(), revisions)
        } finally {
            executor.shutdownNow()
        }
    }

    @Test
    fun `revisioned queue rejects stale commands and drains in order`() {
        val queue = RevisionedCommandQueue<String>()

        assertEquals(CommandOfferResult.ACCEPTED, queue.offer(2L, "mission-2"))
        assertEquals(CommandOfferResult.STALE, queue.offer(1L, "mission-1"))
        val generated = queue.enqueue("hold")
        assertEquals(3L, generated.revision)

        val drained = queue.drain()
        assertEquals(listOf(2L, 3L), drained.map { it.revision })
        assertEquals(listOf("mission-2", "hold"), drained.map { it.command })
        assertEquals(3L, queue.latestDrainedRevision)
        assertEquals(0, queue.pendingCount)
        assertTrue(queue.drain().isEmpty())
    }
}
