package com.sentinelcd.deployment.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestTemplate;

@Configuration
@EnableConfigurationProperties(ManifestAnalysisProperties.class)
public class DeploymentBeansConfig {

  @Bean
  public RestTemplate deploymentRestTemplate() {
    return new RestTemplate();
  }
}
