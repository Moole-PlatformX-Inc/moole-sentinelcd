"use client";

import { useMemo, useState } from "react";
import ReactFlow, { Background, Controls, type Edge, type Node } from "reactflow";
import "reactflow/dist/style.css";
import type { RuntimeGraph } from "@/lib/runtime-api";
import { cn } from "@/lib/utils";

function nodeBorderClass(health: string) {
    if (health === "HEALTHY") return "border-emerald-400/70";
    if (health === "UNHEALTHY") return "border-red-400/70";
    if (health === "DEGRADED") return "border-amber-400/70";
    return "border-border/70";
}

export function RuntimeTopologyGraph({
    graph,
    onSelectResource,
}: {
    graph: RuntimeGraph;
    onSelectResource: (resourceId: string) => void;
}) {
    const [selected, setSelected] = useState<string | null>(null);

    const nodes = useMemo<Node[]>(() => {
        const cols = 4;
        return graph.nodes.map((n, i) => {
            const x = (i % cols) * 240;
            const y = Math.floor(i / cols) * 110;
            return {
                id: n.id,
                position: { x, y },
                data: {
                    label: `${n.kind}: ${n.name}${n.namespace ? ` (${n.namespace})` : ""}`,
                    health: n.healthStatus,
                    sync: n.syncStatus,
                },
                style: {
                    borderWidth: 2,
                    borderStyle: "solid",
                },
                className: cn(
                    "rounded-lg bg-background/70 px-2 py-1 text-xs",
                    nodeBorderClass(n.healthStatus),
                    selected === n.id ? "ring-2 ring-primary/50" : "",
                ),
            };
        });
    }, [graph.nodes, selected]);

    const edges = useMemo<Edge[]>(() => {
        return graph.edges.map((e) => ({
            id: e.id,
            source: e.source,
            target: e.target,
            label: e.relation,
            animated: e.relation !== "OWNS",
            style: { strokeWidth: 1.5 },
        }));
    }, [graph.edges]);

    return (
        <div className="h-[640px] w-full rounded-lg border border-border/60 bg-card/40">
            <ReactFlow
                nodes={nodes}
                edges={edges}
                fitView
                onNodeClick={(_, node) => {
                    setSelected(node.id);
                    onSelectResource(node.id);
                }}
                nodesDraggable={false}
                nodesConnectable={false}
                elementsSelectable
                data-testid="runtime-reactflow"
            >
                <Controls />
                <Background gap={16} />
            </ReactFlow>
        </div>
    );
}

