package com.sentinelcd.discovery.client;

import com.sentinelcd.common.api.exception.PlatformException;
import com.sentinelcd.common.api.response.ApiResponse;
import com.sentinelcd.discovery.config.DeploymentOrchestratorProperties;
import com.fasterxml.jackson.databind.JsonNode;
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

@Service
public class DeploymentOrchestratorDiscoveryClient {

  private static final ParameterizedTypeReference<ApiResponse<JsonNode>> DEPLOYMENT_API =
      new ParameterizedTypeReference<>() {};

  private final RestTemplate restTemplate;
  private final DeploymentOrchestratorProperties properties;

  public DeploymentOrchestratorDiscoveryClient(
      @Qualifier("deploymentOrchestratorRestTemplate") RestTemplate restTemplate,
      DeploymentOrchestratorProperties properties) {
    this.restTemplate = restTemplate;
    this.properties = properties;
  }

  public ApiResponse<JsonNode> createDeployment(JsonNode body, String authorization) {
    HttpHeaders headers = new HttpHeaders();
    headers.set(HttpHeaders.AUTHORIZATION, authorization);
    headers.setContentType(MediaType.APPLICATION_JSON);
    HttpEntity<JsonNode> entity = new HttpEntity<>(body, headers);
    return exchange(
        properties.getBaseUrl() + "/api/v1/deployments", HttpMethod.POST, entity, DEPLOYMENT_API);
  }

  public ApiResponse<JsonNode> getDeployment(UUID deploymentId, String authorization) {
    return exchangeGet(
        properties.getBaseUrl() + "/api/v1/deployments/" + deploymentId, authorization, DEPLOYMENT_API);
  }

  public ApiResponse<JsonNode> listEvents(UUID deploymentId, String authorization) {
    return exchangeGet(
        properties.getBaseUrl() + "/api/v1/deployments/" + deploymentId + "/events",
        authorization,
        DEPLOYMENT_API);
  }

  public ApiResponse<JsonNode> retryDeployment(UUID deploymentId, String authorization) {
    HttpHeaders headers = new HttpHeaders();
    headers.set(HttpHeaders.AUTHORIZATION, authorization);
    HttpEntity<Void> entity = new HttpEntity<>(headers);
    return exchange(
        properties.getBaseUrl() + "/api/v1/deployments/" + deploymentId + "/retry",
        HttpMethod.POST,
        entity,
        DEPLOYMENT_API);
  }

  public ApiResponse<JsonNode> rollbackDeployment(UUID deploymentId, String authorization) {
    HttpHeaders headers = new HttpHeaders();
    headers.set(HttpHeaders.AUTHORIZATION, authorization);
    HttpEntity<Void> entity = new HttpEntity<>(headers);
    return exchange(
        properties.getBaseUrl() + "/api/v1/deployments/" + deploymentId + "/rollback",
        HttpMethod.POST,
        entity,
        DEPLOYMENT_API);
  }

  public ApiResponse<JsonNode> listClusters(UUID orgId, String authorization) {
    return exchangeGet(
        properties.getBaseUrl() + "/api/v1/clusters?orgId=" + orgId,
        authorization,
        DEPLOYMENT_API);
  }

  private <T> ApiResponse<T> exchangeGet(
      String url, String authorization, ParameterizedTypeReference<ApiResponse<T>> responseType) {
    HttpHeaders headers = new HttpHeaders();
    headers.set(HttpHeaders.AUTHORIZATION, authorization);
    HttpEntity<Void> entity = new HttpEntity<>(headers);
    return exchange(url, HttpMethod.GET, entity, responseType);
  }

  private <T> ApiResponse<T> exchange(
      String url,
      HttpMethod method,
      HttpEntity<?> entity,
      ParameterizedTypeReference<ApiResponse<T>> responseType) {
    try {
      ResponseEntity<ApiResponse<T>> res =
          restTemplate.exchange(url, method, entity, responseType);
      ApiResponse<T> api = res.getBody();
      if (api == null) {
        throw new PlatformException("Empty response from deployment orchestrator", HttpStatus.BAD_GATEWAY);
      }
      return api;
    } catch (HttpClientErrorException | HttpServerErrorException e) {
      throw new PlatformException(
          "Deployment orchestrator error: " + e.getStatusCode(),
          HttpStatus.valueOf(e.getStatusCode().value()));
    } catch (RestClientException e) {
      throw new PlatformException("Deployment orchestrator unavailable", HttpStatus.BAD_GATEWAY);
    }
  }
}
