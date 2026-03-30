package com.sentinelcd.discovery.controller;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sentinelcd.common.api.exception.GlobalExceptionHandler;
import com.sentinelcd.common.api.response.ApiResponse;
import com.sentinelcd.common.security.jwt.AccessDeniedHandlerImpl;
import com.sentinelcd.common.security.jwt.AuthenticationEntryPointImpl;
import com.sentinelcd.common.security.jwt.JwtTokenProvider;
import com.sentinelcd.discovery.client.ManifestAnalysisDiscoveryClient;
import com.sentinelcd.discovery.client.GitIntegrationDiscoveryClient;
import com.sentinelcd.discovery.config.DiscoverySecurityConfig;
import com.sentinelcd.discovery.dto.K8sSummaryProxyResponse;
import com.sentinelcd.discovery.dto.ManifestAnalyzeProxyResponse;
import com.sentinelcd.discovery.dto.ManifestFileProxyPayload;
import com.sentinelcd.discovery.dto.RepositoryDeployabilityProxyResponse;
import com.sentinelcd.discovery.support.DiscoveryMvcTestConfig;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(ManifestAnalysisProxyController.class)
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
class ManifestAnalysisProxyControllerTest {

  @Autowired private MockMvc mockMvc;

  @MockBean private ManifestAnalysisDiscoveryClient manifestAnalysisDiscoveryClient;
  @MockBean private GitIntegrationDiscoveryClient gitIntegrationDiscoveryClient;
  @MockBean(name = "jwtTokenProvider") private JwtTokenProvider jwtTokenProvider;
  @MockBean private UserDetailsService userDetailsService;

  @Test
  @WithMockUser(roles = "VIEWER")
  @DisplayName("POST /api/v1/manifests/analyze forwards to manifest-analysis")
  void analyzeProxied() throws Exception {
    UUID repoId = UUID.randomUUID();
    when(manifestAnalysisDiscoveryClient.analyze(org.mockito.ArgumentMatchers.any(), eq("Bearer t")))
        .thenReturn(
            ApiResponse.success(
                new ManifestAnalyzeProxyResponse(1, 1, Map.of("ConfigMap", 1), List.of())));

    mockMvc
        .perform(
            post("/api/v1/manifests/analyze")
                .header("Authorization", "Bearer t")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {"repoId":"%s","files":[{"path":"a.yaml","content":"apiVersion: v1\\nkind: ConfigMap\\nmetadata: {name: x}"}]}
                    """
                        .formatted(repoId)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success").value(true))
        .andExpect(jsonPath("$.data.resourceCount").value(1));

    verify(manifestAnalysisDiscoveryClient).analyze(org.mockito.ArgumentMatchers.any(), eq("Bearer t"));
  }

  @Test
  @WithMockUser(roles = "VIEWER")
  @DisplayName("GET k8s-summary forwards to manifest-analysis")
  void summaryProxied() throws Exception {
    UUID repoId = UUID.randomUUID();
    when(manifestAnalysisDiscoveryClient.getK8sSummary(repoId, "Bearer z"))
        .thenReturn(
            ApiResponse.success(
                new K8sSummaryProxyResponse(2, 2, Map.of("Service", 2), List.of(), null)));

    mockMvc
        .perform(
            get("/api/v1/repos/{repoId}/k8s-summary", repoId).header("Authorization", "Bearer z"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.documentCount").value(2));

    verify(manifestAnalysisDiscoveryClient).getK8sSummary(repoId, "Bearer z");
  }

  @Test
  @WithMockUser(roles = "VIEWER")
  @DisplayName("GET deployability forwards to manifest-analysis")
  void deployabilityProxied() throws Exception {
    UUID repoId = UUID.randomUUID();
    when(manifestAnalysisDiscoveryClient.getDeployability(repoId, "Bearer z"))
        .thenReturn(
            ApiResponse.success(
                new RepositoryDeployabilityProxyResponse(
                    repoId, false, "NOT_DEPLOYABLE", 20, List.of(), List.of(), List.of(), null)));

    mockMvc
        .perform(
            get("/api/v1/repos/{repoId}/deployability", repoId).header("Authorization", "Bearer z"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.status").value("NOT_DEPLOYABLE"));

    verify(manifestAnalysisDiscoveryClient).getDeployability(repoId, "Bearer z");
  }

  @Test
  @WithMockUser(roles = "VIEWER")
  @DisplayName("GET k8s-resources forwards optional resourceKind")
  void listK8sWithKind() throws Exception {
    UUID repoId = UUID.randomUUID();
    when(manifestAnalysisDiscoveryClient.listK8sResources(repoId, "Deployment", "Bearer z"))
        .thenReturn(ApiResponse.success(List.of()));

    mockMvc
        .perform(
            get("/api/v1/repos/{repoId}/k8s-resources", repoId)
                .header("Authorization", "Bearer z")
                .param("resourceKind", "Deployment"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success").value(true));

    verify(manifestAnalysisDiscoveryClient).listK8sResources(repoId, "Deployment", "Bearer z");
  }

  @Test
  @WithMockUser(roles = "VIEWER")
  @DisplayName("POST k8s-analyze-from-repo fetches manifests from git integration and analyzes")
  void analyzeFromRepo() throws Exception {
    UUID repoId = UUID.randomUUID();
    when(gitIntegrationDiscoveryClient.listK8sManifests(repoId, "Bearer t"))
        .thenReturn(
            ApiResponse.success(List.of(new ManifestFileProxyPayload("k8s/a.yaml", "apiVersion: v1"))));

    when(manifestAnalysisDiscoveryClient.analyze(
            org.mockito.ArgumentMatchers.any(), eq("Bearer t")))
        .thenReturn(
            ApiResponse.success(
                new ManifestAnalyzeProxyResponse(1, 1, Map.of("ConfigMap", 1), List.of())));

    mockMvc
        .perform(
            post("/api/v1/repos/{repoId}/k8s-analyze-from-repo", repoId)
                .header("Authorization", "Bearer t"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success").value(true))
        .andExpect(jsonPath("$.data.documentCount").value(1));

    verify(gitIntegrationDiscoveryClient).listK8sManifests(repoId, "Bearer t");
    verify(manifestAnalysisDiscoveryClient).analyze(org.mockito.ArgumentMatchers.any(), eq("Bearer t"));
  }
}
