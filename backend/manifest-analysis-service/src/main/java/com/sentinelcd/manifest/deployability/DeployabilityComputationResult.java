package com.sentinelcd.manifest.deployability;

import com.sentinelcd.manifest.dto.DeployabilityRemediationItem;
import com.sentinelcd.manifest.dto.DeployabilityRuleDetail;
import com.sentinelcd.manifest.dto.DeployabilityStatus;
import java.util.List;

/** Output of rule engine before persistence. */
public record DeployabilityComputationResult(
    DeployabilityStatus status,
    boolean deployable,
    int score,
    List<DeployabilityRuleDetail> reasons,
    List<DeployabilityRemediationItem> remediation) {}
