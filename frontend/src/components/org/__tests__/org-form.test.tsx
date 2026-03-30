import { describe, it, expect, vi } from "vitest";
import { render, screen, waitFor } from "@/test/utils";
import { OrgForm } from "@/components/org/org-form";
import type { CredentialMode, OrgResponse } from "@/lib/orgs-api";

const emptyOrgValues = {
    name: "",
    githubOrgName: "",
    credentialMode: "PAT" as CredentialMode,
    pat: "",
    gcpProjectId: "",
    secretName: "",
    secretVersion: "",
    includeArchivedRepos: false,
    includeForks: false,
    defaultBranchOnly: true,
};

function orgResponse(overrides: Partial<OrgResponse> = {}): OrgResponse {
    return {
        id: "11111111-1111-1111-1111-111111111111",
        name: "Org",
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
        ...overrides,
    };
}

describe("OrgForm", () => {
    it("shows validation errors and prevents API calls for all actions", async () => {
        const onValidateAccess = vi.fn();
        const onSave = vi.fn();
        const onSaveAndStartDiscovery = vi.fn();

        const { user } = render(
            <OrgForm
                mode="create"
                initialValues={emptyOrgValues}
                onValidateAccess={onValidateAccess}
                onSave={onSave}
                onSaveAndStartDiscovery={onSaveAndStartDiscovery}
            />,
        );

        expect(screen.getByText("Credential mode: PAT")).toBeInTheDocument();

        await user.click(screen.getByRole("button", { name: "Validate Access" }));
        await user.click(screen.getByRole("button", { name: "Save" }));
        await user.click(
            screen.getByRole("button", { name: "Save and Start Discovery" }),
        );

        expect(onValidateAccess).not.toHaveBeenCalled();
        expect(onSave).not.toHaveBeenCalled();
        expect(onSaveAndStartDiscovery).not.toHaveBeenCalled();

        const alerts = screen.getAllByRole("alert");
        expect(alerts.length).toBeGreaterThan(0);
        expect(screen.getByText("Organization display name is required")).toBeInTheDocument();
    });

    it("shows LoadingState and success feedback for PAT validate", async () => {
        const onValidateAccess = vi.fn();
        const onSave = vi.fn();
        const onSaveAndStartDiscovery = vi.fn();

        let resolveValidate!: (v: { valid: boolean; message: string }) => void;
        const validatePromise = new Promise<{ valid: boolean; message: string }>(
            (resolve) => {
                resolveValidate = resolve;
            },
        );
        onValidateAccess.mockReturnValueOnce(validatePromise);

        const values = {
            ...emptyOrgValues,
            name: "Platform Org",
            githubOrgName: "github-org",
            pat: "real-pat",
        };

        const { user } = render(
            <OrgForm
                mode="create"
                initialValues={values}
                onValidateAccess={onValidateAccess}
                onSave={onSave}
                onSaveAndStartDiscovery={onSaveAndStartDiscovery}
            />,
        );

        await user.click(screen.getByRole("button", { name: "Validate Access" }));

        expect(screen.getByText("Working...")).toBeInTheDocument();

        resolveValidate({ valid: true, message: "Validation successful" });

        await waitFor(() => {
            expect(screen.getByRole("status")).toHaveTextContent(
                "Validation successful",
            );
        });
    });

    it("shows ErrorState when PAT validate returns valid=false", async () => {
        const onValidateAccess = vi.fn().mockResolvedValueOnce({
            valid: false,
            message: "Invalid PAT",
        });
        const onSave = vi.fn();
        const onSaveAndStartDiscovery = vi.fn();

        const values = {
            ...emptyOrgValues,
            name: "Platform Org",
            githubOrgName: "github-org",
            pat: "invalid-pat",
        };

        const { user } = render(
            <OrgForm
                mode="create"
                initialValues={values}
                onValidateAccess={onValidateAccess}
                onSave={onSave}
                onSaveAndStartDiscovery={onSaveAndStartDiscovery}
            />,
        );

        await user.click(screen.getByRole("button", { name: "Validate Access" }));

        expect(screen.getByText("Action failed")).toBeInTheDocument();
        expect(screen.getByText("Invalid PAT")).toBeInTheDocument();
    });

    it("shows ErrorState when PAT validate throws", async () => {
        const onValidateAccess = vi.fn().mockRejectedValueOnce(new Error("nope"));
        const onSave = vi.fn();
        const onSaveAndStartDiscovery = vi.fn();

        const values = {
            ...emptyOrgValues,
            name: "Platform Org",
            githubOrgName: "github-org",
            pat: "real-pat",
        };

        const { user } = render(
            <OrgForm
                mode="create"
                initialValues={values}
                onValidateAccess={onValidateAccess}
                onSave={onSave}
                onSaveAndStartDiscovery={onSaveAndStartDiscovery}
            />,
        );

        await user.click(screen.getByRole("button", { name: "Validate Access" }));

        expect(screen.getByText("Action failed")).toBeInTheDocument();
        expect(screen.getByText("Request failed")).toBeInTheDocument();
    });

    it("saves successfully and allows masked PAT in edit mode", async () => {
        const onValidateAccess = vi.fn();
        const onSave = vi.fn().mockResolvedValueOnce(orgResponse({ credentialMode: "PAT", pat: "********" }));
        const onSaveAndStartDiscovery = vi.fn();

        const values = {
            ...emptyOrgValues,
            name: "Platform Org",
            githubOrgName: "github-org",
            credentialMode: "PAT" as CredentialMode,
            pat: "********",
        };

        const { user } = render(
            <OrgForm
                mode="edit"
                initialValues={values}
                onValidateAccess={onValidateAccess}
                onSave={onSave}
                onSaveAndStartDiscovery={onSaveAndStartDiscovery}
            />,
        );

        await user.click(screen.getByRole("button", { name: "Save" }));

        await waitFor(() => {
            expect(screen.getByRole("status")).toHaveTextContent(
                "Organization saved successfully",
            );
        });
        expect(onSave).toHaveBeenCalledTimes(1);
        expect(onSave.mock.calls[0][0].pat).toBe("********");

        await user.click(screen.getByRole("button", { name: "Validate Access" }));
        expect(onValidateAccess).not.toHaveBeenCalled();
        expect(
            screen.getByText("Cannot validate with a masked PAT"),
        ).toBeInTheDocument();
    });

    it("rejects masked PAT for save in create mode", async () => {
        const onValidateAccess = vi.fn();
        const onSave = vi.fn();
        const onSaveAndStartDiscovery = vi.fn();

        const values = {
            ...emptyOrgValues,
            name: "Platform Org",
            githubOrgName: "github-org",
            pat: "********",
        };

        const { user } = render(
            <OrgForm
                mode="create"
                initialValues={values}
                onValidateAccess={onValidateAccess}
                onSave={onSave}
                onSaveAndStartDiscovery={onSaveAndStartDiscovery}
            />,
        );

        await user.click(screen.getByRole("button", { name: "Save" }));

        expect(onSave).not.toHaveBeenCalled();
        expect(screen.getByText("Enter the actual PAT")).toBeInTheDocument();
    });

    it("validates successfully for SECRET_MANAGER mode", async () => {
        const onValidateAccess = vi.fn().mockResolvedValueOnce({
            valid: true,
            message: "Validation successful",
        });
        const onSave = vi.fn();
        const onSaveAndStartDiscovery = vi.fn();

        const values = {
            ...emptyOrgValues,
            credentialMode: "SECRET_MANAGER" as CredentialMode,
            name: "Platform Org",
            githubOrgName: "github-org",
            gcpProjectId: "p-1",
            secretName: "sec-name",
            secretVersion: "1",
        };

        const { user } = render(
            <OrgForm
                mode="create"
                initialValues={values}
                onValidateAccess={onValidateAccess}
                onSave={onSave}
                onSaveAndStartDiscovery={onSaveAndStartDiscovery}
            />,
        );

        expect(screen.queryByLabelText("PAT")).not.toBeInTheDocument();
        expect(screen.getByLabelText("Secret project id")).toBeInTheDocument();

        await user.click(screen.getByRole("button", { name: "Validate Access" }));

        expect(onValidateAccess).toHaveBeenCalledTimes(1);
        expect(onValidateAccess.mock.calls[0][0].credentialMode).toBe("SECRET_MANAGER");
        expect(screen.getByRole("status")).toHaveTextContent("Validation successful");
    });

    it("validates with missing SECRET_MANAGER fields and shows field errors", async () => {
        const onValidateAccess = vi.fn();
        const onSave = vi.fn();
        const onSaveAndStartDiscovery = vi.fn();

        const values = {
            ...emptyOrgValues,
            credentialMode: "SECRET_MANAGER" as CredentialMode,
            name: "Platform Org",
            githubOrgName: "github-org",
            gcpProjectId: "",
            secretName: "",
            secretVersion: "",
        };

        const { user } = render(
            <OrgForm
                mode="create"
                initialValues={values}
                onValidateAccess={onValidateAccess}
                onSave={onSave}
                onSaveAndStartDiscovery={onSaveAndStartDiscovery}
            />,
        );

        await user.click(screen.getByRole("button", { name: "Validate Access" }));

        expect(onValidateAccess).not.toHaveBeenCalled();
        expect(screen.getByText("Secret project id is required")).toBeInTheDocument();
        expect(screen.getByText("Secret name is required")).toBeInTheDocument();
        expect(screen.getByText("Secret version is required")).toBeInTheDocument();
    });

    it("shows ErrorState when Save and Start Discovery fails", async () => {
        const onValidateAccess = vi.fn();
        const onSave = vi.fn();
        const onSaveAndStartDiscovery = vi
            .fn()
            .mockRejectedValueOnce(new Error("fail"));

        const values = {
            ...emptyOrgValues,
            name: "Platform Org",
            githubOrgName: "github-org",
            pat: "real-pat",
        };

        const { user } = render(
            <OrgForm
                mode="create"
                initialValues={values}
                onValidateAccess={onValidateAccess}
                onSave={onSave}
                onSaveAndStartDiscovery={onSaveAndStartDiscovery}
            />,
        );

        await user.click(
            screen.getByRole("button", { name: "Save and Start Discovery" }),
        );

        expect(screen.getByText("Action failed")).toBeInTheDocument();
        expect(screen.getByText("Request failed")).toBeInTheDocument();
    });

    it("shows ErrorState when Save fails", async () => {
        const onValidateAccess = vi.fn();
        const onSave = vi.fn().mockRejectedValueOnce(new Error("fail"));
        const onSaveAndStartDiscovery = vi.fn();

        const values = {
            ...emptyOrgValues,
            name: "Platform Org",
            githubOrgName: "github-org",
            pat: "real-pat",
        };

        const { user } = render(
            <OrgForm
                mode="create"
                initialValues={values}
                onValidateAccess={onValidateAccess}
                onSave={onSave}
                onSaveAndStartDiscovery={onSaveAndStartDiscovery}
            />,
        );

        await user.click(screen.getByRole("button", { name: "Save" }));

        expect(screen.getByText("Action failed")).toBeInTheDocument();
        expect(screen.getByText("Request failed")).toBeInTheDocument();
    });

    it("starts discovery successfully for PAT", async () => {
        const onValidateAccess = vi.fn();
        const onSave = vi.fn();
        const onSaveAndStartDiscovery = vi
            .fn()
            .mockResolvedValueOnce(orgResponse({ credentialMode: "PAT", pat: "********" }));

        const values = {
            ...emptyOrgValues,
            name: "Platform Org",
            githubOrgName: "github-org",
            pat: "real-pat",
        };

        const { user } = render(
            <OrgForm
                mode="create"
                initialValues={values}
                onValidateAccess={onValidateAccess}
                onSave={onSave}
                onSaveAndStartDiscovery={onSaveAndStartDiscovery}
            />,
        );

        await user.click(
            screen.getByRole("button", { name: "Save and Start Discovery" }),
        );

        await waitFor(() => {
            expect(screen.getByRole("status")).toHaveTextContent("Discovery started successfully");
        });
        expect(onSaveAndStartDiscovery).toHaveBeenCalledTimes(1);
    });

    it("updates checkbox flags and includes them in save request", async () => {
        const onValidateAccess = vi.fn();
        const onSave = vi.fn().mockResolvedValueOnce(orgResponse());
        const onSaveAndStartDiscovery = vi.fn();

        const values = {
            ...emptyOrgValues,
            name: "Platform Org",
            githubOrgName: "github-org",
            pat: "real-pat",
            includeForks: false,
            defaultBranchOnly: true,
        };

        const { user } = render(
            <OrgForm
                mode="create"
                initialValues={values}
                onValidateAccess={onValidateAccess}
                onSave={onSave}
                onSaveAndStartDiscovery={onSaveAndStartDiscovery}
            />,
        );

        await user.click(screen.getByLabelText("Include forks"));
        await user.click(screen.getByLabelText("Default branch only"));

        await user.click(screen.getByRole("button", { name: "Save" }));

        await waitFor(() => {
            expect(screen.getByRole("status")).toHaveTextContent(
                "Organization saved successfully",
            );
        });

        expect(onSave).toHaveBeenCalledTimes(1);
        expect(onSave.mock.calls[0][0].includeForks).toBe(true);
        expect(onSave.mock.calls[0][0].defaultBranchOnly).toBe(false);
    });

    it("updates all fields via input change handlers", async () => {
        const onValidateAccess = vi.fn();
        const onSave = vi.fn().mockResolvedValueOnce(orgResponse({ credentialMode: "SECRET_MANAGER", pat: null }));
        const onSaveAndStartDiscovery = vi.fn();

        const values = {
            ...emptyOrgValues,
            name: "Platform Org",
            githubOrgName: "github-org",
            pat: "real-pat",
            credentialMode: "PAT" as CredentialMode,
            includeArchivedRepos: false,
            includeForks: false,
            defaultBranchOnly: true,
            gcpProjectId: "p-1",
            secretName: "sec-name",
            secretVersion: "1",
        };

        const { user } = render(
            <OrgForm
                mode="create"
                initialValues={values}
                onValidateAccess={onValidateAccess}
                onSave={onSave}
                onSaveAndStartDiscovery={onSaveAndStartDiscovery}
            />,
        );

        await user.clear(screen.getByLabelText("Organization display name"));
        await user.type(screen.getByLabelText("Organization display name"), "Platform Org Updated");
        await user.clear(screen.getByLabelText("GitHub org name"));
        await user.type(screen.getByLabelText("GitHub org name"), "github-org-updated");
        await user.clear(screen.getByLabelText("PAT"));
        await user.type(screen.getByLabelText("PAT"), "new-pat");

        await user.click(screen.getByLabelText("Include archived repos"));
        await user.click(screen.getByLabelText("Include forks"));
        await user.click(screen.getByLabelText("Default branch only"));

        await user.selectOptions(screen.getByLabelText("Credential mode"), "SECRET_MANAGER");

        const gcpProjectInput = screen.getByLabelText("Secret project id");
        await user.clear(gcpProjectInput);
        await user.type(gcpProjectInput, "p-2");
        const secretNameInput = screen.getByLabelText("Secret name");
        await user.clear(secretNameInput);
        await user.type(secretNameInput, "sec-2");
        const secretVersionInput = screen.getByLabelText("Secret version");
        await user.clear(secretVersionInput);
        await user.type(secretVersionInput, "2");

        await user.click(screen.getByRole("button", { name: "Save" }));

        await waitFor(() => {
            expect(screen.getByRole("status")).toHaveTextContent(
                "Organization saved successfully",
            );
        });

        expect(onSave).toHaveBeenCalledTimes(1);
        expect(onSave.mock.calls[0][0].credentialMode).toBe("SECRET_MANAGER");
        expect(onSave.mock.calls[0][0].gcpProjectId).toBe("p-2");
        expect(onSave.mock.calls[0][0].secretName).toBe("sec-2");
        expect(onSave.mock.calls[0][0].secretVersion).toBe("2");
        expect(onSave.mock.calls[0][0].includeArchivedRepos).toBe(true);
        expect(onSave.mock.calls[0][0].includeForks).toBe(true);
        expect(onSave.mock.calls[0][0].defaultBranchOnly).toBe(false);
    });
});

