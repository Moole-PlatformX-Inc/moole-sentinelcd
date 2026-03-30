package com.sentinelcd.auth.dto;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class PermissionTest {

  @Test
  @DisplayName("should have 15 permission values")
  void shouldHaveExpectedCount() {
    assertThat(Permission.values()).hasSize(15);
  }

  @Test
  @DisplayName("should contain core permissions")
  void shouldContainCorePermissions() {
    assertThat(Permission.values())
        .contains(
            Permission.PIPELINE_CREATE,
            Permission.PIPELINE_READ,
            Permission.DEPLOYMENT_CREATE,
            Permission.SYSTEM_ADMIN);
  }

  @Test
  @DisplayName("should convert from string")
  void shouldConvertFromString() {
    assertThat(Permission.valueOf("SYSTEM_ADMIN")).isEqualTo(Permission.SYSTEM_ADMIN);
  }
}
