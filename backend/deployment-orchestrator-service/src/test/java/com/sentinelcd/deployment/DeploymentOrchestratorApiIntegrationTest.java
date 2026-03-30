package com.sentinelcd.deployment;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sentinelcd.common.api.exception.PlatformException;
import com.sentinelcd.common.security.jwt.JwtTokenProvider;
import com.sentinelcd.deployment.client.ManifestAnalysisClient;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(classes = DeploymentOrchestratorServiceApplication.class)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(DeploymentOrchestratorApiIntegrationTest.TestUsers.class)
@TestPropertySource(
    properties = {
      "app.jwt.secret=cdplatform-jwt-secret-key-that-is-at-least-64-bytes-long-for-hs512-algorithm-security",
      "app.jwt.expiration-ms=3600000"
    })
class DeploymentOrchestratorApiIntegrationTest {

  private static final String IT_USER = "it@example.com";
  private static final String VIEWER_ONLY_USER = "viewer-only@example.com";

  @Autowired private MockMvc mockMvc;
  @Autowired private JdbcTemplate jdbcTemplate;
  @Autowired private ObjectMapper objectMapper;
  @Autowired private JwtTokenProvider jwtTokenProvider;

  @MockBean private ManifestAnalysisClient manifestAnalysisClient;

  /** Full-access test principal (authorities come from {@link TestUsers}, not the token claims). */
  private String bearerDevops() {
    return "Bearer "
        + jwtTokenProvider.generateToken(
            new UsernamePasswordAuthenticationToken(
                IT_USER, null, List.of(new SimpleGrantedAuthority("ROLE_DEVOPS_ENGINEER"))));
  }

  private String bearerViewer() {
    return "Bearer "
        + jwtTokenProvider.generateToken(
            new UsernamePasswordAuthenticationToken(
                VIEWER_ONLY_USER, null, List.of(new SimpleGrantedAuthority("ROLE_VIEWER"))));
  }

  private UUID orgId;
  private UUID repoId;
  private UUID clusterId;
  private UUID agentId;
  private UUID manifestGroupId;

  @BeforeEach
  void seed() {
    orgId = UUID.randomUUID();
    repoId = UUID.randomUUID();
    clusterId = UUID.randomUUID();
    agentId = UUID.randomUUID();
    manifestGroupId = UUID.randomUUID();
    jdbcTemplate.update(
        """
        INSERT INTO organizations (id, name, github_org_name, status, include_archived_repos,
          include_forks, default_branch_only, created_at, updated_at)
        VALUES (?, 'O', 'gh-o', 'ACTIVE', false, false, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
        """,
        orgId);
    jdbcTemplate.update(
        """
        INSERT INTO repositories (id, org_id, github_repo_id, name, full_name, visibility,
          fork, archived, repo_url, scan_status, created_at, updated_at)
        VALUES (?, ?, 1, 'svc', 'gh/svc', 'PRIVATE', false, false, 'https://github.com/gh/svc', 'READY',
          CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
        """,
        repoId,
        orgId);
    jdbcTemplate.update(
        """
        INSERT INTO clusters (id, org_id, name, api_endpoint, status, metadata_json, created_at, updated_at)
        VALUES (?, ?, 'dev', 'https://k8s.example', 'ACTIVE', '{}', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
        """,
        clusterId,
        orgId);

    jdbcTemplate.update(
        """
        INSERT INTO repository_manifest_groups (id, repo_id, group_name, group_type, relative_path,
          inferred_environment, is_deployable, resource_count, created_at, updated_at)
        VALUES (?, ?, 'dev', 'FOLDER', 'k8s/dev', 'DEV', true, 3, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
        """,
        manifestGroupId,
        repoId);

    jdbcTemplate.update(
        """
        INSERT INTO agents (id, org_id, cluster_id, agent_name, version, status, last_heartbeat_at,
          allowed_namespaces_json, allowed_operations_json, supported_environments_json, application_label,
          startup_metadata_json, created_at, updated_at)
        VALUES (?, ?, ?, 'agent-it', '0.1.0', 'ACTIVE', CURRENT_TIMESTAMP,
          '[]', '[]', '["DEV"]', 'default', '{}', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
        """,
        agentId,
        orgId,
        clusterId);
  }

