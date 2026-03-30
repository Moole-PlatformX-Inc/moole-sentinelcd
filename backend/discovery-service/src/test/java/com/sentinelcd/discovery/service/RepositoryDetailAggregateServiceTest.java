package com.sentinelcd.discovery.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import com.sentinelcd.common.api.response.ApiResponse;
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
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class RepositoryDetailAggregateServiceTest {

  @Mock private GitIntegrationDiscoveryClient gitIntegrationDiscoveryClient;
  @Mock private ManifestAnalysisDiscoveryClient manifestAnalysisDiscoveryClient;

  @InjectMocks private RepositoryDetailAggregateService service;

  @Nested
  @DisplayName("aggregate")
  class Aggregate {

    @Test
    @DisplayName("composes git and manifest payloads")
    void happyPath() {
      UUID repoId = UUID.randomUUID();
      RepoResponse repo = new RepoResponse();
      repo.setId(repoId);
      repo.setScanStatus("COMPLETED");
      repo.setHasK8sManifest(true);
      when(gitIntegrationDiscoveryClient.getRepository(eq(repoId), any()))
          .thenReturn(ApiResponse.success(repo));
      when(gitIntegrationDiscoveryClient.listTechStack(eq(repoId), any()))
          .thenReturn(ApiResponse.success(List.of(new TechStackEntryResponse())));
      RepoFilePageResponse files = new RepoFilePageResponse();
      files.setContent(List.of());
      when(gitIntegrationDiscoveryClient.listRepositoryFiles(eq(repoId), eq(0), eq(50), any()))
          .thenReturn(ApiResponse.success(files));
      when(manifestAnalysisDiscoveryClient.getK8sSummary(eq(repoId), any()))
          .thenReturn(
              ApiResponse.success(
                  new K8sSummaryProxyResponse(1, 2, Map.of("Deployment", 1), List.of(), null)));
      K8sResourceProxyResponse dep =
          new K8sResourceProxyResponse(
              UUID.randomUUID(),
              repoId,
              "k8s/app.yaml",
              "Deployment",
              "api",
              "prod",
              "apps/v1",
              null,
              null,
              null,
              null,
              null,
              null,
              null,
              null,
              null,
              null);
      when(manifestAnalysisDiscoveryClient.listK8sResources(
              eq(repoId), eq("Deployment"), any()))
          .thenReturn(ApiResponse.success(List.of(dep)));
      when(manifestAnalysisDiscoveryClient.getDeployability(eq(repoId), any()))
          .thenReturn(
              ApiResponse.success(
                  new RepositoryDeployabilityProxyResponse(
                      repoId, true, "DEPLOYABLE", 100, List.of(), List.of(), List.of(), null)));

      RepositoryDetailAggregateResponse out =
          service.aggregate(repoId, 0, 50, "Bearer x");

      assertThat(out.getRepository().getId()).isEqualTo(repoId);
      assertThat(out.isK8sSectionAvailable()).isTrue();
      assertThat(out.getDeployments()).singleElement().matches(d -> "api".equals(d.resourceName()));
      assertThat(out.getK8sSummary().resourceCount()).isEqualTo(2);
      assertThat(out.getDeployability().status()).isEqualTo("DEPLOYABLE");
    }
  }

  @Nested
  @DisplayName("buildSuggestions")
  class Suggestions {

    @Test
    @DisplayName("suggests manifests when Dockerfile without K8s flag")
    void dockerWithoutK8s() {
      RepoResponse repo = new RepoResponse();
      repo.setHasDockerfile(true);
      repo.setHasK8sManifest(false);
      List<RepositorySuggestionResponse> s =
          RepositoryDetailAggregateService.buildSuggestions(repo, null, List.of(), false);
      assertThat(s.stream().map(RepositorySuggestionResponse::getTitle))
          .anyMatch(t -> t.contains("Kubernetes"));
    }

    @Test
    @DisplayName("warns when K8s flagged but no normalized resources")
    void k8sFlaggedEmptyResources() {
      RepoResponse repo = new RepoResponse();
      repo.setHasK8sManifest(true);
      K8sSummaryProxyResponse sum = new K8sSummaryProxyResponse(0, 0, Map.of(), List.of(), null);
      List<RepositorySuggestionResponse> s =
          RepositoryDetailAggregateService.buildSuggestions(repo, sum, List.of(), true);
      assertThat(s.stream().map(RepositorySuggestionResponse::getTitle))
          .anyMatch(t -> t.contains("manifest analysis"));
    }
  }
}
