package com.sentinelcd.gitintegration.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sentinelcd.common.api.exception.GlobalExceptionHandler;
import com.sentinelcd.common.api.exception.ResourceNotFoundException;
import com.sentinelcd.common.security.jwt.AccessDeniedHandlerImpl;
import com.sentinelcd.common.security.jwt.AuthenticationEntryPointImpl;
import com.sentinelcd.common.security.jwt.JwtAuthenticationFilter;
import com.sentinelcd.common.security.jwt.JwtTokenProvider;
import com.sentinelcd.gitintegration.config.SecurityConfig;
import com.sentinelcd.gitintegration.dto.OrgCreateRequest;
import com.sentinelcd.gitintegration.dto.OrgResponse;
import com.sentinelcd.gitintegration.dto.OrgUpdateRequest;
import com.sentinelcd.gitintegration.dto.OrgValidateRequest;
import com.sentinelcd.gitintegration.dto.OrgValidateResponse;
import com.sentinelcd.gitintegration.entity.OrgCredential.CredentialMode;
import com.sentinelcd.gitintegration.entity.Organization.ValidationStatus;
import com.sentinelcd.gitintegration.service.CredentialTokenResolver;
import com.sentinelcd.gitintegration.service.DashboardSummaryService;
import com.sentinelcd.gitintegration.service.DiscoveryJobWorker;
import com.sentinelcd.gitintegration.service.DiscoveryOrchestrationService;
import com.sentinelcd.gitintegration.service.GitHubClient;
import com.sentinelcd.gitintegration.service.K8sManifestContentService;
import com.sentinelcd.gitintegration.service.OrganizationService;
import com.sentinelcd.gitintegration.service.RepositoryInventoryService;
import com.sentinelcd.gitintegration.service.RepositoryTechnologyScanService;
import com.sentinelcd.gitintegration.repository.RepositoryManifestGroupJpaRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.test.context.TestConfiguration;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(OrganizationController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class, AuthenticationEntryPointImpl.class, AccessDeniedHandlerImpl.class})
@TestPropertySource(
    properties = {
      "app.jwt.secret=ThisIsA32ByteLongSecretKeyForAES123",
      "app.jwt.expiration-ms=3600000"
    })
class OrganizationControllerTest {

  @Autowired private MockMvc mockMvc;
  @Autowired private ObjectMapper objectMapper;

  @MockBean(name = "organizationService")
  private OrganizationService organizationService;
  @MockBean(name = "jwtTokenProvider")
  private JwtTokenProvider jwtTokenProvider;
  @MockBean private GitHubClient gitHubClient;
  @MockBean private UserDetailsService userDetailsService;
  @MockBean private DiscoveryJobWorker discoveryJobWorker;
  @MockBean private DiscoveryOrchestrationService discoveryOrchestrationService;
  @MockBean private RepositoryInventoryService repositoryInventoryService;
  @MockBean private RepositoryTechnologyScanService repositoryTechnologyScanService;
  @MockBean private CredentialTokenResolver credentialTokenResolver;
  @MockBean private DashboardSummaryService dashboardSummaryService;
  @MockBean private K8sManifestContentService k8sManifestContentService;
  @MockBean private RepositoryManifestGroupJpaRepository repositoryManifestGroupJpaRepository;

  @TestConfiguration
  static class TestJwtBeans {
    @Bean
    JwtAuthenticationFilter jwtAuthenticationFilter(
        JwtTokenProvider jwtTokenProvider,
        ObjectProvider<UserDetailsService> userDetailsService) {
      // Use a real filter instance to avoid mocked-filter initialization issues.
      return new JwtAuthenticationFilter(jwtTokenProvider, userDetailsService);
    }
  }

  @Nested
  @DisplayName("POST /api/v1/orgs")
  class CreateOrganization {

    @Test
    @WithMockUser(roles = "PLATFORM_ADMIN")
    @DisplayName("Should create organization when valid request")
    void shouldCreateOrganization() throws Exception {
      OrgCreateRequest req = new OrgCreateRequest();
      req.setName("Test Org");
      req.setGithubOrgName("test-org");
      req.setCredentialMode(CredentialMode.PAT);
      req.setPat("pat-token");

      OrgResponse res = new OrgResponse();
      res.setId(UUID.randomUUID());
      res.setName("Test Org");

      when(organizationService.createOrganization(any())).thenReturn(res);

      mockMvc
          .perform(
              post("/api/v1/orgs")
                  .contentType(MediaType.APPLICATION_JSON)
                  .content(objectMapper.writeValueAsString(req)))
          .andExpect(status().isCreated())
          .andExpect(jsonPath("$.success").value(true))
          .andExpect(jsonPath("$.data.name").value("Test Org"));
    }

    @Test
    @WithMockUser(roles = "DEVELOPER")
    @DisplayName("Should return 403 when user lacks permission")
    void shouldReturn403WhenNoPermission() throws Exception {
      OrgCreateRequest req = new OrgCreateRequest();
      req.setName("Test Org");
      req.setGithubOrgName("test-org");
      req.setCredentialMode(CredentialMode.PAT);

      mockMvc
          .perform(
              post("/api/v1/orgs")
                  .contentType(MediaType.APPLICATION_JSON)
                  .content(objectMapper.writeValueAsString(req)))
          .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "PLATFORM_ADMIN")
    @DisplayName("Should return 400 when validation fails")
    void shouldReturn400WhenValidationFails() throws Exception {
      OrgCreateRequest req = new OrgCreateRequest(); // Empty request

      mockMvc
          .perform(
              post("/api/v1/orgs")
                  .contentType(MediaType.APPLICATION_JSON)
                  .content(objectMapper.writeValueAsString(req)))
          .andExpect(status().isBadRequest())
          .andExpect(jsonPath("$.message").value("Validation failed"))
          .andExpect(jsonPath("$.fieldErrors").isArray());
    }
  }

