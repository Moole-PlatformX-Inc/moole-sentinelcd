package com.sentinelcd.runtime.dto;

import com.sentinelcd.runtime.model.HealthStatus;
import com.sentinelcd.runtime.model.SyncStatus;
import java.time.Instant;
import java.util.UUID;

public record RuntimeResourceResponse(
    UUID id,
    UUID orgId,
    UUID appId,
    String kind,
    String apiVersion,
    String resourceUid,
    String name,
    String namespace,
    String labelsJson,
    String selectorJson,
    String ownerRefsJson,
    HealthStatus healthStatus,
    SyncStatus syncStatus,
    String yamlText,
    Instant createdAt,
    Instant updatedAt) {}

