package com.sentinelcd.discovery.dto;

import java.util.List;
import java.util.Map;

public record ManifestAnalyzeProxyResponse(
    int documentCount,
    int resourceCount,
    Map<String, Integer> resourcesByKind,
    List<ManifestWarningProxyDto> warnings) {}
