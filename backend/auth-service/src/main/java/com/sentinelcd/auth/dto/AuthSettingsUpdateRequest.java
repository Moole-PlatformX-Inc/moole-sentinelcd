package com.sentinelcd.auth.dto;

import jakarta.validation.constraints.NotNull;

/** Request DTO for updating authentication settings. */
public class AuthSettingsUpdateRequest {

  @NotNull private Boolean adminLocalLoginEnabled;
  @NotNull private Boolean enterpriseSsoEnabled;
  @NotNull private Boolean oidcEnabled;
  @NotNull private Boolean identityPlatformEnabled;
  @NotNull private Boolean enforceSsoForNonAdmin;

  public AuthSettingsUpdateRequest() {}

  public Boolean getAdminLocalLoginEnabled() {
    return adminLocalLoginEnabled;
  }

  public void setAdminLocalLoginEnabled(Boolean adminLocalLoginEnabled) {
    this.adminLocalLoginEnabled = adminLocalLoginEnabled;
  }

  public Boolean getEnterpriseSsoEnabled() {
    return enterpriseSsoEnabled;
  }

  public void setEnterpriseSsoEnabled(Boolean enterpriseSsoEnabled) {
    this.enterpriseSsoEnabled = enterpriseSsoEnabled;
  }

  public Boolean getOidcEnabled() {
    return oidcEnabled;
  }

  public void setOidcEnabled(Boolean oidcEnabled) {
    this.oidcEnabled = oidcEnabled;
  }

  public Boolean getIdentityPlatformEnabled() {
    return identityPlatformEnabled;
  }

  public void setIdentityPlatformEnabled(Boolean identityPlatformEnabled) {
    this.identityPlatformEnabled = identityPlatformEnabled;
  }

  public Boolean getEnforceSsoForNonAdmin() {
    return enforceSsoForNonAdmin;
  }

  public void setEnforceSsoForNonAdmin(Boolean enforceSsoForNonAdmin) {
    this.enforceSsoForNonAdmin = enforceSsoForNonAdmin;
  }
}

