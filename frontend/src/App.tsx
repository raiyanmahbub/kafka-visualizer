import { useEffect, useMemo, useState } from "react";
import type { Edge, Node } from "@xyflow/react";
import { ClusterGraph } from "./components/ClusterGraph";
import { DetailPanel } from "./components/DetailPanel";
import { MessagePanel } from "./components/MessagePanel";
import { createStreamSocket, fetchClusterSnapshot, fetchTopicSamples } from "./api";
import { buildGraph } from "./graph";
import type { ClusterSnapshot, MessageSample, Selection, StreamEvent, TopicInfo, TopicTrafficSummary } from "./types";

function applyTrafficUpdate(snapshot: ClusterSnapshot | null, traffic: TopicTrafficSummary[]): ClusterSnapshot | null {
  if (!snapshot) return null;

  return {
    ...snapshot,
    topics: snapshot.topics.map((topic) => {
      const topicUpdate = traffic.find((entry) => entry.topic === topic.name);
      if (!topicUpdate) return topic;

      return {
        ...topic,
        ingressPerSecond: topicUpdate.ingressPerSecond,
        egressPerSecond: topicUpdate.egressPerSecond,
        bytesPerSecond: topicUpdate.bytesPerSecond,
        totalMessageCount: topicUpdate.totalMessageCount,
        partitions: topic.partitions.map((partition) => {
          const partitionUpdate = topicUpdate.partitions.find((entry) => entry.partition === partition.id);
          if (!partitionUpdate) return partition;
          return {
            ...partition,
            ingressPerSecond: partitionUpdate.ingressPerSecond,
            egressPerSecond: partitionUpdate.egressPerSecond,
            bytesPerSecond: partitionUpdate.bytesPerSecond,
            messageCount: partitionUpdate.totalMessageCount,
            lastSeenAt: partitionUpdate.lastSeenAt,
          };
        }),
      };
    }),
  };
}

function selectionFromNodeId(nodeId: string): Selection {
  if (nodeId.startsWith("broker-")) {
    return { type: "broker", brokerId: Number(nodeId.replace("broker-", "")) };
  }
  if (nodeId.startsWith("topic-")) {
    return { type: "topic", topicName: nodeId.replace("topic-", "") };
  }
  if (nodeId.startsWith("partition-")) {
    const prefix = "partition-";
    const raw = nodeId.slice(prefix.length);
    const splitIndex = raw.lastIndexOf("-");
    return {
      type: "partition",
      topicName: raw.slice(0, splitIndex),
      partitionId: Number(raw.slice(splitIndex + 1)),
    };
  }
  return null;
}

function selectedTopicName(selection: Selection): string | null {
  if (!selection || selection.type === "broker") return null;
  return selection.topicName;
}

export default function App() {
  const [snapshot, setSnapshot] = useState<ClusterSnapshot | null>(null);
  const [samples, setSamples] = useState<MessageSample[]>([]);
  const [selection, setSelection] = useState<Selection>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [showSamples, setShowSamples] = useState(true);
  const [topicFilter, setTopicFilter] = useState("all");
  const [connectionState, setConnectionState] = useState("connecting");
  const [reconnectToken, setReconnectToken] = useState(0);

  useEffect(() => {
    let cancelled = false;
    fetchClusterSnapshot()
      .then((result) => {
        if (!cancelled) setSnapshot(result);
      })
      .catch((reason) => {
        if (!cancelled) setError(reason instanceof Error ? reason.message : "Failed to load cluster snapshot");
      })
      .finally(() => {
        if (!cancelled) setLoading(false);
      });

    return () => {
      cancelled = true;
    };
  }, []);

  useEffect(() => {
    let reconnectTimer: number | undefined;
    const socket = createStreamSocket();
    socket.onopen = () => setConnectionState("connected");
    socket.onerror = () => setConnectionState("error");
    socket.onclose = () => {
      setConnectionState("disconnected");
      reconnectTimer = window.setTimeout(() => {
        setReconnectToken((current) => current + 1);
      }, 2000);
    };
    socket.onmessage = (message) => {
      const event = JSON.parse(message.data) as StreamEvent;
      if (event.event_type === "topology_update") {
        setSnapshot(event.snapshot);
      }
      if (event.event_type === "traffic_rate_update") {
        setSnapshot((current) => applyTrafficUpdate(current, event.topics));
      }
      if (event.event_type === "message_sample") {
        setSamples((current) => [event.sample, ...current].slice(0, 100));
      }
    };

    return () => {
      if (reconnectTimer) {
        window.clearTimeout(reconnectTimer);
      }
      socket.close();
    };
  }, [reconnectToken]);

  useEffect(() => {
    const topicName = selectedTopicName(selection);
    if (!topicName) return;

    fetchTopicSamples(topicName)
      .then((response) => setSamples(response.samples))
      .catch(() => undefined);
  }, [selection]);

  const visibleTopics: TopicInfo[] = useMemo(() => {
    if (!snapshot) return [];
    return topicFilter === "all" ? snapshot.topics : snapshot.topics.filter((topic) => topic.name === topicFilter);
  }, [snapshot, topicFilter]);

  const filteredSnapshot = useMemo<ClusterSnapshot>(
    () => snapshot ? { ...snapshot, topics: visibleTopics } : { brokers: [], topics: [], generatedAt: "" },
    [snapshot, visibleTopics],
  );

  const selectedTopic = selectedTopicName(selection);
  const visibleSamples = useMemo(
    () => !showSamples ? [] : (selectedTopic ? samples.filter((sample) => sample.topic === selectedTopic) : samples),
    [samples, selectedTopic, showSamples],
  );

  const graph = useMemo<{ nodes: Node[]; edges: Edge[] }>(
    () => buildGraph(filteredSnapshot, selection),
    [filteredSnapshot, selection],
  );

  return (
    <main className="app-shell">
      <header className="hero">
        <div>
          <p className="eyebrow">Local Kafka Visualizer</p>
          <h1>Watch topic and partition flow in real time.</h1>
        </div>
        <div className="hero-actions">
          <span className={`status-pill status-${connectionState}`}>{connectionState}</span>
          <label className="toggle">
            <input checked={showSamples} onChange={(event) => setShowSamples(event.target.checked)} type="checkbox" />
            Show samples
          </label>
          <select value={topicFilter} onChange={(event) => setTopicFilter(event.target.value)}>
            <option value="all">All topics</option>
            {snapshot?.topics.map((topic) => (
              <option key={topic.name} value={topic.name}>
                {topic.name}
              </option>
            ))}
          </select>
        </div>
      </header>

      {loading ? <p className="banner">Loading cluster snapshot...</p> : null}
      {error ? <p className="banner banner-error">{error}</p> : null}

      <section className="content-grid">
        <ClusterGraph nodes={graph.nodes} edges={graph.edges} onSelectNode={(nodeId) => setSelection(selectionFromNodeId(nodeId))} />
        <DetailPanel brokers={snapshot?.brokers ?? []} topics={visibleTopics} selection={selection} />
      </section>

      <MessagePanel samples={visibleSamples} selectedTopic={selectedTopic} showSamples={showSamples} />
    </main>
  );
}
