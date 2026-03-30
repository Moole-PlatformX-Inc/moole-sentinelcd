package com.sentinelcd.gitintegration.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;
import java.util.UUID;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

@Entity
@Table(name = "org_credentials")
public class OrgCredential {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;

  @OneToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "org_id", nullable = false, unique = true)
  private Organization organization;

  @Enumerated(EnumType.STRING)
  @Column(name = "credential_mode", nullable = false)
  private CredentialMode credentialMode;

  @Column(name = "encrypted_pat", columnDefinition = "TEXT")
  private String encryptedPat;

  @Column(name = "gcp_project_id")
  private String gcpProjectId;

  @Column(name = "secret_name")
  private String secretName;

  @Column(name = "secret_version")
  private String secretVersion;

  @CreationTimestamp
  @Column(name = "created_at", nullable = false, updatable = false)
  private OffsetDateTime createdAt;

  @UpdateTimestamp
  @Column(name = "updated_at", nullable = false)
  private OffsetDateTime updatedAt;

  public enum CredentialMode {
    PAT,
    SECRET_MANAGER
  }

  // Getters and Setters

  public UUID getId() {
    return id;
  }

  public void setId(UUID id) {
    this.id = id;
  }

  public Organization getOrganization() {
    return organization;
  }

  public void setOrganization(Organization organization) {
    this.organization = organization;
  }

  public CredentialMode getCredentialMode() {
    return credentialMode;
  }

  public void setCredentialMode(CredentialMode credentialMode) {
    this.credentialMode = credentialMode;
  }

  public String getEncryptedPat() {
    return encryptedPat;
  }

  public void setEncryptedPat(String encryptedPat) {
    this.encryptedPat = encryptedPat;
  }

  public String getGcpProjectId() {
    return gcpProjectId;
  }

  public void setGcpProjectId(String gcpProjectId) {
    this.gcpProjectId = gcpProjectId;
  }

  public String getSecretName() {
    return secretName;
  }

  public void setSecretName(String secretName) {
    this.secretName = secretName;
  }

  public String getSecretVersion() {
    return secretVersion;
  }

  public void setSecretVersion(String secretVersion) {
    this.secretVersion = secretVersion;
  }

  public OffsetDateTime getCreatedAt() {
    return createdAt;
  }

  public void setCreatedAt(OffsetDateTime createdAt) {
    this.createdAt = createdAt;
  }

  public OffsetDateTime getUpdatedAt() {
    return updatedAt;
  }

  public void setUpdatedAt(OffsetDateTime updatedAt) {
    this.updatedAt = updatedAt;
  }
}
