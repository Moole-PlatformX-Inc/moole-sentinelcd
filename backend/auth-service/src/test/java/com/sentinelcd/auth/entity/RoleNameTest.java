package com.sentinelcd.auth.entity;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class RoleNameTest {

  @Test
  @DisplayName("should have four role values")
  void shouldHaveFourValues() {
    assertThat(RoleName.values()).hasSize(4);
  }

  @Test
  @DisplayName("should contain expected roles")
  void shouldContainExpectedRoles() {
    assertThat(RoleName.values())
        .containsExactly(
            RoleName.PLATFORM_ADMIN,
            RoleName.DEVOPS_ENGINEER,
            RoleName.DEVELOPER,
            RoleName.VIEWER);
  }

  @Test
  @DisplayName("should convert from string")
  void shouldConvertFromString() {
    assertThat(RoleName.valueOf("PLATFORM_ADMIN")).isEqualTo(RoleName.PLATFORM_ADMIN);
  }
}
