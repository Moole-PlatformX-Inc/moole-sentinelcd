"use client";

import { useAuth } from "@/lib/auth";
import { cn } from "@/lib/utils";

type Role = "PLATFORM_ADMIN" | "DEVOPS_ENGINEER" | "DEVELOPER" | "VIEWER";

const NAV_ITEMS: Array<{
    label: string;
    href: string;
    icon: string;
    roles?: Role[];
}> = [
    { label: "Dashboard", href: "/dashboard", icon: "📊", roles: ["PLATFORM_ADMIN", "DEVOPS_ENGINEER", "DEVELOPER", "VIEWER"] },
    { label: "Organizations", href: "/orgs", icon: "🏢", roles: ["PLATFORM_ADMIN", "DEVOPS_ENGINEER"] },
    { label: "Discovery", href: "/discovery", icon: "🔭", roles: ["PLATFORM_ADMIN", "DEVOPS_ENGINEER", "DEVELOPER", "VIEWER"] },
    { label: "Repositories", href: "/repos", icon: "📚", roles: ["PLATFORM_ADMIN", "DEVOPS_ENGINEER", "DEVELOPER", "VIEWER"] },
    { label: "Runtime", href: "/runtime", icon: "🧭", roles: ["PLATFORM_ADMIN", "DEVOPS_ENGINEER", "DEVELOPER", "VIEWER"] },
    { label: "Auth Settings", href: "/settings/auth", icon: "🔐", roles: ["PLATFORM_ADMIN"] },
    { label: "SSO group roles", href: "/settings/group-mappings", icon: "🧩", roles: ["PLATFORM_ADMIN"] },
    { label: "Users", href: "/settings/users", icon: "👤", roles: ["PLATFORM_ADMIN"] },
] as const;

/**
 * Left sidebar navigation for the dashboard shell.
 */
export function Sidebar() {
    const { user } = useAuth();
    const roles = (user?.roles ?? []) as Role[];
    const allowed = NAV_ITEMS.filter((i) =>
        !i.roles ? true : i.roles.some((r) => roles.includes(r)),
    );

    return (
        <aside
            className="flex h-full w-64 flex-col border-r border-border/80 bg-card/95 backdrop-blur-md"
            aria-label="Main navigation"
        >
            <div className="flex h-14 items-center border-b border-border/60 px-4">
                <span className="bg-gradient-to-r from-amber-200 to-rose-200 bg-clip-text text-lg font-semibold tracking-tight text-transparent">
                    CD Platform
                </span>
            </div>
            <nav className="flex-1 space-y-1 p-3">
                {allowed.map((item) => (
                    <a
                        key={item.href}
                        href={item.href}
                        className={cn(
                            "flex items-center gap-3 rounded-lg px-3 py-2 text-sm font-medium",
                            "text-muted-foreground transition-colors",
                            "hover:bg-primary/10 hover:text-primary",
                        )}
                    >
                        <span>{item.icon}</span>
                        {item.label}
                    </a>
                ))}
            </nav>
        </aside>
    );
}
