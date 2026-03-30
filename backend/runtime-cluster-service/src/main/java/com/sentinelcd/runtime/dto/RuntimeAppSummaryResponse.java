package com.sentinelcd.runtime.dto;

import com.sentinelcd.runtime.model.HealthStatus;
import com.sentinelcd.runtime.model.SyncStatus;
import java.util.UUID;

public record RuntimeAppSummaryResponse(
    UUID id,
    UUID orgId,
    UUID clusterId,
    String applicationLabel,
    String name,
    String namespace,
    HealthStatus healthStatus,
    SyncStatus syncStatus) {}

