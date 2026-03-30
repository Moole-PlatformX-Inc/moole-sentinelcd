package com.sentinelcd.deployment.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.PrePersist;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "deployment_run_resources")
public class DeploymentRunResourceEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;

  @Column(name = "deployment_run_id", nullable = false)
  private UUID deploymentRunId;

  @Column(name = "resource_kind", nullable = false, length = 128)
  private String resourceKind;

  @Column(name = "resource_name", nullable = false, length = 512)
  private String resourceName;

  @Column(length = 253)
  private String namespace;

  @Column(name = "manifest_excerpt", columnDefinition = "TEXT")
  private String manifestExcerpt;

  @Column(name = "created_at", nullable = false)
  private OffsetDateTime createdAt;

  @PrePersist
  void prePersist() {
    if (createdAt == null) {
      createdAt = OffsetDateTime.now();
    }
  }

  public UUID getId() {
    return id;
  }

  public void setId(UUID id) {
    this.id = id;
  }

  public UUID getDeploymentRunId() {
    return deploymentRunId;
  }

  public void setDeploymentRunId(UUID deploymentRunId) {
    this.deploymentRunId = deploymentRunId;
  }

  public String getResourceKind() {
    return resourceKind;
  }

  public void setResourceKind(String resourceKind) {
    this.resourceKind = resourceKind;
  }

  public String getResourceName() {
    return resourceName;
  }

  public void setResourceName(String resourceName) {
    this.resourceName = resourceName;
  }

  public String getNamespace() {
    return namespace;
  }

  public void setNamespace(String namespace) {
    this.namespace = namespace;
  }

  public String getManifestExcerpt() {
    return manifestExcerpt;
  }

  public void setManifestExcerpt(String manifestExcerpt) {
    this.manifestExcerpt = manifestExcerpt;
  }

  public OffsetDateTime getCreatedAt() {
    return createdAt;
  }

  public void setCreatedAt(OffsetDateTime createdAt) {
    this.createdAt = createdAt;
  }
}
