package com.sentinelcd.manifest.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sentinelcd.common.security.jwt.JwtTokenProvider;
import com.sentinelcd.manifest.ManifestAnalysisServiceApplication;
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
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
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
import org.springframework.context.annotation.Import;

@SpringBootTest(classes = ManifestAnalysisServiceApplication.class)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(K8sManifestApiIntegrationTest.TestUsers.class)
@TestPropertySource(
    properties = {
      "app.jwt.secret=ThisIsA32ByteLongSecretKeyForAES123",
      "app.jwt.expiration-ms=3600000"
    })
class K8sManifestApiIntegrationTest {

  private static final String IT_USER = "it@example.com";

  @Autowired private MockMvc mockMvc;
  @Autowired private JwtTokenProvider jwtTokenProvider;
  @Autowired private JdbcTemplate jdbcTemplate;
  @Autowired private ObjectMapper objectMapper;

  private UUID orgId;
  private UUID repoId;

  @BeforeEach
  void seedRepository() {
    orgId = UUID.randomUUID();
    repoId = UUID.randomUUID();
    jdbcTemplate.update(
        """
        INSERT INTO organizations (id, name, github_org_name, status, include_archived_repos,
          include_forks, default_branch_only, created_at, updated_at)
        VALUES (?, 'Test Org', 'gh-test', 'ACTIVE', false, false, true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
        """,
        orgId);
    jdbcTemplate.update(
        """
        INSERT INTO repositories (id, org_id, github_repo_id, name, full_name, visibility,
          fork, archived, repo_url, scan_status, created_at, updated_at)
        VALUES (?, ?, 999001, 'svc', 'gh-test/svc', 'PRIVATE', false, false, 'https://github.com/gh-test/svc', 'PENDING',
          CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
        """,
        repoId,
        orgId);
  }

  private String bearer() {
    return "Bearer "
        + jwtTokenProvider.generateToken(
            new UsernamePasswordAuthenticationToken(
                IT_USER, null, List.of(new SimpleGrantedAuthority("ROLE_VIEWER"))));
  }

  @Test
  @DisplayName("POST analyze persists resources and GET summary reflects counts")
  void analyzeListSummary() throws Exception {
    String yaml =
        """
        apiVersion: v1
        kind: ConfigMap
        metadata:
          name: cfg
        ---
        apiVersion: v1
        kind: Service
        metadata:
          name: api
        spec:
          selector:
            app: x
          ports:
          - port: 80
        """;
    String body =
        objectMapper.writeValueAsString(
            Map.of(
                "repoId",
                repoId.toString(),
                "defaultNamespace",
                "demo",
                "files",
                List.of(Map.of("path", "k8s/all.yaml", "content", yaml))));

    mockMvc
        .perform(
            post("/api/v1/manifests/analyze")
                .contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", bearer())
                .content(body))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success").value(true))
        .andExpect(jsonPath("$.data.documentCount").value(2))
        .andExpect(jsonPath("$.data.resourceCount").value(2));

    mockMvc
        .perform(
            get("/api/v1/repos/{repoId}/k8s-resources", repoId)
                .header("Authorization", bearer()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success").value(true))
        .andExpect(jsonPath("$.data.length()").value(2));

    mockMvc
        .perform(
            get("/api/v1/repos/{repoId}/k8s-resources", repoId)
                .param("resourceKind", "Service")
                .header("Authorization", bearer()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.length()").value(1))
        .andExpect(jsonPath("$.data[0].resourceKind").value("Service"));

    mockMvc
        .perform(
            get("/api/v1/repos/{repoId}/k8s-summary", repoId)
                .header("Authorization", bearer()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success").value(true))
        .andExpect(jsonPath("$.data.documentCount").value(2))
        .andExpect(jsonPath("$.data.resourceCount").value(2))
        .andExpect(jsonPath("$.data.resourcesByKind.ConfigMap").value(1))
        .andExpect(jsonPath("$.data.resourcesByKind.Service").value(1));

    mockMvc
        .perform(
            get("/api/v1/repos/{repoId}/deployability", repoId)
                .header("Authorization", bearer()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.status").value("NOT_DEPLOYABLE"))
        .andExpect(jsonPath("$.data.reasons").isArray());

    // Second analyze updates analysis row (no duplicate PK error)
    mockMvc
        .perform(
            post("/api/v1/manifests/analyze")
                .contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", bearer())
                .content(body))
        .andExpect(status().isOk());
  }

  @Test
  @DisplayName("GET k8s endpoints return 404 when repository does not exist")
  void notFoundForUnknownRepo() throws Exception {
    UUID missing = UUID.randomUUID();
    mockMvc
        .perform(
            get("/api/v1/repos/{repoId}/k8s-resources", missing)
                .header("Authorization", bearer()))
        .andExpect(status().isNotFound());

    mockMvc
        .perform(
            get("/api/v1/repos/{repoId}/k8s-summary", missing)
                .header("Authorization", bearer()))
        .andExpect(status().isNotFound());

    mockMvc
        .perform(
            get("/api/v1/repos/{repoId}/deployability", missing)
                .header("Authorization", bearer()))
        .andExpect(status().isNotFound());
  }

  @Test
  @DisplayName("GET k8s-summary returns empty payload when no analysis has run")
  void summaryEmpty() throws Exception {
    mockMvc
        .perform(
            get("/api/v1/repos/{repoId}/k8s-summary", repoId)
                .header("Authorization", bearer()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success").value(true))
        .andExpect(jsonPath("$.data.documentCount").value(0))
        .andExpect(jsonPath("$.data.resourceCount").value(0));

    mockMvc
        .perform(
            get("/api/v1/repos/{repoId}/deployability", repoId)
                .header("Authorization", bearer()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.reasons[0].ruleId").value("NOT_EVALUATED"));
  }

  @Test
  @DisplayName("POST analyze returns warnings for malformed file alongside good file")
  void analyzeWithPartialParseFailure() throws Exception {
    String okYaml =
        """
        apiVersion: v1
        kind: ConfigMap
        metadata:
          name: only
        """;
    String body =
        objectMapper.writeValueAsString(
            Map.of(
                "repoId",
                repoId.toString(),
                "files",
                List.of(
                    Map.of("path", "bad.yaml", "content", "{\n  x: [1,"),
                    Map.of("path", "ok.yaml", "content", okYaml))));

    String res =
        mockMvc
            .perform(
                post("/api/v1/manifests/analyze")
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("Authorization", bearer())
                    .content(body))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.warnings.length()").value(1))
            .andReturn()
            .getResponse()
            .getContentAsString();

    assertThat(res).contains("bad.yaml");
  }

  @Test
  @DisplayName("POST analyze rejects empty files list")
  void validationEmptyFiles() throws Exception {
    String body =
        objectMapper.writeValueAsString(
            Map.of("repoId", repoId.toString(), "files", List.of()));
    mockMvc
        .perform(
            post("/api/v1/manifests/analyze")
                .contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", bearer())
                .content(body))
        .andExpect(status().isBadRequest());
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
              .roles("VIEWER")
              .build());
      return m;
    }
  }
}
