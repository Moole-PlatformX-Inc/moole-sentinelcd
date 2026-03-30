"use client";

import { useCallback, useEffect, useState } from "react";
import Link from "next/link";
import { useParams } from "next/navigation";
import { useAuth } from "@/lib/auth";
import {
    createDeployment,
    getDeployment,
    listClusters,
    listDeploymentEvents,
    retryDeployment,
    rollbackDeployment,
    type ClusterSummaryResponse,
    type DeploymentEventResponse,
    type DeploymentRunResponse,
    type DeploymentStepResponse,
} from "@/lib/deployments-api";
import {
    getOrgEnvironments,
    listOrgAgents,
    listRepoManifestGroups,
    type OrgAgentSummaryResponse,
    type OrgEnvironmentResponse,
    type RepositoryManifestGroupResponse,
} from "@/lib/agents-api";
import {
    getRepository,
    getRepositoryDeployability,
    listK8sResources,
    type K8sResourceResponse,
    type RepoResponse,
    type RepositoryDeployabilityResponse,
} from "@/lib/repos-api";
import { ApiError } from "@/lib/api";
import { PageHeader } from "@/components/ui/page-header";
import { ErrorState } from "@/components/ui/error-state";
import { LoadingState } from "@/components/ui/loading-state";
import { StatusBadge } from "@/components/ui/status-badge";

const NAMESPACE_PRESETS = ["default", "staging", "production", "kube-system"] as const;

type WizardStep = 0 | 1 | 2 | 3;

function stepStatusBadge(
    status: string,
): "success" | "warning" | "error" | "info" | "default" {
    const u = status.toUpperCase();
    if (u === "SUCCEEDED") return "success";
    if (u === "FAILED") return "error";
    if (u === "RUNNING") return "info";
    if (u === "PENDING") return "warning";
    if (u === "SKIPPED") return "default";
    return "default";
}

/**
 * Deployment wizard: target cluster, manifest review, approval, and execution timeline.
 */
