import { describe, it, expect, vi, beforeEach } from "vitest";
import { ApiError } from "@/lib/api";
import {
    createOrganization,
    getOrganizations,
    getOrganization,
    startDiscovery,
    validateOrganizationAccess,
    updateOrganization,
    type CredentialMode,
    type OrgCreateRequest,
} from "@/lib/orgs-api";

function responseError({
    status,
    statusText,
    body,
    jsonThrows,
}: {
    status: number;
    statusText: string;
    body?: unknown;
    jsonThrows?: boolean;
}) {
    return {
        ok: false,
        status,
        statusText,
        json: vi.fn().mockImplementationOnce(() => {
            if (jsonThrows) {
                return Promise.reject(new Error("json failed"));
            }
            return Promise.resolve(body);
        }),
    };
}

describe("orgs-api", () => {
    beforeEach(() => {
        vi.restoreAllMocks();
        vi.stubGlobal("fetch", vi.fn());
    });

    it("calls all org endpoints with auth headers", async () => {
        const token = "test-token";
        const mode: CredentialMode = "PAT";

        const req: OrgCreateRequest = {
            name: "Platform Org",
            githubOrgName: "github-org",
            credentialMode: mode,
            pat: "pat",
            gcpProjectId: "p-1",
            secretName: "s-1",
            secretVersion: "1",
            includeArchivedRepos: false,
            includeForks: false,
            defaultBranchOnly: true,
        };

        const listData = [
            {
                id: "11111111-1111-1111-1111-111111111111",
                name: "Org 1",
                githubOrgName: "org1",
                status: "PENDING",
                includeArchivedRepos: false,
                includeForks: false,
                defaultBranchOnly: true,
                credentialMode: mode,
                pat: "********",
                gcpProjectId: null,
                secretName: null,
                secretVersion: null,
            },
        ];

        const singleData = listData[0];

        const fetchMock = vi.mocked(global.fetch);
        fetchMock
            .mockResolvedValueOnce({
                ok: true,
                status: 200,
                statusText: "OK",
                json: vi.fn().mockResolvedValueOnce({
                    success: true,
                    data: listData,
                    message: null,
                    timestamp: "t",
                }),
            })
            .mockResolvedValueOnce({
                ok: true,
                status: 200,
                statusText: "OK",
                json: vi.fn().mockResolvedValueOnce({
                    success: true,
                    data: singleData,
                    message: null,
                    timestamp: "t",
                }),
            })
            .mockResolvedValueOnce({
                ok: true,
                status: 201,
                statusText: "Created",
                json: vi.fn().mockResolvedValueOnce({
                    success: true,
                    data: singleData,
                    message: null,
                    timestamp: "t",
                }),
            })
            .mockResolvedValueOnce({
                ok: true,
                status: 200,
                statusText: "OK",
                json: vi.fn().mockResolvedValueOnce({
                    success: true,
                    data: singleData,
                    message: null,
                    timestamp: "t",
                }),
            })
            .mockResolvedValueOnce({
                ok: true,
                status: 200,
                statusText: "OK",
                json: vi.fn().mockResolvedValueOnce({
                    success: true,
                    data: { valid: true, message: "ok" },
                    message: null,
                    timestamp: "t",
                }),
            })
            .mockResolvedValueOnce({
                ok: true,
                status: 200,
                statusText: "OK",
                json: vi.fn().mockResolvedValueOnce({
                    success: true,
                    data: singleData,
                    message: null,
                    timestamp: "t",
                }),
            });

        const getList = await getOrganizations(token);
        expect(getList.data[0].name).toBe("Org 1");

        const getOne = await getOrganization(token, singleData.id);
        expect(getOne.data.githubOrgName).toBe("org1");

        const created = await createOrganization(token, req);
        expect(created.data.id).toBe(singleData.id);

        const updated = await updateOrganization(token, singleData.id, req);
        expect(updated.data.name).toBe("Org 1");

        const validate = await validateOrganizationAccess(token, {
            githubOrgName: req.githubOrgName,
            credentialMode: mode,
            pat: req.pat,
            gcpProjectId: req.gcpProjectId,
            secretName: req.secretName,
            secretVersion: req.secretVersion,
        });
        expect(validate.data.valid).toBe(true);

        const started = await startDiscovery(token, singleData.id);
        expect(started.data.status).toBe("PENDING");

        expect(fetchMock).toHaveBeenCalledTimes(6);
        expect(fetchMock.mock.calls[0][0]).toBe(
            "http://localhost:8080/api/v1/orgs",
        );
        const firstHeaders = fetchMock.mock.calls[0][1].headers as Record<string, string>;
        expect(firstHeaders.Authorization).toBe(`Bearer ${token}`);
        expect(firstHeaders["Content-Type"]).toBe("application/json");
    });

    it("throws ApiError with server message when available", async () => {
        const token = "test-token";
        const fetchMock = vi.mocked(global.fetch);
        fetchMock.mockResolvedValueOnce(
            responseError({
                status: 400,
                statusText: "Bad Request",
                body: { message: "Validation failed" },
            }) as any,
        );

        const err = await getOrganizations(token).catch((e) => e);
        expect(err).toBeInstanceOf(ApiError);
        expect((err as ApiError).status).toBe(400);
        expect((err as ApiError).message).toBe("Validation failed");
    });

    it("falls back to statusText when server message is missing", async () => {
        const token = "test-token";
        const fetchMock = vi.mocked(global.fetch);
        fetchMock.mockResolvedValueOnce(
            responseError({
                status: 403,
                statusText: "Forbidden",
                body: {},
            }) as any,
        );

        const err = await getOrganizations(token).catch((e) => e);
        expect(err).toBeInstanceOf(ApiError);
        expect((err as ApiError).message).toBe("Forbidden");
    });

    it("falls back to statusText when response.json() fails", async () => {
        const token = "test-token";
        const fetchMock = vi.mocked(global.fetch);
        fetchMock.mockResolvedValueOnce(
            responseError({
                status: 500,
                statusText: "Internal Server Error",
                jsonThrows: true,
            }) as any,
        );

        const err = await getOrganizations(token).catch((e) => e);
        expect(err).toBeInstanceOf(ApiError);
        expect((err as ApiError).message).toBe("Internal Server Error");
    });
});

