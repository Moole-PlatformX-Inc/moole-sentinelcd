package com.sentinelcd.discovery.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestTemplate;

@Configuration
@EnableConfigurationProperties({
  GitIntegrationProperties.class,
  ManifestAnalysisProperties.class,
  DeploymentOrchestratorProperties.class,
  AgentControlProperties.class
})
public class DiscoveryWebClientConfig {

  @Bean
  RestTemplate gitIntegrationRestTemplate() {
    return new RestTemplate();
  }

  @Bean
  RestTemplate manifestAnalysisRestTemplate() {
    return new RestTemplate();
  }

  @Bean
  RestTemplate deploymentOrchestratorRestTemplate() {
    return new RestTemplate();
  }

  @Bean
  RestTemplate agentControlRestTemplate() {
    return new RestTemplate();
  }
}
