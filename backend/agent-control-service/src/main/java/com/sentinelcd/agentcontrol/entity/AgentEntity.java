package com.sentinelcd.agentcontrol.entity;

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
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "agents")
public class AgentEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;

  @Column(name = "org_id", nullable = false)
  private UUID orgId;

  @Column(name = "cluster_id")
  private UUID clusterId;

  @Column(name = "agent_name", nullable = false)
  private String agentName;

  @Column(length = 64)
  private String version;

  @Column(nullable = false, length = 32)
  private String status;

  @Column(name = "last_heartbeat_at")
  private OffsetDateTime lastHeartbeatAt;

  @Column(name = "registration_token_hash", length = 128)
  private String registrationTokenHash;

  @Column(name = "certificate_thumbprint", length = 128)
  private String certificateThumbprint;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "allowed_namespaces_json", nullable = false)
  private JsonNode allowedNamespacesJson;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "allowed_operations_json", nullable = false)
  private JsonNode allowedOperationsJson;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "supported_environments_json", nullable = false)
  private JsonNode supportedEnvironmentsJson;

  @Column(name = "application_label", nullable = false, length = 64)
  private String applicationLabel;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "startup_metadata_json", nullable = false)
  private JsonNode startupMetadataJson;

  @Column(name = "local_dev_mode", nullable = false)
  private boolean localDevMode;

  @Column(name = "created_at", nullable = false)
  private OffsetDateTime createdAt;

  @Column(name = "updated_at", nullable = false)
  private OffsetDateTime updatedAt;

  @PrePersist
  @PreUpdate
  void touch() {
    OffsetDateTime n = OffsetDateTime.now();
    if (createdAt == null) {
      createdAt = n;
    }
    updatedAt = n;
  }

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

  public UUID getClusterId() {
    return clusterId;
  }

  public void setClusterId(UUID clusterId) {
    this.clusterId = clusterId;
  }

  public String getAgentName() {
    return agentName;
  }

  public void setAgentName(String agentName) {
    this.agentName = agentName;
  }

  public String getVersion() {
    return version;
  }

  public void setVersion(String version) {
    this.version = version;
  }

  public String getStatus() {
    return status;
  }

  public void setStatus(String status) {
    this.status = status;
  }

  public OffsetDateTime getLastHeartbeatAt() {
    return lastHeartbeatAt;
  }

  public void setLastHeartbeatAt(OffsetDateTime lastHeartbeatAt) {
    this.lastHeartbeatAt = lastHeartbeatAt;
  }

  public String getRegistrationTokenHash() {
    return registrationTokenHash;
  }

  public void setRegistrationTokenHash(String registrationTokenHash) {
    this.registrationTokenHash = registrationTokenHash;
  }

  public String getCertificateThumbprint() {
    return certificateThumbprint;
  }

  public void setCertificateThumbprint(String certificateThumbprint) {
    this.certificateThumbprint = certificateThumbprint;
  }

  public JsonNode getAllowedNamespacesJson() {
    return allowedNamespacesJson;
  }

  public void setAllowedNamespacesJson(JsonNode allowedNamespacesJson) {
    this.allowedNamespacesJson = allowedNamespacesJson;
  }

  public JsonNode getAllowedOperationsJson() {
    return allowedOperationsJson;
  }

  public void setAllowedOperationsJson(JsonNode allowedOperationsJson) {
    this.allowedOperationsJson = allowedOperationsJson;
  }

  public JsonNode getSupportedEnvironmentsJson() {
    return supportedEnvironmentsJson;
  }

  public void setSupportedEnvironmentsJson(JsonNode supportedEnvironmentsJson) {
    this.supportedEnvironmentsJson = supportedEnvironmentsJson;
  }

  public String getApplicationLabel() {
    return applicationLabel;
  }

  public void setApplicationLabel(String applicationLabel) {
    this.applicationLabel = applicationLabel;
  }

  public JsonNode getStartupMetadataJson() {
    return startupMetadataJson;
  }

  public void setStartupMetadataJson(JsonNode startupMetadataJson) {
    this.startupMetadataJson = startupMetadataJson;
  }

  public boolean isLocalDevMode() {
    return localDevMode;
  }

  public void setLocalDevMode(boolean localDevMode) {
    this.localDevMode = localDevMode;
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

