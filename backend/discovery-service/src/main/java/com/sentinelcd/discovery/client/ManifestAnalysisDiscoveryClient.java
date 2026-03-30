package com.sentinelcd.discovery.client;

import com.sentinelcd.common.api.exception.PlatformException;
import com.sentinelcd.common.api.response.ApiResponse;
import com.sentinelcd.discovery.config.ManifestAnalysisProperties;
import com.sentinelcd.discovery.dto.K8sResourceProxyResponse;
import com.sentinelcd.discovery.dto.K8sSummaryProxyResponse;
import com.sentinelcd.discovery.dto.ManifestAnalyzeProxyRequest;
import com.sentinelcd.discovery.dto.ManifestAnalyzeProxyResponse;
import com.sentinelcd.discovery.dto.RepositoryDeployabilityProxyResponse;
import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Qualifier;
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
public class ManifestAnalysisDiscoveryClient {

  private final RestTemplate restTemplate;
  private final ManifestAnalysisProperties properties;

  public ManifestAnalysisDiscoveryClient(
      @Qualifier("manifestAnalysisRestTemplate") RestTemplate restTemplate,
      ManifestAnalysisProperties properties) {
    this.restTemplate = restTemplate;
    this.properties = properties;
  }

  public ApiResponse<ManifestAnalyzeProxyResponse> analyze(
      ManifestAnalyzeProxyRequest body, String authorization) {
    HttpHeaders headers = new HttpHeaders();
    headers.set(HttpHeaders.AUTHORIZATION, authorization);
    headers.setContentType(MediaType.APPLICATION_JSON);
    HttpEntity<ManifestAnalyzeProxyRequest> entity = new HttpEntity<>(body, headers);
    try {
      ResponseEntity<ApiResponse<ManifestAnalyzeProxyResponse>> res =
          restTemplate.exchange(
              properties.getBaseUrl() + "/api/v1/manifests/analyze",
              HttpMethod.POST,
              entity,
              new ParameterizedTypeReference<ApiResponse<ManifestAnalyzeProxyResponse>>() {});
      ApiResponse<ManifestAnalyzeProxyResponse> api = res.getBody();
      if (api == null) {
        throw new PlatformException("Empty response from manifest analysis", HttpStatus.BAD_GATEWAY);
      }
      return api;
    } catch (HttpClientErrorException | HttpServerErrorException e) {
      throw new PlatformException(
          "Manifest analysis error: " + e.getStatusCode(), HttpStatus.valueOf(e.getStatusCode().value()));
    } catch (RestClientException e) {
      throw new PlatformException("Manifest analysis unavailable", HttpStatus.BAD_GATEWAY);
    }
  }

  public ApiResponse<List<K8sResourceProxyResponse>> listK8sResources(
      UUID repoId, String resourceKind, String authorization) {
    UriComponentsBuilder uri =
        UriComponentsBuilder.fromHttpUrl(
            properties.getBaseUrl() + "/api/v1/repos/" + repoId + "/k8s-resources");
    if (resourceKind != null && !resourceKind.isBlank()) {
      uri.queryParam("resourceKind", resourceKind);
    }
    return exchangeGet(
        uri.encode().toUriString(),
        authorization,
        new ParameterizedTypeReference<ApiResponse<List<K8sResourceProxyResponse>>>() {});
  }

  public ApiResponse<K8sSummaryProxyResponse> getK8sSummary(UUID repoId, String authorization) {
    return exchangeGet(
        properties.getBaseUrl() + "/api/v1/repos/" + repoId + "/k8s-summary",
        authorization,
        new ParameterizedTypeReference<ApiResponse<K8sSummaryProxyResponse>>() {});
  }

  public ApiResponse<RepositoryDeployabilityProxyResponse> getDeployability(
      UUID repoId, String authorization) {
    return exchangeGet(
        properties.getBaseUrl() + "/api/v1/repos/" + repoId + "/deployability",
        authorization,
        new ParameterizedTypeReference<ApiResponse<RepositoryDeployabilityProxyResponse>>() {});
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
        throw new PlatformException("Empty response from manifest analysis", HttpStatus.BAD_GATEWAY);
      }
      return api;
    } catch (HttpClientErrorException | HttpServerErrorException e) {
      throw new PlatformException(
          "Manifest analysis error: " + e.getStatusCode(), HttpStatus.valueOf(e.getStatusCode().value()));
    } catch (RestClientException e) {
      throw new PlatformException("Manifest analysis unavailable", HttpStatus.BAD_GATEWAY);
    }
  }
}
