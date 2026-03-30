package com.sentinelcd.gitintegration.dto;

/** Raw Kubernetes manifest YAML content fetched from GitHub for analysis. */
public record K8sManifestFileContentResponse(String path, String content) {}

