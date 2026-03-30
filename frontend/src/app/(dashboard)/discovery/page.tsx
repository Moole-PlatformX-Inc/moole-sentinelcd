"use client";

import { useEffect, useRef, useState } from "react";
import { useSearchParams } from "next/navigation";
import { useAuth } from "@/lib/auth";
import {
    createDiscoveryJob,
    listDiscoveryJobs,
    streamDiscoveryJobs,
    type DiscoveryJobResponse,
} from "@/lib/discovery-api";
import { getOrganizations, type OrgResponse } from "@/lib/orgs-api";
import { PageHeader } from "@/components/ui/page-header";
import { ErrorState } from "@/components/ui/error-state";
import { LoadingState } from "@/components/ui/loading-state";
import { StatusBadge } from "@/components/ui/status-badge";

function jobStatusBadge(
    status: DiscoveryJobResponse["status"],
): { kind: "success" | "warning" | "error" | "info" | "default"; label: string } {
    switch (status) {
        case "COMPLETED":
            return { kind: "success", label: "Completed" };
        case "FAILED":
            return { kind: "error", label: "Failed" };
        case "PARTIAL_SUCCESS":
            return { kind: "warning", label: "Partial success" };
        case "RUNNING":
            return { kind: "info", label: "Running" };
        default:
            return { kind: "default", label: status };
    }
}

/**
 * Run organization discovery jobs and inspect job status (backs onto discovery-service / git-integration).
 */
