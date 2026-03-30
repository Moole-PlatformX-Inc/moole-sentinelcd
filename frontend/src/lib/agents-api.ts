import type { ApiResponse } from "./types";
import { ApiError } from "./api";
import { API_BASE_URL } from "./repos-api";

export interface OrgAgentSummaryResponse {
    id: string;
    orgId: string;
    agentName: string;
    version: string | null;
    status: string;
    lastHeartbeatAt: string | null;
    applicationLabel: string;
    supportedEnvironments: string[];
    allowedNamespaces: string[];
    allowedOperations: string[];
    localDevMode: boolean;
}

export interface OrgEnvironmentResponse {
    id: string;
    orgId: string;
    environmentName: string;
    applicationLabel: string;
    sourceType: string;
    sourceAgentId: string | null;
    active: boolean;
}

export interface RepositoryManifestGroupResponse {
    id: string;
    repoId: string;
    groupName: string;
    groupType: string;
    relativePath: string;
    inferredEnvironment: string | null;
    deployable: boolean;
    resourceCount: number;
}

export interface StartupCommandRequest {
    orgId: string;
    agentName: string;
    supportedEnvironments: string[];
    allowedNamespaces?: string[];
    allowedOperations?: string[];
    applicationLabel?: string;
    localDevMode?: boolean;
}

export interface StartupCommandResponse {
    command: string;
    redactedPreview: string;
}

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

export async function listOrgAgents(
    token: string,
    orgId: string,
): Promise<ApiResponse<OrgAgentSummaryResponse[]>> {
    return request<OrgAgentSummaryResponse[]>(token, `/api/v1/orgs/${orgId}/agents`, {
        method: "GET",
    });
}

export async function getOrgEnvironments(
    token: string,
    orgId: string,
    applicationLabel = "default",
): Promise<ApiResponse<OrgEnvironmentResponse[]>> {
    const q = new URLSearchParams({ applicationLabel });
    return request<OrgEnvironmentResponse[]>(
        token,
        `/api/v1/orgs/${orgId}/environments?${q.toString()}`,
        { method: "GET" },
    );
}

export async function listRepoManifestGroups(
    token: string,
    repoId: string,
): Promise<ApiResponse<RepositoryManifestGroupResponse[]>> {
    return request<RepositoryManifestGroupResponse[]>(
        token,
        `/api/v1/repos/${repoId}/manifest-groups`,
        { method: "GET" },
    );
}

export async function generateAgentStartupCommand(
    token: string,
    orgId: string,
    body: StartupCommandRequest,
): Promise<ApiResponse<StartupCommandResponse>> {
    return request<StartupCommandResponse>(token, `/api/v1/orgs/${orgId}/agents/startup-command`, {
        method: "POST",
        body: JSON.stringify(body),
    });
}

