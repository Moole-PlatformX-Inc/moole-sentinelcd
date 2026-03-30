package com.sentinelcd.agentcontrol.controller;

import com.sentinelcd.agentcontrol.config.AgentControlProperties;
import java.util.UUID;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestTemplate;

@RestController
@RequestMapping("/api/v1/repos")
public class RepoManifestGroupProxyController {

  private final RestTemplate restTemplate;
  private final AgentControlProperties properties;

  public RepoManifestGroupProxyController(RestTemplate restTemplate, AgentControlProperties properties) {
    this.restTemplate = restTemplate;
    this.properties = properties;
  }

  @GetMapping("/{repoId}/manifest-groups")
  @PreAuthorize("hasAnyRole('PLATFORM_ADMIN', 'DEVOPS_ENGINEER', 'DEVELOPER', 'VIEWER')")
  @SuppressWarnings("null")
  public ResponseEntity<String> listManifestGroups(
      @PathVariable UUID repoId, @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization) {
    String url =
        properties.getGitIntegration().getBaseUrl()
            + "/api/v1/repos/"
            + repoId
            + "/manifest-groups";
    HttpHeaders headers = new HttpHeaders();
    headers.set(HttpHeaders.AUTHORIZATION, authorization);
    return restTemplate.exchange(url, HttpMethod.GET, new HttpEntity<>(headers), String.class);
  }
}

