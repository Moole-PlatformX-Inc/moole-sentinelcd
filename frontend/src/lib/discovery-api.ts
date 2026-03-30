import type { ApiResponse } from "./types";
import { ApiError } from "./api";

const API_BASE_URL = process.env.NEXT_PUBLIC_API_URL || "http://localhost:8080";

export type DiscoveryJobStatus =
    | "PENDING"
    | "RUNNING"
    | "COMPLETED"
    | "FAILED"
    | "PARTIAL_SUCCESS";

export interface DiscoveryJobResponse {
    id: string;
    orgId: string;
    repoId: string | null;
    jobType: string;
    status: DiscoveryJobStatus;
    startedAt: string | null;
    completedAt: string | null;
    errorMessage: string | null;
    totalRepos?: number | null;
    processedRepos?: number | null;
    successRepos?: number | null;
    failedRepos?: number | null;
}

export interface CreateDiscoveryJobRequest {
    orgId: string;
}

export interface DiscoveryStreamPayload {
    orgId: string;
    timestamp: string;
    message: string;
    runningJobs: number;
    processedRepos: number;
    totalRepos: number;
    jobs: DiscoveryJobResponse[];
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

export async function createDiscoveryJob(
    token: string,
    body: CreateDiscoveryJobRequest,
): Promise<ApiResponse<DiscoveryJobResponse>> {
    return request<DiscoveryJobResponse>(token, "/api/v1/discovery/jobs", {
        method: "POST",
        body: JSON.stringify(body),
    });
}

export async function getDiscoveryJob(
    token: string,
    jobId: string,
): Promise<ApiResponse<DiscoveryJobResponse>> {
    return request<DiscoveryJobResponse>(token, `/api/v1/discovery/jobs/${jobId}`, {
        method: "GET",
    });
}

export async function listDiscoveryJobs(
    token: string,
    orgId: string,
): Promise<ApiResponse<DiscoveryJobResponse[]>> {
    const q = new URLSearchParams({ orgId });
    return request<DiscoveryJobResponse[]>(token, `/api/v1/discovery/jobs?${q.toString()}`, {
        method: "GET",
    });
}

export async function streamDiscoveryJobs(
    token: string,
    orgId: string,
    onMessage: (payload: DiscoveryStreamPayload) => void,
    signal?: AbortSignal,
): Promise<void> {
    const q = new URLSearchParams({ orgId });
    const response = await fetch(`${API_BASE_URL}/api/v1/discovery/jobs/stream?${q.toString()}`, {
        method: "GET",
        headers: {
            Authorization: `Bearer ${token}`,
            Accept: "text/event-stream",
        },
        signal,
    });
    if (!response.ok || !response.body) {
        throw new ApiError("Failed to stream discovery progress", response.status);
    }

    const reader = response.body.getReader();
    const decoder = new TextDecoder();
    let buffer = "";
    while (true) {
        const { value, done } = await reader.read();
        if (done) break;
        buffer += decoder.decode(value, { stream: true });
        const events = buffer.split("\n\n");
        buffer = events.pop() ?? "";
        for (const eventText of events) {
            const dataLines = eventText
                .split("\n")
                .filter((line) => line.startsWith("data:"))
                .map((line) => line.slice(5).trim());
            if (dataLines.length === 0) continue;
            try {
                onMessage(JSON.parse(dataLines.join("\n")) as DiscoveryStreamPayload);
            } catch {
                // ignore malformed event payloads
            }
        }
    }
}
