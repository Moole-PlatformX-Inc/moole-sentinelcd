package com.sentinelcd.discovery.dto;

public record DeployabilityWarningProxyItem(
    String sourcePath, String message, String severity) {}
