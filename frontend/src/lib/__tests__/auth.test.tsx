import { describe, it, expect, vi, beforeEach } from "vitest";
import { render, screen, waitFor } from "@/test/utils";
import { AuthProvider, useAuth, RouteGuard } from "@/lib/auth";

const { mockLogin, mockGetMe } = vi.hoisted(() => ({
    mockLogin: vi.fn(),
    mockGetMe: vi.fn(),
}));

// Mock API module
vi.mock("@/lib/api", () => ({
    login: mockLogin,
    getMe: mockGetMe,
}));

function TestConsumer() {
    const { isAuthenticated, isLoading, user } = useAuth();
    return (
        <div>
            <span data-testid="loading">{String(isLoading)}</span>
            <span data-testid="authenticated">{String(isAuthenticated)}</span>
            <span data-testid="user">{user?.email}</span>
        </div>
    );
}

function TestStateConsumer() {
    const { token, user, isAuthenticated, isLoading } = useAuth();
    return (
        <div>
            <span data-testid="loading">{String(isLoading)}</span>
            <span data-testid="token">{token ?? "none"}</span>
            <span data-testid="authenticated">{String(isAuthenticated)}</span>
            <span data-testid="user">{user?.email}</span>
        </div>
    );
}

describe("AuthProvider", () => {
    beforeEach(() => {
        localStorage.clear();
        mockLogin.mockReset();
        mockGetMe.mockReset();
    });

    it("starts with unauthenticated state when no token stored", async () => {
        render(
            <AuthProvider>
                <TestConsumer />
            </AuthProvider>,
        );
        await waitFor(() => {
            expect(screen.getByTestId("loading")).toHaveTextContent("false");
        });
        expect(screen.getByTestId("authenticated")).toHaveTextContent("false");
        expect(screen.getByTestId("user")).toHaveTextContent("");
    });

    it("sets user when token exists and getMe succeeds", async () => {
        mockGetMe.mockResolvedValueOnce({
            data: {
                id: "1",
                email: "admin@example.com",
                fullName: "Admin User",
                roles: ["PLATFORM_ADMIN"],
            },
        });
        localStorage.setItem("cdplatform_token", "stored-token");

        render(
            <AuthProvider>
                <TestConsumer />
            </AuthProvider>,
        );

        await waitFor(() => {
            expect(screen.getByTestId("loading")).toHaveTextContent("false");
        });
        expect(screen.getByTestId("authenticated")).toHaveTextContent("true");
        expect(screen.getByTestId("user")).toHaveTextContent("admin@example.com");
    });

    it("logout clears token and user", async () => {
        function LogoutConsumer() {
            const { token, user, logout } = useAuth();
            return (
                <div>
                    <span data-testid="token">{token ?? "none"}</span>
                    <span data-testid="user">{user?.email ?? "none"}</span>
                    <button onClick={logout}>Logout</button>
                </div>
            );
        }

        mockGetMe.mockResolvedValueOnce({
            data: {
                id: "1",
                email: "admin@example.com",
                fullName: "Admin User",
                roles: ["PLATFORM_ADMIN"],
            },
        });
        localStorage.setItem("cdplatform_token", "stored-token");

        render(
            <AuthProvider>
                <LogoutConsumer />
            </AuthProvider>,
        );

        await waitFor(() => {
            expect(screen.getByTestId("user")).toHaveTextContent("admin@example.com");
        });
        expect(screen.getByTestId("token")).toHaveTextContent("stored-token");

        screen.getByRole("button", { name: "Logout" }).click();

        await waitFor(() => {
            expect(localStorage.getItem("cdplatform_token")).toBeNull();
            expect(screen.getByTestId("token")).toHaveTextContent("none");
            expect(screen.getByTestId("user")).toHaveTextContent("none");
        });
    });

    it("clears stored token when getMe fails", async () => {
        mockGetMe.mockRejectedValueOnce(new Error("boom"));
        localStorage.setItem("cdplatform_token", "stored-token");

        render(
            <AuthProvider>
                <TestStateConsumer />
            </AuthProvider>,
        );

        await waitFor(() => {
            expect(screen.getByTestId("loading")).toHaveTextContent("false");
        });
        expect(localStorage.getItem("cdplatform_token")).toBeNull();
        expect(screen.getByTestId("token")).toHaveTextContent("none");
        expect(screen.getByTestId("authenticated")).toHaveTextContent("false");
        expect(screen.getByTestId("user")).toHaveTextContent("");
    });

    it("renders state when token exists and getMe succeeds", async () => {
        mockGetMe.mockResolvedValueOnce({
            data: {
                id: "1",
                email: "admin@example.com",
                fullName: "Admin User",
                roles: ["PLATFORM_ADMIN"],
            },
        });
        localStorage.setItem("cdplatform_token", "stored-token");

        render(
            <AuthProvider>
                <TestStateConsumer />
            </AuthProvider>,
        );

        await waitFor(() => {
            expect(screen.getByTestId("loading")).toHaveTextContent("false");
        });
        expect(screen.getByTestId("authenticated")).toHaveTextContent("true");
        expect(screen.getByTestId("token")).toHaveTextContent("stored-token");
        expect(screen.getByTestId("user")).toHaveTextContent("admin@example.com");
    });

    it("login stores token and fetches user profile", async () => {
        function LoginConsumer() {
            const { login, token, user } = useAuth();
            return (
                <div>
                    <span data-testid="token">{token ?? "none"}</span>
                    <span data-testid="user">{user?.email ?? "none"}</span>
                    <button onClick={() => login("admin@example.com", "password")}>
                        Do login
                    </button>
                </div>
            );
        }

        mockLogin.mockResolvedValueOnce({
            data: {
                token: "new-token",
            },
        });
        mockGetMe.mockResolvedValueOnce({
            data: {
                id: "1",
                email: "admin@example.com",
                fullName: "Admin User",
                roles: ["PLATFORM_ADMIN"],
            },
        });

        render(
            <AuthProvider>
                <LoginConsumer />
            </AuthProvider>,
        );

        await waitFor(() => {
            expect(screen.getByTestId("token")).toHaveTextContent("none");
        });

        screen.getByRole("button", { name: "Do login" }).click();

        await waitFor(() => {
            expect(localStorage.getItem("cdplatform_token")).toBe("new-token");
            expect(screen.getByTestId("token")).toHaveTextContent("new-token");
            expect(screen.getByTestId("user")).toHaveTextContent("admin@example.com");
        });
        expect(mockLogin).toHaveBeenCalledWith("admin@example.com", "password");
        expect(mockGetMe).toHaveBeenCalledWith("new-token");
    });
});

