package com.sentinelcd.discovery.support;

import com.sentinelcd.discovery.dto.DeployabilitySummaryResponse;
import com.sentinelcd.discovery.dto.RepositoryDeployabilityProxyResponse;

public final class DeployabilitySupport {

  private DeployabilitySupport() {}

  public static DeployabilitySummaryResponse summarize(RepositoryDeployabilityProxyResponse d) {
    if (d == null) {
      return null;
    }
    return new DeployabilitySummaryResponse(
        d.status(), d.deployable(), d.score(), d.lastEvaluatedAt());
  }
}
