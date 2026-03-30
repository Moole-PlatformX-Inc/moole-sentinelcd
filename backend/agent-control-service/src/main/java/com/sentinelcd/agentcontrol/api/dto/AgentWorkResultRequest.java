package com.sentinelcd.agentcontrol.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.Map;

public record AgentWorkResultRequest(
    @NotNull Boolean success,
    @NotBlank @Size(max = 128) String signature,
    @Size(max = 4096) String message,
    Map<String, Object> resultMetadata) {}

