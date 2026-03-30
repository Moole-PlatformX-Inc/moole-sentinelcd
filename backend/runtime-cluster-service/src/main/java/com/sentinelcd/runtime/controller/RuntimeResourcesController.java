package com.sentinelcd.runtime.controller;

import com.sentinelcd.common.api.response.ApiResponse;
import com.sentinelcd.runtime.dto.RuntimeEventResponse;
import com.sentinelcd.runtime.dto.RuntimeResourceResponse;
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
public class RuntimeResourcesController {

  private final RuntimeInventoryService inventoryService;

  public RuntimeResourcesController(RuntimeInventoryService inventoryService) {
    this.inventoryService = inventoryService;
  }

  @GetMapping("/resources/{resourceId}")
  @PreAuthorize("hasAnyRole('PLATFORM_ADMIN', 'DEVOPS_ENGINEER', 'DEVELOPER', 'VIEWER')")
  public ResponseEntity<ApiResponse<RuntimeResourceResponse>> getResource(
      @RequestParam UUID orgId, @PathVariable UUID resourceId) {
    return ResponseEntity.ok(ApiResponse.success(inventoryService.getResource(orgId, resourceId)));
  }

  @GetMapping("/resources/{resourceId}/events")
  @PreAuthorize("hasAnyRole('PLATFORM_ADMIN', 'DEVOPS_ENGINEER', 'DEVELOPER', 'VIEWER')")
  public ResponseEntity<ApiResponse<List<RuntimeEventResponse>>> listEvents(
      @RequestParam UUID orgId, @PathVariable UUID resourceId) {
    return ResponseEntity.ok(ApiResponse.success(inventoryService.listResourceEvents(orgId, resourceId)));
  }
}

