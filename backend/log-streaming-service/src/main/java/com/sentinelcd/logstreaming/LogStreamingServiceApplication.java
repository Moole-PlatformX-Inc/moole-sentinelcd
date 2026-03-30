package com.sentinelcd.logstreaming;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Real-time log streaming service entry point. */
@SpringBootApplication(
    scanBasePackages = {
      "com.sentinelcd.logstreaming",
      "com.sentinelcd.common.api",
      "com.sentinelcd.common.security",
      "com.sentinelcd.common.audit"
    })
public class LogStreamingServiceApplication {

  public static void main(String[] args) {
    SpringApplication.run(LogStreamingServiceApplication.class, args);
  }
}
