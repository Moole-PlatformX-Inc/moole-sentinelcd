"use client";

import { useEffect, useMemo, useState } from "react";
import Link from "next/link";
import { useParams } from "next/navigation";
import { useAuth } from "@/lib/auth";
import { getOrgEnvironments, type OrgEnvironmentResponse } from "@/lib/agents-api";
import { ApiError } from "@/lib/api";
import { PageHeader } from "@/components/ui/page-header";
import { DataTable } from "@/components/ui/data-table";
import { ErrorState } from "@/components/ui/error-state";
import { LoadingState } from "@/components/ui/loading-state";
import { StatusBadge } from "@/components/ui/status-badge";

export default function OrgEnvironmentsPage() {
    const params = useParams();
    const orgId = typeof params.orgId === "string" ? params.orgId : "";
    const { token } = useAuth();

    const [envs, setEnvs] = useState<OrgEnvironmentResponse[]>([]);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState<string | null>(null);
    const [applicationLabel, setApplicationLabel] = useState("default");

    useEffect(() => {
        if (!token || !orgId) return;
        let cancelled = false;
        void (async () => {
            setLoading(true);
            setError(null);
            try {
                const res = await getOrgEnvironments(token, orgId, applicationLabel);
                if (!cancelled) setEnvs(res.data);
            } catch (e) {
                if (!cancelled)
                    setError(e instanceof ApiError ? e.message : "Failed to load environments");
            } finally {
                if (!cancelled) setLoading(false);
            }
        })();
        return () => {
            cancelled = true;
        };
    }, [token, orgId, applicationLabel]);

    const columns = useMemo(
        () => [
            { key: "environmentName", header: "Environment" },
            { key: "applicationLabel", header: "Application" },
            { key: "active", header: "Active" },
            { key: "source", header: "Source" },
        ],
        [],
    );

    const rows = useMemo(() => {
        return envs.map((e) => ({
            environmentName: <span className="font-medium">{e.environmentName}</span>,
            applicationLabel: <span className="font-mono text-xs">{e.applicationLabel}</span>,
            active: (
                <StatusBadge
                    status={e.active ? "success" : "default"}
                    label={e.active ? "Active" : "Inactive"}
                />
            ),
            source: (
                <div className="text-xs text-muted-foreground">
                    <div>{e.sourceType}</div>
                    <div className="font-mono">{e.sourceAgentId ?? "—"}</div>
                </div>
            ),
        }));
    }, [envs]);

    if (!token) {
        return <ErrorState title="Sign in required" message="Authenticate to view environments." />;
    }
    if (loading) return <LoadingState message="Loading environments…" />;
    if (error) return <ErrorState title="Could not load environments" message={error} />;

    return (
        <div className="space-y-6">
            <PageHeader
                title="Environment inventory"
                description="Organization-level environments derived from registered agents (application label currently fixed to default)."
                actions={
                    <div className="flex items-center gap-2">
                        <Link
                            href={`/orgs/${orgId}/agents`}
                            className="rounded-md border px-3 py-2 text-sm hover:bg-muted"
                        >
                            ← Agents
                        </Link>
                    </div>
                }
            />

            <div className="grid gap-4 md:grid-cols-3">
                <label className="block space-y-1">
                    <span className="text-sm font-medium">Application label</span>
                    <input
                        className="w-full rounded-md border border-input bg-background px-3 py-2 text-sm"
                        value={applicationLabel}
                        onChange={(e) => setApplicationLabel(e.target.value)}
                    />
                </label>
                <div className="rounded-md border p-3 text-sm">
                    <div className="font-medium">Total</div>
                    <div className="mt-1 text-muted-foreground">{envs.length} environments</div>
                </div>
            </div>

            <DataTable columns={columns} data={rows} emptyMessage="No environments registered yet." />
        </div>
    );
}

