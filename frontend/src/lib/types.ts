/** Types shared across the frontend application. */

export interface UserInfo {
    id: string;
    email: string;
    fullName: string;
    roles: string[];
}

export interface LoginResponse {
    token: string;
    tokenType: string;
    expiresIn: number;
}

export interface ApiResponse<T> {
    success: boolean;
    data: T;
    message: string | null;
    timestamp: string;
}

export interface ApiError {
    status: number;
    error: string;
    message: string;
    path: string;
    fieldErrors?: { field: string; message: string; rejectedValue: unknown }[];
}
