package com.sentinelcd.auth.dto;

import java.util.List;
import java.util.UUID;

/** Admin-facing user list response with identity/local-login info. */
public class AdminUserDto {
  private final UUID id;
  private final String email;
  private final String fullName;
  private final boolean enabled;
  private final List<String> roles;
  private final boolean localLoginEnabled;
  private final String linkedIdentityProvider;
  private final String linkedIdentityType;
  private final String linkedIdentityEmail;
  private final boolean linkedEmailVerified;

  public AdminUserDto(
      UUID id,
      String email,
      String fullName,
      boolean enabled,
      List<String> roles,
      boolean localLoginEnabled,
      String linkedIdentityProvider,
      String linkedIdentityType,
      String linkedIdentityEmail,
      boolean linkedEmailVerified) {
    this.id = id;
    this.email = email;
    this.fullName = fullName;
    this.enabled = enabled;
    this.roles = roles;
    this.localLoginEnabled = localLoginEnabled;
    this.linkedIdentityProvider = linkedIdentityProvider;
    this.linkedIdentityType = linkedIdentityType;
    this.linkedIdentityEmail = linkedIdentityEmail;
    this.linkedEmailVerified = linkedEmailVerified;
  }

  public UUID getId() {
    return id;
  }

  public String getEmail() {
    return email;
  }

  public String getFullName() {
    return fullName;
  }

  public boolean isEnabled() {
    return enabled;
  }

  public List<String> getRoles() {
    return roles;
  }

  public boolean isLocalLoginEnabled() {
    return localLoginEnabled;
  }

  public String getLinkedIdentityProvider() {
    return linkedIdentityProvider;
  }

  public String getLinkedIdentityType() {
    return linkedIdentityType;
  }

  public String getLinkedIdentityEmail() {
    return linkedIdentityEmail;
  }

  public boolean isLinkedEmailVerified() {
    return linkedEmailVerified;
  }
}

