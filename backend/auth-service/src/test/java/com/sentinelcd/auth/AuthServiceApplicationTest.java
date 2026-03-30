package com.sentinelcd.auth;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class AuthServiceApplicationTest {

  @Test
  @DisplayName("should create application instance")
  void shouldCreateApplication() {
    AuthServiceApplication app = new AuthServiceApplication();
    assertThat(app).isNotNull();
  }
}
