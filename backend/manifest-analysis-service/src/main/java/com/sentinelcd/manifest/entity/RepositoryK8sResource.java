package com.sentinelcd.manifest.entity;

import com.fasterxml.jackson.databind.JsonNode;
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
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "repository_k8s_resources")
public class RepositoryK8sResource {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;

  @Column(name = "repo_id", nullable = false)
  private UUID repoId;

  @Column(name = "source_file_path", nullable = false, columnDefinition = "TEXT")
  private String sourceFilePath;

  @Column(name = "resource_kind", nullable = false)
  private String resourceKind;

  @Column(name = "resource_name", nullable = false)
  private String resourceName;

  private String namespace;

  @Column(name = "api_version", nullable = false)
  private String apiVersion;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "labels_json")
  private JsonNode labelsJson;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "annotations_json")
  private JsonNode annotationsJson;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "spec_json")
  private JsonNode specJson;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "image_refs_json")
  private JsonNode imageRefsJson;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "ports_json")
  private JsonNode portsJson;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "selectors_json")
  private JsonNode selectorsJson;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "env_refs_json")
  private JsonNode envRefsJson;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "volume_refs_json")
  private JsonNode volumeRefsJson;

  @CreationTimestamp
  @Column(name = "created_at", nullable = false, updatable = false)
  private OffsetDateTime createdAt;

  @Column(name = "updated_at", nullable = false)
  private OffsetDateTime updatedAt;

  @PrePersist
  void onCreate() {
    this.updatedAt = OffsetDateTime.now();
  }

  @PreUpdate
  void onUpdate() {
    this.updatedAt = OffsetDateTime.now();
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

  public String getSourceFilePath() {
    return sourceFilePath;
  }

  public void setSourceFilePath(String sourceFilePath) {
    this.sourceFilePath = sourceFilePath;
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

  public String getApiVersion() {
    return apiVersion;
  }

  public void setApiVersion(String apiVersion) {
    this.apiVersion = apiVersion;
  }

  public JsonNode getLabelsJson() {
    return labelsJson;
  }

  public void setLabelsJson(JsonNode labelsJson) {
    this.labelsJson = labelsJson;
  }

  public JsonNode getAnnotationsJson() {
    return annotationsJson;
  }

  public void setAnnotationsJson(JsonNode annotationsJson) {
    this.annotationsJson = annotationsJson;
  }

  public JsonNode getSpecJson() {
    return specJson;
  }

  public void setSpecJson(JsonNode specJson) {
    this.specJson = specJson;
  }

  public JsonNode getImageRefsJson() {
    return imageRefsJson;
  }

  public void setImageRefsJson(JsonNode imageRefsJson) {
    this.imageRefsJson = imageRefsJson;
  }

  public JsonNode getPortsJson() {
    return portsJson;
  }

  public void setPortsJson(JsonNode portsJson) {
    this.portsJson = portsJson;
  }

  public JsonNode getSelectorsJson() {
    return selectorsJson;
  }

  public void setSelectorsJson(JsonNode selectorsJson) {
    this.selectorsJson = selectorsJson;
  }

  public JsonNode getEnvRefsJson() {
    return envRefsJson;
  }

  public void setEnvRefsJson(JsonNode envRefsJson) {
    this.envRefsJson = envRefsJson;
  }

  public JsonNode getVolumeRefsJson() {
    return volumeRefsJson;
  }

  public void setVolumeRefsJson(JsonNode volumeRefsJson) {
    this.volumeRefsJson = volumeRefsJson;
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
