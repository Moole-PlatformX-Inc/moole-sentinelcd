package com.sentinelcd.auth.dto;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class UserInfoTest {

  @Test
  @DisplayName("should create UserInfo with all fields")
  void shouldCreateUserInfo() {
    UUID id = UUID.randomUUID();
    UserInfo info = new UserInfo(id, "admin@example.com", "Admin", List.of("PLATFORM_ADMIN"));

    assertThat(info.getId()).isEqualTo(id);
    assertThat(info.getEmail()).isEqualTo("admin@example.com");
    assertThat(info.getFullName()).isEqualTo("Admin");
    assertThat(info.getRoles()).containsExactly("PLATFORM_ADMIN");
  }
}
