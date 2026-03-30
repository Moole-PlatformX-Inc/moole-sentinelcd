"use client";

import { useCallback, useEffect, useRef, useState } from "react";
import Link from "next/link";
import { useParams } from "next/navigation";
import { useAuth } from "@/lib/auth";
import {
    analyzeManifests,
    analyzeK8sManifestsFromRepo,
    getK8sSummary,
    getRepositoryAggregate,
    listK8sResources,
    listRepositoryFiles,
    type K8sResourceResponse,
    type K8sSummaryResponse,
    type RepoFilePageResponse,
    type RepoResponse,
    type RepositoryDeployabilityResponse,
    type RepositorySuggestionResponse,
    type TechStackEntryResponse,
} from "@/lib/repos-api";
import { PageHeader } from "@/components/ui/page-header";
import { DataTable } from "@/components/ui/data-table";
import { EmptyState } from "@/components/ui/empty-state";
import { ErrorState } from "@/components/ui/error-state";
import { LoadingState } from "@/components/ui/loading-state";
import { SummaryCard } from "@/components/ui/summary-card";
import { StatusBadge } from "@/components/ui/status-badge";

type TabId =
    | "overview"
    | "files"
    | "kubernetes"
    | "deployments"
    | "deployability"
    | "suggestions";

function confidencePercent(raw: string | number | undefined | null): number {
    if (raw == null) return 0;
    const n = typeof raw === "number" ? raw : Number.parseFloat(String(raw));
    return Number.isFinite(n) ? Math.round(n * 100) : 0;
}

function groupResourcesByKind(resources: K8sResourceResponse[]): [string, K8sResourceResponse[]][] {
    const m = new Map<string, K8sResourceResponse[]>();
    for (const r of resources) {
        const list = m.get(r.resourceKind) ?? [];
        list.push(r);
        m.set(r.resourceKind, list);
    }
    return [...m.entries()].sort((a, b) => a[0].localeCompare(b[0]));
}

function InfraFlag({ label, active }: { label: string; active: boolean | undefined }) {
    return (
        <span
            className={
                active
                    ? "rounded-full bg-primary/20 px-2 py-0.5 text-xs font-medium text-primary"
                    : "rounded-full border border-dashed border-border px-2 py-0.5 text-xs text-muted-foreground"
            }
        >
            {label}
            {active ? "" : " — no"}
        </span>
    );
}

function deployabilityBadge(
    status: string,
): "success" | "warning" | "error" | "info" | "default" {
    const u = status.toUpperCase();
    if (u === "DEPLOYABLE") return "success";
    if (u === "PARTIALLY_DEPLOYABLE") return "warning";
    if (u === "NOT_DEPLOYABLE") return "error";
    return "default";
}

function ruleSeverityBadge(
    sev: string,
    passed: boolean,
): "success" | "warning" | "error" | "info" | "default" {
    if (passed) return "success";
    const u = sev.toUpperCase();
    if (u === "FATAL") return "error";
    if (u === "WARN") return "warning";
    return "info";
}

function suggestionBadge(sev: string): "success" | "warning" | "error" | "info" | "default" {
    const u = sev.toLowerCase();
    if (u === "error") return "error";
    if (u === "warning") return "warning";
    if (u === "info") return "info";
    return "default";
}

/**
 * Repository detail: overview, files, Kubernetes, Deployments, and Suggestions.
 */
