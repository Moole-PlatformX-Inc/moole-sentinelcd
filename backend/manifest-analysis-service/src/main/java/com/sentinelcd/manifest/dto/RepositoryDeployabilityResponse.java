package com.sentinelcd.manifest.dto;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/** Persisted deployability evaluation for a repository. */
public record RepositoryDeployabilityResponse(
    UUID repoId,
    boolean deployable,
    DeployabilityStatus status,
    int score,
    List<DeployabilityRuleDetail> reasons,
    List<DeployabilityWarningItem> warnings,
    List<DeployabilityRemediationItem> remediation,
    OffsetDateTime lastEvaluatedAt) {}
