package com.sentinelcd.discovery.dto;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.OffsetDateTime;
import java.util.UUID;

/** Mirrors manifest-analysis-service JSON for repository_k8s_resources rows. */
public record K8sResourceProxyResponse(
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
