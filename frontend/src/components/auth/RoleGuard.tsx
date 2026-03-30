"use client";

import type { ReactNode } from "react";
import { useAuth } from "@/lib/auth";

const DEFAULT_ROLES = ["PLATFORM_ADMIN"] as const;
type Role = (typeof DEFAULT_ROLES)[number] | "DEVOPS_ENGINEER" | "DEVELOPER" | "VIEWER";

export function RoleGuard({
    requiredRoles = DEFAULT_ROLES as unknown as Role[],
    children,
}: {
    requiredRoles?: Role[];
    children: ReactNode;
}) {
    const { user } = useAuth();

    const roles = (user?.roles ?? []) as Role[];
    const allowed = requiredRoles.some((r) => roles.includes(r));

    if (!allowed) {
        return (
            <div
                role="alert"
                className="rounded-md border border-destructive/50 bg-destructive/10 p-4 text-sm text-destructive"
            >
                Access denied.
            </div>
        );
    }

    return <>{children}</>;
}

