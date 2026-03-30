import type { ApiResponse } from "./types";
import { ApiError } from "./api";
import type { DiscoveryJobResponse } from "./discovery-api";

export const API_BASE_URL =
    process.env.NEXT_PUBLIC_API_URL || "http://localhost:8080";

export interface RepoResponse {
    id: string;
    orgId: string;
    githubRepoId: number;
    name: string;
    fullName: string;
    defaultBranch: string;
    visibility: string;
    archived: boolean;
    fork: boolean;
    repoUrl: string;
    scanStatus: string;
    lastScanAt: string | null;
    createdAt: string;
    updatedAt: string;
    primaryLanguage?: string | null;
    framework?: string | null;
    hasDockerfile?: boolean;
    hasK8sManifest?: boolean;
    hasHelmChart?: boolean;
    hasKustomize?: boolean;
    deployabilitySummary?: DeployabilitySummaryResponse | null;
}

export interface DeployabilitySummaryResponse {
    status: string;
    deployable: boolean;
    score: number;
    lastEvaluatedAt: string | null;
}

export interface DeployabilityRuleDetail {
    ruleId: string;
    passed: boolean;
    severity: string;
    message: string;
}

export interface DeployabilityWarningItem {
    sourcePath: string;
    message: string;
    severity: string;
}

export interface DeployabilityRemediationItem {
    ruleId: string;
    title: string;
    detail: string;
}

export interface RepositoryDeployabilityResponse {
    repoId: string;
    deployable: boolean;
    status: string;
    score: number;
    reasons: DeployabilityRuleDetail[];
    warnings: DeployabilityWarningItem[];
    remediation: DeployabilityRemediationItem[];
    lastEvaluatedAt: string | null;
}

export interface RepoFileResponse {
    id: string;
    repoId: string;
    path: string;
    fileType: string;
    detectedKind: string | null;
    sha: string | null;
    active: boolean;
    createdAt: string;
}

export interface RepoFilePageResponse {
    content: RepoFileResponse[];
    totalElements: number;
    totalPages: number;
    page: number;
    size: number;
}

export interface TechStackEntryResponse {
    id: string;
    repoId: string;
    category: string;
    name: string;
    versionHint: string | null;
    confidenceScore: string | number;
    createdAt: string;
}

export interface RepoPageResponse {
    content: RepoResponse[];
    totalElements: number;
    totalPages: number;
    page: number;
    size: number;
}

export interface RepoListParams {
    orgId: string;
    search?: string;
    /** Scan / runtime status filter */
    scanStatus?: string;
    runtimeStatus?: string;
    archived?: boolean;
    fork?: boolean;
    primaryLanguage?: string;
    framework?: string;
    hasDockerfile?: boolean;
    hasK8s?: boolean;
    sortBy?: string;
    sortDir?: "asc" | "desc";
    page?: number;
    size?: number;
}

export interface ManifestWarningDto {
    sourcePath: string;
    message: string;
    severity: string;
}

export interface K8sSummaryResponse {
    documentCount: number;
    resourceCount: number;
    resourcesByKind: Record<string, number>;
    warnings: ManifestWarningDto[];
    updatedAt: string | null;
}

export interface K8sResourceResponse {
    id: string;
    repoId: string;
    sourceFilePath: string;
    resourceKind: string;
    resourceName: string;
    namespace: string | null;
    apiVersion: string;
    labelsJson?: unknown;
    annotationsJson?: unknown;
    specJson?: unknown;
    imageRefsJson?: unknown;
    portsJson?: unknown;
    selectorsJson?: unknown;
    envRefsJson?: unknown;
    volumeRefsJson?: unknown;
    createdAt: string;
    updatedAt: string;
}

export interface DashboardSummaryResponse {
    totalRepositories: number;
    repositoriesWithDockerfile: number;
    repositoriesWithK8sManifest: number;
    scanStatusCounts: Record<string, number>;
    techStackTop: Array<{
        category: string;
        name: string;
        repositoryCount: number;
    }>;
}

export interface RepositorySuggestionResponse {
    severity: string;
    title: string;
    detail: string;
}

export interface RepositoryDetailAggregateResponse {
    repository: RepoResponse;
    techStack: TechStackEntryResponse[];
    filesPage: RepoFilePageResponse;
    k8sSummary: K8sSummaryResponse | null;
    deployments: K8sResourceResponse[];
    suggestions: RepositorySuggestionResponse[];
    k8sSectionAvailable: boolean;
    deployability: RepositoryDeployabilityResponse | null;
}

