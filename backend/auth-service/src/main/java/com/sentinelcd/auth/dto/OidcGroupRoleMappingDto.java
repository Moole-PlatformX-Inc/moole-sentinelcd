package com.sentinelcd.auth.dto;

import com.sentinelcd.auth.entity.OidcGroupRoleMapping;
import com.sentinelcd.auth.entity.RoleName;
import java.time.Instant;
import java.util.UUID;

public record OidcGroupRoleMappingDto(
    UUID id,
    UUID organizationId,
    String externalGroupKey,
    RoleName roleName,
    Instant createdAt,
    Instant updatedAt) {

  public static OidcGroupRoleMappingDto from(OidcGroupRoleMapping e) {
    return new OidcGroupRoleMappingDto(
        e.getId(),
        e.getOrganizationId(),
        e.getExternalGroupKey(),
        e.getRoleName(),
        e.getCreatedAt(),
        e.getUpdatedAt());
  }
}
