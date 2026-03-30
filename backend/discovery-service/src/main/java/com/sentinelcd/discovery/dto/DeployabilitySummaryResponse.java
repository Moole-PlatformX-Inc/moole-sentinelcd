package com.sentinelcd.discovery.dto;

import java.time.OffsetDateTime;

/** Slim deployability fields embedded on repository responses. */
public record DeployabilitySummaryResponse(
    String status, boolean deployable, int score, OffsetDateTime lastEvaluatedAt) {}
