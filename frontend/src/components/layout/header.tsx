"use client";

import { UserMenu } from "./user-menu";

/**
 * Top header bar for the dashboard shell.
 */
export function Header() {
    return (
        <header className="flex h-14 items-center justify-between border-b bg-card px-6">
            <div className="flex items-center gap-4">
                <h2 className="text-sm font-medium text-muted-foreground">
                    Continuous Delivery Platform
                </h2>
            </div>
            <UserMenu />
        </header>
    );
}
