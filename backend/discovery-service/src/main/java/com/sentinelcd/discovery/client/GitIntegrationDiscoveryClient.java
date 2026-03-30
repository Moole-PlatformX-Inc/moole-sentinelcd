package com.sentinelcd.discovery.client;

import com.sentinelcd.common.api.exception.PlatformException;
import com.sentinelcd.common.api.response.ApiResponse;
import com.sentinelcd.discovery.config.GitIntegrationProperties;
import com.sentinelcd.discovery.dto.CreateDiscoveryJobRequest;
import com.sentinelcd.discovery.dto.ManifestFileProxyPayload;
import com.sentinelcd.discovery.dto.DashboardSummaryResponse;
import com.sentinelcd.discovery.dto.DiscoveryJobResponse;
import com.sentinelcd.discovery.dto.RepoFilePageResponse;
import com.sentinelcd.discovery.dto.RepoPageResponse;
import com.sentinelcd.discovery.dto.RepoResponse;
import com.sentinelcd.discovery.dto.TechStackEntryResponse;
import java.util.List;
import java.util.UUID;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

@Service
public class GitIntegrationDiscoveryClient {

  private final RestTemplate restTemplate;
  private final GitIntegrationProperties properties;

  public GitIntegrationDiscoveryClient(
      RestTemplate gitIntegrationRestTemplate, GitIntegrationProperties properties) {
    this.restTemplate = gitIntegrationRestTemplate;
    this.properties = properties;
  }

  public ApiResponse<DiscoveryJobResponse> createJob(
      CreateDiscoveryJobRequest body, String authorization) {
    HttpHeaders headers = new HttpHeaders();
    headers.set(HttpHeaders.AUTHORIZATION, authorization);
    headers.setContentType(MediaType.APPLICATION_JSON);
    HttpEntity<CreateDiscoveryJobRequest> entity = new HttpEntity<>(body, headers);
    try {
      ResponseEntity<ApiResponse<DiscoveryJobResponse>> res =
          restTemplate.exchange(
              properties.getBaseUrl() + "/api/v1/discovery/jobs",
              HttpMethod.POST,
              entity,
              new ParameterizedTypeReference<ApiResponse<DiscoveryJobResponse>>() {});
      ApiResponse<DiscoveryJobResponse> api = res.getBody();
      if (api == null) {
        throw new PlatformException("Empty response from git integration", HttpStatus.BAD_GATEWAY);
      }
      return api;
    } catch (HttpClientErrorException | HttpServerErrorException e) {
      throw new PlatformException(
          "Git integration error: " + e.getStatusCode(), HttpStatus.valueOf(e.getStatusCode().value()));
    } catch (RestClientException e) {
      throw new PlatformException("Git integration unavailable", HttpStatus.BAD_GATEWAY);
    }
  }

  public ApiResponse<DiscoveryJobResponse> getJob(UUID jobId, String authorization) {
    HttpHeaders headers = new HttpHeaders();
    headers.set(HttpHeaders.AUTHORIZATION, authorization);
    HttpEntity<Void> entity = new HttpEntity<>(headers);
    try {
      ResponseEntity<ApiResponse<DiscoveryJobResponse>> res =
          restTemplate.exchange(
              properties.getBaseUrl() + "/api/v1/discovery/jobs/" + jobId,
              HttpMethod.GET,
              entity,
              new ParameterizedTypeReference<ApiResponse<DiscoveryJobResponse>>() {});
      ApiResponse<DiscoveryJobResponse> api = res.getBody();
      if (api == null) {
        throw new PlatformException("Empty response from git integration", HttpStatus.BAD_GATEWAY);
      }
      return api;
    } catch (HttpClientErrorException | HttpServerErrorException e) {
      throw new PlatformException(
          "Git integration error: " + e.getStatusCode(), HttpStatus.valueOf(e.getStatusCode().value()));
    } catch (RestClientException e) {
      throw new PlatformException("Git integration unavailable", HttpStatus.BAD_GATEWAY);
    }
  }

  public ApiResponse<List<DiscoveryJobResponse>> listJobs(UUID orgId, String authorization) {
    String url =
        UriComponentsBuilder.fromHttpUrl(properties.getBaseUrl() + "/api/v1/discovery/jobs")
            .queryParam("orgId", orgId)
            .encode()
            .toUriString();
    return exchangeGet(
        url, authorization, new ParameterizedTypeReference<ApiResponse<List<DiscoveryJobResponse>>>() {});
  }

  public ApiResponse<DashboardSummaryResponse> getDashboardSummary(
      UUID orgId, String authorization) {
    String url =
        UriComponentsBuilder.fromHttpUrl(properties.getBaseUrl() + "/api/v1/dashboard/summary")
            .queryParam("orgId", orgId)
            .encode()
            .toUriString();
    return exchangeGet(
        url,
        authorization,
        new ParameterizedTypeReference<ApiResponse<DashboardSummaryResponse>>() {});
  }

  public ApiResponse<List<ManifestFileProxyPayload>> listK8sManifests(UUID repoId, String authorization) {
    String url = properties.getBaseUrl() + "/api/v1/repos/" + repoId + "/k8s-manifests";
    return exchangeGet(
        url,
        authorization,
        new ParameterizedTypeReference<ApiResponse<List<ManifestFileProxyPayload>>>() {});
  }

