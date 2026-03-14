package dev.codex.kafkavisualizer.domain

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class BrokerInfo(
    val id: Int,
    val host: String,
    val port: Int,
    val rack: String? = null,
)

@Serializable
data class PartitionInfo(
    val id: Int,
    val leaderBrokerId: Int?,
    val replicaBrokerIds: List<Int>,
    val messageCount: Long = 0,
    val ingressPerSecond: Double = 0.0,
    val egressPerSecond: Double = 0.0,
    val bytesPerSecond: Double = 0.0,
    val lastSeenAt: String? = null,
)

@Serializable
data class TopicInfo(
    val name: String,
    val partitions: List<PartitionInfo>,
    val totalMessageCount: Long = 0,
    val ingressPerSecond: Double = 0.0,
    val egressPerSecond: Double = 0.0,
    val bytesPerSecond: Double = 0.0,
    val sampleCount: Int = 0,
)

@Serializable
data class ClusterSnapshot(
    val brokers: List<BrokerInfo>,
    val topics: List<TopicInfo>,
    val generatedAt: String,
)

@Serializable
data class MessageSample(
    val topic: String,
    val partition: Int,
    val offset: Long,
    val key: String?,
    val timestamp: Long,
    val sizeBytes: Int,
    val payloadPreview: String,
)

@Serializable
data class TopicSamplesResponse(
    val topic: String,
    val samples: List<MessageSample>,
)

@Serializable
data class TopicTrafficSummary(
    val topic: String,
    val ingressPerSecond: Double,
    val egressPerSecond: Double,
    val bytesPerSecond: Double,
    val totalMessageCount: Long,
    val partitions: List<PartitionTrafficSummary>,
)

@Serializable
data class PartitionTrafficSummary(
    val partition: Int,
    val ingressPerSecond: Double,
    val egressPerSecond: Double,
    val bytesPerSecond: Double,
    val totalMessageCount: Long,
    val lastSeenAt: String? = null,
)

@Serializable
data class TrafficRateUpdateEvent(
    @SerialName("event_type") val eventType: String = "traffic_rate_update",
    val generatedAt: String,
    val topics: List<TopicTrafficSummary>,
)

@Serializable
data class TopologyUpdateEvent(
    @SerialName("event_type") val eventType: String = "topology_update",
    val snapshot: ClusterSnapshot,
)

@Serializable
data class MessageSampleEvent(
    @SerialName("event_type") val eventType: String = "message_sample",
    val sample: MessageSample,
)

@Serializable
data class HealthResponse(
    val status: String,
    val bootstrapServers: String,
    val observedTopics: List<String>,
)

