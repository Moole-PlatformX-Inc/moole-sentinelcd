package com.sentinelcd.auth.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** OIDC provider configuration for Enterprise SSO (Google Cloud Identity Platform broker). */
@Entity
@Table(name = "oidc_provider_configs")
public class OidcProviderConfig {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;

  @ManyToOne(optional = false)
  @JoinColumn(name = "auth_settings_id", nullable = false)
  private AuthSettings authSettings;

  @Column(name = "provider_name", nullable = false, length = 100)
  private String providerName;

  @Column(name = "client_id", nullable = false, length = 255)
  private String clientId;

  @Column(name = "client_secret_ref", length = 255)
  private String clientSecretRef;

  @Column(name = "issuer_uri", nullable = false, length = 255)
  private String issuerUri;

  @Column(name = "authorization_uri", length = 255)
  private String authorizationUri;

  @Column(name = "token_uri", length = 255)
  private String tokenUri;

  @Column(name = "jwks_uri", length = 255)
  private String jwksUri;

  @Column(name = "userinfo_uri", length = 255)
  private String userinfoUri;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "scopes_json", columnDefinition = "jsonb", nullable = false)
  private String scopesJson;

  @Column(name = "hosted_domain", length = 255)
  private String hostedDomain;

  @Column(nullable = false)
  private boolean enabled = true;

  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;

  public OidcProviderConfig() {}

  @PrePersist
  protected void prePersistSetTimestamps() {
    Instant now = Instant.now();
    this.createdAt = now;
    this.updatedAt = now;
  }

  @PreUpdate
  protected void preUpdateSetTimestamp() {
    this.updatedAt = Instant.now();
  }

  public UUID getId() {
    return id;
  }

  public AuthSettings getAuthSettings() {
    return authSettings;
  }

  public String getProviderName() {
    return providerName;
  }

  public String getClientId() {
    return clientId;
  }

  public String getClientSecretRef() {
    return clientSecretRef;
  }

  public String getIssuerUri() {
    return issuerUri;
  }

  public String getAuthorizationUri() {
    return authorizationUri;
  }

  public String getTokenUri() {
    return tokenUri;
  }

  public String getJwksUri() {
    return jwksUri;
  }

  public String getUserinfoUri() {
    return userinfoUri;
  }

  public String getScopesJson() {
    return scopesJson;
  }

  public String getHostedDomain() {
    return hostedDomain;
  }

  public boolean isEnabled() {
    return enabled;
  }

  public void setProviderName(String providerName) {
    this.providerName = providerName;
  }

  public void setClientId(String clientId) {
    this.clientId = clientId;
  }

  public void setClientSecretRef(String clientSecretRef) {
    this.clientSecretRef = clientSecretRef;
  }

  public void setIssuerUri(String issuerUri) {
    this.issuerUri = issuerUri;
  }

  public void setAuthorizationUri(String authorizationUri) {
    this.authorizationUri = authorizationUri;
  }

  public void setTokenUri(String tokenUri) {
    this.tokenUri = tokenUri;
  }

  public void setJwksUri(String jwksUri) {
    this.jwksUri = jwksUri;
  }

  public void setUserinfoUri(String userinfoUri) {
    this.userinfoUri = userinfoUri;
  }

  public void setScopesJson(String scopesJson) {
    this.scopesJson = scopesJson;
  }

  public void setHostedDomain(String hostedDomain) {
    this.hostedDomain = hostedDomain;
  }

  public void setEnabled(boolean enabled) {
    this.enabled = enabled;
  }

  public void setAuthSettings(AuthSettings authSettings) {
    this.authSettings = authSettings;
  }

  public List<String> scopes() {
    // Stored as JSON string in DB; parsing is deferred to the OIDC client implementation.
    return List.of();
  }
}

