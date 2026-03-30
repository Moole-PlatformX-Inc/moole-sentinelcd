interface ErrorStateProps {
    title?: string;
    message: string;
    onRetry?: () => void;
}

/**
 * Error state display with optional retry button.
 */
export function ErrorState({
    title = "Something went wrong",
    message,
    onRetry,
}: ErrorStateProps) {
    return (
        <div
            className="flex flex-col items-center justify-center rounded-lg border border-destructive/50 bg-destructive/5 p-12 text-center"
            role="alert"
        >
            <div className="text-4xl">⚠️</div>
            <h3 className="mt-4 text-lg font-semibold text-destructive">{title}</h3>
            <p className="mt-2 max-w-sm text-sm text-muted-foreground">{message}</p>
            {onRetry && (
                <button
                    onClick={onRetry}
                    className="mt-6 inline-flex h-9 items-center rounded-md border px-4 text-sm font-medium hover:bg-accent"
                >
                    Try again
                </button>
            )}
        </div>
    );
}
