package com.sentinelcd.discovery.controller;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sentinelcd.common.api.exception.GlobalExceptionHandler;
import com.sentinelcd.common.api.response.ApiResponse;
import com.sentinelcd.common.security.jwt.AccessDeniedHandlerImpl;
import com.sentinelcd.common.security.jwt.AuthenticationEntryPointImpl;
import com.sentinelcd.common.security.jwt.JwtTokenProvider;
import com.sentinelcd.discovery.client.GitIntegrationDiscoveryClient;
import com.sentinelcd.discovery.config.DiscoverySecurityConfig;
import com.sentinelcd.discovery.dto.DashboardSummaryResponse;
import com.sentinelcd.discovery.support.DiscoveryMvcTestConfig;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(DashboardProxyController.class)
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
class DashboardProxyControllerTest {

  @Autowired private MockMvc mockMvc;

  @MockBean private GitIntegrationDiscoveryClient gitIntegrationDiscoveryClient;
  @MockBean(name = "jwtTokenProvider") private JwtTokenProvider jwtTokenProvider;
  @MockBean private UserDetailsService userDetailsService;

  @Test
  @WithMockUser(roles = "VIEWER")
  @DisplayName("GET /api/v1/dashboard/summary proxies git-integration")
  void summaryOk() throws Exception {
    UUID orgId = UUID.randomUUID();
    DashboardSummaryResponse body = new DashboardSummaryResponse();
    body.setTotalRepositories(3);
    body.setRepositoriesWithDockerfile(1);
    body.setRepositoriesWithK8sManifest(2);
    body.setScanStatusCounts(Map.of("COMPLETED", 2L, "PENDING", 1L));
    when(gitIntegrationDiscoveryClient.getDashboardSummary(eq(orgId), eq("Bearer t")))
        .thenReturn(ApiResponse.success(body));

    mockMvc
        .perform(
            get("/api/v1/dashboard/summary")
                .header("Authorization", "Bearer t")
                .param("orgId", orgId.toString()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.totalRepositories").value(3))
        .andExpect(jsonPath("$.data.repositoriesWithDockerfile").value(1));

    verify(gitIntegrationDiscoveryClient).getDashboardSummary(eq(orgId), eq("Bearer t"));
  }
}
