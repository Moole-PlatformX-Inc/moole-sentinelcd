package com.sentinelcd.manifest.normalize;

import com.fasterxml.jackson.databind.JsonNode;

/** Stage-2 output: one row ready for persistence. */
public record NormalizedK8sResourceRow(
    String sourceFilePath,
    String resourceKind,
    String resourceName,
    String namespace,
    String apiVersion,
    JsonNode labelsJson,
    JsonNode annotationsJson,
    JsonNode specJson,
    JsonNode imageRefsJson,
    JsonNode portsJson,
    JsonNode selectorsJson,
    JsonNode envRefsJson,
    JsonNode volumeRefsJson) {}