describe("useAuth", () => {
    it("throws when used outside AuthProvider", () => {
        const spy = vi.spyOn(console, "error").mockImplementation(() => { });
        expect(() => render(<TestConsumer />)).toThrow(
            "useAuth must be used within an AuthProvider",
        );
        spy.mockRestore();
    });
});

describe("RouteGuard", () => {
    beforeEach(() => {
        localStorage.clear();
        mockGetMe.mockReset();
    });

    it("redirects to login when not authenticated", async () => {
        const mockLocation = { href: "" };
        Object.defineProperty(window, "location", {
            value: mockLocation,
            writable: true,
        });

        render(
            <AuthProvider>
                <RouteGuard>
                    <div>Protected Content</div>
                </RouteGuard>
            </AuthProvider>,
        );

        await waitFor(() => {
            expect(mockLocation.href).toBe("/login");
        });
    });

    it("renders children when authenticated", async () => {
        const mockLocation = { href: "" };
        Object.defineProperty(window, "location", {
            value: mockLocation,
            writable: true,
        });

        mockGetMe.mockResolvedValueOnce({
            data: {
                id: "1",
                email: "admin@example.com",
                fullName: "Admin User",
                roles: ["PLATFORM_ADMIN"],
            },
        });
        localStorage.setItem("cdplatform_token", "stored-token");

        render(
            <AuthProvider>
                <RouteGuard>
                    <div>Protected Content</div>
                </RouteGuard>
            </AuthProvider>,
        );

        await waitFor(() => {
            expect(screen.getByText("Protected Content")).toBeInTheDocument();
        });

        expect(mockLocation.href).not.toBe("/login");
    });
});
