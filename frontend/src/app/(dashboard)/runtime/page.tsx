"use client";

import { useEffect, useState } from "react";
import { useSearchParams } from "next/navigation";
import { useAuth } from "@/lib/auth";
import { getOrganizations, type OrgResponse } from "@/lib/orgs-api";
import { listRuntimeApps, type RuntimeAppSummary } from "@/lib/runtime-api";
import { PageHeader } from "@/components/ui/page-header";
import { LoadingState } from "@/components/ui/loading-state";
import { ErrorState } from "@/components/ui/error-state";
import { EmptyState } from "@/components/ui/empty-state";
import { HealthBadge, SyncBadge } from "@/components/runtime/runtime-badges";

export default function RuntimeAppsPage() {
    const { token } = useAuth();
    const searchParams = useSearchParams();

    const [orgs, setOrgs] = useState<OrgResponse[]>([]);
    const [orgId, setOrgId] = useState("");
    const [orgsLoading, setOrgsLoading] = useState(true);
    const [orgsError, setOrgsError] = useState<string | null>(null);

    const [apps, setApps] = useState<RuntimeAppSummary[]>([]);
    const [loading, setLoading] = useState(false);
    const [error, setError] = useState<string | null>(null);
    const [refreshKey, setRefreshKey] = useState(0);

    useEffect(() => {
        if (!token) {
            setOrgsLoading(false);
            return;
        }
        void (async () => {
            setOrgsLoading(true);
            setOrgsError(null);
            try {
                const res = await getOrganizations(token);
                setOrgs(res.data);
                const pre = searchParams.get("orgId");
                setOrgId((prev) => prev || (pre && res.data.some((o) => o.id === pre) ? pre : res.data[0]?.id ?? ""));
            } catch {
                setOrgsError("Failed to load organizations");
                setOrgs([]);
            } finally {
                setOrgsLoading(false);
            }
        })();
    }, [token, searchParams]);

    useEffect(() => {
        if (!token || !orgId) return;
        let c = false;
        void (async () => {
            setLoading(true);
            setError(null);
            try {
                const res = await listRuntimeApps(token, orgId);
                if (!c) setApps(res.data);
            } catch {
                if (!c) {
                    setError("Failed to load runtime applications");
                    setApps([]);
                }
            } finally {
                if (!c) setLoading(false);
            }
        })();
        return () => {
            c = true;
        };
    }, [token, orgId, refreshKey]);

    if (orgsLoading) {
        return (
            <div className="space-y-6">
                <PageHeader title="Runtime" description="Cluster runtime inventory" />
                <LoadingState message="Loading organizations…" />
            </div>
        );
    }

    if (orgsError) {
        return (
            <div className="space-y-6">
                <PageHeader title="Runtime" description="Cluster runtime inventory" />
                <ErrorState message={orgsError} onRetry={() => location.reload()} />
            </div>
        );
    }

    return (
        <div className="space-y-6">
            <PageHeader title="Runtime" description="Cluster runtime inventory" />

            <section className="jazzy-card max-w-md p-4">
                <label className="flex flex-col gap-1 text-sm" htmlFor="runtime-org">
                    <span className="font-medium text-muted-foreground">Scope</span>
                    <select
                        id="runtime-org"
                        className="h-10 rounded-lg border border-border/80 bg-background/80 px-3"
                        value={orgId}
                        onChange={(e) => setOrgId(e.target.value)}
                        disabled={orgs.length === 0}
                    >
                        {orgs.length === 0 ? (
                            <option value="">No organizations</option>
                        ) : (
                            orgs.map((o) => (
                                <option key={o.id} value={o.id}>
                                    {o.name}
                                </option>
                            ))
                        )}
                    </select>
                </label>
            </section>

            {error && (
                <ErrorState
                    message={error}
                    onRetry={() => setRefreshKey((k) => k + 1)}
                />
            )}

            {!error && loading && <LoadingState message="Loading runtime apps…" />}

            {!error && !loading && orgId && apps.length === 0 && (
                <EmptyState
                    title="No runtime apps"
                    description="No runtime inventory was found for this organization yet."
                />
            )}

            {!error && !loading && apps.length > 0 && (
                <section className="rounded-lg border bg-card p-6 shadow-sm">
                    <div className="flex items-center justify-between gap-3">
                        <h2 className="text-sm font-semibold text-muted-foreground">
                            Applications
                        </h2>
                        <button
                            className="rounded-md border border-border/70 bg-background/60 px-3 py-1.5 text-sm hover:bg-background"
                            onClick={() => setRefreshKey((k) => k + 1)}
                        >
                            Refresh
                        </button>
                    </div>

                    <div className="mt-4 overflow-auto">
                        <table className="w-full text-left text-sm">
                            <thead className="text-xs uppercase text-muted-foreground">
                                <tr>
                                    <th className="py-2 pr-3">Name</th>
                                    <th className="py-2 pr-3">Namespace</th>
                                    <th className="py-2 pr-3">Health</th>
                                    <th className="py-2 pr-3">Sync</th>
                                </tr>
                            </thead>
                            <tbody>
                                {apps.map((a) => (
                                    <tr
                                        key={a.id}
                                        className="border-t border-border/60 hover:bg-muted/20"
                                    >
                                        <td className="py-3 pr-3 font-medium">
                                            <a
                                                href={`/runtime/${a.id}?orgId=${orgId}`}
                                                className="text-primary hover:underline"
                                            >
                                                {a.name}
                                            </a>
                                            <div className="text-xs text-muted-foreground">
                                                {a.applicationLabel}
                                            </div>
                                        </td>
                                        <td className="py-3 pr-3 text-muted-foreground">
                                            {a.namespace ?? "—"}
                                        </td>
                                        <td className="py-3 pr-3">
                                            <HealthBadge health={a.healthStatus} />
                                        </td>
                                        <td className="py-3 pr-3">
                                            <SyncBadge sync={a.syncStatus} />
                                        </td>
                                    </tr>
                                ))}
                            </tbody>
                        </table>
                    </div>
                </section>
            )}
        </div>
    );
}

