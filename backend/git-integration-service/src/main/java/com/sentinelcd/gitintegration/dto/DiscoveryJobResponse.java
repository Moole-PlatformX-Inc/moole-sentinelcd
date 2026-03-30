package com.sentinelcd.gitintegration.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

public class DiscoveryJobResponse {

  private UUID id;
  private UUID orgId;
  private UUID repoId;
  private String jobType;
  private String status;
  private OffsetDateTime startedAt;
  private OffsetDateTime completedAt;
  private String errorMessage;
  private Integer totalRepos;
  private Integer processedRepos;
  private Integer successRepos;
  private Integer failedRepos;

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

  public UUID getRepoId() {
    return repoId;
  }

  public void setRepoId(UUID repoId) {
    this.repoId = repoId;
  }

  public String getJobType() {
    return jobType;
  }

  public void setJobType(String jobType) {
    this.jobType = jobType;
  }

  public String getStatus() {
    return status;
  }

  public void setStatus(String status) {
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
