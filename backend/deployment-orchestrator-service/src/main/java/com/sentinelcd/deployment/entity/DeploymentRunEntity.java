package com.sentinelcd.deployment.entity;

import com.sentinelcd.deployment.domain.DeploymentRunStatus;
import com.fasterxml.jackson.databind.JsonNode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "deployment_runs")
public class DeploymentRunEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;

  @Column(name = "repo_id", nullable = false)
  private UUID repoId;

  @Column(name = "cluster_id", nullable = false)
  private UUID clusterId;

  @Column(name = "org_id", nullable = false)
  private UUID orgId;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 40)
  private DeploymentRunStatus status;

  @Column(name = "agent_id")
  private UUID agentId;

  @Column(name = "target_environment", length = 64)
  private String targetEnvironment;

  @Column(name = "manifest_group_id")
  private UUID manifestGroupId;

  @Column(name = "manifest_group_path", columnDefinition = "TEXT")
  private String manifestGroupPath;

  @Column(name = "application_label", nullable = false, length = 64)
  private String applicationLabel;

  @Column(name = "work_item_signature", length = 128)
  private String workItemSignature;

  @Column(name = "image_tag_override", length = 512)
  private String imageTagOverride;

  @Column(name = "namespace_override", length = 253)
  private String namespaceOverride;

  @Column(name = "replicas_override")
  private Integer replicasOverride;

  @Column(name = "ingress_host_override", length = 253)
  private String ingressHostOverride;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "work_item_json", nullable = false)
  private JsonNode workItemJson;

  @Column(name = "error_message")
  private String errorMessage;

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

  public UUID getClusterId() {
    return clusterId;
  }

  public void setClusterId(UUID clusterId) {
    this.clusterId = clusterId;
  }

  public UUID getOrgId() {
    return orgId;
  }

  public void setOrgId(UUID orgId) {
    this.orgId = orgId;
  }

  public DeploymentRunStatus getStatus() {
    return status;
  }

  public void setStatus(DeploymentRunStatus status) {
    this.status = status;
  }

  public UUID getAgentId() {
    return agentId;
  }

  public void setAgentId(UUID agentId) {
    this.agentId = agentId;
  }

  public String getTargetEnvironment() {
    return targetEnvironment;
  }

  public void setTargetEnvironment(String targetEnvironment) {
    this.targetEnvironment = targetEnvironment;
  }

  public UUID getManifestGroupId() {
    return manifestGroupId;
  }

  public void setManifestGroupId(UUID manifestGroupId) {
    this.manifestGroupId = manifestGroupId;
  }

  public String getManifestGroupPath() {
    return manifestGroupPath;
  }

  public void setManifestGroupPath(String manifestGroupPath) {
    this.manifestGroupPath = manifestGroupPath;
  }

  public String getApplicationLabel() {
    return applicationLabel;
  }

  public void setApplicationLabel(String applicationLabel) {
    this.applicationLabel = applicationLabel;
  }

  public String getWorkItemSignature() {
    return workItemSignature;
  }

  public void setWorkItemSignature(String workItemSignature) {
    this.workItemSignature = workItemSignature;
  }

  public String getImageTagOverride() {
    return imageTagOverride;
  }

  public void setImageTagOverride(String imageTagOverride) {
    this.imageTagOverride = imageTagOverride;
  }

  public String getNamespaceOverride() {
    return namespaceOverride;
  }

  public void setNamespaceOverride(String namespaceOverride) {
    this.namespaceOverride = namespaceOverride;
  }

  public Integer getReplicasOverride() {
    return replicasOverride;
  }

  public void setReplicasOverride(Integer replicasOverride) {
    this.replicasOverride = replicasOverride;
  }

  public String getIngressHostOverride() {
    return ingressHostOverride;
  }

  public void setIngressHostOverride(String ingressHostOverride) {
    this.ingressHostOverride = ingressHostOverride;
  }

  public JsonNode getWorkItemJson() {
    return workItemJson;
  }

  public void setWorkItemJson(JsonNode workItemJson) {
    this.workItemJson = workItemJson;
  }

  public String getErrorMessage() {
    return errorMessage;
  }

  public void setErrorMessage(String errorMessage) {
    this.errorMessage = errorMessage;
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