function buildRepoListQuery(params: RepoListParams): string {
    const q = new URLSearchParams();
    q.set("orgId", params.orgId);
    q.set("page", String(params.page ?? 0));
    q.set("size", String(params.size ?? 20));
    if (params.search != null && params.search.trim() !== "") {
        q.set("search", params.search.trim());
    }
    if (params.scanStatus != null && params.scanStatus !== "") {
        q.set("scanStatus", params.scanStatus);
    }
    if (params.runtimeStatus != null && params.runtimeStatus !== "") {
        q.set("runtimeStatus", params.runtimeStatus);
    }
    if (params.archived != null) {
        q.set("archived", String(params.archived));
    }
    if (params.fork != null) {
        q.set("fork", String(params.fork));
    }
    if (params.primaryLanguage != null && params.primaryLanguage.trim() !== "") {
        q.set("primaryLanguage", params.primaryLanguage.trim());
    }
    if (params.framework != null && params.framework.trim() !== "") {
        q.set("framework", params.framework.trim());
    }
    if (params.hasDockerfile != null) {
        q.set("hasDockerfile", String(params.hasDockerfile));
    }
    if (params.hasK8s != null) {
        q.set("hasK8s", String(params.hasK8s));
    }
    if (params.sortBy != null && params.sortBy.trim() !== "") {
        q.set("sortBy", params.sortBy.trim());
    }
    if (params.sortDir != null && params.sortDir !== "") {
        q.set("sortDir", params.sortDir);
    }
    return q.toString();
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

export async function listRepositories(
    token: string,
    params: RepoListParams,
): Promise<ApiResponse<RepoPageResponse>> {
    const query = buildRepoListQuery(params);
    return request<RepoPageResponse>(token, `/api/v1/repos?${query}`, {
        method: "GET",
    });
}

export async function getDashboardSummary(
    token: string,
    orgId: string,
): Promise<ApiResponse<DashboardSummaryResponse>> {
    const q = new URLSearchParams({ orgId });
    return request<DashboardSummaryResponse>(
        token,
        `/api/v1/dashboard/summary?${q.toString()}`,
        { method: "GET" },
    );
}

export async function getRepositoryDeployability(
    token: string,
    repoId: string,
): Promise<ApiResponse<RepositoryDeployabilityResponse>> {
    return request<RepositoryDeployabilityResponse>(
        token,
        `/api/v1/repos/${repoId}/deployability`,
        { method: "GET" },
    );
}

export async function getRepositoryAggregate(
    token: string,
    repoId: string,
    filesPage = 0,
    filesSize = 50,
): Promise<ApiResponse<RepositoryDetailAggregateResponse>> {
    const q = new URLSearchParams({
        filesPage: String(filesPage),
        filesSize: String(filesSize),
    });
    return request<RepositoryDetailAggregateResponse>(
        token,
        `/api/v1/repos/${repoId}/aggregate?${q.toString()}`,
        { method: "GET" },
    );
}

export async function getRepository(
    token: string,
    repoId: string,
): Promise<ApiResponse<RepoResponse>> {
    return request<RepoResponse>(token, `/api/v1/repos/${repoId}`, {
        method: "GET",
    });
}

export async function rescanRepository(
    token: string,
    repoId: string,
): Promise<ApiResponse<DiscoveryJobResponse>> {
    return request<DiscoveryJobResponse>(token, `/api/v1/repos/${repoId}/rescan`, {
        method: "POST",
    });
}

export async function listRepositoryFiles(
    token: string,
    repoId: string,
    page = 0,
    size = 50,
): Promise<ApiResponse<RepoFilePageResponse>> {
    const q = new URLSearchParams({
        page: String(page),
        size: String(size),
    });
    return request<RepoFilePageResponse>(
        token,
        `/api/v1/repos/${repoId}/files?${q.toString()}`,
        { method: "GET" },
    );
}

export async function listRepositoryTechStack(
    token: string,
    repoId: string,
): Promise<ApiResponse<TechStackEntryResponse[]>> {
    return request<TechStackEntryResponse[]>(
        token,
        `/api/v1/repos/${repoId}/tech-stack`,
        { method: "GET" },
    );
}

export interface ManifestAnalyzeRequestBody {
    repoId: string;
    defaultNamespace?: string;
    files: { path: string; content: string }[];
}

export interface ManifestAnalyzeResponse {
    documentCount: number;
    resourceCount: number;
    resourcesByKind: Record<string, number>;
    warnings: ManifestWarningDto[];
}

export async function getK8sSummary(
    token: string,
    repoId: string,
): Promise<ApiResponse<K8sSummaryResponse>> {
    return request<K8sSummaryResponse>(token, `/api/v1/repos/${repoId}/k8s-summary`, {
        method: "GET",
    });
}

export async function listK8sResources(
    token: string,
    repoId: string,
    resourceKind?: string,
): Promise<ApiResponse<K8sResourceResponse[]>> {
    const q = new URLSearchParams();
    if (resourceKind != null && resourceKind.trim() !== "") {
        q.set("resourceKind", resourceKind.trim());
    }
    const suffix = q.toString() ? `?${q.toString()}` : "";
    return request<K8sResourceResponse[]>(
        token,
        `/api/v1/repos/${repoId}/k8s-resources${suffix}`,
        { method: "GET" },
    );
}

export async function analyzeManifests(
    token: string,
    body: ManifestAnalyzeRequestBody,
): Promise<ApiResponse<ManifestAnalyzeResponse>> {
    return request<ManifestAnalyzeResponse>(token, `/api/v1/manifests/analyze`, {
        method: "POST",
        body: JSON.stringify(body),
    });
}

export async function analyzeK8sManifestsFromRepo(
    token: string,
    repoId: string,
): Promise<ApiResponse<ManifestAnalyzeResponse>> {
    return request<ManifestAnalyzeResponse>(
        token,
        `/api/v1/repos/${repoId}/k8s-analyze-from-repo`,
        { method: "POST" },
    );
}
