import { describe, it, expect, vi } from "vitest";
import { render, screen } from "@/test/utils";
import { UserMenu } from "@/components/layout/user-menu";

const mockLogout = vi.fn();

const mockUser = vi.hoisted(() => ({
    value: { id: "1", email: "admin@example.com", fullName: "Admin User", roles: ["PLATFORM_ADMIN"] },
}));

vi.mock("@/lib/auth", () => ({
    useAuth: () => ({
        user: mockUser.value,
        logout: mockLogout,
        isAuthenticated: !!mockUser.value,
        isLoading: false,
        login: vi.fn(),
        token: mockUser.value ? "token" : null,
    }),
}));

describe("UserMenu", () => {
    it("renders user initials", () => {
        render(<UserMenu />);
        expect(screen.getByText("AU")).toBeInTheDocument();
    });

    it("renders user name on larger screens", () => {
        render(<UserMenu />);
        expect(screen.getByText("Admin User")).toBeInTheDocument();
    });

    it("shows dropdown on click", async () => {
        const { user } = render(<UserMenu />);
        await user.click(screen.getByLabelText("User menu"));
        expect(screen.getByText("admin@example.com")).toBeInTheDocument();
        expect(screen.getByText("Sign out")).toBeInTheDocument();
    });

    it("has correct aria-expanded attribute", async () => {
        const { user } = render(<UserMenu />);
        const button = screen.getByLabelText("User menu");
        expect(button).toHaveAttribute("aria-expanded", "false");
        await user.click(button);
        expect(button).toHaveAttribute("aria-expanded", "true");
    });

    it("calls logout and redirects on sign out", async () => {
        const mockLocation = { href: "" };
        Object.defineProperty(window, "location", {
            value: mockLocation,
            writable: true,
        });

        const { user } = render(<UserMenu />);
        await user.click(screen.getByLabelText("User menu"));

        await user.click(screen.getByRole("menuitem", { name: "Sign out" }));

        expect(mockLogout).toHaveBeenCalled();
        expect(mockLocation.href).toBe("/login");
    });

    it("renders nothing when no user is present", () => {
        mockUser.value = null;
        const { container } = render(<UserMenu />);
        expect(container).toBeEmptyDOMElement();
        mockUser.value = { id: "1", email: "admin@example.com", fullName: "Admin User", roles: ["PLATFORM_ADMIN"] };
    });
});
