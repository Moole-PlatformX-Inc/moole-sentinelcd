package com.sentinelcd.manifest;

import com.sentinelcd.common.security.BaseSecurityConfig;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

/** CI/CD manifest parsing and analysis service entry point. */
@SpringBootApplication
@EntityScan(basePackages = "com.sentinelcd.manifest.entity")
@EnableJpaRepositories(basePackages = "com.sentinelcd.manifest.repository")
@ComponentScan(
    basePackages = {
      "com.sentinelcd.manifest",
      "com.sentinelcd.common.api",
      "com.sentinelcd.common.security",
      "com.sentinelcd.common.audit"
    },
    excludeFilters =
        @ComponentScan.Filter(
            type = FilterType.ASSIGNABLE_TYPE,
            classes = BaseSecurityConfig.class))
public class ManifestAnalysisServiceApplication {

  public static void main(String[] args) {
    SpringApplication.run(ManifestAnalysisServiceApplication.class, args);
  }
}
