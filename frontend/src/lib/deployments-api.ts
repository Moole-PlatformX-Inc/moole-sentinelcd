import type { ApiResponse } from "./types";
import { ApiError } from "./api";
import { API_BASE_URL } from "./repos-api";

export interface DeploymentStepResponse {
    stepOrder: number;
    stepType: string;
    status: string;
    message: string | null;
    startedAt: string | null;
    finishedAt: string | null;
}

export interface DeploymentResourceResponse {
    resourceKind: string;
    resourceName: string;
    namespace: string | null;
    manifestExcerpt: string | null;
    createdAt: string | null;
}

export interface DeploymentRunResponse {
    id: string;
    repoId: string;
    clusterId: string;
    orgId: string;
    status: string;
    imageTagOverride: string | null;
    namespaceOverride: string | null;
    replicasOverride: number | null;
    ingressHostOverride: string | null;
    workItem: unknown;
    errorMessage: string | null;
    createdAt: string;
    updatedAt: string;
    steps: DeploymentStepResponse[];
    resources: DeploymentResourceResponse[];
}

export interface DeploymentEventResponse {
    type: string;
    message: string;
    timestamp: string;
    stepType: string | null;
    stepStatus: string | null;
}

export interface ClusterSummaryResponse {
    id: string;
    name: string;
    status: string;
    apiEndpoint: string | null;
}

export interface CreateDeploymentRequestBody {
    repoId: string;
    clusterId: string;
    agentId: string;
    manifestGroupId: string;
    targetEnvironment: string;
    imageTag?: string;
    namespace?: string;
    replicas?: number;
    ingressHost?: string;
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

export async function listClusters(
    token: string,
    orgId: string,
): Promise<ApiResponse<ClusterSummaryResponse[]>> {
    const q = new URLSearchParams({ orgId });
    return request<ClusterSummaryResponse[]>(
        token,
        `/api/v1/clusters?${q.toString()}`,
        { method: "GET" },
    );
}

export async function createDeployment(
    token: string,
    body: CreateDeploymentRequestBody,
): Promise<ApiResponse<DeploymentRunResponse>> {
    return request<DeploymentRunResponse>(token, `/api/v1/deployments`, {
        method: "POST",
        body: JSON.stringify(body),
    });
}

export async function getDeployment(
    token: string,
    deploymentId: string,
): Promise<ApiResponse<DeploymentRunResponse>> {
    return request<DeploymentRunResponse>(
        token,
        `/api/v1/deployments/${deploymentId}`,
        { method: "GET" },
    );
}

export async function listDeploymentEvents(
    token: string,
    deploymentId: string,
): Promise<ApiResponse<DeploymentEventResponse[]>> {
    return request<DeploymentEventResponse[]>(
        token,
        `/api/v1/deployments/${deploymentId}/events`,
        { method: "GET" },
    );
}

export async function retryDeployment(
    token: string,
    deploymentId: string,
): Promise<ApiResponse<DeploymentRunResponse>> {
    return request<DeploymentRunResponse>(
        token,
        `/api/v1/deployments/${deploymentId}/retry`,
        { method: "POST" },
    );
}

export async function rollbackDeployment(
    token: string,
    deploymentId: string,
): Promise<ApiResponse<DeploymentRunResponse>> {
    return request<DeploymentRunResponse>(
        token,
        `/api/v1/deployments/${deploymentId}/rollback`,
        { method: "POST" },
    );
}
