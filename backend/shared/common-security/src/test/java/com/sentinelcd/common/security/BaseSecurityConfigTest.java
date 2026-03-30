package com.sentinelcd.common.security;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import com.sentinelcd.common.security.jwt.AccessDeniedHandlerImpl;
import com.sentinelcd.common.security.jwt.AuthenticationEntryPointImpl;
import com.sentinelcd.common.security.jwt.JwtAuthenticationFilter;
import com.sentinelcd.common.security.jwt.JwtTokenProvider;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.test.context.TestPropertySource;

@WebMvcTest(BaseSecurityConfigTest.TestController.class)
@Import({
    BaseSecurityConfig.class,
    JwtAuthenticationFilter.class,
    AuthenticationEntryPointImpl.class,
    AccessDeniedHandlerImpl.class,
    JwtTokenProvider.class,
    ObjectMapper.class
})
@TestPropertySource(properties = {"app.jwt.secret=ThisIsA32ByteLongSecretKeyForAES123", "app.jwt.expiration-ms=3600000"})
class BaseSecurityConfigTest {

  @Autowired private MockMvc mockMvc;

  @Test
  @DisplayName("should permit access to health endpoint without authentication")
  void shouldPermitHealthEndpoint() throws Exception {
    mockMvc.perform(get("/api/v1/health")).andExpect(status().isOk());
  }

  @Test
  @DisplayName("should require authentication for other endpoints")
  void shouldRequireAuthForOtherEndpoints() throws Exception {
    mockMvc.perform(get("/api/v1/protected")).andExpect(status().isForbidden());
  }

  @RestController
  @SpringBootApplication
  static class TestController {
    @GetMapping("/api/v1/health")
    public String health() {
      return "OK";
    }

    @GetMapping("/api/v1/protected")
    public String protectedEndpoint() {
      return "secret";
    }
  }
}
