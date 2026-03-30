package com.sentinelcd.agentcontrol.api.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

public record AgentRegisterResponse(
    UUID agentId,
    UUID orgId,
    String agentName,
    String status,
    OffsetDateTime registeredAt,
    String registrationToken) {}

