"use client";

import { useEffect, useState } from "react";
import { useAuth } from "@/lib/auth";
import {
    adminGetAuthSettings,
    adminGetOidcConfig,
    adminUpdateAuthSettings,
    adminUpdateOidcConfig,
} from "@/lib/api";
import { RoleGuard } from "@/components/auth/RoleGuard";

type AuthSettingsForm = {
    adminLocalLoginEnabled: boolean;
    enterpriseSsoEnabled: boolean;
    oidcEnabled: boolean;
    identityPlatformEnabled: boolean;
    enforceSsoForNonAdmin: boolean;
};

type OidcProviderConfigForm = {
    providerName: string;
    clientId: string;
    clientSecretRef: string;
    issuerUri: string;
    authorizationUri: string;
    tokenUri: string;
    jwksUri: string;
    userinfoUri: string;
    scopes: string; // comma-separated
    hostedDomain: string;
    enabled: boolean;
};

const DEFAULT_AUTH_SETTINGS: AuthSettingsForm = {
    adminLocalLoginEnabled: false,
    enterpriseSsoEnabled: false,
    oidcEnabled: false,
    identityPlatformEnabled: false,
    enforceSsoForNonAdmin: true,
};

const DEFAULT_OIDC: OidcProviderConfigForm = {
    providerName: "google-cloud-identity-platform",
    clientId: "",
    clientSecretRef: "",
    issuerUri: "",
    authorizationUri: "",
    tokenUri: "",
    jwksUri: "",
    userinfoUri: "",
    scopes: "openid,email",
    hostedDomain: "",
    enabled: true,
};

