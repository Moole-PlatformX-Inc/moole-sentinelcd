import { describe, it, expect, vi, beforeEach } from "vitest";
import { render, screen, waitFor } from "@/test/utils";
import OrgAgentsPage from "@/app/(dashboard)/orgs/[orgId]/agents/page";

vi.mock("next/navigation", async () => {
    const actual = await vi.importActual<any>("next/navigation");
    return {
        ...actual,
        useParams: () => ({ orgId: "11111111-1111-1111-1111-111111111111" }),
    };
});

const useAuth = vi.fn();
vi.mock("@/lib/auth", () => ({
    useAuth: () => useAuth(),
}));

const listOrgAgents = vi.fn();
const getOrgEnvironments = vi.fn();
const generateAgentStartupCommand = vi.fn();

vi.mock("@/lib/agents-api", () => ({
    listOrgAgents: (...args: any[]) => listOrgAgents(...args),
    getOrgEnvironments: (...args: any[]) => getOrgEnvironments(...args),
    generateAgentStartupCommand: (...args: any[]) => generateAgentStartupCommand(...args),
}));

describe("OrgAgentsPage", () => {
    beforeEach(() => {
        vi.clearAllMocks();
        // Keep clipboard in place for code paths, but don't assert on it (jsdom clipboard can vary).
        Object.defineProperty(navigator, "clipboard", {
            value: { writeText: vi.fn().mockResolvedValue(undefined) },
            configurable: true,
        });
    });

    it("blocks unauthorized roles", async () => {
        useAuth.mockReturnValue({
            token: "token",
            user: { id: "1", email: "u@example.com", fullName: "U", roles: ["VIEWER"] },
        });

        render(<OrgAgentsPage />);
        expect(screen.getByText("Not authorized")).toBeInTheDocument();
    });

    it("loads and renders agents, filters by environment, and generates startup command", async () => {
        useAuth.mockReturnValue({
            token: "token",
            user: {
                id: "1",
                email: "admin@example.com",
                fullName: "Admin",
                roles: ["PLATFORM_ADMIN"],
            },
        });

        listOrgAgents.mockResolvedValueOnce({
            success: true,
            data: [
                {
                    id: "a-1",
                    orgId: "11111111-1111-1111-1111-111111111111",
                    agentName: "agent-1",
                    version: "0.1.0",
                    status: "ACTIVE",
                    lastHeartbeatAt: null,
                    applicationLabel: "default",
                    supportedEnvironments: ["DEV"],
                    allowedNamespaces: ["default"],
                    allowedOperations: ["APPLY_MANIFESTS"],
                    localDevMode: true,
                },
                {
                    id: "a-2",
                    orgId: "11111111-1111-1111-1111-111111111111",
                    agentName: "agent-2",
                    version: "0.1.0",
                    status: "ACTIVE",
                    lastHeartbeatAt: null,
                    applicationLabel: "default",
                    supportedEnvironments: ["QA"],
                    allowedNamespaces: ["default"],
                    allowedOperations: ["APPLY_MANIFESTS"],
                    localDevMode: true,
                },
            ],
            message: null,
            timestamp: "t",
        });

        getOrgEnvironments.mockResolvedValueOnce({
            success: true,
            data: [
                {
                    id: "e-1",
                    orgId: "11111111-1111-1111-1111-111111111111",
                    environmentName: "DEV",
                    applicationLabel: "default",
                    sourceType: "AGENT_REGISTRATION",
                    sourceAgentId: "a-1",
                    active: true,
                },
                {
                    id: "e-2",
                    orgId: "11111111-1111-1111-1111-111111111111",
                    environmentName: "QA",
                    applicationLabel: "default",
                    sourceType: "AGENT_REGISTRATION",
                    sourceAgentId: "a-2",
                    active: true,
                },
            ],
            message: null,
            timestamp: "t",
        });

        generateAgentStartupCommand.mockResolvedValueOnce({
            success: true,
            data: { command: "java -jar agent.jar ...", redactedPreview: "java -jar ..." },
            message: null,
            timestamp: "t",
        });

        const { user } = render(<OrgAgentsPage />);

        await waitFor(() => {
            expect(screen.getByText("agent-1")).toBeInTheDocument();
            expect(screen.getByText("agent-2")).toBeInTheDocument();
        });

        // filter to DEV
        await user.selectOptions(screen.getByLabelText("Environment"), "DEV");
        await waitFor(() => {
            expect(screen.getByText("agent-1")).toBeInTheDocument();
            expect(screen.queryByText("agent-2")).not.toBeInTheDocument();
        });

        await user.click(screen.getByRole("button", { name: "Generate startup command" }));
        await user.click(screen.getByRole("button", { name: "Generate" }));

        await waitFor(() => {
            expect(screen.getByText("java -jar agent.jar ...")).toBeInTheDocument();
        });

        // copy should be enabled once command exists
        expect(screen.getByRole("button", { name: "Copy" })).not.toBeDisabled();
    });
});

