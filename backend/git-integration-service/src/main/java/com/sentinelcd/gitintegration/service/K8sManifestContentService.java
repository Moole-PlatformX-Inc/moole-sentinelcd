package com.sentinelcd.gitintegration.service;

import com.sentinelcd.common.api.exception.PlatformException;
import com.sentinelcd.common.api.exception.ResourceNotFoundException;
import com.sentinelcd.gitintegration.dto.K8sManifestFileContentResponse;
import com.sentinelcd.gitintegration.entity.GitRepository;
import com.sentinelcd.gitintegration.entity.RepositoryFile;
import com.sentinelcd.gitintegration.repository.GitRepositoryJpaRepository;
import com.sentinelcd.gitintegration.repository.RepositoryFileRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

@Service
public class K8sManifestContentService {

  private static final String K8S_CANDIDATE_DETECTED_KIND = "KUBERNETES_CANDIDATE";

  private final GitRepositoryJpaRepository gitRepositoryJpaRepository;
  private final RepositoryFileRepository repositoryFileRepository;
  private final GitHubClient gitHubClient;
  private final CredentialTokenResolver credentialTokenResolver;

  public K8sManifestContentService(
      GitRepositoryJpaRepository gitRepositoryJpaRepository,
      RepositoryFileRepository repositoryFileRepository,
      GitHubClient gitHubClient,
      CredentialTokenResolver credentialTokenResolver) {
    this.gitRepositoryJpaRepository = gitRepositoryJpaRepository;
    this.repositoryFileRepository = repositoryFileRepository;
    this.gitHubClient = gitHubClient;
    this.credentialTokenResolver = credentialTokenResolver;
  }

  /**
   * Returns raw YAML content for Kubernetes-manifest candidate files already discovered for this
   * repository.
   */
  public List<K8sManifestFileContentResponse> listK8sManifests(UUID repoId, int limit) {
    GitRepository repo =
        gitRepositoryJpaRepository
            .findById(repoId)
            .orElseThrow(() -> new ResourceNotFoundException("Repository", repoId.toString()));

    String token = credentialTokenResolver.resolveGithubToken(repo.getOrgId());
    String owner = ownerFromFullName(repo.getFullName());
    String shortName = shortNameFromFullName(repo.getFullName());
    if (owner.isBlank() || shortName.isBlank()) {
      throw new PlatformException(
          "Invalid GitHub repo fullName stored", org.springframework.http.HttpStatus.BAD_REQUEST);
    }

    Pageable pr = PageRequest.of(0, Math.max(1, Math.min(200, limit)), Sort.by("path").ascending());
    Page<RepositoryFile> files =
        repositoryFileRepository.findByRepoIdAndDetectedKindAndActiveIsTrue(
            repoId, K8S_CANDIDATE_DETECTED_KIND, pr);

    return files.getContent().stream()
        .map(
            f -> {
              if (f.getSha() == null || f.getSha().isBlank()) return null;
              Optional<String> content =
                  gitHubClient.fetchBlobUtf8(owner, shortName, f.getSha(), token);
              return content.map((c) -> new K8sManifestFileContentResponse(f.getPath(), c)).orElse(null);
            })
        .filter(x -> x != null)
        .toList();
  }

  private static String ownerFromFullName(String fullName) {
    int i = fullName.indexOf('/');
    if (i <= 0) return "";
    return fullName.substring(0, i);
  }

  private static String shortNameFromFullName(String fullName) {
    int i = fullName.indexOf('/');
    if (i <= 0 || i >= fullName.length() - 1) return "";
    return fullName.substring(i + 1);
  }
}

