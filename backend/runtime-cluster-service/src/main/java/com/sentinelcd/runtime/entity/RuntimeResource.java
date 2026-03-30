package com.sentinelcd.runtime.entity;

import com.sentinelcd.runtime.model.HealthStatus;
import com.sentinelcd.runtime.model.SyncStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "runtime_resources")
public class RuntimeResource {

  @Id private UUID id;

  @Column(name = "org_id", nullable = false)
  private UUID orgId;

  @Column(name = "app_id", nullable = false)
  private UUID appId;

  @Column(nullable = false)
  private String kind;

  @Column(name = "api_version")
  private String apiVersion;

  @Column(name = "resource_uid")
  private String resourceUid;

  @Column(nullable = false)
  private String name;

  @Column private String namespace;

  @Column(name = "labels_json")
  private String labelsJson;

  @Column(name = "selector_json")
  private String selectorJson;

  @Column(name = "owner_refs_json")
  private String ownerRefsJson;

  @Enumerated(EnumType.STRING)
  @Column(name = "health_status", nullable = false)
  private HealthStatus healthStatus;

  @Enumerated(EnumType.STRING)
  @Column(name = "sync_status", nullable = false)
  private SyncStatus syncStatus;

  @Column(name = "yaml_text")
  private String yamlText;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;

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

  public UUID getAppId() {
    return appId;
  }

  public void setAppId(UUID appId) {
    this.appId = appId;
  }

  public String getKind() {
    return kind;
  }

  public void setKind(String kind) {
    this.kind = kind;
  }

  public String getApiVersion() {
    return apiVersion;
  }

  public void setApiVersion(String apiVersion) {
    this.apiVersion = apiVersion;
  }

  public String getResourceUid() {
    return resourceUid;
  }

  public void setResourceUid(String resourceUid) {
    this.resourceUid = resourceUid;
  }

  public String getName() {
    return name;
  }

  public void setName(String name) {
    this.name = name;
  }

  public String getNamespace() {
    return namespace;
  }

  public void setNamespace(String namespace) {
    this.namespace = namespace;
  }

  public String getLabelsJson() {
    return labelsJson;
  }

  public void setLabelsJson(String labelsJson) {
    this.labelsJson = labelsJson;
  }

  public String getSelectorJson() {
    return selectorJson;
  }

  public void setSelectorJson(String selectorJson) {
    this.selectorJson = selectorJson;
  }

  public String getOwnerRefsJson() {
    return ownerRefsJson;
  }

  public void setOwnerRefsJson(String ownerRefsJson) {
    this.ownerRefsJson = ownerRefsJson;
  }

  public HealthStatus getHealthStatus() {
    return healthStatus;
  }

  public void setHealthStatus(HealthStatus healthStatus) {
    this.healthStatus = healthStatus;
  }

  public SyncStatus getSyncStatus() {
    return syncStatus;
  }

  public void setSyncStatus(SyncStatus syncStatus) {
    this.syncStatus = syncStatus;
  }

  public String getYamlText() {
    return yamlText;
  }

  public void setYamlText(String yamlText) {
    this.yamlText = yamlText;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }

  public void setCreatedAt(Instant createdAt) {
    this.createdAt = createdAt;
  }

  public Instant getUpdatedAt() {
    return updatedAt;
  }

  public void setUpdatedAt(Instant updatedAt) {
    this.updatedAt = updatedAt;
  }
}

