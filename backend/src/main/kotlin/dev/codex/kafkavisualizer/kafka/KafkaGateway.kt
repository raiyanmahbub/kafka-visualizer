package dev.codex.kafkavisualizer.kafka

import dev.codex.kafkavisualizer.domain.BrokerInfo
import dev.codex.kafkavisualizer.domain.ClusterSnapshot
import dev.codex.kafkavisualizer.domain.PartitionInfo
import dev.codex.kafkavisualizer.domain.TopicInfo
import dev.codex.kafkavisualizer.service.MetricsAggregator
import org.apache.kafka.clients.admin.AdminClient
import org.apache.kafka.clients.admin.AdminClientConfig
import org.apache.kafka.clients.admin.DescribeClusterResult
import org.apache.kafka.clients.consumer.ConsumerConfig
import org.apache.kafka.clients.consumer.ConsumerRecord
import org.apache.kafka.clients.consumer.KafkaConsumer
import org.apache.kafka.common.serialization.StringDeserializer
import java.time.Instant
import java.util.Properties

class KafkaGateway(
    bootstrapServers: String,
    private val observedTopics: List<String>,
    private val metricsAggregator: MetricsAggregator,
) : AutoCloseable {
    private val adminClient = AdminClient.create(
        Properties().apply {
            put(AdminClientConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers)
            put(AdminClientConfig.REQUEST_TIMEOUT_MS_CONFIG, "5000")
        }
    )

    private val consumer = KafkaConsumer<String, String>(
        Properties().apply {
            put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers)
            put(ConsumerConfig.GROUP_ID_CONFIG, "kafka-visualizer-observer")
            put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "latest")
            put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, "true")
            put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer::class.java.name)
            put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer::class.java.name)
        }
    )

    init {
        consumer.subscribe(observedTopics)
    }

    fun fetchSnapshot(): ClusterSnapshot {
        val describeCluster: DescribeClusterResult = adminClient.describeCluster()
        val brokers = describeCluster.nodes().get().map { node ->
            BrokerInfo(
                id = node.id(),
                host = node.host(),
                port = node.port(),
                rack = node.rack(),
            )
        }.sortedBy { it.id }

        val existingTopicNames = adminClient.listTopics().names().get()
        val topicDescriptions = adminClient.describeTopics(observedTopics.filter { it in existingTopicNames }).allTopicNames().get()
        val summariesByTopic = metricsAggregator.topicSummaries().associateBy { it.topic }

        val topics = observedTopics.sorted().map { topicName ->
            val topicSummary = summariesByTopic[topicName]
            val description = topicDescriptions[topicName]
            val partitions = description?.partitions()?.map { partition ->
                val partitionSummary = topicSummary?.partitions?.firstOrNull { it.partition == partition.partition() }
                PartitionInfo(
                    id = partition.partition(),
                    leaderBrokerId = partition.leader()?.id(),
                    replicaBrokerIds = partition.replicas().map { it.id() },
                    messageCount = partitionSummary?.totalMessageCount ?: 0,
                    ingressPerSecond = partitionSummary?.ingressPerSecond ?: 0.0,
                    egressPerSecond = partitionSummary?.egressPerSecond ?: 0.0,
                    bytesPerSecond = partitionSummary?.bytesPerSecond ?: 0.0,
                    lastSeenAt = partitionSummary?.lastSeenAt,
                )
            }?.sortedBy { it.id } ?: emptyList()

            TopicInfo(
                name = topicName,
                partitions = partitions,
                totalMessageCount = topicSummary?.totalMessageCount ?: 0,
                ingressPerSecond = topicSummary?.ingressPerSecond ?: 0.0,
                egressPerSecond = topicSummary?.egressPerSecond ?: 0.0,
                bytesPerSecond = topicSummary?.bytesPerSecond ?: 0.0,
                sampleCount = metricsAggregator.sampleCount(topicName),
            )
        }

        return ClusterSnapshot(
            brokers = brokers,
            topics = topics,
            generatedAt = Instant.now().toString(),
        )
    }

    fun pollRecords(timeoutMillis: Long): List<ConsumerRecord<String, String>> =
        consumer.poll(java.time.Duration.ofMillis(timeoutMillis)).iterator().asSequence().toList()

    override fun close() {
        consumer.close()
        adminClient.close()
    }
}
