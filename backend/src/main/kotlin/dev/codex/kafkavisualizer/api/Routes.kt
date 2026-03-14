package dev.codex.kafkavisualizer.api

import dev.codex.kafkavisualizer.config.AppConfig
import dev.codex.kafkavisualizer.domain.HealthResponse
import dev.codex.kafkavisualizer.domain.MessageSampleEvent
import dev.codex.kafkavisualizer.domain.TopologyUpdateEvent
import dev.codex.kafkavisualizer.domain.TopicSamplesResponse
import dev.codex.kafkavisualizer.domain.TrafficRateUpdateEvent
import dev.codex.kafkavisualizer.kafka.KafkaGateway
import dev.codex.kafkavisualizer.service.ClusterStreamService
import dev.codex.kafkavisualizer.service.MetricsAggregator
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.Application
import io.ktor.server.application.call
import io.ktor.server.application.install
import io.ktor.server.plugins.callloging.CallLogging
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.request.path
import io.ktor.server.response.respond
import io.ktor.server.routing.get
import io.ktor.server.routing.routing
import io.ktor.server.websocket.WebSockets
import io.ktor.server.websocket.webSocket
import io.ktor.websocket.Frame
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.serialization.json.Json

fun Application.configureHttp(
    appConfig: AppConfig,
    kafkaGateway: KafkaGateway,
    metricsAggregator: MetricsAggregator,
    clusterStreamService: ClusterStreamService,
) {
    install(CallLogging) {
        filter { call -> call.request.path().startsWith("/api") || call.request.path().startsWith("/ws") }
    }
    install(ContentNegotiation) {
        json(Json { prettyPrint = false; ignoreUnknownKeys = true })
    }
    install(WebSockets)

    routing {
        get("/api/health") {
            call.respond(
                HealthResponse(
                    status = "ok",
                    bootstrapServers = appConfig.kafkaBootstrapServers,
                    observedTopics = appConfig.observedTopics,
                )
            )
        }

        get("/api/cluster") {
            call.respond(kafkaGateway.fetchSnapshot())
        }

        get("/api/topics/{topic}/messages") {
            val topic = call.parameters["topic"] ?: return@get call.respond(TopicSamplesResponse("", emptyList()))
            call.respond(
                TopicSamplesResponse(
                    topic = topic,
                    samples = metricsAggregator.recentSamples(topic),
                )
            )
        }

        webSocket("/ws/stream") {
            lateinit var job: Job
            val json = Json { prettyPrint = false; ignoreUnknownKeys = true }
            job = clusterStreamService.events.onEach { event ->
                val payload = when (event) {
                    is TopologyUpdateEvent -> json.encodeToString(TopologyUpdateEvent.serializer(), event)
                    is TrafficRateUpdateEvent -> json.encodeToString(TrafficRateUpdateEvent.serializer(), event)
                    is MessageSampleEvent -> json.encodeToString(MessageSampleEvent.serializer(), event)
                    else -> null
                }
                if (payload != null) {
                    outgoing.send(Frame.Text(payload))
                }
            }.launchIn(this)

            try {
                for (frame in incoming) {
                    if (frame is Frame.Close) {
                        break
                    }
                }
            } finally {
                job.cancel()
            }
        }
    }
}
