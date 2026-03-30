package com.sentinelcd.runtime.dto;

import com.sentinelcd.runtime.model.HealthStatus;
import com.sentinelcd.runtime.model.SyncStatus;
import java.time.Instant;
import java.util.UUID;

public record RuntimeAppDetailResponse(
    UUID id,
    UUID orgId,
    UUID clusterId,
    String applicationLabel,
    String name,
    String namespace,
    HealthStatus healthStatus,
    SyncStatus syncStatus,
    Instant createdAt,
    Instant updatedAt) {}

