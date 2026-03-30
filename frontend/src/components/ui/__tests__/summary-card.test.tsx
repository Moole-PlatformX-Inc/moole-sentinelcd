import { describe, it, expect } from "vitest";
import { render, screen } from "@/test/utils";
import { SummaryCard } from "@/components/ui/summary-card";

describe("SummaryCard", () => {
    it("renders the title", () => {
        render(<SummaryCard title="Pipelines" value={42} />);
        expect(screen.getByText("Pipelines")).toBeInTheDocument();
    });

    it("renders the value", () => {
        render(<SummaryCard title="Pipelines" value={42} />);
        expect(screen.getByText("42")).toBeInTheDocument();
    });

    it("renders with string value", () => {
        render(<SummaryCard title="Status" value="Active" />);
        expect(screen.getByText("Active")).toBeInTheDocument();
    });

    it("renders description when provided", () => {
        render(<SummaryCard title="Active" value={5} description="Running now" />);
        expect(screen.getByText("Running now")).toBeInTheDocument();
    });

    it("does not render description when not provided", () => {
        const { container } = render(<SummaryCard title="Active" value={5} />);
        const paragraphs = container.querySelectorAll("p");
        expect(paragraphs.length).toBe(2); // title + value only
    });
});
