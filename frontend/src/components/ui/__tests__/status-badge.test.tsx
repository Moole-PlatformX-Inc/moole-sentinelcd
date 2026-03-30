import { describe, it, expect } from "vitest";
import { render, screen } from "@/test/utils";
import { StatusBadge } from "@/components/ui/status-badge";

describe("StatusBadge", () => {
    it("renders the label text", () => {
        render(<StatusBadge status="success" label="Active" />);
        expect(screen.getByText("Active")).toBeInTheDocument();
    });

    it("applies success styles", () => {
        render(<StatusBadge status="success" label="OK" />);
        expect(screen.getByText("OK").className).toContain("bg-emerald-500/15");
    });

    it("applies error styles", () => {
        render(<StatusBadge status="error" label="Failed" />);
        expect(screen.getByText("Failed").className).toContain("bg-rose-500/15");
    });

    it("applies warning styles", () => {
        render(<StatusBadge status="warning" label="Pending" />);
        expect(screen.getByText("Pending").className).toContain("bg-amber-500/15");
    });

    it("applies info styles", () => {
        render(<StatusBadge status="info" label="Info" />);
        expect(screen.getByText("Info").className).toContain("bg-sky-500/15");
    });

    it("applies default styles", () => {
        render(<StatusBadge status="default" label="Unknown" />);
        expect(screen.getByText("Unknown").className).toContain("bg-muted");
    });
});
