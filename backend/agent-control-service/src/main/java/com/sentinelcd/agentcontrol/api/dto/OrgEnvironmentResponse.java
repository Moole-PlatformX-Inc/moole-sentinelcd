package com.sentinelcd.agentcontrol.api.dto;

import java.util.UUID;

public record OrgEnvironmentResponse(
    UUID id,
    UUID orgId,
    String environmentName,
    String applicationLabel,
    String sourceType,
    UUID sourceAgentId,
    boolean active) {}

