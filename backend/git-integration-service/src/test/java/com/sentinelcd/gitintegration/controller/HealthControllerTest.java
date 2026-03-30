package com.sentinelcd.gitintegration.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sentinelcd.common.security.BaseSecurityConfig;
import com.sentinelcd.gitintegration.service.DashboardSummaryService;
import com.sentinelcd.gitintegration.service.CredentialTokenResolver;
import com.sentinelcd.gitintegration.service.DiscoveryJobWorker;
import com.sentinelcd.gitintegration.service.DiscoveryOrchestrationService;
import com.sentinelcd.gitintegration.service.GitHubClient;
import com.sentinelcd.gitintegration.service.OrganizationService;
import com.sentinelcd.gitintegration.service.RepositoryInventoryService;
import com.sentinelcd.gitintegration.service.RepositoryTechnologyScanService;
import com.sentinelcd.gitintegration.service.K8sManifestContentService;
import com.sentinelcd.gitintegration.repository.RepositoryManifestGroupJpaRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(HealthController.class)
@Import(BaseSecurityConfig.class)
@TestPropertySource(
    properties = {
      "app.jwt.secret=ThisIsA32ByteLongSecretKeyForAES123",
      "app.jwt.expiration-ms=3600000"
    })
class HealthControllerTest {

  @Autowired private MockMvc mockMvc;
  @MockBean private DashboardSummaryService dashboardSummaryService;
  @MockBean private OrganizationService organizationService;
  @MockBean private GitHubClient gitHubClient;
  @MockBean private DiscoveryJobWorker discoveryJobWorker;
  @MockBean private DiscoveryOrchestrationService discoveryOrchestrationService;
  @MockBean private RepositoryInventoryService repositoryInventoryService;
  @MockBean private RepositoryTechnologyScanService repositoryTechnologyScanService;
  @MockBean private CredentialTokenResolver credentialTokenResolver;
  @MockBean private K8sManifestContentService k8sManifestContentService;
  @MockBean private RepositoryManifestGroupJpaRepository repositoryManifestGroupJpaRepository;

  @Test
  @DisplayName("should return 200 with health data")
  void shouldReturnHealthData() throws Exception {
    mockMvc
        .perform(get("/api/v1/health"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success").value(true))
        .andExpect(jsonPath("$.data.service").value("git-integration-service"))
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
