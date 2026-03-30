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
import com.sentinelcd.discovery.client.GitIntegrationDiscoveryClient;
import com.sentinelcd.discovery.client.ManifestAnalysisDiscoveryClient;
import com.sentinelcd.discovery.config.DiscoverySecurityConfig;
import com.sentinelcd.discovery.dto.DiscoveryJobResponse;
import com.sentinelcd.discovery.dto.RepoFilePageResponse;
import com.sentinelcd.discovery.dto.RepoPageResponse;
import com.sentinelcd.discovery.dto.RepoResponse;
import com.sentinelcd.discovery.dto.RepositoryDeployabilityProxyResponse;
import com.sentinelcd.discovery.dto.RepositoryDetailAggregateResponse;
import com.sentinelcd.discovery.dto.TechStackEntryResponse;
import com.sentinelcd.discovery.service.RepositoryDetailAggregateService;
import com.sentinelcd.discovery.support.DiscoveryMvcTestConfig;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(RepositoryInventoryProxyController.class)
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
class RepositoryInventoryProxyControllerTest {

  @Autowired private MockMvc mockMvc;

  @MockBean private GitIntegrationDiscoveryClient gitIntegrationDiscoveryClient;
  @MockBean private ManifestAnalysisDiscoveryClient manifestAnalysisDiscoveryClient;
  @MockBean private RepositoryDetailAggregateService repositoryDetailAggregateService;
  @MockBean(name = "jwtTokenProvider") private JwtTokenProvider jwtTokenProvider;
  @MockBean private UserDetailsService userDetailsService;

  @Nested
  @DisplayName("GET /api/v1/repos")
  class ListRepos {

    @Test
    @WithMockUser(roles = "VIEWER")
    @DisplayName("proxies list with filters and pagination")
    void listOk() throws Exception {
      UUID orgId = UUID.randomUUID();
      RepoPageResponse page = new RepoPageResponse();
      page.setContent(new java.util.ArrayList<>());
      page.setPage(1);
      page.setSize(5);
      when(gitIntegrationDiscoveryClient.listRepositories(
              eq(orgId),
              eq("q"),
              eq("FAILED"),
              eq(null),
              eq(true),
              eq(false),
              eq(null),
              eq(null),
              eq(null),
              eq(null),
              eq(null),
              eq(null),
              eq(1),
              eq(5),
              eq("Bearer t")))
          .thenReturn(ApiResponse.success(page));

      mockMvc
          .perform(
              get("/api/v1/repos")
                  .header("Authorization", "Bearer t")
                  .param("orgId", orgId.toString())
                  .param("search", "q")
                  .param("scanStatus", "FAILED")
                  .param("archived", "true")
                  .param("fork", "false")
                  .param("page", "1")
                  .param("size", "5"))
          .andExpect(status().isOk())
          .andExpect(jsonPath("$.data.page").value(1));

      verify(gitIntegrationDiscoveryClient)
          .listRepositories(
              eq(orgId),
              eq("q"),
              eq("FAILED"),
              eq(null),
              eq(true),
              eq(false),
              eq(null),
              eq(null),
              eq(null),
              eq(null),
              eq(null),
              eq(null),
              eq(1),
              eq(5),
              eq("Bearer t"));
    }
  }

  @Nested
  @DisplayName("GET /api/v1/repos/{repoId}/aggregate")
  class Aggregate {

    @Test
    @WithMockUser(roles = "VIEWER")
    @DisplayName("returns composed repository payload")
    void ok() throws Exception {
      UUID repoId = UUID.randomUUID();
      RepositoryDetailAggregateResponse agg = new RepositoryDetailAggregateResponse();
      RepoResponse r = new RepoResponse();
      r.setId(repoId);
      r.setName("svc");
      agg.setRepository(r);
      agg.setK8sSectionAvailable(true);
      when(repositoryDetailAggregateService.aggregate(eq(repoId), eq(0), eq(50), eq("Bearer t")))
          .thenReturn(agg);

      mockMvc
          .perform(
              get("/api/v1/repos/" + repoId + "/aggregate")
                  .header("Authorization", "Bearer t")
                  .param("filesPage", "0")
                  .param("filesSize", "50"))
          .andExpect(status().isOk())
          .andExpect(jsonPath("$.data.repository.name").value("svc"))
          .andExpect(jsonPath("$.data.k8sSectionAvailable").value(true));

      verify(repositoryDetailAggregateService).aggregate(eq(repoId), eq(0), eq(50), eq("Bearer t"));
    }
  }

  @Nested
  @DisplayName("GET /api/v1/repos/{repoId}/files")
  class ListFiles {

