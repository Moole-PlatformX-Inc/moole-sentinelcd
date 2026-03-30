package com.sentinelcd.manifest.dto;

import java.util.List;
import java.util.Map;

/** Result of an on-demand manifest analysis run. */
public record ManifestAnalyzeResponse(
    int documentCount,
    int resourceCount,
    Map<String, Integer> resourcesByKind,
    List<ManifestWarningDto> warnings) {}
