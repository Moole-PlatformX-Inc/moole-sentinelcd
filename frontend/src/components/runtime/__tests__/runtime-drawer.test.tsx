import { describe, it, expect, vi, beforeEach } from "vitest";
import { render, screen, waitFor } from "@/test/utils";
import { RuntimeResourceDrawer } from "@/components/runtime/runtime-resource-drawer";

const mockGetResource = vi.fn();
const mockListEvents = vi.fn();

vi.mock("@/lib/runtime-api", async (importOriginal) => {
    const mod = (await importOriginal()) as object;
    return {
        ...mod,
        getRuntimeResource: (...a: unknown[]) => mockGetResource(...a),
        listRuntimeResourceEvents: (...a: unknown[]) => mockListEvents(...a),
    };
});

describe("RuntimeResourceDrawer", () => {
    beforeEach(() => {
        mockGetResource.mockResolvedValue({
            success: true,
            data: {
                id: "r1",
                orgId: "o1",
                appId: "a1",
                kind: "service",
                apiVersion: "v1",
                resourceUid: "u1",
                name: "svc",
                namespace: "dev",
                labelsJson: null,
                selectorJson: null,
                ownerRefsJson: null,
                healthStatus: "HEALTHY",
                syncStatus: "SYNCED",
                yamlText: "kind: Service\nmetadata:\n  name: svc\n",
                createdAt: "t",
                updatedAt: "t",
            },
            message: null,
            timestamp: "t",
        });
        mockListEvents.mockResolvedValue({ success: true, data: [], message: null, timestamp: "t" });
    });

    it("renders tabs and shows YAML", async () => {
        render(
            <RuntimeResourceDrawer
                token="t"
                orgId="o1"
                graph={{ nodes: [], edges: [] }}
                resourceId="r1"
                onClose={() => {}}
            />,
        );
        await waitFor(() => expect(screen.getByTestId("drawer-title")).toBeInTheDocument());
        expect(screen.getByTestId("drawer-tab-summary")).toBeInTheDocument();
        expect(screen.getByTestId("drawer-tab-yaml")).toBeInTheDocument();

        screen.getByTestId("drawer-tab-yaml").click();
        await waitFor(() => expect(screen.getByText(/kind: Service/i)).toBeInTheDocument());
    });

    it("shows relations from graph edges", async () => {
        render(
            <RuntimeResourceDrawer
                token="t"
                orgId="o1"
                graph={{
                    nodes: [],
                    edges: [
                        { id: "e1", source: "a", target: "r1", relation: "OWNS" },
                        { id: "e2", source: "r1", target: "b", relation: "SELECTS" },
                    ],
                }}
                resourceId="r1"
                onClose={() => {}}
            />,
        );
        await waitFor(() => expect(screen.getByTestId("drawer-title")).toBeInTheDocument());
        screen.getByTestId("drawer-tab-relations").click();
        await waitFor(() => expect(screen.getByTestId("drawer-relations")).toBeInTheDocument());
        const rel = screen.getByTestId("drawer-relations");
        expect(rel.textContent).toContain("a");
        expect(rel.textContent).toContain("r1");
        expect(rel.textContent).toContain("b");
        expect(rel.textContent).toContain("OWNS");
        expect(rel.textContent).toContain("SELECTS");
    });
});

