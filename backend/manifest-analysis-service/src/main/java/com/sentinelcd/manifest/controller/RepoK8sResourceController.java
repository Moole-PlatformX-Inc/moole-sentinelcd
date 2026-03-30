package com.sentinelcd.manifest.controller;

import com.sentinelcd.common.api.response.ApiResponse;
import com.sentinelcd.manifest.dto.K8sResourceResponse;
import com.sentinelcd.manifest.dto.K8sSummaryResponse;
import com.sentinelcd.manifest.dto.RepositoryDeployabilityResponse;
import com.sentinelcd.manifest.service.K8sManifestAnalysisService;
import com.sentinelcd.manifest.service.RepositoryDeployabilityService;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/repos")
public class RepoK8sResourceController {

  private final K8sManifestAnalysisService analysisService;
  private final RepositoryDeployabilityService repositoryDeployabilityService;

  public RepoK8sResourceController(
      K8sManifestAnalysisService analysisService,
      RepositoryDeployabilityService repositoryDeployabilityService) {
    this.analysisService = analysisService;
    this.repositoryDeployabilityService = repositoryDeployabilityService;
  }

  @GetMapping("/{repoId}/k8s-resources")
  public ResponseEntity<ApiResponse<List<K8sResourceResponse>>> listResources(
      @PathVariable UUID repoId,
      @RequestParam(required = false) String resourceKind) {
    return ResponseEntity.ok(
        ApiResponse.success(analysisService.listResources(repoId, resourceKind)));
  }

  @GetMapping("/{repoId}/k8s-summary")
  public ResponseEntity<ApiResponse<K8sSummaryResponse>> summary(@PathVariable UUID repoId) {
    return ResponseEntity.ok(ApiResponse.success(analysisService.getSummary(repoId)));
  }

  @GetMapping("/{repoId}/deployability")
  public ResponseEntity<ApiResponse<RepositoryDeployabilityResponse>> deployability(
      @PathVariable UUID repoId) {
    return ResponseEntity.ok(
        ApiResponse.success(repositoryDeployabilityService.getDeployability(repoId)));
  }
}
