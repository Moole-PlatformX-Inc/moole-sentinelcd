package com.sentinelcd.discovery.dto;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public record RepositoryDeployabilityProxyResponse(
    UUID repoId,
    boolean deployable,
    String status,
    int score,
    List<DeployabilityRuleProxyDetail> reasons,
    List<DeployabilityWarningProxyItem> warnings,
    List<DeployabilityRemediationProxyItem> remediation,
    OffsetDateTime lastEvaluatedAt) {}
