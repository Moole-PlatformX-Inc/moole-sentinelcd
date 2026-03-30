"use client";

import { useEffect, useMemo, useState } from "react";
import { ErrorState } from "@/components/ui/error-state";
import { LoadingState } from "@/components/ui/loading-state";
import { cn } from "@/lib/utils";
import type { RuntimeGraph, RuntimeResource } from "@/lib/runtime-api";
import { getRuntimeResource, listRuntimeResourceEvents, type RuntimeEvent } from "@/lib/runtime-api";
import { HealthBadge, SyncBadge } from "./runtime-badges";

type TabKey = "summary" | "yaml" | "events" | "relations";

export function RuntimeResourceDrawer({
    token,
    orgId,
    graph,
    resourceId,
    onClose,
}: {
    token: string;
    orgId: string;
    graph: RuntimeGraph;
    resourceId: string | null;
    onClose: () => void;
}) {
    const [tab, setTab] = useState<TabKey>("summary");
    const [loading, setLoading] = useState(false);
    const [error, setError] = useState<string | null>(null);
    const [resource, setResource] = useState<RuntimeResource | null>(null);
    const [events, setEvents] = useState<RuntimeEvent[]>([]);

    useEffect(() => {
        setTab("summary");
    }, [resourceId]);

    useEffect(() => {
        if (!resourceId) return;
        let c = false;
        void (async () => {
            setLoading(true);
            setError(null);
            try {
                const [r, e] = await Promise.all([
                    getRuntimeResource(token, orgId, resourceId),
                    listRuntimeResourceEvents(token, orgId, resourceId),
                ]);
                if (c) return;
                setResource(r.data);
                setEvents(e.data);
            } catch {
                if (!c) {
                    setError("Failed to load resource details");
                    setResource(null);
                    setEvents([]);
                }
            } finally {
                if (!c) setLoading(false);
            }
        })();
        return () => {
            c = true;
        };
    }, [resourceId, token, orgId]);

    const relations = useMemo(() => {
        if (!resourceId) return { incoming: [], outgoing: [] } as const;
        const incoming = graph.edges.filter((e) => e.target === resourceId);
        const outgoing = graph.edges.filter((e) => e.source === resourceId);
        return { incoming, outgoing } as const;
    }, [graph.edges, resourceId]);

    if (!resourceId) return null;

    return (
        <aside
            className="fixed right-0 top-0 z-40 flex h-full w-full max-w-xl flex-col border-l border-border/70 bg-card/95 shadow-xl backdrop-blur-md"
            aria-label="Resource details drawer"
            data-testid="runtime-drawer"
        >
            <div className="flex items-center justify-between gap-3 border-b border-border/60 p-4">
                <div className="min-w-0">
                    <div className="truncate text-sm font-semibold" data-testid="drawer-title">
                        {resource?.kind ?? "Resource"}{" "}
                        <span className="text-muted-foreground">
                            {resource?.name ?? resourceId}
                        </span>
                    </div>
                    {resource && (
                        <div className="mt-1 flex flex-wrap gap-2">
                            <HealthBadge health={resource.healthStatus} />
                            <SyncBadge sync={resource.syncStatus} />
                        </div>
                    )}
                </div>
                <button
                    className="rounded-md border border-border/70 bg-background/60 px-3 py-1.5 text-sm hover:bg-background"
                    onClick={onClose}
                >
                    Close
                </button>
            </div>

            <div className="flex gap-2 border-b border-border/60 p-2 text-sm">
                {([
                    ["summary", "Summary"],
                    ["yaml", "YAML"],
                    ["events", "Events"],
                    ["relations", "Relations"],
                ] as const).map(([k, label]) => (
                    <button
                        key={k}
                        onClick={() => setTab(k)}
                        className={cn(
                            "rounded-md px-3 py-1.5",
                            tab === k
                                ? "bg-primary/10 text-primary"
                                : "text-muted-foreground hover:bg-muted/40 hover:text-foreground",
                        )}
                        data-testid={`drawer-tab-${k}`}
                    >
                        {label}
                    </button>
                ))}
            </div>

            <div className="flex-1 overflow-auto p-4">
                {loading && <LoadingState message="Loading resource…" />}
                {error && <ErrorState message={error} />}
                {!loading && !error && resource && tab === "summary" && (
                    <dl className="grid grid-cols-1 gap-3 text-sm">
                        <div>
                            <dt className="text-muted-foreground">Kind</dt>
                            <dd className="font-medium">{resource.kind}</dd>
                        </div>
                        <div>
                            <dt className="text-muted-foreground">Name</dt>
                            <dd className="font-medium">{resource.name}</dd>
                        </div>
                        <div>
                            <dt className="text-muted-foreground">Namespace</dt>
                            <dd className="font-medium">{resource.namespace ?? "—"}</dd>
                        </div>
                        <div>
                            <dt className="text-muted-foreground">API Version</dt>
                            <dd className="font-medium">{resource.apiVersion ?? "—"}</dd>
                        </div>
                        <div>
                            <dt className="text-muted-foreground">UID</dt>
                            <dd className="break-all font-medium">
                                {resource.resourceUid ?? "—"}
                            </dd>
                        </div>
                    </dl>
                )}

                {!loading && !error && resource && tab === "yaml" && (
                    <pre className="whitespace-pre-wrap rounded-lg border border-border/60 bg-background/50 p-3 text-xs">
                        {resource.yamlText ?? "No YAML captured"}
                    </pre>
                )}

                {!loading && !error && tab === "events" && (
                    <div className="space-y-3">
                        {!events.length ? (
                            <p className="text-sm text-muted-foreground">No events.</p>
                        ) : (
                            <ul className="space-y-2" data-testid="drawer-events">
                                {events.map((e) => (
                                    <li
                                        key={e.id}
                                        className="rounded-lg border border-border/60 bg-background/50 p-3 text-sm"
                                    >
                                        <div className="flex flex-wrap items-center justify-between gap-2">
                                            <span className="font-medium">
                                                {e.reason ?? "Event"}
                                            </span>
                                            <span className="text-xs text-muted-foreground">
                                                {e.lastSeenAt ?? e.createdAt}
                                            </span>
                                        </div>
                                        {e.message && (
                                            <p className="mt-1 text-muted-foreground">
                                                {e.message}
                                            </p>
                                        )}
                                    </li>
                                ))}
                            </ul>
                        )}
                    </div>
                )}

                {!loading && !error && tab === "relations" && (
                    <div className="space-y-4 text-sm" data-testid="drawer-relations">
                        <section>
                            <h3 className="font-semibold">Incoming</h3>
                            {!relations.incoming.length ? (
                                <p className="mt-1 text-muted-foreground">None</p>
                            ) : (
                                <ul className="mt-2 space-y-1">
                                    {relations.incoming.map((e) => (
                                        <li key={e.id} className="text-muted-foreground">
                                            {e.source} <span className="text-foreground">→</span>{" "}
                                            {e.target}{" "}
                                            <span className="text-xs">({e.relation})</span>
                                        </li>
                                    ))}
                                </ul>
                            )}
                        </section>
                        <section>
                            <h3 className="font-semibold">Outgoing</h3>
                            {!relations.outgoing.length ? (
                                <p className="mt-1 text-muted-foreground">None</p>
                            ) : (
                                <ul className="mt-2 space-y-1">
                                    {relations.outgoing.map((e) => (
                                        <li key={e.id} className="text-muted-foreground">
                                            {e.source} <span className="text-foreground">→</span>{" "}
                                            {e.target}{" "}
                                            <span className="text-xs">({e.relation})</span>
                                        </li>
                                    ))}
                                </ul>
                            )}
                        </section>
                    </div>
                )}
            </div>
        </aside>
    );
}

