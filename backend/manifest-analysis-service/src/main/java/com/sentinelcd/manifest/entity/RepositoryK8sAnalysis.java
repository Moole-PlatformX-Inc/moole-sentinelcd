package com.sentinelcd.manifest.entity;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "repository_k8s_analysis")
public class RepositoryK8sAnalysis {

  @Id
  @Column(name = "repo_id")
  private UUID repoId;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "warnings_json", nullable = false)
  private JsonNode warningsJson;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "summary_json", nullable = false)
  private JsonNode summaryJson;

  @Column(name = "document_count", nullable = false)
  private int documentCount;

  @Column(name = "resource_count", nullable = false)
  private int resourceCount;

  @Column(name = "updated_at", nullable = false)
  private OffsetDateTime updatedAt;

  @PrePersist
  @PreUpdate
  void touch() {
    this.updatedAt = OffsetDateTime.now();
  }

  public UUID getRepoId() {
    return repoId;
  }

  public void setRepoId(UUID repoId) {
    this.repoId = repoId;
  }

  public JsonNode getWarningsJson() {
    return warningsJson;
  }

  public void setWarningsJson(JsonNode warningsJson) {
    this.warningsJson = warningsJson;
  }

  public JsonNode getSummaryJson() {
    return summaryJson;
  }

  public void setSummaryJson(JsonNode summaryJson) {
    this.summaryJson = summaryJson;
  }

  public int getDocumentCount() {
    return documentCount;
  }

  public void setDocumentCount(int documentCount) {
    this.documentCount = documentCount;
  }

  public int getResourceCount() {
    return resourceCount;
  }

  public void setResourceCount(int resourceCount) {
    this.resourceCount = resourceCount;
  }

  public OffsetDateTime getUpdatedAt() {
    return updatedAt;
  }

  public void setUpdatedAt(OffsetDateTime updatedAt) {
    this.updatedAt = updatedAt;
  }
}