export default function DiscoveryJobsPage() {
    const { token, user } = useAuth();
    const searchParams = useSearchParams();
    const isAdmin = user?.roles?.includes("PLATFORM_ADMIN") ?? false;

    const [orgs, setOrgs] = useState<OrgResponse[]>([]);
    const [orgsLoading, setOrgsLoading] = useState(true);
    const [orgsError, setOrgsError] = useState<string | null>(null);
    const [orgLoadAttempt, setOrgLoadAttempt] = useState(0);

    const [selectedOrgId, setSelectedOrgId] = useState("");
    const [jobs, setJobs] = useState<DiscoveryJobResponse[]>([]);
    const [jobLoading, setJobLoading] = useState(false);
    const [jobError, setJobError] = useState<string | null>(null);
    const [jobsLoading, setJobsLoading] = useState(false);
    const [streamMessage, setStreamMessage] = useState("No discovery jobs running");
    const [streamConnected, setStreamConnected] = useState(false);
    const [timeline, setTimeline] = useState<
        Array<{ id: string; at: number; jobId?: string; title: string; detail?: string }>
    >([]);
    const timelineSeq = useRef(0);

    useEffect(() => {
        async function loadOrgs() {
            setOrgsLoading(true);
            setOrgsError(null);
            try {
                const res = await getOrganizations(token!);
                setOrgs(res.data);
                const preselected = searchParams.get("orgId");
                setSelectedOrgId(
                    (prev) =>
                        prev ||
                        (preselected && res.data.some((o) => o.id === preselected)
                            ? preselected
                            : res.data[0]?.id ?? ""),
                );
            } catch {
                setOrgsError("Failed to load organizations");
            } finally {
                setOrgsLoading(false);
            }
        }
        void loadOrgs();
    }, [token, orgLoadAttempt, searchParams]);

    const runDiscovery = async () => {
        setJobLoading(true);
        setJobError(null);
        try {
            const res = await createDiscoveryJob(token!, { orgId: selectedOrgId });
            setJobs((prev) => [res.data, ...prev.filter((j) => j.id !== res.data.id)]);
        } catch {
            setJobError("Failed to start discovery job");
        } finally {
            setJobLoading(false);
        }
    };

    const refreshJobs = async () => {
        if (!selectedOrgId) return;
        setJobsLoading(true);
        try {
            const res = await listDiscoveryJobs(token!, selectedOrgId);
            setJobs(res.data);
        } catch {
            setJobError((prev) => prev ?? "Failed to load discovery jobs");
        } finally {
            setJobsLoading(false);
        }
    };

    useEffect(() => {
        if (!selectedOrgId) return;
        void refreshJobs();
        const t = setInterval(() => void refreshJobs(), 10000);
        return () => clearInterval(t);
    }, [selectedOrgId, token]);

    useEffect(() => {
        if (!selectedOrgId || !token) return;
        const controller = new AbortController();
        setStreamConnected(false);
        void streamDiscoveryJobs(
            token,
            selectedOrgId,
            (payload) => {
                setStreamConnected(true);
                setStreamMessage(payload.message);
                setJobs((prev) => {
                    const prevById = new Map(prev.map((j) => [j.id, j]));
                    const next = payload.jobs;

                    const now = Date.now();
                    const events: Array<{
                        id: string;
                        at: number;
                        jobId?: string;
                        title: string;
                        detail?: string;
                    }> = [];
                    for (const j of next) {
                        const before = prevById.get(j.id);
                        if (!before) {
                            const id = `${now}-${timelineSeq.current++}`;
                            events.push({ id, at: now, jobId: j.id, title: "Job discovered", detail: j.jobType });
                            continue;
                        }
                        if (before.status !== j.status) {
                            const id = `${now}-${timelineSeq.current++}`;
                            events.push({
                                id,
                                at: now,
                                jobId: j.id,
                                title: "Status changed",
                                detail: `${before.status} → ${j.status}`,
                            });
                        }
                        const beforeProcessed = before.processedRepos ?? 0;
                        const afterProcessed = j.processedRepos ?? 0;
                        const afterTotal = j.totalRepos ?? 0;
                        if (afterTotal > 0 && afterProcessed > beforeProcessed) {
                            const id = `${now}-${timelineSeq.current++}`;
                            events.push({
                                id,
                                at: now,
                                jobId: j.id,
                                title: "Progress",
                                detail: `processed ${afterProcessed}/${afterTotal}`,
                            });
                        }
                    }

                    if (events.length) {
                        setTimeline((prevTl) => [...events, ...prevTl].slice(0, 20));
                    }

                    return next;
                });
            },
            controller.signal,
        ).catch(() => {
            setStreamConnected(false);
        });

        return () => controller.abort();
    }, [selectedOrgId, token]);

    if (orgsLoading) {
        return (
            <div className="space-y-6">
                <PageHeader
                    title="Discovery jobs"
                    description="Enumerate GitHub repositories for an organization"
                />
                <LoadingState message="Loading organizations…" />
            </div>
        );
    }

    if (orgsError) {
        return (
            <div className="space-y-6">
                <PageHeader
                    title="Discovery jobs"
                    description="Enumerate GitHub repositories for an organization"
                />
                <ErrorState
                    message={orgsError}
                    onRetry={() => setOrgLoadAttempt((n) => n + 1)}
                />
            </div>
        );
    }

    return (
        <div className="space-y-6">
            <PageHeader
                title="Discovery jobs"
                description="Enumerate GitHub repositories for an organization"
            />

            <section className="rounded-lg border bg-card p-6 shadow-sm">
                <h2 className="text-sm font-semibold text-muted-foreground">New job</h2>
                <div className="mt-4 flex flex-wrap items-end gap-4">
                    <label
                        className="flex flex-col gap-1 text-sm"
                        htmlFor="discovery-org"
                    >
                        <span className="font-medium text-foreground">Organization</span>
                        <select
                            id="discovery-org"
                            className="h-9 min-w-[240px] rounded-md border bg-background px-3"
                            value={selectedOrgId}
                            onChange={(e) => setSelectedOrgId(e.target.value)}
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
                    {isAdmin ? (
                        <button
                            type="button"
                            onClick={() => void runDiscovery()}
                            disabled={
                                !selectedOrgId || jobLoading || orgs.length === 0
                            }
                            className="h-9 rounded-md bg-primary px-4 text-sm font-medium text-primary-foreground disabled:opacity-50"
                        >
                            {jobLoading ? "Starting…" : "Run discovery"}
                        </button>
                    ) : (
                        <p className="text-sm text-muted-foreground">
                            Platform admins can run discovery jobs.
                        </p>
                    )}
                </div>
                {jobError && (
                    <p className="mt-3 text-sm text-destructive" role="alert">
                        {jobError}
                    </p>
                )}
                {!jobError && (
                    <p className="mt-3 text-sm text-muted-foreground">
                        {streamMessage}{" "}
                        <span className="text-xs">
                            ({streamConnected ? "live updates connected" : "live updates reconnecting"})
                        </span>
                    </p>
                )}
            </section>

            <section className="rounded-lg border bg-card p-6 shadow-sm">
                <h2 className="text-sm font-semibold text-muted-foreground">Live timeline</h2>
                {timeline.length === 0 ? (
                    <p className="mt-3 text-sm text-muted-foreground">
                        No events yet. Start a discovery run to see progress here.
                    </p>
                ) : (
                    <div className="mt-4 max-h-64 overflow-y-auto pr-2">
                        <ol className="space-y-3 border-l border-border pl-4">
                            {timeline.map((e) => (
                            <li key={e.id} className="relative">
                                <span className="absolute -left-[21px] top-1.5 h-2 w-2 rounded-full bg-border" />
                                <div className="flex flex-wrap items-center gap-2">
                                    <span className="text-xs tabular-nums text-muted-foreground">
                                        {new Date(e.at).toLocaleTimeString()}
                                    </span>
                                    <span className="text-sm font-medium text-foreground">{e.title}</span>
                                    {e.jobId && (
                                        <span className="font-mono text-[10px] text-muted-foreground">
                                            {e.jobId.slice(0, 8)}…
                                        </span>
                                    )}
                                </div>
                                {e.detail && <p className="mt-1 text-xs text-muted-foreground">{e.detail}</p>}
                            </li>
                            ))}
                        </ol>
                    </div>
                )}
            </section>

            <section className="rounded-lg border bg-card p-6 shadow-sm">
                <h2 className="text-sm font-semibold text-muted-foreground">
                    Recent jobs
                </h2>
                {jobsLoading && jobs.length === 0 ? (
                    <LoadingState message="Loading discovery jobs…" />
                ) : jobs.length === 0 ? (
                    <p className="mt-3 text-sm text-muted-foreground">
                        No jobs yet for this organization.
                    </p>
                ) : (
                    <div className="mt-4 overflow-x-auto">
                        <table className="w-full text-left text-sm">
                            <thead className="text-muted-foreground">
                                <tr className="border-b border-border">
                                    <th className="px-2 py-2 font-medium">Status</th>
                                    <th className="px-2 py-2 font-medium">Type</th>
                                    <th className="px-2 py-2 font-medium">Started</th>
                                    <th className="px-2 py-2 font-medium">Completed</th>
                                    <th className="px-2 py-2 font-medium">Progress</th>
                                    <th className="px-2 py-2 font-medium">Results</th>
                                    <th className="px-2 py-2 font-medium">Message</th>
                                    <th className="px-2 py-2 font-medium">Job ID</th>
                                </tr>
                            </thead>
                            <tbody>
                                {jobs.map((job) => {
                                    const badge = jobStatusBadge(job.status);
                                    return (
                                        <tr key={job.id} className="border-b border-border/50 align-top">
                                            <td className="px-2 py-2">
                                                <StatusBadge status={badge.kind} label={badge.label} />
                                            </td>
                                            <td className="px-2 py-2">{job.jobType}</td>
                                            <td className="px-2 py-2">
                                                {job.startedAt
                                                    ? new Date(job.startedAt).toLocaleString()
                                                    : "—"}
                                            </td>
                                            <td className="px-2 py-2">
                                                {job.completedAt
                                                    ? new Date(job.completedAt).toLocaleString()
                                                    : "—"}
                                            </td>
                                            <td className="px-2 py-2">
                                                {typeof job.processedRepos === "number" &&
                                                typeof job.totalRepos === "number"
                                                    ? `${job.processedRepos}/${job.totalRepos}`
                                                    : "—"}
                                            </td>
                                            <td className="px-2 py-2">
                                                {typeof job.successRepos === "number" &&
                                                typeof job.failedRepos === "number"
                                                    ? `${job.successRepos} succeeded, ${job.failedRepos} failed`
                                                    : "—"}
                                            </td>
                                            <td className="px-2 py-2">
                                                {job.errorMessage ?? "—"}
                                            </td>
                                            <td className="px-2 py-2 font-mono text-xs">{job.id}</td>
                                        </tr>
                                    );
                                })}
                            </tbody>
                        </table>
                    </div>
                )}
            </section>
        </div>
    );
}
