package com.sentinelcd.gitintegration.dto;

import com.sentinelcd.gitintegration.entity.OrgCredential.CredentialMode;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class OrgUpdateRequest {

  @NotBlank(message = "Platform organization name is required")
  @Size(max = 255)
  private String name;

  @NotBlank(message = "GitHub organization name is required")
  @Size(max = 255)
  private String githubOrgName;

  @NotNull(message = "Credential mode is required")
  private CredentialMode credentialMode;

  private String pat; // Optional, only provided if changing it
  private String gcpProjectId;
  private String secretName;
  private String secretVersion;

  private boolean includeArchivedRepos;
  private boolean includeForks;
  private boolean defaultBranchOnly;

  // Getters and Setters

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
}
