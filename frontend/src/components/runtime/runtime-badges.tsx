"use client";

import { StatusBadge } from "@/components/ui/status-badge";
import type { HealthStatus, SyncStatus } from "@/lib/runtime-api";

export function HealthBadge({ health }: { health: HealthStatus }) {
    const kind =
        health === "HEALTHY"
            ? "success"
            : health === "UNHEALTHY"
              ? "error"
              : health === "DEGRADED"
                ? "warning"
                : "default";
    return <StatusBadge status={kind} label={health} />;
}

export function SyncBadge({ sync }: { sync: SyncStatus }) {
    const kind =
        sync === "SYNCED"
            ? "success"
            : sync === "OUT_OF_SYNC"
              ? "warning"
              : "default";
    return <StatusBadge status={kind} label={sync} />;
}

