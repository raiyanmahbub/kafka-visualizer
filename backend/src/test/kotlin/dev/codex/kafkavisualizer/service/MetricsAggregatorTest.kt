package dev.codex.kafkavisualizer.service

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MetricsAggregatorTest {
    @Test
    fun `retains bounded samples and aggregates counters`() {
        val aggregator = MetricsAggregator(
            sampleRetentionPerTopic = 2,
            sampleMaxPayloadChars = 5,
            rateWindowMillis = 60_000L,
        )
        val now = System.currentTimeMillis()

        aggregator.recordConsumedMessage("topic-a", 0, 1, "k1", now - 3_000L, "abcdef", 10)
        aggregator.recordConsumedMessage("topic-a", 0, 2, "k2", now - 2_000L, "ghijkl", 12)
        aggregator.recordConsumedMessage("topic-a", 1, 3, "k3", now - 1_000L, "mnopqr", 14)

        val samples = aggregator.recentSamples("topic-a")
        assertEquals(2, samples.size)
        assertEquals("mnopq", samples.first().payloadPreview)

        val summary = aggregator.topicSummaries().single()
        assertEquals("topic-a", summary.topic)
        assertEquals(3, summary.totalMessageCount)
        assertEquals(2, summary.partitions.size)
        assertTrue(summary.ingressPerSecond > 0.0)
        assertTrue(summary.bytesPerSecond > 0.0)
    }
}
