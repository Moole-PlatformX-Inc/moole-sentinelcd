package com.sentinelcd.runtime;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Kubernetes cluster management service entry point. */
@SpringBootApplication(
    scanBasePackages = {
      "com.sentinelcd.runtime",
      "com.sentinelcd.common.api",
      "com.sentinelcd.common.security",
      "com.sentinelcd.common.audit"
    })
public class RuntimeClusterServiceApplication {

  public static void main(String[] args) {
    SpringApplication.run(RuntimeClusterServiceApplication.class, args);
  }
}
