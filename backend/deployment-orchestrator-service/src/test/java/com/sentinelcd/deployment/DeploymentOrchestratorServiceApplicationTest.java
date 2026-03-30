package com.sentinelcd.deployment;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;

@SpringBootTest
@ActiveProfiles("test")
@TestPropertySource(
    properties = {
      "app.jwt.secret=ThisIsA32ByteLongSecretKeyForAES123",
      "app.jwt.expiration-ms=3600000"
    })
class DeploymentOrchestratorServiceApplicationTest {

  @Autowired private ApplicationContext context;

  @Test
  @DisplayName("should load application context")
  void shouldLoadContext() {
    assertThat(context).isNotNull();
  }
}
