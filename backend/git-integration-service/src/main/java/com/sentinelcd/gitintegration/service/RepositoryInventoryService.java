package com.sentinelcd.gitintegration.service;

import com.sentinelcd.common.api.exception.PlatformException;
import com.sentinelcd.common.api.exception.ResourceNotFoundException;
import com.sentinelcd.gitintegration.discovery.GitRepositorySpecifications;
import com.sentinelcd.gitintegration.dto.RepoFilePageResponse;
import com.sentinelcd.gitintegration.dto.RepoFileResponse;
import com.sentinelcd.gitintegration.dto.RepoPageResponse;
import com.sentinelcd.gitintegration.dto.RepoResponse;
import com.sentinelcd.gitintegration.dto.TechStackEntryResponse;
import com.sentinelcd.gitintegration.entity.GitRepository;
import com.sentinelcd.gitintegration.entity.RepositoryFile;
import com.sentinelcd.gitintegration.entity.RepositoryTechStack;
import com.sentinelcd.gitintegration.repository.GitRepositoryJpaRepository;
import com.sentinelcd.gitintegration.repository.RepositoryFileRepository;
import com.sentinelcd.gitintegration.repository.RepositoryTechStackRepository;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RepositoryInventoryService {

  private static final Set<String> ALLOWED_SORT_FIELDS =
      Set.of(
          "name",
          "fullName",
          "createdAt",
          "updatedAt",
          "lastScanAt",
          "primaryLanguage",
          "scanStatus");

  private final GitRepositoryJpaRepository gitRepositoryJpaRepository;
  private final RepositoryFileRepository repositoryFileRepository;
  private final RepositoryTechStackRepository repositoryTechStackRepository;

  public RepositoryInventoryService(
      GitRepositoryJpaRepository gitRepositoryJpaRepository,
      RepositoryFileRepository repositoryFileRepository,
      RepositoryTechStackRepository repositoryTechStackRepository) {
    this.gitRepositoryJpaRepository = gitRepositoryJpaRepository;
    this.repositoryFileRepository = repositoryFileRepository;
    this.repositoryTechStackRepository = repositoryTechStackRepository;
  }

  @Transactional(readOnly = true)
  public RepoPageResponse listRepositories(
      UUID orgId,
      String q,
      GitRepository.RepoScanStatus scanStatus,
      GitRepository.RepoScanStatus runtimeStatus,
      Boolean archived,
      Boolean fork,
      String primaryLanguage,
      String framework,
      Boolean hasDockerfile,
      Boolean hasK8sManifest,
      String sortBy,
      String sortDir,
      int page,
      int size) {
    if (orgId == null) {
      throw new PlatformException("orgId query parameter is required", HttpStatus.BAD_REQUEST);
    }
    GitRepository.RepoScanStatus effectiveStatus =
        scanStatus != null ? scanStatus : runtimeStatus;
    Specification<GitRepository> spec =
        GitRepositorySpecifications.buildSpec(
            orgId,
            q,
            effectiveStatus,
            archived,
            fork,
            primaryLanguage,
            framework,
            hasDockerfile,
            hasK8sManifest);
    Sort sort = resolveSort(sortBy, sortDir);
    PageRequest pr = PageRequest.of(page, size, sort);
    Page<GitRepository> result = gitRepositoryJpaRepository.findAll(spec, pr);
    RepoPageResponse out = new RepoPageResponse();
    out.setContent(
        result.getContent().stream().map(RepositoryInventoryService::mapRepo).collect(Collectors.toList()));
    out.setTotalElements(result.getTotalElements());
    out.setTotalPages(result.getTotalPages());
    out.setPage(result.getNumber());
    out.setSize(result.getSize());
    return out;
  }

  private static Sort resolveSort(String sortBy, String sortDir) {
    String prop =
        (sortBy == null || sortBy.isBlank()) ? "name" : sortBy.trim();
    if (!ALLOWED_SORT_FIELDS.contains(prop)) {
      throw new PlatformException(
          "sortBy must be one of: " + String.join(", ", ALLOWED_SORT_FIELDS),
          HttpStatus.BAD_REQUEST);
    }
    Sort.Direction direction =
        "desc".equalsIgnoreCase(sortDir) ? Sort.Direction.DESC : Sort.Direction.ASC;
    return Sort.by(direction, prop);
  }

  @Transactional(readOnly = true)
  public RepoResponse getRepository(UUID repoId) {
    GitRepository repo =
        gitRepositoryJpaRepository
            .findById(repoId)
            .orElseThrow(() -> new ResourceNotFoundException("Repository", repoId.toString()));
    return mapRepo(repo);
  }

  @Transactional(readOnly = true)
  public RepoFilePageResponse listRepositoryFiles(UUID repoId, int page, int size) {
    ensureRepoExists(repoId);
    PageRequest pr =
        PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "path"));
    Page<RepositoryFile> result =
        repositoryFileRepository.findByRepoIdAndActiveIsTrue(repoId, pr);
    RepoFilePageResponse out = new RepoFilePageResponse();
    out.setContent(
        result.getContent().stream().map(RepositoryInventoryService::mapFile).collect(Collectors.toList()));
    out.setTotalElements(result.getTotalElements());
    out.setTotalPages(result.getTotalPages());
    out.setPage(result.getNumber());
    out.setSize(result.getSize());
    return out;
  }

  @Transactional(readOnly = true)
  public List<TechStackEntryResponse> listTechStack(UUID repoId) {
    ensureRepoExists(repoId);
    return repositoryTechStackRepository.findByRepoIdOrderByConfidenceScoreDesc(repoId).stream()
        .map(RepositoryInventoryService::mapTech)
        .collect(Collectors.toList());
  }

  private void ensureRepoExists(UUID repoId) {
    if (!gitRepositoryJpaRepository.existsById(repoId)) {
      throw new ResourceNotFoundException("Repository", repoId.toString());
    }
  }

  private static RepoFileResponse mapFile(RepositoryFile f) {
    RepoFileResponse d = new RepoFileResponse();
    d.setId(f.getId());
    d.setRepoId(f.getRepoId());
    d.setPath(f.getPath());
    d.setFileType(f.getFileType());
    d.setDetectedKind(f.getDetectedKind());
    d.setSha(f.getSha());
    d.setActive(f.isActive());
    d.setCreatedAt(f.getCreatedAt());
    return d;
  }

  private static TechStackEntryResponse mapTech(RepositoryTechStack t) {
    TechStackEntryResponse d = new TechStackEntryResponse();
    d.setId(t.getId());
    d.setRepoId(t.getRepoId());
    d.setCategory(t.getCategory());
    d.setName(t.getName());
    d.setVersionHint(t.getVersionHint());
    d.setConfidenceScore(t.getConfidenceScore());
    d.setCreatedAt(t.getCreatedAt());
    return d;
  }

  private static RepoResponse mapRepo(GitRepository r) {
    RepoResponse dto = new RepoResponse();
    dto.setId(r.getId());
    dto.setOrgId(r.getOrgId());
    dto.setGithubRepoId(r.getGithubRepoId());
    dto.setName(r.getName());
    dto.setFullName(r.getFullName());
    dto.setDefaultBranch(r.getDefaultBranch());
    dto.setVisibility(r.getVisibility().name());
    dto.setArchived(r.isArchived());
    dto.setFork(r.isFork());
    dto.setRepoUrl(r.getRepoUrl());
    dto.setScanStatus(r.getScanStatus().name());
    dto.setLastScanAt(r.getLastScanAt());
    dto.setCreatedAt(r.getCreatedAt());
    dto.setUpdatedAt(r.getUpdatedAt());
    dto.setPrimaryLanguage(r.getPrimaryLanguage());
    dto.setFramework(r.getFramework());
    dto.setHasDockerfile(r.isHasDockerfile());
    dto.setHasK8sManifest(r.isHasK8sManifest());
    dto.setHasHelmChart(r.isHasHelmChart());
    dto.setHasKustomize(r.isHasKustomize());
    return dto;
  }
}
