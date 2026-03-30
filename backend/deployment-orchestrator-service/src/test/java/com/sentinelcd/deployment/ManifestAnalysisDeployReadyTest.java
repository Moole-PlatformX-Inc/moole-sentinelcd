package com.sentinelcd.deployment;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sentinelcd.common.api.exception.PlatformException;
import com.sentinelcd.common.security.jwt.JwtTokenProvider;
import com.sentinelcd.deployment.client.ManifestAnalysisClient;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest(classes = DeploymentOrchestratorServiceApplication.class)
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ManifestAnalysisDeployReadyTest {

  private static final String IT_USER = "it@example.com";

  @Autowired private org.springframework.test.web.servlet.MockMvc mockMvc;
  @Autowired private JdbcTemplate jdbcTemplate;
  @Autowired private ObjectMapper objectMapper;
  @Autowired private JwtTokenProvider jwtTokenProvider;

  @MockBean private ManifestAnalysisClient manifestAnalysisClient;

  private UUID orgId;
  private UUID repoId;
  private UUID clusterId;
  private UUID agentId;
  private UUID manifestGroupId;

  private String bearerDevops() {
    return "Bearer "
        + jwtTokenProvider.generateToken(
            new UsernamePasswordAuthenticationToken(
                IT_USER, null, List.of(new SimpleGrantedAuthority("ROLE_DEVOPS_ENGINEER"))));
  }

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
  void blocksWhenNotK8sDeployReady() throws Exception {
    doThrow(new PlatformException("not k8s ready", HttpStatus.BAD_REQUEST))
        .when(manifestAnalysisClient)
        .requireK8sDeployReady(eq(repoId), any());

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
        .andExpect(status().isBadRequest());
  }
}

