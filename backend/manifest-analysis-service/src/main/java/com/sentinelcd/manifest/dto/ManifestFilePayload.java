package com.sentinelcd.manifest.dto;

import jakarta.validation.constraints.NotBlank;

/** A Kubernetes manifest file path and raw YAML content. */
public record ManifestFilePayload(
    @NotBlank String path, @NotBlank String content) {}
