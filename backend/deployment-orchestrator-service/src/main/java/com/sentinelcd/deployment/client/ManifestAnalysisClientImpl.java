package com.sentinelcd.deployment.client;

import com.sentinelcd.common.api.exception.PlatformException;
import com.sentinelcd.common.api.response.ApiResponse;
import com.sentinelcd.deployment.config.ManifestAnalysisProperties;
import java.util.Map;
import java.util.UUID;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

@Service
public class ManifestAnalysisClientImpl implements ManifestAnalysisClient {

  private final RestTemplate restTemplate;
  private final ManifestAnalysisProperties properties;

  public ManifestAnalysisClientImpl(
      RestTemplate deploymentRestTemplate, ManifestAnalysisProperties properties) {
    this.restTemplate = deploymentRestTemplate;
    this.properties = properties;
  }

  @Override
  public void requireDeployableRepository(UUID repoId, String authorization) {
    String url = properties.getBaseUrl() + "/api/v1/repos/" + repoId + "/deployability";
    HttpHeaders headers = new HttpHeaders();
    headers.set(HttpHeaders.AUTHORIZATION, authorization);
    HttpEntity<Void> entity = new HttpEntity<>(headers);
    try {
      ResponseEntity<ApiResponse<Map<String, Object>>> res =
          restTemplate.exchange(
              url,
              HttpMethod.GET,
              entity,
              new ParameterizedTypeReference<ApiResponse<Map<String, Object>>>() {});
      ApiResponse<Map<String, Object>> body = res.getBody();
      if (body == null || body.getData() == null) {
        throw new PlatformException("Empty deployability response", HttpStatus.BAD_GATEWAY);
      }
      Map<String, Object> data = body.getData();
      Object deployable = data.get("deployable");
      Object status = data.get("status");
      boolean ok = Boolean.TRUE.equals(deployable) && "DEPLOYABLE".equals(String.valueOf(status));
      if (!ok) {
        throw new PlatformException(
            "Repository is not DEPLOYABLE (status="
                + status
                + "). Resolve manifest issues before deploying.",
            HttpStatus.BAD_REQUEST);
      }
    } catch (HttpClientErrorException.NotFound e) {
      throw new PlatformException("Repository or deployability not found", HttpStatus.NOT_FOUND);
    } catch (HttpClientErrorException | HttpServerErrorException e) {
      throw new PlatformException(
          "Manifest analysis error: " + e.getStatusCode(),
          HttpStatus.valueOf(e.getStatusCode().value()));
    } catch (RestClientException e) {
      throw new PlatformException("Manifest analysis unavailable", HttpStatus.BAD_GATEWAY);
    }
  }

  @Override
  public void requireK8sDeployReady(UUID repoId, String authorization) {
    String url = properties.getBaseUrl() + "/api/v1/repos/" + repoId + "/k8s-summary";
    HttpHeaders headers = new HttpHeaders();
    headers.set(HttpHeaders.AUTHORIZATION, authorization);
    HttpEntity<Void> entity = new HttpEntity<>(headers);
    try {
      ResponseEntity<ApiResponse<Map<String, Object>>> res =
          restTemplate.exchange(
              url,
              HttpMethod.GET,
              entity,
              new ParameterizedTypeReference<ApiResponse<Map<String, Object>>>() {});
      ApiResponse<Map<String, Object>> body = res.getBody();
      if (body == null || body.getData() == null) {
        throw new PlatformException("Empty k8s summary response", HttpStatus.BAD_GATEWAY);
      }
      Object resourceCount = body.getData().get("resourceCount");
      int rc = 0;
      if (resourceCount instanceof Number) {
        rc = ((Number) resourceCount).intValue();
      } else if (resourceCount != null) {
        rc = Integer.parseInt(String.valueOf(resourceCount));
      }
      if (rc <= 0) {
        throw new PlatformException(
            "Repository is not Kubernetes deploy-ready (no normalized resources). Run manifest analysis.",
            HttpStatus.BAD_REQUEST);
      }
    } catch (HttpClientErrorException.NotFound e) {
      throw new PlatformException("Repository or k8s summary not found", HttpStatus.NOT_FOUND);
    } catch (HttpClientErrorException | HttpServerErrorException e) {
      throw new PlatformException(
          "Manifest analysis error: " + e.getStatusCode(),
          HttpStatus.valueOf(e.getStatusCode().value()));
    } catch (RestClientException e) {
      throw new PlatformException("Manifest analysis unavailable", HttpStatus.BAD_GATEWAY);
    }
  }
}
