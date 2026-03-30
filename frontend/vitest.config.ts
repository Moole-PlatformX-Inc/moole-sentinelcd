import { defineConfig } from "vitest/config";
import react from "@vitejs/plugin-react";
import path from "path";

export default defineConfig({
    plugins: [react()],
    test: {
        globals: true,
        environment: "jsdom",
        setupFiles: ["./src/test/setup.ts"],
        include: ["src/**/*.{test,spec}.{ts,tsx}"],
        coverage: {
            provider: "v8",
            reporter: ["text", "json", "html", "lcov"],
            include: ["src/**/*.{ts,tsx}"],
            exclude: [
                "src/test/**",
                "src/**/__tests__/**",
                "src/**/*.d.ts",
                "src/**/types.ts",
                "src/app/layout.tsx",
                "src/app/(auth)/layout.tsx",
                "src/app/(dashboard)/layout.tsx",
                "src/lib/api.ts",
            ],
            thresholds: {
                lines: 80,
                branches: 80,
                functions: 80,
                statements: 80,
            },
        },
    },
    resolve: {
        alias: {
            "@": path.resolve(__dirname, "./src"),
        },
    },
});
