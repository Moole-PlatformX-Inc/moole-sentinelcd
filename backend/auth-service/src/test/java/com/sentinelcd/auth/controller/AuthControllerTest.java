package com.sentinelcd.auth.controller;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sentinelcd.auth.dto.LoginRequest;
import com.sentinelcd.auth.dto.LoginResponse;
import com.sentinelcd.auth.dto.UserInfo;
import com.sentinelcd.common.security.jwt.AccessDeniedHandlerImpl;
import com.sentinelcd.common.security.jwt.AuthenticationEntryPointImpl;
import com.sentinelcd.common.security.jwt.JwtAuthenticationFilter;
import com.sentinelcd.common.security.jwt.JwtTokenProvider;
import com.sentinelcd.auth.security.SecurityConfig;
import com.sentinelcd.auth.service.AuthService;
import com.sentinelcd.common.api.exception.GlobalExceptionHandler;
import com.sentinelcd.common.api.exception.PlatformException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.UUID;
import com.sentinelcd.auth.service.hybrid.AuthSettingsService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import com.sentinelcd.auth.service.hybrid.SsoProviderService;

@WebMvcTest(AuthController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class, AuthControllerTest.JwtAuthFilterTestConfig.class})
class AuthControllerTest {

  @Autowired private MockMvc mockMvc;
  @Autowired private ObjectMapper objectMapper;

  @MockBean private AuthService authService;
  @MockBean private JwtTokenProvider jwtTokenProvider;
  @MockBean private UserDetailsService userDetailsService;
  @MockBean private SsoProviderService ssoProviderService;
  @MockBean private AuthSettingsService authSettingsService;

  @TestConfiguration
  static class JwtAuthFilterTestConfig {
    @Bean
    JwtAuthenticationFilter jwtAuthenticationFilter(
        JwtTokenProvider tokenProvider, UserDetailsService userDetailsService) {
      // Use a real filter instance so GenericFilterBean initialization doesn't NPE.
      return new JwtAuthenticationFilter(tokenProvider, userDetailsService);
    }

    @Bean
    AuthenticationEntryPointImpl authenticationEntryPointImpl(ObjectMapper objectMapper) {
      return new AuthenticationEntryPointImpl(objectMapper);
    }

    @Bean
    AccessDeniedHandlerImpl accessDeniedHandlerImpl(ObjectMapper objectMapper) {
      return new AccessDeniedHandlerImpl(objectMapper);
    }
  }

  @Nested
  @DisplayName("POST /api/v1/auth/login")
  class LoginEndpoint {

    @Test
    @DisplayName("should return 200 with token on valid credentials")
    void shouldReturnTokenOnValidCredentials() throws Exception {
      LoginRequest request = new LoginRequest("admin@example.com", "password");
      LoginResponse response = new LoginResponse("jwt-token", 3600000L);
      when(authService.login(org.mockito.ArgumentMatchers.any())).thenReturn(response);

      mockMvc
          .perform(
              post("/api/v1/auth/login")
                  .contentType(MediaType.APPLICATION_JSON)
                  .content(objectMapper.writeValueAsString(request)))
          .andExpect(status().isOk())
          .andExpect(jsonPath("$.success").value(true))
          .andExpect(jsonPath("$.data.token").value("jwt-token"))
          .andExpect(jsonPath("$.data.tokenType").value("Bearer"))
          .andExpect(jsonPath("$.data.expiresIn").value(3600000));
    }

    @Test
    @DisplayName("should return 401 on invalid credentials")
    void shouldReturn401OnInvalidCredentials() throws Exception {
      LoginRequest request = new LoginRequest("bad@example.com", "wrong");
      when(authService.login(org.mockito.ArgumentMatchers.any()))
          .thenThrow(new PlatformException("Invalid email or password", HttpStatus.UNAUTHORIZED));

      mockMvc
          .perform(
              post("/api/v1/auth/login")
                  .contentType(MediaType.APPLICATION_JSON)
                  .content(objectMapper.writeValueAsString(request)))
          .andExpect(status().isUnauthorized())
          .andExpect(jsonPath("$.message").value("Invalid email or password"));
    }

    @Test
    @DisplayName("should return 400 when email is blank")
    void shouldReturn400WhenEmailBlank() throws Exception {
      LoginRequest request = new LoginRequest("", "password");

      mockMvc
          .perform(
              post("/api/v1/auth/login")
                  .contentType(MediaType.APPLICATION_JSON)
                  .content(objectMapper.writeValueAsString(request)))
          .andExpect(status().isBadRequest())
          .andExpect(jsonPath("$.message").value("Validation failed"));
    }

    @Test
    @DisplayName("should return 400 when password is blank")
    void shouldReturn400WhenPasswordBlank() throws Exception {
      LoginRequest request = new LoginRequest("admin@example.com", "");

      mockMvc
          .perform(
              post("/api/v1/auth/login")
                  .contentType(MediaType.APPLICATION_JSON)
                  .content(objectMapper.writeValueAsString(request)))
          .andExpect(status().isBadRequest());
    }

  }

  @Nested
  @DisplayName("GET /api/v1/auth/me")
  class MeEndpoint {

    @Test
    @WithMockUser(username = "admin@example.com")
    @DisplayName("should return user info for authenticated user")
    void shouldReturnUserInfo() throws Exception {
      UserInfo info =
          new UserInfo(
              UUID.randomUUID(), "admin@example.com", "Admin", List.of("PLATFORM_ADMIN"));
      when(authService.getCurrentUser("admin@example.com")).thenReturn(info);

      mockMvc
          .perform(get("/api/v1/auth/me"))
          .andExpect(status().isOk())
          .andExpect(jsonPath("$.success").value(true))
          .andExpect(jsonPath("$.data.email").value("admin@example.com"))
          .andExpect(jsonPath("$.data.fullName").value("Admin"));
    }

    @Test
    @DisplayName("should return 401 when not authenticated")
    void shouldReturn401WhenNotAuthenticated() throws Exception {
      mockMvc.perform(get("/api/v1/auth/me")).andExpect(status().isUnauthorized());
    }
  }

  @Nested
  @DisplayName("GET /api/v1/auth/permissions")
  class PermissionsEndpoint {

    @Test
    @WithMockUser(username = "admin@example.com")
    @DisplayName("should return permissions for authenticated user")
    void shouldReturnPermissions() throws Exception {
      when(authService.getPermissions("admin@example.com"))
          .thenReturn(List.of("PIPELINE_CREATE", "SYSTEM_ADMIN"));

      mockMvc
          .perform(get("/api/v1/auth/permissions"))
          .andExpect(status().isOk())
          .andExpect(jsonPath("$.success").value(true))
          .andExpect(jsonPath("$.data").isArray())
          .andExpect(jsonPath("$.data[0]").value("PIPELINE_CREATE"));
    }
  }

  @Nested
  @DisplayName("GET /api/v1/auth/health")
  class HealthEndpoint {

    @Test
    @DisplayName("should return 200 without authentication")
    void shouldReturnHealth() throws Exception {
      mockMvc
          .perform(get("/api/v1/auth/health"))
          .andExpect(status().isOk())
          .andExpect(jsonPath("$.success").value(true))
          .andExpect(jsonPath("$.data.service").value("auth-service"))
          .andExpect(jsonPath("$.data.status").value("UP"));
    }
  }
}
