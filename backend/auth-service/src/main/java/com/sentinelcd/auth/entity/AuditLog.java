package com.sentinelcd.auth.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Persisted authentication/audit event payloads. */
@Entity
@Table(name = "audit_logs")
public class AuditLog {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;

  @ManyToOne(optional = true)
  @JoinColumn(name = "actor_user_id")
  private User actorUser;

  @Column(nullable = false, length = 100)
  private String action;

  @Column(nullable = false, length = 100)
  private String entityType;

  @Column(name = "entity_id")
  private String entityId;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "request_payload_json", columnDefinition = "jsonb", nullable = false)
  private String requestPayloadJson;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "response_payload_json", columnDefinition = "jsonb")
  private String responsePayloadJson;

  @Column(nullable = false, length = 50)
  private String status;

  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  protected AuditLog() {}

  @PrePersist
  protected void onCreate() {
    this.createdAt = Instant.now();
  }

  public AuditLog(
      User actorUser,
      String action,
      String entityType,
      String entityId,
      String requestPayloadJson,
      String responsePayloadJson,
      String status) {
    this.actorUser = actorUser;
    this.action = action;
    this.entityType = entityType;
    this.entityId = entityId;
    this.requestPayloadJson = requestPayloadJson;
    this.responsePayloadJson = responsePayloadJson;
    this.status = status;
  }

  public UUID getId() {
    return id;
  }

  public User getActorUser() {
    return actorUser;
  }

  public String getAction() {
    return action;
  }

  public String getEntityType() {
    return entityType;
  }

  public String getEntityId() {
    return entityId;
  }

  public String getRequestPayloadJson() {
    return requestPayloadJson;
  }

  public String getResponsePayloadJson() {
    return responsePayloadJson;
  }

  public String getStatus() {
    return status;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }
}

