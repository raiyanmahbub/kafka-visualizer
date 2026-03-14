package dev.codex.kafkavisualizer

import dev.codex.kafkavisualizer.api.configureHttp
import dev.codex.kafkavisualizer.config.AppConfigLoader
import dev.codex.kafkavisualizer.kafka.KafkaGateway
import dev.codex.kafkavisualizer.service.ClusterStreamService
import dev.codex.kafkavisualizer.service.MetricsAggregator
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty

fun main() {
    val config = AppConfigLoader.load()
    val metricsAggregator = MetricsAggregator(
        sampleRetentionPerTopic = config.sampleRetentionPerTopic,
        sampleMaxPayloadChars = config.sampleMaxPayloadChars,
    )
    val kafkaGateway = KafkaGateway(
        bootstrapServers = config.kafkaBootstrapServers,
        observedTopics = config.observedTopics,
        metricsAggregator = metricsAggregator,
    )
    val clusterStreamService = ClusterStreamService(
        kafkaGateway = kafkaGateway,
        metricsAggregator = metricsAggregator,
        topologyRefreshSeconds = config.topologyRefreshSeconds,
    )

    clusterStreamService.start()

    val server = embeddedServer(Netty, port = 8080, host = "0.0.0.0") {
        configureHttp(config, kafkaGateway, metricsAggregator, clusterStreamService)
    }

    Runtime.getRuntime().addShutdownHook(
        Thread {
            clusterStreamService.close()
        }
    )

    server.start(wait = true)
}

