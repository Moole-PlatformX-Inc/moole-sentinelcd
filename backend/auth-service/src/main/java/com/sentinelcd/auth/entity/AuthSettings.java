package com.sentinelcd.auth.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

/** Platform authentication configuration (local admin login vs Enterprise SSO). */
@Entity
@Table(name = "auth_settings")
public class AuthSettings {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;

  @Column(name = "scope_type", nullable = false, length = 50)
  private String scopeType;

  @Column(name = "scope_id")
  private UUID scopeId;

  @Column(name = "admin_local_login_enabled", nullable = false)
  private boolean adminLocalLoginEnabled;

  @Column(name = "enterprise_sso_enabled", nullable = false)
  private boolean enterpriseSsoEnabled;

  @Column(name = "oidc_enabled", nullable = false)
  private boolean oidcEnabled;

  @Column(name = "identity_platform_enabled", nullable = false)
  private boolean identityPlatformEnabled;

  @Column(name = "enforce_sso_for_non_admin", nullable = false)
  private boolean enforceSsoForNonAdmin;

  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;

  protected AuthSettings() {}

  @PrePersist
  protected void onCreate() {
    Instant now = Instant.now();
    this.createdAt = now;
    this.updatedAt = now;
  }

  @PreUpdate
  protected void onUpdate() {
    this.updatedAt = Instant.now();
  }

  public UUID getId() {
    return id;
  }

  public String getScopeType() {
    return scopeType;
  }

  public UUID getScopeId() {
    return scopeId;
  }

  public boolean isAdminLocalLoginEnabled() {
    return adminLocalLoginEnabled;
  }

  public void setAdminLocalLoginEnabled(boolean adminLocalLoginEnabled) {
    this.adminLocalLoginEnabled = adminLocalLoginEnabled;
  }

  public boolean isEnterpriseSsoEnabled() {
    return enterpriseSsoEnabled;
  }

  public void setEnterpriseSsoEnabled(boolean enterpriseSsoEnabled) {
    this.enterpriseSsoEnabled = enterpriseSsoEnabled;
  }

  public boolean isOidcEnabled() {
    return oidcEnabled;
  }

  public void setOidcEnabled(boolean oidcEnabled) {
    this.oidcEnabled = oidcEnabled;
  }

  public boolean isIdentityPlatformEnabled() {
    return identityPlatformEnabled;
  }

  public void setIdentityPlatformEnabled(boolean identityPlatformEnabled) {
    this.identityPlatformEnabled = identityPlatformEnabled;
  }

  public boolean isEnforceSsoForNonAdmin() {
    return enforceSsoForNonAdmin;
  }

  public void setEnforceSsoForNonAdmin(boolean enforceSsoForNonAdmin) {
    this.enforceSsoForNonAdmin = enforceSsoForNonAdmin;
  }
}

