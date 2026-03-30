package com.sentinelcd.deployment.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "cdplatform.manifest-analysis")
public class ManifestAnalysisProperties {

  /** Base URL of manifest-analysis-service (no trailing slash). */
  private String baseUrl = "http://localhost:8083";

  public String getBaseUrl() {
    return baseUrl;
  }

  public void setBaseUrl(String baseUrl) {
    this.baseUrl = baseUrl;
  }
}
