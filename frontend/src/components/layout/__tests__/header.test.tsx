import { describe, it, expect, vi, beforeEach } from "vitest";
import { render, screen } from "@/test/utils";
import { Header } from "@/components/layout/header";

vi.mock("@/lib/auth", () => ({
    useAuth: () => ({
        user: { id: "1", email: "admin@example.com", fullName: "Admin User", roles: ["PLATFORM_ADMIN"] },
        logout: vi.fn(),
        isAuthenticated: true,
        isLoading: false,
        login: vi.fn(),
        token: "token",
    }),
}));

describe("Header", () => {
    it("renders the platform header text", () => {
        render(<Header />);
        expect(screen.getByText("Continuous Delivery Platform")).toBeInTheDocument();
    });
});
