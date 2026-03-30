"use client";

import { useEffect, useState } from "react";
import { useAuth } from "@/lib/auth";
import { adminDisableLocalLogin, adminListUsers } from "@/lib/api";
import { RoleGuard } from "@/components/auth/RoleGuard";

type AdminUser = {
    id: string;
    email: string;
    fullName: string;
    roles: string[];
    enabled: boolean;
    localLoginEnabled: boolean;
    linkedIdentityProvider: string | null;
    linkedIdentityType: string | null;
    linkedIdentityEmail: string | null;
    linkedEmailVerified: boolean;
};

export default function UsersSettingsPage() {
    const { token } = useAuth();

    const [users, setUsers] = useState<AdminUser[]>([]);
    const [loading, setLoading] = useState(true);
    const [savingUserId, setSavingUserId] = useState<string | null>(null);
    const [error, setError] = useState<string | null>(null);

    useEffect(() => {
        let cancelled = false;

        async function load() {
            if (!token) return;
            setLoading(true);
            setError(null);
            try {
                const res = await adminListUsers(token);
                if (cancelled) return;
                setUsers((res.data ?? []) as AdminUser[]);
            } catch (e) {
                if (cancelled) return;
                setError(e instanceof Error ? e.message : "Failed to load users");
            } finally {
                if (!cancelled) setLoading(false);
            }
        }

        load();
        return () => {
            cancelled = true;
        };
    }, [token]);

    async function handleDisableLocalLogin(userId: string) {
        if (!token) return;
        setSavingUserId(userId);
        setError(null);
        try {
            await adminDisableLocalLogin(token, userId);
            const res = await adminListUsers(token);
            setUsers((res.data ?? []) as AdminUser[]);
        } catch (e) {
            setError(e instanceof Error ? e.message : "Failed to disable local login");
        } finally {
            setSavingUserId(null);
        }
    }

    return (
        <RoleGuard>
            <div className="space-y-6">
                <div>
                    <h1 className="text-xl font-semibold">User Management</h1>
                    <p className="text-sm text-muted-foreground">
                        Manage platform users, roles, and external identity links.
                    </p>
                </div>

                {error && (
                    <div role="alert" className="rounded-md border border-destructive/50 bg-destructive/10 p-3 text-sm text-destructive">
                        {error}
                    </div>
                )}

                {loading ? (
                    <div className="text-sm text-muted-foreground">Loading…</div>
                ) : (
                    <div className="space-y-3">
                        <div className="overflow-x-auto">
                            <table className="min-w-full text-left text-sm">
                                <thead>
                                    <tr className="border-b">
                                        <th className="px-3 py-2">Email</th>
                                        <th className="px-3 py-2">Roles</th>
                                        <th className="px-3 py-2">Local Login</th>
                                        <th className="px-3 py-2">Linked Identity</th>
                                        <th className="px-3 py-2">Actions</th>
                                    </tr>
                                </thead>
                                <tbody>
                                    {users.map((u) => (
                                        <tr key={u.id} className="border-b">
                                            <td className="px-3 py-2">
                                                <div className="font-medium">{u.email}</div>
                                                <div className="text-xs text-muted-foreground">{u.fullName}</div>
                                            </td>
                                            <td className="px-3 py-2">{u.roles.join(", ")}</td>
                                            <td className="px-3 py-2">{u.localLoginEnabled ? "Enabled" : "Disabled"}</td>
                                            <td className="px-3 py-2">
                                                {u.linkedIdentityProvider ? (
                                                    <div className="text-xs">
                                                        {u.linkedIdentityProvider}
                                                    </div>
                                                ) : (
                                                    <span className="text-muted-foreground">None</span>
                                                )}
                                            </td>
                                            <td className="px-3 py-2">
                                                <button
                                                    type="button"
                                                    disabled={!u.localLoginEnabled || savingUserId === u.id}
                                                    onClick={() => handleDisableLocalLogin(u.id)}
                                                    className="rounded-md border px-3 py-1 text-xs hover:bg-accent disabled:opacity-50 disabled:pointer-events-none"
                                                >
                                                    Disable Local Login
                                                </button>
                                            </td>
                                        </tr>
                                    ))}
                                    {users.length === 0 && (
                                        <tr>
                                            <td colSpan={5} className="px-3 py-6 text-center text-muted-foreground">
                                                No users found.
                                            </td>
                                        </tr>
                                    )}
                                </tbody>
                            </table>
                        </div>
                    </div>
                )}
            </div>
        </RoleGuard>
    );
}

