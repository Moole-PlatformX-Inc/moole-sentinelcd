package com.sentinelcd.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** API Gateway (Spring Cloud Gateway) — reactive edge that routes to platform services. */
@SpringBootApplication(scanBasePackages = "com.sentinelcd.gateway")
public class ApiGatewayApplication {

  public static void main(String[] args) {
    SpringApplication.run(ApiGatewayApplication.class, args);
  }
}
