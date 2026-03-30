package com.sentinelcd.agentcontrol.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestTemplate;

@Configuration
public class AgentControlBeansConfig {

  @Bean
  public RestTemplate agentControlRestTemplate() {
    return new RestTemplate();
  }
}

