import { describe, it, expect, vi, beforeEach } from "vitest";
import { render, screen, waitFor } from "@/test/utils";
import RuntimeAppsPage from "@/app/(dashboard)/runtime/page";

const mockGetOrganizations = vi.fn();
const mockListRuntimeApps = vi.fn();

vi.mock("@/lib/auth", () => ({ useAuth: vi.fn() }));
vi.mock("next/navigation", () => ({
    useSearchParams: () => ({ get: () => null }),
}));
vi.mock("@/lib/orgs-api", () => ({
    getOrganizations: (...a: unknown[]) => mockGetOrganizations(...a),
}));
vi.mock("@/lib/runtime-api", async (importOriginal) => {
    const mod = (await importOriginal()) as object;
    return {
        ...mod,
        listRuntimeApps: (...a: unknown[]) => mockListRuntimeApps(...a),
    };
});

import { useAuth } from "@/lib/auth";

describe("RuntimeAppsPage", () => {
    beforeEach(() => {
        vi.mocked(useAuth).mockReturnValue({
            token: "token",
            user: { id: "1", email: "viewer@example.com", fullName: "Viewer", roles: ["VIEWER"] },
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
            message: null,
            timestamp: "t",
        });
        mockListRuntimeApps.mockResolvedValue({ success: true, data: [], message: null, timestamp: "t" });
    });

    it("renders org selector", async () => {
        render(<RuntimeAppsPage />);
        await waitFor(() => expect(screen.getByRole("combobox", { name: /scope/i })).toBeInTheDocument());
    });

    it("shows empty state when no apps", async () => {
        render(<RuntimeAppsPage />);
        await waitFor(() => expect(screen.getByText(/no runtime apps/i)).toBeInTheDocument());
    });

    it("renders app rows with health/sync", async () => {
        mockListRuntimeApps.mockResolvedValueOnce({
            success: true,
            data: [{
                id: "app-1",
                orgId: "11111111-1111-1111-1111-111111111111",
                clusterId: null,
                applicationLabel: "default",
                name: "payments",
                namespace: "dev",
                healthStatus: "UNHEALTHY",
                syncStatus: "OUT_OF_SYNC",
            }],
            message: null,
            timestamp: "t",
        });
        render(<RuntimeAppsPage />);
        await waitFor(() => expect(screen.getByText("payments")).toBeInTheDocument());
        expect(screen.getByText("UNHEALTHY")).toBeInTheDocument();
        expect(screen.getByText("OUT_OF_SYNC")).toBeInTheDocument();
    });
});

