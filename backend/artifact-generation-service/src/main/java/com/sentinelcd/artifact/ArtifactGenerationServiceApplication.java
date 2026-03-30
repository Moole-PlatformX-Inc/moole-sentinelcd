package com.sentinelcd.artifact;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Build artifact generation and storage service entry point. */
@SpringBootApplication(
    scanBasePackages = {
      "com.sentinelcd.artifact",
      "com.sentinelcd.common.api",
      "com.sentinelcd.common.security",
      "com.sentinelcd.common.audit"
    })
public class ArtifactGenerationServiceApplication {

  public static void main(String[] args) {
    SpringApplication.run(ArtifactGenerationServiceApplication.class, args);
  }
}