  @Test
  @DisplayName("POST /api/v1/deployments creates run when repo is deployable")
  void createDeploymentHappyPath() throws Exception {
    String auth = bearerDevops();
    String body =
        objectMapper.writeValueAsString(
            Map.of(
                "repoId",
                repoId.toString(),
                "clusterId",
                clusterId.toString(),
                "agentId",
                agentId.toString(),
                "manifestGroupId",
                manifestGroupId.toString(),
                "targetEnvironment",
                "DEV"));
    mockMvc
        .perform(
            post("/api/v1/deployments")
                .contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", auth)
                .content(body))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success").value(true))
        .andExpect(jsonPath("$.data.status").value("EXECUTING"))
        .andExpect(jsonPath("$.data.steps.length()").value(4))
        .andExpect(jsonPath("$.data.resources.length()").value(2))
        .andExpect(jsonPath("$.data.workItem.action").value("APPLY_MANIFESTS"));
    verify(manifestAnalysisClient).requireDeployableRepository(eq(repoId), eq(auth));
    verify(manifestAnalysisClient).requireK8sDeployReady(eq(repoId), eq(auth));
  }

  @Test
  @DisplayName("POST /api/v1/deployments returns 400 when repo is not deployable")
  void createDeploymentBlockedWhenNotDeployable() throws Exception {
    doThrow(new PlatformException("not deployable", HttpStatus.BAD_REQUEST))
        .when(manifestAnalysisClient)
        .requireDeployableRepository(eq(repoId), any());
    String auth = bearerDevops();
    String body =
        objectMapper.writeValueAsString(
            Map.of(
                "repoId",
                repoId.toString(),
                "clusterId",
                clusterId.toString(),
                "agentId",
                agentId.toString(),
                "manifestGroupId",
                manifestGroupId.toString(),
                "targetEnvironment",
                "DEV"));
    mockMvc
        .perform(
            post("/api/v1/deployments")
                .contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", auth)
                .content(body))
        .andExpect(status().isBadRequest());
    verify(manifestAnalysisClient).requireDeployableRepository(eq(repoId), any());
    verify(manifestAnalysisClient, never()).requireK8sDeployReady(any(), any());
  }

  @Test
  @DisplayName("POST /api/v1/deployments returns 400 on invalid namespace override")
  void createDeploymentInvalidOverride() throws Exception {
    String body =
        objectMapper.writeValueAsString(
            Map.of(
                "repoId",
                repoId.toString(),
                "clusterId",
                clusterId.toString(),
                "agentId",
                agentId.toString(),
                "manifestGroupId",
                manifestGroupId.toString(),
                "targetEnvironment",
                "DEV",
                "namespace",
                "Invalid_NameSpace"));
    mockMvc
        .perform(
            post("/api/v1/deployments")
                .contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", bearerDevops())
                .content(body))
        .andExpect(status().isBadRequest());
    verify(manifestAnalysisClient, never()).requireDeployableRepository(any(), any());
    verify(manifestAnalysisClient, never()).requireK8sDeployReady(any(), any());
  }

  @Test
  @DisplayName("POST /api/v1/deployments returns 401 without authentication")
  void createDeploymentUnauthorized() throws Exception {
    String body =
        objectMapper.writeValueAsString(
            Map.of(
                "repoId",
                repoId.toString(),
                "clusterId",
                clusterId.toString(),
                "agentId",
                agentId.toString(),
                "manifestGroupId",
                manifestGroupId.toString(),
                "targetEnvironment",
                "DEV"));
    mockMvc
        .perform(post("/api/v1/deployments").contentType(MediaType.APPLICATION_JSON).content(body))
        .andExpect(status().isUnauthorized());
  }

