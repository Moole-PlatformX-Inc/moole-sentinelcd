package com.sentinelcd.agentcontrol.api.dto;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.UUID;

public record AgentWorkResponse(UUID workId, JsonNode workItem, String signature) {}

