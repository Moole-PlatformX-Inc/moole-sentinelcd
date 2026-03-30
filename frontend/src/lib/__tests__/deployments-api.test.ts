import { describe, it, expect, vi, beforeEach } from "vitest";
import { listClusters, createDeployment } from "@/lib/deployments-api";

describe("deployments-api", () => {
    beforeEach(() => {
        vi.stubGlobal("fetch", vi.fn());
    });

    it("listClusters calls discovery path with orgId", async () => {
        vi.mocked(fetch).mockResolvedValue({
            ok: true,
            json: () =>
                Promise.resolve({
                    success: true,
                    data: [{ id: "x", name: "c", status: "ACTIVE", apiEndpoint: null }],
                }),
        } as Response);
        const res = await listClusters("t", "11111111-1111-1111-1111-111111111111");
        expect(res.data).toHaveLength(1);
        expect(String(vi.mocked(fetch).mock.calls[0][0])).toContain("/api/v1/clusters");
        expect(String(vi.mocked(fetch).mock.calls[0][0])).toContain("orgId=");
    });

    it("createDeployment posts JSON body", async () => {
        vi.mocked(fetch).mockResolvedValue({
            ok: true,
            json: () =>
                Promise.resolve({
                    success: true,
                    data: { id: "d1", status: "EXECUTING", steps: [], resources: [] },
                }),
        } as Response);
        await createDeployment("tok", {
            repoId: "r1",
            clusterId: "c1",
            namespace: "app",
        });
        const init = vi.mocked(fetch).mock.calls[0][1] as RequestInit;
        expect(init.method).toBe("POST");
        expect(init.body).toContain("app");
    });
});
