import { describe, it, expect, vi } from "vitest";
import { render, screen } from "@/test/utils";
import { ErrorState } from "@/components/ui/error-state";

describe("ErrorState", () => {
    it("renders the default title", () => {
        render(<ErrorState message="Network error" />);
        expect(screen.getByText("Something went wrong")).toBeInTheDocument();
    });

    it("renders custom title", () => {
        render(<ErrorState title="404" message="Not found" />);
        expect(screen.getByText("404")).toBeInTheDocument();
    });

    it("renders the error message", () => {
        render(<ErrorState message="Connection refused" />);
        expect(screen.getByText("Connection refused")).toBeInTheDocument();
    });

    it("renders retry button when onRetry is provided", () => {
        const onRetry = vi.fn();
        render(<ErrorState message="Error" onRetry={onRetry} />);
        expect(screen.getByText("Try again")).toBeInTheDocument();
    });

    it("calls onRetry when retry button is clicked", async () => {
        const onRetry = vi.fn();
        const { user } = render(<ErrorState message="Error" onRetry={onRetry} />);
        await user.click(screen.getByText("Try again"));
        expect(onRetry).toHaveBeenCalledOnce();
    });

    it("does not render retry button when onRetry is not provided", () => {
        render(<ErrorState message="Error" />);
        expect(screen.queryByText("Try again")).toBeNull();
    });

    it("has alert role for accessibility", () => {
        render(<ErrorState message="Error" />);
        expect(screen.getByRole("alert")).toBeInTheDocument();
    });
});