  @Nested
  @DisplayName("POST /api/v1/orgs/validate")
  class ValidateOrganization {

    @Test
    @WithMockUser(roles = "PLATFORM_ADMIN")
    @DisplayName("Should validate successfully")
    void shouldValidateOrganization() throws Exception {
      OrgValidateRequest req = new OrgValidateRequest();
      req.setGithubOrgName("acmecorp");
      req.setCredentialMode(CredentialMode.PAT);

      OrgValidateResponse res = new OrgValidateResponse(true, "Validation successful");
      when(organizationService.validateAccess(any())).thenReturn(res);

      mockMvc
          .perform(
              post("/api/v1/orgs/validate")
                  .contentType(MediaType.APPLICATION_JSON)
                  .content(objectMapper.writeValueAsString(req)))
          .andExpect(status().isOk())
          .andExpect(jsonPath("$.data.valid").value(true));
    }
  }

  @Nested
  @DisplayName("GET /api/v1/orgs")
  class GetOrganizations {

    @Test
    @WithMockUser(roles = "VIEWER")
    @DisplayName("Should return list of organizations")
    void shouldReturnOrganizations() throws Exception {
      OrgResponse res1 = new OrgResponse();
      res1.setName("Org 1");
      OrgResponse res2 = new OrgResponse();
      res2.setName("Org 2");

      when(organizationService.getAllOrganizations()).thenReturn(List.of(res1, res2));

      mockMvc
          .perform(get("/api/v1/orgs"))
          .andExpect(status().isOk())
          .andExpect(jsonPath("$.data").isArray())
          .andExpect(jsonPath("$.data[0].name").value("Org 1"))
          .andExpect(jsonPath("$.data[1].name").value("Org 2"));
    }
  }

  @Nested
  @DisplayName("GET /api/v1/orgs/{id}")
  class GetOrganization {

    @Test
    @WithMockUser(roles = "VIEWER")
    @DisplayName("Should return single organization")
    void shouldReturnOrganization() throws Exception {
      UUID id = UUID.randomUUID();
      OrgResponse res = new OrgResponse();
      res.setId(id);
      res.setName("Single Org");

      when(organizationService.getOrganization(id)).thenReturn(res);

      mockMvc
          .perform(get("/api/v1/orgs/" + id))
          .andExpect(status().isOk())
          .andExpect(jsonPath("$.data.name").value("Single Org"));
    }
  }

  @Nested
  @DisplayName("PUT /api/v1/orgs/{id}")
  class UpdateOrganization {

    @Test
    @WithMockUser(roles = "PLATFORM_ADMIN")
    @DisplayName("Should update organization when valid request")
    void shouldUpdateOrganization() throws Exception {
      UUID id = UUID.randomUUID();
      OrgUpdateRequest req = new OrgUpdateRequest();
      req.setName("Updated Org");
      req.setGithubOrgName("updated-org");
      req.setCredentialMode(CredentialMode.PAT);

      OrgResponse res = new OrgResponse();
      res.setId(id);
      res.setName("Updated Org");

      when(organizationService.updateOrganization(eq(id), any())).thenReturn(res);

      mockMvc
          .perform(
              put("/api/v1/orgs/" + id)
                  .contentType(MediaType.APPLICATION_JSON)
                  .content(objectMapper.writeValueAsString(req)))
          .andExpect(status().isOk())
          .andExpect(jsonPath("$.data.name").value("Updated Org"));
    }
  }

  @Nested
  @DisplayName("POST /api/v1/orgs/{orgId}/start-discovery")
  class StartDiscovery {

    @Test
    @WithMockUser(roles = "PLATFORM_ADMIN")
    @DisplayName("Should start discovery and update status")
    void shouldStartDiscovery() throws Exception {
      UUID id = UUID.randomUUID();
      OrgResponse res = new OrgResponse();
      res.setId(id);
      res.setCredentialMode(CredentialMode.PAT);
      res.setStatus(ValidationStatus.VALIDATED);

      when(organizationService.startDiscovery(any())).thenReturn(res);

      mockMvc
          .perform(post("/api/v1/orgs/" + id + "/start-discovery"))
          .andExpect(status().isOk())
          .andExpect(jsonPath("$.success").value(true))
          .andExpect(jsonPath("$.data.status").value("VALIDATED"));
    }

    @Test
    @WithMockUser(roles = "DEVELOPER")
    @DisplayName("Should return 403 when user lacks permission")
    void shouldReturn403WhenNoPermission() throws Exception {
      UUID id = UUID.randomUUID();

      mockMvc
          .perform(post("/api/v1/orgs/" + id + "/start-discovery"))
          .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "PLATFORM_ADMIN")
    @DisplayName("Should return 404 when organization not found")
    void shouldReturn404WhenNotFound() throws Exception {
      UUID id = UUID.randomUUID();

      when(organizationService.startDiscovery(eq(id)))
          .thenThrow(
              new ResourceNotFoundException("Organization", id.toString()));

      mockMvc
          .perform(post("/api/v1/orgs/" + id + "/start-discovery"))
          .andExpect(status().isNotFound())
          .andExpect(jsonPath("$.message").value("Organization not found with identifier: " + id));
    }
  }
}
