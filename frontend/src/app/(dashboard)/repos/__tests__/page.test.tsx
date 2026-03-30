import { describe, it, expect, vi, beforeEach } from "vitest";
import { render, screen, waitFor } from "@/test/utils";
import userEvent from "@testing-library/user-event";
import RepositoriesPage from "@/app/(dashboard)/repos/page";
import type { RepoPageResponse } from "@/lib/repos-api";

const mockGetOrganizations = vi.fn();
const mockListRepositories = vi.fn();
const mockRescanRepository = vi.fn();

vi.mock("@/lib/auth", () => ({
    useAuth: vi.fn(),
}));

vi.mock("@/lib/orgs-api", () => ({
    getOrganizations: (...a: unknown[]) => mockGetOrganizations(...a),
}));

vi.mock("@/lib/repos-api", () => ({
    listRepositories: (...a: unknown[]) => mockListRepositories(...a),
    rescanRepository: (...a: unknown[]) => mockRescanRepository(...a),
}));

import { useAuth } from "@/lib/auth";

const orgB = {
    id: "33333333-3333-3333-3333-333333333333",
    name: "Org B",
    githubOrgName: "org-b",
    status: "VALIDATED" as const,
    includeArchivedRepos: false,
    includeForks: false,
    defaultBranchOnly: true,
    credentialMode: "PAT" as const,
    pat: null,
    gcpProjectId: null,
    secretName: null,
    secretVersion: null,
};

const org = {
    id: "11111111-1111-1111-1111-111111111111",
    name: "Org A",
    githubOrgName: "org-a",
    status: "VALIDATED" as const,
    includeArchivedRepos: false,
    includeForks: false,
    defaultBranchOnly: true,
    credentialMode: "PAT" as const,
    pat: null,
    gcpProjectId: null,
    secretName: null,
    secretVersion: null,
};

function repoRow(
    id: string,
    name: string,
    scanStatus: string,
    archived: boolean,
    fork: boolean,
) {
    return {
        id,
        orgId: org.id,
        githubRepoId: 1,
        name,
        fullName: `o/${name}`,
        defaultBranch: "main",
        visibility: "PUBLIC",
        archived,
        fork,
        repoUrl: "u",
        scanStatus,
        lastScanAt: null,
        createdAt: "c",
        updatedAt: "u",
    };
}