    @Test
    @WithMockUser(roles = "VIEWER")
    @DisplayName("proxies file inventory page")
    void ok() throws Exception {
      UUID repoId = UUID.randomUUID();
      RepoFilePageResponse page = new RepoFilePageResponse();
      page.setContent(new java.util.ArrayList<>());
      page.setPage(2);
      page.setSize(10);
      when(gitIntegrationDiscoveryClient.listRepositoryFiles(
              eq(repoId), eq(2), eq(10), eq("Bearer t")))
          .thenReturn(ApiResponse.success(page));

      mockMvc
          .perform(
              get("/api/v1/repos/" + repoId + "/files")
                  .header("Authorization", "Bearer t")
                  .param("page", "2")
                  .param("size", "10"))
          .andExpect(status().isOk())
          .andExpect(jsonPath("$.data.page").value(2));

      verify(gitIntegrationDiscoveryClient)
          .listRepositoryFiles(eq(repoId), eq(2), eq(10), eq("Bearer t"));
    }
  }

  @Nested
  @DisplayName("GET /api/v1/repos/{repoId}/tech-stack")
  class ListTechStack {

    @Test
    @WithMockUser(roles = "DEVOPS_ENGINEER")
    @DisplayName("proxies tech stack signals")
    void ok() throws Exception {
      UUID repoId = UUID.randomUUID();
      TechStackEntryResponse e = new TechStackEntryResponse();
      e.setName("Docker");
      e.setCategory("CONTAINER");
      e.setConfidenceScore(new BigDecimal("0.95"));
      when(gitIntegrationDiscoveryClient.listTechStack(eq(repoId), eq("Bearer t")))
          .thenReturn(ApiResponse.success(List.of(e)));

      mockMvc
          .perform(
              get("/api/v1/repos/" + repoId + "/tech-stack")
                  .header("Authorization", "Bearer t"))
          .andExpect(status().isOk())
          .andExpect(jsonPath("$.data[0].name").value("Docker"));

      verify(gitIntegrationDiscoveryClient)
          .listTechStack(eq(repoId), eq("Bearer t"));
    }
  }

  @Nested
  @DisplayName("GET /api/v1/repos/{repoId}")
  class GetOne {

    @Test
    @WithMockUser(roles = "VIEWER")
    @DisplayName("returns single repo")
    void ok() throws Exception {
      UUID repoId = UUID.randomUUID();
      RepoResponse row = new RepoResponse();
      row.setId(repoId);
      row.setName("core");
      when(gitIntegrationDiscoveryClient.getRepository(eq(repoId), eq("Bearer t")))
          .thenReturn(ApiResponse.success(row));
      when(manifestAnalysisDiscoveryClient.getDeployability(eq(repoId), eq("Bearer t")))
          .thenReturn(
              ApiResponse.success(
                  new RepositoryDeployabilityProxyResponse(
                      repoId, true, "DEPLOYABLE", 95, List.of(), List.of(), List.of(), null)));

      mockMvc
          .perform(
              get("/api/v1/repos/" + repoId).header("Authorization", "Bearer t"))
          .andExpect(status().isOk())
          .andExpect(jsonPath("$.data.name").value("core"))
          .andExpect(jsonPath("$.data.deployabilitySummary.status").value("DEPLOYABLE"))
          .andExpect(jsonPath("$.data.deployabilitySummary.score").value(95));

      verify(manifestAnalysisDiscoveryClient).getDeployability(eq(repoId), eq("Bearer t"));
    }
  }

  @Nested
  @DisplayName("POST /api/v1/repos/{repoId}/rescan")
  class Rescan {

    @Test
    @WithMockUser(roles = "PLATFORM_ADMIN")
    @DisplayName("proxies rescan")
    void ok() throws Exception {
      UUID repoId = UUID.randomUUID();
      DiscoveryJobResponse job = new DiscoveryJobResponse();
      job.setStatus("COMPLETED");
      when(gitIntegrationDiscoveryClient.rescanRepository(eq(repoId), eq("Bearer t")))
          .thenReturn(ApiResponse.success(job));

      mockMvc
          .perform(
              post("/api/v1/repos/" + repoId + "/rescan")
                  .header("Authorization", "Bearer t"))
          .andExpect(status().isOk())
          .andExpect(jsonPath("$.data.status").value("COMPLETED"));
    }

    @Test
    @WithMockUser(roles = "VIEWER")
    @DisplayName("forbidden for non-admin")
    void forbidden() throws Exception {
      UUID repoId = UUID.randomUUID();
      mockMvc
          .perform(
              post("/api/v1/repos/" + repoId + "/rescan")
                  .header("Authorization", "Bearer t"))
          .andExpect(status().isForbidden());
    }
  }
}
