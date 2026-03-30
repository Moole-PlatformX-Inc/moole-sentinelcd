package com.sentinelcd.agentcontrol.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sentinelcd.common.security.BaseSecurityConfig;
import com.sentinelcd.common.security.jwt.JwtTokenProvider;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.context.TestPropertySource;

@WebMvcTest(HealthController.class)
@Import(BaseSecurityConfig.class)
@TestPropertySource(
    properties = {
      "app.jwt.secret=cdplatform-jwt-secret-key-that-is-at-least-64-bytes-long-for-hs512-algorithm-security",
      "app.jwt.expiration-ms=3600000"
    })
class HealthControllerTest {

  @Autowired private MockMvc mockMvc;

  @MockBean private JwtTokenProvider jwtTokenProvider;

  @MockBean private UserDetailsService userDetailsService;

  @Test
  @DisplayName("should return 200 with health data")
  void shouldReturnHealthData() throws Exception {
    mockMvc
        .perform(get("/api/v1/health"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success").value(true))
        .andExpect(jsonPath("$.data.service").value("agent-control-service"))
        .andExpect(jsonPath("$.data.status").value("UP"))
        .andExpect(jsonPath("$.data.timestamp").isNotEmpty());
  }

  @Test
  @DisplayName("should return success flag as true")
  void shouldReturnSuccessFlag() throws Exception {
    mockMvc
        .perform(get("/api/v1/health"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success").value(true));
  }
}
