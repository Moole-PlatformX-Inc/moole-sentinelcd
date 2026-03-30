package com.sentinelcd.auth.dto;

/** Response payload for starting an OIDC authorization flow. */
public class OidcStartResponse {

  private final String authorizationUrl;

  public OidcStartResponse(String authorizationUrl) {
    this.authorizationUrl = authorizationUrl;
  }

  public String getAuthorizationUrl() {
    return authorizationUrl;
  }
}

