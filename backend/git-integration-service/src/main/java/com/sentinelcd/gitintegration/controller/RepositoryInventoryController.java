package com.sentinelcd.gitintegration.controller;

import com.sentinelcd.common.api.response.ApiResponse;
import com.sentinelcd.gitintegration.dto.DiscoveryJobResponse;
import com.sentinelcd.gitintegration.dto.K8sManifestFileContentResponse;
import com.sentinelcd.gitintegration.dto.RepoFilePageResponse;
import com.sentinelcd.gitintegration.dto.RepoPageResponse;
import com.sentinelcd.gitintegration.dto.RepoResponse;
import com.sentinelcd.gitintegration.dto.TechStackEntryResponse;
import com.sentinelcd.gitintegration.entity.GitRepository;
import com.sentinelcd.gitintegration.service.DiscoveryOrchestrationService;
import com.sentinelcd.gitintegration.service.K8sManifestContentService;
import com.sentinelcd.gitintegration.service.RepositoryInventoryService;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/repos")
public class RepositoryInventoryController {

  private final RepositoryInventoryService repositoryInventoryService;
  private final DiscoveryOrchestrationService discoveryOrchestrationService;
  private final K8sManifestContentService k8sManifestContentService;

  public RepositoryInventoryController(
      RepositoryInventoryService repositoryInventoryService,
      DiscoveryOrchestrationService discoveryOrchestrationService,
      K8sManifestContentService k8sManifestContentService) {
    this.repositoryInventoryService = repositoryInventoryService;
    this.discoveryOrchestrationService = discoveryOrchestrationService;
    this.k8sManifestContentService = k8sManifestContentService;
  }

  @GetMapping
  @PreAuthorize("hasAnyRole('PLATFORM_ADMIN', 'DEVOPS_ENGINEER', 'DEVELOPER', 'VIEWER')")
  public ResponseEntity<ApiResponse<RepoPageResponse>> listRepositories(
      @RequestParam UUID orgId,
      @RequestParam(required = false) String search,
      @RequestParam(required = false) GitRepository.RepoScanStatus scanStatus,
      @RequestParam(required = false) GitRepository.RepoScanStatus runtimeStatus,
      @RequestParam(required = false) Boolean archived,
      @RequestParam(required = false) Boolean fork,
      @RequestParam(required = false) String primaryLanguage,
      @RequestParam(required = false) String framework,
      @RequestParam(required = false) Boolean hasDockerfile,
      @RequestParam(required = false) Boolean hasK8s,
      @RequestParam(required = false) String sortBy,
      @RequestParam(required = false) String sortDir,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size) {
    RepoPageResponse result =
        repositoryInventoryService.listRepositories(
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
            size);
    return ResponseEntity.ok(ApiResponse.success(result));
  }

  @GetMapping("/{repoId}/files")
  @PreAuthorize("hasAnyRole('PLATFORM_ADMIN', 'DEVOPS_ENGINEER', 'DEVELOPER', 'VIEWER')")
  public ResponseEntity<ApiResponse<RepoFilePageResponse>> listRepositoryFiles(
      @PathVariable UUID repoId,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "50") int size) {
    RepoFilePageResponse response =
        repositoryInventoryService.listRepositoryFiles(repoId, page, size);
    return ResponseEntity.ok(ApiResponse.success(response));
  }

  @GetMapping("/{repoId}/tech-stack")
  @PreAuthorize("hasAnyRole('PLATFORM_ADMIN', 'DEVOPS_ENGINEER', 'DEVELOPER', 'VIEWER')")
  public ResponseEntity<ApiResponse<List<TechStackEntryResponse>>> listTechStack(
      @PathVariable UUID repoId) {
    List<TechStackEntryResponse> response = repositoryInventoryService.listTechStack(repoId);
    return ResponseEntity.ok(ApiResponse.success(response));
  }

  @GetMapping("/{repoId}")
  @PreAuthorize("hasAnyRole('PLATFORM_ADMIN', 'DEVOPS_ENGINEER', 'DEVELOPER', 'VIEWER')")
  public ResponseEntity<ApiResponse<RepoResponse>> getRepository(@PathVariable UUID repoId) {
    RepoResponse response = repositoryInventoryService.getRepository(repoId);
    return ResponseEntity.ok(ApiResponse.success(response));
  }

  @PostMapping("/{repoId}/rescan")
  @PreAuthorize("hasAnyRole('PLATFORM_ADMIN')")
  public ResponseEntity<ApiResponse<DiscoveryJobResponse>> rescanRepository(
      @PathVariable UUID repoId) {
    DiscoveryJobResponse job = discoveryOrchestrationService.rescanRepository(repoId);
    return ResponseEntity.ok(ApiResponse.success(job));
  }

  @GetMapping("/{repoId}/k8s-manifests")
  @PreAuthorize(
      "hasAnyRole('PLATFORM_ADMIN', 'DEVOPS_ENGINEER', 'DEVELOPER', 'VIEWER')")
  public ResponseEntity<ApiResponse<List<K8sManifestFileContentResponse>>> listK8sManifests(
      @PathVariable UUID repoId,
      @RequestParam(defaultValue = "50") int limit) {
    return ResponseEntity.ok(
        ApiResponse.success(k8sManifestContentService.listK8sManifests(repoId, limit)));
  }
}
