package com.sentinelcd.discovery.controller;

import com.sentinelcd.common.api.response.ApiResponse;
import com.sentinelcd.discovery.client.AgentControlDiscoveryClient;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.UUID;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AgentControlProxyController {

  private final AgentControlDiscoveryClient agentControlDiscoveryClient;

  public AgentControlProxyController(AgentControlDiscoveryClient agentControlDiscoveryClient) {
    this.agentControlDiscoveryClient = agentControlDiscoveryClient;
  }

  @GetMapping("/api/v1/orgs/{orgId}/agents")
  @PreAuthorize("hasAnyRole('PLATFORM_ADMIN', 'DEVOPS_ENGINEER', 'DEVELOPER', 'VIEWER')")
  public ResponseEntity<ApiResponse<JsonNode>> listOrgAgents(
      @PathVariable UUID orgId, @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization) {
    return ResponseEntity.ok(agentControlDiscoveryClient.listOrgAgents(orgId, authorization));
  }

  @GetMapping("/api/v1/orgs/{orgId}/agents/{agentId}")
  @PreAuthorize("hasAnyRole('PLATFORM_ADMIN', 'DEVOPS_ENGINEER', 'DEVELOPER', 'VIEWER')")
  public ResponseEntity<ApiResponse<JsonNode>> getOrgAgent(
      @PathVariable UUID orgId,
      @PathVariable UUID agentId,
      @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization) {
    return ResponseEntity.ok(agentControlDiscoveryClient.getOrgAgent(orgId, agentId, authorization));
  }

  @PostMapping("/api/v1/orgs/{orgId}/agents/startup-command")
  @PreAuthorize("hasAnyRole('PLATFORM_ADMIN', 'DEVOPS_ENGINEER')")
  public ResponseEntity<ApiResponse<JsonNode>> startupCommand(
      @PathVariable UUID orgId,
      @RequestBody JsonNode body,
      @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization) {
    return ResponseEntity.ok(agentControlDiscoveryClient.startupCommand(orgId, body, authorization));
  }

  @GetMapping("/api/v1/orgs/{orgId}/environments")
  @PreAuthorize("hasAnyRole('PLATFORM_ADMIN', 'DEVOPS_ENGINEER', 'DEVELOPER', 'VIEWER')")
  public ResponseEntity<ApiResponse<JsonNode>> listEnvironments(
      @PathVariable UUID orgId,
      @RequestParam(required = false, defaultValue = "default") String applicationLabel,
      @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization) {
    return ResponseEntity.ok(
        agentControlDiscoveryClient.listOrgEnvironments(orgId, applicationLabel, authorization));
  }

  @GetMapping("/api/v1/repos/{repoId}/manifest-groups")
  @PreAuthorize("hasAnyRole('PLATFORM_ADMIN', 'DEVOPS_ENGINEER', 'DEVELOPER', 'VIEWER')")
  public ResponseEntity<ApiResponse<JsonNode>> listManifestGroups(
      @PathVariable UUID repoId, @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization) {
    return ResponseEntity.ok(agentControlDiscoveryClient.listRepoManifestGroups(repoId, authorization));
  }
}

