package com.sentinelcd.manifest.dto;

/** Warning surfaced during manifest ingest or normalization. */
public record DeployabilityWarningItem(
    String sourcePath, String message, String severity) {}
