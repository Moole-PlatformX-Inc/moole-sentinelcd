package com.sentinelcd.discovery.dto;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

/** Upsert payload forwarded to git-integration-service. */
public class CreateDiscoveryJobRequest {

  @NotNull(message = "Organization id is required")
  private UUID orgId;

  public UUID getOrgId() {
    return orgId;
  }

  public void setOrgId(UUID orgId) {
    this.orgId = orgId;
  }
}
