package com.sentinelcd.agentcontrol.api.dto;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public record OrgAgentSummaryResponse(
    UUID id,
    UUID orgId,
    String agentName,
    String version,
    String status,
    OffsetDateTime lastHeartbeatAt,
    String applicationLabel,
    List<String> supportedEnvironments,
    List<String> allowedNamespaces,
    List<String> allowedOperations,
    boolean localDevMode) {}

