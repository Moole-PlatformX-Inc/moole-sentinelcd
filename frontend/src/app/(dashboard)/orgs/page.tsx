"use client";

import { useEffect, useMemo, useState } from "react";
import Link from "next/link";
import { useAuth } from "@/lib/auth";
import {
    getOrganizations,
    type OrgResponse,
    type ValidationStatus,
} from "@/lib/orgs-api";
import { PageHeader } from "@/components/ui/page-header";
import { DataTable } from "@/components/ui/data-table";
import { EmptyState } from "@/components/ui/empty-state";
import { ErrorState } from "@/components/ui/error-state";
import { LoadingState } from "@/components/ui/loading-state";
import { StatusBadge } from "@/components/ui/status-badge";

type StatusBadgeType = "success" | "warning" | "error" | "info" | "default";

function toBadge(status: ValidationStatus): { kind: StatusBadgeType; label: string } {
    if (status === "VALIDATED") return { kind: "success", label: "Validated" };
    if (status === "FAILED") return { kind: "error", label: "Failed" };
    return { kind: "warning", label: "Pending" };
}

export default function OrganizationsPage() {
    const { token } = useAuth();
    const [orgs, setOrgs] = useState<OrgResponse[]>([]);
    const [isLoading, setIsLoading] = useState(true);
    const [errorMessage, setErrorMessage] = useState<string | null>(null);

    useEffect(() => {
        async function load() {
            try {
                const res = await getOrganizations(token!);
                setOrgs(res.data);
            } catch {
                setErrorMessage("Failed to load organizations");
            } finally {
                setIsLoading(false);
            }
        }
        void load();
    }, [token]);

    const columns = useMemo(
        () => [
            { key: "name", header: "Organization" },
            { key: "githubOrgName", header: "GitHub Org" },
            { key: "credentialMode", header: "Credential Mode" },
            { key: "status", header: "Status" },
            { key: "actions", header: "Actions" },
        ],
        [],
    );

    const rows = useMemo(() => {
        return orgs.map((o) => {
            const badge = toBadge(o.status);
            return {
                name: o.name,
                githubOrgName: o.githubOrgName,
                credentialMode: o.credentialMode,
                status: <StatusBadge status={badge.kind} label={badge.label} />,
                actions: (
                    <Link href={`/orgs/${o.id}/edit`} className="text-sm text-primary underline">
                        Edit
                    </Link>
                ),
                // keep row format stable; extra nav links shown on edit screen
            };
        });
    }, [orgs]);

    return (
        <div className="space-y-6">
            <PageHeader
                title="Organizations"
                description="Manage GitHub organizations and credentials"
                actions={
                    <Link
                        href="/orgs/new"
                        className="rounded-md bg-primary px-3 py-1.5 text-sm font-medium text-primary-foreground"
                    >
                        Add
                    </Link>
                }
            />

            {isLoading && <LoadingState message="Loading organizations..." />}

            {!isLoading && errorMessage && (
                <ErrorState message={errorMessage} onRetry={() => window.location.reload()} />
            )}

            {!isLoading && !errorMessage && orgs.length === 0 && (
                <EmptyState
                    title="No organizations"
                    description="Add your first GitHub organization to start discovery."
                    action={<Link href="/orgs/new">Add organization</Link>}
                />
            )}

            {!isLoading && !errorMessage && orgs.length > 0 && (
                <DataTable columns={columns} data={rows} emptyMessage="No data available" />
            )}
        </div>
    );
}

