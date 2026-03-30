package com.sentinelcd.discovery.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "cdplatform.git-integration")
public class GitIntegrationProperties {

  /** Base URL of git-integration-service (no trailing slash). */
  private String baseUrl = "http://localhost:8082";

  public String getBaseUrl() {
    return baseUrl;
  }

  public void setBaseUrl(String baseUrl) {
    this.baseUrl = baseUrl;
  }
}
