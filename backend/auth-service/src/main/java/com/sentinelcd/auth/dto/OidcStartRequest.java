package com.sentinelcd.auth.dto;

import jakarta.validation.constraints.NotBlank;

/** Request DTO for starting an OIDC flow via the configured auth broker. */
public class OidcStartRequest {

  @NotBlank private String providerName;

  public OidcStartRequest() {}

  public String getProviderName() {
    return providerName;
  }

  public void setProviderName(String providerName) {
    this.providerName = providerName;
  }
}

