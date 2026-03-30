import { describe, it, expect } from "vitest";
import { render, screen } from "@/test/utils";
import { EmptyState } from "@/components/ui/empty-state";

describe("EmptyState", () => {
    it("renders the title", () => {
        render(<EmptyState title="No pipelines" />);
        expect(screen.getByText("No pipelines")).toBeInTheDocument();
    });

    it("renders description when provided", () => {
        render(<EmptyState title="Empty" description="Create your first item" />);
        expect(screen.getByText("Create your first item")).toBeInTheDocument();
    });

    it("renders action when provided", () => {
        render(<EmptyState title="Empty" action={<button>Create</button>} />);
        expect(screen.getByRole("button", { name: "Create" })).toBeInTheDocument();
    });

    it("does not render description when not provided", () => {
        const { container } = render(<EmptyState title="Empty" />);
        const paragraphs = container.querySelectorAll("p");
        expect(paragraphs.length).toBe(0);
    });
});
