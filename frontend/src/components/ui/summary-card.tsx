import { cn } from "@/lib/utils";

interface SummaryCardProps {
    title: string;
    value: string | number;
    description?: string;
    className?: string;
}

/**
 * Metric summary card displaying a title, value, and description.
 */
export function SummaryCard({
    title,
    value,
    description,
    className,
}: SummaryCardProps) {
    return (
        <div
            className={cn(
                "rounded-lg border bg-card p-6 shadow-sm",
                className,
            )}
        >
            <p className="text-sm font-medium text-muted-foreground">{title}</p>
            <p className="mt-2 text-3xl font-bold">{value}</p>
            {description && (
                <p className="mt-1 text-xs text-muted-foreground">{description}</p>
            )}
        </div>
    );
}
