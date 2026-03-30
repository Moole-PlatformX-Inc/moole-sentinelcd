package com.sentinelcd.manifest.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.UUID;

/** Request body for POST /api/v1/manifests/analyze. */
public record AnalyzeManifestsRequest(
    @NotNull UUID repoId,
    String defaultNamespace,
    @NotEmpty @Valid List<ManifestFilePayload> files) {}
