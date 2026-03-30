import { describe, it, expect } from "vitest";
import { render, screen } from "@/test/utils";
import { LoadingState } from "@/components/ui/loading-state";

describe("LoadingState", () => {
    it("renders the default loading message", () => {
        render(<LoadingState />);
        expect(screen.getByText("Loading…")).toBeInTheDocument();
    });

    it("renders custom message", () => {
        render(<LoadingState message="Fetching data…" />);
        expect(screen.getByText("Fetching data…")).toBeInTheDocument();
    });

    it("has status role for accessibility", () => {
        render(<LoadingState />);
        expect(screen.getByRole("status")).toBeInTheDocument();
    });
});
