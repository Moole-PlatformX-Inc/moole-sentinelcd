import { describe, it, expect, vi, beforeEach } from "vitest";
import { ApiError } from "@/lib/api";
import {
    getDashboardSummary,
    getRepository,
    getRepositoryAggregate,
    getRepositoryDeployability,
    listK8sResources,
    listRepositories,
    listRepositoryFiles,
    listRepositoryTechStack,
    rescanRepository,
} from "@/lib/repos-api";

describe("repos-api", () => {
    beforeEach(() => {
        vi.restoreAllMocks();
        vi.stubGlobal("fetch", vi.fn());
    });

    it("lists repositories with encoded query params", async () => {
        const token = "tok";
        const fetchMock = vi.mocked(global.fetch);
        fetchMock.mockResolvedValueOnce({
            ok: true,
            json: () =>
                Promise.resolve({
                    success: true,
                    data: {
                        content: [],
                        totalElements: 0,
                        totalPages: 0,
                        page: 0,
                        size: 20,
                    },
                    message: null,
                    timestamp: "x",
                }),
        } as Response);

        await listRepositories(token, {
            orgId: "11111111-1111-1111-1111-111111111111",
            search: " svc ",
            scanStatus: "FAILED",
            archived: true,
            fork: false,
            page: 1,
            size: 10,
        });

        const url = String(fetchMock.mock.calls[0][0]);
        expect(url).toContain("orgId=11111111-1111-1111-1111-111111111111");
        expect(url).toContain("page=1");
        expect(url).toContain("size=10");
        expect(url).toContain("search=svc");
        expect(url).toContain("scanStatus=FAILED");
        expect(url).toContain("archived=true");
        expect(url).toContain("fork=false");
        expect(url).toMatch(/^http:\/\/localhost:8080\/api\/v1\/repos\?/);
    });

    it("lists repositories with extended inventory query params", async () => {
        const fetchMock = vi.mocked(global.fetch);
        fetchMock.mockResolvedValueOnce({
            ok: true,
            json: () =>
                Promise.resolve({
                    success: true,
                    data: {
                        content: [],
                        totalElements: 0,
                        totalPages: 0,
                        page: 0,
                        size: 20,
                    },
                    message: null,
                    timestamp: "x",
                }),
        } as Response);

        await listRepositories("tok", {
            orgId: "22222222-2222-2222-2222-222222222222",
            runtimeStatus: "PENDING",
            primaryLanguage: "Go",
            framework: "Gin",
            hasDockerfile: true,
            hasK8s: false,
            sortBy: "lastScanAt",
            sortDir: "desc",
        });

        const url = String(fetchMock.mock.calls[0][0]);
        expect(url).toContain("runtimeStatus=PENDING");
        expect(url).toContain("primaryLanguage=Go");
        expect(url).toContain("framework=Gin");
        expect(url).toContain("hasDockerfile=true");
        expect(url).toContain("hasK8s=false");
        expect(url).toContain("sortBy=lastScanAt");
        expect(url).toContain("sortDir=desc");
    });

    it("fetches dashboard summary by org", async () => {
        const fetchMock = vi.mocked(global.fetch);
        const orgId = "11111111-1111-1111-1111-111111111111";
        fetchMock.mockResolvedValueOnce({
            ok: true,
            json: () =>
                Promise.resolve({
                    success: true,
                    data: {
                        totalRepositories: 3,
                        repositoriesWithDockerfile: 1,
                        repositoriesWithK8sManifest: 0,
                        scanStatusCounts: { COMPLETED: 2 },
                        techStackTop: [],
                    },
                    message: null,
                    timestamp: "x",
                }),
        } as Response);

        const res = await getDashboardSummary("tok", orgId);
        expect(res.data.totalRepositories).toBe(3);
        const url = String(fetchMock.mock.calls[0][0]);
        expect(url).toBe(
            `http://localhost:8080/api/v1/dashboard/summary?orgId=${encodeURIComponent(orgId)}`,
        );
    });

    it("fetches repository aggregate with file pagination", async () => {
        const fetchMock = vi.mocked(global.fetch);
        const rid = "aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee";
        fetchMock.mockResolvedValueOnce({
            ok: true,
            json: () =>
                Promise.resolve({
                    success: true,
                    data: {
                        repository: { id: rid },
                        techStack: [],
                        filesPage: {
                            content: [],
                            totalElements: 0,
                            totalPages: 0,
                            page: 2,
                            size: 25,
                        },
                        k8sSummary: null,
                        deployments: [],
                        suggestions: [],
                        k8sSectionAvailable: false,
                    },
                    message: null,
                    timestamp: "x",
                }),
        } as Response);

        await getRepositoryAggregate("tok", rid, 2, 25);
        expect(String(fetchMock.mock.calls[0][0])).toBe(
            `http://localhost:8080/api/v1/repos/${rid}/aggregate?filesPage=2&filesSize=25`,
        );
    });

    it("gets repository deployability", async () => {
        const fetchMock = vi.mocked(global.fetch);
        const rid = "aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee";
        fetchMock.mockResolvedValueOnce({
            ok: true,
            json: () =>
                Promise.resolve({
                    success: true,
                    data: {
                        repoId: rid,
                        deployable: true,
                        status: "DEPLOYABLE",
                        score: 100,
                        reasons: [],
                        warnings: [],
                        remediation: [],
                        lastEvaluatedAt: "2025-01-01T00:00:00Z",
                    },
                    message: null,
                    timestamp: "x",
                }),
        } as Response);

        const res = await getRepositoryDeployability("tok", rid);
        expect(res.data.status).toBe("DEPLOYABLE");
        expect(String(fetchMock.mock.calls[0][0])).toBe(
            `http://localhost:8080/api/v1/repos/${rid}/deployability`,
        );
    });

    it("lists k8s resources with optional resourceKind", async () => {
        const fetchMock = vi.mocked(global.fetch);
        fetchMock.mockResolvedValueOnce({
            ok: true,
            json: () =>
                Promise.resolve({
                    success: true,
                    data: [],
                    message: null,
                    timestamp: "x",
                }),
        } as Response);
        const rid = "bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb";
        await listK8sResources("tok", rid);
        expect(String(fetchMock.mock.calls[0][0])).toBe(
            `http://localhost:8080/api/v1/repos/${rid}/k8s-resources`,
        );

        fetchMock.mockResolvedValueOnce({
            ok: true,
            json: () =>
                Promise.resolve({
                    success: true,
                    data: [],
                    message: null,
                    timestamp: "x",
                }),
        } as Response);
        await listK8sResources("tok", rid, "Deployment");
        expect(String(fetchMock.mock.calls[1][0])).toBe(
            `http://localhost:8080/api/v1/repos/${rid}/k8s-resources?resourceKind=Deployment`,
        );
    });

    it("omits optional filters when not provided", async () => {
        const fetchMock = vi.mocked(global.fetch);
        fetchMock.mockResolvedValueOnce({
            ok: true,
            json: () =>
                Promise.resolve({
                    success: true,
                    data: {
                        content: [],
                        totalElements: 0,
                        totalPages: 0,
                        page: 0,
                        size: 20,
                    },
                    message: null,
                    timestamp: "x",
                }),
        } as Response);

        await listRepositories("tok", {
            orgId: "22222222-2222-2222-2222-222222222222",
        });

        const url = String(fetchMock.mock.calls[0][0]);
        expect(url).toContain("orgId=22222222-2222-2222-2222-222222222222");
        expect(url).toContain("page=0");
        expect(url).toContain("size=20");
        expect(url).not.toContain("search=");
        expect(url).not.toContain("scanStatus");
        expect(url).not.toContain("archived");
        expect(url).not.toContain("fork");
    });

    it("gets a single repository and rescans", async () => {
        const fetchMock = vi.mocked(global.fetch);
        const repo = {
            id: "aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee",
            orgId: "11111111-1111-1111-1111-111111111111",
            githubRepoId: 1,
            name: "n",
            fullName: "o/n",
            defaultBranch: "main",
            visibility: "PUBLIC",
            archived: false,
            fork: false,
            repoUrl: "u",
            scanStatus: "COMPLETED",
            lastScanAt: null,
            createdAt: "c",
            updatedAt: "u",
        };
        fetchMock
            .mockResolvedValueOnce({
                ok: true,
                json: () =>
                    Promise.resolve({
                        success: true,
                        data: repo,
                        message: null,
                        timestamp: "x",
                    }),
            } as Response)
            .mockResolvedValueOnce({
                ok: true,
                json: () =>
                    Promise.resolve({
                        success: true,
                        data: {
                            id: "job",
                            orgId: repo.orgId,
                            repoId: repo.id,
                            jobType: "REPO_RESCAN",
                            status: "COMPLETED",
                            startedAt: null,
                            completedAt: null,
                            errorMessage: null,
                        },
                        message: null,
                        timestamp: "x",
                    }),
            } as Response);

        const g = await getRepository("t", repo.id);
        expect(g.data.fullName).toBe("o/n");

        const r = await rescanRepository("t", repo.id);
        expect(r.data.jobType).toBe("REPO_RESCAN");
        expect(String(fetchMock.mock.calls[1][0])).toContain("/rescan");
        expect(fetchMock.mock.calls[1][1]?.method).toBe("POST");
    });

    it("throws ApiError on HTTP errors", async () => {
        vi.mocked(global.fetch).mockResolvedValueOnce({
            ok: false,
            status: 404,
            statusText: "Nope",
            json: () => Promise.resolve({ message: "missing" }),
        } as Response);

        await expect(getRepository("t", "aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee")).rejects.toBeInstanceOf(
            ApiError,
        );
    });

    it("omits empty string optional filters", async () => {
        const fetchMock = vi.mocked(global.fetch);
        fetchMock.mockResolvedValueOnce({
            ok: true,
            json: () =>
                Promise.resolve({
                    success: true,
                    data: {
                        content: [],
                        totalElements: 0,
                        totalPages: 0,
                        page: 0,
                        size: 20,
                    },
                    message: null,
                    timestamp: "x",
                }),
        } as Response);

        await listRepositories("tok", {
            orgId: "22222222-2222-2222-2222-222222222222",
            search: "",
            scanStatus: "",
        });

        const url = String(fetchMock.mock.calls[0][0]);
        expect(url).not.toContain("search=");
        expect(url).not.toContain("scanStatus");
    });

    it("lists repository files with pagination query", async () => {
        const fetchMock = vi.mocked(global.fetch);
        fetchMock.mockResolvedValueOnce({
            ok: true,
            json: () =>
                Promise.resolve({
                    success: true,
                    data: {
                        content: [],
                        totalElements: 0,
                        totalPages: 0,
                        page: 1,
                        size: 50,
                    },
                    message: null,
                    timestamp: "x",
                }),
        } as Response);

        const rid = "aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee";
        await listRepositoryFiles("tok", rid, 1, 50);

        const url = String(fetchMock.mock.calls[0][0]);
        expect(url).toContain(`/api/v1/repos/${rid}/files`);
        expect(url).toContain("page=1");
        expect(url).toContain("size=50");
    });

    it("lists tech stack for a repo", async () => {
        const fetchMock = vi.mocked(global.fetch);
        fetchMock.mockResolvedValueOnce({
            ok: true,
            json: () =>
                Promise.resolve({
                    success: true,
                    data: [
                        {
                            id: "t1",
                            repoId: "r",
                            category: "LANGUAGE",
                            name: "Java",
                            versionHint: null,
                            confidenceScore: 0.92,
                            createdAt: "x",
                        },
                    ],
                    message: null,
                    timestamp: "x",
                }),
        } as Response);

        const rid = "bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb";
        const res = await listRepositoryTechStack("tok", rid);
        expect(res.data[0].name).toBe("Java");
        expect(String(fetchMock.mock.calls[0][0])).toContain(`/api/v1/repos/${rid}/tech-stack`);
    });

    it("uses status text when error JSON cannot be parsed", async () => {
        vi.mocked(global.fetch).mockResolvedValueOnce({
            ok: false,
            status: 503,
            statusText: "Try again",
            json: () => Promise.reject(new Error("bad")),
        } as Response);

        await expect(
            listRepositories("tok", { orgId: "22222222-2222-2222-2222-222222222222" }),
        ).rejects.toThrow("Try again");
    });
});
