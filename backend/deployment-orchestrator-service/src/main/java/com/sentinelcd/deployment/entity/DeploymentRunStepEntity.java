package com.sentinelcd.deployment.entity;

import com.sentinelcd.deployment.domain.DeploymentStepStatus;
import com.sentinelcd.deployment.domain.DeploymentStepType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(
    name = "deployment_run_steps",
    uniqueConstraints = @UniqueConstraint(columnNames = {"deployment_run_id", "step_order"}))
public class DeploymentRunStepEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;

  @Column(name = "deployment_run_id", nullable = false)
  private UUID deploymentRunId;

  @Column(name = "step_order", nullable = false)
  private int stepOrder;

  @Enumerated(EnumType.STRING)
  @Column(name = "step_type", nullable = false, length = 64)
  private DeploymentStepType stepType;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 32)
  private DeploymentStepStatus status;

  @Column private String message;

  @Column(name = "started_at")
  private OffsetDateTime startedAt;

  @Column(name = "finished_at")
  private OffsetDateTime finishedAt;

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

  public int getStepOrder() {
    return stepOrder;
  }

  public void setStepOrder(int stepOrder) {
    this.stepOrder = stepOrder;
  }

  public DeploymentStepType getStepType() {
    return stepType;
  }

  public void setStepType(DeploymentStepType stepType) {
    this.stepType = stepType;
  }

  public DeploymentStepStatus getStatus() {
    return status;
  }

  public void setStatus(DeploymentStepStatus status) {
    this.status = status;
  }

  public String getMessage() {
    return message;
  }

  public void setMessage(String message) {
    this.message = message;
  }

  public OffsetDateTime getStartedAt() {
    return startedAt;
  }

  public void setStartedAt(OffsetDateTime startedAt) {
    this.startedAt = startedAt;
  }

  public OffsetDateTime getFinishedAt() {
    return finishedAt;
  }

  public void setFinishedAt(OffsetDateTime finishedAt) {
    this.finishedAt = finishedAt;
  }
}
