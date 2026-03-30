package com.sentinelcd.runtime.dto;

import java.time.Instant;
import java.util.UUID;

public record RuntimeEventResponse(
    UUID id,
    UUID orgId,
    UUID appId,
    UUID resourceId,
    String type,
    String reason,
    String message,
    int count,
    Instant firstSeenAt,
    Instant lastSeenAt,
    Instant createdAt) {}

