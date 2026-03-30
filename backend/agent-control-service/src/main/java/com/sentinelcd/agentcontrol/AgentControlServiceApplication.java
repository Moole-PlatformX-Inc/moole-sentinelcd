package com.sentinelcd.agentcontrol;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Build agent lifecycle management service entry point. */
@SpringBootApplication(
    scanBasePackages = {
      "com.sentinelcd.agentcontrol",
      "com.sentinelcd.common.api",
      "com.sentinelcd.common.security",
      "com.sentinelcd.common.audit"
    })
public class AgentControlServiceApplication {

  public static void main(String[] args) {
    SpringApplication.run(AgentControlServiceApplication.class, args);
  }
}
