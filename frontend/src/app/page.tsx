import Link from "next/link";

/**
 * Home page of the Continuous Delivery Platform.
 * Displays a welcome message and platform status.
 */
export default function HomePage() {
    return (
        <main className="flex min-h-screen flex-col items-center justify-center p-24">
            <div className="text-center">
                <h1 className="text-4xl font-bold tracking-tight">
                    Continuous Delivery Platform
                </h1>
                <p className="mt-4 text-lg text-muted-foreground">
                    Ship with confidence. Deploy with speed.
                </p>
                <div
                    className="mt-8 inline-flex items-center rounded-full border px-4 py-2 text-sm"
                    role="status"
                >
                    <span className="mr-2 inline-block h-2 w-2 rounded-full bg-green-500" />
                    All systems operational
                </div>

                <div className="mt-8 flex flex-wrap items-center justify-center gap-3">
                    <Link
                        href="/dashboard"
                        className="rounded-md bg-primary px-4 py-2 text-sm font-medium text-primary-foreground"
                    >
                        Go to dashboard
                    </Link>
                    <Link
                        href="/login"
                        className="rounded-md border border-border px-4 py-2 text-sm font-medium"
                    >
                        Sign in
                    </Link>
                </div>
            </div>
        </main>
    );
}