describe("RepositoriesPage", () => {
    beforeEach(() => {
        vi.mocked(useAuth).mockReturnValue({
            token: "token",
            user: {
                id: "1",
                email: "admin@example.com",
                fullName: "Admin",
                roles: ["PLATFORM_ADMIN"],
            },
            isAuthenticated: true,
            isLoading: false,
            login: vi.fn(),
            logout: vi.fn(),
        });
        mockGetOrganizations.mockResolvedValue({
            success: true,
            data: [org, orgB],
            message: null,
            timestamp: "t",
        });
        mockListRepositories.mockResolvedValue({
            success: true,
            data: {
                content: [
                    repoRow("r1", "svc-a", "COMPLETED", false, false),
                    repoRow("r2", "svc-b", "FAILED", true, false),
                    repoRow("r3", "svc-c", "PARTIAL_SUCCESS", false, true),
                    repoRow("r4", "svc-d", "RUNNING", false, false),
                    repoRow("r5", "svc-e", "PENDING", false, false),
                    repoRow("r6", "svc-f", "CUSTOM", false, false),
                    repoRow("r7", "svc-g", "", false, false),
                    repoRow("r9", "svc-scan", "SCANNING", false, false),
                    {
                        ...repoRow("r8", "svc-h", "COMPLETED", false, false),
                        scanStatus: undefined as unknown as string,
                    },
                ],
                totalElements: 27,
                totalPages: 2,
                page: 0,
                size: 20,
            },
            message: null,
            timestamp: "t",
        });
    });

    it("shows skeleton while loading repositories", async () => {
        mockListRepositories.mockImplementation(
            () =>
                new Promise(() => {
                    /* never */
                }),
        );
        render(<RepositoriesPage />);
        await waitFor(() =>
            expect(screen.getByLabelText("Loading repositories")).toBeInTheDocument(),
        );
    });

    it("shows empty state when no organizations exist", async () => {
        mockGetOrganizations.mockResolvedValue({
            success: true,
            data: [],
            message: null,
            timestamp: "t",
        });
        render(<RepositoriesPage />);
        await waitFor(() =>
            expect(
                screen.getByRole("heading", { name: /no organizations/i }),
            ).toBeInTheDocument(),
        );
    });

    it("renders scan status badges and rescan", async () => {
        mockRescanRepository.mockResolvedValue({
            success: true,
            data: {
                id: "j",
                orgId: org.id,
                repoId: "r1",
                jobType: "REPO_RESCAN",
                status: "COMPLETED",
                startedAt: null,
                completedAt: null,
                errorMessage: null,
            },
            message: null,
            timestamp: "t",
        });

        render(<RepositoriesPage />);

        expect(await screen.findByText("svc-a")).toBeInTheDocument();
        expect(screen.getByText("svc-b")).toBeInTheDocument();
        expect(screen.getAllByText("FAILED").length).toBeGreaterThan(0);
        expect(screen.getByText("Partial success")).toBeInTheDocument();

        const rescan = screen.getAllByRole("button", { name: /rescan/i })[0];
        await userEvent.click(rescan);
        await waitFor(() => expect(mockRescanRepository).toHaveBeenCalled());
    });

    it("shows list error with retry", async () => {
        mockListRepositories.mockRejectedValueOnce(new Error("x"));
        render(<RepositoriesPage />);
        await waitFor(() =>
            expect(screen.getByText("Failed to load repositories")).toBeInTheDocument(),
        );
        mockListRepositories.mockResolvedValue({
            success: true,
            data: {
                content: [],
                totalElements: 0,
                totalPages: 0,
                page: 0,
                size: 20,
            },
            message: null,
            timestamp: "t",
        });
        await userEvent.click(screen.getByRole("button", { name: /try again/i }));
        await waitFor(() =>
            expect(
                screen.queryByText("Failed to load repositories"),
            ).not.toBeInTheDocument(),
        );
    });

    it("shows empty repositories state", async () => {
        mockListRepositories.mockResolvedValue({
            success: true,
            data: {
                content: [],
                totalElements: 0,
                totalPages: 0,
                page: 0,
                size: 20,
            },
            message: null,
            timestamp: "t",
        });
        render(<RepositoriesPage />);
        await waitFor(() =>
            expect(screen.getByText("No repositories")).toBeInTheDocument(),
        );
    });

    it("paginates and applies search", async () => {
        const user = userEvent.setup();
        render(<RepositoriesPage />);

        await waitFor(() => expect(screen.getByText("svc-a")).toBeInTheDocument());

        await user.click(screen.getByRole("button", { name: /next/i }));
        await waitFor(() =>
            expect(mockListRepositories).toHaveBeenCalledWith(
                "token",
                expect.objectContaining({ page: 1 }),
            ),
        );
        await waitFor(() =>
            expect(screen.getByRole("button", { name: /previous/i })).not.toBeDisabled(),
        );

        await user.click(screen.getByRole("button", { name: /previous/i }));
        await waitFor(() =>
            expect(mockListRepositories).toHaveBeenLastCalledWith(
                "token",
                expect.objectContaining({ page: 0 }),
            ),
        );

        await user.type(screen.getByLabelText(/search/i), "foo");
        await user.click(screen.getByRole("button", { name: /apply search/i }));
        await waitFor(() =>
            expect(mockListRepositories).toHaveBeenCalledWith(
                "token",
                expect.objectContaining({ search: "foo", page: 0 }),
            ),
        );
    });

    it("filters archived repos when checkbox is checked", async () => {
        const user = userEvent.setup();
        render(<RepositoriesPage />);
        await waitFor(() => expect(screen.getByText("svc-a")).toBeInTheDocument());
        mockListRepositories.mockClear();
        await user.click(screen.getByRole("checkbox", { name: /archived only/i }));
        await waitFor(() =>
            expect(mockListRepositories).toHaveBeenCalledWith(
                "token",
                expect.objectContaining({ archived: true, page: 0 }),
            ),
        );
    });

    it("reloads when organization selection changes", async () => {
        const user = userEvent.setup();
        render(<RepositoriesPage />);
        await waitFor(() => expect(screen.getByText("svc-a")).toBeInTheDocument());
        mockListRepositories.mockClear();
        await user.selectOptions(
            screen.getByLabelText(/organization/i),
            "33333333-3333-3333-3333-333333333333",
        );
        await waitFor(() =>
            expect(mockListRepositories).toHaveBeenCalledWith(
                "token",
                expect.objectContaining({
                    orgId: "33333333-3333-3333-3333-333333333333",
                    page: 0,
                }),
            ),
        );
    });

    it("filters by scan status and forks", async () => {
        const user = userEvent.setup();
        render(<RepositoriesPage />);
        await waitFor(() => expect(screen.getByText("svc-a")).toBeInTheDocument());
        mockListRepositories.mockClear();
        await user.selectOptions(screen.getByLabelText(/scan status filter/i), "FAILED");
        await waitFor(() =>
            expect(mockListRepositories).toHaveBeenCalledWith(
                "token",
                expect.objectContaining({ scanStatus: "FAILED", page: 0 }),
            ),
        );
        mockListRepositories.mockClear();
        await user.click(screen.getByRole("checkbox", { name: /forks only/i }));
        await waitFor(() =>
            expect(mockListRepositories).toHaveBeenCalledWith(
                "token",
                expect.objectContaining({ fork: true, page: 0 }),
            ),
        );
    });

    it("passes combined filters and sort to listRepositories", async () => {
        const user = userEvent.setup();
        render(<RepositoriesPage />);
        await waitFor(() => expect(screen.getByText("svc-a")).toBeInTheDocument());
        mockListRepositories.mockClear();
        await user.type(screen.getByLabelText(/^language$/i), "Java");
        await user.selectOptions(screen.getByLabelText(/dockerfile filter/i), "Yes");
        await user.selectOptions(screen.getByLabelText(/runtime status filter/i), "PENDING");
        await user.selectOptions(screen.getByLabelText(/sort field/i), "scanStatus");
        await user.selectOptions(screen.getByLabelText(/sort direction/i), "desc");
        await waitFor(() =>
            expect(mockListRepositories).toHaveBeenCalledWith(
                "token",
                expect.objectContaining({
                    primaryLanguage: "Java",
                    hasDockerfile: true,
                    runtimeStatus: "PENDING",
                    sortBy: "scanStatus",
                    sortDir: "desc",
                    page: 0,
                }),
            ),
        );
    });

    it("uses page zero when API omits page index", async () => {
        mockListRepositories.mockResolvedValueOnce({
            success: true,
            data: {
                content: [repoRow("pg", "pg", "COMPLETED", false, false)],
                totalElements: 1,
                totalPages: 1,
                page: undefined as unknown as number,
                size: 20,
            },
            message: null,
            timestamp: "t",
        });
        render(<RepositoriesPage />);
        await waitFor(() =>
            expect(screen.getByText(/Page 1 of 1/)).toBeInTheDocument(),
        );
    });

    it("clamps negative total page counts", async () => {
        mockListRepositories.mockResolvedValueOnce({
            success: true,
            data: {
                content: [repoRow("neg", "neg", "COMPLETED", false, false)],
                totalElements: 1,
                totalPages: -3,
                page: 0,
                size: 20,
            },
            message: null,
            timestamp: "t",
        });
        render(<RepositoriesPage />);
        await waitFor(() =>
            expect(screen.getByText(/Page 1 of 1/)).toBeInTheDocument(),
        );
    });

    it("uses zero repo count in footer when totalElements is omitted", async () => {
        mockListRepositories.mockResolvedValueOnce({
            success: true,
            data: {
                content: [repoRow("nte", "no-total-elements", "COMPLETED", false, false)],
                totalPages: 1,
                page: 0,
                size: 20,
            } as unknown as RepoPageResponse,
            message: null,
            timestamp: "t",
        });
        render(<RepositoriesPage />);
        await waitFor(() =>
            expect(screen.getByText(/\(\s*0\s+repos\s*\)/)).toBeInTheDocument(),
        );
    });

    it("shows real page count when totalPages is greater than one", async () => {
        mockListRepositories.mockResolvedValueOnce({
            success: true,
            data: {
                content: [repoRow("p1", "p1", "COMPLETED", false, false)],
                totalElements: 100,
                totalPages: 5,
                page: 0,
                size: 20,
            },
            message: null,
            timestamp: "t",
        });
        render(<RepositoriesPage />);
        await waitFor(() =>
            expect(screen.getByText(/Page 1 of 5/)).toBeInTheDocument(),
        );
    });

    it("shows at least one page when totalPages is zero", async () => {
        mockListRepositories.mockResolvedValueOnce({
            success: true,
            data: {
                content: [repoRow("only", "only-repo", "COMPLETED", false, false)],
                totalElements: 1,
                totalPages: 0,
                page: 0,
                size: 20,
            },
            message: null,
            timestamp: "t",
        });
        render(<RepositoriesPage />);
        await waitFor(() =>
            expect(screen.getByText(/Page 1 of 1/)).toBeInTheDocument(),
        );
    });

    it("defaults total pages to one when omitted or null from API", async () => {
        mockListRepositories.mockResolvedValueOnce({
            success: true,
            data: {
                content: [repoRow("only2", "only-repo-2", "COMPLETED", false, false)],
                totalElements: 1,
                totalPages: undefined as unknown as number,
                page: 0,
                size: 20,
            },
            message: null,
            timestamp: "t",
        });
        const { unmount } = render(<RepositoriesPage />);
        await waitFor(() =>
            expect(screen.getByText(/Page 1 of 1/)).toBeInTheDocument(),
        );
        unmount();

        mockListRepositories.mockResolvedValueOnce({
            success: true,
            data: {
                content: [repoRow("only3", "only-repo-3", "COMPLETED", false, false)],
                totalElements: 1,
                totalPages: null as unknown as number,
                page: 0,
                size: 20,
            },
            message: null,
            timestamp: "t",
        });
        render(<RepositoriesPage />);
        await waitFor(() =>
            expect(screen.getByText(/Page 1 of 1/)).toBeInTheDocument(),
        );
    });

    it("treats null user like non-admin", async () => {
        vi.mocked(useAuth).mockReturnValue({
            token: "token",
            user: null,
            isAuthenticated: true,
            isLoading: false,
            login: vi.fn(),
            logout: vi.fn(),
        });
        render(<RepositoriesPage />);
        await waitFor(() => expect(screen.getByText("svc-a")).toBeInTheDocument());
        expect(screen.queryByRole("button", { name: /rescan/i })).toBeNull();
    });

    it("hides rescan for non-admin", async () => {
        vi.mocked(useAuth).mockReturnValue({
            token: "token",
            user: {
                id: "1",
                email: "v@example.com",
                fullName: "V",
                roles: ["VIEWER"],
            },
            isAuthenticated: true,
            isLoading: false,
            login: vi.fn(),
            logout: vi.fn(),
        });

        render(<RepositoriesPage />);
        await waitFor(() => expect(screen.getByText("svc-a")).toBeInTheDocument());
        expect(screen.queryByRole("button", { name: /rescan/i })).toBeNull();
    });

    it("surfaces rescan errors", async () => {
        mockRescanRepository.mockRejectedValue(new Error("nope"));
        render(<RepositoriesPage />);
        await waitFor(() => expect(screen.getByText("svc-a")).toBeInTheDocument());
        await userEvent.click(screen.getAllByRole("button", { name: /rescan/i })[0]);
        await waitFor(() =>
            expect(screen.getByText("Rescan failed")).toBeInTheDocument(),
        );
    });

});
