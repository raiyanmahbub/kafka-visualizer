package dev.codex.kafkavisualizer.config

import kotlin.test.Test
import kotlin.test.assertEquals

class AppConfigLoaderTest {
    @Test
    fun `loads defaults when environment is empty`() {
        val config = AppConfigLoader.load(emptyMap())

        assertEquals("localhost:9092", config.kafkaBootstrapServers)
        assertEquals(listOf("visualizer-events"), config.observedTopics)
        assertEquals(50, config.sampleRetentionPerTopic)
        assertEquals(240, config.sampleMaxPayloadChars)
        assertEquals(15L, config.topologyRefreshSeconds)
    }
}
