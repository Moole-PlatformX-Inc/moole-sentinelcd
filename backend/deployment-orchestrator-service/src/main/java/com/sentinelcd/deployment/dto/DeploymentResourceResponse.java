package com.sentinelcd.deployment.dto;

import java.time.OffsetDateTime;

public class DeploymentResourceResponse {

  private String resourceKind;
  private String resourceName;
  private String namespace;
  private String manifestExcerpt;
  private OffsetDateTime createdAt;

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
