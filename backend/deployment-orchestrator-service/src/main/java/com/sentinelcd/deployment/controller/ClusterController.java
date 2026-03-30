package com.sentinelcd.deployment.controller;

import com.sentinelcd.common.api.response.ApiResponse;
import com.sentinelcd.deployment.dto.ClusterSummaryResponse;
import com.sentinelcd.deployment.entity.ClusterEntity;
import com.sentinelcd.deployment.repository.ClusterJpaRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/clusters")
public class ClusterController {

  private final ClusterJpaRepository clusterJpaRepository;

  public ClusterController(ClusterJpaRepository clusterJpaRepository) {
    this.clusterJpaRepository = clusterJpaRepository;
  }

  @GetMapping
  @PreAuthorize("hasAnyRole('PLATFORM_ADMIN', 'DEVOPS_ENGINEER', 'DEVELOPER', 'VIEWER')")
  public ResponseEntity<ApiResponse<List<ClusterSummaryResponse>>> listByOrg(
      @RequestParam("orgId") UUID orgId) {
    List<ClusterSummaryResponse> list =
        clusterJpaRepository.findByOrgIdOrderByNameAsc(orgId).stream()
            .map(ClusterController::toSummary)
            .toList();
    return ResponseEntity.ok(ApiResponse.success(list));
  }

  private static ClusterSummaryResponse toSummary(ClusterEntity c) {
    ClusterSummaryResponse r = new ClusterSummaryResponse();
    r.setId(c.getId());
    r.setName(c.getName());
    r.setStatus(c.getStatus());
    r.setApiEndpoint(c.getApiEndpoint());
    return r;
  }
}
