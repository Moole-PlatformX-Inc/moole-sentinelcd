package com.sentinelcd.auth.dto;

import com.sentinelcd.auth.entity.RoleName;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/** Static mapping of roles to their granted permissions. */
public final class RolePermissions {

  private static final Map<RoleName, Set<Permission>> ROLE_PERMISSIONS;

  static {
    Map<RoleName, Set<Permission>> map = new EnumMap<>(RoleName.class);

    map.put(RoleName.PLATFORM_ADMIN, EnumSet.allOf(Permission.class));

    map.put(
        RoleName.DEVOPS_ENGINEER,
        EnumSet.of(
            Permission.PIPELINE_CREATE,
            Permission.PIPELINE_READ,
            Permission.PIPELINE_UPDATE,
            Permission.PIPELINE_DELETE,
            Permission.DEPLOYMENT_CREATE,
            Permission.DEPLOYMENT_READ,
            Permission.DEPLOYMENT_APPROVE,
            Permission.DEPLOYMENT_DELETE,
            Permission.CLUSTER_MANAGE,
            Permission.CLUSTER_READ,
            Permission.ARTIFACT_READ,
            Permission.ARTIFACT_CREATE,
            Permission.LOG_READ));

    map.put(
        RoleName.DEVELOPER,
        EnumSet.of(
            Permission.PIPELINE_CREATE,
            Permission.PIPELINE_READ,
            Permission.PIPELINE_UPDATE,
            Permission.DEPLOYMENT_CREATE,
            Permission.DEPLOYMENT_READ,
            Permission.CLUSTER_READ,
            Permission.ARTIFACT_READ,
            Permission.ARTIFACT_CREATE,
            Permission.LOG_READ));

    map.put(
        RoleName.VIEWER,
        EnumSet.of(
            Permission.PIPELINE_READ,
            Permission.DEPLOYMENT_READ,
            Permission.CLUSTER_READ,
            Permission.ARTIFACT_READ,
            Permission.LOG_READ));

    ROLE_PERMISSIONS = Collections.unmodifiableMap(map);
  }

  private RolePermissions() {}

  /**
   * Returns the set of permissions for a given role.
   *
   * @param role the role name
   * @return unmodifiable set of permissions
   */
  public static Set<Permission> permissionsFor(RoleName role) {
    return ROLE_PERMISSIONS.getOrDefault(role, Collections.emptySet());
  }
}
