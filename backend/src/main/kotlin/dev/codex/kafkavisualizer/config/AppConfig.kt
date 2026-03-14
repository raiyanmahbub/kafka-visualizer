package dev.codex.kafkavisualizer.config

data class AppConfig(
    val kafkaBootstrapServers: String,
    val observedTopics: List<String>,
    val sampleRetentionPerTopic: Int,
    val sampleMaxPayloadChars: Int,
    val topologyRefreshSeconds: Long,
)

object AppConfigLoader {
    fun load(environment: Map<String, String> = System.getenv()): AppConfig {
        val observedTopics = environment["APP_KAFKA_OBSERVED_TOPICS"]
            ?.split(",")
            ?.map(String::trim)
            ?.filter(String::isNotEmpty)
            ?.takeIf { it.isNotEmpty() }
            ?: listOf("visualizer-events")

        return AppConfig(
            kafkaBootstrapServers = environment["APP_KAFKA_BOOTSTRAP_SERVERS"] ?: "localhost:9092",
            observedTopics = observedTopics,
            sampleRetentionPerTopic = environment["APP_SAMPLE_RETENTION_PER_TOPIC"]?.toIntOrNull() ?: 50,
            sampleMaxPayloadChars = environment["APP_SAMPLE_MAX_PAYLOAD_CHARS"]?.toIntOrNull() ?: 240,
            topologyRefreshSeconds = environment["APP_TOPOLOGY_REFRESH_SECONDS"]?.toLongOrNull() ?: 15L,
        )
    }
}

