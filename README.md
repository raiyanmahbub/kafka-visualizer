# Kafka Visualizer

Local Kafka visualizer for exploring brokers, topics, partitions, traffic rates, and sampled messages with a Kotlin/Ktor backend and React frontend.

## Stack

- Backend: Kotlin, Ktor, Kafka clients, coroutines
- Frontend: React, Vite, TypeScript, React Flow
- Local runtime: Docker Compose with Kafka in KRaft mode

## Quick start

```bash
docker compose up --build
```

Open:

- Frontend: `http://localhost:5173`
- Backend health: `http://localhost:8080/api/health`
- Kafka from host tools: `localhost:9094`

## Services

- `kafka`: single-node Kafka cluster in KRaft mode
- `backend`: metadata observer and streaming API
- `frontend`: graph UI and detail panels
- `traffic-generator`: seeded demo traffic for a topic with multiple partitions

## Backend API

- `GET /api/health`
- `GET /api/cluster`
- `GET /api/topics/{topic}/messages`
- `WS /ws/stream`

WebSocket events:

- `topology_update`
- `traffic_rate_update`
- `message_sample`

## Local development

The current shell environment used to build this repo did not have Java, Node, Gradle, or Docker installed, so runtime verification could not be executed here. The project is configured for standard local tools:

- Backend: JDK 21 and Gradle 8.7+
- Frontend: Node 20+
- Docker Compose for the full stack

Example local commands:

```bash
cd backend && gradle test
cd frontend && npm install && npm test
docker compose up --build
```

## Notes

- Message previews are truncated and retained in memory only.
- The app visualizes topic activity by observing configured topics, not by tracing every Kafka client in the cluster.
- The data model supports multiple brokers, even though the default Compose setup runs a single broker.