export default function RepositoryDetailPage() {
    const params = useParams();
    const repoId = typeof params.repoId === "string" ? params.repoId : "";
    const { token, user } = useAuth();
    const canDeploy =
        user?.roles?.includes("PLATFORM_ADMIN") ||
        user?.roles?.includes("DEVOPS_ENGINEER");

    const [tab, setTab] = useState<TabId>("overview");
    const [repo, setRepo] = useState<RepoResponse | null>(null);
    const [tech, setTech] = useState<TechStackEntryResponse[] | null>(null);
    const [files, setFiles] = useState<RepoFilePageResponse | null>(null);
    const [filesPage, setFilesPage] = useState(0);
    const [loading, setLoading] = useState(true);
    const [filesLoading, setFilesLoading] = useState(false);
    const [k8sSummary, setK8sSummary] = useState<K8sSummaryResponse | null>(null);
    const [k8sResources, setK8sResources] = useState<K8sResourceResponse[] | null>(null);
    const [k8sLoading, setK8sLoading] = useState(false);
    const [k8sError, setK8sError] = useState<string | null>(null);
    const [deployments, setDeployments] = useState<K8sResourceResponse[] | null>(null);
    const [suggestions, setSuggestions] = useState<RepositorySuggestionResponse[] | null>(null);
    const [deployability, setDeployability] = useState<RepositoryDeployabilityResponse | null>(null);
    const [k8sSectionAvailable, setK8sSectionAvailable] = useState(false);
    const [analyzePath, setAnalyzePath] = useState("k8s/app.yaml");
    const [analyzeYaml, setAnalyzeYaml] = useState("");
    const [analyzeBusy, setAnalyzeBusy] = useState(false);
    const [error, setError] = useState<string | null>(null);
    const autoAnalyzedRepoRef = useRef<string | null>(null);

    const refreshAggregate = useCallback(async () => {
        if (!token || !repoId) return;
        const agg = await getRepositoryAggregate(token, repoId, 0, 50);
        setRepo(agg.data.repository);
        setTech(agg.data.techStack);
        if (filesPage === 0) {
            setFiles(agg.data.filesPage);
        }
        setDeployments(agg.data.deployments);
        setSuggestions(agg.data.suggestions);
        setDeployability(agg.data.deployability ?? null);
        setK8sSectionAvailable(agg.data.k8sSectionAvailable);
        if (agg.data.k8sSummary) {
            setK8sSummary(agg.data.k8sSummary);
        }
    }, [token, repoId, filesPage]);

    useEffect(() => {
        if (!token || !repoId) {
            setLoading(false);
            return;
        }
        let cancelled = false;
        async function load() {
            setLoading(true);
            setError(null);
            try {
                const agg = await getRepositoryAggregate(token, repoId, 0, 50);
                if (!cancelled) {
                    setRepo(agg.data.repository);
                    setTech(agg.data.techStack);
                    setFiles(agg.data.filesPage);
                    setDeployments(agg.data.deployments);
                    setSuggestions(agg.data.suggestions);
                    setDeployability(agg.data.deployability ?? null);
                    setK8sSectionAvailable(agg.data.k8sSectionAvailable);
                    if (agg.data.k8sSummary) {
                        setK8sSummary(agg.data.k8sSummary);
                    }
                }
            } catch {
                if (!cancelled) {
                    setError("Failed to load repository details");
                }
            } finally {
                if (!cancelled) {
                    setLoading(false);
                }
            }
        }
        void load();
        return () => {
            cancelled = true;
        };
    }, [token, repoId]);

    const loadFiles = useCallback(async () => {
        if (!token || !repoId) return;
        setFilesLoading(true);
        try {
            const res = await listRepositoryFiles(token, repoId, filesPage, 50);
            setFiles(res.data);
        } catch {
            setFiles(null);
        } finally {
            setFilesLoading(false);
        }
    }, [token, repoId, filesPage]);

    useEffect(() => {
        if (tab !== "files" || !token || !repoId) return;
        if (filesPage === 0) {
            void refreshAggregate();
            return;
        }
        void loadFiles();
    }, [tab, token, repoId, filesPage, loadFiles, refreshAggregate]);

    const loadKubernetesMetadata = useCallback(async () => {
        if (!token || !repoId) return;
        setK8sLoading(true);
        setK8sError(null);
        try {
            const [sum, res] = await Promise.all([
                getK8sSummary(token, repoId),
                listK8sResources(token, repoId),
            ]);

            const sumData = sum.data;
            const resData = res.data;

            if (sumData.documentCount === 0 && resData.length === 0) {
                if (autoAnalyzedRepoRef.current === repoId) {
                    setK8sSummary(sumData);
                    setK8sResources(resData);
                    return;
                }
                autoAnalyzedRepoRef.current = repoId;
                // Manifests were discovered, but analysis hasn't been run yet.
                await analyzeK8sManifestsFromRepo(token, repoId);
                const [sum2, res2] = await Promise.all([
                    getK8sSummary(token, repoId),
                    listK8sResources(token, repoId),
                ]);
                setK8sSummary(sum2.data);
                setK8sResources(res2.data);
                await refreshAggregate();
                return;
            }

            setK8sSummary(sumData);
            setK8sResources(resData);
        } catch {
            setK8sError("Failed to load Kubernetes metadata");
            setK8sSummary(null);
            setK8sResources(null);
        } finally {
            setK8sLoading(false);
        }
    }, [token, repoId, refreshAggregate]);

    useEffect(() => {
        if (tab !== "kubernetes" || !token || !repoId) return;
        void loadKubernetesMetadata();
    }, [tab, token, repoId, loadKubernetesMetadata]);

    const loadDeploymentsOnly = useCallback(async () => {
        if (!token || !repoId) return;
        try {
            const res = await listK8sResources(token, repoId, "Deployment");
            setDeployments(res.data);
        } catch {
            await refreshAggregate();
        }
    }, [token, repoId, refreshAggregate]);

    useEffect(() => {
        if (tab !== "deployments" || !token || !repoId) return;
        void loadDeploymentsOnly();
    }, [tab, token, repoId, loadDeploymentsOnly]);

    if (!repoId) {
        return (
            <div className="p-6">
                <ErrorState
                    message="Invalid repository id"
                    onRetry={() => {
                        window.location.href = "/repos";
                    }}
                />
            </div>
        );
    }

    if (loading) {
        return (
            <div className="space-y-6 p-6">
                <LoadingState message="Loading repository…" />
            </div>
        );
    }

    if (error || !repo) {
        return (
            <div className="space-y-4 p-6">
                <PageHeader title="Repository" description="Technology & files" />
                <ErrorState
                    message={error ?? "Not found"}
                    onRetry={() => {
                        setError(null);
                        setLoading(true);
                        void getRepositoryAggregate(token!, repoId, 0, 50)
                            .then((r) => {
                                setRepo(r.data.repository);
                                setTech(r.data.techStack);
                                setFiles(r.data.filesPage);
                                setDeployments(r.data.deployments);
                                setSuggestions(r.data.suggestions);
                                setDeployability(r.data.deployability ?? null);
                                setLoading(false);
                            })
                            .catch(() => {
                                setError("Failed to load repository details");
                                setLoading(false);
                            });
                    }}
                />
                <Link href="/repos" className="text-sm text-primary underline">
                    Back to repositories
                </Link>
            </div>
        );
    }

    const fileRows =
        files?.content.map((f) => ({
            path: f.path,
            fileType: f.fileType,
            kind: f.detectedKind ?? "—",
            sha: f.sha ? `${f.sha.slice(0, 7)}…` : "—",
        })) ?? [];

    const tabBtn = (id: TabId, label: string) => (
        <button
            type="button"
            role="tab"
            aria-selected={tab === id}
            className={
                tab === id
                    ? "border-b-2 border-primary px-3 py-1 font-medium text-primary"
                    : "px-3 py-1 text-muted-foreground hover:text-foreground"
            }
            onClick={() => setTab(id)}
        >
            {label}
        </button>
    );

    return (
        <div className="space-y-6">
            <PageHeader
                title={repo.name}
                description={
                    <span className="text-muted-foreground">
                        {repo.fullName}
                        {repo.defaultBranch ? ` · ${repo.defaultBranch}` : ""}
                    </span>
                }
                actions={
                    deployability ? (
                        <div className="flex flex-col items-end gap-1 text-right">
                            <StatusBadge
                                status={deployabilityBadge(deployability.status)}
                                label={deployability.status.replace(/_/g, " ")}
                            />
                            <span className="text-xs text-muted-foreground tabular-nums">
                                Score {deployability.score}/100
                                {deployability.lastEvaluatedAt
                                    ? ` · evaluated ${new Date(deployability.lastEvaluatedAt).toLocaleString()}`
                                    : ""}
                            </span>
                        </div>
                    ) : k8sSectionAvailable ? (
                        <span className="max-w-[200px] text-right text-xs text-muted-foreground">
                            Run manifest analysis to compute deployability.
                        </span>
                    ) : undefined
                }
            />
            <div className="flex flex-wrap gap-4 text-sm">
                <Link href="/repos" className="text-primary underline">
                    ← Repositories
                </Link>
                <a
                    href={repo.repoUrl}
                    target="_blank"
                    rel="noopener noreferrer"
                    className="text-primary underline"
                >
                    Open on GitHub
                </a>
                {canDeploy ? (
                    <Link href={`/repos/${repoId}/deploy`} className="text-primary underline">
                        Deploy wizard
                    </Link>
                ) : (
                    <span className="text-muted-foreground">Deploy wizard (admin/devops only)</span>
                )}
            </div>

            <div role="tablist" aria-label="Repository sections" className="flex flex-wrap gap-1 border-b pb-2">
                {tabBtn("overview", "Overview")}
                {tabBtn("files", "Files detected")}
                {tabBtn("kubernetes", "Kubernetes metadata")}
                {tabBtn("deployments", "Deployments")}
                {tabBtn("deployability", "Deployability")}
                {tabBtn("suggestions", "Suggestions")}
            </div>

            {tab === "overview" && (
                <section className="space-y-4" aria-label="Technology overview">
                    <div className="grid gap-4 sm:grid-cols-2">
                        <div className="jazzy-card p-4">
                            <h3 className="text-sm font-semibold">Language & framework</h3>
                            <dl className="mt-2 space-y-1 text-sm">
                                <div className="flex justify-between gap-4">
                                    <dt className="text-muted-foreground">Primary language</dt>
                                    <dd>{repo.primaryLanguage ?? "—"}</dd>
                                </div>
                                <div className="flex justify-between gap-4">
                                    <dt className="text-muted-foreground">Framework</dt>
                                    <dd>{repo.framework ?? "—"}</dd>
                                </div>
                                <div className="flex justify-between gap-4">
                                    <dt className="text-muted-foreground">Scan status</dt>
                                    <dd>
                                        <StatusBadge
                                            status={
                                                repo.scanStatus === "COMPLETED"
                                                    ? "success"
                                                    : repo.scanStatus === "FAILED"
                                                      ? "error"
                                                      : repo.scanStatus === "SCANNING"
                                                        ? "info"
                                                        : "default"
                                            }
                                            label={repo.scanStatus || "—"}
                                        />
                                    </dd>
                                </div>
                            </dl>
                        </div>
                        <div className="jazzy-card p-4">
                            <h3 className="text-sm font-semibold">Infrastructure signals</h3>
                            <div className="mt-2 flex flex-wrap gap-2">
                                <InfraFlag label="Dockerfile" active={repo.hasDockerfile} />
                                <InfraFlag label="K8s YAML" active={repo.hasK8sManifest} />
                                <InfraFlag label="Helm" active={repo.hasHelmChart} />
                                <InfraFlag label="Kustomize" active={repo.hasKustomize} />
                            </div>
                        </div>
                    </div>

                    <div className="jazzy-card p-4">
                        <h3 className="text-sm font-semibold">Detected technologies</h3>
                        {!tech || tech.length === 0 ? (
                            <p className="mt-2 text-sm text-muted-foreground">
                                No technology signals yet. Run a discovery rescan after ingest.
                            </p>
                        ) : (
                            <ul className="mt-3 flex flex-col gap-2">
                                {tech.map((s) => {
                                    const p = confidencePercent(s.confidenceScore);
                                    return (
                                        <li
                                            key={s.id}
                                            className="flex flex-wrap items-center justify-between gap-2 rounded-lg border border-border/50 bg-background/30 px-3 py-2 text-sm"
                                        >
                                            <span>
                                                <span className="font-medium">{s.name}</span>
                                                <span className="text-muted-foreground">
                                                    {" "}
                                                    · {s.category}
                                                    {s.versionHint ? ` · ${s.versionHint}` : ""}
                                                </span>
                                            </span>
                                            <span
                                                className="text-xs text-muted-foreground"
                                                title="Detector confidence"
                                            >
                                                {p}% confidence
                                            </span>
                                        </li>
                                    );
                                })}
                            </ul>
                        )}
                    </div>
                </section>
            )}

            {tab === "kubernetes" && (
                <section className="space-y-6" aria-label="Kubernetes metadata">
                    <div className="flex flex-wrap items-center gap-3">
                        <button
                            type="button"
                            className="rounded-lg border border-border px-3 py-1.5 text-sm font-medium hover:bg-muted"
                            disabled={k8sLoading || !token}
                            onClick={() => void loadKubernetesMetadata()}
                        >
                            Refresh metadata
                        </button>
                    </div>

                    {k8sLoading && <LoadingState message="Loading Kubernetes metadata…" />}
                    {!k8sLoading && k8sError && (
                        <ErrorState message={k8sError} onRetry={() => void loadKubernetesMetadata()} />
                    )}

                    {!k8sLoading && !k8sError && k8sSummary && (
                        <>
                            <div className="grid gap-4 sm:grid-cols-3">
                                <SummaryCard
                                    title="YAML documents (last run)"
                                    value={k8sSummary.documentCount}
                                />
                                <SummaryCard
                                    title="Normalized resources"
                                    value={k8sSummary.resourceCount}
                                />
                                <SummaryCard
                                    title="Distinct kinds"
                                    value={Object.keys(k8sSummary.resourcesByKind ?? {}).length}
                                    description={
                                        k8sSummary.updatedAt
                                            ? `Updated ${new Date(k8sSummary.updatedAt).toLocaleString()}`
                                            : undefined
                                    }
                                />
                            </div>

                            {k8sSummary.resourcesByKind &&
                                Object.keys(k8sSummary.resourcesByKind).length > 0 && (
                                    <div className="jazzy-card p-4">
                                        <h3 className="text-sm font-semibold">Kind counts</h3>
                                        <ul className="mt-2 flex flex-wrap gap-2 text-sm">
                                            {Object.entries(k8sSummary.resourcesByKind)
                                                .sort(([a], [b]) => a.localeCompare(b))
                                                .map(([kind, n]) => (
                                                    <li
                                                        key={kind}
                                                        className="rounded-full bg-muted px-3 py-1 text-muted-foreground"
                                                    >
                                                        <span className="font-medium text-foreground">
                                                            {kind}
                                                        </span>{" "}
                                                        <span>× {n}</span>
                                                    </li>
                                                ))}
                                        </ul>
                                    </div>
                                )}

                            <div className="jazzy-card p-4">
                                <h3 className="text-sm font-semibold">Parse and normalize warnings</h3>
                                {!k8sSummary.warnings || k8sSummary.warnings.length === 0 ? (
                                    <p className="mt-2 text-sm text-muted-foreground">No warnings recorded.</p>
                                ) : (
                                    <ul className="mt-2 space-y-2 text-sm">
                                        {k8sSummary.warnings.map((w, i) => (
                                            <li
                                                key={`${w.sourcePath}-${i}`}
                                                className="rounded-lg border border-amber-900/40 bg-amber-950/20 px-3 py-2"
                                            >
                                                <span className="font-mono text-xs text-muted-foreground">
                                                    {w.sourcePath || "—"}
                                                </span>
                                                <span className="ml-2 text-xs uppercase text-amber-200">
                                                    {w.severity}
                                                </span>
                                                <p className="mt-1">{w.message}</p>
                                            </li>
                                        ))}
                                    </ul>
                                )}
                            </div>

                            <div className="space-y-4">
                                <h3 className="text-sm font-semibold">Normalized resources (grouped)</h3>
                                {!k8sResources || k8sResources.length === 0 ? (
                                    <EmptyState
                                        title="No stored resources"
                                        description="Run an analysis below to parse manifests from this repository."
                                    />
                                ) : (
                                    groupResourcesByKind(k8sResources).map(([kind, rows]) => (
                                        <div key={kind} className="jazzy-card overflow-hidden">
                                            <div className="border-b border-border/60 bg-muted/30 px-3 py-2 text-sm font-medium">
                                                {kind}{" "}
                                                <span className="text-muted-foreground">
                                                    ({rows.length})
                                                </span>
                                            </div>
                                            <div className="overflow-x-auto p-2">
                                                <table className="w-full min-w-[640px] text-left text-sm">
                                                    <thead>
                                                        <tr className="text-muted-foreground">
                                                            <th className="px-2 py-1 font-medium">Name</th>
                                                            <th className="px-2 py-1 font-medium">Namespace</th>
                                                            <th className="px-2 py-1 font-medium">File</th>
                                                            <th className="px-2 py-1 font-medium">API</th>
                                                        </tr>
                                                    </thead>
                                                    <tbody>
                                                        {rows.map((r) => (
                                                            <tr key={r.id} className="border-t border-border/40">
                                                                <td className="px-2 py-1 font-medium">
                                                                    {r.resourceName}
                                                                </td>
                                                                <td className="px-2 py-1 text-muted-foreground">
                                                                    {r.namespace ?? "—"}
                                                                </td>
                                                                <td className="px-2 py-1 font-mono text-xs text-muted-foreground">
                                                                    {r.sourceFilePath}
                                                                </td>
                                                                <td className="px-2 py-1 text-xs text-muted-foreground">
                                                                    {r.apiVersion}
                                                                </td>
                                                            </tr>
                                                        ))}
                                                    </tbody>
                                                </table>
                                            </div>
                                        </div>
                                    ))
                                )}
                            </div>

                            <div className="jazzy-card p-4">
                                <h3 className="text-sm font-semibold">Analyze manifests</h3>
                                <p className="mt-1 text-sm text-muted-foreground">
                                    Paste multi-document YAML. Results replace stored resources for this repository.
                                </p>
                                <div className="mt-3 space-y-2">
                                    <label className="block text-xs font-medium text-muted-foreground">
                                        Source path label
                                        <input
                                            className="mt-1 w-full rounded-lg border border-border bg-background px-2 py-1 text-sm"
                                            value={analyzePath}
                                            onChange={(e) => setAnalyzePath(e.target.value)}
                                        />
                                    </label>
                                    <label className="block text-xs font-medium text-muted-foreground">
                                        YAML content
                                        <textarea
                                            className="mt-1 min-h-[160px] w-full rounded-lg border border-border bg-background px-2 py-1 font-mono text-xs"
                                            value={analyzeYaml}
                                            onChange={(e) => setAnalyzeYaml(e.target.value)}
                                            placeholder={
                                                "apiVersion: v1\nkind: ConfigMap\nmetadata:\n  name: example"
                                            }
                                        />
                                    </label>
                                    <button
                                        type="button"
                                        className="rounded-lg bg-primary px-3 py-1.5 text-sm font-medium text-primary-foreground disabled:opacity-50"
                                        disabled={analyzeBusy || !analyzeYaml.trim() || !token}
                                        onClick={async () => {
                                            if (!token) return;
                                            setAnalyzeBusy(true);
                                            setK8sError(null);
                                            try {
                                                await analyzeManifests(token, {
                                                    repoId,
                                                    files: [
                                                        {
                                                            path: analyzePath.trim() || "manifest.yaml",
                                                            content: analyzeYaml,
                                                        },
                                                    ],
                                                });
                                                await loadKubernetesMetadata();
                                                await refreshAggregate();
                                            } catch {
                                                setK8sError("Analyze request failed");
                                            } finally {
                                                setAnalyzeBusy(false);
                                            }
                                        }}
                                    >
                                        {analyzeBusy ? "Analyzing…" : "Run analysis"}
                                    </button>
                                </div>
                            </div>
                        </>
                    )}
                </section>
            )}

            {tab === "deployability" && (
                <section className="space-y-4" aria-label="Deployability analysis">
                    <div className="flex flex-wrap items-center gap-2">
                        <button
                            type="button"
                            className="rounded-lg border border-border px-3 py-1.5 text-sm hover:bg-muted"
                            onClick={() => void refreshAggregate()}
                        >
                            Refresh from aggregate
                        </button>
                        {!k8sSectionAvailable && (
                            <p className="text-sm text-muted-foreground">
                                Manifest analysis is unavailable; deployability may be stale or empty.
                            </p>
                        )}
                    </div>
                    {!deployability ? (
                        <EmptyState
                            title="No deployability data"
                            description="Run POST manifest analysis for this repository, then refresh."
                        />
                    ) : (
                        <>
                            <div className="jazzy-card p-4">
                                <h3 className="text-sm font-semibold">Summary</h3>
                                <div className="mt-2 flex flex-wrap items-center gap-3 text-sm">
                                    <StatusBadge
                                        status={deployabilityBadge(deployability.status)}
                                        label={deployability.status.replace(/_/g, " ")}
                                    />
                                    <span className="text-muted-foreground">
                                        Score <strong className="text-foreground">{deployability.score}</strong>
                                        /100 ·{" "}
                                        {deployability.deployable ? "Marked deployable" : "Not fully deployable"}
                                    </span>
                                </div>
                            </div>
                            <div className="jazzy-card p-4">
                                <h3 className="text-sm font-semibold">Rules</h3>
                                <ul className="mt-3 space-y-3">
                                    {deployability.reasons.map((r) => (
                                        <li
                                            key={r.ruleId}
                                            className="rounded-lg border border-border/50 bg-background/30 px-3 py-2 text-sm"
                                        >
                                            <div className="flex flex-wrap items-center gap-2">
                                                <StatusBadge
                                                    status={ruleSeverityBadge(r.severity, r.passed)}
                                                    label={r.passed ? "pass" : r.severity}
                                                />
                                                <span className="font-mono text-xs text-muted-foreground">
                                                    {r.ruleId}
                                                </span>
                                            </div>
                                            <p className="mt-1 text-muted-foreground">{r.message}</p>
                                        </li>
                                    ))}
                                </ul>
                            </div>
                            <div className="jazzy-card p-4">
                                <h3 className="text-sm font-semibold">Manifest warnings</h3>
                                {!deployability.warnings.length ? (
                                    <p className="mt-2 text-sm text-muted-foreground">None recorded.</p>
                                ) : (
                                    <ul className="mt-3 space-y-2 text-sm">
                                        {deployability.warnings.map((w, i) => (
                                            <li key={`${w.sourcePath}-${i}`} className="rounded-md border border-border/40 px-2 py-1.5">
                                                <span className="font-mono text-xs text-muted-foreground">
                                                    {w.sourcePath || "—"}
                                                </span>
                                                <span className="ml-2 text-xs text-muted-foreground">
                                                    [{w.severity}]
                                                </span>
                                                <p className="mt-0.5">{w.message}</p>
                                            </li>
                                        ))}
                                    </ul>
                                )}
                            </div>
                            <div className="jazzy-card p-4">
                                <h3 className="text-sm font-semibold">Remediation</h3>
                                {!deployability.remediation.length ? (
                                    <p className="mt-2 text-sm text-muted-foreground">
                                        No remediation items — all tracked rules passed or need manual review.
                                    </p>
                                ) : (
                                    <ul className="mt-3 space-y-3">
                                        {deployability.remediation.map((m) => (
                                            <li key={`${m.ruleId}-${m.title}`} className="rounded-lg border border-border/50 px-3 py-2">
                                                <p className="font-medium">{m.title}</p>
                                                <p className="mt-1 text-sm text-muted-foreground">{m.detail}</p>
                                                <p className="mt-1 font-mono text-xs text-muted-foreground">
                                                    {m.ruleId}
                                                </p>
                                            </li>
                                        ))}
                                    </ul>
                                )}
                            </div>
                        </>
                    )}
                </section>
            )}

            {tab === "deployments" && (
                <section className="space-y-4" aria-label="Kubernetes deployments">
                    <div className="flex flex-wrap gap-2">
                        <button
                            type="button"
                            className="rounded-lg border border-border px-3 py-1.5 text-sm hover:bg-muted"
                            onClick={() => void loadDeploymentsOnly()}
                        >
                            Refresh
                        </button>
                        {!k8sSectionAvailable && (
                            <p className="text-sm text-muted-foreground">
                                Manifest analysis may be unavailable; showing last cached deployments if any.
                            </p>
                        )}
                    </div>
                    {!deployments || deployments.length === 0 ? (
                        <EmptyState
                            title="No Deployments stored"
                            description="Run manifest analysis or ensure Deployment resources exist in your cluster YAML."
                        />
                    ) : (
                        <div className="jazzy-card overflow-x-auto p-2">
                            <table className="w-full min-w-[560px] text-left text-sm">
                                <thead>
                                    <tr className="text-muted-foreground">
                                        <th className="px-2 py-1 font-medium">Name</th>
                                        <th className="px-2 py-1 font-medium">Namespace</th>
                                        <th className="px-2 py-1 font-medium">File</th>
                                        <th className="px-2 py-1 font-medium">API</th>
                                    </tr>
                                </thead>
                                <tbody>
                                    {deployments.map((r) => (
                                        <tr key={r.id} className="border-t border-border/40">
                                            <td className="px-2 py-1 font-medium">{r.resourceName}</td>
                                            <td className="px-2 py-1 text-muted-foreground">
                                                {r.namespace ?? "—"}
                                            </td>
                                            <td className="px-2 py-1 font-mono text-xs text-muted-foreground">
                                                {r.sourceFilePath}
                                            </td>
                                            <td className="px-2 py-1 text-xs text-muted-foreground">
                                                {r.apiVersion}
                                            </td>
                                        </tr>
                                    ))}
                                </tbody>
                            </table>
                        </div>
                    )}
                </section>
            )}

            {tab === "suggestions" && (
                <section className="space-y-3" aria-label="Suggestions">
                    {!suggestions || suggestions.length === 0 ? (
                        <EmptyState
                            title="No suggestions"
                            description="The platform will add hints when Dockerfile, K8s, or scan signals stand out."
                        />
                    ) : (
                        <ul className="space-y-3">
                            {suggestions.map((s, i) => (
                                <li key={`${s.title}-${i}`} className="jazzy-card p-4">
                                    <div className="flex flex-wrap items-center gap-2">
                                        <StatusBadge
                                            status={suggestionBadge(s.severity)}
                                            label={s.severity}
                                        />
                                        <span className="font-medium">{s.title}</span>
                                    </div>
                                    <p className="mt-2 text-sm text-muted-foreground">{s.detail}</p>
                                </li>
                            ))}
                        </ul>
                    )}
                </section>
            )}

            {tab === "files" && (
                <section aria-label="Classified files">
                    {filesLoading && <LoadingState message="Loading file inventory…" />}
                    {!filesLoading && (!files || files.content.length === 0) && (
                        <EmptyState
                            title="No classified files"
                            description="Files appear after a successful repository scan."
                        />
                    )}
                    {!filesLoading && files && files.content.length > 0 && (
                        <>
                            <DataTable
                                columns={[
                                    { key: "path", header: "Path" },
                                    { key: "fileType", header: "Type" },
                                    { key: "kind", header: "Detected kind" },
                                    { key: "sha", header: "SHA" },
                                ]}
                                data={fileRows}
                                emptyMessage="No files"
                            />
                            <div className="flex items-center justify-between text-sm text-muted-foreground">
                                <span>
                                    Page {(files.page ?? 0) + 1} of{" "}
                                    {Math.max(1, files.totalPages || 1)} · {files.totalElements ?? fileRows.length}{" "}
                                    paths
                                </span>
                                <div className="flex gap-2">
                                    <button
                                        type="button"
                                        className="rounded-lg border border-border px-3 py-1 disabled:opacity-40"
                                        disabled={filesPage <= 0}
                                        onClick={() => setFilesPage((p) => Math.max(0, p - 1))}
                                    >
                                        Previous
                                    </button>
                                    <button
                                        type="button"
                                        className="rounded-lg border border-border px-3 py-1 disabled:opacity-40"
                                        disabled={filesPage >= (files.totalPages ?? 1) - 1}
                                        onClick={() => setFilesPage((p) => p + 1)}
                                    >
                                        Next
                                    </button>
                                </div>
                            </div>
                        </>
                    )}
                </section>
            )}
        </div>
    );
}
