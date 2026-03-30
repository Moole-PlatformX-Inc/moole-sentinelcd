"use client";

import { useEffect } from "react";
import { useRouter } from "next/navigation";

function getTokenFromHash(): string | null {
    if (typeof window === "undefined") return null;
    const hash = window.location.hash || "";
    if (!hash.startsWith("#")) return null;
    const params = new URLSearchParams(hash.slice(1));
    return params.get("token");
}

export default function SsoCallbackPage() {
    const router = useRouter();

    useEffect(() => {
        const token = getTokenFromHash();
        if (token) {
            localStorage.setItem("cdplatform_token", token);
        }
        router.replace("/dashboard");
    }, [router]);

    return (
        <div className="min-h-screen flex items-center justify-center bg-background text-foreground">
            Redirecting...
        </div>
    );
}

