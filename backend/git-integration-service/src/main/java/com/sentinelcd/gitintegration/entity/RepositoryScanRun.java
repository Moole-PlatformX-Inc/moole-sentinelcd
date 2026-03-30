package com.sentinelcd.gitintegration.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "repository_scan_runs")
public class RepositoryScanRun {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;

  @Column(name = "repo_id")
  private UUID repoId;

  @Column(name = "org_id", nullable = false)
  private UUID orgId;

  @Enumerated(EnumType.STRING)
  @Column(name = "job_type", nullable = false)
  private JobType jobType;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private JobStatus status;

  @Column(name = "started_at")
  private OffsetDateTime startedAt;

  @Column(name = "completed_at")
  private OffsetDateTime completedAt;

  @Column(name = "error_message")
  private String errorMessage;

  @Column(name = "total_repos")
  private Integer totalRepos;

  @Column(name = "processed_repos")
  private Integer processedRepos;

  @Column(name = "success_repos")
  private Integer successRepos;

  @Column(name = "failed_repos")
  private Integer failedRepos;

  public enum JobType {
    ORG_DISCOVERY,
    REPO_RESCAN
  }

  public enum JobStatus {
    PENDING,
    RUNNING,
    COMPLETED,
    FAILED,
    PARTIAL_SUCCESS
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

  public UUID getOrgId() {
    return orgId;
  }

  public void setOrgId(UUID orgId) {
    this.orgId = orgId;
  }

  public JobType getJobType() {
    return jobType;
  }

  public void setJobType(JobType jobType) {
    this.jobType = jobType;
  }

  public JobStatus getStatus() {
    return status;
  }

  public void setStatus(JobStatus status) {
    this.status = status;
  }

  public OffsetDateTime getStartedAt() {
    return startedAt;
  }

  public void setStartedAt(OffsetDateTime startedAt) {
    this.startedAt = startedAt;
  }

  public OffsetDateTime getCompletedAt() {
    return completedAt;
  }

  public void setCompletedAt(OffsetDateTime completedAt) {
    this.completedAt = completedAt;
  }

  public String getErrorMessage() {
    return errorMessage;
  }

  public void setErrorMessage(String errorMessage) {
    this.errorMessage = errorMessage;
  }

  public Integer getTotalRepos() {
    return totalRepos;
  }

  public void setTotalRepos(Integer totalRepos) {
    this.totalRepos = totalRepos;
  }

  public Integer getProcessedRepos() {
    return processedRepos;
  }

  public void setProcessedRepos(Integer processedRepos) {
    this.processedRepos = processedRepos;
  }

  public Integer getSuccessRepos() {
    return successRepos;
  }

  public void setSuccessRepos(Integer successRepos) {
    this.successRepos = successRepos;
  }

  public Integer getFailedRepos() {
    return failedRepos;
  }

  public void setFailedRepos(Integer failedRepos) {
    this.failedRepos = failedRepos;
  }
}
