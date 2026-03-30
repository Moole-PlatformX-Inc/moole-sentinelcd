package com.sentinelcd.agentcontrol.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record AgentRegisterRequest(
    @NotNull UUID orgId,
    @NotBlank @Size(max = 128) String agentName,
    @NotEmpty List<@NotBlank @Size(max = 64) String> supportedEnvironments,
    List<@NotBlank @Size(max = 64) String> allowedNamespaces,
    List<@NotBlank @Size(max = 64) String> allowedOperations,
    @Size(max = 64) String applicationLabel,
    @NotBlank @Size(max = 64) String version,
    boolean localDevMode,
    Map<String, Object> startupMetadata) {}

