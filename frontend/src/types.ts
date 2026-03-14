export type BrokerInfo = {
  id: number;
  host: string;
  port: number;
  rack: string | null;
};

export type PartitionInfo = {
  id: number;
  leaderBrokerId: number | null;
  replicaBrokerIds: number[];
  messageCount: number;
  ingressPerSecond: number;
  egressPerSecond: number;
  bytesPerSecond: number;
  lastSeenAt: string | null;
};

export type TopicInfo = {
  name: string;
  partitions: PartitionInfo[];
  totalMessageCount: number;
  ingressPerSecond: number;
  egressPerSecond: number;
  bytesPerSecond: number;
  sampleCount: number;
};

export type ClusterSnapshot = {
  brokers: BrokerInfo[];
  topics: TopicInfo[];
  generatedAt: string;
};

export type MessageSample = {
  topic: string;
  partition: number;
  offset: number;
  key: string | null;
  timestamp: number;
  sizeBytes: number;
  payloadPreview: string;
};

export type TopicSamplesResponse = {
  topic: string;
  samples: MessageSample[];
};

export type PartitionTrafficSummary = {
  partition: number;
  ingressPerSecond: number;
  egressPerSecond: number;
  bytesPerSecond: number;
  totalMessageCount: number;
  lastSeenAt: string | null;
};

export type TopicTrafficSummary = {
  topic: string;
  ingressPerSecond: number;
  egressPerSecond: number;
  bytesPerSecond: number;
  totalMessageCount: number;
  partitions: PartitionTrafficSummary[];
};

export type TrafficRateUpdateEvent = {
  event_type: "traffic_rate_update";
  generatedAt: string;
  topics: TopicTrafficSummary[];
};

export type TopologyUpdateEvent = {
  event_type: "topology_update";
  snapshot: ClusterSnapshot;
};

export type MessageSampleEvent = {
  event_type: "message_sample";
  sample: MessageSample;
};

export type StreamEvent =
  | TrafficRateUpdateEvent
  | TopologyUpdateEvent
  | MessageSampleEvent;

export type Selection =
  | { type: "broker"; brokerId: number }
  | { type: "topic"; topicName: string }
  | { type: "partition"; topicName: string; partitionId: number }
  | null;

