package dev.codex.kafkavisualizer.kafka

import dev.codex.kafkavisualizer.service.MetricsAggregator
import org.junit.jupiter.api.Disabled
import org.junit.jupiter.api.Test
import org.testcontainers.containers.KafkaContainer
import org.testcontainers.utility.DockerImageName
import kotlin.test.assertTrue

class KafkaGatewayIntegrationTest {
    @Test
    @Disabled("Requires Docker to execute")
    fun `fetches snapshot against kafka container`() {
        KafkaContainer(DockerImageName.parse("apache/kafka-native:3.8.0")).use { container ->
            container.start()

            val gateway = KafkaGateway(
                bootstrapServers = container.bootstrapServers,
                observedTopics = listOf("visualizer-events"),
                metricsAggregator = MetricsAggregator(10, 20),
            )

            val snapshot = gateway.fetchSnapshot()
            assertTrue(snapshot.brokers.isNotEmpty())
            gateway.close()
        }
    }
}
