package com.sentinelcd.discovery.dto;

public record DeployabilityRuleProxyDetail(
    String ruleId, boolean passed, String severity, String message) {}
