"use client";

import { useEffect, useState } from "react";
import { useAuth } from "@/lib/auth";
import { getAuthSettings, getSsoProviders, startOidc } from "@/lib/api";

/**
 * Login page supporting:
 * - Admin local username/password login
 * - Enterprise SSO (OIDC) login via auth broker
 */
export default function LoginPage() {
    const { login } = useAuth();

    const apiBaseUrl = process.env.NEXT_PUBLIC_API_URL || "http://localhost:8080";

    const [identifier, setIdentifier] = useState("");
    const [password, setPassword] = useState("");

    const [error, setError] = useState<string | null>(null);
    const [ssoError, setSsoError] = useState<string | null>(null);
    const [isSubmitting, setIsSubmitting] = useState(false);

    const [touched, setTouched] = useState({ identifier: false, password: false });

    const [isLoadingConfig, setIsLoadingConfig] = useState(true);
    const [adminLocalLoginEnabled, setAdminLocalLoginEnabled] = useState(false);
    const [enabledSsoProvider, setEnabledSsoProvider] = useState<string | null>(null);

    useEffect(() => {
        let cancelled = false;

        async function loadConfig() {
            setIsLoadingConfig(true);
            setError(null);
            setSsoError(null);

            try {
                const [settingsRes, providersRes] = await Promise.all([
                    getAuthSettings(),
                    getSsoProviders(),
                ]);

                if (cancelled) return;

                setAdminLocalLoginEnabled(!!settingsRes.data?.adminLocalLoginEnabled);
                const providers = (providersRes.data ?? []) as Array<any>;
                const enabled = providers.find((p) => p.enabled)?.providerName ?? null;
                setEnabledSsoProvider(enabled);
            } catch (e) {
                if (cancelled) return;
                setError(e instanceof Error ? e.message : "Failed to load auth config");
            } finally {
                if (!cancelled) setIsLoadingConfig(false);
            }
        }

        loadConfig();
        return () => {
            cancelled = true;
        };
    }, []);

    const identifierError =
        touched.identifier && !identifier.trim()
            ? "Email is required"
            : touched.identifier && identifier.trim().length > 255
                ? "Identifier too long"
                : null;

    const passwordError = touched.password && !password.trim() ? "Password is required" : null;

    const isFormValid =
        identifier.trim() !== "" && identifier.trim().length <= 255 && password.trim() !== "";

    async function handleSubmit(e: React.FormEvent) {
        e.preventDefault();
        setTouched({ identifier: true, password: true });

        if (!isFormValid) return;

        setIsSubmitting(true);
        setError(null);

        try {
            await login(identifier, password);
            window.location.href = "/dashboard";
        } catch (err) {
            setError(err instanceof Error ? err.message : "Login failed");
        } finally {
            setIsSubmitting(false);
        }
    }

    async function handleSsoStart(providerName: string) {
        setSsoError(null);
        setIsSubmitting(true);

        try {
            const callbackUiMode = `${apiBaseUrl}/api/v1/auth/sso/oidc/callback?ui=true`;
            const res = await startOidc(providerName, callbackUiMode);
            window.location.href = res.data.authorizationUrl;
        } catch (e) {
            setSsoError(e instanceof Error ? e.message : "Failed to start SSO");
        } finally {
            setIsSubmitting(false);
        }
    }

    return (
        <div className="w-full max-w-md space-y-8 rounded-xl border bg-card p-8 shadow-lg">
            <div className="text-center">
                <h1 className="text-2xl font-bold tracking-tight">Sign in</h1>
                <p className="mt-2 text-sm text-muted-foreground">
                    Enter your credentials to access the platform
                </p>
            </div>

            {isLoadingConfig && (
                <div className="text-sm text-muted-foreground">Loading auth settings…</div>
            )}

            {error && (
                <div
                    role="alert"
                    className="rounded-md border border-destructive/50 bg-destructive/10 p-3 text-sm text-destructive"
                >
                    {error}
                </div>
            )}

            <form onSubmit={handleSubmit} className="space-y-6" noValidate>
                {adminLocalLoginEnabled ? (
                    <>
                        <div className="space-y-2">
                            <label htmlFor="identifier" className="text-sm font-medium">
                                Email or Username
                            </label>
                            <input
                                id="identifier"
                                type="text"
                                autoComplete="username"
                                value={identifier}
                                onChange={(e) => setIdentifier(e.target.value)}
                                onBlur={() =>
                                    setTouched((t) => ({ ...t, identifier: true }))
                                }
                                className="flex h-10 w-full rounded-md border border-input bg-background px-3 py-2 text-sm ring-offset-background placeholder:text-muted-foreground focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring"
                                placeholder="you@example.com"
                            />
                            {identifierError && (
                                <p className="text-xs text-destructive" role="alert">
                                    {identifierError}
                                </p>
                            )}
                        </div>

                        <div className="space-y-2">
                            <label htmlFor="password" className="text-sm font-medium">
                                Password
                            </label>
                            <input
                                id="password"
                                type="password"
                                autoComplete="current-password"
                                value={password}
                                onChange={(e) => setPassword(e.target.value)}
                                onBlur={() => setTouched((t) => ({ ...t, password: true }))}
                                className="flex h-10 w-full rounded-md border border-input bg-background px-3 py-2 text-sm ring-offset-background placeholder:text-muted-foreground focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring"
                                placeholder="••••••••"
                            />
                            {passwordError && (
                                <p className="text-xs text-destructive" role="alert">
                                    {passwordError}
                                </p>
                            )}
                        </div>

                        <button
                            type="submit"
                            disabled={isSubmitting}
                            className="inline-flex h-10 w-full items-center justify-center rounded-md bg-primary px-4 py-2 text-sm font-medium text-primary-foreground ring-offset-background transition-colors hover:bg-primary/90 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring disabled:pointer-events-none disabled:opacity-50"
                        >
                            {isSubmitting ? "Signing in…" : "Admin Login"}
                        </button>
                    </>
                ) : (
                    <div className="rounded-md border border-muted bg-muted/30 p-3 text-sm text-muted-foreground">
                        Admin local login is disabled. Please use Enterprise SSO.
                    </div>
                )}
            </form>

            {enabledSsoProvider && (
                <div className="space-y-3 rounded-md border border-muted bg-muted/20 p-3">
                    <div className="text-sm font-medium">Enterprise SSO</div>
                    <div className="text-xs text-muted-foreground">
                        Use your organization identity provider to sign in.
                    </div>
                    <button
                        type="button"
                        onClick={() => enabledSsoProvider && handleSsoStart(enabledSsoProvider)}
                        disabled={isSubmitting}
                        className="inline-flex h-10 w-full items-center justify-center rounded-md border bg-background px-4 py-2 text-sm font-medium hover:bg-accent disabled:pointer-events-none disabled:opacity-50"
                    >
                        Sign in with Enterprise SSO
                    </button>
                    {ssoError && (
                        <div
                            role="alert"
                            className="rounded-md border border-destructive/50 bg-destructive/10 p-3 text-sm text-destructive"
                        >
                            {ssoError}
                        </div>
                    )}
                </div>
            )}
        </div>
    );
}
