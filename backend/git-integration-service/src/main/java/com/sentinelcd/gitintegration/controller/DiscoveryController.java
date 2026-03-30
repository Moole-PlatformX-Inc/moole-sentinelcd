package com.sentinelcd.gitintegration.controller;

import com.sentinelcd.common.api.response.ApiResponse;
import com.sentinelcd.gitintegration.dto.CreateDiscoveryJobRequest;
import com.sentinelcd.gitintegration.dto.DiscoveryJobResponse;
import com.sentinelcd.gitintegration.service.DiscoveryOrchestrationService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestParam;

@RestController
@RequestMapping("/api/v1/discovery")
public class DiscoveryController {

  private final DiscoveryOrchestrationService discoveryOrchestrationService;

  public DiscoveryController(DiscoveryOrchestrationService discoveryOrchestrationService) {
    this.discoveryOrchestrationService = discoveryOrchestrationService;
  }

  @PostMapping("/jobs")
  @PreAuthorize("hasAnyRole('PLATFORM_ADMIN')")
  @ResponseStatus(HttpStatus.CREATED)
  public ResponseEntity<ApiResponse<DiscoveryJobResponse>> createDiscoveryJob(
      @Valid @RequestBody CreateDiscoveryJobRequest request) {
    DiscoveryJobResponse response = discoveryOrchestrationService.createAndRunOrgJob(request);
    return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(response));
  }

  @GetMapping("/jobs/{jobId}")
  @PreAuthorize("hasAnyRole('PLATFORM_ADMIN', 'DEVOPS_ENGINEER', 'DEVELOPER', 'VIEWER')")
  public ResponseEntity<ApiResponse<DiscoveryJobResponse>> getDiscoveryJob(
      @PathVariable UUID jobId) {
    DiscoveryJobResponse response = discoveryOrchestrationService.getJob(jobId);
    return ResponseEntity.ok(ApiResponse.success(response));
  }

  @GetMapping("/jobs")
  @PreAuthorize("hasAnyRole('PLATFORM_ADMIN', 'DEVOPS_ENGINEER', 'DEVELOPER', 'VIEWER')")
  public ResponseEntity<ApiResponse<List<DiscoveryJobResponse>>> listDiscoveryJobs(
      @RequestParam UUID orgId) {
    return ResponseEntity.ok(ApiResponse.success(discoveryOrchestrationService.listJobs(orgId)));
  }
}
