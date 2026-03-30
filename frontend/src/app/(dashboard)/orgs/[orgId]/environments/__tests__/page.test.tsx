import { describe, it, expect, vi, beforeEach } from "vitest";
import { render, screen, waitFor } from "@/test/utils";
import { fireEvent } from "@testing-library/react";
import OrgEnvironmentsPage from "@/app/(dashboard)/orgs/[orgId]/environments/page";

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

const getOrgEnvironments = vi.fn();
vi.mock("@/lib/agents-api", () => ({
    getOrgEnvironments: (...args: any[]) => getOrgEnvironments(...args),
}));

describe("OrgEnvironmentsPage", () => {
    beforeEach(() => {
        vi.clearAllMocks();
    });

    it("requires sign-in", async () => {
        useAuth.mockReturnValue({ token: null });
        render(<OrgEnvironmentsPage />);
        expect(screen.getByText("Sign in required")).toBeInTheDocument();
    });

    it("loads environments and refetches on application label change", async () => {
        useAuth.mockReturnValue({ token: "token" });

        getOrgEnvironments
            .mockResolvedValueOnce({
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
                ],
                message: null,
                timestamp: "t",
            })
            .mockResolvedValueOnce({
                success: true,
                data: [],
                message: null,
                timestamp: "t",
            });

        const { user } = render(<OrgEnvironmentsPage />);

        await waitFor(() => {
            expect(screen.getByText("DEV")).toBeInTheDocument();
        });

        const input = screen.getByLabelText("Application label");
        fireEvent.change(input, { target: { value: "another" } });

        await waitFor(() => {
            expect(getOrgEnvironments).toHaveBeenCalledTimes(2);
        });

        expect(getOrgEnvironments.mock.calls[0][0]).toBe("token");
        expect(getOrgEnvironments.mock.calls[0][1]).toBe("11111111-1111-1111-1111-111111111111");
    });
});

