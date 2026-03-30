import { describe, it, expect, vi } from "vitest";
import { render, screen, waitFor } from "@/test/utils";
import AddOrganizationPage from "@/app/(dashboard)/orgs/new/page";

const mockPush = vi.fn();

vi.mock("next/navigation", () => ({
    useRouter: () => ({ push: mockPush }),
}));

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

const validateOrganizationAccess = vi.fn();
const createOrganization = vi.fn();
const startDiscovery = vi.fn();

vi.mock("@/lib/orgs-api", () => ({
    validateOrganizationAccess: (...args: any[]) => validateOrganizationAccess(...args),
    createOrganization: (...args: any[]) => createOrganization(...args),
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

describe("AddOrganizationPage", () => {
    it("wires validate, save, and start-discovery callbacks to API client", async () => {
        validateOrganizationAccess.mockResolvedValueOnce({
            success: true,
            data: { valid: true, message: "ok" },
            message: null,
            timestamp: "t",
        });
        createOrganization.mockResolvedValueOnce({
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
        createOrganization.mockResolvedValueOnce({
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

        const { user } = render(<AddOrganizationPage />);

        await user.click(screen.getByRole("button", { name: "Validate Access" }));
        await user.click(screen.getByRole("button", { name: "Save" }));
        await user.click(
            screen.getByRole("button", { name: "Save and Start Discovery" }),
        );

        await waitFor(() => {
            expect(validateOrganizationAccess).toHaveBeenCalledTimes(1);
            expect(createOrganization).toHaveBeenCalledTimes(2);
            expect(startDiscovery).toHaveBeenCalledTimes(1);
        });

        expect(validateOrganizationAccess.mock.calls[0][0]).toBe("token");
        expect(createOrganization.mock.calls[0][0]).toBe("token");
        expect(startDiscovery.mock.calls[0][0]).toBe("token");
        expect(startDiscovery.mock.calls[0][1]).toBe(
            "11111111-1111-1111-1111-111111111111",
        );
        expect(mockPush).toHaveBeenCalledWith(
            "/discovery?orgId=11111111-1111-1111-1111-111111111111",
        );
    });
});