  public ApiResponse<RepoPageResponse> listRepositories(
      UUID orgId,
      String search,
      String scanStatus,
      String runtimeStatus,
      Boolean archived,
      Boolean fork,
      String primaryLanguage,
      String framework,
      Boolean hasDockerfile,
      Boolean hasK8s,
      String sortBy,
      String sortDir,
      int page,
      int size,
      String authorization) {
    UriComponentsBuilder uri =
        UriComponentsBuilder.fromHttpUrl(properties.getBaseUrl() + "/api/v1/repos")
            .queryParam("orgId", orgId)
            .queryParam("page", page)
            .queryParam("size", size);
    if (search != null && !search.isBlank()) {
      uri.queryParam("search", search);
    }
    if (scanStatus != null && !scanStatus.isBlank()) {
      uri.queryParam("scanStatus", scanStatus);
    }
    if (runtimeStatus != null && !runtimeStatus.isBlank()) {
      uri.queryParam("runtimeStatus", runtimeStatus);
    }
    if (archived != null) {
      uri.queryParam("archived", archived);
    }
    if (fork != null) {
      uri.queryParam("fork", fork);
    }
    if (primaryLanguage != null && !primaryLanguage.isBlank()) {
      uri.queryParam("primaryLanguage", primaryLanguage);
    }
    if (framework != null && !framework.isBlank()) {
      uri.queryParam("framework", framework);
    }
    if (hasDockerfile != null) {
      uri.queryParam("hasDockerfile", hasDockerfile);
    }
    if (hasK8s != null) {
      uri.queryParam("hasK8s", hasK8s);
    }
    if (sortBy != null && !sortBy.isBlank()) {
      uri.queryParam("sortBy", sortBy);
    }
    if (sortDir != null && !sortDir.isBlank()) {
      uri.queryParam("sortDir", sortDir);
    }
    return exchangeGet(
        uri.encode().toUriString(),
        authorization,
        new ParameterizedTypeReference<ApiResponse<RepoPageResponse>>() {});
  }

  public ApiResponse<RepoResponse> getRepository(UUID repoId, String authorization) {
    return exchangeGet(
        properties.getBaseUrl() + "/api/v1/repos/" + repoId,
        authorization,
        new ParameterizedTypeReference<ApiResponse<RepoResponse>>() {});
  }

  public ApiResponse<RepoFilePageResponse> listRepositoryFiles(
      UUID repoId, int page, int size, String authorization) {
    String url =
        UriComponentsBuilder.fromHttpUrl(properties.getBaseUrl() + "/api/v1/repos/" + repoId + "/files")
            .queryParam("page", page)
            .queryParam("size", size)
            .encode()
            .toUriString();
    return exchangeGet(
        url, authorization, new ParameterizedTypeReference<ApiResponse<RepoFilePageResponse>>() {});
  }

  public ApiResponse<List<TechStackEntryResponse>> listTechStack(
      UUID repoId, String authorization) {
    return exchangeGet(
        properties.getBaseUrl() + "/api/v1/repos/" + repoId + "/tech-stack",
        authorization,
        new ParameterizedTypeReference<ApiResponse<List<TechStackEntryResponse>>>() {});
  }

  public ApiResponse<DiscoveryJobResponse> rescanRepository(UUID repoId, String authorization) {
    HttpHeaders headers = new HttpHeaders();
    headers.set(HttpHeaders.AUTHORIZATION, authorization);
    HttpEntity<Void> entity = new HttpEntity<>(headers);
    try {
      ResponseEntity<ApiResponse<DiscoveryJobResponse>> res =
          restTemplate.exchange(
              properties.getBaseUrl() + "/api/v1/repos/" + repoId + "/rescan",
              HttpMethod.POST,
              entity,
              new ParameterizedTypeReference<ApiResponse<DiscoveryJobResponse>>() {});
      ApiResponse<DiscoveryJobResponse> api = res.getBody();
      if (api == null) {
        throw new PlatformException("Empty response from git integration", HttpStatus.BAD_GATEWAY);
      }
      return api;
    } catch (HttpClientErrorException | HttpServerErrorException e) {
      throw new PlatformException(
          "Git integration error: " + e.getStatusCode(), HttpStatus.valueOf(e.getStatusCode().value()));
    } catch (RestClientException e) {
      throw new PlatformException("Git integration unavailable", HttpStatus.BAD_GATEWAY);
    }
  }

  private <T> ApiResponse<T> exchangeGet(
      String url,
      String authorization,
      ParameterizedTypeReference<ApiResponse<T>> responseType) {
    HttpHeaders headers = new HttpHeaders();
    headers.set(HttpHeaders.AUTHORIZATION, authorization);
    HttpEntity<Void> entity = new HttpEntity<>(headers);
    try {
      ResponseEntity<ApiResponse<T>> res =
          restTemplate.exchange(url, HttpMethod.GET, entity, responseType);
      ApiResponse<T> api = res.getBody();
      if (api == null) {
        throw new PlatformException("Empty response from git integration", HttpStatus.BAD_GATEWAY);
      }
      return api;
    } catch (HttpClientErrorException | HttpServerErrorException e) {
      throw new PlatformException(
          "Git integration error: " + e.getStatusCode(), HttpStatus.valueOf(e.getStatusCode().value()));
    } catch (RestClientException e) {
      throw new PlatformException("Git integration unavailable", HttpStatus.BAD_GATEWAY);
    }
  }
}
