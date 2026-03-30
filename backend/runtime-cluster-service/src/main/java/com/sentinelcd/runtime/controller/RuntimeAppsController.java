package com.sentinelcd.runtime.controller;

import com.sentinelcd.common.api.response.ApiResponse;
import com.sentinelcd.runtime.dto.RuntimeAppDetailResponse;
import com.sentinelcd.runtime.dto.RuntimeAppSummaryResponse;
import com.sentinelcd.runtime.dto.RuntimeGraphResponse;
import com.sentinelcd.runtime.service.RuntimeInventoryService;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/runtime")
public class RuntimeAppsController {

  private final RuntimeInventoryService inventoryService;

  public RuntimeAppsController(RuntimeInventoryService inventoryService) {
    this.inventoryService = inventoryService;
  }

  @GetMapping("/apps")
  @PreAuthorize("hasAnyRole('PLATFORM_ADMIN', 'DEVOPS_ENGINEER', 'DEVELOPER', 'VIEWER')")
  public ResponseEntity<ApiResponse<List<RuntimeAppSummaryResponse>>> listApps(
      @RequestParam UUID orgId) {
    return ResponseEntity.ok(ApiResponse.success(inventoryService.listApps(orgId)));
  }

  @GetMapping("/apps/{appId}")
  @PreAuthorize("hasAnyRole('PLATFORM_ADMIN', 'DEVOPS_ENGINEER', 'DEVELOPER', 'VIEWER')")
  public ResponseEntity<ApiResponse<RuntimeAppDetailResponse>> getApp(
      @RequestParam UUID orgId, @PathVariable UUID appId) {
    return ResponseEntity.ok(ApiResponse.success(inventoryService.getApp(orgId, appId)));
  }

  @GetMapping("/apps/{appId}/graph")
  @PreAuthorize("hasAnyRole('PLATFORM_ADMIN', 'DEVOPS_ENGINEER', 'DEVELOPER', 'VIEWER')")
  public ResponseEntity<ApiResponse<RuntimeGraphResponse>> getGraph(
      @RequestParam UUID orgId, @PathVariable UUID appId) {
    return ResponseEntity.ok(ApiResponse.success(inventoryService.getAppGraph(orgId, appId)));
  }
}

