package com.sentinelcd.deployment.dto;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public class DeploymentRunResponse {

  private UUID id;
  private UUID repoId;
  private UUID clusterId;
  private UUID orgId;
  private String status;
  private String imageTagOverride;
  private String namespaceOverride;
  private Integer replicasOverride;
  private String ingressHostOverride;
  private Object workItem;
  private String errorMessage;
  private OffsetDateTime createdAt;
  private OffsetDateTime updatedAt;
  private List<DeploymentStepResponse> steps;
  private List<DeploymentResourceResponse> resources;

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

  public String getStatus() {
    return status;
  }

  public void setStatus(String status) {
    this.status = status;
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

  public Object getWorkItem() {
    return workItem;
  }

  public void setWorkItem(Object workItem) {
    this.workItem = workItem;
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

  public List<DeploymentStepResponse> getSteps() {
    return steps;
  }

  public void setSteps(List<DeploymentStepResponse> steps) {
    this.steps = steps;
  }

  public List<DeploymentResourceResponse> getResources() {
    return resources;
  }

  public void setResources(List<DeploymentResourceResponse> resources) {
    this.resources = resources;
  }
}
