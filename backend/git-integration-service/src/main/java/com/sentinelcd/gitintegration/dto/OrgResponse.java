package com.sentinelcd.gitintegration.dto;

import com.sentinelcd.gitintegration.entity.OrgCredential.CredentialMode;
import com.sentinelcd.gitintegration.entity.Organization.ValidationStatus;
import java.time.OffsetDateTime;
import java.util.UUID;

public class OrgResponse {

  private UUID id;
  private String name;
  private String githubOrgName;
  private ValidationStatus status;
  private boolean includeArchivedRepos;
  private boolean includeForks;
  private boolean defaultBranchOnly;
  private OffsetDateTime createdAt;
  private OffsetDateTime updatedAt;

  private CredentialMode credentialMode;
  private String pat; // MASKED
  private String gcpProjectId;
  private String secretName;
  private String secretVersion;

  // Getters and Setters

  public UUID getId() {
    return id;
  }

  public void setId(UUID id) {
    this.id = id;
  }

  public String getName() {
    return name;
  }

  public void setName(String name) {
    this.name = name;
  }

  public String getGithubOrgName() {
    return githubOrgName;
  }

  public void setGithubOrgName(String githubOrgName) {
    this.githubOrgName = githubOrgName;
  }

  public ValidationStatus getStatus() {
    return status;
  }

  public void setStatus(ValidationStatus status) {
    this.status = status;
  }

  public boolean isIncludeArchivedRepos() {
    return includeArchivedRepos;
  }

  public void setIncludeArchivedRepos(boolean includeArchivedRepos) {
    this.includeArchivedRepos = includeArchivedRepos;
  }

  public boolean isIncludeForks() {
    return includeForks;
  }

  public void setIncludeForks(boolean includeForks) {
    this.includeForks = includeForks;
  }

  public boolean isDefaultBranchOnly() {
    return defaultBranchOnly;
  }

  public void setDefaultBranchOnly(boolean defaultBranchOnly) {
    this.defaultBranchOnly = defaultBranchOnly;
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

  public CredentialMode getCredentialMode() {
    return credentialMode;
  }

  public void setCredentialMode(CredentialMode credentialMode) {
    this.credentialMode = credentialMode;
  }

  public String getPat() {
    return pat;
  }

  public void setPat(String pat) {
    this.pat = pat;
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
}
