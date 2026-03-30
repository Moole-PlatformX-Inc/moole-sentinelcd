package com.sentinelcd.deployment.controller;

import com.sentinelcd.common.api.response.ApiResponse;
import java.time.Instant;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Health check endpoint for the Deployment workflow orchestration service. */
@RestController
@RequestMapping("/api/v1")
public class HealthController {

  /**
   * Returns the health status of the service.
   *
   * @return health status with service name and timestamp
   */
  @GetMapping("/health")
  public ResponseEntity<ApiResponse<Map<String, Object>>> health() {
    Map<String, Object> healthData =
        Map.of(
            "service", "deployment-orchestrator-service",
            "status", "UP",
            "timestamp", Instant.now().toString());
    return ResponseEntity.ok(ApiResponse.success(healthData));
  }
}
