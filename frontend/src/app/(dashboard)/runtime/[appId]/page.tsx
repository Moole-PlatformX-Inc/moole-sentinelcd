"use client";

import { useEffect, useState } from "react";
import { useParams, useSearchParams } from "next/navigation";
import { useAuth } from "@/lib/auth";
import { getRuntimeApp, getRuntimeGraph, type RuntimeAppDetail, type RuntimeGraph } from "@/lib/runtime-api";
import { PageHeader } from "@/components/ui/page-header";
import { LoadingState } from "@/components/ui/loading-state";
import { ErrorState } from "@/components/ui/error-state";
import { EmptyState } from "@/components/ui/empty-state";
import { HealthBadge, SyncBadge } from "@/components/runtime/runtime-badges";
import { RuntimeTopologyGraph } from "@/components/runtime/runtime-topology-graph";
import { RuntimeResourceDrawer } from "@/components/runtime/runtime-resource-drawer";

export default function RuntimeAppDetailsPage() {
    const { token } = useAuth();
    const params = useParams<{ appId: string }>();
    const searchParams = useSearchParams();

    const orgId = searchParams.get("orgId") ?? "";
    const appId = params.appId;

    const [app, setApp] = useState<RuntimeAppDetail | null>(null);
    const [graph, setGraph] = useState<RuntimeGraph | null>(null);
    const [loading, setLoading] = useState(false);
    const [error, setError] = useState<string | null>(null);
    const [selectedResourceId, setSelectedResourceId] = useState<string | null>(null);

    useEffect(() => {
        if (!token || !orgId || !appId) return;
        let c = false;
        void (async () => {
            setLoading(true);
            setError(null);
            try {
                const [a, g] = await Promise.all([
                    getRuntimeApp(token, orgId, appId),
                    getRuntimeGraph(token, orgId, appId),
                ]);
                if (c) return;
                setApp(a.data);
                setGraph(g.data);
            } catch {
                if (!c) {
                    setError("Failed to load runtime application");
                    setApp(null);
                    setGraph(null);
                }
            } finally {
                if (!c) setLoading(false);
            }
        })();
        return () => {
            c = true;
        };
    }, [token, orgId, appId]);

    return (
        <div className="space-y-6">
            <PageHeader
                title="Runtime app"
                description="Topology and resource details"
            />

            {!orgId && (
                <ErrorState
                    message="Missing org scope. Please navigate from Runtime list."
                />
            )}

            {error && <ErrorState message={error} />}
            {!error && loading && <LoadingState message="Loading runtime app…" />}

            {!error && !loading && app && (
                <section className="rounded-lg border bg-card p-6 shadow-sm">
                    <div className="flex flex-wrap items-start justify-between gap-4">
                        <div>
                            <h2 className="text-lg font-semibold">{app.name}</h2>
                            <p className="mt-1 text-sm text-muted-foreground">
                                Namespace: {app.namespace ?? "—"} · App label:{" "}
                                {app.applicationLabel}
                            </p>
                            <div className="mt-2 flex flex-wrap gap-2">
                                <HealthBadge health={app.healthStatus} />
                                <SyncBadge sync={app.syncStatus} />
                            </div>
                        </div>
                        <a
                            href={`/runtime?orgId=${orgId}`}
                            className="rounded-md border border-border/70 bg-background/60 px-3 py-1.5 text-sm hover:bg-background"
                        >
                            Back to list
                        </a>
                    </div>
                </section>
            )}

            {!error && !loading && graph && graph.nodes.length === 0 && (
                <EmptyState
                    title="Empty topology"
                    description="No resources were captured for this application yet."
                />
            )}

            {!error && !loading && graph && graph.nodes.length > 0 && (
                <section className="space-y-3">
                    <h2 className="text-sm font-semibold text-muted-foreground">
                        Topology
                    </h2>
                    <RuntimeTopologyGraph
                        graph={graph}
                        onSelectResource={(id) => setSelectedResourceId(id)}
                    />
                </section>
            )}

            {token && orgId && graph && (
                <RuntimeResourceDrawer
                    token={token}
                    orgId={orgId}
                    graph={graph}
                    resourceId={selectedResourceId}
                    onClose={() => setSelectedResourceId(null)}
                />
            )}
        </div>
    );
}

