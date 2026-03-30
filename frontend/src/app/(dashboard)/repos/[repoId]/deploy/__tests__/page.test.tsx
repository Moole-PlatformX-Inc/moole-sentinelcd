import { describe, it, expect, vi, beforeEach } from "vitest";
import { render, screen, waitFor } from "@/test/utils";
import userEvent from "@testing-library/user-event";
import RepoDeployWizardPage from "@/app/(dashboard)/repos/[repoId]/deploy/page";

vi.mock("next/navigation", () => ({
    useParams: () => ({ repoId: "aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee" }),
}));

const mockUseAuth = vi.fn(() => ({ token: "token", user: { roles: ["DEVOPS_ENGINEER"] } }));

vi.mock("@/lib/auth", () => ({
    useAuth: () => mockUseAuth(),
}));

function okJson(data: unknown) {
    return {
        ok: true,
        json: () =>
            Promise.resolve({
                success: true,
                data,
                message: null,
                timestamp: "x",
            }),
    } as Response;
}

function errJson(status: number, message: string) {
    return {
        ok: false,
        status,
        statusText: "Err",
        json: () => Promise.resolve({ message }),
    } as Response;
}

describe("RepoDeployWizardPage", () => {
    beforeEach(() => {
        mockUseAuth.mockImplementation(() => ({ token: "token", user: { roles: ["DEVOPS_ENGINEER"] } }));
        vi.stubGlobal("fetch", vi.fn());
    });

    it("renders not deployable blocking state", async () => {
        const repo = {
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
        const dep = {
            repoId: repo.id,
            deployable: false,
            status: "NOT_DEPLOYABLE",
            score: 0,
            reasons: [],
            warnings: [],
            remediation: [],
            lastEvaluatedAt: null,
        };
        vi.mocked(fetch).mockImplementation(async (url) => {
            const u = String(url);
            if (u.includes("/repos/") && u.endsWith("/deployability")) return okJson(dep);
            if (u.includes("/manifest-groups")) return okJson([]);
            if (u.includes("/orgs/") && u.includes("/agents")) return okJson([]);
            if (u.includes("/orgs/") && u.includes("/environments")) return okJson([]);
            if (u.includes("/clusters")) return okJson([]);
            if (u.includes("/repos/") && !u.includes("deploy")) return okJson(repo);
            return okJson([]);
        });

        render(<RepoDeployWizardPage />);
        await waitFor(() => {
            expect(screen.getByText(/Not deployable/i)).toBeInTheDocument();
        });
    });

    it("surfaces API failure on deploy submit", async () => {
        const user = userEvent.setup();
        const repo = {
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
        const depOk = {
            repoId: repo.id,
            deployable: true,
            status: "DEPLOYABLE",
            score: 100,
            reasons: [],
            warnings: [],
            remediation: [],
            lastEvaluatedAt: null,
        };
        const cluster = [
            {
                id: "22222222-2222-2222-2222-222222222222",
                name: "dev",
                status: "ACTIVE",
                apiEndpoint: "https://k8s",
            },
        ];
        const groups = [
            {
                id: "33333333-3333-3333-3333-333333333333",
                repoId: repo.id,
                groupName: "dev",
                groupType: "FOLDER",
                relativePath: "k8s/dev",
                inferredEnvironment: "DEV",
                deployable: true,
                resourceCount: 3,
            },
        ];
        const agents = [
            {
                id: "44444444-4444-4444-4444-444444444444",
                orgId: repo.orgId,
                agentName: "agent-1",
                version: "0.1.0",
                status: "ACTIVE",
                lastHeartbeatAt: null,
                applicationLabel: "default",
                supportedEnvironments: ["DEV"],
                allowedNamespaces: [],
                allowedOperations: [],
                localDevMode: true,
            },
        ];
        const envs = [
            {
                id: "55555555-5555-5555-5555-555555555555",
                orgId: repo.orgId,
                environmentName: "DEV",
                applicationLabel: "default",
                sourceType: "AGENT_REGISTRATION",
                sourceAgentId: agents[0].id,
                active: true,
            },
        ];
        vi.mocked(fetch).mockImplementation(async (url, init) => {
            const u = String(url);
            const method = (init?.method as string) || "GET";
            if (u.includes("/deployability")) return okJson(depOk);
            if (u.includes("/clusters")) return okJson(cluster);
            if (u.includes("/k8s-resources")) return okJson([]);
            if (u.includes("/manifest-groups")) return okJson(groups);
            if (u.includes(`/orgs/${repo.orgId}/agents`)) return okJson(agents);
            if (u.includes(`/orgs/${repo.orgId}/environments`)) return okJson(envs);
            if (u.includes("/repos/") && !u.includes("deploy") && method === "GET") return okJson(repo);
            if (u.includes("/deployments") && method === "POST") return errJson(403, "Forbidden");
            return okJson(null);
        });

        render(<RepoDeployWizardPage />);
        await screen.findByRole("heading", { level: 2, name: "Target" });
        await user.selectOptions(
            screen.getByRole("combobox", { name: /Cluster/i }),
            cluster[0].id,
        );
        await user.click(screen.getByRole("button", { name: /Next/i }));
        await user.click(screen.getByRole("button", { name: /Next/i }));
        await user.click(screen.getByRole("button", { name: /Start deployment/i }));
        await waitFor(() => {
            expect(screen.getByText(/Forbidden/i)).toBeInTheDocument();
        });
    });
});
