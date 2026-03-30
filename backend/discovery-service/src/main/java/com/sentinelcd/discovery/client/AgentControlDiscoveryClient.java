package com.sentinelcd.discovery.client;

import com.sentinelcd.common.api.exception.PlatformException;
import com.sentinelcd.common.api.response.ApiResponse;
import com.sentinelcd.discovery.config.AgentControlProperties;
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
public class AgentControlDiscoveryClient {

  private static final ParameterizedTypeReference<ApiResponse<JsonNode>> API =
      new ParameterizedTypeReference<>() {};

  private final RestTemplate restTemplate;
  private final AgentControlProperties properties;

  public AgentControlDiscoveryClient(
      @Qualifier("agentControlRestTemplate") RestTemplate restTemplate, AgentControlProperties properties) {
    this.restTemplate = restTemplate;
    this.properties = properties;
  }

  public ApiResponse<JsonNode> listOrgAgents(UUID orgId, String authorization) {
    return exchangeGet(
        properties.getBaseUrl() + "/api/v1/orgs/" + orgId + "/agents", authorization);
  }

  public ApiResponse<JsonNode> getOrgAgent(UUID orgId, UUID agentId, String authorization) {
    return exchangeGet(
        properties.getBaseUrl() + "/api/v1/orgs/" + orgId + "/agents/" + agentId, authorization);
  }

  public ApiResponse<JsonNode> startupCommand(UUID orgId, JsonNode body, String authorization) {
    HttpHeaders headers = new HttpHeaders();
    headers.set(HttpHeaders.AUTHORIZATION, authorization);
    headers.setContentType(MediaType.APPLICATION_JSON);
    return exchange(
        properties.getBaseUrl() + "/api/v1/orgs/" + orgId + "/agents/startup-command",
        HttpMethod.POST,
        new HttpEntity<>(body, headers));
  }

  public ApiResponse<JsonNode> listOrgEnvironments(UUID orgId, String applicationLabel, String authorization) {
    String url = properties.getBaseUrl() + "/api/v1/orgs/" + orgId + "/environments";
    if (applicationLabel != null && !applicationLabel.isBlank()) {
      url = url + "?applicationLabel=" + applicationLabel;
    }
    return exchangeGet(url, authorization);
  }

  public ApiResponse<JsonNode> listRepoManifestGroups(UUID repoId, String authorization) {
    return exchangeGet(
        properties.getBaseUrl() + "/api/v1/repos/" + repoId + "/manifest-groups", authorization);
  }

  private ApiResponse<JsonNode> exchangeGet(String url, String authorization) {
    HttpHeaders headers = new HttpHeaders();
    headers.set(HttpHeaders.AUTHORIZATION, authorization);
    return exchange(url, HttpMethod.GET, new HttpEntity<>(headers));
  }

  private ApiResponse<JsonNode> exchange(String url, HttpMethod method, HttpEntity<?> entity) {
    try {
      ResponseEntity<ApiResponse<JsonNode>> res = restTemplate.exchange(url, method, entity, API);
      ApiResponse<JsonNode> body = res.getBody();
      if (body == null) {
        throw new PlatformException("Empty response from agent-control-service", HttpStatus.BAD_GATEWAY);
      }
      return body;
    } catch (HttpClientErrorException e) {
      throw new PlatformException(
          "Agent-control error: " + e.getStatusCode(), HttpStatus.valueOf(e.getStatusCode().value()));
    } catch (HttpServerErrorException e) {
      throw new PlatformException(
          "Agent-control error: " + e.getStatusCode(), HttpStatus.BAD_GATEWAY);
    } catch (RestClientException e) {
      throw new PlatformException("Agent-control request failed", HttpStatus.BAD_GATEWAY);
    }
  }
}

