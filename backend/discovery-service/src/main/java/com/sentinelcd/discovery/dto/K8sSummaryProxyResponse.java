package com.sentinelcd.discovery.dto;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

public record K8sSummaryProxyResponse(
    int documentCount,
    int resourceCount,
    Map<String, Integer> resourcesByKind,
    List<ManifestWarningProxyDto> warnings,
    OffsetDateTime updatedAt) {}
