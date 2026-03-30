import { describe, it, expect } from "vitest";
import { render, screen } from "@/test/utils";
import { PageHeader } from "@/components/ui/page-header";

describe("PageHeader", () => {
    it("renders the title", () => {
        render(<PageHeader title="Pipelines" />);
        expect(screen.getByRole("heading", { level: 1 })).toHaveTextContent("Pipelines");
    });

    it("renders the description when provided", () => {
        render(<PageHeader title="Pipelines" description="Manage your CI/CD pipelines" />);
        expect(screen.getByText("Manage your CI/CD pipelines")).toBeInTheDocument();
    });

    it("does not render description when not provided", () => {
        const { container } = render(<PageHeader title="Pipelines" />);
        expect(container.querySelector("p")).toBeNull();
    });

    it("renders actions when provided", () => {
        render(<PageHeader title="Pipelines" actions={<button>Create</button>} />);
        expect(screen.getByRole("button", { name: "Create" })).toBeInTheDocument();
    });
});
