package com.sentinelcd.gitintegration.dto;

import com.sentinelcd.gitintegration.entity.OrgCredential.CredentialMode;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class OrgValidateRequest {

  @NotBlank(message = "GitHub organization name is required")
  @Size(max = 255)
  private String githubOrgName;

  @NotNull(message = "Credential mode is required")
  private CredentialMode credentialMode;

  private String pat;
  private String gcpProjectId;
  private String secretName;
  private String secretVersion;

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
}
