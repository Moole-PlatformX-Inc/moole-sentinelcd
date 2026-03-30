import type { ApiResponse } from "./types";
import { ApiError } from "./api";
import { API_BASE_URL } from "./repos-api";

export type HealthStatus = "HEALTHY" | "UNHEALTHY" | "DEGRADED" | "UNKNOWN";
export type SyncStatus = "SYNCED" | "OUT_OF_SYNC" | "UNKNOWN";

export interface RuntimeAppSummary {
    id: string;
    orgId: string;
    clusterId: string | null;
    applicationLabel: string;
    name: string;
    namespace: string | null;
    healthStatus: HealthStatus;
    syncStatus: SyncStatus;
}

export interface RuntimeAppDetail extends RuntimeAppSummary {
    createdAt: string;
    updatedAt: string;
}

export interface RuntimeGraphNode {
    id: string;
    kind: string;
    name: string;
    namespace: string | null;
    healthStatus: HealthStatus;
    syncStatus: SyncStatus;
}

export interface RuntimeGraphEdge {
    id: string;
    source: string;
    target: string;
    relation: string;
}

export interface RuntimeGraph {
    nodes: RuntimeGraphNode[];
    edges: RuntimeGraphEdge[];
}

export interface RuntimeResource {
    id: string;
    orgId: string;
    appId: string;
    kind: string;
    apiVersion: string | null;
    resourceUid: string | null;
    name: string;
    namespace: string | null;
    labelsJson: string | null;
    selectorJson: string | null;
    ownerRefsJson: string | null;
    healthStatus: HealthStatus;
    syncStatus: SyncStatus;
    yamlText: string | null;
    createdAt: string;
    updatedAt: string;
}

export interface RuntimeEvent {
    id: string;
    orgId: string;
    appId: string;
    resourceId: string;
    type: string | null;
    reason: string | null;
    message: string | null;
    count: number;
    firstSeenAt: string | null;
    lastSeenAt: string | null;
    createdAt: string;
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

export async function listRuntimeApps(
    token: string,
    orgId: string,
): Promise<ApiResponse<RuntimeAppSummary[]>> {
    const q = new URLSearchParams({ orgId });
    return request(token, `/api/v1/runtime/apps?${q.toString()}`, { method: "GET" });
}

export async function getRuntimeApp(
    token: string,
    orgId: string,
    appId: string,
): Promise<ApiResponse<RuntimeAppDetail>> {
    const q = new URLSearchParams({ orgId });
    return request(token, `/api/v1/runtime/apps/${appId}?${q.toString()}`, { method: "GET" });
}

export async function getRuntimeGraph(
    token: string,
    orgId: string,
    appId: string,
): Promise<ApiResponse<RuntimeGraph>> {
    const q = new URLSearchParams({ orgId });
    return request(token, `/api/v1/runtime/apps/${appId}/graph?${q.toString()}`, {
        method: "GET",
    });
}

export async function getRuntimeResource(
    token: string,
    orgId: string,
    resourceId: string,
): Promise<ApiResponse<RuntimeResource>> {
    const q = new URLSearchParams({ orgId });
    return request(token, `/api/v1/runtime/resources/${resourceId}?${q.toString()}`, {
        method: "GET",
    });
}

export async function listRuntimeResourceEvents(
    token: string,
    orgId: string,
    resourceId: string,
): Promise<ApiResponse<RuntimeEvent[]>> {
    const q = new URLSearchParams({ orgId });
    return request(token, `/api/v1/runtime/resources/${resourceId}/events?${q.toString()}`, {
        method: "GET",
    });
}

