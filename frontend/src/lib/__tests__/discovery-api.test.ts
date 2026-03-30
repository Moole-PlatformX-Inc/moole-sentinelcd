import { describe, it, expect, vi, beforeEach } from "vitest";
import { ApiError } from "@/lib/api";
import { createDiscoveryJob, getDiscoveryJob } from "@/lib/discovery-api";

describe("discovery-api", () => {
    beforeEach(() => {
        vi.restoreAllMocks();
        vi.stubGlobal("fetch", vi.fn());
    });

    it("creates and fetches discovery jobs with bearer token", async () => {
        const token = "t1";
        const job = {
            id: "aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee",
            orgId: "11111111-1111-1111-1111-111111111111",
            repoId: null,
            jobType: "ORG_DISCOVERY",
            status: "COMPLETED",
            startedAt: null,
            completedAt: null,
            errorMessage: null,
        };

        const fetchMock = vi.mocked(global.fetch);
        fetchMock
            .mockResolvedValueOnce({
                ok: true,
                json: () =>
                    Promise.resolve({
                        success: true,
                        data: job,
                        message: null,
                        timestamp: "x",
                    }),
            } as Response)
            .mockResolvedValueOnce({
                ok: true,
                json: () =>
                    Promise.resolve({
                        success: true,
                        data: { ...job, status: "RUNNING" },
                        message: null,
                        timestamp: "x",
                    }),
            } as Response);

        const created = await createDiscoveryJob(token, {
            orgId: "11111111-1111-1111-1111-111111111111",
        });
        expect(created.data.status).toBe("COMPLETED");
        expect(fetchMock.mock.calls[0][1]?.method).toBe("POST");

        const fetched = await getDiscoveryJob(token, job.id);
        expect(fetched.data.status).toBe("RUNNING");
        expect(fetchMock.mock.calls[1][0]).toContain(
            `/api/v1/discovery/jobs/${job.id}`,
        );
    });

    it("throws ApiError when downstream fails", async () => {
        vi.mocked(global.fetch).mockResolvedValueOnce({
            ok: false,
            status: 502,
            statusText: "Bad Gateway",
            json: () => Promise.resolve({ message: "no" }),
        } as Response);

        await expect(
            createDiscoveryJob("t", { orgId: "11111111-1111-1111-1111-111111111111" }),
        ).rejects.toBeInstanceOf(ApiError);
    });

    it("uses status text when error body JSON is invalid", async () => {
        vi.mocked(global.fetch).mockResolvedValueOnce({
            ok: false,
            status: 400,
            statusText: "Bad Request",
            json: () => Promise.reject(new Error("not json")),
        } as Response);

        await expect(
            getDiscoveryJob("t", "aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee"),
        ).rejects.toThrow("Bad Request");
    });
});
