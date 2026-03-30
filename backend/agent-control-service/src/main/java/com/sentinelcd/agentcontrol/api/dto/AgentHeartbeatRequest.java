package com.sentinelcd.agentcontrol.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.Map;

public record AgentHeartbeatRequest(
    @NotBlank @Size(max = 64) String status, Map<String, Object> metrics) {}

