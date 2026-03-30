import { describe, it, expect, vi, beforeEach } from "vitest";
import { render, screen, waitFor } from "@/test/utils";
import LoginPage from "@/app/(auth)/login/page";

const { mockLogin, mockGetAuthSettings, mockGetSsoProviders, mockStartOidc } = vi.hoisted(
    () => ({
        mockLogin: vi.fn(),
        mockGetAuthSettings: vi.fn(),
        mockGetSsoProviders: vi.fn(),
        mockStartOidc: vi.fn(),
    }),
);

vi.mock("@/lib/auth", () => ({
    useAuth: () => ({
        login: mockLogin,
        user: null,
        token: null,
        isAuthenticated: false,
        isLoading: false,
        logout: vi.fn(),
    }),
}));

vi.mock("@/lib/api", () => ({
    getAuthSettings: mockGetAuthSettings,
    getSsoProviders: mockGetSsoProviders,
    startOidc: mockStartOidc,
}));

describe("LoginPage", () => {
    beforeEach(() => {
        mockLogin.mockReset();
        mockGetAuthSettings.mockReset();
        mockGetSsoProviders.mockReset();
        mockStartOidc.mockReset();

        mockGetAuthSettings.mockResolvedValueOnce({
            data: {
                adminLocalLoginEnabled: true,
            },
        });
        mockGetSsoProviders.mockResolvedValueOnce({
            data: [{ providerName: "google", enabled: true }],
        });
    });

    it("renders the sign in heading", () => {
        render(<LoginPage />);
        expect(screen.getByRole("heading", { level: 1 })).toHaveTextContent("Sign in");
    });

    it("renders identifier and password fields plus Admin Login button", async () => {
        render(<LoginPage />);
        await waitFor(() => {
            expect(screen.getByLabelText("Email or Username")).toBeInTheDocument();
        });
        expect(screen.getByLabelText("Password")).toBeInTheDocument();
        expect(
            screen.getByRole("button", { name: "Admin Login" }),
        ).toBeInTheDocument();
    });

    it("shows identifier required validation error when empty and blurred", async () => {
        const { user } = render(<LoginPage />);
        await waitFor(() => {
            expect(screen.getByLabelText("Email or Username")).toBeInTheDocument();
        });

        const idInput = screen.getByLabelText("Email or Username");
        await user.click(idInput);
        await user.tab();
        expect(screen.getByText("Email is required")).toBeInTheDocument();
    });

    it("shows password validation error when empty and blurred", async () => {
        const { user } = render(<LoginPage />);
        await waitFor(() => {
            expect(screen.getByLabelText("Password")).toBeInTheDocument();
        });

        const passwordInput = screen.getByLabelText("Password");
        await user.click(passwordInput);
        await user.tab();
        expect(screen.getByText("Password is required")).toBeInTheDocument();
    });

    it("calls login on valid form submission", async () => {
        mockLogin.mockResolvedValueOnce(undefined);
        const { user } = render(<LoginPage />);
        await waitFor(() => screen.getByRole("button", { name: "Admin Login" }));

        await user.type(
            screen.getByLabelText("Email or Username"),
            "admin@example.com",
        );
        await user.type(screen.getByLabelText("Password"), "password");
        await user.click(screen.getByRole("button", { name: "Admin Login" }));

        await waitFor(() => {
            expect(mockLogin).toHaveBeenCalledWith("admin@example.com", "password");
        });
    });

    it("does not call login when the form is invalid", async () => {
        const { user } = render(<LoginPage />);
        await waitFor(() => screen.getByRole("button", { name: "Admin Login" }));

        await user.click(screen.getByRole("button", { name: "Admin Login" }));
        await waitFor(() => expect(mockLogin).not.toHaveBeenCalled());
    });

    it("displays error message on login failure", async () => {
        mockLogin.mockRejectedValueOnce(new Error("Invalid credentials"));
        const { user } = render(<LoginPage />);
        await waitFor(() => screen.getByRole("button", { name: "Admin Login" }));

        await user.type(
            screen.getByLabelText("Email or Username"),
            "admin@example.com",
        );
        await user.type(screen.getByLabelText("Password"), "wrong");
        await user.click(screen.getByRole("button", { name: "Admin Login" }));

        await waitFor(() => {
            expect(screen.getByRole("alert")).toHaveTextContent("Invalid credentials");
        });
    });

    it("displays generic error when login throws a non-Error value", async () => {
        mockLogin.mockRejectedValueOnce("Invalid credentials");
        const { user } = render(<LoginPage />);
        await waitFor(() => screen.getByRole("button", { name: "Admin Login" }));

        await user.type(
            screen.getByLabelText("Email or Username"),
            "admin@example.com",
        );
        await user.type(screen.getByLabelText("Password"), "wrong");
        await user.click(screen.getByRole("button", { name: "Admin Login" }));

        await waitFor(() => {
            expect(screen.getByRole("alert")).toHaveTextContent("Login failed");
        });
    });
});
