package com.sentinelcd.discovery.dto;

import jakarta.validation.constraints.NotBlank;

public record ManifestFileProxyPayload(@NotBlank String path, @NotBlank String content) {}
