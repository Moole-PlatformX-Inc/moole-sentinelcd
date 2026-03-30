import { describe, it, expect, vi, beforeEach } from "vitest";
import { render, screen, waitFor } from "@/test/utils";
import userEvent from "@testing-library/user-event";
import DashboardPage from "@/app/(dashboard)/dashboard/page";

const mockGetOrganizations = vi.fn();
const mockGetDashboardSummary = vi.fn();

vi.mock("@/lib/auth", () => ({
    useAuth: vi.fn(),
}));

vi.mock("@/lib/orgs-api", () => ({
    getOrganizations: (...a: unknown[]) => mockGetOrganizations(...a),
}));

vi.mock("@/lib/repos-api", () => ({
    getDashboardSummary: (...a: unknown[]) => mockGetDashboardSummary(...a),
}));

import { useAuth } from "@/lib/auth";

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

function summaryPayload(overrides: Partial<Record<string, unknown>> = {}) {
    return {
        totalRepositories: 3,
        repositoriesWithDockerfile: 2,
        repositoriesWithK8sManifest: 1,
        scanStatusCounts: { COMPLETED: 3 },
        techStackTop: [
            {
                category: "LANGUAGE",
                name: "Go",
                repositoryCount: 2,
            },
        ],
        ...overrides,
    };
}

describe("DashboardPage", () => {
    beforeEach(() => {
        vi.clearAllMocks();
        vi.mocked(useAuth).mockReturnValue({
            token: "tok",
            user: null,
        } as never);
        mockGetOrganizations.mockResolvedValue({
            data: [org],
            message: null,
            timestamp: "x",
            success: true,
        });
        mockGetDashboardSummary.mockResolvedValue({
            data: summaryPayload(),
            message: null,
            timestamp: "x",
            success: true,
        });
    });

    it("shows empty org state when there is no token", async () => {
        vi.mocked(useAuth).mockReturnValue({ token: null, user: null } as never);
        render(<DashboardPage />);
        await waitFor(() =>
            expect(screen.getByText("No organizations")).toBeInTheDocument(),
        );
        expect(mockGetOrganizations).not.toHaveBeenCalled();
    });

    it("loads dashboard summary for the scoped organization", async () => {
        render(<DashboardPage />);
        await waitFor(() =>
            expect(mockGetDashboardSummary).toHaveBeenCalledWith("tok", org.id),
        );
        await waitFor(() =>
            expect(screen.getByText("In this organization")).toBeInTheDocument(),
        );
        expect(screen.getByText("Go")).toBeInTheDocument();
        expect(screen.getByText(/2 repos/)).toBeInTheDocument();
    });

    it("shows error and retries summary fetch", async () => {
        const user = userEvent.setup();
        mockGetDashboardSummary
            .mockRejectedValueOnce(new Error("network"))
            .mockResolvedValueOnce({
                data: summaryPayload(),
                message: null,
                timestamp: "x",
                success: true,
            });
        render(<DashboardPage />);
        await waitFor(() =>
            expect(screen.getByText("Could not load dashboard summary")).toBeInTheDocument(),
        );
        await user.click(screen.getByRole("button", { name: /try again/i }));
        await waitFor(() =>
            expect(screen.getByText("In this organization")).toBeInTheDocument(),
        );
    });

    it("shows empty repository data when total is zero", async () => {
        mockGetDashboardSummary.mockResolvedValue({
            data: summaryPayload({ totalRepositories: 0 }),
            message: null,
            timestamp: "x",
            success: true,
        });
        render(<DashboardPage />);
        await waitFor(() =>
            expect(
                screen.getByText("No repository data"),
            ).toBeInTheDocument(),
        );
    });
});
