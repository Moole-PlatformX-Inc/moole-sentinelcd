"use client";

import { cn } from "@/lib/utils";

export function Modal({
    open,
    title,
    description,
    children,
    onClose,
}: {
    open: boolean;
    title: string;
    description?: string;
    children: React.ReactNode;
    onClose: () => void;
}) {
    if (!open) return null;
    return (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4">
            <div className="w-full max-w-2xl rounded-lg border bg-background shadow-lg">
                <div className="flex items-start justify-between gap-4 border-b p-4">
                    <div>
                        <h2 className="text-lg font-semibold">{title}</h2>
                        {description ? (
                            <p className="mt-1 text-sm text-muted-foreground">{description}</p>
                        ) : null}
                    </div>
                    <button
                        type="button"
                        onClick={onClose}
                        className={cn(
                            "rounded-md border px-2 py-1 text-sm",
                            "hover:bg-muted",
                        )}
                        aria-label="Close"
                    >
                        ✕
                    </button>
                </div>
                <div className="p-4">{children}</div>
            </div>
        </div>
    );
}

