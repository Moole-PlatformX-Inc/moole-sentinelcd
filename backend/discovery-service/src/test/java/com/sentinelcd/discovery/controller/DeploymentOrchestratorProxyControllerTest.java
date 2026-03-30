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
import com.sentinelcd.discovery.client.DeploymentOrchestratorDiscoveryClient;
import com.sentinelcd.discovery.config.DiscoverySecurityConfig;
import com.sentinelcd.discovery.support.DiscoveryMvcTestConfig;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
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

@WebMvcTest(DeploymentOrchestratorProxyController.class)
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
class DeploymentOrchestratorProxyControllerTest {

  @Autowired private MockMvc mockMvc;
  @Autowired private ObjectMapper objectMapper;

  @MockBean private DeploymentOrchestratorDiscoveryClient deploymentOrchestratorDiscoveryClient;
  @MockBean(name = "jwtTokenProvider") private JwtTokenProvider jwtTokenProvider;
  @MockBean private UserDetailsService userDetailsService;

  @Test
  @WithMockUser(roles = "DEVOPS_ENGINEER")
  @DisplayName("POST /api/v1/deployments forwards to orchestrator")
  void createForwards() throws Exception {
    ObjectNode body = objectMapper.createObjectNode();
    body.put("repoId", UUID.randomUUID().toString());
    body.put("clusterId", UUID.randomUUID().toString());
    when(deploymentOrchestratorDiscoveryClient.createDeployment(
            org.mockito.ArgumentMatchers.any(), eq("Bearer t")))
        .thenReturn(ApiResponse.success(objectMapper.createObjectNode().put("status", "EXECUTING")));
    mockMvc
        .perform(
            post("/api/v1/deployments")
                .contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", "Bearer t")
                .content(objectMapper.writeValueAsString(body)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.status").value("EXECUTING"));
    verify(deploymentOrchestratorDiscoveryClient).createDeployment(org.mockito.ArgumentMatchers.any(), eq("Bearer t"));
  }

  @Test
  @WithMockUser(roles = "VIEWER")
  @DisplayName("GET /api/v1/deployments/{id} is allowed for viewer")
  void getDeployment() throws Exception {
    UUID id = UUID.randomUUID();
    when(deploymentOrchestratorDiscoveryClient.getDeployment(eq(id), eq("Bearer z")))
        .thenReturn(ApiResponse.success(objectMapper.createObjectNode().put("id", id.toString())));
    mockMvc
        .perform(get("/api/v1/deployments/" + id).header("Authorization", "Bearer z"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.id").value(id.toString()));
  }

  @Test
  @WithMockUser(roles = "DEVOPS_ENGINEER")
  @DisplayName("POST retry forwards")
  void retryForwards() throws Exception {
    UUID id = UUID.randomUUID();
    when(deploymentOrchestratorDiscoveryClient.retryDeployment(eq(id), eq("Bearer t")))
        .thenReturn(ApiResponse.success(objectMapper.createObjectNode()));
    mockMvc
        .perform(
            post("/api/v1/deployments/" + id + "/retry").header("Authorization", "Bearer t"))
        .andExpect(status().isOk());
  }

  @Test
  @WithMockUser(roles = "DEVOPS_ENGINEER")
  @DisplayName("GET /api/v1/clusters proxies orchestrator")
  void listClusters() throws Exception {
    UUID orgId = UUID.randomUUID();
    when(deploymentOrchestratorDiscoveryClient.listClusters(eq(orgId), eq("Bearer t")))
        .thenReturn(ApiResponse.success(objectMapper.createArrayNode()));
    mockMvc
        .perform(
            get("/api/v1/clusters").param("orgId", orgId.toString()).header("Authorization", "Bearer t"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success").value(true));
  }
}
