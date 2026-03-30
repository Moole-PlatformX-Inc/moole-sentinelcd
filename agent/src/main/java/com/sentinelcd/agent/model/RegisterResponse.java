package com.sentinelcd.agent.model;

import java.util.UUID;

public record RegisterResponse(
    UUID agentId, UUID orgId, String agentName, String status, String registrationToken) {}

