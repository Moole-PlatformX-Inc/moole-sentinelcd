import { describe, it, expect, vi, beforeEach } from "vitest";
import { render, screen, waitFor } from "@/test/utils";
import userEvent from "@testing-library/user-event";
import DiscoveryJobsPage from "@/app/(dashboard)/discovery/page";

const mockGetOrganizations = vi.fn();
const mockCreateDiscoveryJob = vi.fn();
const mockListDiscoveryJobs = vi.fn();
const mockStreamDiscoveryJobs = vi.fn();

vi.mock("@/lib/auth", () => ({ useAuth: vi.fn() }));
vi.mock("next/navigation", () => ({
    useSearchParams: () => ({ get: () => null }),
}));
vi.mock("@/lib/orgs-api", () => ({
    getOrganizations: (...a: unknown[]) => mockGetOrganizations(...a),
}));
vi.mock("@/lib/discovery-api", () => ({
    createDiscoveryJob: (...a: unknown[]) => mockCreateDiscoveryJob(...a),
    listDiscoveryJobs: (...a: unknown[]) => mockListDiscoveryJobs(...a),
    streamDiscoveryJobs: (...a: unknown[]) => mockStreamDiscoveryJobs(...a),
}));

import { useAuth } from "@/lib/auth";

describe("DiscoveryJobsPage", () => {
    beforeEach(() => {
        vi.mocked(useAuth).mockReturnValue({
            token: "token",
            user: { id: "1", email: "admin@example.com", fullName: "Admin", roles: ["PLATFORM_ADMIN"] },
            isAuthenticated: true,
            isLoading: false,
            login: vi.fn(),
            logout: vi.fn(),
        });
        mockGetOrganizations.mockResolvedValue({
            success: true,
            data: [{
                id: "11111111-1111-1111-1111-111111111111",
                name: "Org A",
                githubOrgName: "org-a",
                status: "VALIDATED",
                includeArchivedRepos: false,
                includeForks: false,
                defaultBranchOnly: true,
                credentialMode: "PAT",
                pat: null, gcpProjectId: null, secretName: null, secretVersion: null,
            }],
            message: null, timestamp: "t",
        });
        mockListDiscoveryJobs.mockResolvedValue({ success: true, data: [], message: null, timestamp: "t" });
        mockStreamDiscoveryJobs.mockResolvedValue(undefined);
    });

    it("renders org selector and run button", async () => {
        render(<DiscoveryJobsPage />);
        await waitFor(() =>
            expect(screen.getByRole("combobox", { name: /organization/i })).toBeInTheDocument(),
        );
        expect(screen.getByRole("button", { name: /run discovery/i })).toBeInTheDocument();
    });

    it("lists jobs and shows status badges", async () => {
        mockListDiscoveryJobs.mockResolvedValueOnce({
            success: true,
            data: [{
                id: "j1",
                orgId: "11111111-1111-1111-1111-111111111111",
                repoId: null,
                jobType: "ORG_DISCOVERY",
                status: "RUNNING",
                startedAt: null,
                completedAt: null,
                errorMessage: null,
            }],
            message: null,
            timestamp: "t",
        });
        render(<DiscoveryJobsPage />);
        await waitFor(() => expect(screen.getByText("Running")).toBeInTheDocument());
        expect(screen.getByText("Recent jobs")).toBeInTheDocument();
    });

    it("runs discovery and prepends created job", async () => {
        const user = userEvent.setup();
        mockCreateDiscoveryJob.mockResolvedValue({
            success: true,
            data: {
                id: "job-1",
                orgId: "11111111-1111-1111-1111-111111111111",
                repoId: null,
                jobType: "ORG_DISCOVERY",
                status: "PENDING",
                startedAt: null,
                completedAt: null,
                errorMessage: null,
            },
            message: null,
            timestamp: "t",
        });
        render(<DiscoveryJobsPage />);
        await waitFor(() => expect(screen.getByRole("button", { name: /run discovery/i })).toBeEnabled());
        await user.click(screen.getByRole("button", { name: /run discovery/i }));
        await waitFor(() => expect(screen.getByText("job-1")).toBeInTheDocument());
    });
});
