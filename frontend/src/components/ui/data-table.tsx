interface Column {
    key: string;
    header: string;
}

interface DataTableProps {
    columns: Column[];
    data: Record<string, React.ReactNode>[];
    emptyMessage?: string;
}

/**
 * Reusable data table shell with column headers and row rendering.
 */
export function DataTable({
    columns,
    data,
    emptyMessage = "No data available",
}: DataTableProps) {
    return (
        <div className="overflow-hidden rounded-lg border">
            <table className="w-full text-sm">
                <thead className="border-b bg-muted/50">
                    <tr>
                        {columns.map((col) => (
                            <th
                                key={col.key}
                                className="px-4 py-3 text-left font-medium text-muted-foreground"
                            >
                                {col.header}
                            </th>
                        ))}
                    </tr>
                </thead>
                <tbody>
                    {data.length === 0 ? (
                        <tr>
                            <td
                                colSpan={columns.length}
                                className="px-4 py-8 text-center text-muted-foreground"
                            >
                                {emptyMessage}
                            </td>
                        </tr>
                    ) : (
                        data.map((row, i) => (
                            <tr key={i} className="border-b last:border-b-0 hover:bg-muted/50">
                                {columns.map((col) => (
                                    <td key={col.key} className="px-4 py-3">
                                        {row[col.key]}
                                    </td>
                                ))}
                            </tr>
                        ))
                    )}
                </tbody>
            </table>
        </div>
    );
}
