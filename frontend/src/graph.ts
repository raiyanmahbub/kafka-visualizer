import type { Edge, Node } from "@xyflow/react";
import type { ClusterSnapshot, Selection, TopicInfo } from "./types";

function flowWidth(rate: number): number {
  if (rate >= 5) return 5;
  if (rate >= 2) return 4;
  if (rate > 0.5) return 3;
  return 2;
}

function edgeColor(rate: number): string {
  if (rate >= 5) return "#ff6b35";
  if (rate >= 1) return "#00a6a6";
  return "#8ca0b3";
}

function topicLabel(topic: TopicInfo): string {
  return `${topic.name}\n${topic.partitions.length} partitions\n${topic.totalMessageCount} msgs`;
}

export function buildGraph(snapshot: ClusterSnapshot, selected: Selection): { nodes: Node[]; edges: Edge[] } {
  const nodes: Node[] = [];
  const edges: Edge[] = [];

  snapshot.brokers.forEach((broker, brokerIndex) => {
    nodes.push({
      id: `broker-${broker.id}`,
      position: { x: 80, y: 100 + brokerIndex * 220 },
      data: {
        label: `Broker ${broker.id}\n${broker.host}:${broker.port}`,
        highlighted: selected?.type === "broker" && selected.brokerId === broker.id,
      },
    });
  });

  snapshot.topics.forEach((topic, topicIndex) => {
    const topicY = 70 + topicIndex * 240;
    nodes.push({
      id: `topic-${topic.name}`,
      position: { x: 420, y: topicY },
      data: {
        label: topicLabel(topic),
        highlighted: selected?.type === "topic" && selected.topicName === topic.name,
      },
    });

    topic.partitions.forEach((partition, partitionIndex) => {
      const partitionId = `partition-${topic.name}-${partition.id}`;
      nodes.push({
        id: partitionId,
        position: { x: 760, y: topicY + partitionIndex * 70 },
        data: {
          label: `P${partition.id}\n${partition.messageCount} msgs`,
          highlighted:
            selected?.type === "partition" &&
            selected.topicName === topic.name &&
            selected.partitionId === partition.id,
        },
      });

      edges.push({
        id: `topic-partition-${topic.name}-${partition.id}`,
        source: `topic-${topic.name}`,
        target: partitionId,
        animated: partition.ingressPerSecond > 0.25,
        style: {
          strokeWidth: flowWidth(partition.ingressPerSecond),
          stroke: edgeColor(partition.ingressPerSecond),
        },
      });

      if (partition.leaderBrokerId !== null) {
        edges.push({
          id: `broker-topic-${partition.leaderBrokerId}-${topic.name}-${partition.id}`,
          source: `broker-${partition.leaderBrokerId}`,
          target: `topic-${topic.name}`,
          animated: partition.ingressPerSecond > 0.25,
          style: {
            strokeWidth: flowWidth(partition.ingressPerSecond),
            stroke: edgeColor(partition.ingressPerSecond),
          },
        });
      }

      edges.push({
        id: `partition-observer-${topic.name}-${partition.id}`,
        source: partitionId,
        target: `observer-${topic.name}`,
        animated: partition.egressPerSecond > 0.25,
        style: {
          strokeWidth: flowWidth(partition.egressPerSecond),
          stroke: edgeColor(partition.egressPerSecond),
          strokeDasharray: "6 4",
        },
      });
    });

    nodes.push({
      id: `observer-${topic.name}`,
      position: { x: 1060, y: topicY + 40 },
      data: {
        label: `Observer\n${topic.egressPerSecond.toFixed(2)} msg/s`,
      },
    });
  });

  return { nodes, edges };
}

