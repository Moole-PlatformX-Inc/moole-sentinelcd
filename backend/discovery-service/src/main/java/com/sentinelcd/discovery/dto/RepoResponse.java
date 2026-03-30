package com.sentinelcd.discovery.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

/** Mirrors git-integration-service JSON for repository rows. */
public class RepoResponse {

  private UUID id;
  private UUID orgId;
  private long githubRepoId;
  private String name;
  private String fullName;
  private String defaultBranch;
  private String visibility;
  private boolean archived;
  private boolean fork;
  private String repoUrl;
  private String scanStatus;
  private OffsetDateTime lastScanAt;
  private OffsetDateTime createdAt;
  private OffsetDateTime updatedAt;

  private String primaryLanguage;
  private String framework;
  private boolean hasDockerfile;
  private boolean hasK8sManifest;
  private boolean hasHelmChart;
  private boolean hasKustomize;

  /** Present when manifest-analysis returned deployability for this repository. */
  private DeployabilitySummaryResponse deployabilitySummary;

  public UUID getId() {
    return id;
  }

  public void setId(UUID id) {
    this.id = id;
  }

  public UUID getOrgId() {
    return orgId;
  }

  public void setOrgId(UUID orgId) {
    this.orgId = orgId;
  }

  public long getGithubRepoId() {
    return githubRepoId;
  }

  public void setGithubRepoId(long githubRepoId) {
    this.githubRepoId = githubRepoId;
  }

  public String getName() {
    return name;
  }

  public void setName(String name) {
    this.name = name;
  }

  public String getFullName() {
    return fullName;
  }

  public void setFullName(String fullName) {
    this.fullName = fullName;
  }

  public String getDefaultBranch() {
    return defaultBranch;
  }

  public void setDefaultBranch(String defaultBranch) {
    this.defaultBranch = defaultBranch;
  }

  public String getVisibility() {
    return visibility;
  }

  public void setVisibility(String visibility) {
    this.visibility = visibility;
  }

  public boolean isArchived() {
    return archived;
  }

  public void setArchived(boolean archived) {
    this.archived = archived;
  }

  public boolean isFork() {
    return fork;
  }

  public void setFork(boolean fork) {
    this.fork = fork;
  }

  public String getRepoUrl() {
    return repoUrl;
  }

  public void setRepoUrl(String repoUrl) {
    this.repoUrl = repoUrl;
  }

  public String getScanStatus() {
    return scanStatus;
  }

  public void setScanStatus(String scanStatus) {
    this.scanStatus = scanStatus;
  }

  public OffsetDateTime getLastScanAt() {
    return lastScanAt;
  }

  public void setLastScanAt(OffsetDateTime lastScanAt) {
    this.lastScanAt = lastScanAt;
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

  public String getPrimaryLanguage() {
    return primaryLanguage;
  }

  public void setPrimaryLanguage(String primaryLanguage) {
    this.primaryLanguage = primaryLanguage;
  }

  public String getFramework() {
    return framework;
  }

  public void setFramework(String framework) {
    this.framework = framework;
  }

  public boolean isHasDockerfile() {
    return hasDockerfile;
  }

  public void setHasDockerfile(boolean hasDockerfile) {
    this.hasDockerfile = hasDockerfile;
  }

  public boolean isHasK8sManifest() {
    return hasK8sManifest;
  }

  public void setHasK8sManifest(boolean hasK8sManifest) {
    this.hasK8sManifest = hasK8sManifest;
  }

  public boolean isHasHelmChart() {
    return hasHelmChart;
  }

  public void setHasHelmChart(boolean hasHelmChart) {
    this.hasHelmChart = hasHelmChart;
  }

  public boolean isHasKustomize() {
    return hasKustomize;
  }

  public void setHasKustomize(boolean hasKustomize) {
    this.hasKustomize = hasKustomize;
  }

  public DeployabilitySummaryResponse getDeployabilitySummary() {
    return deployabilitySummary;
  }

  public void setDeployabilitySummary(DeployabilitySummaryResponse deployabilitySummary) {
    this.deployabilitySummary = deployabilitySummary;
  }
}
