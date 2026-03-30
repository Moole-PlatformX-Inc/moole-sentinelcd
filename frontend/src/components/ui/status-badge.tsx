import { cn } from "@/lib/utils";

type StatusType = "success" | "warning" | "error" | "info" | "default";

interface StatusBadgeProps {
    status: StatusType;
    label: string;
}

const STATUS_STYLES: Record<StatusType, string> = {
    success:
        "bg-emerald-500/15 text-emerald-200 ring-1 ring-emerald-500/25",
    warning:
        "bg-amber-500/15 text-amber-200 ring-1 ring-amber-500/25",
    error: "bg-rose-500/15 text-rose-200 ring-1 ring-rose-500/25",
    info: "bg-sky-500/15 text-sky-200 ring-1 ring-sky-500/25",
    default: "bg-muted text-muted-foreground ring-1 ring-border",
};

/**
 * Colored status badge for indicating state.
 */
export function StatusBadge({ status, label }: StatusBadgeProps) {
    return (
        <span
            className={cn(
                "inline-flex items-center rounded-full px-2.5 py-0.5 text-xs font-medium",
                STATUS_STYLES[status],
            )}
        >
            {label}
        </span>
    );
}
