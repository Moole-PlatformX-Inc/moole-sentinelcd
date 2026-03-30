package com.sentinelcd.gitintegration.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;
import java.util.UUID;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

@Entity
@Table(name = "repositories")
public class GitRepository {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;

  @Column(name = "org_id", nullable = false)
  private UUID orgId;

  @Column(name = "github_repo_id", nullable = false)
  private long githubRepoId;

  @Column(nullable = false)
  private String name;

  @Column(name = "full_name", nullable = false)
  private String fullName;

  @Column(name = "default_branch")
  private String defaultBranch;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private Visibility visibility;

  @Column(nullable = false)
  private boolean archived;

  @Column(nullable = false)
  private boolean fork;

  @Column(name = "repo_url", nullable = false)
  private String repoUrl;

  @Enumerated(EnumType.STRING)
  @Column(name = "scan_status", nullable = false)
  private RepoScanStatus scanStatus;

  @Column(name = "last_scan_at")
  private OffsetDateTime lastScanAt;

  @Column(name = "primary_language")
  private String primaryLanguage;

  private String framework;

  @Column(name = "has_dockerfile", nullable = false)
  private boolean hasDockerfile;

  @Column(name = "has_k8s_manifest", nullable = false)
  private boolean hasK8sManifest;

  @Column(name = "has_helm_chart", nullable = false)
  private boolean hasHelmChart;

  @Column(name = "has_kustomize", nullable = false)
  private boolean hasKustomize;

  @CreationTimestamp
  @Column(name = "created_at", nullable = false, updatable = false)
  private OffsetDateTime createdAt;

  @UpdateTimestamp
  @Column(name = "updated_at", nullable = false)
  private OffsetDateTime updatedAt;

  public enum Visibility {
    PUBLIC,
    PRIVATE,
    INTERNAL
  }

  public enum RepoScanStatus {
    PENDING,
    SCANNING,
    COMPLETED,
    FAILED
  }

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

  public Visibility getVisibility() {
    return visibility;
  }

  public void setVisibility(Visibility visibility) {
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

  public RepoScanStatus getScanStatus() {
    return scanStatus;
  }

  public void setScanStatus(RepoScanStatus scanStatus) {
    this.scanStatus = scanStatus;
  }

  public OffsetDateTime getLastScanAt() {
    return lastScanAt;
  }

  public void setLastScanAt(OffsetDateTime lastScanAt) {
    this.lastScanAt = lastScanAt;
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
