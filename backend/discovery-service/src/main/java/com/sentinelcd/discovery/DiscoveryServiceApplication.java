package com.sentinelcd.discovery;

import com.sentinelcd.common.security.BaseSecurityConfig;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;

/** Service discovery service entry point. */
@SpringBootApplication
@ComponentScan(
    basePackages = {
      "com.sentinelcd.discovery",
      "com.sentinelcd.common.api",
      "com.sentinelcd.common.security",
      "com.sentinelcd.common.audit"
    },
    excludeFilters =
        @ComponentScan.Filter(
            type = FilterType.ASSIGNABLE_TYPE,
            classes = BaseSecurityConfig.class))
public class DiscoveryServiceApplication {

  public static void main(String[] args) {
    SpringApplication.run(DiscoveryServiceApplication.class, args);
  }
}
