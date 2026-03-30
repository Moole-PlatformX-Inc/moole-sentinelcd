"use client";

import { useMemo } from "react";
import { useRouter } from "next/navigation";
import { useAuth } from "@/lib/auth";
import {
    createOrganization,
    startDiscovery,
    validateOrganizationAccess,
    type CredentialMode,
    type OrgCreateRequest,
} from "@/lib/orgs-api";
import { OrgForm, type OrgFormValues } from "@/components/org/org-form";

export default function AddOrganizationPage() {
    const { token } = useAuth();
    const router = useRouter();

    const initialValues: OrgFormValues = useMemo(
        () => ({
            name: "",
            githubOrgName: "",
            credentialMode: "PAT" as CredentialMode,
            pat: "",
            gcpProjectId: "",
            secretName: "",
            secretVersion: "",
            includeArchivedRepos: false,
            includeForks: false,
            defaultBranchOnly: true,
        }),
        [],
    );

    const onValidateAccess = async (request: any) => {
        const res = await validateOrganizationAccess(token!, request);
        return res.data;
    };

    const onSave = async (request: OrgCreateRequest) => {
        const res = await createOrganization(token!, request);
        return res.data;
    };

    const onSaveAndStartDiscovery = async (request: OrgCreateRequest) => {
        const created = await createOrganization(token!, request);
        await startDiscovery(token!, created.data.id);
        router.push(`/discovery?orgId=${created.data.id}`);
        return created.data;
    };

    return (
        <OrgForm
            mode="create"
            initialValues={initialValues}
            onValidateAccess={onValidateAccess}
            onSave={onSave}
            onSaveAndStartDiscovery={onSaveAndStartDiscovery}
        />
    );
}

