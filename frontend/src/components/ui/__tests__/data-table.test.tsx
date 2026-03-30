import { describe, it, expect } from "vitest";
import { render, screen } from "@/test/utils";
import { DataTable } from "@/components/ui/data-table";

const columns = [
    { key: "name", header: "Name" },
    { key: "status", header: "Status" },
];

describe("DataTable", () => {
    it("renders column headers", () => {
        render(<DataTable columns={columns} data={[]} />);
        expect(screen.getByText("Name")).toBeInTheDocument();
        expect(screen.getByText("Status")).toBeInTheDocument();
    });

    it("renders data rows", () => {
        const data = [{ name: "Pipeline A", status: "Active" }];
        render(<DataTable columns={columns} data={data} />);
        expect(screen.getByText("Pipeline A")).toBeInTheDocument();
        expect(screen.getByText("Active")).toBeInTheDocument();
    });

    it("renders empty message when no data", () => {
        render(<DataTable columns={columns} data={[]} />);
        expect(screen.getByText("No data available")).toBeInTheDocument();
    });

    it("renders custom empty message", () => {
        render(<DataTable columns={columns} data={[]} emptyMessage="Nothing here" />);
        expect(screen.getByText("Nothing here")).toBeInTheDocument();
    });
});
