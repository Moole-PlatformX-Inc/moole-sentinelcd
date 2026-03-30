package com.sentinelcd.auth;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Authentication and Authorization service entry point. */
@SpringBootApplication(
    scanBasePackages = {
      "com.sentinelcd.auth",
      "com.sentinelcd.common.api",
      "com.sentinelcd.common.audit",
      "com.sentinelcd.common.security"
    })
public class AuthServiceApplication {

  public static void main(String[] args) {
    SpringApplication.run(AuthServiceApplication.class, args);
  }
}
