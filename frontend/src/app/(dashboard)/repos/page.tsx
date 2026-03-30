"use client";

import { useCallback, useEffect, useMemo, useState } from "react";
import { useAuth } from "@/lib/auth";
import { getOrganizations, type OrgResponse } from "@/lib/orgs-api";
import {
    listRepositories,
    rescanRepository,
    type RepoPageResponse,
    type RepoResponse,
} from "@/lib/repos-api";
import Link from "next/link";
import { PageHeader } from "@/components/ui/page-header";
import { DataTable } from "@/components/ui/data-table";
import { EmptyState } from "@/components/ui/empty-state";
import { ErrorState } from "@/components/ui/error-state";
import { LoadingState } from "@/components/ui/loading-state";
import { StatusBadge } from "@/components/ui/status-badge";

function safeTotalPages(raw: number | null | undefined): number {
    if (raw == null || raw < 1) {
        return 1;
    }
    return raw;
}

function scanBadge(status: string): {
    kind: "success" | "warning" | "error" | "info" | "default";
    label: string;
} {
    const u = status == null ? "" : status.toUpperCase();
    if (u === "COMPLETED") return { kind: "success", label: status };
    if (u === "FAILED") return { kind: "error", label: status };
    if (u === "SCANNING") return { kind: "info", label: status };
    if (u === "PENDING") return { kind: "warning", label: status };
    if (u === "PARTIAL_SUCCESS") return { kind: "warning", label: "Partial success" };
    if (u === "RUNNING") return { kind: "info", label: status };
    return { kind: "default", label: status || "—" };
}

function triBool(
    v: string,
): boolean | undefined {
    if (v === "true") return true;
    if (v === "false") return false;
    return undefined;
}

function RepoTableSkeleton() {
    return (
        <div
            className="overflow-hidden rounded-lg border"
            aria-busy="true"
            aria-label="Loading repositories"
        >
            <div className="border-b bg-muted/50 px-4 py-3">
                <div className="h-4 w-1/3 animate-pulse rounded bg-muted" />
            </div>
            <div className="divide-y p-4 space-y-3">
                {Array.from({ length: 6 }).map((_, i) => (
                    <div
                        key={i}
                        className="h-10 animate-pulse rounded bg-muted"
                        style={{ width: `${Math.min(100, 85 + (i % 3) * 5)}%` }}
                    />
                ))}
            </div>
            <p className="sr-only">Loading repository inventory</p>
        </div>
    );
}

/**
 * Paginated repository inventory with search and filters.
 */
