package com.sentinelcd.discovery.controller;

import com.sentinelcd.common.api.response.ApiResponse;
import com.sentinelcd.discovery.client.ManifestAnalysisDiscoveryClient;
import com.sentinelcd.discovery.client.GitIntegrationDiscoveryClient;
import com.sentinelcd.discovery.dto.K8sResourceProxyResponse;
import com.sentinelcd.discovery.dto.K8sSummaryProxyResponse;
import com.sentinelcd.discovery.dto.ManifestAnalyzeProxyRequest;
import com.sentinelcd.discovery.dto.ManifestAnalyzeProxyResponse;
import com.sentinelcd.discovery.dto.ManifestFileProxyPayload;
import com.sentinelcd.discovery.dto.RepositoryDeployabilityProxyResponse;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ManifestAnalysisProxyController {

  private final ManifestAnalysisDiscoveryClient manifestAnalysisDiscoveryClient;
  private final GitIntegrationDiscoveryClient gitIntegrationDiscoveryClient;

  public ManifestAnalysisProxyController(
      ManifestAnalysisDiscoveryClient manifestAnalysisDiscoveryClient,
      GitIntegrationDiscoveryClient gitIntegrationDiscoveryClient) {
    this.manifestAnalysisDiscoveryClient = manifestAnalysisDiscoveryClient;
    this.gitIntegrationDiscoveryClient = gitIntegrationDiscoveryClient;
  }

  @PostMapping("/api/v1/manifests/analyze")
  @PreAuthorize("hasAnyRole('PLATFORM_ADMIN', 'DEVOPS_ENGINEER', 'DEVELOPER', 'VIEWER')")
  public ResponseEntity<ApiResponse<ManifestAnalyzeProxyResponse>> analyze(
      @Valid @RequestBody ManifestAnalyzeProxyRequest body,
      @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization) {
    return ResponseEntity.ok(manifestAnalysisDiscoveryClient.analyze(body, authorization));
  }

  @GetMapping("/api/v1/repos/{repoId}/k8s-resources")
  @PreAuthorize("hasAnyRole('PLATFORM_ADMIN', 'DEVOPS_ENGINEER', 'DEVELOPER', 'VIEWER')")
  public ResponseEntity<ApiResponse<List<K8sResourceProxyResponse>>> listK8sResources(
      @PathVariable UUID repoId,
      @RequestParam(required = false) String resourceKind,
      @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization) {
    return ResponseEntity.ok(
        manifestAnalysisDiscoveryClient.listK8sResources(repoId, resourceKind, authorization));
  }

  @GetMapping("/api/v1/repos/{repoId}/k8s-summary")
  @PreAuthorize("hasAnyRole('PLATFORM_ADMIN', 'DEVOPS_ENGINEER', 'DEVELOPER', 'VIEWER')")
  public ResponseEntity<ApiResponse<K8sSummaryProxyResponse>> k8sSummary(
      @PathVariable UUID repoId, @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization) {
    return ResponseEntity.ok(manifestAnalysisDiscoveryClient.getK8sSummary(repoId, authorization));
  }

  @GetMapping("/api/v1/repos/{repoId}/deployability")
  @PreAuthorize("hasAnyRole('PLATFORM_ADMIN', 'DEVOPS_ENGINEER', 'DEVELOPER', 'VIEWER')")
  public ResponseEntity<ApiResponse<RepositoryDeployabilityProxyResponse>> deployability(
      @PathVariable UUID repoId, @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization) {
    return ResponseEntity.ok(manifestAnalysisDiscoveryClient.getDeployability(repoId, authorization));
  }

  @PostMapping("/api/v1/repos/{repoId}/k8s-analyze-from-repo")
  @PreAuthorize("hasAnyRole('PLATFORM_ADMIN', 'DEVOPS_ENGINEER', 'DEVELOPER', 'VIEWER')")
  public ResponseEntity<ApiResponse<ManifestAnalyzeProxyResponse>> analyzeFromRepo(
      @PathVariable UUID repoId,
      @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization) {
    List<ManifestFileProxyPayload> files = gitIntegrationDiscoveryClient.listK8sManifests(repoId, authorization).getData();
    if (files == null || files.isEmpty()) {
      return ResponseEntity.ok(
          ApiResponse.success(new ManifestAnalyzeProxyResponse(0, 0, Map.of(), List.of())));
    }
    ManifestAnalyzeProxyRequest request =
        new ManifestAnalyzeProxyRequest(repoId, "default", files);
    return ResponseEntity.ok(manifestAnalysisDiscoveryClient.analyze(request, authorization));
  }
}
