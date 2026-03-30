package com.sentinelcd.discovery.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.UUID;

public record ManifestAnalyzeProxyRequest(
    @NotNull UUID repoId,
    String defaultNamespace,
    @NotEmpty @Valid List<ManifestFileProxyPayload> files) {}
