package com.sentinelcd.manifest.dto;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.OffsetDateTime;
import java.util.UUID;

/** API view of a persisted normalized Kubernetes resource row. */
public record K8sResourceResponse(
    UUID id,
    UUID repoId,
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
    JsonNode volumeRefsJson,
    OffsetDateTime createdAt,
    OffsetDateTime updatedAt) {}
