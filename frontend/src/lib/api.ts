import type { ApiResponse, LoginResponse, UserInfo } from "./types";

const API_BASE_URL =
    process.env.NEXT_PUBLIC_API_URL || "http://localhost:8080";

class ApiError extends Error {
    status: number;
    body: unknown;

    constructor(message: string, status: number, body: unknown) {
        super(message);
        this.name = "ApiError";
        this.status = status;
        this.body = body;
    }
}

async function request<T>(
    path: string,
    options: RequestInit = {},
): Promise<ApiResponse<T>> {
    const url = `${API_BASE_URL}${path}`;
    const headers: HeadersInit = {
        "Content-Type": "application/json",
        ...options.headers,
    };

    const response = await fetch(url, { ...options, headers });

    if (!response.ok) {
        const body = await response.json().catch(() => null);
        throw new ApiError(
            body?.message || response.statusText,
            response.status,
            body,
        );
    }

    return response.json();
}

/**
 * Authenticates a user and returns a JWT token.
 */
export async function login(
    email: string,
    password: string,
): Promise<ApiResponse<LoginResponse>> {
    return request<LoginResponse>("/api/v1/auth/login", {
        method: "POST",
        body: JSON.stringify({ email, password }),
    });
}

/**
 * Fetches the current user's profile.
 */
export async function getMe(token: string): Promise<ApiResponse<UserInfo>> {
    return request<UserInfo>("/api/v1/auth/me", {
        headers: { Authorization: `Bearer ${token}` },
    });
}

/**
 * Fetches the current user's permissions.
 */
export async function getPermissions(
    token: string,
): Promise<ApiResponse<string[]>> {
    return request<string[]>("/api/v1/auth/permissions", {
        headers: { Authorization: `Bearer ${token}` },
    });
}

/**
 * Fetches public authentication mode settings for the login screen.
 */
export async function getAuthSettings(): Promise<ApiResponse<any>> {
    return request<any>("/api/v1/auth/settings", {
        method: "GET",
    });
}

/**
 * Lists enabled Enterprise SSO (OIDC) providers.
 */
export async function getSsoProviders(): Promise<ApiResponse<any>> {
    return request<any[]>("/api/v1/auth/sso/providers", {
        method: "GET",
    });
}

export async function startOidc(
    providerName: string,
    redirectUri: string,
): Promise<ApiResponse<{ authorizationUrl: string }>> {
    return request<{ authorizationUrl: string }>(
        `/api/v1/auth/sso/oidc/start?redirectUri=${encodeURIComponent(redirectUri)}`,
        {
            method: "POST",
            body: JSON.stringify({ providerName }),
            headers: { "Content-Type": "application/json" },
        },
    );
}

export async function adminGetAuthSettings(token: string): Promise<ApiResponse<any>> {
    return request<any>("/api/v1/admin/auth-settings", {
        headers: { Authorization: `Bearer ${token}` },
        method: "GET",
    });
}

export async function adminUpdateAuthSettings(
    token: string,
    body: any,
): Promise<ApiResponse<void>> {
    return request<void>("/api/v1/admin/auth-settings", {
        headers: { Authorization: `Bearer ${token}` },
        method: "PUT",
        body: JSON.stringify(body),
    });
}

export async function adminGetOidcConfig(token: string): Promise<ApiResponse<any>> {
    return request<any>("/api/v1/admin/auth-settings/oidc", {
        headers: { Authorization: `Bearer ${token}` },
        method: "GET",
    });
}

export async function adminUpdateOidcConfig(
    token: string,
    body: any,
): Promise<ApiResponse<void>> {
    return request<void>("/api/v1/admin/auth-settings/oidc", {
        headers: { Authorization: `Bearer ${token}` },
        method: "PUT",
        body: JSON.stringify(body),
    });
}

export async function adminListUsers(token: string): Promise<ApiResponse<any[]>> {
    return request<any[]>("/api/v1/admin/users", {
        headers: { Authorization: `Bearer ${token}` },
        method: "GET",
    });
}

export type OidcGroupRoleMapping = {
    id: string;
    organizationId: string | null;
    externalGroupKey: string;
    roleName: string;
    createdAt: string;
    updatedAt: string;
};

export async function adminListOidcGroupMappings(
    token: string,
): Promise<ApiResponse<OidcGroupRoleMapping[]>> {
    return request<OidcGroupRoleMapping[]>("/api/v1/admin/oidc-group-mappings", {
        headers: { Authorization: `Bearer ${token}` },
        method: "GET",
    });
}

export async function adminCreateOidcGroupMapping(
    token: string,
    body: {
        organizationId?: string | null;
        externalGroupKey: string;
        roleName: string;
    },
): Promise<ApiResponse<OidcGroupRoleMapping>> {
    return request<OidcGroupRoleMapping>("/api/v1/admin/oidc-group-mappings", {
        headers: { Authorization: `Bearer ${token}` },
        method: "POST",
        body: JSON.stringify(body),
    });
}

export async function adminDeleteOidcGroupMapping(
    token: string,
    id: string,
): Promise<ApiResponse<null>> {
    return request<null>(`/api/v1/admin/oidc-group-mappings/${id}`, {
        headers: { Authorization: `Bearer ${token}` },
        method: "DELETE",
    });
}

export async function adminDisableLocalLogin(
    token: string,
    userId: string,
): Promise<ApiResponse<void>> {
    return request<void>(`/api/v1/admin/users/${userId}/disable-local-login`, {
        headers: { Authorization: `Bearer ${token}` },
        method: "POST",
    });
}


export { ApiError };
