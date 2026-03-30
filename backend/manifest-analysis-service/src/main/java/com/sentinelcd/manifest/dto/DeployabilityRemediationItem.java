package com.sentinelcd.manifest.dto;

/** Actionable fix tied to a failed or risky rule. */
public record DeployabilityRemediationItem(
    String ruleId, String title, String detail) {}
