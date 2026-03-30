package com.sentinelcd.auth.dto;

import com.sentinelcd.auth.entity.RoleName;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record CreateOidcGroupRoleMappingRequest(
    UUID organizationId,
    @NotBlank String externalGroupKey,
    @NotNull RoleName roleName) {}
