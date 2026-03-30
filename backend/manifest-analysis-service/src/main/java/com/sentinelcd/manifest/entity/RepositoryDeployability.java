package com.sentinelcd.manifest.entity;

import com.sentinelcd.manifest.dto.DeployabilityStatus;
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
@Table(name = "repository_deployability")
public class RepositoryDeployability {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;

  @Column(name = "repo_id", nullable = false, unique = true)
  private UUID repoId;

  @Column(name = "is_deployable", nullable = false)
  private boolean deployable;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 32)
  private DeployabilityStatus status;

  @Column(nullable = false)
  private int score;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "reasons_json", nullable = false)
  private JsonNode reasonsJson;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "warnings_json", nullable = false)
  private JsonNode warningsJson;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "remediation_json", nullable = false)
  private JsonNode remediationJson;

  @Column(name = "last_evaluated_at", nullable = false)
  private OffsetDateTime lastEvaluatedAt;

  @PrePersist
  @PreUpdate
  void touch() {
    this.lastEvaluatedAt = OffsetDateTime.now();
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

  public boolean isDeployable() {
    return deployable;
  }

  public void setDeployable(boolean deployable) {
    this.deployable = deployable;
  }

  public DeployabilityStatus getStatus() {
    return status;
  }

  public void setStatus(DeployabilityStatus status) {
    this.status = status;
  }

  public int getScore() {
    return score;
  }

  public void setScore(int score) {
    this.score = score;
  }

  public JsonNode getReasonsJson() {
    return reasonsJson;
  }

  public void setReasonsJson(JsonNode reasonsJson) {
    this.reasonsJson = reasonsJson;
  }

  public JsonNode getWarningsJson() {
    return warningsJson;
  }

  public void setWarningsJson(JsonNode warningsJson) {
    this.warningsJson = warningsJson;
  }

  public JsonNode getRemediationJson() {
    return remediationJson;
  }

  public void setRemediationJson(JsonNode remediationJson) {
    this.remediationJson = remediationJson;
  }

  public OffsetDateTime getLastEvaluatedAt() {
    return lastEvaluatedAt;
  }

  public void setLastEvaluatedAt(OffsetDateTime lastEvaluatedAt) {
    this.lastEvaluatedAt = lastEvaluatedAt;
  }
}
