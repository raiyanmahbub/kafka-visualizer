import { buildGraph } from "./graph";

describe("buildGraph", () => {
  it("creates broker, topic, partition, and observer nodes", () => {
    const graph = buildGraph(
      {
        brokers: [{ id: 1, host: "kafka", port: 9092, rack: null }],
        topics: [
          {
            name: "visualizer-events",
            partitions: [
              {
                id: 0,
                leaderBrokerId: 1,
                replicaBrokerIds: [1],
                messageCount: 5,
                ingressPerSecond: 1,
                egressPerSecond: 1,
                bytesPerSecond: 50,
                lastSeenAt: null,
              },
            ],
            totalMessageCount: 5,
            ingressPerSecond: 1,
            egressPerSecond: 1,
            bytesPerSecond: 50,
            sampleCount: 2,
          },
        ],
        generatedAt: "2026-03-14T00:00:00Z",
      },
      null,
    );

    expect(graph.nodes.map((node) => node.id)).toEqual(
      expect.arrayContaining(["broker-1", "topic-visualizer-events", "partition-visualizer-events-0", "observer-visualizer-events"]),
    );
    expect(graph.edges.length).toBeGreaterThan(0);
  });
});