export default function AuthSettingsPage() {
    const { token } = useAuth();
    const [isLoading, setIsLoading] = useState(true);
    const [saving, setSaving] = useState(false);

    const [authSettings, setAuthSettings] = useState<AuthSettingsForm>(DEFAULT_AUTH_SETTINGS);
    const [oidc, setOidc] = useState<OidcProviderConfigForm>(DEFAULT_OIDC);

    const [error, setError] = useState<string | null>(null);
    const [ssoMethod, setSsoMethod] = useState<"oidc" | "saml">("oidc");

    useEffect(() => {
        let cancelled = false;

        async function load() {
            if (!token) return;
            setIsLoading(true);
            setError(null);
            try {
                const [settingsRes, oidcRes] = await Promise.all([
                    adminGetAuthSettings(token),
                    adminGetOidcConfig(token),
                ]);
                if (cancelled) return;

                setAuthSettings({
                    adminLocalLoginEnabled: !!settingsRes.data.adminLocalLoginEnabled,
                    enterpriseSsoEnabled: !!settingsRes.data.enterpriseSsoEnabled,
                    oidcEnabled: !!settingsRes.data.oidcEnabled,
                    identityPlatformEnabled: !!settingsRes.data.identityPlatformEnabled,
                    enforceSsoForNonAdmin: !!settingsRes.data.enforceSsoForNonAdmin,
                });

                const cfg = oidcRes.data ?? {};
                setOidc({
                    providerName: cfg.providerName ?? DEFAULT_OIDC.providerName,
                    clientId: cfg.clientId ?? "",
                    clientSecretRef: cfg.clientSecretRef ?? "",
                    issuerUri: cfg.issuerUri ?? "",
                    authorizationUri: cfg.authorizationUri ?? "",
                    tokenUri: cfg.tokenUri ?? "",
                    jwksUri: cfg.jwksUri ?? "",
                    userinfoUri: cfg.userinfoUri ?? "",
                    scopes: Array.isArray(cfg.scopes) ? cfg.scopes.join(",") : cfg.scopes?.toString?.() ?? DEFAULT_OIDC.scopes,
                    hostedDomain: cfg.hostedDomain ?? "",
                    enabled: !!cfg.enabled,
                });
            } catch (e) {
                if (cancelled) return;
                setError(e instanceof Error ? e.message : "Failed to load auth settings");
            } finally {
                if (!cancelled) setIsLoading(false);
            }
        }

        load();
        return () => {
            cancelled = true;
        };
    }, [token]);

    async function handleSave() {
        if (!token) return;
        setSaving(true);
        setError(null);

        try {
            await adminUpdateAuthSettings(token, authSettings);

            const scopes = oidc.scopes
                .split(",")
                .map((s) => s.trim())
                .filter(Boolean);
            await adminUpdateOidcConfig(token, {
                ...oidc,
                scopes,
            });

            window.location.href = "/settings/auth";
        } catch (e) {
            setError(e instanceof Error ? e.message : "Failed to save auth settings");
        } finally {
            setSaving(false);
        }
    }

    return (
        <RoleGuard>
            <div className="space-y-6">
                <div>
                    <h1 className="text-xl font-semibold">Authentication</h1>
                    <p className="text-sm text-muted-foreground">
                        Configure local admin login and Enterprise SSO (OIDC).
                    </p>
                </div>

                {error && (
                    <div role="alert" className="rounded-md border border-destructive/50 bg-destructive/10 p-3 text-sm text-destructive">
                        {error}
                    </div>
                )}

                {isLoading ? (
                    <div className="text-sm text-muted-foreground">Loading…</div>
                ) : (
                    <>
                        {error === "OIDC provider not configured" && (
                            <div className="rounded-md border border-amber-500/40 bg-amber-500/10 p-3 text-sm text-amber-200">
                                OIDC provider not configured yet. Fill the provider fields below and click{" "}
                                <span className="font-medium">Save Settings</span>. Also ensure{" "}
                                <span className="font-medium">Enable enterprise SSO</span> and{" "}
                                <span className="font-medium">Enable OIDC broker</span> are enabled.
                            </div>
                        )}
                        <section className="space-y-4 rounded-md border p-4">
                            <div className="space-y-1">
                                <h2 className="text-sm font-medium">Authentication Mode</h2>
                                <p className="text-xs text-muted-foreground">
                                    Configure local admin login and Enterprise SSO. Provider configuration is nested
                                    under Enterprise SSO.
                                </p>
                            </div>

                            <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
                                <div className="space-y-3 rounded-md border border-muted p-3">
                                    <div className="text-sm font-medium">Admin local login</div>
                                    <label className="flex items-center gap-2 text-sm">
                                        <input
                                            type="checkbox"
                                            checked={authSettings.adminLocalLoginEnabled}
                                            onChange={(e) =>
                                                setAuthSettings((prev) => ({
                                                    ...prev,
                                                    adminLocalLoginEnabled: e.target.checked,
                                                }))
                                            }
                                        />
                                        Enable admin local login
                                    </label>
                                    <div className="text-xs text-muted-foreground">
                                        Only <span className="font-medium">PLATFORM_ADMIN</span> users can use local
                                        password login.
                                    </div>
                                </div>

                                <div className="space-y-3 rounded-md border border-muted p-3">
                                    <div className="text-sm font-medium">Enterprise SSO</div>
                                    <label className="flex items-center gap-2 text-sm">
                                        <input
                                            type="checkbox"
                                            checked={authSettings.enterpriseSsoEnabled}
                                            onChange={(e) =>
                                                setAuthSettings((prev) => ({
                                                    ...prev,
                                                    enterpriseSsoEnabled: e.target.checked,
                                                }))
                                            }
                                        />
                                        Enable enterprise SSO
                                    </label>

                                    {authSettings.enterpriseSsoEnabled ? (
                                        <div className="space-y-2">
                                            <div className="text-xs text-muted-foreground">
                                                Select the SSO method. (SAML will be added later.)
                                            </div>
                                            <div className="flex flex-wrap gap-2">
                                                <button
                                                    type="button"
                                                    onClick={() => setSsoMethod("oidc")}
                                                    className={`h-9 rounded-md border px-3 text-sm ${
                                                        ssoMethod === "oidc"
                                                            ? "bg-primary text-primary-foreground"
                                                            : "bg-background hover:bg-accent"
                                                    }`}
                                                >
                                                    OIDC
                                                </button>
                                                <button
                                                    type="button"
                                                    disabled
                                                    className="h-9 cursor-not-allowed rounded-md border bg-muted/40 px-3 text-sm text-muted-foreground"
                                                    title="SAML is not implemented yet"
                                                >
                                                    SAML (coming soon)
                                                </button>
                                            </div>

                                            <div className="grid grid-cols-1 gap-2 sm:grid-cols-2">
                                                <label className="flex items-center gap-2 text-sm">
                                                    <input
                                                        type="checkbox"
                                                        checked={authSettings.oidcEnabled}
                                                        disabled={ssoMethod !== "oidc"}
                                                        onChange={(e) =>
                                                            setAuthSettings((prev) => ({
                                                                ...prev,
                                                                oidcEnabled: e.target.checked,
                                                            }))
                                                        }
                                                    />
                                                    Enable OIDC
                                                </label>
                                                <label className="flex items-center gap-2 text-sm">
                                                    <input
                                                        type="checkbox"
                                                        checked={authSettings.identityPlatformEnabled}
                                                        disabled={ssoMethod !== "oidc"}
                                                        onChange={(e) =>
                                                            setAuthSettings((prev) => ({
                                                                ...prev,
                                                                identityPlatformEnabled: e.target.checked,
                                                            }))
                                                        }
                                                    />
                                                    Enable OIDC broker
                                                </label>
                                            </div>

                                            <label className="flex items-center gap-2 text-sm">
                                                <input
                                                    type="checkbox"
                                                    checked={authSettings.enforceSsoForNonAdmin}
                                                    onChange={(e) =>
                                                        setAuthSettings((prev) => ({
                                                            ...prev,
                                                            enforceSsoForNonAdmin: e.target.checked,
                                                        }))
                                                    }
                                                />
                                                Enforce SSO for non-admin
                                            </label>
                                        </div>
                                    ) : (
                                        <div className="text-xs text-muted-foreground">
                                            Enterprise SSO is disabled. Users will rely on local login (admins only) or
                                            other methods.
                                        </div>
                                    )}
                                </div>
                            </div>
                        </section>

                        {authSettings.enterpriseSsoEnabled && ssoMethod === "oidc" && authSettings.oidcEnabled && (
                            <section className="space-y-3 rounded-md border p-4">
                                <div className="space-y-1">
                                    <h2 className="text-sm font-medium">OIDC Provider Configuration</h2>
                                    <p className="text-xs text-muted-foreground">
                                        Configure the OIDC provider used for Enterprise SSO.
                                    </p>
                                </div>
                                <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
                                    {[
                                        ["providerName", "Provider Name"],
                                        ["clientId", "Client ID"],
                                        ["clientSecretRef", "Client Secret Ref"],
                                        ["issuerUri", "Issuer URI"],
                                        ["authorizationUri", "Authorization URI"],
                                        ["tokenUri", "Token URI"],
                                        ["jwksUri", "JWKS URI"],
                                        ["userinfoUri", "Userinfo URI"],
                                        ["hostedDomain", "Hosted Domain"],
                                    ].map(([key, label]) => (
                                        <label key={key} className="flex flex-col gap-1 text-sm">
                                            {label}
                                            <input
                                                value={(oidc as any)[key]}
                                                onChange={(e) =>
                                                    setOidc((prev) => ({
                                                        ...prev,
                                                        [key]: e.target.value,
                                                    }))
                                                }
                                                className="h-9 rounded-md border border-input bg-background px-2 text-foreground placeholder:text-muted-foreground"
                                            />
                                        </label>
                                    ))}

                                    <label className="flex flex-col gap-1 text-sm">
                                        Scopes (comma-separated)
                                        <input
                                            value={oidc.scopes}
                                            onChange={(e) => setOidc((prev) => ({ ...prev, scopes: e.target.value }))}
                                            className="h-9 rounded-md border border-input bg-background px-2 text-foreground placeholder:text-muted-foreground"
                                        />
                                    </label>

                                    <label className="flex items-center gap-2 text-sm">
                                        <input
                                            type="checkbox"
                                            checked={oidc.enabled}
                                            onChange={(e) => setOidc((prev) => ({ ...prev, enabled: e.target.checked }))}
                                        />
                                        Provider Enabled
                                    </label>
                                </div>
                            </section>
                        )}

                        <div className="flex gap-3">
                            <button
                                type="button"
                                disabled={saving}
                                onClick={handleSave}
                                className="inline-flex h-10 items-center justify-center rounded-md bg-primary px-4 text-sm font-medium text-primary-foreground disabled:opacity-50"
                            >
                                {saving ? "Saving…" : "Save Settings"}
                            </button>
                        </div>
                    </>
                )}
            </div>
        </RoleGuard>
    );
}

