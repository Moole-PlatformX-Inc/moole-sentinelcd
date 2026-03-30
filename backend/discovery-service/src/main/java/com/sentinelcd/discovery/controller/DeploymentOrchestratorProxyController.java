package com.sentinelcd.discovery.controller;

import com.sentinelcd.common.api.response.ApiResponse;
import com.sentinelcd.discovery.client.DeploymentOrchestratorDiscoveryClient;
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
public class DeploymentOrchestratorProxyController {

  private final DeploymentOrchestratorDiscoveryClient deploymentOrchestratorDiscoveryClient;

  public DeploymentOrchestratorProxyController(
      DeploymentOrchestratorDiscoveryClient deploymentOrchestratorDiscoveryClient) {
    this.deploymentOrchestratorDiscoveryClient = deploymentOrchestratorDiscoveryClient;
  }

  @PostMapping("/api/v1/deployments")
  @PreAuthorize("hasAnyRole('PLATFORM_ADMIN', 'DEVOPS_ENGINEER')")
  public ResponseEntity<ApiResponse<JsonNode>> createDeployment(
      @RequestBody JsonNode body,
      @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization) {
    return ResponseEntity.ok(
        deploymentOrchestratorDiscoveryClient.createDeployment(body, authorization));
  }

  @GetMapping("/api/v1/deployments/{deploymentId}")
  @PreAuthorize("hasAnyRole('PLATFORM_ADMIN', 'DEVOPS_ENGINEER', 'DEVELOPER', 'VIEWER')")
  public ResponseEntity<ApiResponse<JsonNode>> getDeployment(
      @PathVariable UUID deploymentId,
      @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization) {
    return ResponseEntity.ok(
        deploymentOrchestratorDiscoveryClient.getDeployment(deploymentId, authorization));
  }

  @GetMapping("/api/v1/deployments/{deploymentId}/events")
  @PreAuthorize("hasAnyRole('PLATFORM_ADMIN', 'DEVOPS_ENGINEER', 'DEVELOPER', 'VIEWER')")
  public ResponseEntity<ApiResponse<JsonNode>> listEvents(
      @PathVariable UUID deploymentId,
      @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization) {
    return ResponseEntity.ok(
        deploymentOrchestratorDiscoveryClient.listEvents(deploymentId, authorization));
  }

  @PostMapping("/api/v1/deployments/{deploymentId}/retry")
  @PreAuthorize("hasAnyRole('PLATFORM_ADMIN', 'DEVOPS_ENGINEER')")
  public ResponseEntity<ApiResponse<JsonNode>> retry(
      @PathVariable UUID deploymentId,
      @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization) {
    return ResponseEntity.ok(
        deploymentOrchestratorDiscoveryClient.retryDeployment(deploymentId, authorization));
  }

  @PostMapping("/api/v1/deployments/{deploymentId}/rollback")
  @PreAuthorize("hasAnyRole('PLATFORM_ADMIN', 'DEVOPS_ENGINEER')")
  public ResponseEntity<ApiResponse<JsonNode>> rollback(
      @PathVariable UUID deploymentId,
      @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization) {
    return ResponseEntity.ok(
        deploymentOrchestratorDiscoveryClient.rollbackDeployment(deploymentId, authorization));
  }

  @GetMapping("/api/v1/clusters")
  @PreAuthorize("hasAnyRole('PLATFORM_ADMIN', 'DEVOPS_ENGINEER', 'DEVELOPER', 'VIEWER')")
  public ResponseEntity<ApiResponse<JsonNode>> listClusters(
      @RequestParam("orgId") UUID orgId,
      @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization) {
    return ResponseEntity.ok(
        deploymentOrchestratorDiscoveryClient.listClusters(orgId, authorization));
  }
}
