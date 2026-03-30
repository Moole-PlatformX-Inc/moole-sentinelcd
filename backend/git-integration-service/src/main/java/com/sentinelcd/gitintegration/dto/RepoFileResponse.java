package com.sentinelcd.gitintegration.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

public class RepoFileResponse {

  private UUID id;
  private UUID repoId;
  private String path;
  private String fileType;
  private String detectedKind;
  private String sha;
  private boolean active;
  private OffsetDateTime createdAt;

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

  public String getPath() {
    return path;
  }

  public void setPath(String path) {
    this.path = path;
  }

  public String getFileType() {
    return fileType;
  }

  public void setFileType(String fileType) {
    this.fileType = fileType;
  }

  public String getDetectedKind() {
    return detectedKind;
  }

  public void setDetectedKind(String detectedKind) {
    this.detectedKind = detectedKind;
  }

  public String getSha() {
    return sha;
  }

  public void setSha(String sha) {
    this.sha = sha;
  }

  public boolean isActive() {
    return active;
  }

  public void setActive(boolean active) {
    this.active = active;
  }

  public OffsetDateTime getCreatedAt() {
    return createdAt;
  }

  public void setCreatedAt(OffsetDateTime createdAt) {
    this.createdAt = createdAt;
  }
}
