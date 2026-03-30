package com.sentinelcd.auth.dto;

import static org.assertj.core.api.Assertions.assertThat;

import com.sentinelcd.auth.entity.RoleName;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class RolePermissionsTest {

  @Test
  @DisplayName("PLATFORM_ADMIN should have all permissions")
  void platformAdminShouldHaveAll() {
    Set<Permission> perms = RolePermissions.permissionsFor(RoleName.PLATFORM_ADMIN);
    assertThat(perms).containsExactlyInAnyOrder(Permission.values());
  }

  @Test
  @DisplayName("VIEWER should have read-only permissions")
  void viewerShouldHaveReadOnly() {
    Set<Permission> perms = RolePermissions.permissionsFor(RoleName.VIEWER);
    assertThat(perms)
        .containsExactlyInAnyOrder(
            Permission.PIPELINE_READ,
            Permission.DEPLOYMENT_READ,
            Permission.CLUSTER_READ,
            Permission.ARTIFACT_READ,
            Permission.LOG_READ);
  }

  @Test
  @DisplayName("DEVELOPER should not have SYSTEM_ADMIN permission")
  void developerShouldNotHaveSystemAdmin() {
    Set<Permission> perms = RolePermissions.permissionsFor(RoleName.DEVELOPER);
    assertThat(perms).doesNotContain(Permission.SYSTEM_ADMIN);
  }

  @Test
  @DisplayName("DEVOPS_ENGINEER should have deployment permissions")
  void devopsShouldHaveDeploymentPerms() {
    Set<Permission> perms = RolePermissions.permissionsFor(RoleName.DEVOPS_ENGINEER);
    assertThat(perms)
        .contains(
            Permission.DEPLOYMENT_CREATE,
            Permission.DEPLOYMENT_READ,
            Permission.DEPLOYMENT_APPROVE,
            Permission.CLUSTER_MANAGE);
  }
}
