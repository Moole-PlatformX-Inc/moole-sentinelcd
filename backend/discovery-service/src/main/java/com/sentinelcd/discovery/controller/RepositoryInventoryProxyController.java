package com.sentinelcd.discovery.controller;

import com.sentinelcd.common.api.response.ApiResponse;
import com.sentinelcd.common.api.exception.PlatformException;
import com.sentinelcd.discovery.client.GitIntegrationDiscoveryClient;
import com.sentinelcd.discovery.client.ManifestAnalysisDiscoveryClient;
import com.sentinelcd.discovery.dto.DiscoveryJobResponse;
import com.sentinelcd.discovery.dto.RepoFilePageResponse;
import com.sentinelcd.discovery.dto.RepoPageResponse;
import com.sentinelcd.discovery.dto.RepoResponse;
import com.sentinelcd.discovery.dto.RepositoryDetailAggregateResponse;
import com.sentinelcd.discovery.dto.TechStackEntryResponse;
import com.sentinelcd.discovery.service.RepositoryDetailAggregateService;
import com.sentinelcd.discovery.support.DeployabilitySupport;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/repos")
public class RepositoryInventoryProxyController {

  private final GitIntegrationDiscoveryClient gitIntegrationDiscoveryClient;
  private final ManifestAnalysisDiscoveryClient manifestAnalysisDiscoveryClient;
  private final RepositoryDetailAggregateService repositoryDetailAggregateService;

  public RepositoryInventoryProxyController(
      GitIntegrationDiscoveryClient gitIntegrationDiscoveryClient,
      ManifestAnalysisDiscoveryClient manifestAnalysisDiscoveryClient,
      RepositoryDetailAggregateService repositoryDetailAggregateService) {
    this.gitIntegrationDiscoveryClient = gitIntegrationDiscoveryClient;
    this.manifestAnalysisDiscoveryClient = manifestAnalysisDiscoveryClient;
    this.repositoryDetailAggregateService = repositoryDetailAggregateService;
  }

  @GetMapping
  @PreAuthorize("hasAnyRole('PLATFORM_ADMIN', 'DEVOPS_ENGINEER', 'DEVELOPER', 'VIEWER')")
  public ResponseEntity<ApiResponse<RepoPageResponse>> listRepositories(
      @RequestParam UUID orgId,
      @RequestParam(required = false) String search,
      @RequestParam(required = false) String scanStatus,
      @RequestParam(required = false) String runtimeStatus,
      @RequestParam(required = false) Boolean archived,
      @RequestParam(required = false) Boolean fork,
      @RequestParam(required = false) String primaryLanguage,
      @RequestParam(required = false) String framework,
      @RequestParam(required = false) Boolean hasDockerfile,
      @RequestParam(required = false) Boolean hasK8s,
      @RequestParam(required = false) String sortBy,
      @RequestParam(required = false) String sortDir,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size,
      @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization) {
    return ResponseEntity.ok(
        gitIntegrationDiscoveryClient.listRepositories(
            orgId,
            search,
            scanStatus,
            runtimeStatus,
            archived,
            fork,
            primaryLanguage,
            framework,
            hasDockerfile,
            hasK8s,
            sortBy,
            sortDir,
            page,
            size,
            authorization));
  }

  @GetMapping("/{repoId}/aggregate")
  @PreAuthorize("hasAnyRole('PLATFORM_ADMIN', 'DEVOPS_ENGINEER', 'DEVELOPER', 'VIEWER')")
  public ResponseEntity<ApiResponse<RepositoryDetailAggregateResponse>> repositoryAggregate(
      @PathVariable UUID repoId,
      @RequestParam(defaultValue = "0") int filesPage,
      @RequestParam(defaultValue = "50") int filesSize,
      @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization) {
    return ResponseEntity.ok(
        ApiResponse.success(
            repositoryDetailAggregateService.aggregate(repoId, filesPage, filesSize, authorization)));
  }

  @GetMapping("/{repoId}/files")
  @PreAuthorize("hasAnyRole('PLATFORM_ADMIN', 'DEVOPS_ENGINEER', 'DEVELOPER', 'VIEWER')")
  public ResponseEntity<ApiResponse<RepoFilePageResponse>> listRepositoryFiles(
      @PathVariable UUID repoId,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "50") int size,
      @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization) {
    return ResponseEntity.ok(
        gitIntegrationDiscoveryClient.listRepositoryFiles(repoId, page, size, authorization));
  }

  @GetMapping("/{repoId}/tech-stack")
  @PreAuthorize("hasAnyRole('PLATFORM_ADMIN', 'DEVOPS_ENGINEER', 'DEVELOPER', 'VIEWER')")
  public ResponseEntity<ApiResponse<List<TechStackEntryResponse>>> listTechStack(
      @PathVariable UUID repoId, @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization) {
    return ResponseEntity.ok(gitIntegrationDiscoveryClient.listTechStack(repoId, authorization));
  }

  @GetMapping("/{repoId}")
  @PreAuthorize("hasAnyRole('PLATFORM_ADMIN', 'DEVOPS_ENGINEER', 'DEVELOPER', 'VIEWER')")
  public ResponseEntity<ApiResponse<RepoResponse>> getRepository(
      @PathVariable UUID repoId, @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization) {
    ApiResponse<RepoResponse> api = gitIntegrationDiscoveryClient.getRepository(repoId, authorization);
    RepoResponse body = api.getData();
    if (body != null) {
      try {
        var dep = manifestAnalysisDiscoveryClient.getDeployability(repoId, authorization);
        if (dep.getData() != null) {
          body.setDeployabilitySummary(DeployabilitySupport.summarize(dep.getData()));
        }
      } catch (PlatformException ignored) {
        // Repository row still valid when manifest-analysis is unavailable.
      }
    }
    return ResponseEntity.ok(api);
  }

  @PostMapping("/{repoId}/rescan")
  @PreAuthorize("hasAnyRole('PLATFORM_ADMIN')")
  public ResponseEntity<ApiResponse<DiscoveryJobResponse>> rescanRepository(
      @PathVariable UUID repoId, @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization) {
    return ResponseEntity.ok(gitIntegrationDiscoveryClient.rescanRepository(repoId, authorization));
  }
}
