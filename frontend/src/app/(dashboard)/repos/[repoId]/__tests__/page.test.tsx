import { describe, it, expect, vi, beforeEach } from "vitest";
import { render, screen, waitFor } from "@/test/utils";
import userEvent from "@testing-library/user-event";
import RepositoryDetailPage from "@/app/(dashboard)/repos/[repoId]/page";

const mockUseParams = vi.fn(() => ({ repoId: "aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee" }));

vi.mock("next/navigation", () => ({
    useParams: () => mockUseParams(),
}));

const mockUseAuth = vi.fn(() => ({ token: "token", user: { roles: ["VIEWER"] } }));

vi.mock("@/lib/auth", () => ({
    useAuth: () => mockUseAuth(),
}));

function jsonBody(obj: unknown) {
    return {
        ok: true,
        json: () =>
            Promise.resolve({
                success: true,
                data: obj,
                message: null,
                timestamp: "x",
            }),
    } as Response;
}

function baseRepo() {
    return {
        id: "aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee",
        orgId: "11111111-1111-1111-1111-111111111111",
        githubRepoId: 1,
        name: "svc",
        fullName: "org/svc",
        defaultBranch: "main",
        visibility: "PUBLIC",
        archived: false,
        fork: false,
        repoUrl: "https://gh/o/s",
        scanStatus: "COMPLETED",
        lastScanAt: null,
        createdAt: "c",
        updatedAt: "u",
    };
}

type AggOpts = {
    tech?: unknown[];
    files?: unknown;
    k8sSummary?: unknown | null;
    deployments?: unknown[];
    suggestions?: unknown[];
    k8sSectionAvailable?: boolean;
    deployability?: unknown | null;
};

function aggregatePayload(repo: object, o: AggOpts = {}) {
    return {
        repository: repo,
        techStack: o.tech ?? [],
        filesPage:
            o.files ?? {
                content: [],
                totalElements: 0,
                totalPages: 0,
                page: 0,
                size: 50,
            },
        k8sSummary: o.k8sSummary ?? null,
        deployments: o.deployments ?? [],
        suggestions: o.suggestions ?? [],
        k8sSectionAvailable: o.k8sSectionAvailable ?? false,
        deployability: o.deployability ?? null,
    };
}

