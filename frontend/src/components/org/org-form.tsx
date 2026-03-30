"use client";

import { useEffect, useMemo, useState } from "react";
import type { CredentialMode, OrgCreateRequest, OrgResponse, OrgValidateRequest } from "@/lib/orgs-api";
import { ErrorState } from "@/components/ui/error-state";
import { LoadingState } from "@/components/ui/loading-state";
import { StatusBadge } from "@/components/ui/status-badge";

const MASKED_PAT = "********";

export type OrgFormMode = "create" | "edit";

export interface OrgFormValues {
    name: string;
    githubOrgName: string;
    credentialMode: CredentialMode;
    pat: string;
    gcpProjectId: string;
    secretName: string;
    secretVersion: string;
    includeArchivedRepos: boolean;
    includeForks: boolean;
    defaultBranchOnly: boolean;
}

export interface OrgFormProps {
    mode: OrgFormMode;
    initialValues: OrgFormValues;
    onValidateAccess: (request: OrgValidateRequest) => Promise<{ valid: boolean; message: string }>;
    onSave: (request: OrgCreateRequest) => Promise<OrgResponse>;
    onSaveAndStartDiscovery: (request: OrgCreateRequest) => Promise<OrgResponse>;
}

export function OrgForm({
    mode,
    initialValues,
    onValidateAccess,
    onSave,
    onSaveAndStartDiscovery,
}: OrgFormProps) {
    const [values, setValues] = useState<OrgFormValues>(initialValues);
    const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({});
    const [actionError, setActionError] = useState<string | null>(null);
    const [actionSuccess, setActionSuccess] = useState<string | null>(null);
    const [isSubmitting, setIsSubmitting] = useState(false);

    useEffect(() => {
        setValues(initialValues);
        setFieldErrors({});
        setActionError(null);
        setActionSuccess(null);
    }, [initialValues]);

    const allowMaskedPatForSave = mode === "edit";

    const inputClass =
        "w-full rounded-md border border-input bg-background px-3 py-2 text-sm text-foreground placeholder:text-muted-foreground";

    const selectClass =
        "w-full rounded-md border border-input bg-background px-3 py-2 text-sm text-foreground";

    const credentialModeLabel = useMemo(() => {
        if (values.credentialMode === "PAT") return "PAT";
        return "Secret Manager";
    }, [values.credentialMode]);

    const validateForAction = (action: "validate" | "save" | "start") => {
        const errors: Record<string, string> = {};

        const name = values.name.trim();
        if (!name) errors.name = "Organization display name is required";

        const githubOrgName = values.githubOrgName.trim();
        if (!githubOrgName) errors.githubOrgName = "GitHub organization name is required";

        if (values.credentialMode === "PAT") {
            const pat = values.pat.trim();
            if (!pat) errors.pat = "PAT is required";
            if (action === "validate" && pat === MASKED_PAT) {
                errors.pat = "Cannot validate with a masked PAT";
            }
            if (action !== "validate" && !allowMaskedPatForSave && pat === MASKED_PAT) {
                errors.pat = "Enter the actual PAT";
            }
        } else {
            const gcpProjectId = values.gcpProjectId.trim();
            if (!gcpProjectId) errors.gcpProjectId = "Secret project id is required";
            const secretName = values.secretName.trim();
            if (!secretName) errors.secretName = "Secret name is required";
            const secretVersion = values.secretVersion.trim();
            if (!secretVersion) errors.secretVersion = "Secret version is required";
        }

        return errors;
    };

    const buildCommonCreateRequest = (): OrgCreateRequest => {
        return {
            name: values.name.trim(),
            githubOrgName: values.githubOrgName.trim(),
            credentialMode: values.credentialMode,
            pat: values.pat.trim(),
            gcpProjectId: values.gcpProjectId.trim(),
            secretName: values.secretName.trim(),
            secretVersion: values.secretVersion.trim(),
            includeArchivedRepos: values.includeArchivedRepos,
            includeForks: values.includeForks,
            defaultBranchOnly: values.defaultBranchOnly,
        };
    };

    const buildValidateRequest = (): OrgValidateRequest => {
        return {
            githubOrgName: values.githubOrgName.trim(),
            credentialMode: values.credentialMode,
            pat: values.pat.trim(),
            gcpProjectId: values.gcpProjectId.trim(),
            secretName: values.secretName.trim(),
            secretVersion: values.secretVersion.trim(),
        };
    };

    async function submitValidate() {
        setIsSubmitting(true);
        setFieldErrors({});
        setActionError(null);
        setActionSuccess(null);

        const errors = validateForAction("validate");
        if (Object.keys(errors).length > 0) {
            setFieldErrors(errors);
            setIsSubmitting(false);
            return;
        }

        try {
            const res = await onValidateAccess(buildValidateRequest());
            if (res.valid) {
                setActionSuccess(res.message);
            } else {
                setActionError(res.message);
            }
        } catch {
            setActionError("Request failed");
        } finally {
            setIsSubmitting(false);
        }
    }

    async function submitSave() {
        setIsSubmitting(true);
        setFieldErrors({});
        setActionError(null);
        setActionSuccess(null);

        const errors = validateForAction("save");
        if (Object.keys(errors).length > 0) {
            setFieldErrors(errors);
            setIsSubmitting(false);
            return;
        }

        try {
            await onSave(buildCommonCreateRequest());
            setActionSuccess("Organization saved successfully");
        } catch {
            setActionError("Request failed");
        } finally {
            setIsSubmitting(false);
        }
    }

    async function submitSaveAndStart() {
        setIsSubmitting(true);
        setFieldErrors({});
        setActionError(null);
        setActionSuccess(null);

        const errors = validateForAction("start");
        if (Object.keys(errors).length > 0) {
            setFieldErrors(errors);
            setIsSubmitting(false);
            return;
        }

        try {
            await onSaveAndStartDiscovery(buildCommonCreateRequest());
            setActionSuccess("Discovery started successfully");
        } catch {
            setActionError("Request failed");
        } finally {
            setIsSubmitting(false);
        }
    }

    return (
        <div className="space-y-6">
            <div className="rounded-lg border p-4">
                <div className="flex items-center justify-between">
                    <div>
                        <h2 className="text-lg font-semibold">
                            {mode === "create"
                                ? "Add Organization"
                                : "Edit Organization"}
                        </h2>
                        <p className="text-sm text-muted-foreground">
                            Credential mode: {credentialModeLabel}
                        </p>
                    </div>
                </div>

                {Object.keys(fieldErrors).length > 0 && (
                    <div className="mt-4 space-y-1" role="alert">
                        {Object.entries(fieldErrors).map(([_, msg]) => (
                            <p key={msg}>{msg}</p>
                        ))}
                    </div>
                )}

                {actionError && (
                    <div className="mt-4">
                        <ErrorState title="Action failed" message={actionError} />
                    </div>
                )}
                {actionSuccess && (
                    <div className="mt-4 flex items-center gap-3">
                        <StatusBadge status="success" label="Success" />
                        <p role="status" className="text-sm text-muted-foreground">
                            {actionSuccess}
                        </p>
                    </div>
                )}

                {isSubmitting && <LoadingState message="Working..." />}

                <div className="mt-4 grid gap-4 sm:grid-cols-2">
                    <div className="space-y-2">
                        <label htmlFor="name" className="text-sm font-medium">
                            Organization display name
                        </label>
                        <input
                            id="name"
                            value={values.name}
                            onChange={(e) => setValues((v) => ({ ...v, name: e.target.value }))}
                            className={inputClass}
                        />
                    </div>

                    <div className="space-y-2">
                        <label htmlFor="githubOrgName" className="text-sm font-medium">
                            GitHub org name
                        </label>
                        <input
                            id="githubOrgName"
                            value={values.githubOrgName}
                            onChange={(e) =>
                                setValues((v) => ({ ...v, githubOrgName: e.target.value }))
                            }
                            className={inputClass}
                        />
                    </div>

                    <div className="space-y-2">
                        <label htmlFor="credentialMode" className="text-sm font-medium">
                            Credential mode
                        </label>
                        <select
                            id="credentialMode"
                            value={values.credentialMode}
                            onChange={(e) =>
                                setValues((v) => ({
                                    ...v,
                                    credentialMode: e.target.value as CredentialMode,
                                }))
                            }
                            className={selectClass}
                        >
                            <option value="PAT">PAT</option>
                            <option value="SECRET_MANAGER">SECRET_MANAGER</option>
                        </select>
                    </div>

                    {values.credentialMode === "PAT" ? (
                        <div className="space-y-2">
                            <label htmlFor="pat" className="text-sm font-medium">
                                PAT
                            </label>
                            <input
                                id="pat"
                                name="pat"
                                type="password"
                                autoComplete="new-password"
                                spellCheck={false}
                                value={values.pat}
                                onChange={(e) =>
                                    setValues((v) => ({ ...v, pat: e.target.value }))
                                }
                                className={inputClass}
                            />
                        </div>
                    ) : (
                        <div className="space-y-2">
                            <label htmlFor="gcpProjectId" className="text-sm font-medium">
                                Secret project id
                            </label>
                            <input
                                id="gcpProjectId"
                                value={values.gcpProjectId}
                                onChange={(e) =>
                                    setValues((v) => ({ ...v, gcpProjectId: e.target.value }))
                                }
                                className={inputClass}
                            />

                            <label
                                htmlFor="secretName"
                                className="mt-3 block text-sm font-medium"
                            >
                                Secret name
                            </label>
                            <input
                                id="secretName"
                                value={values.secretName}
                                onChange={(e) =>
                                    setValues((v) => ({ ...v, secretName: e.target.value }))
                                }
                                className={inputClass}
                            />

                            <label
                                htmlFor="secretVersion"
                                className="mt-3 block text-sm font-medium"
                            >
                                Secret version
                            </label>
                            <input
                                id="secretVersion"
                                value={values.secretVersion}
                                onChange={(e) =>
                                    setValues((v) => ({ ...v, secretVersion: e.target.value }))
                                }
                                className={inputClass}
                            />
                        </div>
                    )}

                    <div className="flex items-center gap-3 sm:col-span-2">
                        <input
                            id="includeArchivedRepos"
                            type="checkbox"
                            checked={values.includeArchivedRepos}
                            onChange={(e) =>
                                setValues((v) => ({
                                    ...v,
                                    includeArchivedRepos: e.target.checked,
                                }))
                            }
                        />
                        <label htmlFor="includeArchivedRepos" className="text-sm">
                            Include archived repos
                        </label>
                    </div>

                    <div className="flex items-center gap-3 sm:col-span-2">
                        <input
                            id="includeForks"
                            type="checkbox"
                            checked={values.includeForks}
                            onChange={(e) =>
                                setValues((v) => ({ ...v, includeForks: e.target.checked }))
                            }
                        />
                        <label htmlFor="includeForks" className="text-sm">
                            Include forks
                        </label>
                    </div>

                    <div className="flex items-center gap-3 sm:col-span-2">
                        <input
                            id="defaultBranchOnly"
                            type="checkbox"
                            checked={values.defaultBranchOnly}
                            onChange={(e) =>
                                setValues((v) => ({
                                    ...v,
                                    defaultBranchOnly: e.target.checked,
                                }))
                            }
                        />
                        <label htmlFor="defaultBranchOnly" className="text-sm">
                            Default branch only
                        </label>
                    </div>
                </div>

                <div className="flex flex-col gap-3 pt-2 sm:flex-row sm:items-center">
                    <button
                        type="button"
                        onClick={submitValidate}
                        disabled={isSubmitting}
                        className="rounded-md bg-secondary px-4 py-2 text-sm font-medium"
                    >
                        Validate Access
                    </button>
                    <button
                        type="button"
                        onClick={submitSave}
                        disabled={isSubmitting}
                        className="rounded-md bg-primary px-4 py-2 text-sm font-medium text-primary-foreground"
                    >
                        Save
                    </button>
                    <button
                        type="button"
                        onClick={submitSaveAndStart}
                        disabled={isSubmitting}
                        className="rounded-md bg-accent px-4 py-2 text-sm font-medium"
                    >
                        Save and Start Discovery
                    </button>
                </div>
            </div>
        </div>
    );
}

