package com.sentinelcd.manifest.dto;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

/** Aggregated Kubernetes metadata for a repository. */
public record K8sSummaryResponse(
    int documentCount,
    int resourceCount,
    Map<String, Integer> resourcesByKind,
    List<ManifestWarningDto> warnings,
    OffsetDateTime updatedAt) {

  public static K8sSummaryResponse empty() {
    return new K8sSummaryResponse(0, 0, Map.of(), List.of(), null);
  }
}
