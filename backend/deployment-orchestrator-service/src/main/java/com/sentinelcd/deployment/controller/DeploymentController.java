package com.sentinelcd.deployment.controller;

import com.sentinelcd.common.api.response.ApiResponse;
import com.sentinelcd.deployment.dto.DeploymentEventResponse;
import com.sentinelcd.deployment.dto.DeploymentRunResponse;
import com.sentinelcd.deployment.service.DeploymentOrchestrationService;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/deployments")
public class DeploymentController {

  private final DeploymentOrchestrationService deploymentOrchestrationService;

  public DeploymentController(DeploymentOrchestrationService deploymentOrchestrationService) {
    this.deploymentOrchestrationService = deploymentOrchestrationService;
  }

  @GetMapping("/{deploymentId}")
  @PreAuthorize("hasAnyRole('PLATFORM_ADMIN', 'DEVOPS_ENGINEER', 'DEVELOPER', 'VIEWER')")
  public ResponseEntity<ApiResponse<DeploymentRunResponse>> getDeployment(
      @PathVariable UUID deploymentId) {
    return ResponseEntity.ok(
        ApiResponse.success(deploymentOrchestrationService.getDeployment(deploymentId)));
  }

  @GetMapping("/{deploymentId}/events")
  @PreAuthorize("hasAnyRole('PLATFORM_ADMIN', 'DEVOPS_ENGINEER', 'DEVELOPER', 'VIEWER')")
  public ResponseEntity<ApiResponse<List<DeploymentEventResponse>>> listEvents(
      @PathVariable UUID deploymentId) {
    return ResponseEntity.ok(
        ApiResponse.success(deploymentOrchestrationService.listEvents(deploymentId)));
  }

  @PostMapping("/{deploymentId}/retry")
  @PreAuthorize("hasAnyRole('PLATFORM_ADMIN', 'DEVOPS_ENGINEER')")
  public ResponseEntity<ApiResponse<DeploymentRunResponse>> retryDeployment(
      @PathVariable UUID deploymentId,
      @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization) {
    return ResponseEntity.ok(
        ApiResponse.success(
            deploymentOrchestrationService.retryDeployment(deploymentId, authorization)));
  }

  @PostMapping("/{deploymentId}/rollback")
  @PreAuthorize("hasAnyRole('PLATFORM_ADMIN', 'DEVOPS_ENGINEER')")
  public ResponseEntity<ApiResponse<DeploymentRunResponse>> rollbackDeployment(
      @PathVariable UUID deploymentId) {
    return ResponseEntity.ok(
        ApiResponse.success(deploymentOrchestrationService.rollbackDeployment(deploymentId)));
  }
}
