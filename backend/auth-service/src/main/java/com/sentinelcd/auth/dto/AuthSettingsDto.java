package com.sentinelcd.auth.dto;

/** Response DTO for platform authentication settings. */
public class AuthSettingsDto {

  private final boolean adminLocalLoginEnabled;
  private final boolean enterpriseSsoEnabled;
  private final boolean oidcEnabled;
  private final boolean identityPlatformEnabled;
  private final boolean enforceSsoForNonAdmin;

  public AuthSettingsDto(
      boolean adminLocalLoginEnabled,
      boolean enterpriseSsoEnabled,
      boolean oidcEnabled,
      boolean identityPlatformEnabled,
      boolean enforceSsoForNonAdmin) {
    this.adminLocalLoginEnabled = adminLocalLoginEnabled;
    this.enterpriseSsoEnabled = enterpriseSsoEnabled;
    this.oidcEnabled = oidcEnabled;
    this.identityPlatformEnabled = identityPlatformEnabled;
    this.enforceSsoForNonAdmin = enforceSsoForNonAdmin;
  }

  public boolean isAdminLocalLoginEnabled() {
    return adminLocalLoginEnabled;
  }

  public boolean isEnterpriseSsoEnabled() {
    return enterpriseSsoEnabled;
  }

  public boolean isOidcEnabled() {
    return oidcEnabled;
  }

  public boolean isIdentityPlatformEnabled() {
    return identityPlatformEnabled;
  }

  public boolean isEnforceSsoForNonAdmin() {
    return enforceSsoForNonAdmin;
  }
}

