import { describe, it, expect, vi, beforeEach } from "vitest";
import { render, screen, waitFor } from "@/test/utils";
import EditOrganizationPage from "@/app/(dashboard)/orgs/[orgId]/edit/page";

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

const getOrganization = vi.fn();
const validateOrganizationAccess = vi.fn();
const updateOrganization = vi.fn();
const startDiscovery = vi.fn();

vi.mock("@/lib/orgs-api", () => ({
    getOrganization: (...args: any[]) => getOrganization(...args),
    validateOrganizationAccess: (...args: any[]) => validateOrganizationAccess(...args),
    updateOrganization: (...args: any[]) => updateOrganization(...args),
    startDiscovery: (...args: any[]) => startDiscovery(...args),
}));

vi.mock("@/components/org/org-form", () => ({
    OrgForm: (props: any) => {
        return (
            <div>
                <button
                    onClick={() =>
                        props.onValidateAccess({
                            githubOrgName: "github-org",
                            credentialMode: "PAT",
                            pat: "pat",
                            gcpProjectId: "p-1",
                            secretName: "s-1",
                            secretVersion: "1",
                        })
                    }
                >
                    Validate Access
                </button>
                <button
                    onClick={() =>
                        props.onSave({
                            name: "Platform Org",
                            githubOrgName: "github-org",
                            credentialMode: "PAT",
                            pat: "pat",
                            gcpProjectId: "p-1",
                            secretName: "s-1",
                            secretVersion: "1",
                            includeArchivedRepos: false,
                            includeForks: false,
                            defaultBranchOnly: true,
                        })
                    }
                >
                    Save
                </button>
                <button
                    onClick={() =>
                        props.onSaveAndStartDiscovery({
                            name: "Platform Org",
                            githubOrgName: "github-org",
                            credentialMode: "PAT",
                            pat: "pat",
                            gcpProjectId: "p-1",
                            secretName: "s-1",
                            secretVersion: "1",
                            includeArchivedRepos: false,
                            includeForks: false,
                            defaultBranchOnly: true,
                        })
                    }
                >
                    Save and Start Discovery
                </button>
            </div>
        );
    },
}));

describe("EditOrganizationPage", () => {
    beforeEach(() => {
        vi.clearAllMocks();
    });

    it("shows LoadingState while fetching", async () => {
        let resolveGet!: (v: any) => void;
        const pending = new Promise((resolve) => {
            resolveGet = resolve;
        });
        getOrganization.mockReturnValueOnce(pending);

        render(<EditOrganizationPage params={{ orgId: "11111111-1111-1111-1111-111111111111" }} />);

        expect(screen.getByText("Loading organization...")).toBeInTheDocument();

        resolveGet({
            success: true,
            data: {
                id: "11111111-1111-1111-1111-111111111111",
                name: "Platform Org",
                githubOrgName: "github-org",
                status: "PENDING",
                includeArchivedRepos: false,
                includeForks: false,
                defaultBranchOnly: true,
                credentialMode: "PAT",
                pat: null,
                gcpProjectId: null,
                secretName: null,
                secretVersion: null,
            },
            message: null,
            timestamp: "t",
        });

        await waitFor(() => {
            expect(screen.getByRole("button", { name: "Save" })).toBeInTheDocument();
        });
    });

    it("renders ErrorState when API call fails", async () => {
        getOrganization.mockRejectedValueOnce(new Error("boom"));

        const { user } = render(
            <EditOrganizationPage params={{ orgId: "11111111-1111-1111-1111-111111111111" }} />,
        );

        await waitFor(() => {
            expect(screen.getByText("Failed to load organization")).toBeInTheDocument();
        });

        await user.click(screen.getByRole("button", { name: "Try again" }));
    });

    it("renders ErrorState when organization data is missing", async () => {
        getOrganization.mockResolvedValueOnce({
            success: true,
            data: null,
            message: null,
            timestamp: "t",
        });

        render(<EditOrganizationPage params={{ orgId: "11111111-1111-1111-1111-111111111111" }} />);

        await waitFor(() => {
            expect(screen.getByText("Organization data missing")).toBeInTheDocument();
        });
    });

    it("wires validate, save, and start-discovery callbacks to API client", async () => {
        getOrganization.mockResolvedValueOnce({
            success: true,
            data: {
                id: "11111111-1111-1111-1111-111111111111",
                name: "Platform Org",
                githubOrgName: "github-org",
                status: "PENDING",
                includeArchivedRepos: false,
                includeForks: false,
                defaultBranchOnly: true,
                credentialMode: "SECRET_MANAGER",
                pat: null,
                gcpProjectId: "p-1",
                secretName: "s-1",
                secretVersion: "1",
            },
            message: null,
            timestamp: "t",
        });

        validateOrganizationAccess.mockResolvedValueOnce({
            success: true,
            data: { valid: true, message: "ok" },
            message: null,
            timestamp: "t",
        });
        updateOrganization.mockResolvedValueOnce({
            success: true,
            data: {
                id: "11111111-1111-1111-1111-111111111111",
                name: "Platform Org",
                githubOrgName: "github-org",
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
            message: null,
            timestamp: "t",
        });
        updateOrganization.mockResolvedValueOnce({
            success: true,
            data: {
                id: "11111111-1111-1111-1111-111111111111",
                name: "Platform Org",
                githubOrgName: "github-org",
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
            message: null,
            timestamp: "t",
        });
        startDiscovery.mockResolvedValueOnce({
            success: true,
            data: {
                id: "11111111-1111-1111-1111-111111111111",
                name: "Platform Org",
                githubOrgName: "github-org",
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
            message: null,
            timestamp: "t",
        });

        const { user } = render(
            <EditOrganizationPage params={{ orgId: "11111111-1111-1111-1111-111111111111" }} />,
        );

        await waitFor(() => {
            expect(screen.getByRole("button", { name: "Save" })).toBeInTheDocument();
        });

        await user.click(screen.getByRole("button", { name: "Validate Access" }));
        await user.click(screen.getByRole("button", { name: "Save" }));
        await user.click(
            screen.getByRole("button", { name: "Save and Start Discovery" }),
        );

        await waitFor(() => {
            expect(validateOrganizationAccess).toHaveBeenCalledTimes(1);
            expect(updateOrganization).toHaveBeenCalledTimes(2);
            expect(startDiscovery).toHaveBeenCalledTimes(1);
        });

        expect(validateOrganizationAccess.mock.calls[0][0]).toBe("token");
        expect(updateOrganization.mock.calls[0][0]).toBe("token");
        expect(updateOrganization.mock.calls[0][1]).toBe(
            "11111111-1111-1111-1111-111111111111",
        );
        expect(startDiscovery.mock.calls[0][0]).toBe("token");
    });
});

