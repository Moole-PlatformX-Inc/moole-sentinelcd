import type { ApiResponse } from "./types";
import { ApiError } from "./api";

const API_BASE_URL = process.env.NEXT_PUBLIC_API_URL || "http://localhost:8080";

export type CredentialMode = "PAT" | "SECRET_MANAGER";

export type ValidationStatus = "PENDING" | "VALIDATED" | "FAILED";

export interface OrgResponse {
    id: string;
    name: string;
    githubOrgName: string;
    status: ValidationStatus;
    includeArchivedRepos: boolean;
    includeForks: boolean;
    defaultBranchOnly: boolean;
    credentialMode: CredentialMode;
    pat: string | null;
    gcpProjectId: string | null;
    secretName: string | null;
    secretVersion: string | null;
}

export interface OrgCreateRequest {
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

export interface OrgValidateRequest {
    githubOrgName: string;
    credentialMode: CredentialMode;
    pat: string;
    gcpProjectId: string;
    secretName: string;
    secretVersion: string;
}

export interface OrgUpdateRequest extends OrgCreateRequest {}

async function request<T>(
    token: string,
    path: string,
    options: RequestInit = {},
): Promise<ApiResponse<T>> {
    const url = `${API_BASE_URL}${path}`;
    const headers: HeadersInit = {
        "Content-Type": "application/json",
        Authorization: `Bearer ${token}`,
        ...(options.headers as HeadersInit),
    };

    const response = await fetch(url, { ...options, headers });

    if (!response.ok) {
        const body = await response.json().catch(() => null);
        const message = body?.message ?? response.statusText;
        throw new ApiError(message, response.status, body);
    }

    return response.json() as Promise<ApiResponse<T>>;
}

export async function getOrganizations(
    token: string,
): Promise<ApiResponse<OrgResponse[]>> {
    const res = await request<OrgResponse[]>(token, "/api/v1/orgs", {
        method: "GET",
    });
    return res;
}

export async function getOrganization(
    token: string,
    orgId: string,
): Promise<ApiResponse<OrgResponse>> {
    const res = await request<OrgResponse>(
        token,
        `/api/v1/orgs/${orgId}`,
        { method: "GET" },
    );
    return res;
}

export async function createOrganization(
    token: string,
    body: OrgCreateRequest,
): Promise<ApiResponse<OrgResponse>> {
    const res = await request<OrgResponse>(token, "/api/v1/orgs", {
        method: "POST",
        body: JSON.stringify(body),
    });
    return res;
}

export async function updateOrganization(
    token: string,
    orgId: string,
    body: OrgUpdateRequest,
): Promise<ApiResponse<OrgResponse>> {
    const res = await request<OrgResponse>(token, `/api/v1/orgs/${orgId}`, {
        method: "PUT",
        body: JSON.stringify(body),
    });
    return res;
}

export async function validateOrganizationAccess(
    token: string,
    body: OrgValidateRequest,
): Promise<ApiResponse<{ valid: boolean; message: string }>> {
    const res = await request<{ valid: boolean; message: string }>(
        token,
        "/api/v1/orgs/validate",
        {
            method: "POST",
            body: JSON.stringify(body),
        },
    );
    return res;
}

export async function startDiscovery(
    token: string,
    orgId: string,
): Promise<ApiResponse<OrgResponse>> {
    return request<OrgResponse>(token, `/api/v1/orgs/${orgId}/start-discovery`, {
        method: "POST",
    });
}

