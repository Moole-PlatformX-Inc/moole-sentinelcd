import { describe, it, expect } from "vitest";
import { render, screen } from "@/test/utils";
import HomePage from "@/app/page";

describe("HomePage", () => {
    it("renders the heading", () => {
        render(<HomePage />);
        expect(
            screen.getByRole("heading", { level: 1 }),
        ).toHaveTextContent("Continuous Delivery Platform");
    });

    it("renders the tagline", () => {
        render(<HomePage />);
        expect(
            screen.getByText("Ship with confidence. Deploy with speed."),
        ).toBeInTheDocument();
    });

    it("renders the status indicator", () => {
        render(<HomePage />);
        const status = screen.getByRole("status");
        expect(status).toHaveTextContent("All systems operational");
    });

    it("renders the main landmark", () => {
        render(<HomePage />);
        expect(screen.getByRole("main")).toBeInTheDocument();
    });
});
