package com.sentinelcd.auth.dto;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class LoginResponseTest {

  @Test
  @DisplayName("should create response with token and expiry")
  void shouldCreateResponse() {
    LoginResponse response = new LoginResponse("jwt-token", 3600000L);
    assertThat(response.getToken()).isEqualTo("jwt-token");
    assertThat(response.getTokenType()).isEqualTo("Bearer");
    assertThat(response.getExpiresIn()).isEqualTo(3600000L);
  }
}
