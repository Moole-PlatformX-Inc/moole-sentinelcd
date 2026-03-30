"use client";

import { useEffect, useMemo, useState } from "react";
import Link from "next/link";
import { useParams } from "next/navigation";
import { useAuth } from "@/lib/auth";
import {
    generateAgentStartupCommand,
    getOrgEnvironments,
    listOrgAgents,
    type OrgAgentSummaryResponse,
    type OrgEnvironmentResponse,
} from "@/lib/agents-api";
import { ApiError } from "@/lib/api";
import { PageHeader } from "@/components/ui/page-header";
import { DataTable } from "@/components/ui/data-table";
import { ErrorState } from "@/components/ui/error-state";
import { LoadingState } from "@/components/ui/loading-state";
import { Modal } from "@/components/ui/modal";
import { StatusBadge } from "@/components/ui/status-badge";

type Badge = "success" | "warning" | "error" | "info" | "default";

function statusBadge(status: string): { kind: Badge; label: string } {
    const u = status.toUpperCase();
    if (u === "ACTIVE") return { kind: "success", label: "Active" };
    if (u === "OFFLINE") return { kind: "warning", label: "Offline" };
    if (u === "REGISTERING") return { kind: "info", label: "Registering" };
    return { kind: "default", label: status };
}

export default function OrgAgentsPage() {
    const params = useParams();
    const orgId = typeof params.orgId === "string" ? params.orgId : "";
    const { token, user } = useAuth();
    const canManage =
        user?.roles?.includes("PLATFORM_ADMIN") ||
        user?.roles?.includes("DEVOPS_ENGINEER");

    const [agents, setAgents] = useState<OrgAgentSummaryResponse[]>([]);
    const [envs, setEnvs] = useState<OrgEnvironmentResponse[]>([]);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState<string | null>(null);

    const [statusFilter, setStatusFilter] = useState<string>("ACTIVE");
    const [envFilter, setEnvFilter] = useState<string>("");

    const [openCmd, setOpenCmd] = useState(false);
    const [cmdError, setCmdError] = useState<string | null>(null);
    const [cmdLoading, setCmdLoading] = useState(false);
    const [command, setCommand] = useState<string>("");
    const [agentName, setAgentName] = useState("agent-1");
    const [supportedEnvs, setSupportedEnvs] = useState("DEV");
    const [allowedNamespaces, setAllowedNamespaces] = useState("default");
    const [allowedOperations, setAllowedOperations] = useState("APPLY_MANIFESTS,ROLLBACK_MANIFESTS");
    const [localDevMode, setLocalDevMode] = useState(true);

    useEffect(() => {
        if (!token || !orgId) return;
        let cancelled = false;
        void (async () => {
            setLoading(true);
            setError(null);
            try {
                const [a, e] = await Promise.all([
                    listOrgAgents(token, orgId),
                    getOrgEnvironments(token, orgId, "default"),
                ]);
                if (cancelled) return;
                setAgents(a.data);
                setEnvs(e.data);
            } catch (ex) {
                if (cancelled) return;
                setError(ex instanceof ApiError ? ex.message : "Failed to load agents");
            } finally {
                if (!cancelled) setLoading(false);
            }
        })();
        return () => {
            cancelled = true;
        };
    }, [token, orgId]);

    const filtered = useMemo(() => {
        const s = statusFilter.trim().toUpperCase();
        const env = envFilter.trim().toUpperCase();
        return agents.filter((a) => {
            if (s && a.status.toUpperCase() !== s) return false;
            if (env) {
                return (a.supportedEnvironments ?? []).some(
                    (e) => e.toUpperCase() === env,
                );
            }
            return true;
        });
    }, [agents, statusFilter, envFilter]);

    const columns = useMemo(
        () => [
            { key: "agentName", header: "Agent" },
            { key: "status", header: "Status" },
            { key: "lastHeartbeatAt", header: "Heartbeat" },
            { key: "supportedEnvironments", header: "Environments" },
            { key: "policy", header: "Policy" },
            { key: "actions", header: "Actions" },
        ],
        [],
    );

    const rows = useMemo(() => {
        return filtered.map((a) => {
            const b = statusBadge(a.status);
            return {
                agentName: (
                    <div className="space-y-1">
                        <div className="font-medium">{a.agentName}</div>
                        <div className="text-xs text-muted-foreground">
                            v{a.version ?? "?"} · app {a.applicationLabel}
                        </div>
                    </div>
                ),
                status: <StatusBadge status={b.kind} label={b.label} />,
                lastHeartbeatAt: (
                    <span className="font-mono text-xs text-muted-foreground">
                        {a.lastHeartbeatAt ?? "—"}
                    </span>
                ),
                supportedEnvironments: (
                    <div className="flex flex-wrap gap-1">
                        {(a.supportedEnvironments ?? []).map((e) => (
                            <span
                                key={e}
                                className="rounded border bg-muted/40 px-2 py-0.5 text-xs"
                            >
                                {e}
                            </span>
                        ))}
                    </div>
                ),
                policy: (
                    <div className="space-y-1 text-xs">
                        <div>
                            <span className="text-muted-foreground">Namespaces:</span>{" "}
                            <span className="font-mono">
                                {(a.allowedNamespaces ?? []).join(", ") || "*"}
                            </span>
                        </div>
                        <div>
                            <span className="text-muted-foreground">Ops:</span>{" "}
                            <span className="font-mono">
                                {(a.allowedOperations ?? []).join(", ") || "*"}
                            </span>
                        </div>
                    </div>
                ),
                actions: (
                    <span className="text-sm text-muted-foreground">—</span>
                ),
            };
        });
    }, [filtered]);

    const onGenerate = async () => {
        if (!token) return;
        setCmdLoading(true);
        setCmdError(null);
        setCommand("");
        try {
            const res = await generateAgentStartupCommand(token, orgId, {
                orgId,
                agentName: agentName.trim() || "agent-1",
                supportedEnvironments: supportedEnvs
                    .split(",")
                    .map((s) => s.trim())
                    .filter(Boolean),
                allowedNamespaces: allowedNamespaces
                    .split(",")
                    .map((s) => s.trim())
                    .filter(Boolean),
                allowedOperations: allowedOperations
                    .split(",")
                    .map((s) => s.trim())
                    .filter(Boolean),
                applicationLabel: "default",
                localDevMode,
            });
            setCommand(res.data.command);
        } catch (e) {
            setCmdError(e instanceof ApiError ? e.message : "Failed to generate command");
        } finally {
            setCmdLoading(false);
        }
    };

    const onCopy = async () => {
        if (!command) return;
        await navigator.clipboard.writeText(command);
    };

    if (!token) {
        return <ErrorState title="Sign in required" message="Authenticate to view agents." />;
    }
    if (!canManage) {
        return (
            <ErrorState
                title="Not authorized"
                message="You do not have access to manage agents."
            />
        );
    }
    if (loading) return <LoadingState message="Loading agents…" />;
    if (error) return <ErrorState title="Could not load agents" message={error} />;

    return (
        <div className="space-y-6">
            <PageHeader
                title="Agents"
                description="Organization-scoped cluster agents and policies"
                actions={
                    <div className="flex items-center gap-2">
                        <Link
                            href={`/orgs/${orgId}/environments`}
                            className="rounded-md border px-3 py-2 text-sm hover:bg-muted"
                        >
                            Environments
                        </Link>
                        <button
                            type="button"
                            className="rounded-md bg-primary px-3 py-2 text-sm font-medium text-primary-foreground"
                            onClick={() => setOpenCmd(true)}
                        >
                            Generate startup command
                        </button>
                    </div>
                }
            />

            <div className="grid gap-4 md:grid-cols-3">
                <label className="block space-y-1">
                    <span className="text-sm font-medium">Status</span>
                    <select
                        className="w-full rounded-md border border-input bg-background px-3 py-2 text-sm"
                        value={statusFilter}
                        onChange={(e) => setStatusFilter(e.target.value)}
                    >
                        <option value="">All</option>
                        <option value="ACTIVE">ACTIVE</option>
                        <option value="OFFLINE">OFFLINE</option>
                        <option value="REGISTERING">REGISTERING</option>
                    </select>
                </label>
                <label className="block space-y-1">
                    <span className="text-sm font-medium">Environment</span>
                    <select
                        className="w-full rounded-md border border-input bg-background px-3 py-2 text-sm"
                        value={envFilter}
                        onChange={(e) => setEnvFilter(e.target.value)}
                    >
                        <option value="">All</option>
                        {envs
                            .filter((e) => e.active)
                            .map((e) => (
                                <option key={e.id} value={e.environmentName}>
                                    {e.environmentName}
                                </option>
                            ))}
                    </select>
                </label>
                <div className="rounded-md border p-3 text-sm">
                    <div className="font-medium">Inventory</div>
                    <div className="mt-1 text-muted-foreground">
                        {envs.filter((e) => e.active).length} environments · {agents.length} agents
                    </div>
                </div>
            </div>

            <DataTable
                columns={columns}
                data={rows}
                emptyMessage="No agents registered yet."
            />

            <Modal
                open={openCmd}
                title="Agent startup command"
                description="Generate a command to run a standalone agent and register it to this organization."
                onClose={() => setOpenCmd(false)}
            >
                <div className="space-y-4">
                    <div className="grid gap-3 md:grid-cols-2">
                        <label className="block space-y-1">
                            <span className="text-sm font-medium">Agent name</span>
                            <input
                                className="w-full rounded-md border border-input bg-background px-3 py-2 text-sm"
                                value={agentName}
                                onChange={(e) => setAgentName(e.target.value)}
                            />
                        </label>
                        <label className="block space-y-1">
                            <span className="text-sm font-medium">
                                Supported environments (CSV)
                            </span>
                            <input
                                className="w-full rounded-md border border-input bg-background px-3 py-2 text-sm"
                                value={supportedEnvs}
                                onChange={(e) => setSupportedEnvs(e.target.value)}
                                placeholder="DEV,QA,PROD"
                            />
                        </label>
                        <label className="block space-y-1">
                            <span className="text-sm font-medium">Allowed namespaces (CSV)</span>
                            <input
                                className="w-full rounded-md border border-input bg-background px-3 py-2 text-sm"
                                value={allowedNamespaces}
                                onChange={(e) => setAllowedNamespaces(e.target.value)}
                                placeholder="default,staging"
                            />
                        </label>
                        <label className="block space-y-1">
                            <span className="text-sm font-medium">Allowed operations (CSV)</span>
                            <input
                                className="w-full rounded-md border border-input bg-background px-3 py-2 text-sm"
                                value={allowedOperations}
                                onChange={(e) => setAllowedOperations(e.target.value)}
                                placeholder="APPLY_MANIFESTS,ROLLBACK_MANIFESTS"
                            />
                        </label>
                        <label className="flex items-center gap-2 text-sm">
                            <input
                                type="checkbox"
                                checked={localDevMode}
                                onChange={(e) => setLocalDevMode(e.target.checked)}
                            />
                            Local dev mode
                        </label>
                    </div>

                    {cmdError ? (
                        <ErrorState title="Command generation failed" message={cmdError} />
                    ) : null}

                    <div className="flex items-center gap-2">
                        <button
                            type="button"
                            className="rounded-md bg-primary px-3 py-2 text-sm font-medium text-primary-foreground disabled:opacity-50"
                            disabled={cmdLoading}
                            onClick={onGenerate}
                        >
                            {cmdLoading ? "Generating…" : "Generate"}
                        </button>
                        <button
                            type="button"
                            className="rounded-md border px-3 py-2 text-sm hover:bg-muted disabled:opacity-50"
                            disabled={!command}
                            onClick={onCopy}
                        >
                            Copy
                        </button>
                    </div>

                    <div className="rounded-md border bg-muted/30 p-3">
                        <div className="text-xs font-medium text-muted-foreground">
                            Command
                        </div>
                        <pre className="mt-2 max-h-64 overflow-auto whitespace-pre-wrap break-words text-xs">
                            {command || "Generate to see the startup command."}
                        </pre>
                    </div>
                </div>
            </Modal>
        </div>
    );
}

