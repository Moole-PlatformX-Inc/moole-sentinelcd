package com.sentinelcd.auth.service.hybrid.oidc;

import com.sentinelcd.auth.entity.OidcGroupRoleMapping;
import com.sentinelcd.auth.entity.Role;
import com.sentinelcd.auth.repository.OidcGroupRoleMappingRepository;
import com.sentinelcd.auth.repository.RoleRepository;
import com.sentinelcd.common.api.exception.PlatformException;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

/**
 * Resolves extra {@link Role} grants from IdP group claims using configured mappings.
 *
 * <p>Org-scoped mappings (non-null {@code organizationId}) apply when {@code activeOrganizationId}
 * matches; global mappings ({@code organizationId} null) always apply when the user is in the
 * matching external group.
 */
@Service
public class OidcGroupRoleMappingService {

  private final OidcGroupRoleMappingRepository mappingRepository;
  private final RoleRepository roleRepository;

  public OidcGroupRoleMappingService(
      OidcGroupRoleMappingRepository mappingRepository, RoleRepository roleRepository) {
    this.mappingRepository = mappingRepository;
    this.roleRepository = roleRepository;
  }

  public Set<Role> resolveRolesFromGroups(
      Collection<String> externalGroups, UUID activeOrganizationId) {
    if (CollectionUtils.isEmpty(externalGroups)) {
      return Set.of();
    }
    List<OidcGroupRoleMapping> rows =
        mappingRepository.findByExternalGroupKeyIn(
            externalGroups.stream().filter(g -> g != null && !g.isBlank()).distinct().toList());
    Set<Role> out = new LinkedHashSet<>();
    for (OidcGroupRoleMapping row : rows) {
      if (!applies(row.getOrganizationId(), activeOrganizationId)) {
        continue;
      }
      Role role =
          roleRepository
              .findByName(row.getRoleName())
              .orElseThrow(
                  () ->
                      new PlatformException(
                          "Role not found for mapping: " + row.getRoleName(),
                          HttpStatus.INTERNAL_SERVER_ERROR));
      out.add(role);
    }
    return out;
  }

  private static boolean applies(UUID mappingOrgId, UUID activeOrganizationId) {
    if (mappingOrgId == null) {
      return true;
    }
    return activeOrganizationId != null && mappingOrgId.equals(activeOrganizationId);
  }
}
