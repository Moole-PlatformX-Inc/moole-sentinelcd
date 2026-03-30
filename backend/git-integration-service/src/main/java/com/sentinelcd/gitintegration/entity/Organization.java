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
@Table(name = "organizations")
public class Organization {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;

  @Column(nullable = false)
  private String name;

  @Column(name = "github_org_name", nullable = false)
  private String githubOrgName;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private ValidationStatus status;

  @Column(name = "include_archived_repos", nullable = false)
  private boolean includeArchivedRepos;

  @Column(name = "include_forks", nullable = false)
  private boolean includeForks;

  @Column(name = "default_branch_only", nullable = false)
  private boolean defaultBranchOnly;

  @CreationTimestamp
  @Column(name = "created_at", nullable = false, updatable = false)
  private OffsetDateTime createdAt;

  @UpdateTimestamp
  @Column(name = "updated_at", nullable = false)
  private OffsetDateTime updatedAt;

  public enum ValidationStatus {
    PENDING,
    VALIDATED,
    FAILED
  }

  // Getters and setters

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
}
