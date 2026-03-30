package com.sentinelcd.gitintegration.controller;

import com.sentinelcd.common.api.response.ApiResponse;
import com.sentinelcd.gitintegration.dto.RepositoryManifestGroupResponse;
import com.sentinelcd.gitintegration.entity.RepositoryManifestGroup;
import com.sentinelcd.gitintegration.repository.RepositoryManifestGroupJpaRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/repos")
public class RepositoryManifestGroupController {

  private final RepositoryManifestGroupJpaRepository repositoryManifestGroupJpaRepository;

  public RepositoryManifestGroupController(
      RepositoryManifestGroupJpaRepository repositoryManifestGroupJpaRepository) {
    this.repositoryManifestGroupJpaRepository = repositoryManifestGroupJpaRepository;
  }

  @GetMapping("/{repoId}/manifest-groups")
  @PreAuthorize("hasAnyRole('PLATFORM_ADMIN', 'DEVOPS_ENGINEER', 'DEVELOPER', 'VIEWER')")
  public ResponseEntity<ApiResponse<List<RepositoryManifestGroupResponse>>> listManifestGroups(
      @PathVariable UUID repoId) {
    List<RepositoryManifestGroup> groups =
        repositoryManifestGroupJpaRepository.findByRepoIdOrderByRelativePathAsc(repoId);
    return ResponseEntity.ok(
        ApiResponse.success(
            groups.stream()
                .map(
                    g ->
                        new RepositoryManifestGroupResponse(
                            g.getId(),
                            g.getRepoId(),
                            g.getGroupName(),
                            g.getGroupType(),
                            g.getRelativePath(),
                            g.getInferredEnvironment(),
                            g.isDeployable(),
                            g.getResourceCount()))
                .toList()));
  }
}

