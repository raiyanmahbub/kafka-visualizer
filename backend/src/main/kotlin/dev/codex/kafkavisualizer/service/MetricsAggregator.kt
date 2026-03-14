package dev.codex.kafkavisualizer.service

import dev.codex.kafkavisualizer.domain.MessageSample
import dev.codex.kafkavisualizer.domain.PartitionTrafficSummary
import dev.codex.kafkavisualizer.domain.TopicTrafficSummary
import java.time.Instant
import java.util.ArrayDeque
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.max

class MetricsAggregator(
    private val sampleRetentionPerTopic: Int,
    private val sampleMaxPayloadChars: Int,
    private val rateWindowMillis: Long = 10_000L,
) {
    private val topics = ConcurrentHashMap<String, TopicMetrics>()

    fun recordConsumedMessage(
        topic: String,
        partition: Int,
        offset: Long,
        key: String?,
        timestamp: Long,
        payload: String,
        sizeBytes: Int,
    ): MessageSample {
        val topicMetrics = topics.computeIfAbsent(topic) { TopicMetrics(sampleRetentionPerTopic) }
        val partitionMetrics = topicMetrics.partitions.computeIfAbsent(partition) { PartitionMetrics() }

        val now = Instant.ofEpochMilli(max(timestamp, System.currentTimeMillis()))
        val sample = MessageSample(
            topic = topic,
            partition = partition,
            offset = offset,
            key = key,
            timestamp = timestamp,
            sizeBytes = sizeBytes,
            payloadPreview = payload.take(sampleMaxPayloadChars),
        )

        topicMetrics.totalMessageCount.incrementAndGet()
        partitionMetrics.totalMessageCount.incrementAndGet()
        topicMetrics.recentBytes.add(now.toEpochMilli(), sizeBytes.toLong())
        topicMetrics.recentIngress.add(now.toEpochMilli(), 1)
        topicMetrics.recentEgress.add(now.toEpochMilli(), 1)
        partitionMetrics.recentBytes.add(now.toEpochMilli(), sizeBytes.toLong())
        partitionMetrics.recentIngress.add(now.toEpochMilli(), 1)
        partitionMetrics.recentEgress.add(now.toEpochMilli(), 1)
        partitionMetrics.lastSeenAt = now.toString()
        topicMetrics.addSample(sample)

        return sample
    }

    fun recentSamples(topic: String): List<MessageSample> = topics[topic]?.samples() ?: emptyList()

    fun topicSummaries(): List<TopicTrafficSummary> = topics.entries
        .sortedBy { it.key }
        .map { (topic, metrics) ->
            val partitions = metrics.partitions.entries
                .sortedBy { it.key }
                .map { (partition, partitionMetrics) ->
                    PartitionTrafficSummary(
                        partition = partition,
                        ingressPerSecond = partitionMetrics.recentIngress.ratePerSecond(rateWindowMillis),
                        egressPerSecond = partitionMetrics.recentEgress.ratePerSecond(rateWindowMillis),
                        bytesPerSecond = partitionMetrics.recentBytes.ratePerSecond(rateWindowMillis),
                        totalMessageCount = partitionMetrics.totalMessageCount.get(),
                        lastSeenAt = partitionMetrics.lastSeenAt,
                    )
                }

            TopicTrafficSummary(
                topic = topic,
                ingressPerSecond = metrics.recentIngress.ratePerSecond(rateWindowMillis),
                egressPerSecond = metrics.recentEgress.ratePerSecond(rateWindowMillis),
                bytesPerSecond = metrics.recentBytes.ratePerSecond(rateWindowMillis),
                totalMessageCount = metrics.totalMessageCount.get(),
                partitions = partitions,
            )
        }

    fun sampleCount(topic: String): Int = topics[topic]?.sampleCount() ?: 0

    private class TopicMetrics(retention: Int) {
        val totalMessageCount = AtomicLong(0)
        val partitions = ConcurrentHashMap<Int, PartitionMetrics>()
        val recentIngress = SlidingWindowCounter()
        val recentEgress = SlidingWindowCounter()
        val recentBytes = SlidingWindowCounter()
        private val samples = ArrayDeque<MessageSample>()
        private val sampleRetention = retention

        @Synchronized
        fun addSample(sample: MessageSample) {
            samples.addFirst(sample)
            while (samples.size > sampleRetention) {
                samples.removeLast()
            }
        }

        @Synchronized
        fun samples(): List<MessageSample> = samples.toList()

        @Synchronized
        fun sampleCount(): Int = samples.size
    }

    private class PartitionMetrics {
        val totalMessageCount = AtomicLong(0)
        val recentIngress = SlidingWindowCounter()
        val recentEgress = SlidingWindowCounter()
        val recentBytes = SlidingWindowCounter()
        @Volatile
        var lastSeenAt: String? = null
    }
}

private class SlidingWindowCounter {
    private val entries = ArrayDeque<Pair<Long, Long>>()
    private var total = 0L

    @Synchronized
    fun add(timestampMillis: Long, value: Long) {
        entries.addLast(timestampMillis to value)
        total += value
        purge(timestampMillis, Long.MAX_VALUE)
    }

    @Synchronized
    fun ratePerSecond(windowMillis: Long): Double {
        val now = System.currentTimeMillis()
        purge(now, windowMillis)
        return if (windowMillis == 0L) 0.0 else total.toDouble() / (windowMillis.toDouble() / 1000.0)
    }

    private fun purge(now: Long, windowMillis: Long) {
        while (entries.isNotEmpty()) {
            val (timestamp, value) = entries.first()
            val expired = if (windowMillis == Long.MAX_VALUE) false else now - timestamp > windowMillis
            if (!expired) {
                break
            }
            total -= value
            entries.removeFirst()
        }
    }
}

