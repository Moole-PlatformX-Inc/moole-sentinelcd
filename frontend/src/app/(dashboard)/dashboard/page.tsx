"use client";

import { useEffect, useState } from "react";
import { useAuth } from "@/lib/auth";
import { getOrganizations, type OrgResponse } from "@/lib/orgs-api";
import {
    getDashboardSummary,
    type DashboardSummaryResponse,
} from "@/lib/repos-api";
import { PageHeader } from "@/components/ui/page-header";
import { SummaryCard } from "@/components/ui/summary-card";
import { LoadingState } from "@/components/ui/loading-state";
import { ErrorState } from "@/components/ui/error-state";
import { EmptyState } from "@/components/ui/empty-state";
import { StatusBadge } from "@/components/ui/status-badge";

function scanBadgeKind(
    key: string,
): "success" | "warning" | "error" | "info" | "default" {
    const u = key.toUpperCase();
    if (u === "COMPLETED") return "success";
    if (u === "FAILED") return "error";
    if (u === "SCANNING") return "info";
    if (u === "PENDING") return "warning";
    return "default";
}

/** Dashboard home: organization-scoped inventory summary from the API. */
export default function DashboardPage() {
    const { token } = useAuth();
    const [orgs, setOrgs] = useState<OrgResponse[]>([]);
    const [orgId, setOrgId] = useState("");
    const [orgsLoading, setOrgsLoading] = useState(true);
    const [summary, setSummary] = useState<DashboardSummaryResponse | null>(null);
    const [loading, setLoading] = useState(false);
    const [error, setError] = useState<string | null>(null);
    const [refreshKey, setRefreshKey] = useState(0);

    useEffect(() => {
        if (!token) {
            setOrgsLoading(false);
            return;
        }
        let c = false;
        void (async () => {
            setOrgsLoading(true);
            try {
                const res = await getOrganizations(token);
                if (!c) {
                    setOrgs(res.data);
                    setOrgId((prev) => prev || res.data[0]?.id || "");
                }
            } catch {
                if (!c) setOrgs([]);
            } finally {
                if (!c) setOrgsLoading(false);
            }
        })();
        return () => {
            c = true;
        };
    }, [token]);

    useEffect(() => {
        if (!token || !orgId) {
            setLoading(false);
            return;
        }
        let c = false;
        void (async () => {
            setLoading(true);
            setError(null);
            try {
                const res = await getDashboardSummary(token, orgId);
                if (!c) setSummary(res.data);
            } catch {
                if (!c) {
                    setError("Could not load dashboard summary");
                    setSummary(null);
                }
            } finally {
                if (!c) setLoading(false);
            }
        })();
        return () => {
            c = true;
        };
    }, [token, orgId, refreshKey]);

    return (
        <div className="space-y-8">
            <PageHeader
                title="Dashboard"
                description="Repository inventory signals and scan posture"
            />

            {orgsLoading && <LoadingState message="Loading organizations…" />}

            {!orgsLoading && orgs.length === 0 && (
                <EmptyState
                    title="No organizations"
                    description="Create an organization to see dashboard metrics."
                />
            )}

            {!orgsLoading && orgs.length > 0 && (
                <section className="jazzy-card max-w-md p-4">
                    <label className="flex flex-col gap-1 text-sm" htmlFor="dash-org">
                        <span className="font-medium text-muted-foreground">
                            Scope
                        </span>
                        <select
                            id="dash-org"
                            className="h-10 rounded-lg border border-border/80 bg-background/80 px-3"
                            value={orgId}
                            onChange={(e) => setOrgId(e.target.value)}
                        >
                            {orgs.map((o) => (
                                <option key={o.id} value={o.id}>
                                    {o.name}
                                </option>
                            ))}
                        </select>
                    </label>
                </section>
            )}

            {error && (
                <ErrorState
                    message={error}
                    onRetry={() => {
                        setError(null);
                        setRefreshKey((k) => k + 1);
                    }}
                />
            )}

            {!error && loading && <LoadingState message="Loading summary…" />}

            {!error && !loading && summary && orgs.length > 0 && (
                <>
                    <div className="grid gap-4 md:grid-cols-2 lg:grid-cols-4">
                        <SummaryCard
                            title="Repositories"
                            value={String(summary.totalRepositories)}
                            description="In this organization"
                        />
                        <SummaryCard
                            title="With Dockerfile"
                            value={String(summary.repositoriesWithDockerfile)}
                            description="Container-ready signal"
                        />
                        <SummaryCard
                            title="With K8s manifests"
                            value={String(summary.repositoriesWithK8sManifest)}
                            description="Kubernetes YAML flagged"
                        />
                        <SummaryCard
                            title="Tech signals (top row)"
                            value={String(summary.techStackTop?.length ?? 0)}
                            description="Distinct tech aggregates"
                        />
                    </div>

                    <div className="grid gap-6 lg:grid-cols-2">
                        <section className="jazzy-card p-5">
                            <h2 className="text-sm font-semibold tracking-wide text-primary">
                                Scan status
                            </h2>
                            <p className="mt-1 text-xs text-muted-foreground">
                                Counts by discovery scan state
                            </p>
                            <ul className="mt-4 flex flex-wrap gap-2">
                                {Object.entries(summary.scanStatusCounts ?? {})
                                    .filter(([, n]) => n > 0)
                                    .map(([k, n]) => (
                                        <li key={k}>
                                            <StatusBadge
                                                status={scanBadgeKind(k)}
                                                label={`${k}: ${n}`}
                                            />
                                        </li>
                                    ))}
                            </ul>
                            {Object.values(summary.scanStatusCounts ?? {}).every(
                                (n) => !n,
                            ) && (
                                <p className="mt-3 text-sm text-muted-foreground">
                                    No repositories yet — counts will appear after
                                    ingest.
                                </p>
                            )}
                        </section>

                        <section className="jazzy-card p-5">
                            <h2 className="text-sm font-semibold tracking-wide text-primary">
                                Tech stack (top)
                            </h2>
                            <p className="mt-1 text-xs text-muted-foreground">
                                By category and name (repo reach)
                            </p>
                            {!summary.techStackTop?.length ? (
                                <p className="mt-4 text-sm text-muted-foreground">
                                    No technology rows yet.
                                </p>
                            ) : (
                                <ul className="mt-4 space-y-2">
                                    {summary.techStackTop.slice(0, 12).map((t, i) => (
                                        <li
                                            key={`${t.category}-${t.name}-${i}`}
                                            className="flex items-center justify-between rounded-lg border border-border/50 bg-background/40 px-3 py-2 text-sm"
                                        >
                                            <span>
                                                <span className="font-medium">
                                                    {t.name}
                                                </span>
                                                <span className="text-muted-foreground">
                                                    {" "}
                                                    · {t.category}
                                                </span>
                                            </span>
                                            <span className="tabular-nums text-muted-foreground">
                                                {t.repositoryCount} repos
                                            </span>
                                        </li>
                                    ))}
                                </ul>
                            )}
                        </section>
                    </div>
                </>
            )}

            {!error &&
                !loading &&
                summary &&
                orgs.length > 0 &&
                summary.totalRepositories === 0 && (
                    <EmptyState
                        title="No repository data"
                        description="Run discovery for this organization to populate the dashboard."
                    />
                )}
        </div>
    );
}
