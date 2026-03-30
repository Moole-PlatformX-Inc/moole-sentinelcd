package com.sentinelcd.auth.entity;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class RoleTest {

  @Test
  @DisplayName("should create role with name and description")
  void shouldCreateRole() {
    Role role = new Role(RoleName.DEVELOPER, "Developer role");
    assertThat(role.getName()).isEqualTo(RoleName.DEVELOPER);
    assertThat(role.getDescription()).isEqualTo("Developer role");
  }

  @Test
  @DisplayName("should get and set id")
  void shouldGetSetId() {
    Role role = new Role(RoleName.VIEWER, "Viewer");
    role.setId(1L);
    assertThat(role.getId()).isEqualTo(1L);
  }

  @Test
  @DisplayName("should get and set name")
  void shouldGetSetName() {
    Role role = new Role(RoleName.VIEWER, "Viewer");
    role.setName(RoleName.PLATFORM_ADMIN);
    assertThat(role.getName()).isEqualTo(RoleName.PLATFORM_ADMIN);
  }

  @Test
  @DisplayName("should get and set description")
  void shouldGetSetDescription() {
    Role role = new Role(RoleName.VIEWER, "Viewer");
    role.setDescription("Updated");
    assertThat(role.getDescription()).isEqualTo("Updated");
  }
}
