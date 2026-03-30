package com.sentinelcd.auth.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

/** Maps an external IdP group key from the ID token to a platform {@link RoleName}. */
@Entity
@Table(name = "oidc_group_role_mappings")
public class OidcGroupRoleMapping {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;

  @Column(name = "organization_id")
  private UUID organizationId;

  @Column(name = "external_group_key", nullable = false, length = 512)
  private String externalGroupKey;

  @Enumerated(EnumType.STRING)
  @Column(name = "role_name", nullable = false, length = 50)
  private RoleName roleName;

  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;

  public OidcGroupRoleMapping() {}

  public OidcGroupRoleMapping(
      UUID organizationId, String externalGroupKey, RoleName roleName) {
    this.organizationId = organizationId;
    this.externalGroupKey = externalGroupKey;
    this.roleName = roleName;
  }

  @PrePersist
  void prePersist() {
    Instant now = Instant.now();
    this.createdAt = now;
    this.updatedAt = now;
  }

  @PreUpdate
  void preUpdate() {
    this.updatedAt = Instant.now();
  }

  public UUID getId() {
    return id;
  }

  public UUID getOrganizationId() {
    return organizationId;
  }

  public void setOrganizationId(UUID organizationId) {
    this.organizationId = organizationId;
  }

  public String getExternalGroupKey() {
    return externalGroupKey;
  }

  public void setExternalGroupKey(String externalGroupKey) {
    this.externalGroupKey = externalGroupKey;
  }

  public RoleName getRoleName() {
    return roleName;
  }

  public void setRoleName(RoleName roleName) {
    this.roleName = roleName;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }

  public Instant getUpdatedAt() {
    return updatedAt;
  }
}
