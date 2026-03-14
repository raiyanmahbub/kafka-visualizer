package dev.codex.kafkavisualizer.service

import dev.codex.kafkavisualizer.domain.MessageSampleEvent
import dev.codex.kafkavisualizer.domain.TopologyUpdateEvent
import dev.codex.kafkavisualizer.domain.TrafficRateUpdateEvent
import dev.codex.kafkavisualizer.kafka.KafkaGateway
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.launch
import java.time.Instant

class ClusterStreamService(
    private val kafkaGateway: KafkaGateway,
    private val metricsAggregator: MetricsAggregator,
    private val topologyRefreshSeconds: Long,
) : AutoCloseable {
    private val logger = KotlinLogging.logger {}
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _events = MutableSharedFlow<Any>(extraBufferCapacity = 512)
    val events: SharedFlow<Any> = _events

    fun start() {
        scope.launch {
            while (true) {
                try {
                    kafkaGateway.fetchSnapshot().let { snapshot ->
                        _events.emit(TopologyUpdateEvent(snapshot = snapshot))
                    }
                } catch (exception: Exception) {
                    logger.warn(exception) { "Failed to refresh cluster topology" }
                }
                delay(topologyRefreshSeconds * 1000L)
            }
        }

        scope.launch {
            while (true) {
                try {
                    kafkaGateway.pollRecords(1000L).forEach { record ->
                        val sample = metricsAggregator.recordConsumedMessage(
                            topic = record.topic(),
                            partition = record.partition(),
                            offset = record.offset(),
                            key = record.key(),
                            timestamp = record.timestamp(),
                            payload = record.value() ?: "",
                            sizeBytes = (record.serializedValueSize().coerceAtLeast(0) + record.serializedKeySize().coerceAtLeast(0)),
                        )
                        _events.tryEmit(MessageSampleEvent(sample = sample))
                    }
                    _events.tryEmit(
                        TrafficRateUpdateEvent(
                            generatedAt = Instant.now().toString(),
                            topics = metricsAggregator.topicSummaries(),
                        )
                    )
                } catch (exception: Exception) {
                    logger.warn(exception) { "Failed to poll Kafka records" }
                    delay(1000L)
                }
            }
        }
    }

    override fun close() {
        scope.cancel()
        kafkaGateway.close()
    }
}

