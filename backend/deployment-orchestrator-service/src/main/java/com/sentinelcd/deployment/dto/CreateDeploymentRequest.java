package com.sentinelcd.deployment.dto;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public class CreateDeploymentRequest {

  @NotNull private UUID repoId;

  @NotNull private UUID clusterId;

  @NotNull private UUID agentId;

  @NotNull private UUID manifestGroupId;

  @NotNull private String targetEnvironment;

  private String imageTag;
  private String namespace;
  private Integer replicas;
  private String ingressHost;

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

  public UUID getAgentId() {
    return agentId;
  }

  public void setAgentId(UUID agentId) {
    this.agentId = agentId;
  }

  public UUID getManifestGroupId() {
    return manifestGroupId;
  }

  public void setManifestGroupId(UUID manifestGroupId) {
    this.manifestGroupId = manifestGroupId;
  }

  public String getTargetEnvironment() {
    return targetEnvironment;
  }

  public void setTargetEnvironment(String targetEnvironment) {
    this.targetEnvironment = targetEnvironment;
  }

  public String getImageTag() {
    return imageTag;
  }

  public void setImageTag(String imageTag) {
    this.imageTag = imageTag;
  }

  public String getNamespace() {
    return namespace;
  }

  public void setNamespace(String namespace) {
    this.namespace = namespace;
  }

  public Integer getReplicas() {
    return replicas;
  }

  public void setReplicas(Integer replicas) {
    this.replicas = replicas;
  }

  public String getIngressHost() {
    return ingressHost;
  }

  public void setIngressHost(String ingressHost) {
    this.ingressHost = ingressHost;
  }
}
