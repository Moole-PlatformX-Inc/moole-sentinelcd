"use client";

import { useEffect, useState } from "react";
import { useAuth } from "@/lib/auth";
import {
    adminCreateOidcGroupMapping,
    adminDeleteOidcGroupMapping,
    adminListOidcGroupMappings,
    type OidcGroupRoleMapping,
} from "@/lib/api";
import { RoleGuard } from "@/components/auth/RoleGuard";

const ROLE_OPTIONS = ["DEVOPS_ENGINEER", "DEVELOPER", "VIEWER"] as const;

export default function GroupMappingsPage() {
    const { token } = useAuth();
    const [rows, setRows] = useState<OidcGroupRoleMapping[]>([]);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState<string | null>(null);
    const [saving, setSaving] = useState(false);
    const [externalGroupKey, setExternalGroupKey] = useState("");
    const [organizationId, setOrganizationId] = useState("");
    const [roleName, setRoleName] = useState<(typeof ROLE_OPTIONS)[number]>("DEVELOPER");

    async function refresh() {
        if (!token) return;
        const res = await adminListOidcGroupMappings(token);
        setRows(res.data ?? []);
    }

    useEffect(() => {
        let cancelled = false;
        async function load() {
            if (!token) return;
            setLoading(true);
            setError(null);
            try {
                await refresh();
            } catch (e) {
                if (!cancelled) {
                    setError(e instanceof Error ? e.message : "Failed to load mappings");
                }
            } finally {
                if (!cancelled) setLoading(false);
            }
        }
        load();
        return () => {
            cancelled = true;
        };
    }, [token]);

    async function handleAdd(e: React.FormEvent) {
        e.preventDefault();
        if (!token) return;
        setSaving(true);
        setError(null);
        try {
            const orgTrim = organizationId.trim();
            await adminCreateOidcGroupMapping(token, {
                externalGroupKey: externalGroupKey.trim(),
                roleName,
                organizationId: orgTrim === "" ? null : orgTrim,
            });
            setExternalGroupKey("");
            await refresh();
        } catch (err) {
            setError(err instanceof Error ? err.message : "Save failed");
        } finally {
            setSaving(false);
        }
    }

    async function handleDelete(id: string) {
        if (!token) return;
        setError(null);
        try {
            await adminDeleteOidcGroupMapping(token, id);
            await refresh();
        } catch (err) {
            setError(err instanceof Error ? err.message : "Delete failed");
        }
    }

    return (
        <RoleGuard>
            <div className="space-y-6">
                <div>
                    <h1 className="text-xl font-semibold">SSO group → role mappings</h1>
                    <p className="text-sm text-muted-foreground">
                        Map IdP group identifiers from the OIDC ID token to platform roles (
                        <span className="font-mono">DEVOPS_ENGINEER</span>,{" "}
                        <span className="font-mono">DEVELOPER</span>,{" "}
                        <span className="font-mono">VIEWER</span>
                        ). Configure claim name with environment variable{" "}
                        <span className="font-mono">APP_AUTH_OIDC_GROUPS_CLAIM</span> on auth-service.
                        Leave organization empty for a global mapping; per-org UUID applies when org context is wired into
                        login.
                    </p>
                </div>

                {error && (
                    <div
                        role="alert"
                        className="rounded-md border border-destructive/50 bg-destructive/10 p-3 text-sm text-destructive"
                    >
                        {error}
                    </div>
                )}

                <form onSubmit={handleAdd} className="space-y-3 rounded-lg border border-border/80 bg-card/40 p-4">
                    <div className="grid gap-3 md:grid-cols-3">
                        <label className="space-y-1 text-sm">
                            <span className="text-muted-foreground">External group key</span>
                            <input
                                className="w-full rounded-md border border-border bg-background px-3 py-2 text-foreground"
                                value={externalGroupKey}
                                onChange={(e) => setExternalGroupKey(e.target.value)}
                                placeholder="e.g. devops@yourdomain.com"
                                required
                            />
                            <span className="text-xs text-muted-foreground">Must match a value in the groups claim.</span>
                        </label>
                        <label className="space-y-1 text-sm">
                            <span className="text-muted-foreground">Organization ID (optional)</span>
                            <input
                                className="w-full rounded-md border border-border bg-background px-3 py-2 text-foreground"
                                value={organizationId}
                                onChange={(e) => setOrganizationId(e.target.value)}
                                placeholder="UUID or leave blank"
                            />
                        </label>
                        <label className="space-y-1 text-sm">
                            <span className="text-muted-foreground">Platform role</span>
                            <select
                                className="w-full rounded-md border border-border bg-background px-3 py-2 text-foreground"
                                value={roleName}
                                onChange={(e) =>
                                    setRoleName(e.target.value as (typeof ROLE_OPTIONS)[number])
                                }
                            >
                                {ROLE_OPTIONS.map((r) => (
                                    <option key={r} value={r}>
                                        {r}
                                    </option>
                                ))}
                            </select>
                        </label>
                    </div>
                    <button
                        type="submit"
                        disabled={saving}
                        className="rounded-md bg-primary px-4 py-2 text-sm font-medium text-primary-foreground disabled:opacity-50"
                    >
                        {saving ? "Saving…" : "Add mapping"}
                    </button>
                </form>

                {loading ? (
                    <div className="text-sm text-muted-foreground">Loading…</div>
                ) : (
                    <div className="overflow-x-auto rounded-lg border border-border/80">
                        <table className="min-w-full text-left text-sm">
                            <thead>
                                <tr className="border-b bg-card/60">
                                    <th className="px-3 py-2">Group key</th>
                                    <th className="px-3 py-2">Org ID</th>
                                    <th className="px-3 py-2">Role</th>
                                    <th className="px-3 py-2" />
                                </tr>
                            </thead>
                            <tbody>
                                {rows.length === 0 && (
                                    <tr>
                                        <td colSpan={4} className="px-3 py-4 text-muted-foreground">
                                            No mappings yet.
                                        </td>
                                    </tr>
                                )}
                                {rows.map((r) => (
                                    <tr key={r.id} className="border-b border-border/50">
                                        <td className="px-3 py-2 font-mono text-xs">{r.externalGroupKey}</td>
                                        <td className="px-3 py-2 font-mono text-xs">
                                            {r.organizationId ?? "—"}
                                        </td>
                                        <td className="px-3 py-2 font-mono text-xs">{r.roleName}</td>
                                        <td className="px-3 py-2 text-right">
                                            <button
                                                type="button"
                                                onClick={() => handleDelete(r.id)}
                                                className="text-xs text-destructive hover:underline"
                                            >
                                                Delete
                                            </button>
                                        </td>
                                    </tr>
                                ))}
                            </tbody>
                        </table>
                    </div>
                )}
            </div>
        </RoleGuard>
    );
}


<｜tool▁calls▁begin｜><｜tool▁call▁begin｜>
StrReplace