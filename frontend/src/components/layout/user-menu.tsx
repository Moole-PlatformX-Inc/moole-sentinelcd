"use client";

import { useState } from "react";
import { useAuth } from "@/lib/auth";

/**
 * User menu dropdown with profile info and sign out action.
 */
export function UserMenu() {
    const { user, logout } = useAuth();
    const [isOpen, setIsOpen] = useState(false);

    if (!user) return null;

    const initials = user.fullName
        .split(" ")
        .map((n) => n[0])
        .join("")
        .toUpperCase()
        .slice(0, 2);

    return (
        <div className="relative">
            <button
                onClick={() => setIsOpen(!isOpen)}
                className="flex items-center gap-2 rounded-md px-3 py-1.5 text-sm hover:bg-accent"
                aria-label="User menu"
                aria-expanded={isOpen}
            >
                <span className="flex h-8 w-8 items-center justify-center rounded-full bg-primary text-xs font-medium text-primary-foreground">
                    {initials}
                </span>
                <span className="hidden md:inline-block">{user.fullName}</span>
            </button>

            {isOpen && (
                <div
                    className="absolute right-0 mt-1 w-56 rounded-md border bg-card shadow-lg"
                    role="menu"
                >
                    <div className="border-b px-4 py-3">
                        <p className="text-sm font-medium">{user.fullName}</p>
                        <p className="text-xs text-muted-foreground">{user.email}</p>
                    </div>
                    <div className="p-1">
                        <button
                            onClick={() => {
                                logout();
                                window.location.href = "/login";
                            }}
                            className="flex w-full items-center rounded-sm px-3 py-2 text-sm text-destructive hover:bg-accent"
                            role="menuitem"
                        >
                            Sign out
                        </button>
                    </div>
                </div>
            )}
        </div>
    );
}
