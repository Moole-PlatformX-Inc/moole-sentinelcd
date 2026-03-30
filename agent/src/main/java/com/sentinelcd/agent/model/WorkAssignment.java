package com.sentinelcd.agent.model;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.UUID;

public record WorkAssignment(UUID workId, JsonNode workItem, String signature) {}

