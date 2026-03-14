import type { BrokerInfo, Selection, TopicInfo } from "../types";

type Props = {
  brokers: BrokerInfo[];
  topics: TopicInfo[];
  selection: Selection;
};

export function DetailPanel({ brokers, topics, selection }: Props) {
  if (!selection) {
    return (
      <aside className="detail-card">
        <div className="panel-header">
          <h2>Details</h2>
          <p>Select a node to inspect cluster metadata.</p>
        </div>
      </aside>
    );
  }

  if (selection.type === "broker") {
    const broker = brokers.find((entry) => entry.id === selection.brokerId);
    return (
      <aside className="detail-card">
        <div className="panel-header">
          <h2>Broker {selection.brokerId}</h2>
        </div>
        {broker ? (
          <dl className="detail-list">
            <div><dt>Host</dt><dd>{broker.host}</dd></div>
            <div><dt>Port</dt><dd>{broker.port}</dd></div>
            <div><dt>Rack</dt><dd>{broker.rack ?? "n/a"}</dd></div>
          </dl>
        ) : (
          <p>Broker metadata unavailable.</p>
        )}
      </aside>
    );
  }

  const topic = topics.find((entry) => entry.name === selection.topicName);
  if (!topic) {
    return <aside className="detail-card"><p>Selection is no longer present in the cluster snapshot.</p></aside>;
  }

  if (selection.type === "partition") {
    const partition = topic.partitions.find((entry) => entry.id === selection.partitionId);
    return (
      <aside className="detail-card">
        <div className="panel-header">
          <h2>{topic.name} / P{selection.partitionId}</h2>
        </div>
        {partition ? (
          <dl className="detail-list">
            <div><dt>Leader</dt><dd>{partition.leaderBrokerId ?? "n/a"}</dd></div>
            <div><dt>Replicas</dt><dd>{partition.replicaBrokerIds.join(", ") || "n/a"}</dd></div>
            <div><dt>Messages</dt><dd>{partition.messageCount}</dd></div>
            <div><dt>Ingress</dt><dd>{partition.ingressPerSecond.toFixed(2)} msg/s</dd></div>
            <div><dt>Egress</dt><dd>{partition.egressPerSecond.toFixed(2)} msg/s</dd></div>
            <div><dt>Bytes</dt><dd>{partition.bytesPerSecond.toFixed(1)} B/s</dd></div>
            <div><dt>Last Seen</dt><dd>{partition.lastSeenAt ?? "n/a"}</dd></div>
          </dl>
        ) : (
          <p>Partition metadata unavailable.</p>
        )}
      </aside>
    );
  }

  return (
    <aside className="detail-card">
      <div className="panel-header">
        <h2>{topic.name}</h2>
      </div>
      <dl className="detail-list">
        <div><dt>Partitions</dt><dd>{topic.partitions.length}</dd></div>
        <div><dt>Total Messages</dt><dd>{topic.totalMessageCount}</dd></div>
        <div><dt>Ingress</dt><dd>{topic.ingressPerSecond.toFixed(2)} msg/s</dd></div>
        <div><dt>Egress</dt><dd>{topic.egressPerSecond.toFixed(2)} msg/s</dd></div>
        <div><dt>Bytes</dt><dd>{topic.bytesPerSecond.toFixed(1)} B/s</dd></div>
        <div><dt>Samples</dt><dd>{topic.sampleCount}</dd></div>
      </dl>
    </aside>
  );
}

