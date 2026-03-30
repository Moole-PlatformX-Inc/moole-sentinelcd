package com.sentinelcd.gitintegration;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class GitIntegrationServiceApplicationTest {

  @Test
  @DisplayName("should create application instance")
  void shouldCreateApplication() {
    GitIntegrationServiceApplication app = new GitIntegrationServiceApplication();
    assertThat(app).isNotNull();
  }
}
