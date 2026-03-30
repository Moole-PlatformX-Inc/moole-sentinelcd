package com.sentinelcd.gitintegration.controller;

import com.sentinelcd.common.api.response.ApiResponse;
import com.sentinelcd.gitintegration.dto.DashboardSummaryResponse;
import com.sentinelcd.gitintegration.service.DashboardSummaryService;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/dashboard")
public class DashboardController {

  private final DashboardSummaryService dashboardSummaryService;

  public DashboardController(DashboardSummaryService dashboardSummaryService) {
    this.dashboardSummaryService = dashboardSummaryService;
  }

  @GetMapping("/summary")
  @PreAuthorize("hasAnyRole('PLATFORM_ADMIN', 'DEVOPS_ENGINEER', 'DEVELOPER', 'VIEWER')")
  public ResponseEntity<ApiResponse<DashboardSummaryResponse>> summary(
      @RequestParam UUID orgId) {
    return ResponseEntity.ok(ApiResponse.success(dashboardSummaryService.summarize(orgId)));
  }
}
