package com.sentinelcd.discovery.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sentinelcd.common.api.exception.GlobalExceptionHandler;
import com.sentinelcd.common.api.exception.PlatformException;
import com.sentinelcd.common.api.response.ApiResponse;
import com.sentinelcd.common.security.jwt.AccessDeniedHandlerImpl;
import com.sentinelcd.common.security.jwt.AuthenticationEntryPointImpl;
import com.sentinelcd.common.security.jwt.JwtTokenProvider;
import com.sentinelcd.discovery.client.GitIntegrationDiscoveryClient;
import com.sentinelcd.discovery.config.DiscoverySecurityConfig;
import com.sentinelcd.discovery.dto.CreateDiscoveryJobRequest;
import com.sentinelcd.discovery.dto.DiscoveryJobResponse;
import com.sentinelcd.discovery.support.DiscoveryMvcTestConfig;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(DiscoveryJobProxyController.class)
@Import({
  DiscoverySecurityConfig.class,
  GlobalExceptionHandler.class,
  AuthenticationEntryPointImpl.class,
  AccessDeniedHandlerImpl.class,
  DiscoveryMvcTestConfig.class
})
@TestPropertySource(
    properties = {
      "app.jwt.secret=ThisIsA32ByteLongSecretKeyForAES123",
      "app.jwt.expiration-ms=3600000",
      "spring.main.allow-bean-definition-overriding=true"
    })
class DiscoveryJobProxyControllerTest {

  @Autowired private MockMvc mockMvc;
  @Autowired private ObjectMapper objectMapper;

  @MockBean private GitIntegrationDiscoveryClient gitIntegrationDiscoveryClient;
  @MockBean(name = "jwtTokenProvider") private JwtTokenProvider jwtTokenProvider;
  @MockBean private UserDetailsService userDetailsService;

  @Nested
  @DisplayName("POST /api/v1/discovery/jobs")
  class CreateJob {

    @Test
    @WithMockUser(roles = "PLATFORM_ADMIN")
    @DisplayName("returns 201 and proxied body")
    void created() throws Exception {
      UUID orgId = UUID.randomUUID();
      CreateDiscoveryJobRequest req = new CreateDiscoveryJobRequest();
      req.setOrgId(orgId);

      DiscoveryJobResponse data = new DiscoveryJobResponse();
      data.setId(UUID.randomUUID());
      data.setOrgId(orgId);
      data.setStatus("COMPLETED");
      when(gitIntegrationDiscoveryClient.createJob(
              any(CreateDiscoveryJobRequest.class), eq("Bearer unit-test-token")))
          .thenReturn(ApiResponse.success(data));

      mockMvc
          .perform(
              post("/api/v1/discovery/jobs")
                  .header("Authorization", "Bearer unit-test-token")
                  .contentType(MediaType.APPLICATION_JSON)
                  .content(objectMapper.writeValueAsString(req)))
          .andExpect(status().isCreated())
          .andExpect(jsonPath("$.success").value(true))
          .andExpect(jsonPath("$.data.status").value("COMPLETED"));

      verify(gitIntegrationDiscoveryClient)
          .createJob(
              argThat(r -> orgId.equals(r.getOrgId())), eq("Bearer unit-test-token"));
    }

    @Test
    @WithMockUser(roles = "DEVELOPER")
    @DisplayName("returns 403 when not admin")
    void forbiddenForNonAdmin() throws Exception {
      CreateDiscoveryJobRequest req = new CreateDiscoveryJobRequest();
      req.setOrgId(UUID.randomUUID());

      mockMvc
          .perform(
              post("/api/v1/discovery/jobs")
                  .header("Authorization", "Bearer t")
                  .contentType(MediaType.APPLICATION_JSON)
                  .content(objectMapper.writeValueAsString(req)))
          .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "PLATFORM_ADMIN")
    @DisplayName("returns 400 when orgId missing")
    void validation() throws Exception {
      mockMvc
          .perform(
              post("/api/v1/discovery/jobs")
                  .header("Authorization", "Bearer t")
                  .contentType(MediaType.APPLICATION_JSON)
                  .content("{}"))
          .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(roles = "PLATFORM_ADMIN")
    @DisplayName("returns downstream error as PlatformException status")
    void proxyError() throws Exception {
      UUID orgId = UUID.randomUUID();
      CreateDiscoveryJobRequest req = new CreateDiscoveryJobRequest();
      req.setOrgId(orgId);
      when(gitIntegrationDiscoveryClient.createJob(
              any(CreateDiscoveryJobRequest.class), eq("Bearer t")))
          .thenThrow(new PlatformException("Git integration unavailable", HttpStatus.BAD_GATEWAY));

      mockMvc
          .perform(
              post("/api/v1/discovery/jobs")
                  .header("Authorization", "Bearer t")
                  .contentType(MediaType.APPLICATION_JSON)
                  .content(objectMapper.writeValueAsString(req)))
          .andExpect(status().isBadGateway());
    }
  }

  @Nested
  @DisplayName("GET /api/v1/discovery/jobs/{jobId}")
  class GetJob {

    @Test
    @WithMockUser(roles = "VIEWER")
    @DisplayName("returns job")
    void ok() throws Exception {
      UUID jobId = UUID.randomUUID();
      DiscoveryJobResponse data = new DiscoveryJobResponse();
      data.setId(jobId);
      data.setStatus("RUNNING");
      when(gitIntegrationDiscoveryClient.getJob(eq(jobId), eq("Bearer t")))
          .thenReturn(ApiResponse.success(data));

      mockMvc
          .perform(
              get("/api/v1/discovery/jobs/" + jobId).header("Authorization", "Bearer t"))
          .andExpect(status().isOk())
          .andExpect(jsonPath("$.data.status").value("RUNNING"));
    }

    @Test
    @DisplayName("returns 401 without authentication")
    void unauthorized() throws Exception {
      UUID jobId = UUID.randomUUID();
      mockMvc.perform(get("/api/v1/discovery/jobs/" + jobId)).andExpect(status().isUnauthorized());
    }
  }
}
