interface LoadingStateProps {
    message?: string;
}

/**
 * Loading spinner with optional message.
 */
export function LoadingState({
    message = "Loading…",
}: LoadingStateProps) {
    return (
        <div className="flex flex-col items-center justify-center p-12" role="status">
            <div className="h-8 w-8 animate-spin rounded-full border-4 border-primary border-t-transparent" />
            <p className="mt-4 text-sm text-muted-foreground">{message}</p>
        </div>
    );
}