export default function RepositoriesPage() {
    const { token, user } = useAuth();
    const isAdmin = user?.roles?.includes("PLATFORM_ADMIN") ?? false;

    const [orgs, setOrgs] = useState<OrgResponse[]>([]);
    const [orgsLoading, setOrgsLoading] = useState(true);

    const [selectedOrgId, setSelectedOrgId] = useState("");
    const [searchInput, setSearchInput] = useState("");
    const [searchApplied, setSearchApplied] = useState("");
    const [scanStatus, setScanStatus] = useState("");
    const [runtimeStatus, setRuntimeStatus] = useState("");
    const [primaryLanguage, setPrimaryLanguage] = useState("");
    const [framework, setFramework] = useState("");
    const [hasDockerfile, setHasDockerfile] = useState("");
    const [hasK8s, setHasK8s] = useState("");
    const [sortBy, setSortBy] = useState("name");
    const [sortDir, setSortDir] = useState<"asc" | "desc">("asc");
    const [archivedOnly, setArchivedOnly] = useState(false);
    const [forkOnly, setForkOnly] = useState(false);
    const [page, setPage] = useState(0);
    const pageSize = 20;

    const [data, setData] = useState<RepoPageResponse | null>(null);
    const [loading, setLoading] = useState(false);
    const [error, setError] = useState<string | null>(null);
    const [refreshNonce, setRefreshNonce] = useState(0);
    const [rescanId, setRescanId] = useState<string | null>(null);

    useEffect(() => {
        async function loadOrgs() {
            setOrgsLoading(true);
            try {
                const res = await getOrganizations(token!);
                setOrgs(res.data);
                setSelectedOrgId((prev) => prev || (res.data[0]?.id ?? ""));
            } finally {
                setOrgsLoading(false);
            }
        }
        void loadOrgs();
    }, [token]);

    useEffect(() => {
        if (!token || !selectedOrgId) {
            setLoading(false);
            return;
        }
        let cancelled = false;
        async function loadRepos() {
            setLoading(true);
            setError(null);
            try {
                const res = await listRepositories(token, {
                    orgId: selectedOrgId,
                    search: searchApplied || undefined,
                    scanStatus: scanStatus || undefined,
                    runtimeStatus: runtimeStatus || undefined,
                    primaryLanguage: primaryLanguage.trim() || undefined,
                    framework: framework.trim() || undefined,
                    hasDockerfile: triBool(hasDockerfile),
                    hasK8s: triBool(hasK8s),
                    sortBy: sortBy || undefined,
                    sortDir,
                    archived: archivedOnly ? true : undefined,
                    fork: forkOnly ? true : undefined,
                    page,
                    size: pageSize,
                });
                if (!cancelled) {
                    setData(res.data);
                }
            } catch {
                if (!cancelled) {
                    setError("Failed to load repositories");
                }
            } finally {
                if (!cancelled) {
                    setLoading(false);
                }
            }
        }
        void loadRepos();
        return () => {
            cancelled = true;
        };
    }, [
        token,
        selectedOrgId,
        searchApplied,
        scanStatus,
        runtimeStatus,
        primaryLanguage,
        framework,
        hasDockerfile,
        hasK8s,
        sortBy,
        sortDir,
        archivedOnly,
        forkOnly,
        page,
        pageSize,
        refreshNonce,
    ]);

    const columns = useMemo(
        () => [
            { key: "name", header: "Repository" },
            { key: "fullName", header: "Full name" },
            { key: "defaultBranch", header: "Branch" },
            { key: "scanStatus", header: "Scan" },
            { key: "flags", header: "Flags" },
            { key: "actions", header: "Actions" },
        ],
        [],
    );

    const runRescan = useCallback(
        async (repoId: string) => {
            setRescanId(repoId);
            setError(null);
            try {
                await rescanRepository(token!, repoId);
                setRefreshNonce((n) => n + 1);
            } catch {
                setError("Rescan failed");
            } finally {
                setRescanId(null);
            }
        },
        [token],
    );

    const rows = useMemo(() => {
        const content: RepoResponse[] = data?.content ?? [];
        return content.map((r) => {
            const b = scanBadge(r.scanStatus);
            return {
                name: (
                    <Link
                        href={`/repos/${r.id}`}
                        className="font-medium text-primary hover:underline"
                    >
                        {r.name}
                    </Link>
                ),
                fullName: r.fullName,
                defaultBranch: r.defaultBranch,
                scanStatus: <StatusBadge status={b.kind} label={b.label} />,
                flags: (
                    <span className="text-xs text-muted-foreground">
                        {[
                            r.archived ? "archived" : null,
                            r.fork ? "fork" : null,
                        ]
                            .filter(Boolean)
                            .join(", ") || "—"}
                    </span>
                ),
                actions: isAdmin ? (
                    <button
                        type="button"
                        className="text-xs font-medium text-primary underline disabled:opacity-50"
                        disabled={rescanId === r.id}
                        onClick={() => void runRescan(r.id)}
                    >
                        {rescanId === r.id ? "Rescanning…" : "Rescan"}
                    </button>
                ) : (
                    <span className="text-xs text-muted-foreground">—</span>
                ),
            };
        });
    }, [data, isAdmin, rescanId, runRescan]);

    const applyFilters = () => {
        setPage(0);
        setSearchApplied(searchInput.trim());
        setRefreshNonce((n) => n + 1);
    };

    if (orgsLoading) {
        return (
            <div className="space-y-6">
                <PageHeader
                    title="Repositories"
                    description="Inventory discovered from GitHub"
                />
                <LoadingState message="Loading…" />
            </div>
        );
    }

    if (orgs.length === 0) {
        return (
            <div className="space-y-6">
                <PageHeader
                    title="Repositories"
                    description="Inventory discovered from GitHub"
                />
                <EmptyState
                    title="No organizations"
                    description="Add an organization before listing repositories."
                />
            </div>
        );
    }

    return (
        <div className="space-y-6">
            <PageHeader
                title="Repositories"
                description="Inventory discovered from GitHub"
            />

            <section className="jazzy-card flex flex-col gap-4 p-4 md:flex-row md:flex-wrap md:items-end">
                <label className="flex flex-col gap-1 text-sm" htmlFor="repo-org">
                    <span className="font-medium">Organization</span>
                    <select
                        id="repo-org"
                        className="h-9 min-w-[200px] rounded-md border bg-background px-3"
                        value={selectedOrgId}
                        onChange={(e) => {
                            setSelectedOrgId(e.target.value);
                            setPage(0);
                        }}
                        disabled={orgs.length === 0}
                    >
                        {orgs.map((o) => (
                            <option key={o.id} value={o.id}>
                                {o.name}
                            </option>
                        ))}
                    </select>
                </label>
                <label className="flex flex-col gap-1 text-sm" htmlFor="repo-search">
                    <span className="font-medium">Search</span>
                    <input
                        id="repo-search"
                        className="h-9 min-w-[200px] rounded-md border bg-background px-3"
                        value={searchInput}
                        onChange={(e) => setSearchInput(e.target.value)}
                        placeholder="Name or full name"
                    />
                </label>
                <label className="flex flex-col gap-1 text-sm" htmlFor="repo-scan">
                    <span className="font-medium">Scan status</span>
                    <select
                        id="repo-scan"
                        aria-label="Scan status filter"
                        className="h-9 min-w-[160px] rounded-md border bg-background px-3"
                        value={scanStatus}
                        onChange={(e) => {
                            setScanStatus(e.target.value);
                            setPage(0);
                        }}
                    >
                        <option value="">Any</option>
                        <option value="PENDING">PENDING</option>
                        <option value="SCANNING">SCANNING</option>
                        <option value="COMPLETED">COMPLETED</option>
                        <option value="FAILED">FAILED</option>
                    </select>
                </label>
                <label className="flex flex-col gap-1 text-sm" htmlFor="repo-runtime">
                    <span className="font-medium">Runtime status</span>
                    <select
                        id="repo-runtime"
                        aria-label="Runtime status filter"
                        className="h-9 min-w-[160px] rounded-md border bg-background px-3"
                        value={runtimeStatus}
                        onChange={(e) => {
                            setRuntimeStatus(e.target.value);
                            setPage(0);
                        }}
                    >
                        <option value="">Any</option>
                        <option value="PENDING">PENDING</option>
                        <option value="SCANNING">SCANNING</option>
                        <option value="COMPLETED">COMPLETED</option>
                        <option value="FAILED">FAILED</option>
                    </select>
                </label>
                <label className="flex flex-col gap-1 text-sm" htmlFor="repo-lang">
                    <span className="font-medium">Language</span>
                    <input
                        id="repo-lang"
                        className="h-9 min-w-[120px] rounded-md border bg-background px-3"
                        value={primaryLanguage}
                        onChange={(e) => {
                            setPrimaryLanguage(e.target.value);
                            setPage(0);
                        }}
                        placeholder="e.g. Java"
                    />
                </label>
                <label className="flex flex-col gap-1 text-sm" htmlFor="repo-fw">
                    <span className="font-medium">Framework</span>
                    <input
                        id="repo-fw"
                        className="h-9 min-w-[120px] rounded-md border bg-background px-3"
                        value={framework}
                        onChange={(e) => {
                            setFramework(e.target.value);
                            setPage(0);
                        }}
                        placeholder="e.g. Spring"
                    />
                </label>
                <label className="flex flex-col gap-1 text-sm" htmlFor="repo-docker">
                    <span className="font-medium">Dockerfile</span>
                    <select
                        id="repo-docker"
                        aria-label="Dockerfile filter"
                        className="h-9 min-w-[120px] rounded-md border bg-background px-3"
                        value={hasDockerfile}
                        onChange={(e) => {
                            setHasDockerfile(e.target.value);
                            setPage(0);
                        }}
                    >
                        <option value="">Any</option>
                        <option value="true">Yes</option>
                        <option value="false">No</option>
                    </select>
                </label>
                <label className="flex flex-col gap-1 text-sm" htmlFor="repo-k8s">
                    <span className="font-medium">K8s manifest</span>
                    <select
                        id="repo-k8s"
                        aria-label="Kubernetes manifest filter"
                        className="h-9 min-w-[120px] rounded-md border bg-background px-3"
                        value={hasK8s}
                        onChange={(e) => {
                            setHasK8s(e.target.value);
                            setPage(0);
                        }}
                    >
                        <option value="">Any</option>
                        <option value="true">Yes</option>
                        <option value="false">No</option>
                    </select>
                </label>
                <label className="flex flex-col gap-1 text-sm" htmlFor="repo-sort">
                    <span className="font-medium">Sort</span>
                    <div className="flex gap-2">
                        <select
                            id="repo-sort"
                            aria-label="Sort field"
                            className="h-9 min-w-[140px] rounded-md border bg-background px-2"
                            value={sortBy}
                            onChange={(e) => {
                                setSortBy(e.target.value);
                                setPage(0);
                            }}
                        >
                            <option value="name">Name</option>
                            <option value="fullName">Full name</option>
                            <option value="primaryLanguage">Language</option>
                            <option value="scanStatus">Scan status</option>
                            <option value="lastScanAt">Last scan</option>
                            <option value="createdAt">Created</option>
                        </select>
                        <select
                            id="repo-sort-dir"
                            aria-label="Sort direction"
                            className="h-9 min-w-[100px] rounded-md border bg-background px-2"
                            value={sortDir}
                            onChange={(e) => {
                                setSortDir(e.target.value as "asc" | "desc");
                                setPage(0);
                            }}
                        >
                            <option value="asc">Asc</option>
                            <option value="desc">Desc</option>
                        </select>
                    </div>
                </label>
                <label className="flex items-center gap-2 text-sm">
                    <input
                        type="checkbox"
                        checked={archivedOnly}
                        onChange={(e) => {
                            setArchivedOnly(e.target.checked);
                            setPage(0);
                        }}
                    />
                    Archived only
                </label>
                <label className="flex items-center gap-2 text-sm">
                    <input
                        type="checkbox"
                        checked={forkOnly}
                        onChange={(e) => {
                            setForkOnly(e.target.checked);
                            setPage(0);
                        }}
                    />
                    Forks only
                </label>
                <button
                    type="button"
                    className="h-9 rounded-md bg-secondary px-4 text-sm font-medium"
                    onClick={() => applyFilters()}
                >
                    Apply search
                </button>
            </section>

            {error && (
                <ErrorState
                    message={error}
                    onRetry={() => {
                        setError(null);
                        setRefreshNonce((n) => n + 1);
                    }}
                />
            )}

            {!error && loading && <RepoTableSkeleton />}

            {!error && !loading && (data?.content.length ?? 0) === 0 && (
                <EmptyState
                    title="No repositories"
                    description="Run a discovery job for this organization or adjust filters."
                />
            )}

            {!error && !loading && (data?.content.length ?? 0) > 0 && (
                <>
                    <DataTable columns={columns} data={rows} emptyMessage="No repositories" />
                    <div className="flex items-center justify-between text-sm text-muted-foreground">
                        <span>
                            Page {(data?.page ?? 0) + 1} of {safeTotalPages(data!.totalPages)} (
                            {data?.totalElements ?? 0}{" "}
                            repos)
                        </span>
                        <div className="flex gap-2">
                            <button
                                type="button"
                                className="rounded-md border px-3 py-1 hover:bg-accent disabled:opacity-40"
                                disabled={page <= 0}
                                onClick={() => setPage((p) => Math.max(0, p - 1))}
                            >
                                Previous
                            </button>
                            <button
                                type="button"
                                className="rounded-md border px-3 py-1 hover:bg-accent disabled:opacity-40"
                                disabled={
                                    page >= safeTotalPages(data!.totalPages) - 1
                                }
                                onClick={() => setPage((p) => p + 1)}
                            >
                                Next
                            </button>
                        </div>
                    </div>
                </>
            )}
        </div>
    );
}
