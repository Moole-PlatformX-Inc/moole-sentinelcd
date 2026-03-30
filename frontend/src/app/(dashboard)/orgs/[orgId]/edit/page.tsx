"use client";

import { useEffect, useMemo, useState } from "react";
import Link from "next/link";
import { useAuth } from "@/lib/auth";
import {
    getOrganization,
    updateOrganization,
    validateOrganizationAccess,
    startDiscovery,
    type CredentialMode,
    type OrgCreateRequest,
    type OrgResponse,
} from "@/lib/orgs-api";
import { OrgForm, type OrgFormValues } from "@/components/org/org-form";
import { ErrorState } from "@/components/ui/error-state";
import { LoadingState } from "@/components/ui/loading-state";
import { PageHeader } from "@/components/ui/page-header";

export default function EditOrganizationPage({
    params,
}: {
    params: { orgId: string };
}) {
    const { token } = useAuth();
    const { orgId } = params;

    const [org, setOrg] = useState<OrgResponse | null>(null);
    const [isLoading, setIsLoading] = useState(true);
    const [errorMessage, setErrorMessage] = useState<string | null>(null);

    useEffect(() => {
        async function load() {
            try {
                const res = await getOrganization(token!, orgId);
                setOrg(res.data);
            } catch {
                setErrorMessage("Failed to load organization");
            } finally {
                setIsLoading(false);
            }
        }
        void load();
    }, [token, orgId]);

    const initialValues: OrgFormValues | null = useMemo(() => {
        if (!org) return null;
        const credentialMode = org.credentialMode as CredentialMode;
        return {
            name: org.name,
            githubOrgName: org.githubOrgName,
            credentialMode,
            pat: credentialMode === "PAT" ? org.pat ?? "" : "",
            gcpProjectId: org.gcpProjectId ?? "",
            secretName: org.secretName ?? "",
            secretVersion: org.secretVersion ?? "",
            includeArchivedRepos: org.includeArchivedRepos,
            includeForks: org.includeForks,
            defaultBranchOnly: org.defaultBranchOnly,
        };
    }, [org]);

    const onValidateAccess = async (request: any) => {
        const res = await validateOrganizationAccess(token!, request);
        return res.data;
    };

    const onSave = async (request: OrgCreateRequest) => {
        const res = await updateOrganization(token!, orgId, request);
        return res.data;
    };

    const onSaveAndStartDiscovery = async (request: OrgCreateRequest) => {
        await updateOrganization(token!, orgId, request);
        const started = await startDiscovery(token!, orgId);
        return started.data;
    };

    if (isLoading) {
        return <LoadingState message="Loading organization..." />;
    }

    if (errorMessage) {
        return <ErrorState message={errorMessage} onRetry={() => window.location.reload()} />;
    }

    if (!initialValues) {
        return <ErrorState message="Organization data missing" />;
    }

    return (
        <div className="space-y-6">
            <PageHeader
                title="Organization"
                description="Update GitHub org settings and credentials"
                actions={
                    <div className="flex items-center gap-2">
                        <Link
                            href={`/orgs/${orgId}/agents`}
                            className="rounded-md border px-3 py-2 text-sm hover:bg-muted"
                        >
                            Agents
                        </Link>
                    </div>
                }
            />
            <OrgForm
                mode="edit"
                initialValues={initialValues}
                onValidateAccess={onValidateAccess}
                onSave={onSave}
                onSaveAndStartDiscovery={onSaveAndStartDiscovery}
            />
        </div>
    );
}

