import { describe, it, expect, vi } from "vitest";
import { render, screen, waitFor } from "@/test/utils";
import OrganizationsPage from "@/app/(dashboard)/orgs/page";

vi.mock("@/lib/auth", () => ({
    useAuth: () => ({
        token: "token",
        user: { id: "1", email: "admin@example.com", fullName: "Admin", roles: ["PLATFORM_ADMIN"] },
        isAuthenticated: true,
        isLoading: false,
        login: vi.fn(),
        logout: vi.fn(),
    }),
}));

const mockGetOrganizations = vi.fn();
vi.mock("@/lib/orgs-api", () => ({
    getOrganizations: (...args: any[]) => mockGetOrganizations(...args),
}));

describe("OrganizationsPage", () => {
    it("renders a table when organizations exist", async () => {
        mockGetOrganizations.mockResolvedValueOnce({
            success: true,
            data: [
                {
                    id: "11111111-1111-1111-1111-111111111111",
                    name: "Org Pending",
                    githubOrgName: "org-pending",
                    status: "PENDING",
                    includeArchivedRepos: false,
                    includeForks: false,
                    defaultBranchOnly: true,
                    credentialMode: "PAT",
                    pat: "********",
                    gcpProjectId: null,
                    secretName: null,
                    secretVersion: null,
                },
                {
                    id: "22222222-2222-2222-2222-222222222222",
                    name: "Org Validated",
                    githubOrgName: "org-validated",
                    status: "VALIDATED",
                    includeArchivedRepos: false,
                    includeForks: false,
                    defaultBranchOnly: true,
                    credentialMode: "PAT",
                    pat: "********",
                    gcpProjectId: null,
                    secretName: null,
                    secretVersion: null,
                },
                {
                    id: "33333333-3333-3333-3333-333333333333",
                    name: "Org Failed",
                    githubOrgName: "org-failed",
                    status: "FAILED",
                    includeArchivedRepos: false,
                    includeForks: false,
                    defaultBranchOnly: true,
                    credentialMode: "PAT",
                    pat: "********",
                    gcpProjectId: null,
                    secretName: null,
                    secretVersion: null,
                },
            ],
            message: null,
            timestamp: "t",
        });

        render(<OrganizationsPage />);

        await waitFor(() => {
            expect(screen.getByText("Pending")).toBeInTheDocument();
            expect(screen.getByText("Validated")).toBeInTheDocument();
            expect(screen.getByText("Failed")).toBeInTheDocument();
        });

        expect(screen.getAllByText("Edit").length).toBe(3);
    });

    it("renders EmptyState when organization list is empty", async () => {
        mockGetOrganizations.mockResolvedValueOnce({
            success: true,
            data: [],
            message: null,
            timestamp: "t",
        });

        render(<OrganizationsPage />);

        await waitFor(() => {
            expect(screen.getByText("No organizations")).toBeInTheDocument();
        });
    });

    it("renders ErrorState when API call fails", async () => {
        mockGetOrganizations.mockRejectedValueOnce(new Error("boom"));

        const { user } = render(<OrganizationsPage />);

        await waitFor(() => {
            expect(
                screen.getByText("Failed to load organizations"),
            ).toBeInTheDocument();
        });

        await user.click(screen.getByRole("button", { name: "Try again" }));
        // We only care that the retry handler executes; JSDOM may not implement reload.
    });
});

