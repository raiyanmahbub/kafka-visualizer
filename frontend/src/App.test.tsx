import { render, screen, waitFor } from "@testing-library/react";
import App from "./App";

vi.mock("./components/ClusterGraph", () => ({
  ClusterGraph: () => <div data-testid="cluster-graph">graph</div>,
}));

vi.mock("./api", () => ({
  fetchClusterSnapshot: vi.fn().mockResolvedValue({
    brokers: [{ id: 1, host: "kafka", port: 9092, rack: null }],
    topics: [
      {
        name: "visualizer-events",
        partitions: [
          {
            id: 0,
            leaderBrokerId: 1,
            replicaBrokerIds: [1],
            messageCount: 10,
            ingressPerSecond: 1.2,
            egressPerSecond: 1.2,
            bytesPerSecond: 120,
            lastSeenAt: "2026-03-14T00:00:00Z"
          }
        ],
        totalMessageCount: 10,
        ingressPerSecond: 1.2,
        egressPerSecond: 1.2,
        bytesPerSecond: 120,
        sampleCount: 1
      }
    ],
    generatedAt: "2026-03-14T00:00:00Z"
  }),
  fetchTopicSamples: vi.fn().mockResolvedValue({ topic: "visualizer-events", samples: [] }),
  createStreamSocket: vi.fn().mockImplementation(() => ({
    close: vi.fn(),
    onopen: null,
    onclose: null,
    onerror: null,
    onmessage: null
  }))
}));

describe("App", () => {
  it("renders the dashboard shell", async () => {
    render(<App />);

    await waitFor(() => {
      expect(screen.getByText("Watch topic and partition flow in real time.")).toBeInTheDocument();
    });

    expect(screen.getByText("Recent Samples")).toBeInTheDocument();
    expect(screen.getByTestId("cluster-graph")).toBeInTheDocument();
  });
});
