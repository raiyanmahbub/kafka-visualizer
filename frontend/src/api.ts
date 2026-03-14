import type { ClusterSnapshot, TopicSamplesResponse } from "./types";

export async function fetchClusterSnapshot(): Promise<ClusterSnapshot> {
  const response = await fetch(`/api/cluster`);
  if (!response.ok) {
    throw new Error(`Failed to fetch cluster snapshot: ${response.status}`);
  }
  return response.json() as Promise<ClusterSnapshot>;
}

export async function fetchTopicSamples(topic: string): Promise<TopicSamplesResponse> {
  const response = await fetch(`/api/topics/${encodeURIComponent(topic)}/messages`);
  if (!response.ok) {
    throw new Error(`Failed to fetch topic samples: ${response.status}`);
  }
  return response.json() as Promise<TopicSamplesResponse>;
}

export function createStreamSocket(): WebSocket {
  const protocol = window.location.protocol === "https:" ? "wss" : "ws";
  return new WebSocket(`${protocol}://${window.location.host}/ws/stream`);
}
