"use client";

import { AuthProvider, RouteGuard } from "@/lib/auth";
import { Sidebar } from "@/components/layout/sidebar";
import { Header } from "@/components/layout/header";

/**
 * Dashboard layout with left sidebar and top header.
 * Protected by RouteGuard — redirects to login if unauthenticated.
 */
export default function DashboardLayout({
    children,
}: {
    children: React.ReactNode;
}) {
    return (
        <AuthProvider>
            <RouteGuard>
                <div className="flex h-screen overflow-hidden bg-background">
                    <Sidebar />
                    <div className="flex flex-1 flex-col overflow-hidden">
                        <Header />
                        <main className="flex-1 overflow-y-auto p-6 md:p-8">{children}</main>
                    </div>
                </div>
            </RouteGuard>
        </AuthProvider>
    );
}
