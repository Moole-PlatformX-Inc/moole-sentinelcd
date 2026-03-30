package com.sentinelcd.deployment.controller;

import com.sentinelcd.common.api.response.ApiResponse;
import com.sentinelcd.deployment.dto.CreateDeploymentRequest;
import com.sentinelcd.deployment.dto.DeploymentRunResponse;
import com.sentinelcd.deployment.service.DeploymentOrchestrationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

/**
 * Create is isolated from {@link DeploymentController} path-variable routes so POST
 * {@code /api/v1/deployments} is not mistaken for {@code GET /{deploymentId}} under
 * Spring MVC path matching.
 */
@RestController
public class DeploymentCreateController {

  private final DeploymentOrchestrationService deploymentOrchestrationService;

  public DeploymentCreateController(DeploymentOrchestrationService deploymentOrchestrationService) {
    this.deploymentOrchestrationService = deploymentOrchestrationService;
  }

  @PostMapping("/api/v1/deployments")
  @PreAuthorize("hasAnyRole('PLATFORM_ADMIN', 'DEVOPS_ENGINEER')")
  public ResponseEntity<ApiResponse<DeploymentRunResponse>> createDeployment(
      @Valid @RequestBody CreateDeploymentRequest body,
      @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization) {
    return ResponseEntity.ok(
        ApiResponse.success(deploymentOrchestrationService.createDeployment(body, authorization)));
  }
}
