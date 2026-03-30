package com.sentinelcd.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Admin request to link an external identity (OIDC subject) to a platform user. */
public class AdminUserLinkIdentityRequest {

  @NotBlank private String identityType;

  @NotBlank @Size(max = 100) private String providerName;

  @NotBlank @Size(max = 255) private String providerSubject;

  @NotBlank @Email private String email;

  private boolean emailVerified;

  public AdminUserLinkIdentityRequest() {}

  public String getIdentityType() {
    return identityType;
  }

  public void setIdentityType(String identityType) {
    this.identityType = identityType;
  }

  public String getProviderName() {
    return providerName;
  }

  public void setProviderName(String providerName) {
    this.providerName = providerName;
  }

  public String getProviderSubject() {
    return providerSubject;
  }

  public void setProviderSubject(String providerSubject) {
    this.providerSubject = providerSubject;
  }

  public String getEmail() {
    return email;
  }

  public void setEmail(String email) {
    this.email = email;
  }

  public boolean isEmailVerified() {
    return emailVerified;
  }

  public void setEmailVerified(boolean emailVerified) {
    this.emailVerified = emailVerified;
  }
}

