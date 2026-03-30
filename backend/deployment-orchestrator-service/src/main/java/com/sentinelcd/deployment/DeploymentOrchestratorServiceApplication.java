package com.sentinelcd.deployment;

import com.sentinelcd.common.security.BaseSecurityConfig;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@SpringBootApplication
@EntityScan(basePackages = "com.sentinelcd.deployment.entity")
@EnableJpaRepositories(basePackages = "com.sentinelcd.deployment.repository")
@ComponentScan(
    basePackages = {
      "com.sentinelcd.deployment",
      "com.sentinelcd.common.api",
      "com.sentinelcd.common.security",
      "com.sentinelcd.common.audit"
    },
    excludeFilters =
        @ComponentScan.Filter(
            type = FilterType.ASSIGNABLE_TYPE,
            classes = BaseSecurityConfig.class))
public class DeploymentOrchestratorServiceApplication {

  public static void main(String[] args) {
    SpringApplication.run(DeploymentOrchestratorServiceApplication.class, args);
  }
}
