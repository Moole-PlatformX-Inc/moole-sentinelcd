package com.sentinelcd.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;

/** DTO representing an OIDC provider configuration used for Enterprise SSO. */
public class OidcProviderConfigDto {

  @NotBlank private String providerName;

  @NotBlank private String clientId;

  @Size(max = 255) private String clientSecretRef;

  @NotBlank private String issuerUri;

  @Size(max = 255) private String authorizationUri;
  @Size(max = 255) private String tokenUri;
  @Size(max = 255) private String jwksUri;
  @Size(max = 255) private String userinfoUri;

  private List<@Size(max = 255) String> scopes;

  @Size(max = 255) private String hostedDomain;

  private boolean enabled;

  public OidcProviderConfigDto() {}

  public String getProviderName() {
    return providerName;
  }

  public void setProviderName(String providerName) {
    this.providerName = providerName;
  }

  public String getClientId() {
    return clientId;
  }

  public void setClientId(String clientId) {
    this.clientId = clientId;
  }

  public String getClientSecretRef() {
    return clientSecretRef;
  }

  public void setClientSecretRef(String clientSecretRef) {
    this.clientSecretRef = clientSecretRef;
  }

  public String getIssuerUri() {
    return issuerUri;
  }

  public void setIssuerUri(String issuerUri) {
    this.issuerUri = issuerUri;
  }

  public String getAuthorizationUri() {
    return authorizationUri;
  }

  public void setAuthorizationUri(String authorizationUri) {
    this.authorizationUri = authorizationUri;
  }

  public String getTokenUri() {
    return tokenUri;
  }

  public void setTokenUri(String tokenUri) {
    this.tokenUri = tokenUri;
  }

  public String getJwksUri() {
    return jwksUri;
  }

  public void setJwksUri(String jwksUri) {
    this.jwksUri = jwksUri;
  }

  public String getUserinfoUri() {
    return userinfoUri;
  }

  public void setUserinfoUri(String userinfoUri) {
    this.userinfoUri = userinfoUri;
  }

  public List<String> getScopes() {
    return scopes;
  }

  public void setScopes(List<String> scopes) {
    this.scopes = scopes;
  }

  public String getHostedDomain() {
    return hostedDomain;
  }

  public void setHostedDomain(String hostedDomain) {
    this.hostedDomain = hostedDomain;
  }

  public boolean isEnabled() {
    return enabled;
  }

  public void setEnabled(boolean enabled) {
    this.enabled = enabled;
  }
}

