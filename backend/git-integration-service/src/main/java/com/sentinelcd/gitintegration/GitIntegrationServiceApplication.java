package com.sentinelcd.gitintegration;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.ComponentScan;

@SpringBootApplication
@ComponentScan(basePackages = {
    "com.sentinelcd.gitintegration", 
    "com.sentinelcd.common.api", 
    "com.sentinelcd.common.security"
})
public class GitIntegrationServiceApplication {

  public static void main(String[] args) {
    SpringApplication.run(GitIntegrationServiceApplication.class, args);
  }
}
