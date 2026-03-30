package com.sentinelcd.discovery.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "cdplatform.deployment-orchestrator")
public class DeploymentOrchestratorProperties {

  private String baseUrl = "http://localhost:8084";

  public String getBaseUrl() {
    return baseUrl;
  }

  public void setBaseUrl(String baseUrl) {
    this.baseUrl = baseUrl;
  }
}