export default function RepoDeployWizardPage() {
    const params = useParams();
    const repoId = typeof params.repoId === "string" ? params.repoId : "";
    const { token, user } = useAuth();
    const canDeploy =
        user?.roles?.includes("PLATFORM_ADMIN") ||
        user?.roles?.includes("DEVOPS_ENGINEER");

    const [step, setStep] = useState<WizardStep>(0);
    const [repo, setRepo] = useState<RepoResponse | null>(null);
    const [deployability, setDeployability] = useState<RepositoryDeployabilityResponse | null>(null);
    const [clusters, setClusters] = useState<ClusterSummaryResponse[] | null>(null);
    const [k8sResources, setK8sResources] = useState<K8sResourceResponse[] | null>(null);
    const [manifestGroups, setManifestGroups] = useState<RepositoryManifestGroupResponse[] | null>(null);
    const [agents, setAgents] = useState<OrgAgentSummaryResponse[] | null>(null);
    const [environments, setEnvironments] = useState<OrgEnvironmentResponse[] | null>(null);

    const [clusterId, setClusterId] = useState("");
    const [agentId, setAgentId] = useState("");
    const [manifestGroupId, setManifestGroupId] = useState("");
    const [targetEnvironment, setTargetEnvironment] = useState("DEV");
    const [namespace, setNamespace] = useState("default");
    const [imageTag, setImageTag] = useState("");
    const [replicas, setReplicas] = useState("");
    const [ingressHost, setIngressHost] = useState("");

    const [deployment, setDeployment] = useState<DeploymentRunResponse | null>(null);
    const [events, setEvents] = useState<DeploymentEventResponse[] | null>(null);

    const [loading, setLoading] = useState(true);
    const [pageError, setPageError] = useState<string | null>(null);
    const [actionError, setActionError] = useState<string | null>(null);
    const [submitting, setSubmitting] = useState(false);

    const loadCore = useCallback(async () => {
        if (!token || !repoId) return;
        setLoading(true);
        setPageError(null);
        try {
            const [r, d] = await Promise.all([
                getRepository(token, repoId),
                getRepositoryDeployability(token, repoId),
            ]);
            setRepo(r.data);
            setDeployability(d.data);
            const orgId = r.data.orgId;
            const [c, mg, a, envs] = await Promise.all([
                listClusters(token, orgId),
                listRepoManifestGroups(token, repoId),
                listOrgAgents(token, orgId),
                getOrgEnvironments(token, orgId, "default"),
            ]);
            setClusters(c.data);
            setManifestGroups(mg.data);
            setAgents(a.data);
            setEnvironments(envs.data);

            setClusterId((prev) => prev || c.data[0]?.id || "");
            const firstDeployable = mg.data.find((g) => g.deployable);
            setManifestGroupId((prev) => prev || firstDeployable?.id || "");
            const firstAgent = a.data.find((x) => x.status?.toUpperCase() === "ACTIVE");
            setAgentId((prev) => prev || firstAgent?.id || "");
            const firstEnv =
                envs.data.find((e) => e.active)?.environmentName?.toUpperCase() ?? "DEV";
            setTargetEnvironment((prev) => prev || firstEnv);
        } catch (e) {
            setPageError(e instanceof ApiError ? e.message : "Failed to load repository");
        } finally {
            setLoading(false);
        }
    }, [token, repoId]);

    useEffect(() => {
        void loadCore();
    }, [loadCore]);

    useEffect(() => {
        if (!token || !repoId || step < 1) return;
        let cancelled = false;
        void (async () => {
            try {
                const res = await listK8sResources(token, repoId);
                if (!cancelled) setK8sResources(res.data);
            } catch {
                if (!cancelled) setK8sResources([]);
            }
        })();
        return () => {
            cancelled = true;
        };
    }, [token, repoId, step]);

    useEffect(() => {
        if (!token || !deployment?.id || step !== 3) return;
        const id = deployment.id;
        let cancelled = false;
        const tick = async () => {
            try {
                const [dr, ev] = await Promise.all([
                    getDeployment(token, id),
                    listDeploymentEvents(token, id),
                ]);
                if (!cancelled) {
                    setDeployment(dr.data);
                    setEvents(ev.data);
                }
            } catch {
                /* keep last good snapshot */
            }
        };
        void tick();
        const t = setInterval(() => void tick(), 3000);
        return () => {
            cancelled = true;
            clearInterval(t);
        };
    }, [token, deployment?.id, step]);

    const deployable =
        deployability?.deployable === true &&
        deployability.status?.toUpperCase() === "DEPLOYABLE";

    const eligibleAgents =
        (agents ?? []).filter((a) => {
            if (!a.status || a.status.toUpperCase() !== "ACTIVE") return false;
            const env = targetEnvironment.trim();
            if (!env) return true;
            return (a.supportedEnvironments ?? []).some(
                (e) => e.toUpperCase() === env.toUpperCase(),
            );
        }) ?? [];

    const manifestK8sResources =
        k8sResources === null
            ? null
            : Array.isArray(k8sResources)
              ? k8sResources
              : [];

    const onSubmitDeploy = async () => {
        if (
            !token ||
            !clusterId ||
            !agentId ||
            !manifestGroupId ||
            !targetEnvironment.trim()
        )
            return;
        setSubmitting(true);
        setActionError(null);
        try {
            const body: Parameters<typeof createDeployment>[1] = {
                repoId,
                clusterId,
                agentId,
                manifestGroupId,
                targetEnvironment: targetEnvironment.trim(),
            };
            if (namespace.trim()) body.namespace = namespace.trim();
            if (imageTag.trim()) body.imageTag = imageTag.trim();
            if (replicas.trim()) {
                const n = Number.parseInt(replicas, 10);
                if (!Number.isNaN(n)) body.replicas = n;
            }
            if (ingressHost.trim()) body.ingressHost = ingressHost.trim();
            const res = await createDeployment(token, body);
            setDeployment(res.data);
            setStep(3);
        } catch (e) {
            setActionError(
                e instanceof ApiError ? e.message : "Deployment request failed",
            );
        } finally {
            setSubmitting(false);
        }
    };

    const onRetry = async () => {
        if (!token || !deployment?.id) return;
        setActionError(null);
        try {
            const res = await retryDeployment(token, deployment.id);
            setDeployment(res.data);
        } catch (e) {
            setActionError(e instanceof ApiError ? e.message : "Retry failed");
        }
    };

    const onRollback = async () => {
        if (!token || !deployment?.id) return;
        setActionError(null);
        try {
            const res = await rollbackDeployment(token, deployment.id);
            setDeployment(res.data);
        } catch (e) {
            setActionError(e instanceof ApiError ? e.message : "Rollback failed");
        }
    };

    if (!token) {
        return <ErrorState title="Sign in required" message="Authenticate to open the deploy wizard." />;
    }

    if (!canDeploy) {
        return (
            <ErrorState
                title="Not authorized"
                message="You do not have access to deploy. Ask an admin to grant PLATFORM_ADMIN or DEVOPS_ENGINEER."
            />
        );
    }

    if (loading) {
        return <LoadingState message="Loading repository…" />;
    }

    if (pageError || !repo) {
        return <ErrorState title="Could not load" message={pageError ?? "Repository missing"} />;
    }

    const stepLabels = ["Target", "Manifest review", "Approval", "Progress"] as const;

    return (
        <div className="space-y-8">
            <PageHeader
                title="Deploy"
                description={`${repo.fullName} — guided deployment`}
                actions={
                    <Link
                        href={`/repos/${repoId}`}
                        className="text-sm text-primary underline"
                    >
                        ← Back to repository
                    </Link>
                }
            />

            <nav aria-label="Wizard progress" className="flex flex-wrap gap-2">
                {stepLabels.map((label, i) => (
                    <div
                        key={label}
                        className={
                            step === i
                                ? "rounded-md border border-primary bg-primary/10 px-3 py-1 text-sm font-medium text-primary"
                                : step > i
                                  ? "rounded-md border border-border px-3 py-1 text-sm text-muted-foreground line-through"
                                  : "rounded-md border border-dashed border-border px-3 py-1 text-sm text-muted-foreground"
                        }
                    >
                        {i + 1}. {label}
                    </div>
                ))}
            </nav>

            {!deployable && (
                <ErrorState
                    title="Not deployable"
                    message={
                        deployability
                            ? `Status ${deployability.status}. Fix manifest issues before deploying.`
                            : "Deployability could not be determined."
                    }
                />
            )}

            {deployable && step === 0 && (
                <section className="space-y-4 rounded-lg border border-border p-4">
                    <h2 className="text-lg font-semibold">Target</h2>
                    <div className="grid gap-4 md:grid-cols-2">
                        <label className="block space-y-1">
                            <span className="text-sm font-medium">Cluster</span>
                            <select
                                className="w-full rounded-md border border-input bg-background px-3 py-2 text-sm"
                                value={clusterId}
                                onChange={(e) => setClusterId(e.target.value)}
                                required
                            >
                                <option value="">Select cluster…</option>
                                {(clusters ?? []).map((c) => (
                                    <option key={c.id} value={c.id}>
                                        {c.name} ({c.status})
                                    </option>
                                ))}
                            </select>
                        </label>
                        <label className="block space-y-1">
                            <span className="text-sm font-medium">Environment</span>
                            <select
                                className="w-full rounded-md border border-input bg-background px-3 py-2 text-sm"
                                value={targetEnvironment}
                                onChange={(e) => setTargetEnvironment(e.target.value)}
                                required
                            >
                                {(environments ?? []).filter((e) => e.active).length === 0 ? (
                                    <>
                                        <option value="DEV">DEV</option>
                                        <option value="QA">QA</option>
                                        <option value="UAT">UAT</option>
                                        <option value="PROD">PROD</option>
                                    </>
                                ) : (
                                    (environments ?? [])
                                        .filter((e) => e.active)
                                        .map((e) => (
                                            <option key={e.id} value={e.environmentName}>
                                                {e.environmentName}
                                            </option>
                                        ))
                                )}
                            </select>
                        </label>
                        <label className="block space-y-1">
                            <span className="text-sm font-medium">Agent</span>
                            <select
                                className="w-full rounded-md border border-input bg-background px-3 py-2 text-sm"
                                value={agentId}
                                onChange={(e) => setAgentId(e.target.value)}
                                required
                            >
                                <option value="">Select agent…</option>
                                {eligibleAgents.map((a) => (
                                    <option key={a.id} value={a.id}>
                                        {a.agentName} ({a.status})
                                    </option>
                                ))}
                            </select>
                            <div className="text-xs text-muted-foreground">
                                Active agents filtered by environment support.
                            </div>
                        </label>
                        <label className="block space-y-1">
                            <span className="text-sm font-medium">Manifest group</span>
                            <select
                                className="w-full rounded-md border border-input bg-background px-3 py-2 text-sm"
                                value={manifestGroupId}
                                onChange={(e) => setManifestGroupId(e.target.value)}
                                required
                            >
                                <option value="">Select manifest group…</option>
                                {(manifestGroups ?? []).map((g) => (
                                    <option key={g.id} value={g.id} disabled={!g.deployable}>
                                        {g.groupName} — {g.relativePath}
                                        {!g.deployable ? " (not deployable)" : ""}
                                    </option>
                                ))}
                            </select>
                        </label>
                        <label className="block space-y-1">
                            <span className="text-sm font-medium">Namespace override</span>
                            <input
                                className="w-full rounded-md border border-input bg-background px-3 py-2 text-sm"
                                list="deploy-namespace-presets"
                                value={namespace}
                                onChange={(e) => setNamespace(e.target.value)}
                            />
                            <datalist id="deploy-namespace-presets">
                                {NAMESPACE_PRESETS.map((n) => (
                                    <option key={n} value={n} />
                                ))}
                            </datalist>
                        </label>
                        <label className="block space-y-1">
                            <span className="text-sm font-medium">Image tag</span>
                            <input
                                className="w-full rounded-md border border-input bg-background px-3 py-2 text-sm"
                                value={imageTag}
                                onChange={(e) => setImageTag(e.target.value)}
                                placeholder="e.g. 1.4.2"
                            />
                        </label>
                        <label className="block space-y-1">
                            <span className="text-sm font-medium">Replicas</span>
                            <input
                                type="number"
                                min={1}
                                max={100}
                                className="w-full rounded-md border border-input bg-background px-3 py-2 text-sm"
                                value={replicas}
                                onChange={(e) => setReplicas(e.target.value)}
                                placeholder="default from manifest"
                            />
                        </label>
                        <label className="block space-y-1 md:col-span-2">
                            <span className="text-sm font-medium">Ingress host</span>
                            <input
                                className="w-full rounded-md border border-input bg-background px-3 py-2 text-sm"
                                value={ingressHost}
                                onChange={(e) => setIngressHost(e.target.value)}
                                placeholder="app.example.com"
                            />
                        </label>
                    </div>
                    <div className="flex justify-end">
                        <button
                            type="button"
                            className="rounded-md bg-primary px-4 py-2 text-sm font-medium text-primary-foreground disabled:opacity-50"
                            disabled={
                                !clusterId ||
                                !agentId ||
                                !manifestGroupId ||
                                !targetEnvironment.trim()
                            }
                            onClick={() => setStep(1)}
                        >
                            Next
                        </button>
                    </div>
                </section>
            )}

            {deployable && step === 1 && (
                <section className="space-y-4 rounded-lg border border-border p-4">
                    <h2 className="text-lg font-semibold">Manifest review</h2>
                    <p className="text-sm text-muted-foreground">
                        Resources discovered for this repository (from manifest analysis). The orchestrator
                        will plan Deployment and Service stubs for the target namespace.
                    </p>
                    {manifestK8sResources === null ? (
                        <LoadingState message="Loading Kubernetes resources…" />
                    ) : manifestK8sResources.length === 0 ? (
                        <p className="text-sm text-muted-foreground">No resources listed yet.</p>
                    ) : (
                        <ul className="max-h-64 space-y-2 overflow-auto text-sm">
                            {manifestK8sResources.map((r) => (
                                <li
                                    key={r.id}
                                    className="rounded border border-border px-2 py-1 font-mono text-xs"
                                >
                                    {r.resourceKind}/{r.resourceName}
                                    {r.namespace ? ` · ns ${r.namespace}` : ""}
                                </li>
                            ))}
                        </ul>
                    )}
                    <div className="flex justify-between">
                        <button
                            type="button"
                            className="text-sm text-primary underline"
                            onClick={() => setStep(0)}
                        >
                            Back
                        </button>
                        <button
                            type="button"
                            className="rounded-md bg-primary px-4 py-2 text-sm font-medium text-primary-foreground"
                            onClick={() => setStep(2)}
                        >
                            Next
                        </button>
                    </div>
                </section>
            )}

            {deployable && step === 2 && (
                <section className="space-y-4 rounded-lg border border-border p-4">
                    <h2 className="text-lg font-semibold">Approval</h2>
                    <ul className="list-inside list-disc text-sm text-muted-foreground">
                        <li>Cluster and overrides will be sent to the deployment orchestrator.</li>
                        <li>The service validates DEPLOYABLE status before enqueueing agent work.</li>
                    </ul>
                    {actionError && (
                        <p className="rounded-md border border-destructive/50 bg-destructive/10 px-3 py-2 text-sm text-destructive">
                            {actionError}
                        </p>
                    )}
                    <div className="flex justify-between">
                        <button
                            type="button"
                            className="text-sm text-primary underline"
                            onClick={() => setStep(1)}
                        >
                            Back
                        </button>
                        <button
                            type="button"
                            className="rounded-md bg-primary px-4 py-2 text-sm font-medium text-primary-foreground disabled:opacity-50"
                            disabled={submitting}
                            onClick={() => void onSubmitDeploy()}
                        >
                            {submitting ? "Starting…" : "Start deployment"}
                        </button>
                    </div>
                </section>
            )}

            {deployable && step === 3 && deployment && (
                <section className="space-y-6">
                    <div className="flex flex-wrap items-center gap-3">
                        <h2 className="text-lg font-semibold">Execution</h2>
                        <StatusBadge status="info" label={deployment.status.replace(/_/g, " ")} />
                        {deployment.errorMessage && (
                            <span className="text-sm text-destructive">{deployment.errorMessage}</span>
                        )}
                    </div>
                    {actionError && (
                        <p className="rounded-md border border-destructive/50 bg-destructive/10 px-3 py-2 text-sm text-destructive">
                            {actionError}
                        </p>
                    )}
                    <div className="grid gap-8 md:grid-cols-2">
                        <div>
                            <h3 className="mb-2 text-sm font-medium text-muted-foreground">
                                Step timeline
                            </h3>
                            <ol className="space-y-3 border-l border-border pl-4">
                                {deployment.steps
                                    .slice()
                                    .sort((a, b) => a.stepOrder - b.stepOrder)
                                    .map((s: DeploymentStepResponse) => (
                                        <li key={`${s.stepOrder}-${s.stepType}`} className="relative">
                                            <span className="absolute -left-[21px] top-1.5 h-2 w-2 rounded-full bg-border" />
                                            <div className="flex flex-wrap items-center gap-2">
                                                <StatusBadge
                                                    status={stepStatusBadge(s.status)}
                                                    label={s.status}
                                                />
                                                <span className="text-sm font-medium">
                                                    {s.stepType.replace(/_/g, " ")}
                                                </span>
                                            </div>
                                            {s.message && (
                                                <p className="mt-1 text-xs text-muted-foreground">
                                                    {s.message}
                                                </p>
                                            )}
                                        </li>
                                    ))}
                            </ol>
                        </div>
                        <div>
                            <h3 className="mb-2 text-sm font-medium text-muted-foreground">Events</h3>
                            {events === null ? (
                                <LoadingState message="Loading events…" />
                            ) : (
                                <ul className="space-y-2 text-xs">
                                    {events.map((ev, idx) => (
                                        <li key={`${ev.timestamp}-${idx}`} className="rounded border border-border p-2">
                                            <div className="font-medium">{ev.type}</div>
                                            <div className="text-muted-foreground">{ev.message}</div>
                                            <div className="tabular-nums text-muted-foreground">
                                                {new Date(ev.timestamp).toLocaleString()}
                                            </div>
                                        </li>
                                    ))}
                                </ul>
                            )}
                        </div>
                    </div>
                    <div className="flex flex-wrap gap-2">
                        {deployment.status === "FAILED" && (
                            <button
                                type="button"
                                className="rounded-md border border-border px-3 py-1.5 text-sm"
                                onClick={() => void onRetry()}
                            >
                                Retry
                            </button>
                        )}
                        {(deployment.status === "EXECUTING" ||
                            deployment.status === "FAILED" ||
                            deployment.status === "SUCCEEDED") && (
                            <button
                                type="button"
                                className="rounded-md border border-border px-3 py-1.5 text-sm"
                                onClick={() => void onRollback()}
                            >
                                Rollback
                            </button>
                        )}
                    </div>
                </section>
            )}
        </div>
    );
}
