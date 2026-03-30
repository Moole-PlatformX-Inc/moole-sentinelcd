package com.sentinelcd.gateway;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.test.web.reactive.server.WebTestClient;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureWebTestClient
class ApiGatewayApplicationTest {

  @Autowired private ApplicationContext context;
  @Autowired private WebTestClient webTestClient;

  @Test
  @DisplayName("should load application context")
  void shouldLoadContext() {
    assertThat(context).isNotNull();
  }

  @Test
  @DisplayName("actuator health is reachable")
  void actuatorHealth() {
    webTestClient.get().uri("/actuator/health").exchange().expectStatus().isOk();
  }
}
