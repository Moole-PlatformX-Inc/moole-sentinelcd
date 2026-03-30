package com.sentinelcd.auth.service.hybrid.oidc;

import java.util.Collections;
import java.util.List;

/** Claims resolved from the Enterprise SSO identity provider. */
public class OidcClaims {
  private final String providerSubject;
  private final String email;
  private final boolean emailVerified;
  private final String nonce;
  private final List<String> groups;

  public OidcClaims(String providerSubject, String email, boolean emailVerified, String nonce) {
    this(providerSubject, email, emailVerified, nonce, List.of());
  }

  public OidcClaims(
      String providerSubject,
      String email,
      boolean emailVerified,
      String nonce,
      List<String> groups) {
    this.providerSubject = providerSubject;
    this.email = email;
    this.emailVerified = emailVerified;
    this.nonce = nonce;
    this.groups = groups == null ? List.of() : Collections.unmodifiableList(List.copyOf(groups));
  }

  public String getProviderSubject() {
    return providerSubject;
  }

  public String getEmail() {
    return email;
  }

  public boolean isEmailVerified() {
    return emailVerified;
  }

  public String getNonce() {
    return nonce;
  }

  /**
   * Group identifiers from the ID token (claim name is configured via {@code
   * app.auth.oidc.groups-claim-name}). Empty for standard Google consumer / Workspace login unless
   * you add groups via a custom claims pipeline (e.g. Cloud Identity / custom IdP).
   */
  public List<String> getGroups() {
    return groups;
  }
}

