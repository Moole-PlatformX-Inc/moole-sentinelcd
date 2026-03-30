package com.sentinelcd.gitintegration.tech;

import com.sentinelcd.gitintegration.service.GitHubClient;
import com.sentinelcd.gitintegration.service.GitHubClient.GitHubTreeEntry;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;

public final class DetectionContext {

  static final int MAX_K8S_YAML_BLOB_READS = 25;

  private final String owner;
  private final String repo;
  private final String token;
  private final GitHubClient gitHubClient;
  private final Map<String, String> pathToSha = new HashMap<>();
  private final Map<String, String> blobCache = new HashMap<>();
  private int k8sYamlReads = 0;

  public DetectionContext(
      String owner,
      String repo,
      String token,
      GitHubClient gitHubClient,
      Iterable<GitHubTreeEntry> entries) {
    this.owner = owner;
    this.repo = repo;
    this.token = token;
    this.gitHubClient = gitHubClient;
    for (GitHubTreeEntry e : entries) {
      if ("blob".equalsIgnoreCase(e.type())
          && e.path() != null
          && !e.path().isBlank()
          && e.sha() != null) {
        pathToSha.put(e.path(), e.sha());
      }
    }
  }

  public Set<String> blobPaths() {
    return Collections.unmodifiableSet(pathToSha.keySet());
  }

  public boolean hasPath(Predicate<String> predicate) {
    return pathToSha.keySet().stream().anyMatch(predicate);
  }

  public Optional<String> readUtf8(String path) {
    String sha = pathToSha.get(path);
    if (sha == null) {
      return Optional.empty();
    }
    if (blobCache.containsKey(path)) {
      String cached = blobCache.get(path);
      return cached == null ? Optional.empty() : Optional.of(cached);
    }
    Optional<String> body = gitHubClient.fetchBlobUtf8(owner, repo, sha, token);
    blobCache.put(path, body.orElse(null));
    return body;
  }

  /**
   * Reads YAML blobs for Kubernetes verification with a hard cap to avoid large monorepo fan-out.
   */
  public Optional<String> readUtf8ForKubernetes(String path, String lowerPath) {
    if (k8sYamlReads >= MAX_K8S_YAML_BLOB_READS
        || !(lowerPath.endsWith(".yml") || lowerPath.endsWith(".yaml"))) {
      return Optional.empty();
    }
    k8sYamlReads++;
    return readUtf8(path);
  }

}
