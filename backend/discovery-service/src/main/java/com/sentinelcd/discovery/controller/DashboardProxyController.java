package com.sentinelcd.discovery.controller;

import com.sentinelcd.common.api.response.ApiResponse;
import com.sentinelcd.discovery.client.GitIntegrationDiscoveryClient;
import com.sentinelcd.discovery.dto.DashboardSummaryResponse;
import java.util.UUID;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/dashboard")
public class DashboardProxyController {

  private final GitIntegrationDiscoveryClient gitIntegrationDiscoveryClient;

  public DashboardProxyController(GitIntegrationDiscoveryClient gitIntegrationDiscoveryClient) {
    this.gitIntegrationDiscoveryClient = gitIntegrationDiscoveryClient;
  }

  @GetMapping("/summary")
  @PreAuthorize("hasAnyRole('PLATFORM_ADMIN', 'DEVOPS_ENGINEER', 'DEVELOPER', 'VIEWER')")
  public ResponseEntity<ApiResponse<DashboardSummaryResponse>> summary(
      @RequestParam UUID orgId, @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization) {
    return ResponseEntity.ok(gitIntegrationDiscoveryClient.getDashboardSummary(orgId, authorization));
  }
}