describe("RepositoryDetailPage", () => {
    beforeEach(() => {
        mockUseAuth.mockReset();
        mockUseAuth.mockImplementation(() => ({ token: "token", user: { roles: ["VIEWER"] } }));
        vi.stubGlobal("fetch", vi.fn());
        mockUseParams.mockReturnValue({ repoId: "aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee" });
        Object.defineProperty(window, "location", {
            configurable: true,
            writable: true,
            value: { href: "" },
        });
    });

    it("shows overview with tech signals and infra flags", async () => {
        const repo = {
            ...baseRepo(),
            primaryLanguage: "Java",
            framework: "Spring Boot",
            hasDockerfile: true,
            hasK8sManifest: false,
            hasHelmChart: true,
            hasKustomize: false,
        };
        const tech = [
            {
                id: "t1",
                repoId: repo.id,
                category: "LANGUAGE",
                name: "Java",
                versionHint: null,
                confidenceScore: 0.92,
                createdAt: "x",
            },
        ];
        vi.mocked(global.fetch).mockResolvedValueOnce(
            jsonBody(aggregatePayload(repo, { tech })),
        );

        render(<RepositoryDetailPage />);

        await waitFor(() => expect(screen.getByText("svc")).toBeInTheDocument());
        expect(screen.getAllByText("Java").length).toBeGreaterThanOrEqual(1);
        expect(screen.getByText(/Dockerfile/)).toBeInTheDocument();
        expect(screen.getByText(/92% confidence/)).toBeInTheDocument();
    });

    it("switches to files tab and lists paths", async () => {
        const repo = baseRepo();
        const files = {
            content: [
                {
                    id: "f1",
                    repoId: repo.id,
                    path: "Dockerfile",
                    fileType: "DOCKERFILE",
                    detectedKind: "DOCKER",
                    sha: "abcdef1234567890",
                    active: true,
                    createdAt: "x",
                },
            ],
            totalElements: 1,
            totalPages: 1,
            page: 0,
            size: 50,
        };
        const fetchMock = vi.mocked(global.fetch);
        fetchMock
            .mockResolvedValueOnce(jsonBody(aggregatePayload(repo, { files })))
            .mockResolvedValueOnce(jsonBody(aggregatePayload(repo, { files })));

        const user = userEvent.setup();
        render(<RepositoryDetailPage />);
        await waitFor(() => expect(screen.getByText("svc")).toBeInTheDocument());

        await user.click(screen.getByRole("tab", { name: /files detected/i }));
        await waitFor(() => expect(screen.getByText("Dockerfile")).toBeInTheDocument());
    });

    it("switches to kubernetes tab and shows summary, warnings, and grouped resources", async () => {
        const repo = baseRepo();
        const k8sSummary = {
            documentCount: 2,
            resourceCount: 2,
            resourcesByKind: { ConfigMap: 1, Service: 1 },
            warnings: [
                {
                    sourcePath: "bad.yaml",
                    message: "YAML parse error",
                    severity: "PARSE",
                },
            ],
            updatedAt: "2020-01-01T00:00:00Z",
        };
        const k8sResources = [
            {
                id: "r1",
                repoId: repo.id,
                sourceFilePath: "k8s/a.yaml",
                resourceKind: "ConfigMap",
                resourceName: "cfg",
                namespace: "demo",
                apiVersion: "v1",
                createdAt: "c",
                updatedAt: "u",
            },
            {
                id: "r2",
                repoId: repo.id,
                sourceFilePath: "k8s/a.yaml",
                resourceKind: "Service",
                resourceName: "api",
                namespace: "demo",
                apiVersion: "v1",
                createdAt: "c",
                updatedAt: "u",
            },
        ];
        vi.mocked(global.fetch)
            .mockResolvedValueOnce(jsonBody(aggregatePayload(repo)))
            .mockResolvedValueOnce(jsonBody(k8sSummary))
            .mockResolvedValueOnce(jsonBody(k8sResources));

        const user = userEvent.setup();
        render(<RepositoryDetailPage />);
        await waitFor(() => expect(screen.getByText("svc")).toBeInTheDocument());

        await user.click(screen.getByRole("tab", { name: /kubernetes metadata/i }));
        await waitFor(() => expect(screen.getByText(/YAML documents \(last run\)/)).toBeInTheDocument());
        expect(screen.getByText(/Parse and normalize warnings/)).toBeInTheDocument();
        expect(screen.getByText(/bad\.yaml/)).toBeInTheDocument();
        expect(screen.getByText(/YAML parse error/)).toBeInTheDocument();
        const k8sRegion = screen.getByRole("region", { name: /Kubernetes metadata/i });
        expect(k8sRegion).toHaveTextContent("ConfigMap");
        expect(k8sRegion).toHaveTextContent("×");
        expect(k8sRegion).toHaveTextContent("cfg");
    });

    it("switches to deployments and suggestions tabs", async () => {
        const repo = baseRepo();
        const dep = {
            id: "d1",
            repoId: repo.id,
            sourceFilePath: "k8s/d.yaml",
            resourceKind: "Deployment",
            resourceName: "web",
            namespace: "prod",
            apiVersion: "apps/v1",
            createdAt: "c",
            updatedAt: "u",
        };
        const suggestions = [
            { severity: "info", title: "Tip", detail: "Do something" },
        ];
        vi.mocked(global.fetch)
            .mockResolvedValueOnce(
                jsonBody(
                    aggregatePayload(repo, {
                        deployments: [dep],
                        suggestions,
                        k8sSectionAvailable: true,
                    }),
                ),
            )
            .mockResolvedValueOnce(jsonBody([dep]));

        const user = userEvent.setup();
        render(<RepositoryDetailPage />);
        await waitFor(() => expect(screen.getByText("svc")).toBeInTheDocument());

        await user.click(screen.getByRole("tab", { name: /^deployments$/i }));
        await waitFor(() => expect(screen.getByText("web")).toBeInTheDocument());

        await user.click(screen.getByRole("tab", { name: /^suggestions$/i }));
        await waitFor(() => expect(screen.getByText("Tip")).toBeInTheDocument());
        expect(screen.getByText(/Do something/)).toBeInTheDocument();
    });

    it("shows error state when load fails", async () => {
        vi.mocked(global.fetch).mockRejectedValueOnce(new Error("network"));

        render(<RepositoryDetailPage />);
        await waitFor(() =>
            expect(screen.getByText(/failed to load repository details/i)).toBeInTheDocument(),
        );
    });

    it("shows message for invalid repo id and try again navigates to /repos", async () => {
        mockUseParams.mockReturnValue({ repoId: "" });
        const user = userEvent.setup();
        render(<RepositoryDetailPage />);
        expect(screen.getByText(/invalid repository id/i)).toBeInTheDocument();
        await user.click(screen.getByRole("button", { name: /try again/i }));
        expect(window.location.href).toBe("/repos");
    });

    it("treats non-string repoId from useParams as invalid", () => {
        mockUseParams.mockReturnValue({ repoId: ["x"] as unknown as string });
        render(<RepositoryDetailPage />);
        expect(screen.getByText(/invalid repository id/i)).toBeInTheDocument();
    });

    it("error retry reloads repository", async () => {
        const repo = baseRepo();
        const fetchMock = vi.mocked(global.fetch);
        fetchMock
            .mockRejectedValueOnce(new Error("network"))
            .mockResolvedValueOnce(jsonBody(aggregatePayload(repo)));
        const user = userEvent.setup();
        render(<RepositoryDetailPage />);
        await waitFor(() => expect(screen.getByText(/failed to load/i)).toBeInTheDocument());
        await user.click(screen.getByRole("button", { name: /try again/i }));
        await waitFor(() => expect(screen.getByText("svc")).toBeInTheDocument());
    });

    it("error retry surfaces failure when reload fails again", async () => {
        const fetchMock = vi.mocked(global.fetch);
        fetchMock
            .mockRejectedValueOnce(new Error("a"))
            .mockRejectedValueOnce(new Error("b"));
        const user = userEvent.setup();
        render(<RepositoryDetailPage />);
        await waitFor(() => expect(screen.getByText(/failed to load/i)).toBeInTheDocument());
        await user.click(screen.getByRole("button", { name: /try again/i }));
        await waitFor(() => expect(screen.getByText(/failed to load/i)).toBeInTheDocument());
    });

    it("shows Not found when repository payload is null after load", async () => {
        vi.mocked(global.fetch).mockResolvedValueOnce(
            jsonBody({
                repository: null,
                techStack: [],
                filesPage: {
                    content: [],
                    totalElements: 0,
                    totalPages: 0,
                    page: 0,
                    size: 50,
                },
                k8sSummary: null,
                deployments: [],
                suggestions: [],
                k8sSectionAvailable: false,
            }),
        );
        render(<RepositoryDetailPage />);
        await waitFor(() => expect(screen.getByText(/not found/i)).toBeInTheDocument());
    });

    it("renders tech stack edge cases and omits default branch when missing", async () => {
        const repo = { ...baseRepo(), defaultBranch: undefined };
        const tech = [
            {
                id: "t1",
                repoId: repo.id,
                category: "LIB",
                name: "Wrapped",
                versionHint: "2.x",
                confidenceScore: null,
                createdAt: "x",
            },
            {
                id: "t2",
                repoId: repo.id,
                category: "LIB",
                name: "Odd",
                versionHint: null,
                confidenceScore: "nope",
                createdAt: "x",
            },
        ];
        vi.mocked(global.fetch).mockResolvedValueOnce(jsonBody(aggregatePayload(repo, { tech })));
        render(<RepositoryDetailPage />);
        await waitFor(() => expect(screen.getByText("svc")).toBeInTheDocument());
        expect(screen.queryByText(/· main/)).not.toBeInTheDocument();
        expect(screen.getByText(/2\.x/)).toBeInTheDocument();
        expect(screen.getAllByText(/0% confidence/).length).toBeGreaterThanOrEqual(1);
    });

    it("files tab shows empty state when file list fails on page > 0", async () => {
        const repo = baseRepo();
        const files = {
            content: [{ id: "f1", repoId: repo.id, path: "x", fileType: "T", detectedKind: null, sha: null, active: true, createdAt: "x" }],
            totalElements: 2,
            totalPages: 2,
            page: 0,
            size: 50,
        };
        const fetchMock = vi.mocked(global.fetch);
        fetchMock
            .mockResolvedValueOnce(jsonBody(aggregatePayload(repo, { files })))
            .mockResolvedValueOnce(jsonBody(aggregatePayload(repo, { files })))
            .mockRejectedValueOnce(new Error("files"));
        const user = userEvent.setup();
        render(<RepositoryDetailPage />);
        await waitFor(() => expect(screen.getByText("svc")).toBeInTheDocument());
        await user.click(screen.getByRole("tab", { name: /files detected/i }));
        await waitFor(() => expect(screen.getByText("x")).toBeInTheDocument());
        await user.click(screen.getByRole("button", { name: /^next$/i }));
        await waitFor(() => expect(screen.getByText(/no classified files/i)).toBeInTheDocument());
    });

    it("handles file page metadata fallbacks and null detected kind", async () => {
        const repo = baseRepo();
        const files = {
            content: [
                {
                    id: "f1",
                    repoId: repo.id,
                    path: "x.txt",
                    fileType: "TEXT",
                    detectedKind: null,
                    sha: "bbbbbbbbbbbbbbbb",
                    active: true,
                    createdAt: "x",
                },
            ],
            totalElements: 1,
        };
        vi.mocked(global.fetch)
            .mockResolvedValueOnce(jsonBody(aggregatePayload(repo, { files })))
            .mockResolvedValueOnce(jsonBody(aggregatePayload(repo, { files })));
        const user = userEvent.setup();
        render(<RepositoryDetailPage />);
        await waitFor(() => expect(screen.getByText("svc")).toBeInTheDocument());
        await user.click(screen.getByRole("tab", { name: /files detected/i }));
        const filesRegion = await screen.findByRole("region", { name: /classified files/i });
        await waitFor(() => expect(filesRegion).toHaveTextContent(/Page\s*1\s*of\s*1/));
        expect(screen.getAllByText("—").length).toBeGreaterThanOrEqual(1);
    });

    it("uses row count in pager when totalElements is omitted", async () => {
        const repo = baseRepo();
        const files = {
            content: [
                {
                    id: "f1",
                    repoId: repo.id,
                    path: "only.txt",
                    fileType: "TEXT",
                    detectedKind: "PLAIN",
                    sha: "ccc",
                    active: true,
                    createdAt: "x",
                },
            ],
            totalPages: 1,
            page: 0,
        };
        vi.mocked(global.fetch)
            .mockResolvedValueOnce(jsonBody(aggregatePayload(repo, { files })))
            .mockResolvedValueOnce(jsonBody(aggregatePayload(repo, { files })));
        const user = userEvent.setup();
        render(<RepositoryDetailPage />);
        await waitFor(() => expect(screen.getByText("svc")).toBeInTheDocument());
        await user.click(screen.getByRole("tab", { name: /files detected/i }));
        const filesRegion = await screen.findByRole("region", { name: /classified files/i });
        await waitFor(() => expect(filesRegion).toHaveTextContent(/1\s+paths/));
    });

    it("does not request files when token is missing on files tab", async () => {
        const repo = baseRepo();
        vi.mocked(global.fetch).mockResolvedValueOnce(jsonBody(aggregatePayload(repo)));
        const user = userEvent.setup();
        const { rerender } = render(<RepositoryDetailPage />);
        await waitFor(() => expect(screen.getByText("svc")).toBeInTheDocument());
        const fetchCount = vi.mocked(global.fetch).mock.calls.length;
        mockUseAuth.mockReturnValue({ token: undefined as unknown as string, user: { roles: ["VIEWER"] } });
        rerender(<RepositoryDetailPage />);
        await user.click(screen.getByRole("tab", { name: /files detected/i }));
        await waitFor(() =>
            expect(screen.getByText(/no classified files/i)).toBeInTheDocument(),
        );
        expect(vi.mocked(global.fetch).mock.calls.length).toBe(fetchCount);
    });

    it("paginates file inventory, sha placeholder, and returns to overview tab", async () => {
        const repo = baseRepo();
        const paths = ["Dockerfile", "readme", "kube.yml"] as const;
        const shas: (string | null)[] = ["abcdef1234567890", null, "aaaabbbbccccdddd"];

        const filePayload = (page: number) => {
            const idx = Math.min(Math.max(page, 0), 2);
            return {
                content: [
                    {
                        id: `f${page}`,
                        repoId: repo.id,
                        path: paths[idx],
                        fileType: "TEXT",
                        detectedKind: "K",
                        sha: shas[idx],
                        active: true,
                        createdAt: "x",
                    },
                ],
                totalElements: 5,
                totalPages: 3,
                page,
                size: 50,
            };
        };

        vi.mocked(global.fetch).mockImplementation((input: RequestInfo | URL) => {
            const url = typeof input === "string" ? input : input.toString();
            if (url.includes("/aggregate")) {
                const m = url.match(/filesPage=(\d+)/);
                const page = m ? Number(m[1]) : 0;
                return Promise.resolve(jsonBody(aggregatePayload(repo, { files: filePayload(page) })));
            }
            if (url.includes("/files?")) {
                const m = url.match(/[?&]page=(\d+)/);
                const page = m ? Number(m[1]) : 0;
                return Promise.resolve(jsonBody(filePayload(page)));
            }
            return Promise.reject(new Error(`unexpected fetch: ${url}`));
        });

        const user = userEvent.setup();
        render(<RepositoryDetailPage />);
        await waitFor(() => expect(screen.getByText("svc")).toBeInTheDocument());
        await user.click(screen.getByRole("tab", { name: /files detected/i }));
        await waitFor(() => expect(screen.getByText("Dockerfile")).toBeInTheDocument());
        expect(screen.getByText("abcdef1…")).toBeInTheDocument();

        await user.click(screen.getByRole("button", { name: /^next$/i }));
        await waitFor(() => expect(screen.getByText("readme")).toBeInTheDocument());

        await user.click(screen.getByRole("button", { name: /^next$/i }));
        await waitFor(() => expect(screen.getByText("kube.yml")).toBeInTheDocument());
        expect(screen.getByRole("button", { name: /^next$/i })).toBeDisabled();

        await user.click(screen.getByRole("button", { name: /^previous$/i }));
        await waitFor(() => expect(screen.getByText("readme")).toBeInTheDocument());

        await user.click(screen.getByRole("tab", { name: /^overview$/i }));
        expect(screen.getByRole("tab", { name: /^overview$/i })).toHaveAttribute("aria-selected", "true");
    });

    it("shows deployability score in header and tab content", async () => {
        const repo = baseRepo();
        const dep = {
            repoId: repo.id,
            deployable: false,
            status: "PARTIALLY_DEPLOYABLE",
            score: 72,
            reasons: [
                {
                    ruleId: "IMAGE_REFERENCE",
                    passed: false,
                    severity: "WARN",
                    message: "Missing images",
                },
            ],
            warnings: [{ sourcePath: "a.yaml", message: "warn", severity: "NORMALIZE" }],
            remediation: [
                { ruleId: "IMAGE_REFERENCE", title: "Pin images", detail: "Set container.image" },
            ],
            lastEvaluatedAt: "2025-01-01T00:00:00.000Z",
        };
        vi.mocked(global.fetch).mockResolvedValueOnce(
            jsonBody(
                aggregatePayload(repo, { k8sSectionAvailable: true, deployability: dep }),
            ),
        );
        render(<RepositoryDetailPage />);
        await waitFor(() => expect(screen.getByText(/Score 72\/100/)).toBeInTheDocument());
        const user = userEvent.setup();
        await user.click(screen.getByRole("tab", { name: /^deployability$/i }));
        await waitFor(() => expect(screen.getAllByText("IMAGE_REFERENCE").length).toBeGreaterThan(0));
        expect(screen.getByText("Pin images")).toBeInTheDocument();
    });
});
