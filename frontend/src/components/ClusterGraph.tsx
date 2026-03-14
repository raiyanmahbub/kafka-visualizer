import { Background, Controls, MiniMap, ReactFlow } from "@xyflow/react";
import type { Edge, Node } from "@xyflow/react";

type Props = {
  nodes: Node[];
  edges: Edge[];
  onSelectNode: (nodeId: string) => void;
};

export function ClusterGraph({ nodes, edges, onSelectNode }: Props) {
  return (
    <div className="graph-card" data-testid="cluster-graph">
      <div className="panel-header">
        <h2>Cluster Flow</h2>
        <p>Broker, topic, partition, and observer activity.</p>
      </div>
      <ReactFlow fitView nodes={nodes} edges={edges} onNodeClick={(_, node) => onSelectNode(node.id)}>
        <MiniMap pannable zoomable />
        <Controls />
        <Background />
      </ReactFlow>
    </div>
  );
}

