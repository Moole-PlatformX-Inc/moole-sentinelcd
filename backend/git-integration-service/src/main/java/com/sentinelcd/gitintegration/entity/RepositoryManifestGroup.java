package com.sentinelcd.gitintegration.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "repository_manifest_groups")
public class RepositoryManifestGroup {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;

  @Column(name = "repo_id", nullable = false)
  private UUID repoId;

  @Column(name = "group_name", nullable = false, length = 128)
  private String groupName;

  @Column(name = "group_type", nullable = false, length = 64)
  private String groupType;

  @Column(name = "relative_path", nullable = false, columnDefinition = "TEXT")
  private String relativePath;

  @Column(name = "inferred_environment", length = 64)
  private String inferredEnvironment;

  @Column(name = "is_deployable", nullable = false)
  private boolean deployable;

  @Column(name = "resource_count", nullable = false)
  private int resourceCount;

  @Column(name = "created_at", nullable = false)
  private OffsetDateTime createdAt;

  @Column(name = "updated_at", nullable = false)
  private OffsetDateTime updatedAt;

  @PrePersist
  @PreUpdate
  void touch() {
    OffsetDateTime n = OffsetDateTime.now();
    if (createdAt == null) {
      createdAt = n;
    }
    updatedAt = n;
  }

  public UUID getId() {
    return id;
  }

  public void setId(UUID id) {
    this.id = id;
  }

  public UUID getRepoId() {
    return repoId;
  }

  public void setRepoId(UUID repoId) {
    this.repoId = repoId;
  }

  public String getGroupName() {
    return groupName;
  }

  public void setGroupName(String groupName) {
    this.groupName = groupName;
  }

  public String getGroupType() {
    return groupType;
  }

  public void setGroupType(String groupType) {
    this.groupType = groupType;
  }

  public String getRelativePath() {
    return relativePath;
  }

  public void setRelativePath(String relativePath) {
    this.relativePath = relativePath;
  }

  public String getInferredEnvironment() {
    return inferredEnvironment;
  }

  public void setInferredEnvironment(String inferredEnvironment) {
    this.inferredEnvironment = inferredEnvironment;
  }

  public boolean isDeployable() {
    return deployable;
  }

  public void setDeployable(boolean deployable) {
    this.deployable = deployable;
  }

  public int getResourceCount() {
    return resourceCount;
  }

  public void setResourceCount(int resourceCount) {
    this.resourceCount = resourceCount;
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