  @Test
  @DisplayName("POST /api/v1/deployments returns 403 for VIEWER")
  void createDeploymentForbiddenForViewer() throws Exception {
    String body =
        objectMapper.writeValueAsString(
            Map.of(
                "repoId",
                repoId.toString(),
                "clusterId",
                clusterId.toString(),
                "agentId",
                agentId.toString(),
                "manifestGroupId",
                manifestGroupId.toString(),
                "targetEnvironment",
                "DEV"));
    mockMvc
        .perform(
            post("/api/v1/deployments")
                .contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", bearerViewer())
                .content(body))
        .andExpect(status().isForbidden());
  }

  @Test
  @DisplayName("GET /api/v1/deployments/{id}/events returns timeline")
  void listEvents() throws Exception {
    String createBody =
        objectMapper.writeValueAsString(
            Map.of(
                "repoId",
                repoId.toString(),
                "clusterId",
                clusterId.toString(),
                "agentId",
                agentId.toString(),
                "manifestGroupId",
                manifestGroupId.toString(),
                "targetEnvironment",
                "DEV"));
    String devops = bearerDevops();
    String res =
        mockMvc
            .perform(
                post("/api/v1/deployments")
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("Authorization", devops)
                    .content(createBody))
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString();
    String deploymentId = objectMapper.readTree(res).path("data").path("id").asText();
    mockMvc
        .perform(
            get("/api/v1/deployments/" + deploymentId + "/events")
                .header("Authorization", bearerViewer()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.length()").value(5))
        .andExpect(jsonPath("$.data[0].type").value("DEPLOYMENT_CREATED"));
  }

  @Test
  @DisplayName("POST retry resets apply steps after FAILED")
  void retryFlow() throws Exception {
    String createBody =
        objectMapper.writeValueAsString(
            Map.of(
                "repoId",
                repoId.toString(),
                "clusterId",
                clusterId.toString(),
                "agentId",
                agentId.toString(),
                "manifestGroupId",
                manifestGroupId.toString(),
                "targetEnvironment",
                "DEV"));
    String devops = bearerDevops();
    String res =
        mockMvc
            .perform(
                post("/api/v1/deployments")
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("Authorization", devops)
                    .content(createBody))
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString();
    UUID deploymentId = UUID.fromString(objectMapper.readTree(res).path("data").path("id").asText());
    jdbcTemplate.update("UPDATE deployment_runs SET status = 'FAILED' WHERE id = ?", deploymentId);
    String retryAuth = bearerDevops();
    mockMvc
        .perform(
            post("/api/v1/deployments/" + deploymentId + "/retry")
                .header("Authorization", retryAuth))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.status").value("EXECUTING"));
    verify(manifestAnalysisClient, times(2)).requireDeployableRepository(eq(repoId), any());
    verify(manifestAnalysisClient, times(2)).requireK8sDeployReady(eq(repoId), any());
  }

  @Test
  @DisplayName("POST rollback emits ROLLBACK work item and skips pending apply")
  void rollbackFlow() throws Exception {
    String createBody =
        objectMapper.writeValueAsString(
            Map.of(
                "repoId",
                repoId.toString(),
                "clusterId",
                clusterId.toString(),
                "agentId",
                agentId.toString(),
                "manifestGroupId",
                manifestGroupId.toString(),
                "targetEnvironment",
                "DEV"));
    String devops = bearerDevops();
    String res =
        mockMvc
            .perform(
                post("/api/v1/deployments")
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("Authorization", devops)
                    .content(createBody))
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString();
    UUID deploymentId = UUID.fromString(objectMapper.readTree(res).path("data").path("id").asText());
    mockMvc
        .perform(
            post("/api/v1/deployments/" + deploymentId + "/rollback")
                .header("Authorization", devops))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.status").value("ROLLBACK_IN_PROGRESS"))
        .andExpect(jsonPath("$.data.workItem.action").value("ROLLBACK_MANIFESTS"));
  }

  @Test
  @DisplayName("POST retry returns 400 when run is not FAILED")
  void retryWhenNotFailed() throws Exception {
    String createBody =
        objectMapper.writeValueAsString(
            Map.of(
                "repoId",
                repoId.toString(),
                "clusterId",
                clusterId.toString(),
                "agentId",
                agentId.toString(),
                "manifestGroupId",
                manifestGroupId.toString(),
                "targetEnvironment",
                "DEV"));
    String res =
        mockMvc
            .perform(
                post("/api/v1/deployments")
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("Authorization", bearerDevops())
                    .content(createBody))
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString();
    UUID deploymentId = UUID.fromString(objectMapper.readTree(res).path("data").path("id").asText());
    mockMvc
        .perform(
            post("/api/v1/deployments/" + deploymentId + "/retry")
                .header("Authorization", bearerDevops()))
        .andExpect(status().isBadRequest());
  }

  @Test
  @DisplayName("GET deployment returns 404 for unknown id")
  void getUnknownDeployment() throws Exception {
    mockMvc
        .perform(
            get("/api/v1/deployments/" + UUID.randomUUID())
                .header("Authorization", bearerDevops()))
        .andExpect(status().isNotFound());
  }

  @Test
  @DisplayName("POST rollback twice returns 400")
  void rollbackTwice() throws Exception {
    String createBody =
        objectMapper.writeValueAsString(
            Map.of(
                "repoId",
                repoId.toString(),
                "clusterId",
                clusterId.toString(),
                "agentId",
                agentId.toString(),
                "manifestGroupId",
                manifestGroupId.toString(),
                "targetEnvironment",
                "DEV"));
    String devops = bearerDevops();
    String res =
        mockMvc
            .perform(
                post("/api/v1/deployments")
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("Authorization", devops)
                    .content(createBody))
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString();
    UUID deploymentId = UUID.fromString(objectMapper.readTree(res).path("data").path("id").asText());
    mockMvc
        .perform(
            post("/api/v1/deployments/" + deploymentId + "/rollback")
                .header("Authorization", devops))
        .andExpect(status().isOk());
    mockMvc
        .perform(
            post("/api/v1/deployments/" + deploymentId + "/rollback")
                .header("Authorization", devops))
        .andExpect(status().isBadRequest());
  }

  @Test
  @DisplayName("step transitions: validate and plan succeeded, apply pending")
  void stepStatusesOnCreate() throws Exception {
    String body =
        objectMapper.writeValueAsString(
            Map.of(
                "repoId",
                repoId.toString(),
                "clusterId",
                clusterId.toString(),
                "agentId",
                agentId.toString(),
                "manifestGroupId",
                manifestGroupId.toString(),
                "targetEnvironment",
                "DEV"));
    mockMvc
        .perform(
            post("/api/v1/deployments")
                .contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", bearerDevops())
                .content(body))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.steps[0].status").value("SUCCEEDED"))
        .andExpect(jsonPath("$.data.steps[1].status").value("SUCCEEDED"))
        .andExpect(jsonPath("$.data.steps[2].status").value("PENDING"))
        .andExpect(jsonPath("$.data.steps[3].status").value("PENDING"));
  }

  @Test
  @DisplayName("GET /api/v1/clusters lists clusters for org")
  void listClusters() throws Exception {
    mockMvc
        .perform(
            get("/api/v1/clusters")
                .param("orgId", orgId.toString())
                .header("Authorization", bearerViewer()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.length()").value(1))
        .andExpect(jsonPath("$.data[0].name").value("dev"));
  }

  @TestConfiguration
  static class TestUsers {
    @Bean
    @Primary
    UserDetailsService integrationUsers() {
      InMemoryUserDetailsManager m = new InMemoryUserDetailsManager();
      m.createUser(
          User.builder()
              .username(IT_USER)
              .password("{noop}x")
              .roles("VIEWER", "DEVOPS_ENGINEER", "PLATFORM_ADMIN", "DEVELOPER")
              .build());
      m.createUser(
          User.builder()
              .username(VIEWER_ONLY_USER)
              .password("{noop}x")
              .roles("VIEWER")
              .build());
      return m;
    }
  }
}
