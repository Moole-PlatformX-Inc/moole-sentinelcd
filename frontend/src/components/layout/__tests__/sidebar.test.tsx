import { describe, it, expect, vi } from "vitest";
import { render, screen } from "@/test/utils";
import { Sidebar } from "@/components/layout/sidebar";

vi.mock("@/lib/auth", () => ({
    useAuth: () => ({
        token: "t",
        user: { roles: ["PLATFORM_ADMIN"] },
        isAuthenticated: true,
        isLoading: false,
        login: vi.fn(),
        logout: vi.fn(),
    }),
}));

describe("Sidebar", () => {
    it("renders the platform name", () => {
        render(<Sidebar />);
        expect(screen.getByText("CD Platform")).toBeInTheDocument();
    });

    it("renders navigation items", () => {
        render(<Sidebar />);
        expect(screen.getByText("Dashboard")).toBeInTheDocument();
        expect(screen.getByText("Organizations")).toBeInTheDocument();
        expect(screen.getByText("Discovery")).toBeInTheDocument();
        expect(screen.getByText("Repositories")).toBeInTheDocument();
        expect(screen.getByText("Runtime")).toBeInTheDocument();
    });

    it("renders navigation links with correct hrefs", () => {
        render(<Sidebar />);
        const dashboardLink = screen.getByText("Dashboard").closest("a");
        expect(dashboardLink).toHaveAttribute("href", "/dashboard");
    });

    it("has navigation role", () => {
        render(<Sidebar />);
        expect(screen.getByRole("navigation")).toBeInTheDocument();
    });
});
