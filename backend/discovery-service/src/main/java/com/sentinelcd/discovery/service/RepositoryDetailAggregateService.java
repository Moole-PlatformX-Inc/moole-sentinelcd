package com.sentinelcd.discovery.service;

import com.sentinelcd.common.api.exception.PlatformException;
import com.sentinelcd.discovery.client.GitIntegrationDiscoveryClient;
import com.sentinelcd.discovery.client.ManifestAnalysisDiscoveryClient;
import com.sentinelcd.discovery.dto.K8sResourceProxyResponse;
import com.sentinelcd.discovery.dto.K8sSummaryProxyResponse;
import com.sentinelcd.discovery.dto.RepoFilePageResponse;
import com.sentinelcd.discovery.dto.RepoResponse;
import com.sentinelcd.discovery.dto.RepositoryDeployabilityProxyResponse;
import com.sentinelcd.discovery.dto.RepositoryDetailAggregateResponse;
import com.sentinelcd.discovery.dto.RepositorySuggestionResponse;
import com.sentinelcd.discovery.dto.TechStackEntryResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class RepositoryDetailAggregateService {

  private final GitIntegrationDiscoveryClient gitIntegrationDiscoveryClient;
  private final ManifestAnalysisDiscoveryClient manifestAnalysisDiscoveryClient;

  public RepositoryDetailAggregateService(
      GitIntegrationDiscoveryClient gitIntegrationDiscoveryClient,
      ManifestAnalysisDiscoveryClient manifestAnalysisDiscoveryClient) {
    this.gitIntegrationDiscoveryClient = gitIntegrationDiscoveryClient;
    this.manifestAnalysisDiscoveryClient = manifestAnalysisDiscoveryClient;
  }

  public RepositoryDetailAggregateResponse aggregate(
      UUID repoId, int filesPage, int filesSize, String authorization) {
    RepoResponse repository =
        requireData(gitIntegrationDiscoveryClient.getRepository(repoId, authorization));
    List<TechStackEntryResponse> techStack =
        nullToEmpty(gitIntegrationDiscoveryClient.listTechStack(repoId, authorization).getData());
    RepoFilePageResponse filesPageData =
        requireData(
            gitIntegrationDiscoveryClient.listRepositoryFiles(
                repoId, filesPage, filesSize, authorization));

    K8sSummaryProxyResponse k8sSummary = null;
    List<K8sResourceProxyResponse> deployments = List.of();
    RepositoryDeployabilityProxyResponse deployability = null;
    boolean k8sOk = false;
    try {
      k8sSummary =
          requireData(manifestAnalysisDiscoveryClient.getK8sSummary(repoId, authorization));
      deployments =
          nullToEmpty(
              manifestAnalysisDiscoveryClient
                  .listK8sResources(repoId, "Deployment", authorization)
                  .getData());
      deployability =
          requireData(manifestAnalysisDiscoveryClient.getDeployability(repoId, authorization));
      k8sOk = true;
    } catch (PlatformException ignored) {
      // Partial aggregate: git data still useful when manifest-analysis is down.
    }

    RepositoryDetailAggregateResponse out = new RepositoryDetailAggregateResponse();
    out.setRepository(repository);
    out.setTechStack(techStack);
    out.setFilesPage(filesPageData);
    out.setK8sSummary(k8sSummary);
    out.setDeployments(deployments);
    out.setDeployability(deployability);
    out.setK8sSectionAvailable(k8sOk);
    out.setSuggestions(buildSuggestions(repository, k8sSummary, techStack, k8sOk));
    return out;
  }

  private static <T> T requireData(com.sentinelcd.common.api.response.ApiResponse<T> api) {
    if (api == null || api.getData() == null) {
      throw new PlatformException("Empty downstream response", HttpStatus.BAD_GATEWAY);
    }
    return api.getData();
  }

  private static <T> List<T> nullToEmpty(List<T> list) {
    return list == null ? List.of() : list;
  }

  static List<RepositorySuggestionResponse> buildSuggestions(
      RepoResponse repo,
      K8sSummaryProxyResponse k8sSummary,
      List<TechStackEntryResponse> techStack,
      boolean k8sOk) {
    List<RepositorySuggestionResponse> out = new ArrayList<>();
    if (repo.isHasDockerfile() && !repo.isHasK8sManifest()) {
      RepositorySuggestionResponse s = new RepositorySuggestionResponse();
      s.setSeverity("info");
      s.setTitle("Add Kubernetes manifests");
      s.setDetail("Dockerfile detected but repository is not flagged for Kubernetes YAML yet.");
      out.add(s);
    }
    if (repo.isHasK8sManifest() && k8sOk) {
      int normalized = k8sSummary != null ? k8sSummary.resourceCount() : 0;
      if (normalized == 0) {
        RepositorySuggestionResponse s = new RepositorySuggestionResponse();
        s.setSeverity("warning");
        s.setTitle("Run manifest analysis");
        s.setDetail("Kubernetes files are flagged but no normalized resources are stored yet.");
        out.add(s);
      }
    }
    if ("FAILED".equalsIgnoreCase(repo.getScanStatus())) {
      RepositorySuggestionResponse s = new RepositorySuggestionResponse();
      s.setSeverity("error");
      s.setTitle("Repository scan failed");
      s.setDetail("Trigger a rescan from the platform or review discovery job logs.");
      out.add(s);
    }
    if ("COMPLETED".equalsIgnoreCase(repo.getScanStatus())
        && (techStack == null || techStack.isEmpty())) {
      RepositorySuggestionResponse s = new RepositorySuggestionResponse();
      s.setSeverity("info");
      s.setTitle("Technology signals sparse");
      s.setDetail("Run discovery ingest or rescan to populate language and framework hints.");
      out.add(s);
    }
    return out;
  }
}
