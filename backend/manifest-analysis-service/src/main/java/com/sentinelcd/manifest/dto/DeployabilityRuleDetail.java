package com.sentinelcd.manifest.dto;

/** Outcome of a single deployability rule. */
public record DeployabilityRuleDetail(
    String ruleId,
    boolean passed,
    String severity,
    String message) {}
